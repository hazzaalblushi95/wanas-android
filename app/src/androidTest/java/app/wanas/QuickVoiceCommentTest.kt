package app.wanas

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import app.wanas.data.QuickVoiceComment
import app.wanas.ui.QuickVoiceCommentSheet
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** بند ٨٢ — تعليق صوتي سريع: مؤقّت mm:ss، أقصى ٦٠ ثانية، وشيت فيه ميكروفون/سلة/إرسال. */
class QuickVoiceCommentTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasQuickVoice"

    @Test
    fun theLimitsAndTheTimerMatchReactNative() {
        val zero = QuickVoiceComment.formatTime(0)
        val sixty = QuickVoiceComment.formatTime(60)
        val sixtyFive = QuickVoiceComment.formatTime(65)
        val max = QuickVoiceComment.MAX_SECONDS
        val min = QuickVoiceComment.MIN_SECONDS
        val noSend = QuickVoiceComment.canSend(0)
        val canSend = QuickVoiceComment.canSend(1)
        val stopBefore = QuickVoiceComment.shouldAutoStop(59)
        val stopAt = QuickVoiceComment.shouldAutoStop(60)
        val name = QuickVoiceComment.fileName(1767000000000L)
        val ok = zero == "00:00" && sixty == "01:00" && sixtyFive == "01:05" &&
            max == 60 && min == 1 && !noSend && canSend && !stopBefore && stopAt &&
            QuickVoiceComment.MIME == "audio/mp4" && name.startsWith("comment-") && name.endsWith(".m4a") &&
            QuickVoiceComment.note(false, false) == "اضغط الميكروفون وابدأ، أقصى مدة دقيقة." &&
            QuickVoiceComment.note(true, false) == "بتسجّل… اضغط إرسال أو سلة" &&
            QuickVoiceComment.note(true, true) == "بنبعت…"
        Log.i(
            tag,
            "QUICKVOICE_RULES ok=$ok zero=$zero sixty=$sixty sixtyfive=$sixtyFive max=$max min=$min can_send_0=$noSend can_send_1=$canSend stop59=$stopBefore stop60=$stopAt name=$name",
        )
        assertEquals("00:00", zero)
        assertEquals("01:00", sixty)
        assertEquals("01:05", sixtyFive)
        assertEquals(60, max)
        assertTrue(!noSend && canSend && !stopBefore && stopAt && ok)
    }

    @Test
    fun theSheetShowsTheTitleTheTimerAndTheMic() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        QuickVoiceCommentSheet(recording = false, seconds = 0, sending = false)
                    }
                }
            }
        }
        rule.waitForIdle()
        val sheet = rule.onAllNodesWithTag("quickvoice-sheet").fetchSemanticsNodes().size
        val title = rule.onAllNodesWithTag("quickvoice-title", useUnmergedTree = true).fetchSemanticsNodes().size
        val time = rule.onAllNodesWithTag("quickvoice-time", useUnmergedTree = true).fetchSemanticsNodes().size
        val mic = rule.onAllNodesWithTag("quickvoice-mic", useUnmergedTree = true).fetchSemanticsNodes().size
        val note = rule.onAllNodesWithTag("quickvoice-note", useUnmergedTree = true).fetchSemanticsNodes().size
        val send = rule.onAllNodesWithTag("quickvoice-send", useUnmergedTree = true).fetchSemanticsNodes().size
        val trash = rule.onAllNodesWithTag("quickvoice-trash", useUnmergedTree = true).fetchSemanticsNodes().size
        val ok = sheet == 1 && title == 1 && time == 1 && mic == 1 && note == 1 && send == 0 && trash == 0
        Log.i(tag, "QUICKVOICE_SHEET ok=$ok sheet=$sheet title=$title time=$time mic=$mic note=$note send=$send trash=$trash")
        assertEquals(1, sheet)
        assertEquals(1, title)
        assertEquals(1, time)
        assertEquals(1, mic)
        assertEquals(1, note)
        assertEquals(0, send)
        assertEquals(0, trash)
    }

    @Test
    fun theRecordingStateSwapsTheMicForTrashAndSend() {
        val recording = mutableStateOf(false)
        val sending = mutableStateOf(false)
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        QuickVoiceCommentSheet(
                            recording = recording.value,
                            seconds = 7,
                            sending = sending.value,
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val micIdle = rule.onAllNodesWithTag("quickvoice-mic", useUnmergedTree = true).fetchSemanticsNodes().size

        rule.runOnUiThread { recording.value = true }
        rule.waitForIdle()
        val micRec = rule.onAllNodesWithTag("quickvoice-mic", useUnmergedTree = true).fetchSemanticsNodes().size
        val trashRec = rule.onAllNodesWithTag("quickvoice-trash", useUnmergedTree = true).fetchSemanticsNodes().size
        val sendRec = rule.onAllNodesWithTag("quickvoice-send", useUnmergedTree = true).fetchSemanticsNodes().size
        val timeRec = rule.onAllNodesWithTag("quickvoice-time", useUnmergedTree = true).fetchSemanticsNodes().size

        val ok = micIdle == 1 && micRec == 0 && trashRec == 1 && sendRec == 1 && timeRec == 1
        Log.i(
            tag,
            "QUICKVOICE_RECORDING ok=$ok mic_idle=$micIdle mic_rec=$micRec trash=$trashRec send=$sendRec time=$timeRec",
        )
        assertEquals(1, micIdle)
        assertEquals(0, micRec)
        assertEquals(1, trashRec)
        assertEquals(1, sendRec)
        assertTrue(ok)
    }
}
