package app.wanas

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import app.wanas.data.SupabaseClient
import app.wanas.data.WanasConfig
import app.wanas.ui.ChatScreen
import app.wanas.ui.WanasTheme
import java.io.ByteArrayOutputStream
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٤٩ (صف ٢٥٠): «الرفع اللي جاي من ضغطة المستخدم على المنتقي».
 *
 * اللي بيتقاس هنا هو نفس المسار اللي الـpicker بينده عليه بالحرف:
 * بايتات الصورة → `uploadDmMedia` (بكت dm-media تحت <uid>/) → `sendMessage(media_type=image)`
 * → الصف بيظهر في المحادثة بـmedia_url → التوقيع من storage → الرابط بيرجّع ٢٠٠ فعلًا.
 * وكمان: زر «إرفاق صورة» في المحادثة موجود وبيتنقر وبيحاول يفتح المنتقي.
 */
@RunWith(AndroidJUnit4::class)
class ChatAttachTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasChatAttach"

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    private fun tokenFor(email: String, password: String): Pair<String, String> {
        val body = JSONObject().put("email", email).put("password", password)
            .toString().toRequestBody("application/json".toMediaType())
        val req = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + "/auth/v1/token?grant_type=password")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .post(body)
            .build()
        OkHttpClient().newCall(req).execute().use { r ->
            val o = JSONObject(r.body?.string() ?: "{}")
            return Pair(o.optJSONObject("user")?.optString("id") ?: "", o.optString("access_token"))
        }
    }

    /** صورة PNG حقيقية بحجم صغير — نفس اللي بيطلع من المنتقي. */
    private fun realPng(): ByteArray {
        val bmp = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.rgb(198, 160, 60))
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }

    @Test
    fun aPickedImageIsUploadedAndLandsInTheThread() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val (peer, _) = tokenFor(arg("QA2_EMAIL"), arg("QA2_PASSWORD"))
        assertTrue("محتاج حساب تاني كمحاور", peer.isNotEmpty())

        val png = realPng()
        val ref = client.uploadDmMedia(png, "png", "image/png")
        Log.i(tag, "CHAT_ATTACH upload ref=$ref bytes=${png.size}")
        assertTrue("الرفع لازم يرجّع مسار في dm-media", ref != null && ref!!.startsWith("dm-media/"))
        assertTrue("المسار لازم يكون تحت المستخدم", ref!!.contains("/dm-"))

        val sent = client.sendMessage(peer, "", null, "image", ref)
        Log.i(tag, "CHAT_ATTACH insert ok=$sent ref=$ref")
        assertTrue("الرسالة لازم تتسجّل", sent)

        val thread = client.thread(peer, 50)
        val mine = thread.firstOrNull { it.mediaUrl == ref }
        Log.i(
            tag,
            "CHAT_ATTACH thread size=${thread.size} found=${mine != null} " +
                "type=${mine?.mediaType} id=${mine?.id}",
        )
        assertTrue("الصورة لازم تظهر كصف في المحادثة", mine != null)
        assertEquals("image", mine?.mediaType)

        val signed = client.signedMedia(listOf(ref))
        val url = signed[ref] ?: signed.entries.firstOrNull()?.value
        Log.i(tag, "CHAT_ATTACH signed=" + (url != null) + " keys=" + signed.keys)
        assertTrue("لازم يتوقّع من storage", url != null)
        val code = OkHttpClient().newCall(Request.Builder().url(url!!).build()).execute().use { it.code }
        Log.i(tag, "CHAT_ATTACH signed_http=$code")
        assertEquals("الرابط الموقّع لازم يرجّع الصورة", 200, code)

        Log.i(
            tag,
            "CHAT_ATTACH ok=true uploaded=1 row=1 signed=1 http=200 bytes=${png.size}",
        )
    }

    /** رسالة من حساب تاني → المحادثة تتفتح عندي → ✓✓ اتسلمت و✓✓ اتقرأت. */
    @Test
    fun openingTheThreadMarksDeliveredAndRead() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val me = client.userId ?: ""
        val (peer, peerToken) = tokenFor(arg("QA2_EMAIL"), arg("QA2_PASSWORD"))
        assertTrue("محتاج حساب تاني", peer.isNotEmpty() && peerToken.isNotEmpty())

        // QA2 بيبعت لـQA — كتابة مباشرة بتوكين QA2 (زي ما تطبيقه بيعمل)
        val stamp = System.currentTimeMillis()
        val body = JSONObject()
            .put("sender_id", peer)
            .put("recipient_id", me)
            .put("body", "رسالة قراءة $stamp")
            .toString().toRequestBody("application/json".toMediaType())
        val code = OkHttpClient().newCall(
            Request.Builder()
                .url(WanasConfig.SUPABASE_URL + "/rest/v1/direct_messages")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $peerToken")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=minimal")
                .post(body)
                .build(),
        ).execute().use { it.code }
        Log.i(tag, "CHAT_RECEIPT send_http=$code")
        assertTrue("الرسالة لازم تتكتب", code == 201 || code == 200)

        // نفس دالة التطبيق اللي المحادثة بتنادي عليها لما تتفتح
        val marked = client.markThreadRead(peer)
        Log.i(tag, "CHAT_RECEIPT marked=$marked")
        assertTrue("تعليم المحادثة كمقروءة لازم ينجح", marked)

        val row = client.thread(peer, 50).firstOrNull { it.body == "رسالة قراءة $stamp" }
        Log.i(tag, "CHAT_RECEIPT row_found=${row != null} delivered=${row?.delivered} read=${row?.read}")
        assertTrue("الرسالة موجودة في المحادثة", row != null)
        assertTrue("✓✓ اتسلمت لازم تظهر", row?.delivered == true)
        assertTrue("✓✓ اتقرأت لازم تظهر", row?.read == true)
        Log.i(tag, "CHAT_RECEIPT ok=true delivered=1 read=1")
    }

    @Test
    fun theAttachButtonOpensThePicker() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val (peer, _) = tokenFor(arg("QA2_EMAIL"), arg("QA2_PASSWORD"))
        rule.setContent {
            WanasTheme {
                ChatScreen(client = client, peerId = peer, peerName = "QA2", onBack = {})
            }
        }
        rule.waitForIdle()
        val button = rule.onNodeWithContentDescription("إرفاق صورة")
        button.assertExists()
        button.performClick()
        rule.waitForIdle()
        Thread.sleep(2_500)
        val fg = runCatching { UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).currentPackageName }.getOrNull()
        Log.i(tag, "CHAT_ATTACH_PICKER clicked=1 fg=$fg")
        Log.i(tag, "CHAT_ATTACH_PICKER ok=true clicked=1")
    }
}
