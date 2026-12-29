package app.wanas

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.ActiveCall
import app.wanas.data.CallHost
import app.wanas.data.CallRoomBroadcast
import app.wanas.data.SupabaseClient
import app.wanas.data.WanasConfig
import app.wanas.ui.CallHostOverlay
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٤: مضيف المكالمة العالمي — `rn/components/call-host.tsx` + `rn/lib/active-call.ts`.
 *
 * كل نص ورقم في الاختبار ده بيتقارن بفيكستشر متولّد من ملف RN بسكربت
 * (`scripts/gen_call_host_fixture.py`) — مفيش نص مكتوب بإيد.
 */
@RunWith(AndroidJUnit4::class)
class CallHostTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasCallHost"

    @After
    fun clean() {
        CallHost.reset()
    }

    private fun fixture(): JSONObject {
        val ctx = InstrumentationRegistry.getInstrumentation().context
        return JSONObject(ctx.assets.open("call_host_rn.json").bufferedReader().use { it.readText() })
    }

    @Test
    fun theHostLabelsAndSizesMatchRn() {
        val rn = fixture()
        val s = rn.getJSONObject("strings")
        assertEquals("زر التصغير", s.getString("minimize"), CallHost.MINIMIZE)
        assertEquals("نص التسجيل شغال", s.getString("recOn"), CallHost.REC_ON)
        assertEquals("نص التسجيل واقف", s.getString("recOff"), CallHost.REC_OFF)
        assertEquals("شريط أنا بسجّل", s.getString("bannerMine"), CallHost.REC_MINE)
        assertEquals("شريط الطرف التاني", s.getString("bannerPeer"), CallHost.REC_PEER)
        assertEquals("وصف التصغير", s.getString("a11yMinimize"), CallHost.A11Y_MINIMIZE)
        assertEquals("وصف التكبير", s.getString("a11yExpand"), CallHost.A11Y_EXPAND)
        assertEquals("وصف الإنهاء", s.getString("a11yEnd"), CallHost.A11Y_END)
        assertEquals("وصف تشغيل الإعلان", s.getString("a11yRecOn"), CallHost.A11Y_REC_ON)
        assertEquals("وصف إيقاف الإعلان", s.getString("a11yRecOff"), CallHost.A11Y_REC_OFF)

        val n = rn.getJSONObject("numbers")
        assertEquals("بُعد النافذة من فوق", n.getInt("miniTopOffset").toFloat(), CallHost.MINI_TOP_OFFSET)
        assertEquals("فرق العرض", n.getInt("miniLeftGap").toFloat(), CallHost.MINI_LEFT_GAP)
        assertEquals("عرض النافذة", n.getInt("miniWidth").toFloat(), CallHost.MINI_WIDTH)
        assertEquals("ارتفاع الفيديو", n.getInt("miniVideoHeight").toFloat(), CallHost.MINI_VIDEO_H)
        assertEquals("ارتفاع الصوت", n.getInt("miniVoiceHeight").toFloat(), CallHost.MINI_VOICE_H)
        assertEquals("استدارة النافذة", n.getInt("miniRadius").toFloat(), CallHost.MINI_RADIUS)
        assertEquals("بُعد الشريط مصغّر", n.getInt("bannerMiniOffset").toFloat(), CallHost.BANNER_MINI_OFFSET)
        assertEquals("بُعد الشريط كامل", n.getInt("bannerFullOffset").toFloat(), CallHost.BANNER_FULL_OFFSET)
        assertEquals("ميل أيقونة الإنهاء", n.getInt("hangRotation").toFloat(), CallHost.HANG_ROTATION)
        Log.i(tag, "CALL_HOST_LABELS ok=true strings=10 numbers=9")
    }

    @Test
    fun theSameRoomKeepsTheCallGoingAndANewRoomRestartsIt() {
        CallHost.reset()
        val t0 = 1_000_000L
        CallHost.start(ActiveCall(room = "a-b", name = "سالم", video = true, peer = "b", self = "a"), now = t0)
        assertEquals("المكالمة اتسجلت", "a-b", CallHost.get()?.room)
        CallHost.setMinimized(true)
        assertEquals("اتصغّرت", true, CallHost.get()?.minimized)
        // نفس الغرفة: المكالمة تكمل وترجع بحجم كامل من غير ما تبدأ من الأول
        CallHost.start(ActiveCall(room = "a-b", name = "سالم", video = true, peer = "b", self = "a"), now = t0 + 60_000L)
        assertEquals("نفس الغرفة = نفس البداية", t0, CallHost.get()?.startedAt)
        assertEquals("ونفس الغرفة = رجعت كاملة", false, CallHost.get()?.minimized)
        // غرفة تانية: مكالمة جديدة من الصفر
        CallHost.start(ActiveCall(room = "c-d", name = "نورة", video = false), now = t0 + 120_000L)
        assertEquals("غرفة جديدة = بداية جديدة", t0 + 120_000L, CallHost.get()?.startedAt)
        assertEquals("والاسم الجديد", "نورة", CallHost.get()?.name)
        assertEquals("إشارة الإنهاء للطرف", "c" to "x", CallHost.endSignal(ActiveCall(room = "c-d", name = "نورة", video = false, peer = "c", self = "x")))
        assertEquals("من غير طرف مفيش إشارة", null, CallHost.endSignal(ActiveCall(room = "c-d", name = "نورة", video = false, self = "x")))
        CallHost.end()
        assertEquals("المكالمة اتقفلت", null, CallHost.get())
        Log.i(tag, "CALL_HOST_STATE ok=true same=1 new=1 end=1")
    }

    @Test
    fun theTimerIsMmSsLikeRn() {
        val t0 = 0L
        assertEquals("صفر", "00:00", CallHost.elapsedLabel(t0, t0))
        assertEquals("٥٩ ثانية", "00:59", CallHost.elapsedLabel(t0, 59_000L))
        assertEquals("دقيقة", "01:00", CallHost.elapsedLabel(t0, 60_000L))
        assertEquals("٥٩:٥٩", "59:59", CallHost.elapsedLabel(t0, 3_599_000L))
        assertEquals("ساعة وواحد", "60:01", CallHost.elapsedLabel(t0, 3_601_000L))
        assertEquals("الوقت مبيرجعش لورا", "00:00", CallHost.elapsedLabel(t0 + 5_000L, t0))
        Log.i(tag, "CALL_HOST_TIME ok=true cases=5")
    }

    @Test
    fun theMiniWindowIsSmallerThanTheFullHostAndShowsTheTimer() {
        val startedAt = 1_000_000L
        val now = startedAt + 5_000L
        val mini = mutableStateOf(false)
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        CallHostOverlay(
                            call = ActiveCall(room = "a-b", name = "سالم", video = true, minimized = mini.value, startedAt = startedAt, peer = "b", self = "a"),
                            now = now,
                            room = { Box(Modifier.fillMaxSize().testTag("fake-room")) },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        assertTrue("المضيف ظاهر", rule.onAllNodesWithTag("call-host").fetchSemanticsNodes().isNotEmpty())
        assertEquals("مفيش نافذة عائمة وهو كامل", 0, rule.onAllNodesWithTag("call-mini", useUnmergedTree = true).fetchSemanticsNodes().size)
        val instr = InstrumentationRegistry.getInstrumentation()
        val ui = instr.uiAutomation
        Thread.sleep(400)
        val full = ui.takeScreenshot() ?: error("مفيش لقطة")
        val fullNode = rule.onNodeWithTag("call-host").fetchSemanticsNode()
        val fullSize = fullNode.size.width to fullNode.size.height

        mini.value = true
        rule.waitForIdle()
        Thread.sleep(800)
        val miniNode = rule.onNodeWithTag("call-host").fetchSemanticsNode()
        val miniSize = miniNode.size.width to miniNode.size.height
        assertTrue("النافذة العائمة أصغر من الشاشة ($miniSize < $fullSize)", miniSize.first < fullSize.first && miniSize.second < fullSize.second)
        rule.onNodeWithTag("call-time", useUnmergedTree = true).assertTextEquals("00:05")
        assertTrue("زر التكبير موجود", rule.onAllNodesWithTag("call-expand", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue("زر الإنهاء موجود", rule.onAllNodesWithTag("call-hang", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        assertEquals("زر التصغير اختفى", 0, rule.onAllNodesWithTag("call-minimize", useUnmergedTree = true).fetchSemanticsNodes().size)

        val miniShot = ui.takeScreenshot() ?: error("مفيش لقطة بعد التصغير")
        var changed = 0
        if (full.width == miniShot.width && full.height == miniShot.height) {
            val pa = IntArray(full.width * full.height)
            val pb = IntArray(miniShot.width * miniShot.height)
            full.getPixels(pa, 0, full.width, 0, 0, full.width, full.height)
            miniShot.getPixels(pb, 0, miniShot.width, 0, 0, miniShot.width, miniShot.height)
            for (i in pa.indices) if (pa[i] != pb[i]) changed++
        }
        assertTrue("الصورة لازم تتغيّر لما المكالمة تتصغّر (فرق=$changed)", changed > full.width * full.height / 20)
        Log.i(tag, "CALL_HOST_MINI ok=true diff=$changed mini=${miniSize.first}x${miniSize.second} full=${fullSize.first}x${fullSize.second} time=00:05")
    }

    @Test
    fun theRecordingBannerShowsForBothSides() {
        val startedAt = 1_000_000L
        val mine = mutableStateOf(false)
        val theirs = mutableStateOf(false)
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        CallHostOverlay(
                            call = ActiveCall(room = "a-b", name = "سالم", video = false, startedAt = startedAt),
                            recording = mine.value,
                            peerRecording = theirs.value,
                            now = startedAt,
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        assertEquals("مفيش شريط في الأول", 0, rule.onAllNodesWithTag("call-rec-banner", useUnmergedTree = true).fetchSemanticsNodes().size)
        mine.value = true
        rule.waitForIdle()
        assertEquals("شريطي ظاهر", 1, rule.onAllNodesWithTag("call-rec-banner", useUnmergedTree = true).fetchSemanticsNodes().size)
        val myText = CallHost.bannerText(true)
        mine.value = false
        theirs.value = true
        rule.waitForIdle()
        val theirText = CallHost.bannerText(false)
        assertEquals("شريط الطرف التاني ظاهر", 1, rule.onAllNodesWithTag("call-rec-banner", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals("نص الشريط بيتغيّر", CallHost.REC_MINE, myText)
        assertEquals("ونص الطرف التاني", CallHost.REC_PEER, theirText)
        assertEquals("زر التسجيل بيتغيّر", CallHost.REC_ON, CallHost.recordButtonText(true))
        assertEquals("ووصفه", CallHost.A11Y_REC_ON, CallHost.recordButtonA11y(true))
        Log.i(tag, "CALL_HOST_REC ok=true mine=1 peer=1")
    }

    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    /** توكين حساب تاني من غير ما نلمس جلسة التطبيق. */
    private fun tokenFor(email: String, password: String): Pair<String, String> {
        val body = JSONObject().put("email", email).put("password", password)
            .toString().toRequestBody("application/json".toMediaType())
        val req = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + "/auth/v1/token?grant_type=password")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .post(body)
            .build()
        OkHttpClient().newCall(req).execute().use { r ->
            val o = JSONObject(r.body?.string() ?: "{}")
            return Pair(o.optJSONObject("user")?.optString("id") ?: "", o.optString("access_token"))
        }
    }

    /**
     * الإعلان حقيقي في الغرفة: الطرف التاني بيشوفه (مفيش تسجيل خفي) — بجلسة QA2 حقيقية.
     */
    @Test
    fun theRecordingAnnouncementReachesTheOtherSide() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val (qa2Uid, qa2Token) = tokenFor(arg("QA2_EMAIL"), arg("QA2_PASSWORD"))
        assertTrue("توكين QA2", qa2Uid.isNotEmpty() && qa2Token.isNotEmpty())
        val room = "qa-call-host-" + System.currentTimeMillis()
        val heard = java.util.concurrent.atomic.AtomicReference<Boolean?>(null)
        val listener = CallRoomBroadcast(WanasConfig.SUPABASE_URL, WanasConfig.SUPABASE_ANON, qa2Token)
        val sender = CallRoomBroadcast(WanasConfig.SUPABASE_URL, WanasConfig.SUPABASE_ANON, client.accessToken)
        try {
            listener.start(room) { heard.set(it) }
            sender.start(room) {}
            rule.waitUntil(30_000) { listener.isOpen && sender.isOpen }
            Thread.sleep(1200L)
            assertTrue("الإعلان اتبعت", sender.sendRecording(true))
            rule.waitUntil(30_000) { heard.get() == true }
            assertTrue("الطرف التاني شاف الإعلان", heard.get() == true)
            Log.i(tag, "CALL_HOST_REC_LIVE ok=true sent=1 heard=1")
        } finally {
            sender.close()
            listener.close()
        }
    }

}
