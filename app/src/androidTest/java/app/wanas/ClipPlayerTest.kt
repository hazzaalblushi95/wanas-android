package app.wanas

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.ClipChrome
import app.wanas.data.ClipGeometry
import app.wanas.ui.ClipPlayerScreen
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٣٠: مشغّل اللقطات — `rn/components/clip-player.tsx` + `clip-geometry.ts`.
 *
 * الهندسة والقرارات بتتقارن بفيكستشر متولّد بتشغيل ملف RN نفسه بـnode،
 * والواجهة بتتقاس بالحجم والبكسل واللمس.
 */
@RunWith(AndroidJUnit4::class)
class ClipPlayerTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasClipPlayer"

    private fun fixture(): JSONObject {
        val c = InstrumentationRegistry.getInstrumentation().context
        return JSONObject(c.assets.open("clip_geometry_rn.json").bufferedReader().use { it.readText() })
    }

    @Test
    fun theReelBoxMatchesRnOnEveryScreen() {
        val f = fixture()
        assertEquals("نسبة أقصى ارتفاع", f.getDouble("maxHeightRatio"), ClipGeometry.REEL_MAX_HEIGHT_RATIO, 0.0001)
        val boxes = f.getJSONArray("boxes")
        var checked = 0
        for (i in 0 until boxes.length()) {
            val b = boxes.getJSONObject(i)
            val got = ClipGeometry.reelBox(b.getDouble("w"), b.getDouble("h"), b.getBoolean("portrait"))
            assertEquals("عرض ${b.getDouble("w")}x${b.getDouble("h")} portrait=${b.getBoolean("portrait")}", b.getDouble("width"), got.width, 0.001)
            assertEquals("ارتفاع ${b.getDouble("w")}x${b.getDouble("h")} portrait=${b.getBoolean("portrait")}", b.getDouble("height"), got.height, 0.001)
            checked++
        }
        // ارتفاع الريل عمره ما يعدّي ٧٨٪ من الشاشة
        val tall = ClipGeometry.reelBox(400.0, 900.0, true)
        assertTrue("الارتفاع محدود بـ٧٨٪", tall.height <= 900 * ClipGeometry.REEL_MAX_HEIGHT_RATIO + 0.001)
        Log.i(tag, "CLIP_GEOMETRY ok=true boxes=$checked ratio=${ClipGeometry.REEL_MAX_HEIGHT_RATIO}")
    }

    @Test
    fun theSwipeDecisionAndReleaseMatchRn() {
        val f = fixture()
        val swipes = f.getJSONArray("swipes")
        for (i in 0 until swipes.length()) {
            val s = swipes.getJSONObject(i)
            val got = ClipGeometry.swipeDecision(s.getDouble("dy"), s.getDouble("vy"), s.getDouble("h"))
            val want = when (s.getString("decision")) {
                "next" -> ClipGeometry.Swipe.Next
                "prev" -> ClipGeometry.Swipe.Prev
                else -> ClipGeometry.Swipe.Stay
            }
            assertEquals("قرار السحب dy=${s.getDouble("dy")} vy=${s.getDouble("vy")} h=${s.getDouble("h")}", want, got)
        }
        val releases = f.getJSONArray("releases")
        for (i in 0 until releases.length()) {
            val r = releases.getJSONObject(i)
            val got = ClipGeometry.releaseDuration(r.getDouble("h"), r.getDouble("dy"), r.getDouble("vy"))
            assertEquals("مدة الحركة h=${r.getDouble("h")} dy=${r.getDouble("dy")} vy=${r.getDouble("vy")}", r.getInt("ms"), got)
            assertTrue("المدة بين ١٤٠ و٣٢٠", got in 140..320)
        }
        Log.i(tag, "CLIP_SWIPE ok=true swipes=${swipes.length()} releases=${releases.length()} min=140 max=320")
    }

    @Test
    fun theChromeFollowsTheRnRules() {
        var s = ClipChrome.State()
        assertTrue("الأزرار ظاهرة في الأول", ClipChrome.showChrome(s))
        s = ClipChrome.tap(s)
        assertTrue("ضغطة = إيقاف", !s.playing)
        assertTrue("الأزرار لسه ظاهرة", ClipChrome.showChrome(s))
        s = ClipChrome.tap(s)
        assertTrue("ضغطة تانية = تشغيل", s.playing)

        s = ClipChrome.startPurity(s)
        assertTrue("وضع الصفاء بيخفي الأزرار", !ClipChrome.showChrome(s))
        s = ClipChrome.tap(s)
        assertTrue("ضغطة في الصفاء بترجّع الأزرار", ClipChrome.showChrome(s))

        s = ClipChrome.toggleImmersive(s)
        assertTrue("ملء الشاشة بيخفي الأزرار", !ClipChrome.showChrome(s))
        s = ClipChrome.tap(s)
        assertTrue("لمسة في ملء الشاشة بتظهر الأزرار", ClipChrome.showChrome(s))
        s = ClipChrome.tap(s)
        assertTrue("لمسة تانية بتخفيها", !ClipChrome.showChrome(s))
        s = ClipChrome.toggleImmersive(s)
        assertTrue("الخروج من ملء الشاشة بيرجّع الأزرار", ClipChrome.showChrome(s))

        assertEquals("سرعة ١ → ١٫٥", 1.5f, ClipChrome.cycleSpeed(1f), 0.001f)
        assertEquals("سرعة ١٫٥ → ٢", 2f, ClipChrome.cycleSpeed(1.5f), 0.001f)
        assertEquals("سرعة ٢ → ٠٫٥", 0.5f, ClipChrome.cycleSpeed(2f), 0.001f)
        assertEquals("سرعة ٠٫٥ → ١", 1f, ClipChrome.cycleSpeed(0.5f), 0.001f)

        assertEquals("رجوع ١٠ ثواني", 0L, ClipChrome.skip(4_000L, 30_000L, -10_000L))
        assertEquals("تقديم ١٠ ثواني", 14_000L, ClipChrome.skip(4_000L, 30_000L, 10_000L))
        assertEquals("التقديم بيتحدد بالمدة", 30_000L, ClipChrome.skip(25_000L, 30_000L, 10_000L))
        assertEquals("نص الشريط", 0.5f, ClipChrome.seekRatio(15_000L, 30_000L), 0.001f)
        assertEquals("مفيش مدة = صفر", 0f, ClipChrome.seekRatio(5_000L, 0L), 0.001f)
        assertEquals("لمسة على النص", 15_000L, ClipChrome.seekTo(30_000L, 0.5f))
        assertEquals("صيغة الوقت", "02:05", ClipChrome.fmt(125.7))
        assertEquals("صيغة الصفر", "00:00", ClipChrome.fmt(0.0))
        Log.i(tag, "CLIP_CHROME ok=true purity=1 immersive=1 speeds=4 skip=3 fmt=2")
    }

    @Test
    fun thePlayerDrawsAtTheReelBoxAndHidesItsChrome() {
        val dm = InstrumentationRegistry.getInstrumentation().targetContext.resources.displayMetrics
        val show = mutableStateOf(false)
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize().background(Color.White).testTag("clip-under")) {
                        if (show.value) {
                            ClipPlayerScreen(
                                uri = "https://example.invalid/clip.mp4",
                                title = "لقطة تجريبية",
                                authorName = "ونس",
                                onClose = {},
                            )
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        Thread.sleep(300)
        val before = rule.onNodeWithTag("clip-under").captureToImage().asAndroidBitmap()

        show.value = true
        rule.waitForIdle()
        Thread.sleep(700)

        val box = rule.onNodeWithTag("clip-box", useUnmergedTree = true)
        box.assertExists()
        val b = box.getUnclippedBoundsInRoot()
        val wDp = (b.right - b.left).value
        val hDp = (b.bottom - b.top).value
        val expect = ClipGeometry.reelBox(dm.widthPixels / dm.density.toDouble(), dm.heightPixels / dm.density.toDouble(), true)
        assertEquals("عرض اللقطة زي RN", expect.width.toFloat(), wDp, 2f)
        assertEquals("ارتفاع اللقطة زي RN", expect.height.toFloat(), hDp, 2f)

        val after = rule.onNodeWithTag("clip-under").captureToImage().asAndroidBitmap()
        var changed = 0
        if (before.width == after.width && before.height == after.height) {
            val pa = IntArray(before.width * before.height)
            val pb = IntArray(after.width * after.height)
            before.getPixels(pa, 0, before.width, 0, 0, before.width, before.height)
            after.getPixels(pb, 0, after.width, 0, 0, after.width, after.height)
            for (i in pa.indices) if (pa[i] != pb[i]) changed++
        }
        val total = before.width * before.height
        assertTrue("المشغّل لازم يغيّر الشكل (فرق=$changed من $total)", changed > total / 10)
        assertEquals("الأزرار ظاهرة", 1, rule.onAllNodesWithTag("clip-chrome", useUnmergedTree = true).fetchSemanticsNodes().size)

        // مقاس ١٦:٩ بيغيّر الصندوق
        rule.onNodeWithTag("clip-aspect", useUnmergedTree = true).performClick()
        rule.waitForIdle()
        Thread.sleep(300)
        val b2 = rule.onNodeWithTag("clip-box", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val h2 = (b2.bottom - b2.top).value
        val expectL = ClipGeometry.reelBox(dm.widthPixels / dm.density.toDouble(), dm.heightPixels / dm.density.toDouble(), false)
        assertEquals("ارتفاع ١٦:٩ زي RN", expectL.height.toFloat(), h2, 2f)
        assertTrue("١٦:٩ أقصر من ٩:١٦", h2 < hDp)

        // ملء الشاشة بيخفي الأزرار
        rule.onNodeWithTag("clip-immersive", useUnmergedTree = true).performClick()
        rule.waitForIdle()
        Thread.sleep(200)
        assertEquals("ملء الشاشة بيخفي الأزرار", 0, rule.onAllNodesWithTag("clip-chrome", useUnmergedTree = true).fetchSemanticsNodes().size)
        Log.i(tag, "CLIP_RENDER ok=true w=$wDp h=$hDp landscape=$h2 changed=$changed total=$total chrome=1 hidden=1")
    }
}
