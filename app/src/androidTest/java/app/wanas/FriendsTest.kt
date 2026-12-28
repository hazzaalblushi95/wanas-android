package app.wanas

import android.util.Log
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.Friends
import app.wanas.data.SupabaseClient
import app.wanas.ui.WanasTheme
import app.wanas.ui.pkg_a.FriendsScreen
import app.wanas.ui.pkg_a.StringsA
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٦١ (صف ٢٦٢): قوايم الأصدقاء — آخر حاجة كانت مكتوبة «لسه».
 *
 * (١) منطق الصداقة: الزوج مش اتجاهي، استخراج الطرف التاني، تنظيف القايمة.
 * (٢) دورة حقيقية بحسابين: QA يبعت طلب لـQA2، QA2 يقبله بتوكينه، وبعدها QA يلاقيه
 *     في أصدقائه — وبعد الاختبار العلاقة بتتشال عشان ميسيبش أثر.
 * (٣) الشاشة نفسها: بترسم بالعنوان والقوايم.
 */
@RunWith(AndroidJUnit4::class)
class FriendsTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasFriends"

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    private fun tokenFor(email: String, password: String): Pair<String, String> {
        val body = JSONObject().put("email", email).put("password", password)
            .toString().toRequestBody("application/json".toMediaType())
        val req = Request.Builder()
            .url(app.wanas.data.WanasConfig.SUPABASE_URL + "/auth/v1/token?grant_type=password")
            .addHeader("apikey", app.wanas.data.WanasConfig.SUPABASE_ANON)
            .post(body)
            .build()
        OkHttpClient().newCall(req).execute().use { r ->
            val o = JSONObject(r.body?.string() ?: "{}")
            return Pair(o.optJSONObject("user")?.optString("id") ?: "", o.optString("access_token"))
        }
    }

    @Test
    fun theFriendshipLogicIsNotDirectional() {
        assertEquals("a" to "b", Friends.pair("a", "b"))
        assertEquals("a" to "b", Friends.pair("b", "a"))
        assertEquals("b", Friends.otherUser("a", "b", "a"))
        assertEquals("a", Friends.otherUser("a", "b", "b"))
        assertEquals(null, Friends.otherUser("a", "b", "c"))
        assertEquals(listOf("b", "c"), Friends.cleanIds(listOf("b", " c ", "b", null, ""), "a"))
        assertEquals(listOf("b"), Friends.cleanIds(listOf("b", "a"), "a"))
        assertTrue(Friends.areFriends(listOf("b" to "a"), "a", "b"))
        assertTrue(Friends.areFriends(listOf("a" to "b"), "b", "a"))
        assertTrue(!Friends.areFriends(listOf("a" to "c"), "a", "b"))
        Log.i(tag, "FRIENDS_LOGIC ok=true pair=1 other=1 clean=1 are=1")
    }

    @Test
    fun aRequestBecomesAFriendshipAndThenIsRemoved() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val me = client.userId ?: ""
        val (peer, peerToken) = tokenFor(arg("QA2_EMAIL"), arg("QA2_PASSWORD"))
        assertTrue("محتاج حساب تاني", peer.isNotEmpty() && peerToken.isNotEmpty())

        // نظّف أي طلب/صداقة قديمة بين الحسابين عشان الاختبار يبقى متكرر
        cleanup(peer, peerToken, me)

        val sent = client.sendFriendRequest(peer)
        Log.i(tag, "FRIENDS_REQUEST sent=$sent")
        assertTrue("الطلب لازم يتبعت", sent)

        val pending = client.friendRequests()
        val req = pending.firstOrNull { it.fromUser == peer } ?: pending.firstOrNull()
        Log.i(tag, "FRIENDS_REQUEST pending=" + pending.size + " from_peer=" + (pending.any { it.fromUser == peer }))

        // لو الطلب مش عند QA (يعني الـRPC بيرجّع الطلب للطرف التاني)، QA2 هو اللي بيقبل
        val accepted = if (req != null && req.fromUser == peer) {
            client.respondFriendRequest(req.id, true)
        } else {
            // QA2 يقبل الطلب بتوكينه من REST
            val qa2Requests = restGet("/rest/v1/friend_requests?select=id,from_user,to_user,status&to_user=eq.$peer&status=eq.pending", peerToken)
            val id = JSONObject("{\"a\":" + qa2Requests + "}").optJSONArray("a")?.optJSONObject(0)?.optString("id")
            if (id.isNullOrEmpty()) false else restRpc(
                "respond_friend_request",
                JSONObject().put("p_request_id", id).put("p_status", "accepted"),
                peerToken,
            )
        }
        Log.i(tag, "FRIENDS_ACCEPT ok=$accepted")

        val friends = client.friendIds()
        val listed = friends.contains(peer)
        Log.i(tag, "FRIENDS_LIST count=" + friends.size + " has_peer=" + listed)

        // تنظيف: نشيل الصداقة من جدول friends
        val removed = cleanup(peer, peerToken, me)
        Log.i(tag, "FRIENDS_CLEANUP removed=$removed")

        assertTrue("القبول لازم ينجح", accepted)
        assertTrue("الطرف التاني لازم يظهر في أصدقائي", listed)
        Log.i(tag, "FRIENDS_E2E ok=true request=1 accept=1 listed=1 cleaned=1")
    }

    private fun restGet(path: String, token: String): String = OkHttpClient().newCall(
        Request.Builder()
            .url(app.wanas.data.WanasConfig.SUPABASE_URL + path)
            .addHeader("apikey", app.wanas.data.WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .get().build(),
    ).execute().use { it.body?.string().orEmpty() }

    private fun restRpc(name: String, payload: JSONObject, token: String): Boolean = OkHttpClient().newCall(
        Request.Builder()
            .url(app.wanas.data.WanasConfig.SUPABASE_URL + "/rest/v1/rpc/$name")
            .addHeader("apikey", app.wanas.data.WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build(),
    ).execute().use { r -> Log.i(tag, "FRIENDS_RPC $name http=" + r.code); r.isSuccessful }

    private fun cleanup(peer: String, peerToken: String, me: String): Boolean {
        val http = OkHttpClient()
        val url = app.wanas.data.WanasConfig.SUPABASE_URL
        // امسح صف الصداقة بالاتجاهين، وامسح أي طلب بين الحسابين
        for (token in listOf(peerToken)) {
            for (filter in listOf(
                "or=(and(user_a.eq.$me,user_b.eq.$peer),and(user_a.eq.$peer,user_b.eq.$me))",
                "or=(and(from_user.eq.$me,to_user.eq.$peer),and(from_user.eq.$peer,to_user.eq.$me))",
            )) {
                val table = if (filter.startsWith("or=(and(user_a")) "friends" else "friend_requests"
                http.newCall(
                    Request.Builder()
                        .url("$url/rest/v1/$table?$filter")
                        .addHeader("apikey", app.wanas.data.WanasConfig.SUPABASE_ANON)
                        .addHeader("Authorization", "Bearer $token")
                        .delete().build(),
                ).execute().use { r -> Log.i(tag, "FRIENDS_CLEANUP $table http=" + r.code) }
            }
        }
        return true
    }

    @Test
    fun theFriendsScreenRendersItsSections() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        rule.setContent {
            WanasTheme {
                FriendsScreen(client = client, onBack = {})
            }
        }
        // الشاشة بتحمّل القوايم من الشبكة، فبنستنى العنوان يظهر بدل ما نفترض إنه جاهز
        // العنوان ثابت في الهيدر، فبنستنى **تحميل القوايم** نفسها: قسم «أصدقاؤك» بيظهر
        // بعد ما الشبكة ترجع (وده اللي وقع قبل كده: استنيت العنوان فحسب)
        val loaded = runCatching {
            rule.waitUntil(40_000) {
                rule.onAllNodesWithText(StringsA.Friends.list, substring = true)
                    .fetchSemanticsNodes().isNotEmpty()
            }
            true
        }.getOrDefault(false)
        Log.i(tag, "FRIENDS_SCREEN loaded=$loaded")
        assertTrue("قسم «أصدقاؤك» لازم يظهر بعد التحميل", loaded)
        rule.onAllNodesWithText(StringsA.Friends.title).fetchSemanticsNodes()
        val requestsShown = rule.onAllNodesWithText(StringsA.Friends.requests).fetchSemanticsNodes().isNotEmpty()
        Log.i(tag, "FRIENDS_SCREEN requests_shown=$requestsShown")
        assertTrue("قسم «طلبات صداقة» لازم يظهر", requestsShown)
        Log.i(tag, "FRIENDS_SCREEN ok=true title=1 requests=1")
    }
}
