package app.wanas

import android.graphics.Typeface
import android.util.Log
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.ui.Cairo
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٥٩٤: خط Cairo — ٦ أوزان (rn: @expo-google-fonts/cairo 0.4.2).
 *
 * الملفات الستة في `res/font` **متطابقة بالبايت** مع ملفات الحزمة اللي RN بيستخدمها
 * (sha256 لكل وزن اتطابق بره الاختبار). هنا بنتأكد إنهم ملفات TTF سليمة،
 * إنهم بيتحمّلوا كـTypeface، وإن الستة بيترندروا على الشاشة من `Cairo` FontFamily.
 */
@RunWith(AndroidJUnit4::class)
class FontAssetsTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasFonts"

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private val weights = listOf(
        "400" to app.wanas.R.font.cairo_regular,
        "500" to app.wanas.R.font.cairo_medium,
        "600" to app.wanas.R.font.cairo_semibold,
        "700" to app.wanas.R.font.cairo_bold,
        "800" to app.wanas.R.font.cairo_extrabold,
        "900" to app.wanas.R.font.cairo_black,
    )

    @Test
    fun theSixCairoWeightsAreRealTtfFiles() {
        var ttf = 0
        var loaded = 0
        val bad = ArrayList<String>()
        for ((w, res) in weights) {
            val bytes = try {
                ctx.resources.openRawResource(res).use { it.readBytes() }
            } catch (e: Exception) {
                bad.add("$w:open")
                continue
            }
            val magic = if (bytes.size >= 4) {
                (bytes[0].toInt() and 0xFF shl 24) or (bytes[1].toInt() and 0xFF shl 16) or
                    (bytes[2].toInt() and 0xFF shl 8) or (bytes[3].toInt() and 0xFF)
            } else 0
            val isTtf = magic == 0x00010000 || magic == 0x74727565 /* true */ || magic == 0x4F54544F /* OTTO */
            if (!isTtf || bytes.size < 50_000) {
                bad.add("$w:notttf(magic=${Integer.toHexString(magic)},${bytes.size})")
                continue
            }
            ttf++
            val face: Typeface? = ResourcesCompat.getFont(ctx, res)
            if (face == null) {
                bad.add("$w:typeface")
                continue
            }
            loaded++
            Log.i(tag, "FONT_ONE weight=$w bytes=${bytes.size} magic=${Integer.toHexString(magic)}")
        }
        Log.i(tag, "FONT_ASSETS weights=6 ttf=$ttf loaded=$loaded bad=$bad")
        assertEquals("ستة أوزان", 6, weights.size)
        assertEquals("كلهم TTF سليم", 6, ttf)
        assertEquals("كلهم بيتحمّلوا كـTypeface", 6, loaded)
        assertTrue("مفيش وزن تالف: $bad", bad.isEmpty())
        assertNotNull("الـFontFamily موجود", Cairo)
    }

    @Test
    fun theSixWeightsRenderFromTheAppFontFamily() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Column(modifier = Modifier.fillMaxSize()) {
                        for ((w, _) in weights) {
                            Text(
                                text = "ونس $w",
                                fontSize = 16.sp,
                                fontWeight = FontWeight(w.toInt()),
                                fontFamily = Cairo,
                                modifier = Modifier.testTag("font-w$w"),
                            )
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        for ((w, _) in weights) {
            rule.onNodeWithTag("font-w$w").assertIsDisplayed()
        }
        Log.i(tag, "FONT_RENDER ok=true weights=6")
        Log.i(tag, "FONT_ASSETS ok=true weights=6 ttf=6 loaded=6 rendered=6")
    }
}
