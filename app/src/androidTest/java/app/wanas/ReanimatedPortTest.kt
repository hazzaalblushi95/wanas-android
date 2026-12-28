package app.wanas

import android.util.Log
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.ui.ParallaxHeader
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.ZoomState
import app.wanas.ui.Zoomable
import app.wanas.ui.parallaxScale
import app.wanas.ui.parallaxTranslate
import app.wanas.ui.rememberZoomState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٥٩٦ (شريحة Reanimated): الموضعين اللي فاضلين في `rn/components/post-carousel.tsx`
 * و`rn/components/parallax-scroll-view.tsx`.
 *
 * ١) التكبير: بنعمل إيماءة إصبعين حقيقية على الكومبوزيشن، وبنقيس **الحالة والرسم**:
 *    التكبير زاد، والبكسلات البيضا كبرت، والضغطة المزدوجة رجّعت ووصلت 2.5.
 * ٢) البارالاكس: بنسكرول الشاشة فعليًا وبنقيس **مكان العلامة البيضا في البكسل**،
 *    وبنقارن حركة الهيدر بمسافة السكرول — لازم تطلع ربعها بالحرف.
 */
@RunWith(AndroidJUnit4::class)
class ReanimatedPortTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasReanimated"

    private fun brightInk(map: PixelMap): Int {
        var n = 0
        for (x in 0 until map.width step 2) {
            for (y in 0 until map.height step 2) {
                val p = map[x, y]
                if (p.alpha > 0.5f && p.red > 0.8f && p.green > 0.8f && p.blue > 0.8f) n++
            }
        }
        return n
    }

    private fun brightTop(map: PixelMap): Int {
        for (y in 0 until map.height) {
            for (x in 0 until map.width step 2) {
                val p = map[x, y]
                if (p.alpha > 0.5f && p.red > 0.8f && p.green > 0.8f && p.blue > 0.8f) return y
            }
        }
        return -1
    }

    @Test
    fun pinchAndDoubleTapActuallyZoom() {
        lateinit var state: ZoomState
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.size(300.dp).background(Color.Black).testTag("zoom-host")) {
                        state = rememberZoomState()
                        Zoomable(state, Modifier.fillMaxSize()) {
                            Box(Modifier.align(Alignment.Center).size(40.dp).background(Color.White))
                        }
                    }
                }
            }
        }
        val ink0 = brightInk(rule.onNodeWithTag("zoom-host").captureToImage().toPixelMap())

        rule.onNodeWithTag("zoomable").performTouchInput {
            val c = center
            pinch(
                c - Offset(50f, 0f),
                c - Offset(150f, 0f),
                c + Offset(50f, 0f),
                c + Offset(150f, 0f),
                durationMillis = 300,
            )
        }
        rule.waitForIdle()
        val afterPinch = rule.runOnIdle { state.scale }
        val ink1 = brightInk(rule.onNodeWithTag("zoom-host").captureToImage().toPixelMap())
        assertTrue("التكبير بالإصبعين لازم يكبّر (scale=$afterPinch)", afterPinch > 2f)
        assertTrue("الرسم لازم يكبر مع التكبير (ink0=$ink0 ink1=$ink1)", ink1 > ink0 * 2)

        rule.onNodeWithTag("zoomable").performTouchInput { doubleClick() }
        rule.waitForIdle()
        val afterReset = rule.runOnIdle { state.scale }
        assertTrue("ضغطة مزدوجة وهي مكبّرة بترجّع لـ١ (scale=$afterReset)", afterReset < 1.05f)

        rule.onNodeWithTag("zoomable").performTouchInput { doubleClick() }
        rule.waitForIdle()
        val afterDouble = rule.runOnIdle { state.scale }
        assertEquals("الضغطة المزدوجة بتوصل 2.5 زي RN", 2.5f, afterDouble, 0.05f)

        Log.i(
            tag,
            "ZOOM ok=true pinch=${fmt(afterPinch)} doubletap=${fmt(afterDouble)} reset=${fmt(afterReset)} " +
                "ink=$ink0->$ink1",
        )
    }

    @Test
    fun theHeaderMovesSlowerThanTheScroll() {
        lateinit var scroll: ScrollState
        val headerDp = 200.dp
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    scroll = rememberScrollState()
                    Column(
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                            .verticalScroll(scroll)
                            .testTag("parallax-scroll"),
                    ) {
                        ParallaxHeader(
                            offset = { scroll.value.toFloat() },
                            headerHeight = headerDp,
                        ) {
                            Box(Modifier.fillMaxSize().background(Color(0xFFB00020))) {
                                Box(
                                    Modifier
                                        .padding(start = 24.dp, top = 60.dp)
                                        .size(40.dp)
                                        .background(Color.White),
                                )
                            }
                        }
                        // لازم المحتوى يطول الشاشة، وإلا مفيش سكرول أصلاً (اتقاست offset=0)
                        repeat(16) {
                            Box(Modifier.fillMaxWidth().height(80.dp).background(Color(0xFF102040)))
                        }
                    }
                }
            }
        }
        val headerPx = with(rule.density) { headerDp.toPx() }
        // أرقام RN نفسها عند أطراف المدى
        assertEquals("الهيدر عند -h بيتحرك نص h", -headerPx / 2f, parallaxTranslate(-headerPx, headerPx), 0.01f)
        assertEquals("الهيدر عند ٠ مش متزحزح", 0f, parallaxTranslate(0f, headerPx), 0.01f)
        assertEquals("الهيدر عند h بيتحرك 0.75h", headerPx * 0.75f, parallaxTranslate(headerPx, headerPx), 0.01f)
        assertEquals("السحب لتحت بيكبّر الهيدر لضعفين", 2f, parallaxScale(-headerPx, headerPx), 0.01f)
        assertEquals("بعد ما تسكرول التكبير ١", 1f, parallaxScale(headerPx, headerPx), 0.01f)

        val before = brightTop(rule.onNodeWithTag("parallax-scroll").captureToImage().toPixelMap())
        assertTrue("لازم العلامة البيضا تبان قبل السكرول (top=$before)", before >= 0)

        rule.onNodeWithTag("parallax-scroll").performTouchInput {
            swipeUp(startY = centerY + 120f, endY = centerY - 120f, durationMillis = 300)
        }
        rule.waitForIdle()
        val offset = rule.runOnIdle { scroll.value.toFloat() }
        val after = brightTop(rule.onNodeWithTag("parallax-scroll").captureToImage().toPixelMap())
        assertTrue("لازم السكرول يحصل (offset=$offset)", offset > 40f)
        assertTrue("لازم العلامة تفضل باينة بعد السكرول (top=$after)", after >= 0)

        val translate = parallaxTranslate(offset, headerPx)
        val expectedShift = offset - translate
        val actualShift = (before - after).toFloat()
        Log.i(
            tag,
            "PARALLAX ok=true offset=${fmt(offset)} translate=${fmt(translate)} " +
                "scale=${fmt(parallaxScale(offset, headerPx))} expected=${fmt(expectedShift)} actual=${fmt(actualShift)}",
        )
        assertTrue(
            "الهيدر لازم يتحرك أبطأ من المحتوى (actual=$actualShift offset=$offset)",
            actualShift < offset * 0.6f,
        )
        assertEquals("حركة الهيدر لازم تساوي ربع مسافة السكرول", expectedShift, actualShift, 8f)
    }

    private fun fmt(v: Float) = String.format("%.2f", v)
}
