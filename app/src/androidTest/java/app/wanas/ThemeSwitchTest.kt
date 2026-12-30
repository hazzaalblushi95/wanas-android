package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٧٨: الثيمات (فاتح/داكن).
 *
 * الفحص بيقيس **بكسلات** مش وجود كلاس: بيلقط لون الخلفية الفعلي في الوضعين،
 * ويتأكد إن اللون اتغيّر فعلًا، وإن الرجوع للوضع الأصلي رجّع نفس اللون الأول.
 * فحص بيعدّي على لونين متساويين = فحص غلط.
 */
@RunWith(AndroidJUnit4::class)
class ThemeSwitchTest {

    private val tag = "WanasTheme"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun bgPixel(): Int {
        rule.waitForIdle()
        val map = rule.onNodeWithTag("theme-probe").captureToImage().toPixelMap()
        val color = map[map.width / 2, map.height / 2]
        return android.graphics.Color.rgb(
            (color.red * 255).toInt(),
            (color.green * 255).toInt(),
            (color.blue * 255).toInt(),
        )
    }

    private fun hex(c: Int) = String.format("#%06X", 0xFFFFFF and c)

    @Test
    fun lightAndDarkActuallyChangeTheBackgroundAndSwitchBack() {
        val dark = mutableStateOf(true)
        rule.setContent {
            WanasTheme(darkTheme = dark.value) {
                WanasDirection {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(LocalWanasColors.current.background)
                            .testTag("theme-probe"),
                    ) {
                        Text("ثيم", color = LocalWanasColors.current.text)
                    }
                }
            }
        }

        val darkBg = bgPixel()
        Log.i(tag, "THEME_SWITCH mode=dark bg=${hex(darkBg)}")

        dark.value = false
        rule.waitForIdle()
        Thread.sleep(400)
        val lightBg = bgPixel()
        Log.i(tag, "THEME_SWITCH mode=light bg=${hex(lightBg)}")

        // الخلفية الداكنة لازم تكون أغمق من الفاتحة بفرق واضح (مش نفس اللون)
        val darkLum = (android.graphics.Color.red(darkBg) + android.graphics.Color.green(darkBg) + android.graphics.Color.blue(darkBg)) / 3
        val lightLum = (android.graphics.Color.red(lightBg) + android.graphics.Color.green(lightBg) + android.graphics.Color.blue(lightBg)) / 3
        Log.i(tag, "THEME_LUMA dark=$darkLum light=$lightLum diff=${lightLum - darkLum}")
        assertTrue("الوضعين لازم يطلعوا لونين مختلفين (داكن ${hex(darkBg)} · فاتح ${hex(lightBg)})", darkBg != lightBg)
        assertTrue("الداكن لازم يكون أغمق فعلًا (dark=$darkLum light=$lightLum)", darkLum < lightLum)

        dark.value = true
        rule.waitForIdle()
        Thread.sleep(400)
        val backBg = bgPixel()
        Log.i(tag, "THEME_RESTORE bg=${hex(backBg)} equal=${backBg == darkBg}")
        assertTrue("الرجوع للوضع الأصلي لازم يرجّع نفس اللون (كان ${hex(backBg)} والمتوقع ${hex(darkBg)})", backBg == darkBg)

        Log.i(tag, "THEME_SWITCH ok=true dark=${hex(darkBg)} light=${hex(lightBg)}")
    }
}
