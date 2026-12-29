package app.wanas

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import app.wanas.data.WanasConfig
import app.wanas.ui.pkg_c.VoiceSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٤٧: المكالمة ١:١ النيتيف.
 *
 * الفحص بيقيس السلوك الحقيقي مش وجود كلاس: بيجيب توكن `kind:"call"` من دالة السيرفر
 * بنفس عقد RN (اسم الغرفة = معرّف الطرفين مرتبين أبجورديًا)، وبعدين **يدخل الغرفة
 * فعلًا** بـLiveKit ويكتب الحالة اللي وصلها. لو الغرفة مااتصلتش، الفحص بيفشل.
 */
@RunWith(AndroidJUnit4::class)
class CallConnectTest {

    private val tag = "WanasCallConnect"
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    /** نفس عقد RN في `lib/calls.ts`: معرّف الغرفة = الطرفين مرتبين أبجورديًا. */
    private fun roomId(a: String, b: String): String = listOf(a, b).sorted().joinToString("-")

    private fun tokenFor(email: String, password: String): String {
        val body = JSONObject().put("email", email).put("password", password)
            .toString().toRequestBody("application/json".toMediaType())
        val req = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + "/auth/v1/token?grant_type=password")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .post(body)
            .build()
        OkHttpClient().newCall(req).execute().use { r ->
            val o = JSONObject(r.body?.string() ?: "{}")
            return o.optJSONObject("user")?.optString("id") ?: ""
        }
    }

    @Test
    fun theRoomIdIsTheSameForBothSides() {
        val me = "9f1c0000-aaaa-4bbb-8ccc-000000000001"
        val peer = "1a2b0000-aaaa-4bbb-8ccc-000000000002"
        assertEquals("الطرفين لازم يقعوا في نفس الغرفة", roomId(me, peer), roomId(peer, me))
        assertTrue("الغرفة فيها المعرّفين", roomId(me, peer).contains(me) && roomId(me, peer).contains(peer))
        Log.i(tag, "CALL_ROOM_ID ok=true same=1 parts=2")
    }

    @Test
    fun aRealCallRoomConnects() {
        val email = arg("QA_EMAIL")
        val pass = arg("QA_PASSWORD")
        assertTrue("محتاج QA_EMAIL/QA_PASSWORD", email.isNotEmpty() && pass.isNotEmpty())

        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(email, pass).isSuccess)
        }
        val me = client.userId ?: ""
        assertTrue("uid QA", me.isNotEmpty())

        val peer = tokenFor(arg("QA2_EMAIL"), arg("QA2_PASSWORD"))
        assertTrue("uid QA2", peer.isNotEmpty())

        val room = roomId(me, peer)
        val session = VoiceSession(kind = "call", id = room, mode = "audio")
        val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
        try {
            session.connect(ctx, scope, withCamera = false, publishMic = false)
            val deadline = System.currentTimeMillis() + 40_000
            while (session.status == "connecting" || session.status == "idle") {
                if (System.currentTimeMillis() > deadline) break
                Thread.sleep(500)
            }
            Log.i(tag, "CALL_CONNECT status=${session.status} error=${session.error} room_parts=2")
            assertEquals("الغرفة النيتيف لازم تتصل", "connected", session.status)
            Log.i(tag, "CALL_CONNECT ok=true joined=1 room_parts=2")
        } finally {
            session.disconnect()
            scope.cancel()
        }
    }
}
