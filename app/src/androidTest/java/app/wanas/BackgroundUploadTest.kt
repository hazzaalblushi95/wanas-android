package app.wanas

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import app.wanas.data.UploadQueue
import app.wanas.data.UploadScheduler
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.SecureRandom

/**
 * بند ٢٨٢ — الرفع في الخلفية: بيبدأ هنا وبيقفل السكربت التطبيق في نص الرفع،
 * وبعدها يتأكد من الداتا إن البوست اتحفظ **مرة واحدة**.
 *
 * الاختبار ده بيسجّل الدخول بنفسه (بعد إعادة التثبيت مفيش جلسة) وبيحط ملف كبير
 * (بايتات حقيقية) في الطابور ويجدول الـworker ويرجع فورًا.
 */
@RunWith(AndroidJUnit4::class)
class BackgroundUploadTest {

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    @Test
    fun startUpload() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            val res = client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD"))
            println("BG_SIGNIN ok=" + res.isSuccess)
            check(res.isSuccess) { "sign-in failed" }
        }
        val id = "up-bg-" + System.currentTimeMillis()
        val dir = File(UploadQueue.queueDir(ctx), id).apply { mkdirs() }
        val big = File(dir, "big.mp4")
        // ٨ ميجا بايتات حقيقية (مقطعين) — بتاخد وقت كافٍ عشان التطبيق يتقفل في نص الرفع
        val rnd = SecureRandom()
        big.outputStream().use { out ->
            val buf = ByteArray(1024 * 1024)
            repeat(8) {
                rnd.nextBytes(buf)
                out.write(buf)
            }
        }
        assertTrue("the big file must exist", big.length() > 0)
        val body = "bg upload " + System.currentTimeMillis()
        UploadQueue.enqueue(
            ctx,
            body,
            null,
            listOf(UploadQueue.MediaInput(big.absolutePath, "video", "video/mp4", big.name)),
            id,
        )
        UploadScheduler.schedule(ctx)
        println("BG_ENQUEUED id=$id bytes=" + big.length() + " body=$body")
    }
}
