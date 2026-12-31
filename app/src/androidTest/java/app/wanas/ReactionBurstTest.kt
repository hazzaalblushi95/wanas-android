package app.wanas

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.ui.BurstMotion
import app.wanas.ui.BurstShape
import app.wanas.ui.ReactionBurst
import app.wanas.ui.ReactionBursts
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.json.JSONObject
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

    private fun hex(c: Color) = String.format(java.util.Locale.US, "%06X", c.toArgb() and 0xFFFFFF)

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

    /**
     * نفس الجدول بس مقارنة **بملف اتولّد من RN** (`scripts/gen_reaction_burst_fixture.py`)،
     * مش أرقام مكتوبة بالإيد: ٩ وصفات × ٨ حقول + ١١ ثابت من `Particle`/`Halo`/`CalmBurst`.
     */
    @Test
    fun theNineRecipesMatchTheGeneratedRnFile() {
        val rn = JSONObject(
            InstrumentationRegistry.getInstrumentation().context.assets
                .open("reaction_burst_rn.json").bufferedReader().use { it.readText() },
        )
        val recipes = rn.getJSONObject("recipes")
        assertEquals("٩ وصفات في ملف RN", 9, recipes.length())
        assertEquals("٩ وصفات في الكود", 9, ReactionBursts.ALL.size)
        var fields = 0
        recipes.keys().forEach { name ->
            val r = recipes.getJSONObject(name)
            val mine = ReactionBursts.ALL[name] ?: error("ناقص في الكود: $name")
            assertEquals("شكل $name", r.getString("shape").lowercase(), mine.shape.name.lowercase())
            assertEquals("حركة $name", r.getString("motion").lowercase(), mine.motion.name.lowercase())
            val colors = r.getJSONArray("colors")
            assertEquals("عدد ألوان $name", 3, colors.length())
            for (i in 0 until colors.length()) {
                assertEquals(
                    "لون $name #$i",
                    colors.getString(i).removePrefix("#").uppercase(),
                    hex(mine.colors[i]),
                )
            }
            assertEquals("عدد $name", r.getInt("count"), mine.count)
            assertEquals("مسافة $name", r.getDouble("distance").toFloat(), mine.distance, 0.01f)
            assertEquals("حجم $name", r.getDouble("size").toFloat(), mine.size, 0.01f)
            assertEquals("مدة $name", r.getInt("duration"), mine.duration)
            assertEquals("تأخير $name", r.getInt("stagger"), mine.stagger)
            fields += 8
        }
        assertEquals("إزاحة المجموع زي RN", rn.getInt("totalOffset"), ReactionBursts.TOTAL_OFFSET_MS)
        assertEquals("مدة الهالة زي RN", rn.getInt("haloMs"), ReactionBursts.HALO_MS)
        assertEquals("مدة النقطة الناعمة زي RN", rn.getInt("calmMs"), ReactionBursts.CALM_MS)
        assertEquals("مجموع نسخة تقليل الحركة زي RN", rn.getInt("reducedTotalMs"), ReactionBursts.REDUCED_MS)
        val lane = rn.getJSONObject("laneMul")
        assertEquals("laneMul bounce", lane.getDouble("bounce").toFloat(), ReactionBursts.LANE_MUL_BOUNCE, 0.001f)
        assertEquals("laneMul drift", lane.getDouble("drift").toFloat(), ReactionBursts.LANE_MUL_DRIFT, 0.001f)
        assertEquals("laneMul default", lane.getDouble("default").toFloat(), ReactionBursts.LANE_MUL_DEFAULT, 0.001f)
        val spin = rn.getJSONObject("spin")
        assertEquals("spin base", spin.getInt("base").toFloat(), ReactionBursts.SPIN_BASE, 0.001f)
        assertEquals("spin step", spin.getInt("step").toFloat(), ReactionBursts.SPIN_STEP, 0.001f)
        val launch = rn.getJSONObject("launch")
        assertEquals("launch min", launch.getDouble("min").toFloat(), ReactionBursts.LAUNCH_MIN, 0.001f)
        assertEquals("launch span", launch.getDouble("span").toFloat(), ReactionBursts.LAUNCH_SPAN, 0.001f)
        Log.i(tag, "BURST_RECIPES_FILE ok=true recipes=9 fields=$fields constants=11")
    }
}
