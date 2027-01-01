package app.wanas

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * تشخيص سرعة التابات — كل نداء شبكة في مسار فتح التاب بالمللي، بارد وساخن.
 *
 * الرقم اللي بيطلع في release-smoke (`TAB_4_TTF`) هو الزمن الكلي. الاختبار ده بيقسّمه:
 * كل نداء لوحده (شبكة) + مجموعهم، والفرق بين المجموع والكلي هو الرسم والصور والتنقّل.
 * القياس على نفس السيرفر الحقيقي بنفس جلسة QA اللي التطبيق بيستخدمها.
 */
@RunWith(AndroidJUnit4::class)
class TabSpeedTest {

    private val tag = "WanasSpeed"

    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    private inline fun ms(block: () -> Unit): Long {
        val t0 = System.nanoTime()
        block()
        return (System.nanoTime() - t0) / 1_000_000
    }

    @Test
    fun theStagesOfEveryTabAreMeasured() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }

        // ── تاب الملف الشخصي (٤): myPosts → profileStats → profile + الصور
        val myPostsCold = ms { client.myPosts() }
        val statsCold = ms { client.profileStats() }
        val profileCold = ms { client.profile() }
        val me = client.profile()
        val avatarPath = me?.avatarUrl
        val coverPath = me?.coverUrl
        val signedCold = ms {
            val paths = listOfNotNull(avatarPath, coverPath)
            if (paths.isNotEmpty()) client.signedMedia(paths)
        }
        val profileSum = myPostsCold + statsCold + profileCold + signedCold
        Log.i(
            tag,
            "SPEED_PROFILE ok=true myPosts=${myPostsCold}ms stats=${statsCold}ms profile=${profileCold}ms signed=${signedCold}ms sum=${profileSum}ms posts=${client.myPosts().size}",
        )

        // ساخن: نفس النداءات تاني على نفس الاتصال
        val myPostsWarm = ms { client.myPosts() }
        val statsWarm = ms { client.profileStats() }
        val profileWarm = ms { client.profile() }
        Log.i(
            tag,
            "SPEED_PROFILE_WARM ok=true myPosts=${myPostsWarm}ms stats=${statsWarm}ms profile=${profileWarm}ms sum=${myPostsWarm + statsWarm + profileWarm}ms",
        )

        // ── تاب الونسة (٣): conversations → heldMessagePeers
        val convCold = ms { client.conversations() }
        val heldCold = ms { client.heldMessagePeers() }
        val convWarm = ms { client.conversations() }
        Log.i(
            tag,
            "SPEED_CHATS ok=true conversations=${convCold}ms held=${heldCold}ms sum=${convCold + heldCold}ms warm=${convWarm}ms",
        )

        // ── تاب الفيديو (٢): videos + reactions
        val videosCold = ms { client.videos() }
        val videosWarm = ms { client.videos() }
        Log.i(tag, "SPEED_VIDEO ok=true videos=${videosCold}ms warm=${videosWarm}ms")

        // ── تاب الرئيسية (١): feed
        val feedCold = ms { client.feed() }
        val feedWarm = ms { client.feed() }
        Log.i(tag, "SPEED_HOME ok=true feed=${feedCold}ms warm=${feedWarm}ms")

        assertTrue("القياس اتم", profileSum > 0)
        Log.i(
            tag,
            "TAB_SPEED ok=true profile_sum=${profileSum}ms chats_sum=${convCold + heldCold}ms " +
                "video=${videosCold}ms home=${feedCold}ms calls_profile=4 calls_chats=2",
        )
    }

    /**
     * قياس الإصلاح نفسه: نفس نداءات تاب الملف بس **بالتوازي**، وأول صفحة ١٢ منشور،
     * وكاش في الذاكرة (قراءة فورية + تجديد في الخلفية).
     */
    @Test
    fun theParallelPathAndTheCacheAreMeasured() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }

        // (أ) التوازي: نفس التلات نداءات مع بعض بدل ما يستنوا بعض
        var parallel = 0L
        kotlinx.coroutines.runBlocking {
            parallel = ms {
                kotlinx.coroutines.coroutineScope {
                    val a = kotlinx.coroutines.async(kotlinx.coroutines.Dispatchers.IO) { client.myPosts(limit = 12) }
                    val b = kotlinx.coroutines.async(kotlinx.coroutines.Dispatchers.IO) { client.profileStats() }
                    val c = kotlinx.coroutines.async(kotlinx.coroutines.Dispatchers.IO) { client.profile() }
                    a.await(); b.await(); c.await()
                }
            }
        }
        val all50 = ms { client.myPosts(limit = 50) }
        Log.i(tag, "SPEED_PARALLEL ok=true parallel=${parallel}ms first12_included=1 all50=${all50}ms")

        // (ب) الكاش: الكتابة والقراءة الفورية
        app.wanas.data.TabCache.clear()
        val before = app.wanas.data.TabCache.writes
        val writeMs = ms { app.wanas.data.TabCache.setFeed(client.feed()) }
        var hit = false
        val readMs = ms {
            hit = app.wanas.data.TabCache.feed?.isNotEmpty() == true
        }
        assertTrue("الكاش بيرجّع اللي اتكتب", hit)
        assertTrue("الكتابة سجّلت", app.wanas.data.TabCache.writes > before)
        Log.i(
            tag,
            "SPEED_CACHE ok=true write=${writeMs}ms read=${readMs}ms hit=1 writes=" + app.wanas.data.TabCache.writes,
        )
        app.wanas.data.TabCache.clear()
        Log.i(tag, "TAB_SPEED_AFTER ok=true parallel=${parallel}ms cache_read=${readMs}ms")
    }
}
