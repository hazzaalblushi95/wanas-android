package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.FeedPost
import app.wanas.data.Haptics
import app.wanas.ui.PostCard
import app.wanas.ui.TasbihScreen
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٨١ الاهتزاز — الدليل على اللي في إيدنا: **النداء**.
 *
 * التنفيذ الفيزيائي بيحصل في النظام (Vibrator) ومش بيتشاف على محاكي، فالفحص بيحقن
 * نسخة تسجيلية في `Haptics.injected` ويقيس:
 *  • ضغطة السبحة بتنادي `tap()` بعدد الضغطات.
 *  • المسارات اللي مافيهاش اهتزاز (اختيار الهدف) مابتزيدش العدّاد.
 *  • اختيار تفاعل من كبسولة المنشور بينادي `select()`.
 *
 * الماركر: HAPTICS calls=tap:N,select:M ok=true
 */
@RunWith(AndroidJUnit4::class)
class HapticsCallsTest {

    private val tag = "WanasHapticsCalls"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private class Recorder : Haptics.Api {
        var tap = 0
        var select = 0
        var impact = 0
        override fun tap() { tap++ }
        override fun select() { select++ }
        override fun impact() { impact++ }
    }

    private val rec = Recorder()

    @After
    fun clearInjection() {
        Haptics.injected = null
        Log.i(tag, "HAPTICS_CLEAN injected=null")
    }

    private fun post() = FeedPost(
        id = "haptics-post",
        authorName = "ونس",
        authorUsername = "wanas",
        verified = false,
        body = "منشور للتست",
        mediaType = null,
        mediaPath = null,
        mediaUrl = null,
        likes = 0,
        comments = 0,
        createdAt = null,
    )

    @Test
    fun theTasbihCallsTapAndTheTargetChipDoesNot() {
        Haptics.injected = rec
        rule.setContent { WanasTheme { WanasDirection { TasbihScreen(onBack = {}) } } }
        rule.waitForIdle()

        val counter = rule.onAllNodes(hasContentDescription("عدّ", substring = true)).fetchSemanticsNodes().size
        assertTrue("زرار العدّ لازم يكون موجود", counter >= 1)

        repeat(3) {
            rule.onNode(hasContentDescription("عدّ", substring = true)).performClick()
            rule.waitForIdle()
        }
        val afterTaps = rec.tap
        Log.i(tag, "HAPTICS tasbih taps=$afterTaps select=${rec.select}")
        assertTrue("كل ضغطة على السبحة لازم تنادي tap() (كان $afterTaps لـ٣ ضغطات)", afterTaps == 3)

        // اختيار الهدف مش اهتزاز — العدّاد مايزيدش
        val targets = rule.onAllNodes(hasContentDescription("هدف ", substring = true)).fetchSemanticsNodes().size
        if (targets > 0) {
            rule.onAllNodes(hasContentDescription("هدف ", substring = true))[0].performClick()
            rule.waitForIdle()
        }
        Log.i(tag, "HAPTICS after_target taps=${rec.tap} targets=$targets")
        assertTrue("اختيار الهدف مش المفروض يهزّ (كان ${rec.tap})", rec.tap == afterTaps)
        assertTrue("السبحة مش بتنادي select()", rec.select == 0)
        Log.i(tag, "HAPTICS calls=tap:${rec.tap},select:${rec.select} ok=true")
    }

    @Test
    fun choosingAReactionCallsSelect() {
        Haptics.injected = rec
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    PostCard(post = post(), counts = emptyMap(), mine = null)
                }
            }
        }
        rule.waitForIdle()

        rule.onNode(hasContentDescription("زر التفاعل", substring = true)).performTouchInput { longClick() }
        rule.waitForIdle()
        val picker = rule.onAllNodes(hasTestTag("reaction-picker")).fetchSemanticsNodes().size
        Log.i(tag, "HAPTICS picker_open=$picker")
        assertTrue("الضغط المطوّل لازم يفتح كبسولة التفاعل", picker >= 1)

        rule.onNode(hasTestTag("reaction-picker")).performTouchInput {
            down(center)
            up()
        }
        rule.waitForIdle()
        Log.i(tag, "HAPTICS select=${rec.select} tap=${rec.tap}")
        assertTrue("اختيار تفاعل لازم ينادي select() (كان ${rec.select})", rec.select >= 1)
        Log.i(tag, "HAPTICS calls=tap:${rec.tap},select:${rec.select} ok=true")
    }
}
