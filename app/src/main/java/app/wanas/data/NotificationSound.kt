package app.wanas.data

import android.content.Context
import app.wanas.sound.UiSounds

/**
 * نغمة الإشعارات جوه التطبيق — نفس `rn/components/notification-sound.tsx`.
 *
 * لما يوصلك تنبيه وإنت فاتح ونس بتسمع نغمة، ولو صوت تاني اشتغل قبله بلحظة
 * (رسالة وصلت مثلًا) بنسيب صوت الرسالة هو اللي يتسمع من غير تكرار.
 * وضع الهدوء/الصامت بيسكّت الاتنين لأن الصوت بيتشغّل من نفس المحرك (`UiSounds`).
 */
object NotificationSound {

    /** المهلة اللي بعدها نغمة الإشعار مسموحة — ٩٠٠ms زي RN بالحرف. */
    const val GAP_MS = 900L

    /** مسموحة دلوقتي؟ (نفس شرط RN `now - last < 900` مقلوب) */
    fun shouldPlay(now: Long, lastUiSoundAt: Long): Boolean = now - lastUiSoundAt >= GAP_MS

    /** بيشغّل النغمة لو مسموحة — بيرجّع true لو اشتغلت فعلًا. */
    fun play(context: Context, now: Long = System.currentTimeMillis()): Boolean {
        val last = UiSounds.lastAt()
        val allowed = shouldPlay(now, last)
        android.util.Log.i("WanasNotifSound", "notify allowed=$allowed gapMs=${now - last}")
        if (!allowed) return false
        UiSounds.play(context, UiSounds.Name.Notify, now)
        return true
    }
}
