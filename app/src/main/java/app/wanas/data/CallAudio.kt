package app.wanas.data

import android.content.Context
import android.media.AudioManager
import android.util.Log

/**
 * بند ٢٦: توجيه صوت المكالمة — نفس اللي `lib/call-audio.ts` بيعمله في RN.
 *
 * سماعة الأذن افتراضي في المكالمة الصوتية، والسماعة الخارجية في مكالمة الفيديو،
 * وزر السماعة في الغرفة بيقلب بينهم. ده توجيه حقيقي على الجهاز مش زرار شكله شغال.
 */
object CallAudio {

    const val TAG = "WanasCallAudio"

    private fun manager(ctx: Context): AudioManager? =
        ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    /** يوجّه الصوت للسماعة الخارجية (true) أو لسماعة الأذن (false). */
    fun setSpeaker(ctx: Context, on: Boolean): Boolean {
        val am = manager(ctx) ?: return false
        return try {
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = on
            Log.i(TAG, "CALL_AUDIO_SPK on=$on ok=true")
            true
        } catch (e: Exception) {
            Log.e(TAG, "CALL_AUDIO_SPK on=$on ok=false reason=" + (e.message ?: "?"))
            false
        }
    }

    /** وضع الصوت الحالي (MODE_IN_COMMUNICATION في المكالمة، MODE_NORMAL بعدها). */
    fun mode(ctx: Context): Int {
        val am = manager(ctx) ?: return -1
        return try {
            am.mode
        } catch (e: Exception) {
            -1
        }
    }

    /** هل الصوت طالع من السماعة الخارجية دلوقتي؟ (المحاكي بيرجّع false دايمًا — مش مقيس هناك) */
    fun speakerOn(ctx: Context): Boolean {
        val am = manager(ctx) ?: return false
        return try {
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn
        } catch (e: Exception) {
            false
        }
    }

    /** بعد المكالمة: نرجّع الصوت للوضع العادي. */
    fun reset(ctx: Context) {
        val am = manager(ctx) ?: return
        try {
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = false
            am.mode = AudioManager.MODE_NORMAL
        } catch (_: Exception) {
        }
    }
}
