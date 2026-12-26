package app.wanas

import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import app.wanas.data.UploadQueue
import app.wanas.data.WanasConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * طابور الرفع (بند ٢٨٢) — على مستوى البيانات مش الشاشة.
 *
 * الشاشة بتعتمد على حالة الشبكة والـchip، والاتنين بيتلخبطوا في المحاكي.
 * هنا بنختبر عقد الطابور نفسه: بيتحفظ ← بيفضل بعد ما «التطبيق يقفل» (قراءة جديدة من الملف)
 * ← بيتصرف لما النت يرجع ← والباقي مش بيتكرر.
 *
 * الاختبار مستقل: بيصفّر بروكسي النظام في @Before، فمش بيعتمد على إن اختبار قبله
 * نضّف وراه. (اللي حصل فعلًا: اختبار الواجهة فشل قبل سطر إرجاع البروكسي، فالبروكسي
 * الميت فضل شغال وخلى الـdrain هنا يفشل في ٨٦ مللي — عيب عزل، مش عيب تطبيق.)
 */
@RunWith(AndroidJUnit4::class)
class UploadQueueTest {

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private fun arg(key: String): String =
        InstrumentationRegistry.getArguments().getString(key) ?: ""

    private fun sh(cmd: String): String = try {
        val pfd = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(cmd)
        ParcelFileDescriptor.AutoCloseInputStream(pfd).bufferedReader().use { it.readText() }.trim()
    } catch (t: Throwable) {
        "err:${t.message}"
    }

    @Before
    fun independentStart() {
        sh("settings put global http_proxy :0")
        println("QUEUE_API=${WanasConfig.SUPABASE_URL}")
        println("QUEUE_PROXY_AFTER_RESET=" + sh("settings get global http_proxy"))
        assertTrue(
            "this suite must run on the real-URL build, got " + WanasConfig.SUPABASE_URL,
            !WanasConfig.SUPABASE_URL.contains("127.0.0.1"),
        )
    }

    /** الطابور محتاج جلسة عشان يصرف — بنسجّل دخول لو مفيش، مش بنعتمد على ترتيب الاختبارات. */
    private fun signedInClient(): SupabaseClient {
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            val email = arg("QA_EMAIL")
            val password = arg("QA_PASSWORD")
            require(email.isNotBlank() && password.isNotBlank()) { "no credentials" }
            val res = c.signIn(email, password)
            println("QUEUE_SIGNIN ok=" + res.isSuccess)
            require(res.isSuccess) { "sign-in failed" }
        }
        return c
    }

    @Test
    fun queuedPostSurvivesAndDrainsWhenOnline() {
        // نبدأ من طابور فاضي
        while (UploadQueue.size(ctx) > 0) {
            UploadQueue.drain(ctx, signedInClient())
        }
        val before = UploadQueue.size(ctx)
        println("QUEUE_BEFORE=$before")
        assertEquals("queue should start empty", 0, before)

        val body = "queue test " + System.currentTimeMillis()
        val id = UploadQueue.enqueue(ctx, body, null)
        println("QUEUE_ENQUEUED id=$id size=${UploadQueue.size(ctx)}")
        assertEquals("enqueue must persist one item", 1, UploadQueue.size(ctx))

        // قراءة جديدة من الملف = نفس اللي بيحصل بعد قفل التطبيق وفتحه
        val reread = UploadQueue.size(ctx)
        println("QUEUE_AFTER_REREAD=$reread")
        assertEquals("the item must survive a fresh read", 1, reread)

        val online = UploadQueue.isOnline(ctx)
        println("QUEUE_ONLINE=$online")
        assertTrue("emulator should have network for the drain step", online)

        var drained = UploadQueue.drain(ctx, signedInClient())
        if (drained < 1) {
            // محاولة تانية بعد تصفير البروكسي مرة كمان — لو نجحت التانية فالسبب كان بيئة مش كود
            println("QUEUE_DRAIN_RETRY first=$drained")
            sh("settings put global http_proxy :0")
            Thread.sleep(3_000)
            drained = UploadQueue.drain(ctx, signedInClient())
        }
        val after = UploadQueue.size(ctx)
        println("QUEUE_DRAINED=$drained QUEUE_AFTER=$after")
        assertTrue("drain must post the queued item", drained >= 1)
        assertEquals("queue must be empty after draining", 0, after)
    }
}
