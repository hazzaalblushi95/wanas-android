package app.wanas

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.ui.pkg_c.callKind
import app.wanas.ui.pkg_c.voiceTokenBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ١١٩ و١٢٤ (video-call-room · voice-call-room): نوع الغرفة اللي بيتطلب من `voice-token`.
 *
 * عقد RN (supabase/functions/voice-token/index.ts): الغرفة اسمها `wanas-<kind>-<id>`،
 * و`kind` لازم يكون واحد من call · vcall · council · squad · live.
 * المكالمة الصوتية `call` والفيديو `vcall` — والاتنين منفصلين عن بعض.
 */
@RunWith(AndroidJUnit4::class)
class CallRoomKindTest {

    private val tag = "WanasVoice"

    @Test
    fun theVideoRoomUsesItsOwnKindSoItNeverSharesTheVoiceRoom() {
        val voice = callKind(video = false)
        val video = callKind(video = true)
        Log.i(tag, "CALL_KIND voice=$voice video=$video")
        assertEquals("الصوت = call زي RN", "call", voice)
        assertEquals("الفيديو = vcall زي RN", "vcall", video)
        assertTrue("النوعين لازم يختلفوا عشان الغرفتين ما يتلاقوش", voice != video)

        val voiceBody = voiceTokenBody(voice, "aaa-bbb", mode = "audio")
        val videoBody = voiceTokenBody(video, "aaa-bbb", mode = "video")
        Log.i(tag, "CALL_TOKEN_BODY voice=${voiceBody.optString("kind")} video=${videoBody.optString("kind")}")
        assertEquals("جسم طلب الصوت", "call", voiceBody.optString("kind"))
        assertEquals("جسم طلب الفيديو", "vcall", videoBody.optString("kind"))
        assertEquals("الفيديو بيبعت mode=video كمان", "video", videoBody.optString("mode"))
        assertEquals("الغرفة واحدة بنفس الـid — اللي بيفرق النوع", voiceBody.optString("id"), videoBody.optString("id"))

        Log.i(tag, "CALL_KIND ok=true voice=call video=vcall")
        Log.i(tag, "CALL_TOKEN_BODY ok=true voice=call video=vcall mode=video")
    }
}
