package app.wanas

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.ui.BurstMotion
import app.wanas.ui.BurstShape
import app.wanas.ui.ReactionBurst
import app.wanas.ui.ReactionBursts
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٥٩٦ (شريحة Reanimated/Skia): انفجار التفاعل — `rn/components/reaction-burst-reanimated.tsx`.
 *
 * بنقيس حاجتين مش بنشوف الاسم:
 * ١) جدول الوصفات التسعة بنفس أرقام RN (شكل · حركة · عدد · مسافة · مدة · تأخير) + مدة البند.
 * ٢) **الحركة نفسها**: بنصوّر بكسلات الحاوية في لحظتين على ساعة الاختبار. لازم البكسلات
 *    تتغيّر، ولازم الرسم **ينتشر** (مربع الحبر بيكبر) — مش بس يبان. وفي الآخر بنتأكد
 *    إنه خلص ونادى onDone.
 */
@RunWith(AndroidJUnit4::class)
class ReactionBurstTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasBurst"

    @Test
    fun theNineRecipesAreTheRnOnes() {
        val all = ReactionBursts.ALL
        assertEquals("تسعة تفاعلات", 9, all.size)
        val like = all.getValue("أحببته")
        assertEquals(BurstShape.Heart, like.shape)
        assertEquals(BurstMotion.Rise, like.motion)
        assertEquals(7, like.count)
        assertEquals(100f, like.distance, 0.01f)
        assertEquals(15f, like.size, 0.01f)
        assertEquals(780, like.duration)
        assertEquals(55, like.stagger)
        // RN: max(i*stagger + duration) + 60 = 6*55 + 780 + 60
        assertEquals("مدة الانفجار زي RN", 1170, ReactionBursts.totalMs(like))

        val support = all.getValue("أدعمه")
        assertEquals(BurstShape.Ray, support.shape)
        assertEquals(BurstMotion.Burst, support.motion)
        assertEquals(10, support.count)
        assertEquals(560, support.duration)
        assertEquals(14, support.stagger)
        // RN: 9*14 + 560 + 60
        assertEquals(746, ReactionBursts.totalMs(support))

        val touched = all.getValue("أثر فيّ")
        assertEquals(BurstShape.Ring, touched.shape)
        assertEquals(BurstMotion.Ripple, touched.motion)
        assertEquals(3, touched.count)
        assertEquals(0f, touched.distance, 0.01f)

        val disagree = all.getValue("لا أوافقك الرأي")
        assertEquals(BurstMotion.Drift, disagree.motion)
        assertEquals(6, disagree.count)
        Log.i(tag, "BURST_RECIPES ok=true types=9 like=heart/rise support=ray/burst touched=ring/ripple")
    }

    @Test
    fun theParticlesActuallyMove() {
        rule.mainClock.autoAdvance = false
        var done = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.size(300.dp).background(Color.Black)) {
                        ReactionBurst(
                            type = "مبهر",
                            x = 300f,
                            y = 300f,
                            onDone = { done++ },
                        )
                    }
                }
            }
        }
        rule.mainClock.advanceTimeBy(140)
        val first = rule.onNodeWithTag("reaction-burst").captureToImage().toPixelMap()
        rule.mainClock.advanceTimeBy(300)
        val second = rule.onNodeWithTag("reaction-burst").captureToImage().toPixelMap()

        var diff = 0
        var inkA = 0
        var inkB = 0
        var minX = Int.MAX_VALUE
        var maxX = -1
        var minXA = Int.MAX_VALUE
        var maxXA = -1
        val w = minOf(first.width, second.width)
        val h = minOf(first.height, second.height)
        for (x in 0 until w step 2) {
            for (y in 0 until h step 2) {
                val a = first[x, y]
                val b = second[x, y]
                if (a.red != b.red || a.green != b.green || a.blue != b.blue) diff++
                if (a.alpha > 0.1f && (a.red + a.green + a.blue) > 0.2f) {
                    inkA++
                    if (x < minXA) minXA = x
                    if (x > maxXA) maxXA = x
                }
                if (b.alpha > 0.1f && (b.red + b.green + b.blue) > 0.2f) {
                    inkB++
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                }
            }
        }
        val spreadA = if (maxXA >= 0) maxXA - minXA else 0
        val spreadB = if (maxX >= 0) maxX - minX else 0
        Log.i(
            tag,
            "BURST_MOTION changed_px=$diff inkA=$inkA inkB=$inkB spreadA=$spreadA spreadB=$spreadB " +
                "canvas=${w}x$h",
        )
        assertTrue("لازم يبقى فيه بكسلات مرسومة في اللحظة الأولى (inkA=$inkA)", inkA > 50)
        assertTrue("لازم يبقى فيه بكسلات مرسومة في اللحظة التانية (inkB=$inkB)", inkB > 50)
        assertTrue("الجزيئات لازم تتحرك بين اللحظتين (فرق=$diff)", diff > 200)
        assertTrue(
            "الانفجار لازم ينتشر (spreadA=$spreadA spreadB=$spreadB)",
            spreadB > spreadA,
        )

        rule.mainClock.advanceTimeBy(ReactionBursts.totalMs(ReactionBursts.of("مبهر")).toLong() + 200)
        rule.waitForIdle()
        assertEquals("الانفجار بينادي onDone لما يخلص", 1, done)
        Log.i(tag, "BURST ok=true types=9 motion=1 done=1")
    }
}
