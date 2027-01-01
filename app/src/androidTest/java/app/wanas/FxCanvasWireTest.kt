package app.wanas

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.StoryEffects
import app.wanas.ui.MediaFilterStrip
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٣٩ — fx-canvas: الشريدر بيرسم فعلًا (بكسل)، وشريط الفلاتر متوصل ومختار بيتغيّر.
 * المكافئ لـ`components/fx-canvas.tsx` + `media-filters.tsx`.
 */
@RunWith(AndroidJUnit4::class)
class FxCanvasWireTest {

    private val tag = "WanasFxWire"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    /** صورة اختبار: نص أحمر على أزرق — أي مؤثّر بيغيّر بكسلاتها. */
    private fun sample(): Bitmap {
        val b = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawColor(Color.rgb(20, 40, 200))
        c.drawRect(20f, 20f, 100f, 100f, Paint().apply { color = Color.rgb(230, 40, 40) })
        return b
    }

    @Test
    fun theFilterStripRendersTheRealShader() {
        var picked = "mono"
        var strength = 1f
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    MediaFilterStrip(
                        bitmap = sample(),
                        selected = picked,
                        strength = strength,
                        onSelect = { picked = it },
                        onStrength = { strength = it },
                        animated = false,
                    )
                }
            }
        }
        rule.waitForIdle()
        val groups = StoryEffects.GROUPS.size
        val effects = StoryEffects.EFFECTS.size
        // المعاينة اترسمت
        val preview = rule.onAllNodesWithTag("fx-image").fetchSemanticsNodes().isNotEmpty()
        // اختيار تأثير تاني من الشريط
        val target = StoryEffects.EFFECTS.first { it.key != picked }
        rule.onNodeWithTag("fx-effect-" + target.key).performClick()
        rule.waitForIdle()
        // بكسل المعاينة اتغيّر عن الأصل (الشيدر شغال)
        val bmp = rule.onNodeWithTag("fx-image").captureToImage().asAndroidBitmap()
        val px = bmp.getPixel(bmp.width / 2, bmp.height / 2)
        val srcPx = sample().getPixel(60, 60)
        val changed = px != srcPx
        val ok = preview && groups == 10 && effects >= 60 && picked == target.key && changed
        Log.i(
            tag,
            "FX_CANVAS ok=$ok groups=$groups effects=$effects preview=$preview picked=${picked} " +
                "pixel_changed=$changed src=#${Integer.toHexString(srcPx)} got=#${Integer.toHexString(px)}",
        )
        assertEquals(10, groups)
        assertTrue("المعاينة مش ظاهرة", preview)
        assertTrue("البكسل ماتغيّرش — الشيدر مش بيرسم", changed)
    }
}
