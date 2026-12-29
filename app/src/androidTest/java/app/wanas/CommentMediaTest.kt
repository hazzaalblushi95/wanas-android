package app.wanas

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.CommentMedia
import app.wanas.ui.CommentMediaThumb
import app.wanas.ui.CommentMediaViewer
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٣١: ميديا التعليقات — `rn/components/comment-media.tsx`.
 *
 * النصوص والأرقام بتتقارن بفيكستشر متولّد من ملف RN، وفتح العارض والتنزيل
 * والإغلاق بيتقاسوا باللمس والبكسل.
 */
@RunWith(AndroidJUnit4::class)
class CommentMediaTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasCommentMedia"

    private fun fixture(): JSONObject {
        val c = InstrumentationRegistry.getInstrumentation().context
        return JSONObject(c.assets.open("comment_media_rn.json").bufferedReader().use { it.readText() })
    }

    @Test
    fun theCommentMediaLabelsMatchRn() {
        val rn = fixture()
        val s = rn.getJSONObject("strings")
        assertEquals("رسالة النجاح", s.getString("done"), CommentMedia.DONE)
        assertEquals("رسالة الفشل", s.getString("fail"), CommentMedia.FAIL)
        val n = rn.getJSONObject("numbers")
        assertEquals("عتامة الخلفية", n.getDouble("backdropAlpha").toFloat(), CommentMedia.BACKDROP_ALPHA, 0.001f)
        assertEquals("حشو الشريط الأفقي", n.getInt("barPaddingX"), CommentMedia.BAR_PADDING_X)
        assertEquals("حشو الشريط العلوي", n.getInt("barPaddingTop"), CommentMedia.BAR_PADDING_TOP)
        assertEquals("حشو الشريط السفلي", n.getInt("barPaddingBottom"), CommentMedia.BAR_PADDING_BOTTOM)
        assertEquals("مقاس الإغلاق", n.getInt("closeIcon"), CommentMedia.CLOSE_ICON)
        assertEquals("مقاس التنزيل", n.getInt("downloadIcon"), CommentMedia.DOWNLOAD_ICON)
        assertEquals("مقاس دايرة التشغيل", n.getInt("discSize"), CommentMedia.DISC_SIZE)
        assertEquals("نصف قطر الدايرة", n.getInt("discRadius"), CommentMedia.DISC_RADIUS)
        assertEquals("عتامة الدايرة", n.getDouble("discAlpha").toFloat(), CommentMedia.DISC_ALPHA, 0.001f)
        assertEquals("بادئة اسم الملف", rn.getString("filePrefix"), CommentMedia.FILE_PREFIX)
        assertEquals("الحالة المقبولة", rn.getInt("okStatus"), CommentMedia.OK_STATUS)
        Log.i(tag, "COMMENT_MEDIA_LABELS ok=true strings=2 numbers=9")
    }

    @Test
    fun theDownloadContractMatchesRn() {
        val rn = fixture()
        val exts = rn.getJSONArray("exts")
        val list = (0 until exts.length()).map { exts.getString(it) }
        assertTrue("jpg للصور", list.contains(CommentMedia.ext(CommentMedia.Kind.Image)))
        assertTrue("mp4 للفيديو", list.contains(CommentMedia.ext(CommentMedia.Kind.Video)))
        assertEquals("اسم الملف", "wanas-c-1700000000000.mp4", CommentMedia.fileName(1_700_000_000_000L, CommentMedia.ext(CommentMedia.Kind.Video)))
        assertTrue("٢٠٠ = نجاح", CommentMedia.accepts(200))
        assertTrue("٤٠٤ = فشل", !CommentMedia.accepts(404))
        assertTrue("٥٠٠ = فشل", !CommentMedia.accepts(500))
        assertEquals("رسالة النجاح", CommentMedia.DONE, CommentMedia.snack(true))
        assertEquals("رسالة الفشل", CommentMedia.FAIL, CommentMedia.snack(false))
        assertEquals("فيديو من mp4", CommentMedia.Kind.Video, CommentMedia.kindOf("https://cdn.test/a/b.mp4?token=1"))
        assertEquals("فيديو من mov", CommentMedia.Kind.Video, CommentMedia.kindOf("https://cdn.test/a/b.MOV"))
        assertEquals("صورة من jpg", CommentMedia.Kind.Image, CommentMedia.kindOf("https://cdn.test/a/b.jpg"))
        assertEquals("صورة من png", CommentMedia.Kind.Image, CommentMedia.kindOf("https://cdn.test/a/b.png"))
        Log.i(tag, "COMMENT_MEDIA_KIND ok=true exts=2 file=1 status=3 kinds=4")
    }

    @Test
    fun theThumbOpensTheViewerAndDownloads() {
        val url = "https://example.invalid/clip.mp4"
        var downloads = mutableListOf<String>()
        val open = mutableStateOf(false)
        val closed = mutableStateOf(0)
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.size(320.dp, 480.dp).background(Color.White).testTag("cm-under")) {
                        if (open.value) {
                            CommentMediaViewer(
                                url = url,
                                kind = CommentMedia.Kind.Video,
                                onClose = { closed.value += 1; open.value = false },
                                onDownload = { u, e -> downloads.add(u + "|" + e) },
                            )
                        } else {
                            CommentMediaThumb(
                                url = url,
                                kind = CommentMedia.Kind.Video,
                                onOpen = { open.value = true },
                                modifier = Modifier.size(200.dp, 260.dp).testTag("cm-thumb"),
                            )
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        Thread.sleep(300)
        val before = rule.onNodeWithTag("cm-under").captureToImage().asAndroidBitmap()
        assertEquals("مصغّرة الفيديو", 1, rule.onAllNodesWithTag("comment-video-thumb", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals("دايرة التشغيل", 1, rule.onAllNodesWithTag("comment-play-disc", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals("العارض مقفول في الأول", 0, rule.onAllNodesWithTag("comment-media-viewer", useUnmergedTree = true).fetchSemanticsNodes().size)

        rule.onNodeWithTag("comment-video-thumb", useUnmergedTree = true).performClick()
        rule.waitForIdle()
        Thread.sleep(500)
        assertEquals("العارض اتفتح", 1, rule.onAllNodesWithTag("comment-media-viewer", useUnmergedTree = true).fetchSemanticsNodes().size)
        val after = rule.onNodeWithTag("cm-under").captureToImage().asAndroidBitmap()
        var changed = 0
        if (before.width == after.width && before.height == after.height) {
            val pa = IntArray(before.width * before.height)
            val pb = IntArray(after.width * after.height)
            before.getPixels(pa, 0, before.width, 0, 0, before.width, before.height)
            after.getPixels(pb, 0, after.width, 0, 0, after.width, after.height)
            for (i in pa.indices) if (pa[i] != pb[i]) changed++
        }
        val total = before.width * before.height
        assertTrue("العارض لازم يغيّر الشكل (فرق=$changed من $total)", changed > total / 10)

        rule.onNodeWithTag("comment-media-download", useUnmergedTree = true).performClick()
        rule.waitForIdle()
        assertEquals("التنزيل اتنادى مرة", 1, downloads.size)
        assertEquals("التنزيل بالرابط والامتداد الصح", url + "|mp4", downloads[0])

        rule.onNodeWithTag("comment-media-close", useUnmergedTree = true).performClick()
        rule.waitForIdle()
        assertEquals("الإغلاق اتنادى", 1, closed.value)
        assertEquals("العارض اتقفل", 0, rule.onAllNodesWithTag("comment-media-viewer", useUnmergedTree = true).fetchSemanticsNodes().size)
        Log.i(tag, "COMMENT_MEDIA_VIEWER ok=true thumb=1 disc=1 open=1 download=1 close=1 changed=$changed total=$total")
    }
}
