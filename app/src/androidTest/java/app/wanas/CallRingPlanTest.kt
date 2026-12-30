package app.wanas

import android.content.Context
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.CallRing
import app.wanas.data.ChatPrefsStore
import app.wanas.data.SupabaseClient
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.pkg_c.CallSettingsContent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٤٩ (مكوّن incoming-call): نغمة الرنين وقرار الصوت.
 *
 * اللي بيتقاس: «رنين هادئ» بيشيل الصوت ويسيب الاهتزاز · نغمة المحادثة بتتغلب على الافتراضية ·
 * ومفتاح «رنين هادئ» في شاشة إعدادات المكالمات بيكتب التفضيل فعلًا (نص RN بالحرف).
 */
@RunWith(AndroidJUnit4::class)
class CallRingPlanTest {

    private val tag = "WanasCallRing"
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val callPrefs get() = ctx.getSharedPreferences("wanas_calls", Context.MODE_PRIVATE)
    private var originalQuiet: Boolean? = null
    private var touchedPeer: String? = null

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun restorePreferences() {
        originalQuiet?.let { callPrefs.edit().putBoolean("quiet_ring", it).apply() }
        Log.i(tag, "CALL_PREFS_CLEAN quiet_ring=" + callPrefs.getBoolean("quiet_ring", false))
        touchedPeer?.let { peer ->
            ChatPrefsStore(ctx.applicationContext).setRingtone(peer, null)
            Log.i(tag, "CALL_RINGTONE_CLEAN peer=$peer ringtone=" + ChatPrefsStore(ctx.applicationContext).ringtone(peer))
        }
        touchedPeer = null
    }

    /** «رنين هادئ» = اهتزاز من غير صوت، ونغمة المحادثة بتتغلب على ring.wav. */
    @Test
    fun quietRingKeepsTheVibrationAndTheConversationRingtoneWins() {
        val loud = CallRing.plan(quiet = false, ringtoneKey = null)
        val quiet = CallRing.plan(quiet = true, ringtoneKey = null)
        val quietWithTone = CallRing.plan(quiet = true, ringtoneKey = "abkani")
        val custom = CallRing.plan(quiet = false, ringtoneKey = "abkani")
        val unknown = CallRing.plan(quiet = false, ringtoneKey = "مش_موجود")

        Log.i(tag, "CALL_QUIET loud=" + (loud.sound != null) + " quiet_sound=" + (quiet.sound != null) +
            " quiet_vibrate=" + quiet.vibrate)
        assertNull("رنين هادئ مالوش صوت", quiet.sound)
        assertNull("حتى لو فيه نغمة محادثة، رنين هادئ بيشيل الصوت", quietWithTone.sound)
        assertTrue("الاهتزاز بيفضل شغال مع رنين هادئ", quiet.vibrate)
        assertEquals("من غير نغمة محادثة = ring.wav", app.wanas.R.raw.ring, loud.sound)
        assertEquals("نغمة المحادثة بتتغلب", app.wanas.R.raw.rn_snd_abkani, custom.sound)
        assertEquals("مفتاح مش معروف بيرجع للافتراضية", app.wanas.R.raw.ring, unknown.sound)
        assertTrue("ستة نغمات زي RN", CallRing.RINGTONES.size == 6)
        Log.i(tag, "CALL_QUIET ok=true sound=0 vibrate=1")
        Log.i(tag, "CALL_RINGTONE ok=true quiet=0 default=1 custom=1 keys=" + CallRing.RINGTONES.size)
    }

    /** مفتاح «رنين هادئ» في الشاشة بيكتب التفضيل اللي الرنّة بتقراه. */
    @Test
    fun theSettingsSwitchWritesTheQuietRingPreference() {
        originalQuiet = callPrefs.getBoolean("quiet_ring", false)
        callPrefs.edit().putBoolean("quiet_ring", false).apply()
        val c = SupabaseClient(ctx)
        rule.setContent { WanasTheme { WanasDirection { CallSettingsContent(client = c, onBack = {}) } } }
        rule.waitForIdle()

        rule.onNode(hasContentDescription("رنين هادئ")).performScrollTo().performClick()
        rule.waitForIdle()
        val on = callPrefs.getBoolean("quiet_ring", false)
        rule.onNode(hasContentDescription("رنين هادئ")).performScrollTo().performClick()
        rule.waitForIdle()
        val off = callPrefs.getBoolean("quiet_ring", true)
        Log.i(tag, "CALL_QUIET_PREF on=$on off=$off")
        assertTrue("الضغطة الأولى بتفعّل رنين هادئ", on)
        assertTrue("الضغطة التانية بتقفله", !off)
        Log.i(tag, "CALL_QUIET_PREF ok=true on=1 off=0")
    }
}
