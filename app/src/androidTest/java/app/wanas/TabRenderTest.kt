package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import app.wanas.data.PresenceChannel
import app.wanas.data.SupabaseClient
import app.wanas.data.TabCache
import app.wanas.data.WanasConfig
import app.wanas.ui.ChatsTab
import app.wanas.ui.ProfileTab
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * قياس **الرسم** مش الشبكة (بند السرعة): من قبل تركيب الشاشة لحد أول صف حقيقي على الشاشة،
 * وكل جزء لوحده — تركيب القايمة · الصور · قناة الحضور.
 *
 * القاعدة: العدّاد بيبدأ **قبل** `setContent` (التركيب نفسه شغل)، وبيقف عند أول عقدة حقيقية،
 * مش عند أول عنصر قابل للضغط (الحالة الفاضية فيها أزرار فبتخلي الرقم كدب).
 */
@RunWith(AndroidJUnit4::class)
class TabRenderTest {

    private val tag = "WanasRender"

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

    /** تاب ٣: تركيب الشاشة لوحدها، وبعدها أول صف محادثة حقيقي (شبكة + تركيب القايمة). */
    @Test
    fun theChatsTabRenderIsMeasuredCold() {
        val client = client()
        TabCache.clear()
        val convs = client.conversations()
        val firstName = convs.firstOrNull()?.name

        val t0 = now()
        rule.setContent { WanasTheme { WanasDirection { ChatsTab(client = client) } } }
        val compose = msSince(t0)
        rule.waitForIdle()
        val mount = msSince(t0)

        var firstRow = -1L
        if (!firstName.isNullOrBlank()) {
            try {
                rule.waitUntil(timeoutMillis = 20_000) {
                    rule.onAllNodesWithText(firstName, substring = true)
                        .fetchSemanticsNodes().isNotEmpty()
                }
                firstRow = msSince(t0)
            } catch (e: Throwable) {
                firstRow = -1
            }
        }
        Log.i(
            tag,
            "SPEED_CHATS_RENDER_COLD ok=true compose=$compose mount=$mount first_row=$firstRow rows=${convs.size}",
        )
    }

    /** تاب ٣ الرجوع: القايمة متبذورة من الكاش — لازم تظهر من غير شبكة. */
    @Test
    fun theChatsTabRenderIsMeasuredWarm() {
        val client = client()
        val convs = client.conversations()
        TabCache.setConversations(convs)
        val firstName = convs.firstOrNull()?.name
        val t0 = now()
        rule.setContent { WanasTheme { WanasDirection { ChatsTab(client = client) } } }
        val compose = msSince(t0)
        rule.waitForIdle()
        val mount = msSince(t0)
        var firstRow = -1L
        if (!firstName.isNullOrBlank()) {
            try {
                rule.waitUntil(timeoutMillis = 20_000) {
                    rule.onAllNodesWithText(firstName, substring = true)
                        .fetchSemanticsNodes().isNotEmpty()
                }
                firstRow = msSince(t0)
            } catch (e: Throwable) {
                firstRow = -1
            }
        }
        Log.i(tag, "SPEED_CHATS_RENDER_WARM ok=true compose=$compose mount=$mount first_row=$firstRow rows=${convs.size}")
    }

    /**
     * تاب ٣: هل التوازي بيسرّع فعلًا؟ نفس التلات نداءات متتاليين وبعدين متوازيين
     * في نفس الران على نفس الاتصال — عشان نفصل تنافس الاتصال عن زحمة الشبكة.
     */
    @Test
    fun theChatsCallsAreMeasuredSequentialAndParallel() {
        val client = client()
        // تسخين: أول نداء بيدفع تكلفة TLS/الاتصال
        client.conversations()
        client.heldMessagePeers()
        client.mutedPeers()

        val each = listOf<Pair<String, () -> Any?>>(
            "conversations" to { client.conversations() },
            "held" to { client.heldMessagePeers() },
            "muted" to { client.mutedPeers() },
        ).map { (name, f) ->
            val t0 = now(); f(); name to msSince(t0)
        }

        val t1 = now()
        client.conversations()
        client.heldMessagePeers()
        client.mutedPeers()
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

        Log.i(
            tag,
            "SPEED_CHATS_PAR ok=true seq=$seq par=$par " +
                each.joinToString(" ") { it.first + "=" + it.second },
        )
    }

