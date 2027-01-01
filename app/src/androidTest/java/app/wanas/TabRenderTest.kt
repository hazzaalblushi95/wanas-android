package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import app.wanas.data.TabCache
import app.wanas.ui.ChatsTab
import app.wanas.ui.ProfileTab
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * قياس **الرسم** مش الشبكة (بند السرعة): كام مللي من أول تركيب الشاشة لحد أول عنصر قابل للضغط.
 * تاب ٣ (الونسة) شبكته ٤٨٢ مللي بس وبياخد ٧+ ثواني على الـrelease — الاختبار ده بيفصل الرسم عن الشبكة.
 * وكمان بيقيس تحميل صور الغلاف والأفاتار (الجزء الفاضل في تاب ٤).
 */
@RunWith(AndroidJUnit4::class)
class TabRenderTest {

    private val tag = "WanasRender"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    private fun client(): SupabaseClient {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        return c
    }

    /** أول عنصر قابل للضغط = أول صف ظهر على الشاشة. */
    private fun timeToFirstRow(): Long {
        val t0 = System.nanoTime()
        rule.waitUntil(timeoutMillis = 25_000) {
            rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().isNotEmpty()
        }
        return (System.nanoTime() - t0) / 1_000_000
    }

    @Test
    fun theChatsTabRenderIsMeasured() {
        val client = client()
        // نجيب البيانات الأول عشان نقيس الرسم لوحده (شبكة الونسة معروفة: ~٤٨٢ مللي)
        val convs = client.conversations()
        TabCache.setConversations(convs)
        rule.setContent {
            WanasTheme { WanasDirection { ChatsTab(client = client) } }
        }
        val ms = timeToFirstRow()
        Log.i(tag, "SPEED_CHATS_RENDER ok=true ms=$ms rows=${convs.size}")
    }

    @Test
    fun theProfileTabRenderIsMeasured() {
        val client = client()
        val me = client.profile()
        TabCache.setProfile(me)
        TabCache.setProfilePosts(client.myPosts(limit = 12))
        rule.setContent {
            WanasTheme { WanasDirection { ProfileTab(client = client, profile = me) } }
        }
        val ms = timeToFirstRow()
        Log.i(tag, "SPEED_PROFILE_RENDER ok=true ms=$ms")
    }

    @Test
    fun theCoverAndAvatarLoadIsMeasured() {
        val client = client()
        val me = client.profile()
        val paths = listOfNotNull(me?.coverUrl, me?.avatarUrl)
        var signed = 0L
        val urls = mutableListOf<String>()
        val t0 = System.nanoTime()
        if (paths.isNotEmpty()) {
            val map = client.signedMedia(paths)
            signed = (System.nanoTime() - t0) / 1_000_000
            urls += paths.mapNotNull { map[it] }
        }
        var bytes = 0L
        var fetch = 0L
        urls.firstOrNull()?.let { u ->
            val t1 = System.nanoTime()
            bytes = runCatching {
                java.net.URL(u).openConnection().apply {
                    connectTimeout = 10_000
                    readTimeout = 10_000
                }.getInputStream().use { it.readBytes().size.toLong() }
            }.getOrDefault(0L)
            fetch = (System.nanoTime() - t1) / 1_000_000
        }
        Log.i(
            tag,
            "SPEED_IMAGES ok=true signed=$signed ms fetch=$fetch ms bytes=$bytes urls=${urls.size}",
        )
    }
}
