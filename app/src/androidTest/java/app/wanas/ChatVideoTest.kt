package app.wanas

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.ChatVideo
import app.wanas.ui.ChatVideoView
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٩: مشغّل فيديو فقاعات المحادثة — `rn/components/chat-video.tsx`.
 *
 * الأرقام بتتقارن بفيكستشر متولّد من ملف RN، وإعداد المشغّل بيتقاس، والصندوق
 * بيتقاس على الشاشة بالحجم والبكسل (لازم يغيّر الشكل فعلًا).
 */
@RunWith(AndroidJUnit4::class)
class ChatVideoTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasChatVideo"

    private fun fixture(): JSONObject {
        val c = InstrumentationRegistry.getInstrumentation().context
        return JSONObject(c.assets.open("chat_video_rn.json").bufferedReader().use { it.readText() })
    }

    @Test
    fun theVideoBoxTakesTheRnGeometry() {
        val rn = fixture()
        val n = rn.getJSONObject("numbers")
        assertEquals("العرض الافتراضي", n.getInt("width").toFloat(), ChatVideo.DEFAULT_WIDTH, 0.001f)
        assertEquals("النسبة", n.getInt("ratioNum").toFloat() / n.getInt("ratioDen"), ChatVideo.RATIO, 0.001f)
        assertEquals("الزيادة في الارتفاع", n.getInt("extraHeight"), ChatVideo.EXTRA_HEIGHT)
        assertEquals("الاستدارة", n.getInt("radius").toFloat(), ChatVideo.RADIUS, 0.001f)
        assertEquals("خلفية الصندوق سودا", "#000", rn.getJSONObject("colors").getString("box"))
        assertTrue("ملاءمة contain", rn.getString("fit") == "contain")
        assertTrue("عناصر تحكم النظام", rn.getBoolean("nativeControls"))
        assertTrue("مفيش صورة-في-صورة", !rn.getBoolean("pictureInPictureAllowed"))
        // نفس حساب RN: round(width*9/16)+40
        assertEquals("ارتفاع ٢٥٠", 181, ChatVideo.heightFor(250f))
        assertEquals("ارتفاع ١٢٠", 108, ChatVideo.heightFor(120f))
        assertEquals("الافتراضي ٢٥٠", 181, ChatVideo.heightFor())
        Log.i(tag, "CHAT_VIDEO_GEOMETRY ok=true w250=250 h250=181 h120=108 radius=14")
    }

    @Test
    fun thePlayerUsesNativeControlsAndFitsTheFrame() {
        val cfg = ChatVideo.playerConfig()
        assertTrue("عناصر التحكم بتاعة النظام", cfg.controller)
        assertTrue("الملاءمة contain", cfg.fitContain)
        assertTrue("التكرار مقفول زي RN (loop = false)", !cfg.loop)
        Log.i(tag, "CHAT_VIDEO_PLAYER ok=true controller=1 fit=1 loop=0")
    }

    @Test
    fun thePlayerDrawsABlackBoxAtTheRnSize() {
        val show = mutableStateOf(false)
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.size(320.dp, 300.dp).background(Color.White).testTag("under")) {
                        Text("تحت", modifier = Modifier.testTag("under-text"))
                        if (show.value) ChatVideoView(url = "https://example.invalid/none.mp4")
                    }
                }
            }
        }
        rule.waitForIdle()
        Thread.sleep(300)
        val before = rule.onNodeWithTag("under").captureToImage().asAndroidBitmap()

        show.value = true
        rule.waitForIdle()
        Thread.sleep(500)
        val node = rule.onNodeWithTag("chat-video", useUnmergedTree = true)
        node.assertExists()
        val b = node.getUnclippedBoundsInRoot()
        val w = (b.right - b.left).value
        val h = (b.bottom - b.top).value
        val after = rule.onNodeWithTag("under").captureToImage().asAndroidBitmap()

        var changed = 0
        var dark = 0
        if (before.width == after.width && before.height == after.height) {
            val pa = IntArray(before.width * before.height)
            val pb = IntArray(after.width * after.height)
            before.getPixels(pa, 0, before.width, 0, 0, before.width, before.height)
            after.getPixels(pb, 0, after.width, 0, 0, after.width, after.height)
            for (i in pa.indices) {
                if (pa[i] != pb[i]) changed++
                val r = (pb[i] shr 16) and 0xFF
                val g = (pb[i] shr 8) and 0xFF
                val bl = pb[i] and 0xFF
                if (r < 40 && g < 40 && bl < 40) dark++
            }
        }
        val total = before.width * before.height
        assertEquals("عرض الصندوق ٢٥٠", 250f, w, 1.5f)
        assertEquals("ارتفاع الصندوق ١٨١", 181f, h, 1.5f)
        assertTrue("المشغّل لازم يغيّر الشكل (فرق=$changed من $total)", changed > total / 10)
        assertTrue("مساحة سودا من المشغّل (dark=$dark)", dark > total / 10)
        Log.i(tag, "CHAT_VIDEO_RENDER ok=true width=$w height=$h dark=$dark changed=$changed total=$total")
    }
}
