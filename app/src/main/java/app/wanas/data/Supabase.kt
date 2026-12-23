package app.wanas.data

import android.content.Context
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** نفس مشروع WANAS اللي التطبيق الحالي بيستخدمه — القيم من app.config.ts. */
object WanasConfig {
    const val SUPABASE_URL = "https://jsahypfghttityckdkpu.supabase.co"
    const val SUPABASE_ANON = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImpzYWh5cGZnaHR0aXR5Y2tka3B1Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTMwOTkxNjcsImV4cCI6MjEwODY3NTE2N30.gtEkiOxG38KM0SKfzgvXEHRub77LoxkSGbFGsZCDHAU"
}

data class Profile(
    val id: String,
    val displayName: String?,
    val username: String?,
    val avatarUrl: String?,
)

private const val KEY_TOKEN = "access_token"
private const val KEY_REFRESH = "refresh_token"
private const val KEY_USER = "user_id"
private val JSON = "application/json; charset=utf-8".toMediaType()

class SupabaseClient(context: Context) {
    private val prefs = context.getSharedPreferences("wanas.session", Context.MODE_PRIVATE)
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    val hasSession: Boolean get() = prefs.getString(KEY_TOKEN, null) != null

    fun signOut() {
        prefs.edit().clear().apply()
    }

    /** تسجيل دخول حقيقي على Supabase Auth. */
    fun signIn(email: String, password: String): Result<Unit> {
        return try {
            val payload = JSONObject().put("email", email).put("password", password).toString()
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/auth/v1/token?grant_type=password")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody(JSON))
                .build()
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    Result.failure(Exception(authError(body)))
                } else {
                    val json = JSONObject(body)
                    val token = json.optString("access_token")
                    val user = json.optJSONObject("user")
                    if (token.isEmpty() || user == null) {
                        Result.failure(Exception("رد غير متوقع من السيرفر."))
                    } else {
                        prefs.edit()
                            .putString(KEY_TOKEN, token)
                            .putString(KEY_REFRESH, json.optString("refresh_token"))
                            .putString(KEY_USER, user.optString("id"))
                            .apply()
                        Result.success(Unit)
                    }
                }
            }
        } catch (e: Exception) {
            Result.failure(Exception("مش قادر أوصل للسيرفر. اتأكد من النت."))
        }
    }

    /** الملف الشخصي من جدول profiles — قراءة حقيقية. */
    fun profile(): Profile? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        val uid = prefs.getString(KEY_USER, null) ?: return null
        val url = "${WanasConfig.SUPABASE_URL}/rest/v1/profiles" +
            "?select=id,display_name,username,avatar_url&id=eq.$uid&limit=1"
        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        return try {
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    null
                } else {
                    val array = JSONArray(body)
                    if (array.length() == 0) null else {
                        val row = array.getJSONObject(0)
                        Profile(
                            id = row.optString("id"),
                            displayName = row.optString("display_name").ifEmpty { null },
                            username = row.optString("username").ifEmpty { null },
                            avatarUrl = row.optString("avatar_url").ifEmpty { null },
                        )
                    }
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun authError(body: String): String {
        val raw = try {
            val json = JSONObject(body)
            json.optString("error_description").ifEmpty {
                json.optString("msg").ifEmpty { json.optString("message") }
            }
        } catch (e: Exception) {
            ""
        }
        return when {
            raw.contains("Invalid login credentials", true) -> "البريد أو كلمة المرور غلط."
            raw.contains("Email not confirmed", true) -> "لازم تأكد بريدك الأول."
            raw.isEmpty() -> "مش قادر أدخل. جرّب تاني."
            else -> "مش قادر أدخل. جرّب تاني."
        }
    }
}
