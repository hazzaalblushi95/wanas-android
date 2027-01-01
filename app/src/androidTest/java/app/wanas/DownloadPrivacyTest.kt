package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import app.wanas.ui.DownloadPrivacySheet
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٣٣ — مكوّن download-privacy: درجة عامة + استثناء لكل نوع + علامة مائية + «الافتراضي»،
 * والحفظ الحقيقي عبر RPC `patch_post_music` (نفس اللي RN بينده).
 */
@RunWith(AndroidJUnit4::class)
class DownloadPrivacyTest {

    private val tag = "WanasDlPrivacyTest"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    private fun client(): SupabaseClient {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        return c
    }

    @Test
    fun thePrivacySheetSavesRealScopes() {
        val client = client()
        var postId: String? = null
        var saved = false
        var chips = 0
        var switches = 0
        try {
            postId = client.createPostReturningId("خصوصية تنزيل QA " + System.currentTimeMillis())
            assertNotNull("البوست مااتنشرش", postId)
            rule.setContent {
                WanasTheme {
                    WanasDirection {
                        DownloadPrivacySheet(
                            visible = true,
                            postId = postId!!,
                            onClose = {},
                            clientOverride = client,
                        )
                    }
                }
            }
            rule.waitUntil(10_000) {
                rule.onAllNodesWithTag("dl-scope-all").fetchSemanticsNodes().isNotEmpty()
            }
            chips = listOf("all", "friends", "me").count {
                rule.onAllNodesWithTag("dl-scope-" + it).fetchSemanticsNodes().isNotEmpty()
            } + listOf("image", "video", "file", "voice", "audio").count {
                rule.onAllNodesWithTag("dl-type-" + it + "-inherit").fetchSemanticsNodes().isNotEmpty()
            }
            switches = listOf("dl-watermark", "dl-default").count {
                rule.onAllNodesWithTag(it).fetchSemanticsNodes().isNotEmpty()
            }
            // درجة عامة = الأصدقاء، واستثناء للصور = أنا بس
            rule.onNodeWithTag("dl-scope-friends").performClick()
            rule.waitForIdle()
            Thread.sleep(1200)
            rule.onNodeWithTag("dl-type-image-me").performClick()
            rule.waitForIdle()
            Thread.sleep(1500)
            val m = client.postMusicJson(postId!!)
            saved = m?.optString("dl") == "friends" && m?.optJSONObject("dlt")?.optString("image") == "me"
            Log.i(tag, "DL_PRIVACY_SAVED dl=${m?.optString("dl")} dlt_image=${m?.optJSONObject("dlt")?.optString("image")}")
        } finally {
            postId?.let {
                val ok = client.deletePostRow(it)
                Log.i(tag, "DL_PRIVACY_CLEAN id=$it ok=$ok")
            }
        }
        val ok = chips == 8 && switches == 2 && saved
        Log.i(tag, "DOWNLOAD_PRIVACY ok=$ok chips=$chips switches=$switches saved=$saved")
        assertEquals(8, chips)
        assertEquals(2, switches)
        assertTrue("الحفظ الحقيقي فشل", saved)
    }
}
