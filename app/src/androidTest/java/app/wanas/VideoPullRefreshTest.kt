package app.wanas

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.ui.VideoPullRefresh
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٤١ (شريحة ٤): السحب للتحديث — الحركة نفسها مش وجود الـcomposable.
 *
 * الاختبار بيرسم **نفس المضيف** اللي التبويب بيستخدمه (`VideoPullRefresh`) حوالين
 * `VerticalPager` زي الإنتاج، ويسحب بإصبعه من فوق لتحت، ويتأكد إن `onRefresh` نادى.
 */
@RunWith(AndroidJUnit4::class)
class VideoPullRefreshTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasVideoPull"

    @Test
    fun aRealSwipeDownTriggersTheRefresh() {
        var fired by mutableStateOf(false)
        var refreshing by mutableStateOf(false)

        rule.setContent {
            WanasTheme {
                VideoPullRefresh(
                    refreshing = refreshing,
                    onRefresh = {
                        fired = true
                        refreshing = true
                        Log.i(tag, "VIDEO_PULL_REFRESH onRefresh called")
                    },
                ) {
                    // نفس المكوّن اللي في الإنتاج: pager رأسي
                    val pager = rememberPagerState(pageCount = { 3 })
                    VerticalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                        Box(Modifier.fillMaxSize().background(Color.Black)) {
                            Text("فيديو ${page + 1}")
                        }
                    }
                }
            }
        }
        rule.waitForIdle()

        // سحب حقيقي من فوق لتحت
        rule.onNodeWithTag("video-pull").performTouchInput {
            swipeDown(startY = 10f, endY = height * 0.85f, durationMillis = 500)
        }

        val ok = runCatching {
            rule.waitUntil(10_000) { fired }
            true
        }.getOrDefault(false)

        Log.i(tag, "VIDEO_PULL_REFRESH ok=$ok fired=$fired")
        assertTrue("السحب لتحت لازم يشغّل التحديث", ok)
        Log.i(tag, "VIDEO_PULL_REFRESH ok=true gesture=swipeDown")
    }
}
