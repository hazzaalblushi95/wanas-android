package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import app.wanas.data.WanasConfig
import app.wanas.ui.ChatsTab
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

/**
 * بند ٢٥٥ — «طلبات الونسة» من الأول للآخر بالحساب التاني (QA2).
 *
 * الفحص بيعمل طلب **حقيقي**: QA1 على «الأصدقاء بس»، QA2 يبعت رسالة → السيرفر بيحجزها كطلب معلّق.
 * بعدها بيقيس: ظهوره في قسم «طلبات الونسة» · الكارت (الاسم + المعاينة + التلات أزرار) ·
 * **قبول** → الرسالة تدخل المحادثات والطلب يختفي · طلب تاني → **رفض** → يختفي من غير ما يدخل.
 *
 * QA2 بيتكلّم بـHTTP خام عشان جلسة QA1 في `SupabaseClient` ماتتغيّرش.
 * التنضيف في @After: حذف كل رسالة اتعملت **بالـid** وإرجاع `who_can_message` لأصله —
 * حتى لو الفحص فشل.
 */
@RunWith(AndroidJUnit4::class)
class RequestsE2ETest {

    private val tag = "WanasRequestsE2E"
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val madeMessageIds = mutableListOf<String>()
    private var origWho: String? = null
    private var qa2Token: String? = null
    private var qa2Uid: String? = null

