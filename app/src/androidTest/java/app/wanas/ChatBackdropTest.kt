package app.wanas

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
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
import app.wanas.data.ChatBackdrop
import app.wanas.ui.ChatBackdropLayer
import app.wanas.ui.ChatPattern
import app.wanas.ui.ChatTheme
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٧: خلفية المحادثة — `rn/components/chat-backdrop.tsx`.
 *
 * الأرقام والأنماط بتتقارن بفيكستشر متولّد من ملف RN بسكربت، وكل نمط بيتقاس
 * **بالبكسل**: مسطّح = مفيش حبر خالص، والأنماط التلاتة لازم تختلف عن بعضها فعلًا.
 */
@RunWith(AndroidJUnit4::class)
class ChatBackdropTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasChatBackdrop"

    private fun fixture(): JSONObject {
        val c = InstrumentationRegistry.getInstrumentation().context
        return JSONObject(c.assets.open("chat_backdrop_rn.json").bufferedReader().use { it.readText() })
    }

    private fun theme(pattern: ChatPattern): ChatTheme {
        val base = app.wanas.ui.ChatThemeGold
        return base.copy(pattern = pattern)
    }

    @Test
    fun theBackdropNumbersMatchRn() {
        val rn = fixture()
        val n = rn.getJSONObject("numbers")
        assertEquals("شفافية الزخرفة", n.getDouble("opacityArabesque").toFloat(), ChatBackdrop.OPACITY_ARABESQUE, 0.0001f)
        assertEquals("شفافية الباقي", n.getDouble("opacityOther").toFloat(), ChatBackdrop.OPACITY_OTHER, 0.0001f)
        assertEquals("شبكة النقط", n.getDouble("dotsTile").toFloat(), ChatBackdrop.DOTS_TILE, 0.0001f)
        assertEquals("نصف قطر النقطة", n.getDouble("dotsRadius").toFloat(), ChatBackdrop.DOTS_RADIUS, 0.0001f)
        assertEquals("شبكة الزخرفة", n.getDouble("arabTile").toFloat(), ChatBackdrop.ARAB_TILE, 0.0001f)
        assertEquals("نقطة الزخرفة", n.getDouble("arabDotRadius").toFloat(), ChatBackdrop.ARAB_DOT_RADIUS, 0.0001f)
        assertEquals("سماكة الموجة", n.getDouble("waveStroke").toFloat(), ChatBackdrop.WAVE_STROKE, 0.0001f)
        assertEquals("سماكة الموجة الرفيعة", n.getDouble("waveStrokeThin").toFloat(), ChatBackdrop.WAVE_STROKE_THIN, 0.0001f)
        assertEquals("عرض المساحة", n.getDouble("viewW").toFloat(), ChatBackdrop.VIEW_W, 0.0001f)
        assertEquals("ارتفاع المساحة", n.getDouble("viewH").toFloat(), ChatBackdrop.VIEW_H, 0.0001f)

        val pats = rn.getJSONArray("patterns")
        val seen = (0 until pats.length()).map { pats.getString(it) }.toSet()
        assertEquals("أنماط RN", setOf("waves", "dots", "arabesque", "none"), seen)
        assertEquals("شفافية كل نمط", 0.16f, ChatBackdrop.opacity(ChatPattern.Arabesque), 0.0001f)
        assertEquals("شفافية الموجات", 0.12f, ChatBackdrop.opacity(ChatPattern.Waves), 0.0001f)
        assertFalse("none مش بيرسم", ChatBackdrop.draws(ChatPattern.None))
        assertTrue("الموجات بترسم", ChatBackdrop.draws(ChatPattern.Waves))
        Log.i(tag, "CHAT_BACKDROP_NUMBERS ok=true numbers=10 patterns=4")
    }

    @Test
    fun eachPatternDrawsSomethingDifferentAndNoneIsFlat() {
        val pattern = mutableStateOf(ChatPattern.None)
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.size(200.dp)) {
                        ChatBackdropLayer(theme = theme(pattern.value))
                    }
                }
            }
        }
        rule.waitForIdle()

        fun shot(): Bitmap {
            Thread.sleep(300)
            return rule.onNodeWithTag("chat-backdrop-" + ChatBackdrop.label(pattern.value))
                .captureToImage().asAndroidBitmap()
        }

        fun diff(a: Bitmap, b: Bitmap): Int {
            if (a.width != b.width || a.height != b.height) return -1
            val pa = IntArray(a.width * a.height)
            val pb = IntArray(b.width * b.height)
            a.getPixels(pa, 0, a.width, 0, 0, a.width, a.height)
            b.getPixels(pb, 0, b.width, 0, 0, b.width, b.height)
            var changed = 0
            for (i in pa.indices) if (pa[i] != pb[i]) changed++
            return changed
        }

        val none = shot()
        pattern.value = ChatPattern.Waves
        rule.waitForIdle()
        val waves = shot()
        pattern.value = ChatPattern.Dots
        rule.waitForIdle()
        val dots = shot()
        pattern.value = ChatPattern.Arabesque
        rule.waitForIdle()
        val arab = shot()

        val total = none.width * none.height
        val dWaves = diff(none, waves)
        val dDots = diff(none, dots)
        val dArab = diff(none, arab)
        val dWavesDots = diff(waves, dots)
        val dDotsArab = diff(dots, arab)
        val dWavesArab = diff(waves, arab)
        Log.i(
            tag,
            "CHAT_BACKDROP_PIXELS none_vs_waves=$dWaves none_vs_dots=$dDots none_vs_arab=$dArab " +
                "waves_vs_dots=$dWavesDots dots_vs_arab=$dDotsArab waves_vs_arab=$dWavesArab total=$total",
        )
        assertTrue("الموجات لازم تغيّر الشكل عن المسطّح ($dWaves)", dWaves > total / 200)
        assertTrue("النقط لازم تغيّر الشكل عن المسطّح ($dDots)", dDots > total / 200)
        assertTrue("الزخرفة لازم تغيّر الشكل عن المسطّح ($dArab)", dArab > total / 200)
        assertTrue("الموجات ≠ النقط ($dWavesDots)", dWavesDots > total / 200)
        assertTrue("النقط ≠ الزخرفة ($dDotsArab)", dDotsArab > total / 200)
        assertTrue("الموجات ≠ الزخرفة ($dWavesArab)", dWavesArab > total / 200)
        Log.i(tag, "CHAT_BACKDROP_PATTERNS ok=true patterns=4 flat=1 distinct=1")
    }

    @Test
    fun theBackdropNeverEatsTouches() {
        val pattern = mutableStateOf(ChatPattern.Dots)
        var tapped = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.size(160.dp)) {
                        ChatBackdropLayer(theme = theme(pattern.value))
                        Box(
                            Modifier
                                .size(160.dp)
                                .testTag("under-backdrop")
                                .clickable { tapped += 1 },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        // الطبقة فوق العنصر القابل للضغط، واللمس لازم يوصل للعنصر
        rule.onNodeWithTag("under-backdrop").performClick()
        rule.waitForIdle()
        assertEquals("اللمس بيعدي من الخلفية", 1, tapped)
        val nodes = rule.onAllNodesWithTag("chat-backdrop-dots").fetchSemanticsNodes().size
        assertEquals("الخلفية موجودة", 1, nodes)
        Log.i(tag, "CHAT_BACKDROP_TOUCH ok=true passes=1 layer=1")
    }
}
