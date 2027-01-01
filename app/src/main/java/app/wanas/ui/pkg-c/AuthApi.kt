package app.wanas.ui.pkg_c

import android.content.Context
import android.util.Log
import app.wanas.data.WanasConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * شاشات الدخول الفرعية — استعادة كلمة المرور · كود الدخول · تأكيد الإيميل · التحقق بخطوتين.
 *
 * كلها على GoTrue الحقيقي (`/auth/v1/...`) بمفتاح anon، والجلسة بتتحفظ في نفس
 * `wanas.session` اللي `SupabaseClient.signIn` بيكتب فيه (نفس المفاتيح بالحرف).
 *
 * ملاحظة: بعد نجاح الدخول من هنا، `WanasApp` مش بيراقب الجلسة — بيقراها مرة واحدة عند
 * الإقلاع. فالشاشة بتقول للمستخدم الحقيقة («الجلسة اتحفظت — اقفل التطبيق وافتحه»)
 * بدل ما تدّعي إنه دخل.
 */

internal data class AuthResult(val ok: Boolean, val message: String? = null, val session: Boolean = false)

internal data class MfaFactor(val id: String, val name: String, val status: String, val type: String)

internal data class MfaEnroll(val id: String, val secret: String, val uri: String, val qr: String)

internal class AuthApi(private val ctx: Context) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private fun prefs() = ctx.getSharedPreferences("wanas.session", Context.MODE_PRIVATE)

    private fun token(): String? = prefs().getString("access_token", null)

    fun hasSession(): Boolean = !token().isNullOrBlank()

    /** التوكن الحالي — للقراءة بس (بند ٦٢). */
    fun accessToken(): String? = token()

    /** مستوى الأمان من JWT (`aal` claim) — زي getAuthenticatorAssuranceLevel في Supabase. */
    fun aalClaim(): String {
        val t = token() ?: return "aal1"
        val parts = t.split(".")
        if (parts.size < 2) return "aal1"
        return try {
            val raw = android.util.Base64.decode(
                parts[1],
                android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING,
            )
            JSONObject(String(raw, Charsets.UTF_8)).optString("aal").ifEmpty { "aal1" }
        } catch (e: Exception) {
            "aal1"
        }
    }

    /** أول عامل TOTP متحقَّق منه، أو null. */
    fun verifiedTotpId(): String? =
        factors().firstOrNull { it.status == "verified" && it.type == "totp" }?.id

    /** هل الجلسة محتاجة كود التحقق بخطوتين قبل أي شاشة؟ (بند ٦٢) */
    fun needsSecondFactor(): Boolean {
        if (!hasSession()) return false
        val current = aalClaim()
        if (current == "aal2") return false
        return verifiedTotpId() != null
    }

    // ------------------------------------------------------------------ نقل

    private fun call(method: String, path: String, body: JSONObject?, auth: Boolean): Pair<Int, String> {
        val b = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + path)
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Content-Type", "application/json")
        if (auth) {
            val t = token()
            if (t.isNullOrBlank()) return 401 to "no_session"
            b.addHeader("Authorization", "Bearer $t")
        }
        when (method) {
            "POST" -> b.post((body ?: JSONObject()).toString().toRequestBody(jsonType))
            "DELETE" -> b.delete()
            else -> b.get()
        }
        return try {
            http.newCall(b.build()).execute().use { r ->
                val text = r.body?.string().orEmpty()
                if (!r.isSuccessful) Log.w("WanasAuth", "$method $path -> ${r.code} ${text.take(160)}")
                r.code to text
            }
        } catch (e: Exception) {
            Log.e("WanasAuth", "$method $path threw ${e.message}")
            0 to ""
        }
    }

    private fun errorText(code: Int, text: String): String {
        if (code == 0) return StringsC.t("auth.network")
        val raw = try {
            val o = JSONObject(text)
            o.optString("msg")
                .ifEmpty { o.optString("error_description") }
                .ifEmpty { o.optString("message") }
                .ifEmpty { o.optString("error") }
        } catch (e: Exception) {
            ""
        }
        val lower = raw.lowercase()
        return when {
            lower.contains("invalid login credentials") -> StringsC.t("auth.badCredentials")
            lower.contains("email not confirmed") -> StringsC.t("auth.emailNotConfirmed")
            lower.contains("for security purposes") || lower.contains("only request this after") ->
                StringsC.t("auth.tooSoon")
            lower.contains("signups not allowed") || lower.contains("user not found") ->
                StringsC.t("auth.noAccount")
            lower.contains("token has expired") || lower.contains("invalid") && lower.contains("token") ->
                StringsC.t("auth.badCode")
            code == 401 || code == 403 -> StringsC.t("auth.sessionEnded")
            else -> serverError(raw, StringsC.t("auth.failed"))
        }
    }

    private fun saveSession(text: String): Boolean {
        return try {
            val o = JSONObject(text)
            val access = o.optString("access_token")
            val user = o.optJSONObject("user")
            if (access.isEmpty() || user == null) return false
            prefs().edit()
                .putString("access_token", access)
                .putString("refresh_token", o.optString("refresh_token"))
                .putString("user_id", user.optString("id"))
                .commit()
        } catch (e: Exception) {
            Log.e("WanasAuth", "saveSession ${e.message}")
            false
        }
    }

    // ------------------------------------------------------------------ استعادة كلمة المرور

    fun recover(email: String): AuthResult {
        val (code, text) = call("POST", "/auth/v1/recover", JSONObject().put("email", email), false)
        return if (code in 200..299) AuthResult(true) else AuthResult(false, errorText(code, text))
    }

    // ------------------------------------------------------------------ إنشاء حساب

    /**
     * إنشاء حساب جديد — نفس عقد RN في `app/auth.tsx`: البريد وكلمة المرور والاسم
     * في `data.username`/`data.display_name`. السيرفر بيرجّع مستخدم من غير جلسة لما
     * تأكيد البريد مطلوب، وده اللي بيودّي شاشة «تأكيد البريد».
     */
    fun signup(email: String, password: String, username: String): AuthResult {
        val body = JSONObject()
            .put("email", email)
            .put("password", password)
            .put("data", JSONObject().put("username", username).put("display_name", username))
        val (code, text) = call("POST", "/auth/v1/signup", body, false)
        if (code !in 200..299) return AuthResult(false, errorText(code, text))
        val hasSession = saveSession(text)
        return AuthResult(true, session = hasSession)
    }

    // ------------------------------------------------------------------ الدخول بكود

    fun sendLoginCode(email: String): AuthResult {
        val body = JSONObject().put("email", email).put("create_user", false)
        val (code, text) = call("POST", "/auth/v1/otp", body, false)
        return if (code in 200..299) AuthResult(true) else AuthResult(false, errorText(code, text))
    }

    /** تأكيد كود الإيميل (دخول أو تأكيد حساب) — وبيحفظ الجلسة لو رجعت. */
    fun verifyEmailCode(email: String, code: String, type: String): AuthResult {
        val body = JSONObject().put("type", type).put("email", email).put("token", code.trim())
        val (status, text) = call("POST", "/auth/v1/verify", body, false)
        if (status !in 200..299) return AuthResult(false, errorText(status, text))
        val saved = saveSession(text)
        return if (saved) AuthResult(true, session = true) else AuthResult(false, StringsC.t("auth.noSessionBack"))
    }

    fun resendSignup(email: String): AuthResult {
        val body = JSONObject().put("type", "signup").put("email", email)
        val (code, text) = call("POST", "/auth/v1/resend", body, false)
        return if (code in 200..299) AuthResult(true) else AuthResult(false, errorText(code, text))
    }

    /** إيميل المستخدم الحالي وحالة تأكيده — من /auth/v1/user. */
    fun currentUser(): Pair<String, Boolean>? {
        val (code, text) = call("GET", "/auth/v1/user", null, true)
        if (code != 200) return null
        return try {
            val o = JSONObject(text)
            val email = o.optString("email")
            if (email.isEmpty()) null else email to (o.optString("email_confirmed_at").isNotEmpty() && o.optString("email_confirmed_at") != "null")
        } catch (e: Exception) {
            null
        }
    }

    // ------------------------------------------------------------------ التحقق بخطوتين (TOTP)

    fun factors(): List<MfaFactor> {
        val (code, text) = call("GET", "/auth/v1/factors", null, true)
        if (code != 200) return emptyList()
        val a = try { JSONArray(text) } catch (e: Exception) { JSONArray() }
        val out = ArrayList<MfaFactor>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            out.add(
                MfaFactor(
                    id = o.optString("id"),
                    name = o.optString("friendly_name").ifEmpty { "تطبيق المصادقة" },
                    status = o.optString("status").ifEmpty { "unverified" },
                    type = o.optString("factor_type").ifEmpty { "totp" },
                ),
            )
        }
        return out
    }

    fun enrollTotp(name: String): MfaEnroll? {
        val body = JSONObject().put("factor_type", "totp").put("friendly_name", name)
        val (code, text) = call("POST", "/auth/v1/factors", body, true)
        if (code !in 200..299) return null
        return try {
            val o = JSONObject(text)
            val totp = o.optJSONObject("totp")
            val id = o.optString("id")
            val secret = totp?.optString("secret").orEmpty()
            val uri = totp?.optString("uri").orEmpty()
            val qr = totp?.optString("qr_code").orEmpty()
            if (id.isEmpty() || secret.isEmpty()) null else MfaEnroll(id, secret, uri, qr)
        } catch (e: Exception) {
            null
        }
    }

    fun challenge(factorId: String): String? {
        val (code, text) = call("POST", "/auth/v1/factors/$factorId/challenge", JSONObject(), true)
        if (code !in 200..299) return null
        return try {
            JSONObject(text).optString("id").takeIf { it.isNotEmpty() }
        } catch (e: Exception) {
            null
        }
    }

    fun verifyFactor(factorId: String, challengeId: String, code: String): AuthResult {
        val body = JSONObject().put("challenge_id", challengeId).put("code", code.trim())
        val (status, text) = call("POST", "/auth/v1/factors/$factorId/verify", body, true)
        if (status !in 200..299) return AuthResult(false, errorText(status, text))
        val saved = saveSession(text)
        return if (saved) AuthResult(true, session = true) else AuthResult(true)
    }

    fun unenroll(factorId: String): AuthResult {
        val (code, text) = call("DELETE", "/auth/v1/factors/$factorId", null, true)
        return if (code in 200..299) AuthResult(true) else AuthResult(false, errorText(code, text))
    }
}
