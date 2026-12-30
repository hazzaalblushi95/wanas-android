package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.CallHost
import app.wanas.data.SupabaseClient
import app.wanas.ui.Routes
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ١٧٣ (شاشة /voice-call) وبند ١٥٩ (شاشة /call/[id]).
 *
 * الراوتين دول **مش بيرسموا الغرفة** — زي RN بالحرف: بيسلّموا المكالمة للمضيف العالمي
 * (`CallHost`) وبيرجعوا. فالقياس هنا على العقد ده: الراوت بيسجّل مكالمة نشطة بالغرفة الصح
 * ونوعها الصح (صوت/فيديو) وبيرجع، والغرفة نفسها بترسمها `CallHostRoot`.
 */
@RunWith(AndroidJUnit4::class)
class CallRoutesTest {

    private val tag = "WanasCallHost"
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun endAnyCall() {
        CallHost.end()
        Log.i(tag, "CALL_HOST_CLEAN active=" + (CallHost.get() != null))
    }

    private fun client(): SupabaseClient {
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        return c
    }

    private fun open(route: String, c: SupabaseClient, backs: MutableList<String>) {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) { Routes.resolve(route, c, onBack = { backs.add(route) }) }
                }
            }
        }
        rule.waitForIdle()
        val deadline = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < deadline && CallHost.get() == null) {
            rule.waitForIdle()
            Thread.sleep(300)
        }
    }

    @Test
    fun theVoiceCallRouteHandsTheCallToTheHostAsAudio() {
        val c = client()
        val peer = "2b1f6d3a-1111-4c2b-9a77-000000000001"
        val backs = mutableListOf<String>()
        open("/voice-call/$peer", c, backs)
        val call = CallHost.get()
        Log.i(tag, "CALL_ROUTE route=/voice-call active=" + (call != null) + " video=" + (call?.video) +
            " room=" + (call?.room) + " backs=" + backs.size)
        assertTrue("الراوت لازم يبدأ مكالمة نشطة", call != null)
        assertTrue("راوت /voice-call لازم يبقى صوت مش فيديو", call?.video == false)
        assertEquals("الغرفة = معرّف الطرفين مرتبين زي RN", app.wanas.ui.pkg_c.callRoomId(c.myUserId(), peer), call?.room)
        assertEquals("الطرف التاني هو اللي في المسار", peer, call?.peer)
        assertTrue("الراوت بيرجع بعد التسليم للمضيف", backs.isNotEmpty())
        Log.i(tag, "CALL_ROUTE ok=true route=voice video=0 handoff=1")
    }

    @Test
    fun theCallRouteHandsTheCallToTheHostAsVideo() {
        val c = client()
        val peer = "2b1f6d3a-1111-4c2b-9a77-000000000002"
        val backs = mutableListOf<String>()
        open("/call/$peer", c, backs)
        val call = CallHost.get()
        Log.i(tag, "CALL_ROUTE route=/call active=" + (call != null) + " video=" + (call?.video) +
            " room=" + (call?.room) + " backs=" + backs.size)
        assertTrue("الراوت لازم يبدأ مكالمة نشطة", call != null)
        assertTrue("راوت /call/[id] لازم يبقى فيديو", call?.video == true)
        assertEquals("الغرفة = معرّف الطرفين مرتبين زي RN", app.wanas.ui.pkg_c.callRoomId(c.myUserId(), peer), call?.room)
        assertTrue("الراوت بيرجع بعد التسليم للمضيف", backs.isNotEmpty())
        Log.i(tag, "CALL_ROUTE ok=true route=video video=1 handoff=1")
    }
}
