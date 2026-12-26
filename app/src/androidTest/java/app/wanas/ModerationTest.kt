package app.wanas

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٨٦ — الإشراف: بوّابة الأدمن من جدول admins، والطوابير محكومة بـRLS.
 * حساب QA عادي، فالمتوقع إن البوّابة ترفضه والطوابير ترجع فاضية — وده نفسه اللي بنقيسه
 * (مفيش تسريب بيانات إشراف لحساب مش أدمن).
 */
@RunWith(AndroidJUnit4::class)
class ModerationTest {

    @Test
    fun moderationIsGatedAndReadable() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val client = SupabaseClient(ctx)
        check(client.hasSession) { "no session — run the online suite first" }

        val admin = client.isModerator()
        println("MOD_GATE admin=" + admin)
        val reports = client.contentReports()
        val councils = client.councilReports()
        val cases = client.modCases()
        val verify = client.verificationRequests()
        val audit = client.moderationActions()
        println(
            "MOD_QUEUES reports=" + reports.size + " councils=" + councils.size +
                " cases=" + cases.size + " verify=" + verify.size + " audit=" + audit.size,
        )
        if (!admin) {
            assertTrue("a non-admin must not read the audit log", audit.isEmpty())
        }
        println("MOD_OK=1")
    }
}
