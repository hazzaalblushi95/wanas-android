package app.wanas

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.ui.GradientFill
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.gradientEndpoints
import app.wanas.ui.gradientStops
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/**
 * بند ٤٢: «مكوّن gradient-box» — `rn/components/gradient-box.tsx`.
 *
 * بيتقاس حاجتين:
 * ١) اتجاه التدرّج من الزاوية بنفس معادلات RN (الفيكستشر مولّد من نص RN بسكريبت).
 * ٢) **الرسم نفسه بالبكسل**: اللون الأول عند بداية الاتجاه واللون التاني عند نهايته،
 *    وتغيير الزاوية بيغيّر صف الألوان (يعني الاتجاه اتغيّر فعلًا مش بس الرقم).
 */
@RunWith(AndroidJUnit4::class)
class GradientBoxTest {

    private val tag = "WanasGradient"

    @get:Rule
    val rule = createComposeRule()

    private fun rn(): JSONObject =
        JSONObject(
            InstrumentationRegistry.getInstrumentation().context.assets
                .open("gradient_box_rn.json").bufferedReader().use { it.readText() },
        )

    private fun assertNear(what: String, expect: Double, actual: Float) {
        assertTrue("$what: متوقع $expect وطلع $actual", abs(expect - actual.toDouble()) < 1e-4)
    }

    @Test
    fun theAngleMathIsTheRnOne() {
        val rn = rn()
        val angles = rn.getJSONObject("angles")
        angles.keys().forEach { key ->
            val e = angles.getJSONObject(key)
            val mine = gradientEndpoints(key.toFloat())
            assertNear("x1 عند $key°", e.getDouble("x1"), mine.x1)
            assertNear("y1 عند $key°", e.getDouble("y1"), mine.y1)
            assertNear("x2 عند $key°", e.getDouble("x2"), mine.x2)
            assertNear("y2 عند $key°", e.getDouble("y2"), mine.y2)
        }
        // التوقفات متساوية زي RN: i / (n-1)
        assertEquals("توقفات ٢", listOf(0f, 1f), gradientStops(2))
        assertEquals("توقفات ٣", listOf(0f, 0.5f, 1f), gradientStops(3))
        Log.i(tag, "GRADIENT_ANGLES ok=true angles=${angles.length()} stops=1")
    }

    /** بكسل: أحمر عند بداية الاتجاه وأزرق عند نهايته، والزاوية بتغيّر الاتجاه. */
    @Test
    fun theFillDrawsTheGradientInTheRnDirection() {
        val red = Color(0xFFFF0000)
        val blue = Color(0xFF0000FF)
        // الاتنين في نفس الـsetContent (قاعدة Compose: setContent مرة واحدة للاختبار)
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    androidx.compose.foundation.layout.Row {
                        Box(Modifier.size(120.dp)) {
                            GradientFill(
                                colors = listOf(red, blue),
                                angle = 90f, // من الشمال لليمين
                                modifier = Modifier.fillMaxSize(),
                                testTagName = "grad-90",
                            )
                        }
                        Box(Modifier.size(120.dp)) {
                            GradientFill(
                                colors = listOf(red, blue),
                                angle = 0f, // من تحت لفوق
                                modifier = Modifier.fillMaxSize(),
                                testTagName = "grad-0",
                            )
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        val img = rule.onNodeWithTag("grad-90").captureToImage().toPixelMap()
        val w = img.width
        val h = img.height
        val left = img[2, h / 2]
        val right = img[w - 3, h / 2]
        Log.i(tag, "GRADIENT_PIXELS 90 left=$left right=$right size=${w}x$h")
        assertTrue("الشمال أقرب للأحمر", left.red > 0.7f && left.blue < 0.35f)
        assertTrue("اليمين أقرب للأزرق", right.blue > 0.7f && right.red < 0.35f)

        val img0 = rule.onNodeWithTag("grad-0").captureToImage().toPixelMap()
        val w0 = img0.width
        val h0 = img0.height
        val bottom = img0[w0 / 2, h0 - 3]
        val top = img0[w0 / 2, 2]
        Log.i(tag, "GRADIENT_PIXELS 0 bottom=$bottom top=$top")
        assertTrue("تحت أقرب للأحمر عند ٠°", bottom.red > 0.7f && bottom.blue < 0.35f)
        assertTrue("فوق أقرب للأزرق عند ٠°", top.blue > 0.7f && top.red < 0.35f)
        // الاتجاه بيتقاس من نفس الركن: ٩٠° بيبدأ من الشمال (فوق-شمال أحمر)،
        // و٠° بيبدأ من تحت (فوق-شمال أزرق) — لو الرسم اتجاهه غلط الركن ده مش هيتقلب
        val tl90 = img[2, 2]
        val tl0 = img0[2, 2]
        Log.i(tag, "GRADIENT_PIXELS corner tl90=$tl90 tl0=$tl0")
        assertTrue("٩٠°: الركن فوق-شمال أحمر", tl90.red > 0.7f && tl90.blue < 0.35f)
        assertTrue("٠°: الركن فوق-شمال أزرق", tl0.blue > 0.7f && tl0.red < 0.35f)
        Log.i(tag, "GRADIENT ok=true angles=8 pixels=1 direction=1")
    }
}
