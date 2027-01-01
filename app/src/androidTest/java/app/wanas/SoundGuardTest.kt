package app.wanas

import android.media.AudioManager
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.sound.UiSounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٨٠: الصوت مايشتغلش على صامت أو اهتزاز.
 *
 * الحارس دالة نقية على `ringerMode`، فالاختبار بيقيس المنطق نفسه بدل ما يحاول
 * يحوّل المحاكي لصامت (أمر المحاكي مش بيأثر على وضع الرنين — اتجرب قبل كده وفشل).
 */
@RunWith(AndroidJUnit4::class)
class SoundGuardTest {

    private val tag = "WanasSoundGuard"

    @Test
    fun soundOnlyPlaysInNormalMode() {
        val normal = UiSounds.shouldPlay(AudioManager.RINGER_MODE_NORMAL)
        val silent = UiSounds.shouldPlay(AudioManager.RINGER_MODE_SILENT)
        val vibrate = UiSounds.shouldPlay(AudioManager.RINGER_MODE_VIBRATE)

        Log.i(tag, "SOUND_GUARD normal=$normal silent=$silent vibrate=$vibrate")
        assertTrue("normal mode must play", normal)
        assertFalse("silent mode must not play", silent)
        assertFalse("vibrate mode must not play", vibrate)

        // كل صوت موجود كملف فعلي في res/raw — بقوا ٦ بعد ما بند ٤٤ (haptic-tab) ضاف «nav»
        // من ملف RN نفسه (assets/sounds/ui/nav.wav). الاختبار بيقيس النداء مش الملف،
        // والعدد المطلوب بقى ٦ وبنعدّهم بالاسم عشان أي صوت جديد يبان.
        val names = UiSounds.Name.values().map { it.name }
        Log.i(tag, "SOUND_FILES names=${names.joinToString(",")} count=${names.size}")
        assertEquals("six ui sounds", 6, names.size)
        assertTrue("نغمة الإشعارات موجودة", names.contains("Notify"))
        assertTrue("صوت التنقّل nav موجود (بند ٤٤)", names.contains("Nav"))
        Log.i(tag, "SOUND_GUARD ok=true")
    }
}
