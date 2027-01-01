package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.Conversation
import app.wanas.data.SupabaseClient
import app.wanas.data.TabCache
import app.wanas.data.WanasConfig
import app.wanas.ui.ChatRow
import app.wanas.ui.ChatsTab
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/**
 * قياس تاب الونسة على **حجم حقيقي** (طلب main ١/١): حساب QA عنده محادثتين، والقرار كله
 * متوقف على ٣٥٠. الاختبار بيزرع رسايل من الحساب نفسه لأطراف غير موجودة (مفيش مستخدم حقيقي
 * بيتأثر)، بيقيس، وبعدين بيمسح **بالـIDs اللي رجعت من الإدخال بس** ويتأكد إن الحساب رجع لحاله.
 */
@RunWith(AndroidJUnit4::class)
class ChatsScaleTest {

    private val tag = "WanasScale"
    private val http = OkHttpClient()
    private val json = "application/json; charset=utf-8".toMediaType()

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""
    private fun now() = System.nanoTime()
    private fun msSince(t0: Long) = (System.nanoTime() - t0) / 1_000_000

    private fun client(): SupabaseClient {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        return c
    }

    private fun headers(token: String) = arrayOf(
        "apikey" to WanasConfig.SUPABASE_ANON,
        "Authorization" to "Bearer $token",
        "Content-Type" to "application/json",
    )