    /** تاب ٣: قناة الحضور لوحدها — من `start` لحد أول `sync`. */
    @Test
    fun theChatsPresenceIsMeasured() {
        val client = client()
        val uid = client.userId
        assertTrue("محتاج جلسة", uid != null)
        val latch = CountDownLatch(1)
        var online = -1
        val t0 = now()
        val ch = PresenceChannel(
            baseUrl = WanasConfig.SUPABASE_URL,
            anonKey = WanasConfig.SUPABASE_ANON,
            accessToken = client.accessToken,
        )
        ch.start(uid!!, track = true, hideFrom = emptyList()) { ids ->
            online = ids.size
            latch.countDown()
        }
        val ok = latch.await(20, TimeUnit.SECONDS)
        val first = if (ok) msSince(t0) else -1L
        ch.close()
        Log.i(tag, "SPEED_PRESENCE ok=$ok first_sync=$first online=$online")
    }

    /** تاب ٤: تركيب الشاشة من الكاش، وبعدها أول نص حقيقي (اسم العرض). */
    @Test
    fun theProfileTabRenderIsMeasured() {
        val client = client()
        val me = client.profile()
        TabCache.setProfile(me)
        TabCache.setProfilePosts(client.myPosts(limit = 12))
        val name = me?.displayName ?: me?.username

        val t0 = now()
        rule.setContent {
            WanasTheme { WanasDirection { ProfileTab(client = client, profile = me) } }
        }
        val compose = msSince(t0)
        rule.waitForIdle()
        val mount = msSince(t0)

        var firstText = -1L
        if (!name.isNullOrBlank()) {
            try {
                rule.waitUntil(timeoutMillis = 20_000) {
                    rule.onAllNodesWithText(name, substring = true).fetchSemanticsNodes().isNotEmpty()
                }
                firstText = msSince(t0)
            } catch (e: Throwable) {
                firstText = -1
            }
        }
        Log.i(tag, "SPEED_PROFILE_RENDER ok=true compose=$compose mount=$mount first_text=$firstText")
    }

    /**
     * صور الغلاف والأفاتار: تتوقّع مرتين منفصلتين (زي الكود الحالي) مقابل مرة واحدة مجمّعة،
     * وبعدها تنزيل البايتات. الرقم ده هو اللي بيقول كام ثانية الصور بتاخد من فتح تاب ٤.
     */
    @Test
    fun theCoverAndAvatarLoadIsMeasured() {
        val client = client()
        val me = client.profile()
        val avatar = me?.avatarUrl
        val cover = me?.coverUrl
        val paths = listOfNotNull(avatar, cover)

        var seq = 0L
        var urls = listOf<String>()
        if (paths.size >= 2) {
            val t0 = now()
            val a = client.signedMedia(listOf(paths[0]))[paths[0]]
            val c = client.signedMedia(listOf(paths[1]))[paths[1]]
            seq = msSince(t0)
            urls = listOfNotNull(a, c)
        } else if (paths.size == 1) {
            val t0 = now()
            urls = listOfNotNull(client.signedMedia(listOf(paths[0]))[paths[0]])
            seq = msSince(t0)
        }

        var batch = 0L
        if (paths.size >= 2) {
            val t0 = now()
            client.signedMedia(paths)
            batch = msSince(t0)
        }

        // نضمن إنهم في الكاش، وبعدها نقيس النداء اللي جاي — المفروض ٠
        client.signCached(paths)
        val tw = now()
        client.signCached(paths)
        val warm = msSince(tw)

        var bytes = 0L
        var fetch = 0L
        urls.firstOrNull()?.let { u ->
            val t1 = now()
            bytes = runCatching {
                java.net.URL(u).openConnection().apply {
                    connectTimeout = 10_000
                    readTimeout = 10_000
                }.getInputStream().use { it.readBytes().size.toLong() }
            }.getOrDefault(0L)
            fetch = msSince(t1)
        }
        Log.i(
            tag,
            "SPEED_IMAGES ok=true signed_seq=$seq signed_batch=$batch warm_cached=$warm fetch=$fetch bytes=$bytes paths=${paths.size} urls=${urls.size}",
        )
    }
}
