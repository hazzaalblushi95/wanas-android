package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.DownloadItem
import app.wanas.data.DownloadProgress
import app.wanas.ui.DownloadBar
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٣٢ — مكوّن download-bar: شريط عائم فيه نسبة وحجم حقيقيين + إلغاء،
 * وبعد الخلاص «تم الحفظ» + افتح + إغلاق. المكافئ لـ`components/download-bar.tsx`.
 */
@RunWith(AndroidJUnit4::class)
class DownloadBarTest {

    private val tag = "WanasDownloadBar"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun clean() {
        DownloadProgress.setForTest(emptyList())
    }

    @Test
    fun theBarShowsRunningDoneAndCanceled() {
        DownloadProgress.setForTest(
            listOf(
                DownloadItem(id = 1L, label = "ونس.mp4", received = 420_000L, total = 1_000_000L, status = "running"),
                DownloadItem(id = 2L, label = "تاني.mp4", received = 900L, total = 900L, status = "done"),
                DownloadItem(id = 3L, label = "تالت.mp4", status = "canceled"),
            ),
        )
        rule.setContent { WanasTheme { WanasDirection { DownloadBar() } } }
        rule.waitForIdle()

        val cards = rule.onAllNodesWithTag("download-card-1").fetchSemanticsNodes().size +
            rule.onAllNodesWithTag("download-card-2").fetchSemanticsNodes().size +
            rule.onAllNodesWithTag("download-card-3").fetchSemanticsNodes().size
        val fill = rule.onAllNodesWithTag("download-fill-1").fetchSemanticsNodes().size
        val cancel = rule.onAllNodesWithTag("download-cancel-1").fetchSemanticsNodes().size
        val open = rule.onAllNodesWithTag("download-open-2").fetchSemanticsNodes().size
        val close = rule.onAllNodesWithTag("download-close-2").fetchSemanticsNodes().size

        // إلغاء حقيقي بيغيّر الحالة
        rule.onNodeWithTag("download-cancel-1").performClick()
        rule.waitForIdle()
        val canceled = DownloadProgress.items.first { it.id == 1L }.status
        // إغلاق بيشيل الكارت
        rule.onNodeWithTag("download-close-2").performClick()
        rule.waitForIdle()
        val left = DownloadProgress.items.none { it.id == 2L }

        val ok = cards == 3 && fill == 1 && cancel == 1 && open == 1 && close == 1 && canceled == "canceled" && left
        Log.i(tag, "DOWNLOAD_BAR ok=$ok cards=$cards fill=$fill cancel=$cancel open=$open close=$close canceled=$canceled dismissed=$left")
        assertEquals(3, cards)
        assertEquals("canceled", canceled)
        assertTrue("الإغلاق ماشال الكارت", left)
        assertTrue(ok)
    }

    @Test
    fun theBarDisappearsWhenThereIsNothingToDownload() {
        DownloadProgress.setForTest(emptyList())
        rule.setContent { WanasTheme { WanasDirection { DownloadBar() } } }
        rule.waitForIdle()
        val bars = rule.onAllNodesWithTag("download-bar").fetchSemanticsNodes().size
        Log.i(tag, "DOWNLOAD_BAR_EMPTY ok=${bars == 0} bars=$bars")
        assertEquals(0, bars)
    }
}
