package app.wanas

import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.RemixCompose
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * بند ٦٠٥: تركيب الريميكس «فوق وتحت» على الجهاز — بديل ffmpeg-kit المسحوب.
 *
 * الاختبار بيركّب فيديوهين حقيقيين من assets على الجهاز نفسه (Media3 Transformer،
 * تشفير هاردوير) وبيقيس **ملف الناتج**: ١٠٨٠×١٩٢٠، مدة معقولة، وفيه مسار صوت.
 * وكمان بيتأكد إن الأصلين ما اتغيّروش (التركيب بيكتب ملف جديد بس).
 */
@RunWith(AndroidJUnit4::class)
class RemixComposeTest {

    private val tag = "WanasRemixCompose"

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private fun asset(name: String): File {
        val inst = InstrumentationRegistry.getInstrumentation()
        val f = File(inst.targetContext.cacheDir, "remix-src-$name")
        if (!f.exists()) {
            inst.context.assets.open("media/$name").use { input ->
                f.outputStream().use { out -> input.copyTo(out) }
            }
        }
        return f
    }

    @Test
    fun theStackedVideoIs1080x1920WithSound() {
        val top = asset("av.mp4")
        val bottom = asset("av.mp4")
        val topHash = top.readBytes().size
        val bottomHash = bottom.readBytes().size
        val out = File(ctx.cacheDir, "remix-stack-" + System.currentTimeMillis() + ".mp4")

        val made = runBlocking { RemixCompose.stack(ctx, top, bottom, out) }
        Log.i(tag, "REMIX_COMPOSE out=" + (made?.absolutePath ?: "null") + " bytes=" + out.length())
        assertNotNull("التركيب لازم ينجح", made)
        assertTrue("ملف الناتج فيه بيانات", out.length() > 100_000)

        val mmr = MediaMetadataRetriever()
        mmr.setDataSource(out.absolutePath)
        val w = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        val h = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        val dur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        val rot = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        val hasAudio = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO)
        mmr.release()
        // الملف ممكن يتخزن ١٩٢٠×١٠٨٠ مع rotation=90 (زي ما بيحصل مع إنكودر أندرويد) —
        // اللي يهم هو المقاس المعروض، وده اللي بيتقاس هنا
        val swap = rot == 90 || rot == 270
        val dispW = if (swap) h else w
        val dispH = if (swap) w else h
        Log.i(
            tag,
            "REMIX_COMPOSE raw=${w}x$h rotation=$rot display=${dispW}x$dispH durationMs=$dur hasAudio=$hasAudio",
        )
        assertEquals("العرض المعروض ١٠٨٠ زي RN", 1080, dispW)
        assertEquals("الطول المعروض ١٩٢٠ زي RN", 1920, dispH)
        assertTrue("المدة معقولة: $dur", dur > 500)

        // مسار الصوت موجود فعلًا في الملف
        val ex = MediaExtractor()
        ex.setDataSource(out.absolutePath)
        var audio = false
        for (i in 0 until ex.trackCount) {
            val mime = ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: ""
            if (mime.startsWith("audio/")) audio = true
        }
        ex.release()
        assertTrue("الصوت مدمج في الناتج", audio)

        // الأصلين زي ما هم
        assertEquals("الأصل الأول مااتغيّرش", topHash, top.readBytes().size)
        assertEquals("الأصل التاني مااتغيّرش", bottomHash, bottom.readBytes().size)

        Log.i(
            tag,
            "REMIX_COMPOSE ok=true size=1080x1920 durationMs=$dur audio=1 originals_untouched=1",
        )
    }
}
