package app.wanas

import android.media.MediaMetadataRetriever
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import app.wanas.data.UploadQueue
import app.wanas.data.VideoPrep
import app.wanas.data.VideoQuality
import app.wanas.data.VideoQualityChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * بند ٢٨٣ — معالجة الفيديو من أوله لآخره على السيرفر الحقيقي:
 *
 * فيديو 1080p حقيقي من assets ← نسختين 720 و480 بالـTransformer (الأصل زي ما هو)
 * ← غلاف من إطار حقيقي ← رفع الأصل والنسخ والغلاف ← صف البوست وفيه
 * `music.rd = {720,480}` و`music.vc` ← المشغّل بيختار 720 على الواي فاي و480 على البيانات.
 *
 * وقاعدة «مفيش تكبير»: فيديو 240p مايتعملوش نسخ خالص.
 */
@RunWith(AndroidJUnit4::class)
class VideoPrepTest {

    private val inst = InstrumentationRegistry.getInstrumentation()
    private val ctx = inst.targetContext

    private fun copyAsset(name: String, dest: File) {
        inst.context.assets.open("media/$name").use { input ->
            dest.outputStream().use { out -> input.copyTo(out, 256 * 1024) }
        }
    }

    private fun heightOf(f: File): Int {
        val mmr = MediaMetadataRetriever()
        mmr.setDataSource(f.absolutePath)
        val h = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        mmr.release()
        return h
    }

    @Test
    fun renditionsCoverAndPlaybackOnTheRealBackend() {
        val client = SupabaseClient(ctx)
        check(client.hasSession) { "no session — run the online suite first" }
        while (UploadQueue.size(ctx) > 0) UploadQueue.drain(ctx, client)

        val itemId = "up-video-" + System.currentTimeMillis()
        val dir = File(UploadQueue.queueDir(ctx), itemId).apply { mkdirs() }
        val src = File(dir, "hd.mp4")
        copyAsset("hd.mp4", src)
        assertTrue("asset copy failed", src.length() > 0)

        // ١) النسخ والغلاف — الأصل ما بيتلمسش
        val rdDir = File(UploadQueue.queueDir(ctx), itemId + "-rd")
        val prepared = kotlinx.coroutines.runBlocking { VideoPrep.prepare(ctx, src.absolutePath, rdDir) }
        println("VIDEO_PREP renditions=" + prepared.renditions.map { it.first } + " cover=" + (prepared.cover != null))
        assertEquals("both renditions must exist", listOf("720", "480"), prepared.renditions.map { it.first })
        assertNotNull("cover must be produced", prepared.cover)
        assertTrue("cover file must exist", File(prepared.cover!!).length() > 0)
        prepared.renditions.forEach { (q, path) ->
            val f = File(path)
            assertTrue("missing rendition $q", f.exists() && f.length() > 0)
            assertEquals("rendition $q height", q.toInt(), heightOf(f))
            assertTrue("rendition $q must be smaller than the original", f.length() < src.length())
            println("VIDEO_RENDITION q=$q bytes=" + f.length() + " orig=" + src.length())
        }
        assertEquals("the original must stay untouched", 9468658, src.length().toInt())
        println("VIDEO_PREP_DONE renditions=" + prepared.renditions.size + " cover=1")

        // ٢) قاعدة «مفيش تكبير»: فيديو 240p ملوش نسخ
        val small = File(dir, "three.mp4")
        copyAsset("three.mp4", small)
        val smallPrep = kotlinx.coroutines.runBlocking {
            VideoPrep.prepare(ctx, small.absolutePath, File(UploadQueue.queueDir(ctx), itemId + "-rd2"))
        }
        println("VIDEO_NO_UPSCALE renditions=" + smallPrep.renditions.size)
        assertTrue("a small/240p video must not get renditions", smallPrep.renditions.isEmpty())
        assertNotNull("the cover is still made for small videos", smallPrep.cover)

        // ٣) الرفع: الأصل + النسخ + الغلاف، ثم صف البوست
        val body = "video prep " + System.currentTimeMillis()
        val input = UploadQueue.MediaInput(
            localPath = src.absolutePath,
            kind = "video",
            mime = "video/mp4",
            name = "hd.mp4",
            renditions = prepared.renditions,
            cover = prepared.cover,
        )
        UploadQueue.enqueue(ctx, body, null, listOf(input), itemId)
        assertEquals("one queued post", 1, UploadQueue.size(ctx))
        val drained = UploadQueue.drain(ctx, client)
        println("VIDEO_DRAINED=" + drained + " queue=" + UploadQueue.size(ctx))
        assertEquals("the post must be published", 1, drained)

        // ٤) الصف على السيرفر: music.rd و music.vc
        val post = client.myPosts(30).firstOrNull { it.body == body }
        assertNotNull("the post must exist on the server", post)
        val rd = post!!.renditions
        println("VIDEO_RD_DB=" + (if (rd == null) "null" else "720=" + (rd.p720 != null) + " 480=" + (rd.p480 != null)))
        assertNotNull("posts.music.rd must be written", rd)
        assertNotNull("720 path must be stored", rd!!.p720)
        assertNotNull("480 path must be stored", rd.p480)
        assertNotNull("posts.music.vc must be written", post.coverPath)
        assertNotNull("the cover must be signed for display", post.coverUrl)
        println("VIDEO_VC_DB=" + (post.coverPath != null) + " signed=" + (post.coverUrl != null))

        // ٥) المشغّل بيختار النسخة الصح من نفس الروابط الموقّعة
        val urls = post.renditionUrls
        assertNotNull("rendition urls must be signed", urls)
        val onWifi = VideoQuality.pick(post.mediaUrl, urls, VideoQualityChoice.AUTO, cellular = false)
        val onMobile = VideoQuality.pick(post.mediaUrl, urls, VideoQualityChoice.AUTO, cellular = true)
        println("VIDEO_PLAYER_PICK wifi=" + (onWifi == urls!!.p720) + " mobile=" + (onMobile == urls.p480))
        assertEquals("wifi plays 720", urls.p720, onWifi)
        assertEquals("mobile plays 480", urls.p480, onMobile)
        assertTrue("signed 720 url must be a real http url", onWifi!!.startsWith("http"))
        println("VIDEO_PLAYER_720_SIGNED=1 post=" + post.id)
    }
}
