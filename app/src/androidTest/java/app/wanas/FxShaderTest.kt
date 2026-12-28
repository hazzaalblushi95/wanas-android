package app.wanas

import android.graphics.Bitmap
import android.os.Build
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.ui.FxImage
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/**
 * بند ٥٩٦ (شريحة Skia، الجزء التاني): شيدر `rn/components/fx-canvas.tsx` على الجهاز.
 *
 * بنرسم صورة حمراء بالكامل بشيدر AGSL وبنقرا البكسل:
 *  · تأثير `mono` (مصفوفة satM(0)) لازم يطلّع رمادي — مش أحمر.
 *  · تأثير `invert` لازم يقلب الأحمر سماوي.
 * وبنثبت كمان إن المسار اللي اشتغل فعلاً هو الشيدر (`path=agsl`) مش المسار البديل،
 * عشان الاختبار ما يعدّيش بسبب إن المصفوفة لوحدها عملت الشغل.
 */
@RunWith(AndroidJUnit4::class)
class FxShaderTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasFxShader"

    @Test
    fun theShaderAppliesTheMatrixOnDevice() {
        if (Build.VERSION.SDK_INT < 33) {
            Log.i(tag, "FX_SHADER skipped=api_${Build.VERSION.SDK_INT}_below_33")
            return
        }
        var path = ""
        var filter by mutableStateOf("mono")
        val red = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.RED)
        }
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.size(120.dp).background(Color.Black).testTag("fx")) {
                        FxImage(
                            bitmap = red,
                            filter = filter,
                            strength = 1f,
                            animated = false,
                            modifier = Modifier.fillMaxSize(),
                            onPath = { path = it },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val mono = centerPixel()
        assertEquals("لازم الشيدر هو اللي يشتغل مش المسار البديل", "agsl", path)
        assertTrue(
            "mono لازم يطلّع رمادي (r=${mono.red} g=${mono.green} b=${mono.blue})",
            abs(mono.red - mono.green) < 0.02f && abs(mono.green - mono.blue) < 0.02f,
        )
        // قاعدة (main، ٩:٣٦م): أي تأكيد على بكسل لازم يثبت إن الصورة اتغيّرت — مش إنها بقت
        // لون معيّن. الأسود كان بيعدّي «رمادي»، فبنحط حد أدنى (luminance الأحمر ≈ 0.21).
        assertTrue("mono لازم يبقى رمادي بدرجة luminance مش أسود (r=${mono.red})", mono.red > 0.12f)
        assertTrue("mono مش أحمر (r=${mono.red})", mono.red < 0.35f)

        rule.runOnIdle { filter = "invert" }
        rule.waitForIdle()
        val inv = centerPixel()
        assertTrue(
            "invert لازم يقلب الأحمر سماوي (r=${inv.red} g=${inv.green} b=${inv.blue})",
            inv.red < 0.1f && inv.green > 0.9f && inv.blue > 0.9f,
        )
        Log.i(
            tag,
            "FX_SHADER ok=true api=${Build.VERSION.SDK_INT} path=$path " +
                "mono=${fmt(mono)} invert=${fmt(inv)}",
        )
    }

    @Test
    fun theMatrixFallbackRendersTheSameColours() {
        var path = ""
        var filter by mutableStateOf("mono")
        val red = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.RED)
        }
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.size(120.dp).background(Color.Black).testTag("fx")) {
                        FxImage(
                            bitmap = red,
                            filter = filter,
                            strength = 1f,
                            animated = false,
                            modifier = Modifier.fillMaxSize(),
                            onPath = { path = it },
                            pathOverride = "matrix",
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val mono = centerPixel()
        assertEquals("لازم المسار البديل هو اللي يشتغل", "matrix", path)
        assertTrue(
            "المسار البديل لازم يطلّع رمادي كمان (r=${mono.red} g=${mono.green} b=${mono.blue})",
            abs(mono.red - mono.green) < 0.02f && abs(mono.green - mono.blue) < 0.02f,
        )
        // نفس القاعدة: لازم يكون فيه رسم فعلاً — الأسود مش دليل نجاح
        assertTrue(
            "المسار البديل لازم يرسم فعلاً مش يسيب الشاشة سودة (r=${mono.red})",
            mono.red > 0.12f && mono.red < 0.35f,
        )
        rule.runOnIdle { filter = "invert" }
        rule.waitForIdle()
        val inv = centerPixel()
        assertTrue(
            "المسار البديل لازم يقلب كمان (r=${inv.red} g=${inv.green} b=${inv.blue})",
            inv.red < 0.1f && inv.green > 0.9f && inv.blue > 0.9f,
        )
        Log.i(tag, "FX_FALLBACK ok=true path=matrix mono=${fmt(mono)} invert=${fmt(inv)}")
    }

    private fun centerPixel(): androidx.compose.ui.graphics.Color {
        val map = rule.onNodeWithTag("fx").captureToImage().toPixelMap()
        return map[map.width / 2, map.height / 2]
    }

    private fun fmt(c: androidx.compose.ui.graphics.Color) =
        "(${String.format("%.2f", c.red)},${String.format("%.2f", c.green)},${String.format("%.2f", c.blue)})"
}
