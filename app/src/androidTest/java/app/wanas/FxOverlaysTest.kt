package app.wanas

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.StoryEffects
import app.wanas.ui.FxOverlays
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.fxParticleCount
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٤٠ — fx-overlays: طبقات الجسيمات بترسم فعلًا فوق الصورة (بكسل)،
 * ومفتاح التأثير هو اللي بيحدد أنهي طبقات تظهر. المكافئ لـ`components/fx-overlays.tsx`.
 */
@RunWith(AndroidJUnit4::class)
class FxOverlaysTest {

    private val tag = "WanasFxOverlays"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun painted(alphaThreshold: Int = 12): Int {
        val bmp = rule.onNodeWithTag("fx-overlays").captureToImage().asAndroidBitmap()
        var n = 0
        var x = 0
        while (x < bmp.width) {
            var y = 0
            while (y < bmp.height) {
                if (Color.alpha(bmp.getPixel(x, y)) > alphaThreshold) n++
                y += 2
            }
            x += 2
        }
        return n
    }

    @Test
    fun theSnowyFilterDrawsSnowParticles() {
        // التأثير اللي فيه ثلج من كتالوج RN
        val snowy = StoryEffects.EFFECTS.firstOrNull { StoryEffects.fx(it.key).contains("snow") }
        assertTrue("مفيش تأثير ثلج في الكتالوج", snowy != null)
        val effect = requireNotNull(snowy)
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black)) {
                        FxOverlays(filter = effect.key, animated = false, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
        rule.waitForIdle()
        val px = painted()
        val kinds = StoryEffects.fx(effect.key)
        val ok = px > 0 && kinds.isNotEmpty()
        Log.i(tag, "FX_OVERLAYS ok=$ok filter=${effect.key} kinds=${kinds.joinToString("+")} painted_px=$px")
        assertTrue("الطبقات مارسمتش ولا بكسل", px > 0)
    }

    @Test
    fun everyParticleKindHasACount() {
        val kinds = listOf("snow", "rain", "dust", "stars", "sparkle", "hearts", "bokeh", "leak", "flare")
        val counts = kinds.associateWith { fxParticleCount(it) }
        val all = counts.values.all { it > 0 }
        Log.i(tag, "FX_OVERLAY_KINDS ok=$all counts=" + counts.entries.joinToString(",") { it.key + ":" + it.value })
        assertTrue("نوع جسيمات بدون عدد", all)
    }

    @Test
    fun aFilterWithoutParticlesDrawsNothing() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black)) {
                        FxOverlays(filter = null, animated = false, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
        rule.waitForIdle()
        val nodes = runCatching {
            rule.onNodeWithTag("fx-overlays").captureToImage()
            true
        }.getOrDefault(false)
        Log.i(tag, "FX_OVERLAYS_EMPTY ok=${!nodes} rendered=$nodes")
        assertTrue("من غير تأثير لسه بيرسم", !nodes)
    }
}