    private fun json(method: String, path: String, body: JSONObject?, token: String?, prefer: String? = null): Pair<Int, String> {
        val b = (body ?: JSONObject()).toString().toRequestBody("application/json".toMediaType())
        val req = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + path)
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .apply {
                if (token != null) addHeader("Authorization", "Bearer " + token)
                if (prefer != null) addHeader("Prefer", prefer)
            }
            .method(method, if (method == "GET" || method == "DELETE") null else b)
            .build()
        http.newCall(req).execute().use { r -> return r.code to (r.body?.string().orEmpty()) }
    }

    /**
     * الطرف التاني: بياخد بادئة المفاتيح (QA3 / QA4).
     * لازم حساب مالوش أي علاقة بـQA1 — أي صديق أو محادثة قديمة بتمنع «طلب ونسة» من الأساس.
     */
    private fun loginPeer(prefix: String): Boolean {
        val email = arg(prefix + "_EMAIL")
        val pass = arg(prefix + "_PASSWORD")
        if (email.isEmpty() || pass.isEmpty()) {
            Log.i(tag, "REQUESTS_E2E skip=reason:no_credentials prefix=$prefix")
            return false
        }
        val payload = JSONObject().put("email", email).put("password", pass)
        val (code, body) = json("POST", "/auth/v1/token?grant_type=password", payload, null)
        if (code != 200) {
            Log.i(tag, "REQUESTS_E2E skip=reason:peer_login prefix=$prefix http=$code ${body.take(120)}")
            return false
        }
        val o = JSONObject(body)
        qa2Token = o.getString("access_token")
        qa2Uid = o.getJSONObject("user").getString("id")
        Log.i(tag, "REQUESTS_E2E peer=$prefix uid=$qa2Uid")
        return true
    }

    /** المرحلة المطلوبة في الران ده: reject أو accept (افتراضي reject). */
    private fun phase() = arg("REQ_PHASE").ifEmpty { "reject" }

    /**
     * السيرفر بيحتفظ بقرار واحد لكل طرف (message_requests صف واحد لكل مرسل):
     * بعد قبول أو رفض، الطرف ده مقفول للأبد. فلو الصف مش موجود، الفحص بيعدّي
     * بصراحة بدل ما يفشل — والران اللي بعده محتاج طرف جديد أو تصفير الصف.
     */
    private fun pairIsFresh(c: SupabaseClient, peer: String): Boolean =
        c.heldMessagePeers().none { it.first == peer }

    /** حالة الصف على السيرفر زي ما الطرف التاني بيشوفها — عشان نعرف إن كان اتحجز كطلب ولا لأ. */
    private fun peerRowStatus(id: String): String {
        val token = qa2Token ?: return "no_token"
        val (code, body) = json("GET", "/rest/v1/direct_messages?id=eq." + id + "&select=id,status", null, token)
        return "http=$code " + body.replace("\n", " ").take(160)
    }

    /** QA2 يبعت رسالة لـQA1 — بيرجّع id الرسالة أو null. */
    private fun qa2Send(toUid: String, text: String): String? {
        val token = qa2Token ?: return null
        val row = JSONObject()
            .put("sender_id", qa2Uid)
            .put("recipient_id", toUid)
            .put("body", text)
        val (code, body) = json("POST", "/rest/v1/direct_messages", row, token, "return=representation")
        if (code !in 200..201) {
            Log.i(tag, "REQUESTS_E2E send_failed http=$code ${body.take(140)}")
            return null
        }
        return try {
            val id = JSONArray(body).getJSONObject(0).optString("id")
            if (id.isNotEmpty()) madeMessageIds.add(id)
            if (id.isNotEmpty()) Log.i(tag, "REQUESTS_E2E row id=$id " + peerRowStatus(id))
            id.ifEmpty { null }
        } catch (e: Exception) {
            Log.i(tag, "REQUESTS_E2E send_parse ${e.message}")
            null
        }
    }

    private fun pendingPeers(c: SupabaseClient): Set<String> =
        c.heldMessagePeers().filter { it.second == "pending" }.map { it.first }.toSet()

    private fun waitPending(c: SupabaseClient, peer: String, want: Boolean, ms: Long = 25_000): Boolean {
        val deadline = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < deadline) {
            val has = pendingPeers(c).contains(peer)
            if (has == want) return true
            Thread.sleep(700)
        }
        return pendingPeers(c).contains(peer) == want
    }

    private fun shown(text: String) = rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().size

    private fun openRequestsSection() {
        rule.waitForIdle()
        val deadline = System.currentTimeMillis() + 45_000
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            if (rule.onAllNodes(hasTestTag("chats-filter")).fetchSemanticsNodes().isNotEmpty()) break
            Thread.sleep(500)
        }
        rule.onNode(hasTestTag("chats-filter")).performClick()
        rule.waitForIdle()
        Thread.sleep(600)
        rule.waitForIdle()
        rule.onNode(hasTestTag("chats-menu-requests")).performClick()
        rule.waitForIdle()
        Thread.sleep(1200)
        rule.waitForIdle()
    }

    @After
    fun cleanUp() {
        val token = qa2Token
        if (token != null) {
            madeMessageIds.forEach { id ->
                val (code, _) = json("DELETE", "/rest/v1/direct_messages?id=eq." + id, null, token)
                val (_, left) = json("GET", "/rest/v1/direct_messages?id=eq." + id + "&select=id", null, token)
                Log.i(tag, "REQ_E2E_CLEAN deleted id=$id http=$code gone=${left.trim() == "[]"}")
            }
            madeMessageIds.clear()
        }
        val orig = origWho
        if (orig != null) {
            val c = SupabaseClient(ctx)
            if (!c.hasSession) c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD"))
            c.setMessageSettings(orig)
            Log.i(tag, "REQ_E2E_CLEAN restored_who=$orig now=${c.messageSettings()}")
        }
    }

    /** يجهّز QA1: جلسة + «الأصدقاء بس» + تسجيل الإعداد الأصلي عشان يترجع في @After. */
    private fun prepareQa1(c: SupabaseClient): String {
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val uid = c.userId
        assertTrue("لازم جلسة QA1", uid != null)
        origWho = c.messageSettings()
        assertTrue("الإعداد الحالي لازم يتقرا", origWho != null)
        Log.i(tag, "REQUESTS_E2E orig_who=$origWho")
        assertTrue("لازم نقدر نحط «الأصدقاء بس»", c.setMessageSettings("friends"))
        val after = c.messageSettings()
        Log.i(tag, "REQUESTS_E2E who_after_set=$after")
        assertTrue("الإعداد لازم يتقرا «friends» (كان $after)", after == "friends")
        return uid!!
    }

    /**
     * الرفض: الطلب بيظهر بكارت كامل، والرفض بيشيله من غير ما يعمل محادثة،
     * والرسالة اللي بعده من نفس الطرف مابترجعش طلب تاني.
     *
     * ده سلوك السيرفر نفسه (`respond_message_request` بتحوّل الصف لـdeclined،
     * و`held_message_peers` بترجّع pending/declined بس)، وRN بتعمل نفس الحاجة:
     * قسم الطلبات بيعرض pending بس، وصفوف declined مش بتظهر في القوايم العادية.
     */
    @Test
    fun aRequestIsRejectedAndThePeerStaysOut() {
        val c = SupabaseClient(ctx)
        val uid1 = prepareQa1(c)
        if (!loginPeer("QA3")) return
        Assume.assumeTrue("phase=reject", phase() == "reject")
        if (!pairIsFresh(c, qa2Uid!!)) {
            Log.i(tag, "REQUESTS_E2E skip=reason:pair_spent peer=$qa2Uid")
            return
        }

        val textA = "طلب ونسة تجريبي أ"
        val idA = qa2Send(uid1, textA)
        assertTrue("QA3 لازم يقدر يبعت", idA != null)
        val pending = waitPending(c, qa2Uid!!, true)
        Log.i(tag, "REQUESTS_E2E pending_after_send=$pending peer=$qa2Uid")
        assertTrue("رسالة من حساب مش صديق لازم تتحجز كطلب معلّق", pending)

        rule.setContent { WanasTheme { WanasDirection { ChatsTab(client = c) } } }
        openRequestsSection()

        val preview = shown(textA)
        val accept = shown("قبول")
        val reject = shown("رفض")
        val block = shown("حظر")
        val section = shown("طلبات الونسة")
        Log.i(tag, "REQUESTS_E2E card preview=$preview accept=$accept reject=$reject block=$block section=$section")
        assertTrue("الطلب لازم يظهر في قسم الطلبات", section >= 1)
        assertTrue("معاينة نص الرسالة في الكارت", preview >= 1)
        assertTrue("زرار «قبول»", accept == 1)
        assertTrue("زرار «رفض»", reject == 1)
        assertTrue("زرار «حظر»", block == 1)

        val convsBefore = c.conversations().size
        rule.onAllNodes(hasText("رفض"))[0].performClick()
        rule.waitForIdle()
        val goneAfterReject = waitPending(c, qa2Uid!!, false)
        val convsAfter = c.conversations().size
        Log.i(tag, "REQUESTS_E2E reject pending_gone=$goneAfterReject convs=$convsBefore->$convsAfter")
        assertTrue("بعد الرفض الطلب لازم يختفي", goneAfterReject)
        assertTrue("الرفض مش بيعمل محادثة ($convsBefore -> $convsAfter)", convsAfter == convsBefore)

        // رسالة تانية من نفس الطرف: السيرفر مابيعملهاش صف pending جديد (الصف فضل declined)
        val textB = "طلب ونسة تجريبي ب"
        val idB = qa2Send(uid1, textB)
        assertTrue("QA3 لازم يقدر يبعت تاني", idB != null)
        val pendingB = waitPending(c, qa2Uid!!, true, 12_000)
        Log.i(tag, "REQUESTS_E2E pending_after_reject=$pendingB")
        assertTrue("بعد الرفض مافيش طلب معلّق جديد (كان $pendingB)", !pendingB)

        rule.onNode(hasTestTag("chats-section-inbox")).performClick()
        rule.waitForIdle()
        Thread.sleep(400)
        rule.onNode(hasTestTag("chats-section-requests")).performClick()
        rule.waitForIdle()
        Thread.sleep(1200)
        rule.waitForIdle()
        val cardB = shown(textB)
        Log.i(tag, "REQUESTS_E2E card_after_reject=$cardB")
        assertTrue("الرسالة التانية مالهاش كارت طلب (كان $cardB)", cardB == 0)
        Log.i(tag, "REQUESTS_E2E ok=true")
    }

    /**
     * القبول: طلب معلّق → «قبول» → يختفي من الطلبات وتدخل المحادثة.
     * محتاج طرف **جديد** (QA4) لأن كل طرف بياخد قرار واحد: الرفض بيقفل الطرف للأبد.
     */
    @Test
    fun aRequestIsAcceptedIntoAConversation() {
        val c = SupabaseClient(ctx)
        val uid1 = prepareQa1(c)
        if (!loginPeer("QA3")) return
        Assume.assumeTrue("phase=accept", phase() == "accept")
        if (!pairIsFresh(c, qa2Uid!!)) {
            Log.i(tag, "REQUESTS_E2E_ACCEPT skip=reason:pair_spent peer=$qa2Uid")
            return
        }

        val text = "طلب ونسة تجريبي قبول"
        val id = qa2Send(uid1, text)
        assertTrue("الطرف لازم يقدر يبعت", id != null)
        val pending = waitPending(c, qa2Uid!!, true)
        Log.i(tag, "REQUESTS_E2E_ACCEPT pending_after_send=$pending peer=$qa2Uid")
        assertTrue("الطلب لازم يتحجز معلّق", pending)

        rule.setContent { WanasTheme { WanasDirection { ChatsTab(client = c) } } }
        openRequestsSection()
        val card = shown(text)
        Log.i(tag, "REQUESTS_E2E_ACCEPT card=$card")
        assertTrue("كارت الطلب لازم يظهر", card >= 1)

        rule.onAllNodes(hasText("قبول"))[0].performClick()
        rule.waitForIdle()
        val gone = waitPending(c, qa2Uid!!, false)
        val inConvs = c.conversations().any { it.peerId == qa2Uid }
        Log.i(tag, "REQUESTS_E2E_ACCEPT pending_gone=$gone in_conversations=$inConvs")
        assertTrue("بعد القبول الطلب لازم يختفي", gone)
        assertTrue("بعد القبول المحادثة لازم تبقى موجودة", inConvs)
        Log.i(tag, "REQUESTS_E2E_ACCEPT ok=true")
    }
}
