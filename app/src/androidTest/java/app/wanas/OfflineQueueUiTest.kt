package app.wanas

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.WanasConfig
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٨٢ — الفشل في النشر من الواجهة لازم يحوّل البوست للطابور.
 *
 * النت مقطوع **من جوه البيلد** مش بإعداد نظام: البيلد ده بيتعمل بـ
 * `-PapiBaseUrl=https://127.0.0.1:1/` (شوف focus.yml)، فكل طلب HTTP بيفشل فورًا
 * وده مش معتمد على `settings put global http_proxy` ولا على صلاحيات المحاكي.
 *
 * الطابور نفسه (حفظ · بقاء بعد قراءة جديدة · تصريف لما النت يرجع) بيتغطّى في
 * `UploadQueueTest` على البيلد العادي — كل اختبار بيثبت حاجة واحدة.
 *
 * الترتيب مهم: السويت العادي بيشتغل الأول ويسجّل الدخول، وبعدين البيلد الميت
 * بيتثبّت فوقه (البيانات بتفضل) فالجلسة موجودة. مفيش تسجيل دخول هنا لأن النت مقطوع.
 */
@RunWith(AndroidJUnit4::class)
class OfflineQueueUiTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun visible(desc: String, timeout: Long = 30_000): Boolean = runCatching {
        rule.waitUntil(timeout) {
            runCatching { rule.onNodeWithContentDescription(desc).assertIsDisplayed(); true }
                .getOrDefault(false)
        }
        true
    }.getOrDefault(false)

    private fun hasText(sub: String): Boolean =
        rule.onAllNodesWithText(sub, substring = true).fetchSemanticsNodes().isNotEmpty()

    private val realUrl = WanasConfig.SUPABASE_URL

    @After
    fun restoreUrl() {
        WanasConfig.SUPABASE_URL = realUrl
        println("OFFLINE_URL_RESTORED=$realUrl")
    }

    @Test
    fun publishWhileOfflineGoesToTheQueue() {
        println("OFFLINE_API_BEFORE=" + WanasConfig.SUPABASE_URL)
        assertTrue(
            "this test must start on the real build, got " + WanasConfig.SUPABASE_URL,
            !WanasConfig.SUPABASE_URL.contains("127.0.0.1"),
        )

        // الجلسة من السويت اللي قبله على نفس الحساب (نفس البيلد — مفيش إعادة تثبيت)
        check(visible("اكتب بوست", 60_000)) { "no session — run the online suite first" }
        println("OFFLINE_SESSION_OK")

        // من هنا: كل طلب OkHttp بيروح لعنوان ميت. النت «ظاهر» للـConnectivityManager
        // لكن الطلبات نفسها فاشلة — وده بالظبط السيناريو اللي ضيّع البوست قبل الإصلاح.
        WanasConfig.SUPABASE_URL = "https://127.0.0.1:1"
        println("OFFLINE_API=https://127.0.0.1:1")

        val text = "offline queue " + System.currentTimeMillis()
        rule.onNodeWithContentDescription("اكتب بوست").performClick()
        check(visible("نص البوست", 30_000)) { "composer field missing" }
        val field = rule.onNodeWithContentDescription("نص البوست")
        field.performClick()
        field.performTextInput(text)
        rule.waitForIdle()

        // قبل ما ندوس «انشر»: لازم نتأكد إن النص دخل الخانة فعلًا، وإلا الزرار معطّل
        // والفشل هيبقى فشل كتابة مش فشل طابور.
        val typed = hasText(text)
        println("COMPOSER_TEXT_OK=$typed text=$text")
        assertTrue("the composer field must actually contain the text before publishing", typed)

        rule.onNodeWithContentDescription("نشر البوست").performClick()

        val queued = runCatching {
            rule.waitUntil(90_000) { hasText("في الطابور") }
            true
        }.getOrDefault(false)
        println("OFFLINE_QUEUED=$queued")
        println("OFFLINE_POST_VISIBLE=" + hasText(text))
        assertTrue("the composer must put the post in the queue when publishing fails", queued)
    }
}
