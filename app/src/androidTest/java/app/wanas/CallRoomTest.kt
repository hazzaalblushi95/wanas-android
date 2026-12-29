package app.wanas

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.CallAudio
import app.wanas.data.CallRoom
import app.wanas.data.RoomStep
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.pkg_c.CallRoomHeader
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٦: غرفة المكالمة — `rn/components/call-room.tsx`.
 *
 * النسخة النيتيف مش WebView، فاللي بيتقاس هنا: نفس الكلام والحالات (تجهيز · عطل ·
 * إعادة محاولة ٣ مرات · زر السماعة في الصوت بس · زر إقفال)، وتوجيه الصوت الحقيقي
 * على الجهاز (`CallAudio`).
 */
@RunWith(AndroidJUnit4::class)
class CallRoomTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasCallRoomUi"

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    @After
    fun resetAudio() {
        CallAudio.reset(ctx)
    }

    private fun fixture(): JSONObject {
        val c = InstrumentationRegistry.getInstrumentation().context
        return JSONObject(c.assets.open("call_room_rn.json").bufferedReader().use { it.readText() })
    }

    @Test
    fun theRoomTextsMatchRn() {
        val rn = fixture()
        val s = rn.getJSONObject("strings")
        assertEquals("عنوان مكالمة الفيديو", s.getString("titleVideo") + s.getString("titleSuffix"), CallRoom.TITLE_VIDEO)
        assertEquals("عنوان غرفة الصوت", s.getString("titleVoice") + s.getString("titleSuffix"), CallRoom.TITLE_VOICE)
        assertEquals("نص التجهيز", s.getString("loading"), CallRoom.LOADING)
        assertEquals("زر المحاولة", s.getString("retry"), CallRoom.RETRY)
        assertEquals("عطل المايك", s.getString("errMic"), CallRoom.ERR_MIC)
        assertEquals("تحذير الكاميرا", s.getString("errCamera"), CallRoom.ERR_CAMERA)
        assertEquals("عطل التجهيز", s.getString("errToken"), CallRoom.ERR_TOKEN)
        assertEquals("عطل الغرفة", s.getString("errRoom"), CallRoom.ERR_ROOM)
        assertEquals("وصف السماعة", s.getString("a11ySpeaker"), CallRoom.A11Y_SPEAKER)
        assertEquals("وصف الإقفال", s.getString("a11yClose"), CallRoom.A11Y_CLOSE)
        val n = rn.getJSONObject("numbers")
        assertEquals("عدد المحاولات", n.getInt("maxAutoRetries"), CallRoom.MAX_AUTO_RETRIES)
        assertEquals("افتراضي السماعة", n.getInt("speakerDefault") == 1, CallRoom.speakerDefault(video = true))
        Log.i(tag, "CALL_ROOM_LABELS ok=true strings=11 numbers=2")
    }

    @Test
    fun theRoomRetriesThreeTimesThenSaysWhatWentWrong() {
        assertTrue("محاولة أولى", CallRoom.shouldAutoRetry(0))
        assertTrue("تانية", CallRoom.shouldAutoRetry(1))
        assertTrue("تالتة", CallRoom.shouldAutoRetry(2))
        assertFalse("بعد ٣ محاولات بيعلن العطل", CallRoom.shouldAutoRetry(3))
        assertEquals("إعادة محاولة بزيادة واحد", RoomStep.Retry(1), CallRoom.stepOnRoomError(0))
        assertEquals("آخر محاولة مسموحة", RoomStep.Retry(3), CallRoom.stepOnRoomError(2))
        assertEquals("بعدها عطل", RoomStep.Failed(CallRoom.ERR_ROOM), CallRoom.stepOnRoomError(3))
        assertEquals("فشل التجهيز عطل مش إعادة محاولة", RoomStep.Failed(CallRoom.ERR_TOKEN), CallRoom.stepOnSetupFailure())
        assertTrue("إذن المايك بيتغيّر من الإعدادات", CallRoom.errorNeedsSettings(CallRoom.ERR_MIC))
        assertTrue("وإذن الكاميرا كمان", CallRoom.errorNeedsSettings(CallRoom.ERR_CAMERA))
        assertFalse("عطل الشبكة مش إعدادات", CallRoom.errorNeedsSettings(CallRoom.ERR_TOKEN))
        assertFalse("الصوت مش بيفتح السماعة", CallRoom.speakerDefault(video = false))
        assertTrue("الفيديو بيفتح السماعة", CallRoom.speakerDefault(video = true))
        assertEquals("القلب", false, CallRoom.toggleSpeaker(true))
        assertEquals("القلب راجع", true, CallRoom.toggleSpeaker(false))
        assertTrue("زر السماعة في الصوت", CallRoom.showsSpeakerButton(video = false))
        assertFalse("ومش في الفيديو", CallRoom.showsSpeakerButton(video = true))
        Log.i(tag, "CALL_ROOM_STATE ok=true retries=3 failed=1")
    }

    @Test
    fun theHeaderShowsTheTitleAndTheSpeakerOnlyInVoiceCalls() {
        val video = mutableStateOf(false)
        val speaker = mutableStateOf(CallRoom.speakerDefault(video = false))
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        CallRoomHeader(
                            video = video.value,
                            speakerOn = speaker.value,
                            onToggleSpeaker = { speaker.value = CallRoom.toggleSpeaker(speaker.value) },
                            onClose = {},
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("call-room-title", useUnmergedTree = true).assertTextEquals(CallRoom.TITLE_VOICE)
        assertEquals("زر السماعة في الصوت", 1, rule.onAllNodesWithTag("call-room-speaker", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals("زر الإقفال موجود", 1, rule.onAllNodesWithTag("call-room-close", useUnmergedTree = true).fetchSemanticsNodes().size)
        rule.onNodeWithContentDescription(CallRoom.A11Y_SPEAKER, useUnmergedTree = true).performClick()
        rule.waitForIdle()
        assertEquals("السماعة اتقلبت", true, speaker.value)

        video.value = true
        rule.waitForIdle()
        rule.onNodeWithTag("call-room-title", useUnmergedTree = true).assertTextEquals(CallRoom.TITLE_VIDEO)
        assertEquals("مفيش زر سماعة في الفيديو", 0, rule.onAllNodesWithTag("call-room-speaker", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals("زر الإقفال فضل موجود", 1, rule.onAllNodesWithTag("call-room-close", useUnmergedTree = true).fetchSemanticsNodes().size)
        Log.i(tag, "CALL_ROOM_HEADER ok=true voice=1 video=1 close=1")
    }

    /** توجيه الصوت حقيقي على الجهاز: الزر بيغيّر مسار الصوت فعلًا ويرجّعه. */
    @Test
    fun theSpeakerButtonReallyRoutesTheAudio() {
        val on = CallAudio.setSpeaker(ctx, true)
        val heardOn = CallAudio.speakerOn(ctx)
        val off = CallAudio.setSpeaker(ctx, false)
        val heardOff = CallAudio.speakerOn(ctx)
        Log.i(tag, "CALL_AUDIO_SPK set_on=$on heard_on=$heardOn set_off=$off heard_off=$heardOff")
        assertTrue("السماعة اتفتحت", on)
        assertTrue("الجهاز بيقول الصوت على السماعة", heardOn)
        assertTrue("السماعة اتقفلت", off)
        assertFalse("والجهاز رجّعها لسماعة الأذن", heardOff)
        Log.i(tag, "CALL_AUDIO_SPK ok=true on=1 off=1")
    }
}
