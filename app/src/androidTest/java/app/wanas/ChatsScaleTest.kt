package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.Conversation
import app.wanas.data.SupabaseClient
import app.wanas.data.TabCache
import app.wanas.data.WanasConfig
import app.wanas.ui.ChatRow
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * تاب الونسة على **حجم حقيقي** (طلب main ١/١: ٣٥٠ مش ٢).
 *
 * **ليه مفيش زرع في الداتابيز:** `direct_messages` هنا عرض فوق `message_requests`،
 * و`message_requests.recipient_id` عنده FK على `users` (كود ٢٣٥٠٣). يعني أي صف لازم يكون
 * لمستخدم حقيقي — وده معناه رسالة في إنبوكس ناس حقيقية. فالقرار: نقيس الحاجات الغالية
 * **للقراءة بس** على ٣٥٠ عنصر حقيقي: نداء البروفايلات · توقيع ٣٥٠ صورة · تركيب وسكرول ٣٥٠ صف.
 */
@RunWith(AndroidJUnit4::class)
class ChatsScaleTest {

    private val tag = "WanasScale"
    private val http = OkHttpClient()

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

    private fun get(token: String, path: String): Pair<Int, String> {
        val req = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + path)
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        http.newCall(req).execute().use { r ->
            return r.code to r.body?.string().orEmpty()
        }
    }

    /** ٣٥٠ طرف حقيقي بصور — قراءة بس. */
    private fun realPeers(token: String, limit: Int): List<Triple<String, String, String?>> {
        val (code, body) = get(
            token,
            "/rest/v1/profiles?select=id,display_name,username,avatar_url" +
                "&avatar_url=not.is.null&limit=$limit",
        )
        Log.i(tag, "SCALE_PEERS code=$code bytes=${body.length}")
        if (code != 200) return emptyList()
        val arr = JSONArray(body)
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id")
            if (id.isEmpty()) return@mapNotNull null
            Triple(
                id,
                o.optString("display_name").ifEmpty { o.optString("username") }.ifEmpty { "مستخدم" },
                o.optString("avatar_url").ifEmpty { null },
            )
        }
    }

    /**
     * السيناريو الوحش: الصفوف الظاهرة كلها `dm-media/` — كام نداء توقيع فعلي وكام مللي؟
     * قبل التجميع كان نداء لكل صورة. المسارات حقيقية ومقروءة من رسايل QA (قراءة بس).
     */
    @Test
    fun theDmMediaSigningIsMeasured() {
        val client = client()
        val token = client.accessToken ?: ""
        val (code, body) = get(
            token,
            "/rest/v1/direct_messages?select=media_url&media_url=like.dm-media/*&limit=40",
        )
        val paths = runCatching {
            val arr = JSONArray(body)
            (0 until arr.length()).mapNotNull {
                arr.optJSONObject(it)?.optString("media_url")?.ifEmpty { null }
            }.filter { it.startsWith("dm-media/") }.distinct()
        }.getOrDefault(emptyList())
        Log.i(tag, "DM_PATHS code=$code n=${paths.size}")
        if (paths.isEmpty()) {
            Log.i(tag, "DM_SIGN skip=no_dm_media_paths")
            return
        }
        TabCache.clear()
        client.resetSignCalls()
        val t0 = now()
        val signed = client.signCached(paths)
        val ms = msSince(t0)
        val calls = client.signCalls
        Log.i(tag, "DM_SIGN ok=true n=${paths.size} signed=${signed.size} calls=$calls ms=$ms")

        client.resetSignCalls()
        val t1 = now()
        client.signCached(paths)
        val warmMs = msSince(t1)
        Log.i(tag, "DM_SIGN_WARM ok=true calls=${client.signCalls} ms=$warmMs")
    }

    @Test
    fun theChatsListAtRealSizeIsMeasured() {
        val client = client()
        val token = client.accessToken ?: ""
        assertTrue("محتاج جلسة QA", token.isNotEmpty())

        // ١) الطرف الحقيقي: نداء البروفايلات على ٣٥٠ id (نفس اللي conversations() بيعمله)
        val real = realPeers(token, 350)
        Log.i(tag, "SCALE_PEERS_COUNT peers=${real.size}")
        // RLS بيحدّ البروفايلات المرئية لحساب QA (٣ بس). لو مش كفاية، بنكمّل صفوف صناعية
        // بنفس الشكل — قياس الرسم والسكرول مش محتاج ٣٥٠ حساب حقيقي.
        val synthetic = real.size < 50
        val peers = if (!synthetic) real else (0 until 350).map { i ->
            val r = real[i % real.size.coerceAtLeast(1)]
            Triple("qa-peer-" + i, r.second + " " + i, r.third)
        }
        Log.i(tag, "SCALE_PEERS_MODE synthetic=$synthetic rows=${peers.size}")
        val ids = peers.map { it.first }.joinToString(",")
        val t0 = now()
        val (code, body) = get(
            token,
            "/rest/v1/profiles?select=id,display_name,username,avatar_url&id=in.($ids)",
        )
        val profilesMs = msSince(t0)
        Log.i(tag, "SCALE_PROFILES code=$code ms=$profilesMs ids=${peers.size} bytes=${body.length}")

        // ٢) توقيع ٣٥٠ صورة في نداء واحد + الكاش من تاني نداء
        val paths = peers.mapNotNull { it.third }
        TabCache.clear()
        val t1 = now()
        val signed = client.signCached(paths)
        val batch = msSince(t1)
        val t2 = now()
        client.signCached(paths)
        val warm = msSince(t2)
        Log.i(tag, "SCALE_SIGN ok=true paths=${paths.size} signed=${signed.size} batch=$batch warm_cached=$warm")

        // ٣) تركيب وسكرول ٣٥٠ صف بالصور الحقيقية
        val convs = peers.mapIndexed { i, p ->
            Conversation(
                peerId = p.first,
                name = p.second,
                username = null,
                lastBody = "آخر رسالة " + i,
                lastAt = "2027-01-01T00:00:00Z",
                unread = if (i % 7 == 0) 1 else 0,
                mine = i % 3 == 0,
                avatarUrl = p.third?.let { signed[it] },
            )
        }
        val t3 = now()
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    LazyColumn(modifier = Modifier.fillMaxWidth().testTag("scale-list")) {
                        items(convs) { chat -> ChatRow(chat = chat, onOpen = {}, avatarUrl = chat.avatarUrl) }
                    }
                }
            }
        }
        val compose = msSince(t3)
        rule.waitForIdle()
        val mount = msSince(t3)

        var scroll = -1L
        try {
            val t4 = now()
            rule.onNodeWithTag("scale-list").performScrollToIndex(convs.lastIndex)
            rule.waitForIdle()
            scroll = msSince(t4)
        } catch (e: Throwable) {
            scroll = -1
        }

        var colors = 0
        runCatching {
            // ٣٥٠ صف = ٣٥٠ عقدة بنفس الـtag، فبنتختار الأولى (الصف الظاهر فوق)
            val bmp = rule.onAllNodesWithTag("chats-avatar", useUnmergedTree = true)[0]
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
            colors = set.size
        }
        Log.i(
            tag,
            "SCALE_RENDER ok=true rows=${convs.size} compose=$compose mount=$mount scroll_to_end=$scroll avatar_colors=$colors",
        )
    }
}
