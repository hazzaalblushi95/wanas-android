package app.wanas

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * النشر من الواجهة وقت انقطاع النت: لازم يروح الطابور، وبعد رجوع النت ينشر لوحده.
 *
 * بنقطع النت ببروكسي ميت (`http_proxy 127.0.0.1:1`) مش بوضع الطيران — الطيران على
 * المحاكي مش بيقطع فعلًا، والبروكسي بيخلّي كل طلب HTTP يفشل فورًا والتطبيق يمشي
 * في مسار الفشل الصح.
 */
@RunWith(AndroidJUnit4::class)
class OfflineQueueUiTest {

    private val inst = InstrumentationRegistry.getInstrumentation()
    private val device: UiDevice = UiDevice.getInstance(inst)

    private fun shell(cmd: String) {
        inst.uiAutomation.executeShellCommand(cmd).close()
    }

    private fun arg(key: String): String =
        InstrumentationRegistry.getArguments().getString(key) ?: ""

    private fun waitFor(by: BySelector, timeout: Long): UiObject2? =
        device.wait(Until.findObject(by), timeout)

    private fun signInIfNeeded() {
        val mail = waitFor(By.desc("البريد الإلكتروني"), 10_000)
        if (mail == null) {
            println("OFFLINE_ALREADY_SIGNED_IN")
            return
        }
        val email = arg("QA_EMAIL")
        val password = arg("QA_PASSWORD")
        require(email.isNotBlank() && password.isNotBlank()) { "no credentials" }
        mail.text = email
        waitFor(By.desc("كلمة المرور"), 5_000)?.text = password
        waitFor(By.text("دخول"), 5_000)?.click()
        check(waitFor(By.desc("اكتب بوست"), 90_000) != null) { "sign-in failed" }
        println("OFFLINE_SIGNED_IN")
    }

    @Test
    fun publishWhileOfflineGoesToTheQueueAndPostsLater() {
        // ممنوع force-stop هنا: الاختبار شغال جوّه عملية التطبيق نفسها، فقتله بيقتل الاختبار
        // (شوفناها: "Instrumentation run failed due to Process crashed" بعد 0.6 ثانية).
        shell("am start -n app.wanas/.MainActivity")
        Thread.sleep(8_000)
        signInIfNeeded()

        val text = "offline queue " + System.currentTimeMillis()

        // بروكسي ميت: الشبكة شغالة لكن كل طلب HTTP بيفشل
        shell("settings put global http_proxy 127.0.0.1:1")
        Thread.sleep(2_000)
        println("OFFLINE_PROXY_ON")

        check(waitFor(By.desc("اكتب بوست"), 30_000) != null) { "composer button missing" }
        waitFor(By.desc("اكتب بوست"), 5_000)?.click()
        val field = waitFor(By.desc("نص البوست"), 20_000) ?: error("composer field missing")
        field.click()
        field.text = text
        Thread.sleep(1_000)
        waitFor(By.desc("نشر البوست"), 10_000)?.click()

        val queued = waitFor(By.textContains("في الطابور"), 60_000) != null
        println("OFFLINE_QUEUED=$queued text=$text")
        assertTrue("the composer must put the post in the queue when publishing fails", queued)

        // نقفل الشيت، نشيل البروكسي، ونستنى البوست ينشر لوحده
        device.pressBack()
        Thread.sleep(1_500)
        shell("settings put global http_proxy :0")
        Thread.sleep(5_000)
        println("OFFLINE_PROXY_OFF")

        val drained = device.wait(Until.hasObject(By.text(text)), 240_000)
        println("OFFLINE_DRAINED=$drained text=$text")
        assertTrue("the queued post must appear once the network is back", drained)
    }
}
