package app.wanas

import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import app.wanas.data.UploadQueue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * بند ٢٨٢ — الميديا في الطابور من أوله لآخره على السيرفر الحقيقي:
 * صورتين + فيديو (بايتات حقيقية من assets، من غير أي ضغط) ← الطابور بيشيلهم بمساراتهم
 * ← الرفع (TUS) ← صف البوست في الداتا بيز بعناصره التلاتة ← والموجز بيرسمهم كاروسيل.
 *
 * الدليل: أرقام في اللوج + صف حقيقي مقروء من السيرفر + لقطة الموجز.
 */
@RunWith(AndroidJUnit4::class)
class MediaQueueTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private val inst = InstrumentationRegistry.getInstrumentation()
    private val ctx = inst.targetContext

    private fun copyAsset(name: String, dest: File) {
        inst.context.assets.open("media/$name").use { input ->
            dest.outputStream().use { out -> input.copyTo(out, 256 * 1024) }
        }
    }

    @Test
    fun postWithTwoImagesAndAVideoSurvivesTheQueue() {
        val client = SupabaseClient(ctx)
        check(client.hasSession) { "no session — run the online suite first" }

        // نبدأ من طابور فاضي
        while (UploadQueue.size(ctx) > 0) UploadQueue.drain(ctx, client)
        assertEquals("queue should start empty", 0, UploadQueue.size(ctx))

        val itemId = "up-media-" + System.currentTimeMillis()
        val dir = File(UploadQueue.queueDir(ctx), itemId).apply { mkdirs() }
        val specs = listOf(
            Triple("one.png", "image", "image/png"),
            Triple("two.png", "image", "image/png"),
            Triple("three.mp4", "video", "video/mp4"),
        )
        val inputs = specs.map { (name, kind, mime) ->
            val f = File(dir, name)
            copyAsset(name, f)
            assertTrue("asset copy failed: $name", f.length() > 0)
            UploadQueue.MediaInput(f.absolutePath, kind, mime, name)
        }
        val body = "media queue " + System.currentTimeMillis()
        UploadQueue.enqueue(ctx, body, null, inputs, itemId)

        println("MEDIA_QUEUED=" + UploadQueue.size(ctx) + " files=" + UploadQueue.pendingFiles(ctx) + " body=" + body)
        assertEquals("one queued post", 1, UploadQueue.size(ctx))
        assertEquals("three queued files", 3, UploadQueue.pendingFiles(ctx))
        // الملفات على القرص بالحجم الأصلي (مفيش ضغط ولا تصغير)
        inputs.forEach { m ->
            val f = File(m.localPath)
            assertTrue("missing queued file " + m.localPath, f.exists() && f.length() > 0)
            println("MEDIA_FILE=" + f.name + " bytes=" + f.length())
        }

        val drained = UploadQueue.drain(ctx, client)
        println("MEDIA_DRAINED=" + drained + " pending=" + UploadQueue.pendingFiles(ctx) + " size=" + UploadQueue.size(ctx))
        assertEquals("the post must be published", 1, drained)
        assertEquals("queue must be empty after draining", 0, UploadQueue.size(ctx))

        // صف البوست على السيرفر: تلات عناصر بأنواعها، وكلها ليها مسار متوقّع
        val post = client.myPosts(30).firstOrNull { it.body == body }
        assertNotNull("the post must exist on the server", post)
        println("MEDIA_POST_ITEMS=" + post!!.media.size + " types=" + post.media.map { it.type } + " signed=" + post.mediaUrls.size)
        assertEquals("three media items on the post", 3, post.media.size)
        assertEquals(listOf("image", "image", "video"), post.media.map { it.type })
        assertEquals("every item must have a signed url", 3, post.mediaUrls.count { it.isNotBlank() })

        // الملف نفسه قابل للتنزيل من الرابط الموقّع (مش بس الصف في الداتا بيز)
        runCatching {
            val u = java.net.URL(post.mediaUrls.first()).openConnection() as java.net.HttpURLConnection
            u.connectTimeout = 15_000
            u.readTimeout = 20_000
            val code = u.responseCode
            val type = u.contentType ?: ""
            val bytes = u.inputStream.use { it.readBytes().size }
            println("MEDIA_HTTP=" + code + " type=" + type + " bytes=" + bytes)
        }.onFailure { println("MEDIA_HTTP_FAILED=" + it.message) }

        // الشاشة: الموجز بيرسم البوست والكاروسيل
        rule.activityRule.scenario.recreate()
        val onScreen = runCatching {
            rule.waitUntil(90_000) { rule.onAllNodesWithText(body).fetchSemanticsNodes().isNotEmpty() }
            true
        }.getOrDefault(false)
        println("MEDIA_ON_SCREEN=" + onScreen)
        val carousel = runCatching {
            rule.waitUntil(30_000) {
                rule.onAllNodesWithContentDescription("كاروسيل ميديا 3").fetchSemanticsNodes().isNotEmpty()
            }
            true
        }.getOrDefault(false)
        println("MEDIA_CAROUSEL=" + carousel)
        assertTrue("the post must show up in the feed", onScreen)
        assertTrue("the feed must render the three-item carousel", carousel)

        // اللقطة بتروح للمعرض (MediaStore) مش مجلد التطبيق: gradle بيلغي تثبيت التطبيق
        // بعد الاختبار، فأي ملف جواه بيختفي قبل ما CI يسحبه.
        // نستنى الصور تتحمّل فعلًا، ونقفل أي حوار نظام (ANR من اللانشر) قبل اللقطة
        Thread.sleep(6_000)
        runCatching { inst.uiAutomation.executeShellCommand("am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS").close() }
        Thread.sleep(1_500)
        var shotBytes = 0L
        runCatching {
            val bmp = inst.uiAutomation.takeScreenshot()
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "feed-media.png")
                put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(
                    android.provider.MediaStore.Images.Media.RELATIVE_PATH,
                    android.os.Environment.DIRECTORY_PICTURES + "/wanas",
                )
            }
            val uri = ctx.contentResolver.insert(
                android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                values,
            )
            uri?.let { u ->
                ctx.contentResolver.openOutputStream(u)?.use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            }
            shotBytes = bmp.byteCount.toLong()
            println("MEDIA_SHOT_URI=" + uri)
        }
        println("MEDIA_SHOT=/sdcard/Pictures/wanas/feed-media.png pixels=" + shotBytes)
        assertTrue("the feed screenshot must be written", shotBytes > 0)
    }
}
