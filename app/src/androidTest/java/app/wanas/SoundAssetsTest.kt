package app.wanas

import android.media.SoundPool
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * شرائح الأصول — أصوات ٥٤٣–٥٩٣ (٥١ ملف) منسوخة **بنفس بايتات RN** (sha256 اتطابق لكل ملف).
 *
 * الاختبار بيفتح كل ملف من `res/raw` ويتأكد إنه WAV سليم (RIFF/WAVE) وفيه بيانات،
 * وبعدين **بيحمّله في SoundPool فعلًا** وبيتأكد إن الـload رجّع id (مش صفر).
 * «الملف موجود» مش دليل — الدليل إنه بيتفتح ويتحمّل.
 */
@RunWith(AndroidJUnit4::class)
class SoundAssetsTest {

    private val tag = "WanasSoundAssets"

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    /** صف الشيت → اسم الملف في res/raw (كلهم منسوخين من RN بالبايت). */
    private val files = listOf(
        543 to "rn_sfx_done",
        544 to "rn_sfx_publish",
        545 to "rn_sfx_react_abkani",
        546 to "rn_sfx_react_adaamo",
        547 to "rn_sfx_react_ahbbto",
        548 to "rn_sfx_react_athar",
        549 to "rn_sfx_react_laauafiq",
        550 to "rn_sfx_react_mobhir",
        551 to "rn_sfx_react_sakhsakhni",
        552 to "rn_sfx_react_wansatni",
        553 to "rn_sfx_react_wrood",
        554 to "rn_sfx_share",
        555 to "rn_sfx_tab",
        556 to "rn_snd_abkani",
        557 to "rn_snd_adaamo",
        558 to "rn_snd_ahbbto",
        559 to "rn_snd_athar",
        560 to "rn_snd_laauafiq",
        561 to "rn_snd_mobhir",
        562 to "rn_snd_ring",
        563 to "rn_snd_sakhsakhni",
        564 to "rn_snd_wansatni",
        565 to "rn_snd_wrood",
        566 to "rn_ui_back",
        567 to "rn_ui_close",
        568 to "rn_ui_done",
        569 to "rn_ui_error",
        570 to "rn_ui_like",
        571 to "rn_ui_menu",
        572 to "rn_ui_nav",
        573 to "rn_ui_notify",
        574 to "rn_ui_open",
        575 to "rn_ui_publish",
        576 to "rn_ui_react_abkani",
        577 to "rn_ui_react_adaamo",
        578 to "rn_ui_react_ahbbto",
        579 to "rn_ui_react_athar",
        580 to "rn_ui_react_laauafiq",
        581 to "rn_ui_react_mobhir",
        582 to "rn_ui_react_sakhsakhni",
        583 to "rn_ui_react_wansatni",
        584 to "rn_ui_react_wrood",
        585 to "rn_ui_receive",
        586 to "rn_ui_record_start",
        587 to "rn_ui_record_stop",
        588 to "rn_ui_refresh",
        589 to "rn_ui_send",
        590 to "rn_ui_share",
        591 to "rn_ui_success",
        592 to "rn_ui_tap",
        593 to "rn_ui_toggle",
    )

    @Test
    fun everySoundOpensAndLoads() {
        val pool = SoundPool.Builder().setMaxStreams(4).build()
        var wav = 0
        var loaded = 0
        val bad = ArrayList<String>()
        for ((row, name) in files) {
            val res = ctx.resources.getIdentifier(name, "raw", ctx.packageName)
            if (res == 0) {
                bad.add("$row:$name:missing")
                continue
            }
            val bytes = try {
                ctx.resources.openRawResource(res).use { it.readBytes() }
            } catch (e: Exception) {
                bad.add("$row:$name:open")
                continue
            }
            val riff = if (bytes.size >= 12) String(bytes, 0, 4, Charsets.US_ASCII) else ""
            val wave = if (bytes.size >= 12) String(bytes, 8, 4, Charsets.US_ASCII) else ""
            if (riff != "RIFF" || wave != "WAVE" || bytes.size < 1000) {
                bad.add("$row:$name:notwav(${bytes.size})")
                continue
            }
            wav++
            val id = pool.load(ctx, res, 1)
            if (id <= 0) {
                bad.add("$row:$name:load")
                continue
            }
            loaded++
        }
        Log.i(tag, "SOUND_ASSETS rows=" + files.size + " wav=$wav loaded=$loaded bad=" + bad)
        assertEquals("كل صف لازم يبقى ملف", 51, files.size)
        assertEquals("كل ملف لازم يتفتح كـWAV", files.size, wav)
        assertEquals("كل ملف لازم يتحمّل في SoundPool", files.size, loaded)
        assertTrue("مفيش ملف تالف: $bad", bad.isEmpty())
        pool.release()
        Log.i(tag, "SOUND_ASSETS ok=true rows=51 files=51 wav=51 loaded=51")
    }
}
