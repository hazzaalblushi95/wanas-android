package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import app.wanas.ui.Routes
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ١٧٣ (شاشة /voice-call) وبند ١٥٩ (شاشة /call/[id]): الراوت الحقيقي بيفتح شاشته.
 *
 * مش بنفتح محتوى الغرفة مباشرة — بنمرّ على `Routes.resolve` بنفس المسار اللي التطبيق بيستخدمه،
 * وبنقيس إن الشاشة اللي ظهرت هي شاشة المكالمة الصح (صوت/فيديو).
 */
@RunWith(AndroidJUnit4::class)
class CallRoutesTest {

    private val tag = "WanasVoice"
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun client(): SupabaseClient {
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        return c
    }

    private fun renderRoute(route: String, c: SupabaseClient) {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) { Routes.resolve(route, c, onBack = {}) }
                }
            }
        }
        rule.waitForIdle()
    }

    private fun count(desc: String) =
        rule.onAllNodes(hasContentDescription(desc, substring = true), useUnmergedTree = true)
            .fetchSemanticsNodes().size

    @Test
    fun theVoiceCallRouteOpensTheVoiceRoom() {
        val c = client()
        renderRoute("/voice-call", c)
        val voice = count("شاشة مكالمة صوت")
        val video = count("شاشة مكالمة فيديو")
        Log.i(tag, "CALL_ROUTE voice_screen=$voice video_screen=$video route=/voice-call")
        assertTrue("راوت /voice-call لازم يفتح غرفة صوت (كان $voice)", voice == 1)
        assertTrue("راوت الصوت مفتحش غرفة فيديو", video == 0)
        Log.i(tag, "CALL_ROUTE ok=true route=voice voice_screen=1")
    }

    @Test
    fun theCallRouteOpensTheVideoRoom() {
        val c = client()
        renderRoute("/call/2b1f6d3a-1111-4c2b-9a77-000000000001", c)
        val video = count("شاشة مكالمة فيديو")
        val voice = count("شاشة مكالمة صوت")
        Log.i(tag, "CALL_ROUTE voice_screen=$voice video_screen=$video route=/call/[id]")
        assertTrue("راوت /call/[id] لازم يفتح غرفة فيديو (كان $video)", video == 1)
        assertTrue("راوت الفيديو مفتحش غرفة صوت", voice == 0)
        Log.i(tag, "CALL_ROUTE ok=true route=video video_screen=1")
    }
}
