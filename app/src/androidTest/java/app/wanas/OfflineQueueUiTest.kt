package app.wanas

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Test
import org.junit.runner.RunWith

/**
 * طابور الرفع بدون نت — بـUiAutomator مش Compose test clock.
 *
 * السبب: لمّا حالة الشبكة بتتغيّر من برّه، الـCompose test clock بيرمي
 * "The current thread must have a looper" جوه LazyColumn. UiAutomator بيتكلم مع
 * الشاشة الحقيقية، و`setText` بيدخل Unicode (عربي) من غير IME خارجي.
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
        val mail = waitFor(By.desc("البريد الإلكتروني"), 8_000) ?: run {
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
    fun postWhileOfflineIsQueuedAndThenPublished() {
        shell("am start -n app.wanas/.MainActivity")
        Thread.sleep(8_000)
        signInIfNeeded()

        val text = "offline queue " + System.currentTimeMillis()
        shell("cmd connectivity airplane-mode enable")
        Thread.sleep(5_000)
        println("OFFLINE_AIRPLANE_ON")

        check(waitFor(By.desc("اكتب بوست"), 30_000) != null) { "composer button missing" }
        waitFor(By.desc("اكتب بوست"), 5_000)?.click()
        val field = waitFor(By.desc("نص البوست"), 20_000) ?: error("composer field missing")
        field.click()
        field.text = text
        Thread.sleep(1_500)
        waitFor(By.desc("نشر البوست"), 10_000)?.click()

        val queued = waitFor(By.textContains("في الطابور"), 90_000) != null
        println("OFFLINE_QUEUED=$queued text=$text")

        shell("cmd connectivity airplane-mode disable")
        Thread.sleep(8_000)
        println("OFFLINE_AIRPLANE_OFF")

        val drained = device.wait(Until.hasObject(By.text(text)), 180_000)
        println("OFFLINE_DRAINED=$drained text=$text")
        check(queued) { "post was not queued while offline" }
        check(drained) { "queued post never appeared after the network came back" }
    }
}
