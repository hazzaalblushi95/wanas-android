package app.wanas

import android.util.Log
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * شاشة الدخول: الزرار التلاتة لازم يعملوا حاجة فعلية.
 *
 * عبدالله بلّغ إن «نسيت كلمة المرور؟» و«إنشاء حساب» ميتين على الـAPK. الفحص ده بيقيس
 * النتيجة على الشاشة نفسها: الشاشة اللي بتفتح، الحقل اللي بيظهر، والدخول اللي بيوصل.
 */
@RunWith(AndroidJUnit4::class)
class LoginLinksTest {

    private val tag = "WanasLoginLinks"
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun waitForText(text: String, ms: Long = 20_000): Boolean {
        val deadline = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            if (rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()) return true
            Thread.sleep(400)
        }
        return false
    }

    @Test
    fun forgotPasswordOpensTheRecoverScreen() {
        // من غير جلسة، عشان شاشة الدخول هي اللي تظهر
        SupabaseClient(ctx).signOut()
        rule.activityRule.scenario.recreate()
        assertTrue("شاشة الدخول لازم تظهر", waitForText("نسيت كلمة المرور؟"))

        rule.onAllNodesWithText("نسيت كلمة المرور؟", substring = true)[0].performClick()
        val deadline = System.currentTimeMillis() + 15_000
        var shown = false
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            shown = rule.onAllNodes(hasContentDescription("شاشة استعادة كلمة المرور"))
                .fetchSemanticsNodes().isNotEmpty()
            if (shown) break
            Thread.sleep(400)
        }
        Log.i(tag, "LOGIN_FORGOT ok=$shown")
        assertTrue("«نسيت كلمة المرور؟» لازم يفتح شاشة الاستعادة", shown)
    }

    @Test
    fun signupSwitchShowsTheUsernameFieldAndTheCreateButton() {
        SupabaseClient(ctx).signOut()
        rule.activityRule.scenario.recreate()
        assertTrue("شاشة الدخول لازم تظهر", waitForText("معندكش حساب؟ اعمل واحد"))

        rule.onAllNodesWithText("معندكش حساب؟ اعمل واحد", substring = true)[0].performClick()
        rule.waitForIdle()
        Thread.sleep(600)
        rule.waitForIdle()

        val usernameField = rule.onAllNodes(hasText("اسم المستخدم", substring = true))
            .fetchSemanticsNodes().isNotEmpty()
        val createButton = rule.onAllNodes(hasText("إنشاء الحساب وطلب كود التأكيد", substring = true))
            .fetchSemanticsNodes().isNotEmpty()
        Log.i(tag, "LOGIN_SIGNUP_MODE ok=${usernameField && createButton} username=$usernameField button=$createButton")
        assertTrue("وضع الإنشاء لازم يظهر حقل اسم المستخدم", usernameField)
        assertTrue("وضع الإنشاء لازم يغيّر نص الزرار", createButton)
    }

    @Test
    fun theLoginButtonActuallySignsIn() {
        val email = arg("QA_EMAIL")
        val pass = arg("QA_PASSWORD")
        assertTrue("محتاج QA_EMAIL/QA_PASSWORD", email.isNotEmpty() && pass.isNotEmpty())
        SupabaseClient(ctx).signOut()
        rule.activityRule.scenario.recreate()
        assertTrue("شاشة الدخول لازم تظهر", waitForText("كلمة المرور"))

        rule.onAllNodes(hasText("البريد الإلكتروني", substring = true))[0].performTextInput(email)
        rule.onAllNodes(hasText("كلمة المرور", substring = true))[0].performTextInput(pass)
        rule.onAllNodesWithText("دخول", substring = true)[0].performClick()

        val deadline = System.currentTimeMillis() + 40_000
        var home = false
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            home = SupabaseClient(ctx).hasSession &&
                rule.onAllNodes(hasText("الموجز", substring = true)).fetchSemanticsNodes().isNotEmpty()
            if (home) break
            Thread.sleep(500)
        }
        Log.i(tag, "LOGIN_BUTTON ok=$home session=${SupabaseClient(ctx).hasSession}")
        assertTrue("«دخول» لازم يدخل فعلًا ويوصل للرئيسية", home)
    }
}
