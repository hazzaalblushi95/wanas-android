package app.wanas

import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.ui.WanasMotion
import app.wanas.ui.wanasTween
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٨: مدد الحركة ٢٠٠ / ٢٥٠ / ١٥٠ms.
 *
 * الاختبار بيقيس المدة فعلًا مش بيقرا ثابت: بيشغّل حركة بـ200ms وبيقيس القيمة
 * في نص الطريق وفي آخره، بالساعة الافتراضية بتاعة كومبوز.
 */
@RunWith(AndroidJUnit4::class)
class MotionTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasMotion"

    @Test
    fun theThreeDurationsAreTheSpec() {
        Log.i(tag, "MOTION_FAST_MS=${WanasMotion.Fast}")
        Log.i(tag, "MOTION_BASE_MS=${WanasMotion.Base}")
        Log.i(tag, "MOTION_SHEET_MS=${WanasMotion.Sheet}")
        assertEquals(150, WanasMotion.Fast)
        assertEquals(200, WanasMotion.Base)
        assertEquals(250, WanasMotion.Sheet)
        Log.i(tag, "MOTION_SPEC ok=true")
    }

    @Test
    fun theBaseTweenReallyTakes200ms() {
        var go by mutableStateOf(false)
        var seen = 0f

        rule.mainClock.autoAdvance = false
        rule.setContent {
            val v by animateFloatAsState(
                targetValue = if (go) 1f else 0f,
                animationSpec = wanasTween(WanasMotion.Base),
                label = "probe",
            )
            seen = v
            Box(Modifier.size(1.dp))
        }
        rule.mainClock.advanceTimeByFrame()

        go = true
        rule.mainClock.advanceTimeBy(100)
        val at100 = seen
        rule.mainClock.advanceTimeBy(100)
        val at200 = seen

        Log.i(tag, "MOTION_AT_100MS=$at100")
        Log.i(tag, "MOTION_AT_200MS=$at200")

        // بعد ١٠٠ms الحركة لسه في النص، وبعد ٢٠٠ms خلصت
        assertTrue("at 100ms the tween is still running: $at100", at100 > 0.05f && at100 < 0.999f)
        assertEquals(1f, at200, 0.001f)
        Log.i(tag, "MOTION_TWEEN_MEASURED ok=true ms=${WanasMotion.Base}")
    }
}
