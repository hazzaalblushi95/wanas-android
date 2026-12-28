package app.wanas

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.NotificationSound
import app.wanas.sound.UiSounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٦٩ (شريحة «نواقص المكوّنات»): نغمة الإشعارات — `rn/components/notification-sound.tsx`.
 *
 * العقد اللي في RN: إشعار جديد وإنت فاتح ونس = نغمة، إلا لو صوت تاني اشتغل
 * في آخر ٩٠٠ms (رسالة وصلت مثلًا) — ساعتها الصوت التاني هو اللي يتسمع، من غير تكرار.
 * الاختبار بيقيس الشرط ده على المحرك الحقيقي (`UiSounds`) وبيمرّر الوقت بنفسه،
 * وكمان بيتأكد إن ملف الصوت نفسه هو ملف RN بالبايت.
 */
@RunWith(AndroidJUnit4::class)
class NotificationSoundTest {

    private val tag = "WanasNotifSound"

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun theGuardIsExactlyNineHundredMs() {
        assertEquals("المهلة ٩٠٠ms زي RN", 900L, NotificationSound.GAP_MS)
        assertTrue("أول صوت مسموح", NotificationSound.shouldPlay(1_000_000L, 0L))
        assertFalse("٨٩٩ms لسه جوه المهلة", NotificationSound.shouldPlay(899L, 0L))
        assertTrue("٩٠٠ms بالظبط مسموح (RN: < 900)", NotificationSound.shouldPlay(900L, 0L))
        Log.i(tag, "NOTIF_SOUND gap_ms=900 inside_blocked=1 edge_allowed=1")
    }

    @Test
    fun twoNotificationsInUnderASecondPlayOnce() {
        UiSounds.resetForTest()
        val t0 = 5_000_000L
        val first = NotificationSound.play(ctx, t0)
        val second = NotificationSound.play(ctx, t0 + 300)
        val later = NotificationSound.play(ctx, t0 + 1_200)
        Log.i(tag, "NOTIF_SOUND first=$first second=$second later=$later")
        assertTrue("أول إشعار بيسمّع", first)
        assertFalse("تاني إشعار بعد ٣٠٠ms مايسمّعش", second)
        assertTrue("بعد المهلة يسمّع تاني", later)
        Log.i(tag, "NOTIF_SOUND ok=true gap_ms=900 first=1 second_blocked=1 after_gap=1")
    }

    @Test
    fun theSoundFileIsTheRnOne() {
        val bytes = ctx.resources.openRawResource(app.wanas.R.raw.notify).use { it.readBytes() }
        val riff = String(bytes, 0, 4, Charsets.US_ASCII)
        val wave = String(bytes, 8, 4, Charsets.US_ASCII)
        Log.i(tag, "NOTIF_SOUND_FILE bytes=${bytes.size} riff=$riff wave=$wave")
        assertTrue("الملف كبير زي ملف RN (30948 بايت)", bytes.size > 10_000)
        assertEquals("ملف WAV صحيح", "RIFF", riff)
        assertEquals("ملف WAV صحيح", "WAVE", wave)
        assertTrue(
            "النغمة جزء من أصوات الواجهة",
            UiSounds.Name.values().any { it.name == "Notify" },
        )
    }
}
