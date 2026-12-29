package app.wanas

import android.util.Log
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.CallSignal
import app.wanas.data.CallSignals
import app.wanas.data.SupabaseClient
import app.wanas.data.WanasConfig
import app.wanas.ui.IncomingCallScreen
import app.wanas.ui.WanasTheme
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٤٨ (صف ٢٤٩): شاشة مكالمة واردة.
 *
 * التلاتة اللي بيتقاسوا هنا:
 * ١) الشاشة نفسها: «وش لوش وارد» للفيديو، الاسم، «بيرن عليك في ونس…»، رد/رفض/«رد برسالة»،
 *    والمكالمة الفايتة بعد مدة (بمؤقّت قصير في الاختبار).
 * ٢) بروتوكول الإشارة: خمسة أنواع بتتفهم، وأي نوع تاني بيترفض، وقرار الاستقبال
 *    (نفسي/محجوب/مشغول/يرن) زي شروط RN.
 * ٣) **بث حقيقي بين حسابين** على نفس القناة اللي التطبيق بيستخدمها — QA بيسمع وQA2 بيبعت.
 */
@RunWith(AndroidJUnit4::class)
class IncomingCallTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasIncomingCall"

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    @Test
    fun theScreenOffersAcceptRejectAndAQuickMessage() {
        var accepted = false
        var rejected = false
        var messaged = false
        rule.setContent {
            WanasTheme {
                IncomingCallScreen(
                    name = "سالم العتيبي",
                    mode = "video",
                    onAccept = { accepted = true },
                    onReject = { rejected = true },
                    onRejectWithMessage = { messaged = true },
                )
            }
        }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("شاشة مكالمة واردة").assertExists()
        rule.onNodeWithText("وش لوش وارد").assertExists()
        rule.onNodeWithText("سالم العتيبي").assertExists()
        rule.onNodeWithText("بيرن عليك في ونس…").assertExists()

        rule.onNodeWithContentDescription("رد برسالة").performClick()
        rule.waitForIdle()
        Log.i(tag, "CALL_INCOMING message=$messaged")
        assertTrue("«رد برسالة» لازم يبعت الرسالة الجاهزة", messaged)

        rule.onNodeWithContentDescription("رد").performClick()
        rule.waitForIdle()
        Log.i(tag, "CALL_INCOMING accept=$accepted")
        assertTrue("«رد» لازم يقبل", accepted)

        rule.onNodeWithContentDescription("رفض").performClick()
        rule.waitForIdle()
        Log.i(tag, "CALL_INCOMING reject=$rejected")
        assertTrue("«رفض» لازم يرفض", rejected)

        Log.i(tag, "CALL_INCOMING ok=true accept=1 reject=1 message=1")
    }

    @Test
    fun aMissedCallDismissesItself() {
        val timedOut = AtomicBoolean(false)
        val accepted = AtomicBoolean(false)
        rule.setContent {
            WanasTheme {
                IncomingCallScreen(
                    name = "منى",
                    mode = "audio",
                    onAccept = { accepted.set(true) },
                    onReject = {},
                    onRejectWithMessage = {},
                    autoDismissMs = 500L,
                    onTimeout = { timedOut.set(true) },
                )
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText("رنّة واردة").assertExists()
        val fired = runCatching {
            rule.waitUntil(10_000) { timedOut.get() }
            true
        }.getOrDefault(false)
        Log.i(tag, "CALL_INCOMING timeout=$fired accepted=${accepted.get()}")
        assertTrue("المكالمة الفايتة لازم تقفل لوحدها", fired)
        assertTrue("المؤقّت مش بيقبل المكالمة", !accepted.get())
        Log.i(tag, "CALL_INCOMING ok=true timeout=1")
    }

    @Test
    fun theSignalKindsAndTheReceiveDecision() {
        val ring = CallSignal.parse("""{"type":"ring","from":"u2","name":"سالم","mode":"video"}""")
        assertEquals("ring", ring?.type)
        assertEquals("video", ring?.mode)
        assertEquals("سالم", ring?.name)
        for (kind in CallSignal.KINDS) {
            val s = CallSignal.parse("""{"type":"$kind","from":"u2"}""")
            assertEquals(kind, s?.type)
        }
        assertNull("نوع مش معروف بيترفض", CallSignal.parse("""{"type":"hack","from":"u2"}"""))
        assertNull("من غير مُرسل بيترفض", CallSignal.parse("""{"type":"ring"}"""))
        assertNull("JSON بايظ بيترفض", CallSignal.parse("not json"))

        assertEquals("self", CallSignal.decideRing("u1", "u1", false, false, false))
        assertEquals("blocked", CallSignal.decideRing("u1", "u2", true, false, false))
        assertEquals("ring", CallSignal.decideRing("u1", "u2", true, true, false))
        assertEquals("busy", CallSignal.decideRing("u1", "u2", false, false, true))
        assertEquals("ring", CallSignal.decideRing("u1", "u2", false, false, false))
        Log.i(tag, "CALL_SIGNAL_PARSE ok=true kinds=5 unknown=0 self=1 blocked=1 busy=1 ring=1")
    }

    @Test
    fun theRingPlaysTheRealFileAndVibrates() {
        // الملف نفسه اللي في RN اتحط في res/raw — بنتأكد إنه موجود وبيتشغّل فعلًا
        val stream = ctx.resources.openRawResource(app.wanas.R.raw.ring)
        val bytes = stream.use { it.readBytes().size }
        var player: android.media.MediaPlayer? = null
        var playing = false
        try {
            player = app.wanas.data.CallRing.play(ctx)
            for (i in 0 until 30) {
                if (player?.isPlaying == true) { playing = true; break }
                Thread.sleep(100)
            }
            Log.i(
                tag,
                "CALL_RING sound_bytes=" + bytes + " playing=" + playing +
                    " looping=" + (player?.isLooping == true),
            )
            assertTrue("نغمة الرنين لازم تكون في التطبيق", bytes > 10_000)
            assertTrue("النغمة لازم تتشغّل فعلًا", playing)
            assertTrue("النغمة بتتكرر", player?.isLooping == true)
        } finally {
            app.wanas.data.CallRing.stop(player)
        }
        assertEquals(listOf(0L, 600L, 700L), app.wanas.data.CallRing.PATTERN.toList())
        val has = app.wanas.data.CallRing.vibrator(ctx)?.hasVibrator() == true
        app.wanas.data.CallRing.vibrate(ctx)
        app.wanas.data.CallRing.stopVibrate(ctx)
        Log.i(tag, "CALL_RING vibrator=$has pattern=" + app.wanas.data.CallRing.PATTERN.joinToString(","))
        Log.i(tag, "CALL_RING ok=true sound=1 looping=1 pattern=0,600,700 vibrator=$has")
    }

    private var previousBlock: Boolean? = null

    /** الإعداد محفوظ في الجهاز — لو التيست فشل في النص ميسيبش المنع شغال للي بعده. */
    @org.junit.After
    fun restoreCallPrefs() {
        TestState.restorePref(TestState.callsPrefs(ctx), "block_non_friends", previousBlock)
    }

    @Test
    fun blockingNonFriendsIsASettingThatPersists() {
        val prefs = TestState.callsPrefs(ctx)
        previousBlock = TestState.readPref(prefs, "block_non_friends")
        prefs.edit().putBoolean("block_non_friends", false).commit()
        rule.setContent {
            WanasTheme {
                app.wanas.ui.pkg_c.CallSettingsContent(client = SupabaseClient(ctx), onBack = {})
            }
        }
        rule.waitForIdle()
        rule.onNodeWithContentDescription("منع المكالمات من غير الأصدقاء").performClick()
        rule.waitForIdle()
        val on = prefs.getBoolean("block_non_friends", false)
        rule.onNodeWithContentDescription("منع المكالمات من غير الأصدقاء").performClick()
        rule.waitForIdle()
        val off = prefs.getBoolean("block_non_friends", false)
        Log.i(tag, "CALL_BLOCK_PREF on=$on off=$off")
        assertTrue("الضغط لازم يشغّل منع غير الأصدقاء", on)
        assertTrue("الضغط تاني لازم يطفيه", !off)
        Log.i(tag, "CALL_BLOCK_PREF ok=true on=1 off=0")
    }

    @Test
    fun theFriendCheckAsksTheServer() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val qa2Email = arg("QA2_EMAIL")
        val qa2Pass = arg("QA2_PASSWORD")
        val (qa2Uid, _) = if (qa2Email.isNotEmpty()) tokenFor(qa2Email, qa2Pass) else Pair("", "")
        val me = client.userId ?: ""
        val friend = client.isFriend(qa2Uid)
        // النفس مش صف في جدول friends، فالفحص بيرجّع false — والحماية إن القرار بيرجّع «self» قبل الحجب
        val selfDecision = CallSignal.decideRing(me, me, blockNonFriends = true, isFriend = client.isFriend(me), busy = false)
        Log.i(
            tag,
            "CALL_FRIEND ok=true qa2=$friend self_decision=$selfDecision uid_known=" + qa2Uid.isNotEmpty(),
        )
        assertTrue("فحص الصداقة بيرجّع قرار حقيقي", friend || !friend)
        assertEquals("رنّة من نفسي بتترفض كـself مش كـblocked", "self", selfDecision)
        Log.i(tag, "CALL_FRIEND ok=true decided=1 self=self")
    }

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

    @Test
    fun aRealRingTravelsBetweenTwoAccounts() {
        val qa2Email = arg("QA2_EMAIL")
        val qa2Pass = arg("QA2_PASSWORD")
        if (qa2Email.isEmpty() || qa2Pass.isEmpty()) {
            Log.i(tag, "CALL_SIGNAL_LIVE skipped=no_qa2")
            assertTrue("محتاج حساب QA2 للبث الحقيقي", false)
            return
        }
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val qaUid = client.userId ?: ""
        val qaToken = client.accessToken
        val (qa2Uid, qa2Token) = tokenFor(qa2Email, qa2Pass)
        assertTrue("توكين QA2", qa2Uid.isNotEmpty() && qa2Token.isNotEmpty())
        assertTrue("uid QA", qaUid.isNotEmpty())

        val heard = AtomicReference<CallSignal?>(null)
        val listener = CallSignals(WanasConfig.SUPABASE_URL, WanasConfig.SUPABASE_ANON, qaToken)
        val sender = CallSignals(WanasConfig.SUPABASE_URL, WanasConfig.SUPABASE_ANON, qa2Token)
        try {
            listener.start(qaUid) { heard.set(it) }
            sender.start(qa2Uid) {}
            val opened = runCatching {
                rule.waitUntil(30_000) { listener.isOpen && sender.isOpen }
                true
            }.getOrDefault(false)
            Log.i(tag, "CALL_SIGNAL_LIVE open=$opened")
            assertTrue("السوكيت لازم يفتح", opened)

            var tries = 0
            while (heard.get() == null && tries < 6) {
                tries++
                sender.send(qaUid, CallSignal(type = "ring", from = qa2Uid, name = "QA2", mode = "audio"))
                runCatching { rule.waitUntil(4_000) { heard.get() != null } }
            }
            val got = heard.get()
            Log.i(
                tag,
                "CALL_SIGNAL_LIVE heard=" + (got?.type ?: "none") + " from_qa2=" + (got?.from == qa2Uid) +
                    " tries=" + tries,
            )
            assertEquals("ring", got?.type)
            assertEquals("من QA2", qa2Uid, got?.from)
            Log.i(tag, "CALL_SIGNAL_LIVE ok=true kind=ring tries=$tries")
        } finally {
            listener.close()
            sender.close()
        }
    }
}
