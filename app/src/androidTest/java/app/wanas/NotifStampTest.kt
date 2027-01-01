package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.ui.NOTIF_STAMPS
import app.wanas.ui.NotifStamp
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٦٧ — مكوّن notif-stamp: ١٧ نوع، لكل نوع شكل ولون وأيقونة، واللي مش معروف بيرجع لـsystem.
 * الدليل بكسل: بنقرا لون الشكل من الصورة نفسها لكل ختم.
 */
@RunWith(AndroidJUnit4::class)
class NotifStampTest {

    private val tag = "WanasNotifStamp"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun everyNotificationKindDrawsItsOwnStamp() {
        val kinds = NOTIF_STAMPS.keys.toList()
        assertEquals(17, kinds.size)
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Column {
                        kinds.chunked(6).forEach { row ->
                            Row {
                                row.forEach { k -> NotifStamp(kind = k, size = 44.dp) }
                            }
                        }
                        // نوع مش معروف → system
                        NotifStamp(kind = "حاجة_مش_موجودة", size = 44.dp)
                    }
                }
            }
        }
        rule.waitForIdle()
        val nodes = rule.onAllNodesWithTag("notif-stamp").fetchSemanticsNodes()
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        val colors = nodes.map { n ->
            val cx = n.boundsInRoot.center.x.toInt()
            val cy = n.boundsInRoot.center.y.toInt()
            val d = (n.size.width / 2 * 0.62f).toInt()
            // نقطة برة الأيقونة البيضا وجوه الشكل
            runCatching { bmp.getPixel(cx + d, cy) }.getOrDefault(0)
        }
        val distinct = colors.distinct().size
        val ok = nodes.size == 18 && distinct >= 8
        Log.i(
            tag,
            "NOTIF_STAMP ok=$ok kinds=${kinds.size} drawn=${nodes.size} colors=$distinct",
        )
        assertEquals(18, nodes.size)
        assertTrue("ألوان الأختام قليلة: $distinct", distinct >= 8)
    }
}