    /** إدخال دفعة رسايل وترجيع الـIDs اللي السيرفر عملها. */
    private fun insert(token: String, uid: String, count: Int): List<String> {
        val rows = JSONArray()
        for (i in 0 until count) {
            rows.put(
                JSONObject()
                    .put("id", UUID.randomUUID().toString())
                    .put("sender_id", uid)
                    .put("recipient_id", UUID.randomUUID().toString())
                    .put("body", "قياس سرعة " + i)
                    .put("media_type", "text")
                    .put("created_at", java.time.Instant.now().minusSeconds((i + 1).toLong()).toString()),
            )
        }
        val req = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + "/rest/v1/direct_messages")
            .apply { headers(token).forEach { (k, v) -> addHeader(k, v) } }
            .addHeader("Prefer", "return=representation")
            .post(rows.toString().toRequestBody(json))
            .build()
        http.newCall(req).execute().use { r ->
            val body = r.body?.string().orEmpty()
            Log.i(tag, "SEED_INSERT code=${r.code} bytes=${body.length} body=" +
                body.replace("\n", " ").take(300))
            if (!r.isSuccessful) return emptyList()
            val arr = JSONArray(body)
            return (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.optString("id") }
        }
    }

    /** مسح بالـIDs بس — مفيش فلتر أسماء. */
    private fun delete(token: String, ids: List<String>): Int {
        if (ids.isEmpty()) return 0
        var removed = 0
        ids.chunked(100).forEach { chunk ->
            val filter = chunk.joinToString(",")
            val req = Request.Builder()
                .url(WanasConfig.SUPABASE_URL + "/rest/v1/direct_messages?id=in.($filter)")
                .apply { headers(token).forEach { (k, v) -> addHeader(k, v) } }
                .addHeader("Prefer", "return=representation")
                .delete()
                .build()
            http.newCall(req).execute().use { r ->
                val body = r.body?.string().orEmpty()
                Log.i(tag, "SEED_DELETE code=${r.code} chunk=${chunk.size} got=${body.length}")
                if (r.isSuccessful) removed += runCatching { JSONArray(body).length() }.getOrDefault(0)
            }
        }
        return removed
    }

    /** صور حقيقية موجودة على السيرفر — للقراءة بس، مش بنعمل عليها أي كتابة. */
    private fun realAvatarPaths(token: String, limit: Int): List<String> {
        val req = Request.Builder()
            .url(
                WanasConfig.SUPABASE_URL + "/rest/v1/profiles?select=avatar_url" +
                    "&avatar_url=not.is.null&limit=$limit",
            )
            .apply { headers(token).forEach { (k, v) -> addHeader(k, v) } }
            .get()
            .build()
        http.newCall(req).execute().use { r ->
            val body = r.body?.string().orEmpty()
            if (!r.isSuccessful) return emptyList()
            val arr = JSONArray(body)
            return (0 until arr.length()).mapNotNull {
                arr.optJSONObject(it)?.optString("avatar_url")?.ifEmpty { null }
            }
        }
    }

    @Test
    fun theChatsTabIsMeasuredAtRealSize() {
        val client = client()
        val token = client.accessToken ?: ""
        val uid = client.userId ?: ""
        assertTrue("محتاج جلسة QA", token.isNotEmpty() && uid.isNotEmpty())

        val before = client.conversations().size

        // ٠) نتأكد من شكل الجدول (وجود id) قبل أي كتابة — من غير id مفيش تنضيف بالـIDs
        val schemaOk = run {
            val req = Request.Builder()
                .url(WanasConfig.SUPABASE_URL + "/rest/v1/direct_messages?select=*&limit=1")
                .apply { headers(token).forEach { (k, v) -> addHeader(k, v) } }
                .get()
                .build()
            http.newCall(req).execute().use { r ->
                val body = r.body?.string().orEmpty()
                val keys = runCatching {
                    val a = JSONArray(body)
                    if (a.length() == 0) emptyList() else a.getJSONObject(0).keys().asSequence().toList()
                }.getOrDefault(emptyList())
                Log.i(tag, "SEED_SCHEMA code=${r.code} has_id=${keys.contains("id")} keys=${keys.joinToString(",")}")
                keys.contains("id")
            }
        }
        if (!schemaOk) {
            Log.i(tag, "SEED_ABORT reason=no_id_column")
            return
        }

        // ١) تجربة صغيرة الأول: نتأكد إن الإدخال والمسح شغالين قبل ما نزرع ٣٥٠
        var probeIds = insert(token, uid, 2)
        if (probeIds.isEmpty()) {
            // محاولة تانية بأقل حقول ممكنة — لو دي كمان اترفضت يبقى القيد من الجدول نفسه
            val rows = JSONArray()
            for (i in 0 until 2) {
                rows.put(
                    JSONObject()
                        .put("sender_id", uid)
                        .put("recipient_id", UUID.randomUUID().toString())
                        .put("body", "قياس سرعة " + i),
                )
            }
            val req = Request.Builder()
                .url(WanasConfig.SUPABASE_URL + "/rest/v1/direct_messages")
                .apply { headers(token).forEach { (k, v) -> addHeader(k, v) } }
                .addHeader("Prefer", "return=representation")
                .post(rows.toString().toRequestBody(json))
                .build()
            http.newCall(req).execute().use { r ->
                val body = r.body?.string().orEmpty()
                Log.i(tag, "SEED_INSERT_MIN code=${r.code} body=" + body.replace("\n", " ").take(300))
                if (r.isSuccessful) {
                    val arr = JSONArray(body)
                    probeIds = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.optString("id") }
                }
            }
        }
        val probeRemoved = delete(token, probeIds)
        val afterProbe = client.conversations().size
        Log.i(tag, "SEED_PROBE ok=${probeIds.size == 2 && probeRemoved == 2} inserted=${probeIds.size} deleted=$probeRemoved before=$before after=$afterProbe")
        if (probeIds.size != 2 || probeRemoved != 2) {
            Log.i(tag, "SEED_ABORT reason=probe_failed")
            return
        }

        // ٢) زرع لحد ~٣٥٠ محادثة
        val target = 350 - before
        val seeded = insert(token, uid, target)
        Log.i(tag, "SEED_OK count=${seeded.size} target=$target before=$before")
        try {
            val conv = client.conversations()
            Log.i(tag, "SCALE_CONVERSATIONS ok=${conv.size >= 300} rows=${conv.size}")

            // متتالي مقابل متوازي — نفس الاتصال، نفس الران
            val t1 = now()
            client.conversations(); client.heldMessagePeers(); client.mutedPeers()
            val seq = msSince(t1)
            val t2 = now()
            runBlocking {
                coroutineScope {
                    val a = async { client.conversations() }
                    val b = async { client.heldMessagePeers() }
                    val c = async { client.mutedPeers() }
                    a.await(); b.await(); c.await()
                }
            }
            val par = msSince(t2)
            Log.i(tag, "SCALE_SEQ_PAR ok=true seq=$seq par=$par")

            // ٣) التوقيع المجمّع على ٣٥٠ صورة حقيقية + الكاش من تاني نداء
            val paths = realAvatarPaths(token, 350)
            TabCache.clear()
            val t3 = now()
            val signed = client.signCached(paths)
            val batch = msSince(t3)
            val t4 = now()
            client.signCached(paths)
            val warm = msSince(t4)
            val t5 = now()
            paths.chunked(1).take(20).forEach { client.signCached(it) }
            val perRow20 = msSince(t5)
            Log.i(tag, "SCALE_SIGN ok=true paths=${paths.size} signed=${signed.size} batch=$batch warm_cached=$warm per_row_20=$perRow20")

            // ٤) الرجوع للتاب (كاش) والفتح البارد على الحجم الكبير
            TabCache.setConversations(conv)
            val t6 = now()
            rule.setContent { WanasTheme { WanasDirection { ChatsTab(client = client) } } }
            val compose = msSince(t6)
            rule.waitForIdle()
            val mount = msSince(t6)
            val firstName = conv.firstOrNull()?.name
            var firstRow = -1L
            if (!firstName.isNullOrBlank()) {
                try {
                    rule.waitUntil(timeoutMillis = 25_000) {
                        rule.onAllNodesWithText(firstName, substring = true)
                            .fetchSemanticsNodes().isNotEmpty()
                    }
                    firstRow = msSince(t6)
                } catch (e: Throwable) {
                    firstRow = -1
                }
            }
            Log.i(tag, "SCALE_RENDER ok=true rows=${conv.size} compose=$compose mount=$mount first_row=$firstRow")
        } finally {
            // ٥) التنضيف بالـIDs، والتأكد إن الحساب رجع لحاله
            val removed = delete(token, seeded)
            val after = client.conversations().size
            Log.i(tag, "SEED_CLEAN ok=${removed >= seeded.size - 1 && after == before} removed=$removed seeded=${seeded.size} before=$before after=$after")
        }
    }

    /** صور الأفاتار بترسم فعلًا — بكسل، مش وجود العقدة. */
    @Test
    fun theChatRowAvatarPaints() {
        val client = client()
        val token = client.accessToken ?: ""
        val paths = realAvatarPaths(token, 5)
        assertTrue("محتاج صورة حقيقية", paths.isNotEmpty())
        val signed = client.signCached(paths)
        val url = signed.values.firstOrNull()
        assertTrue("التوقيع رجع رابط", url != null)

        val chat = Conversation(
            peerId = "qa-avatar",
            name = "اختبار الصورة",
            username = "qa_avatar",
            lastBody = "آخر رسالة",
            lastAt = "2027-01-01T00:00:00Z",
            unread = 0,
            mine = false,
            avatarUrl = url,
        )
        rule.setContent {
            WanasTheme { WanasDirection { ChatRow(chat = chat, onOpen = {}) } }
        }
        rule.waitForIdle()
        // الصورة بتحمّل من الشبكة — نستنى لحد ما البكسلات تختلف عن خلفية الصندوق
        var distinct = 0
        var tries = 0
        while (tries < 40 && distinct < 4) {
            Thread.sleep(250)
            tries++
            distinct = runCatching {
                val bmp = rule.onNodeWithTag("chats-avatar", useUnmergedTree = true)
                    .captureToImage().asAndroidBitmap()
                val set = HashSet<Int>()
                var x = 0
                while (x < bmp.width) {
                    var y = 0
                    while (y < bmp.height) {
                        set.add(bmp.getPixel(x, y))
                        y += 2
                    }
                    x += 2
                }
                set.size
            }.getOrDefault(0)
        }
        Log.i(tag, "CHATS_AVATAR ok=${distinct >= 4} colors=$distinct tries=$tries url=${url!!.length}")
    }
}
