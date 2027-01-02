package app.wanas.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import android.content.Context
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.TimeUnit

/** نفس مشروع WANAS اللي التطبيق الحالي بيستخدمه — القيم من app.config.ts. */
object WanasConfig {
    // العنوان الافتراضي من BuildConfig. `var` عشان اختبار «النشر فشل» (بند ٢٨٢) يوجّهه
    // لعنوان ميت بعد تسجيل دخول حقيقي — كل طلب OkHttp بيفشل فعلًا، مش mock.
    @Volatile
    var SUPABASE_URL: String = app.wanas.BuildConfig.API_BASE_URL
    const val SUPABASE_ANON = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImpzYWh5cGZnaHR0aXR5Y2tka3B1Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTMwOTkxNjcsImV4cCI6MjEwODY3NTE2N30.gtEkiOxG38KM0SKfzgvXEHRub77LoxkSGbFGsZCDHAU"
}

data class ReactionRow(val postId: String, val userId: String, val reaction: String)

data class Reactor(
    val postId: String,
    val reaction: String,
    val name: String,
    val username: String,
    val avatarUrl: String?,
    /** صاحب التفاعل — محتاجه للمتابعة وللفتح على البروفايل (شيت «مين تفاعل»). */
    val userId: String = "",
)

data class ChatMessage(
    val id: String,
    val body: String,
    val mine: Boolean,
    val createdAt: String,
    val delivered: Boolean = false,
    val read: Boolean = false,
    val replyTo: String? = null,
    val mediaType: String? = null,
    val mediaUrl: String? = null,
    val pinned: Boolean = false,
)

data class AppNotification(
    val id: String,
    val kind: String,
    val text: String,
    val actorName: String?,
    val createdAt: String,
    val read: Boolean,
)

data class MajlisRoom(
    val id: String,
    val title: String,
    val topic: String?,
    val hostName: String,
    val hostUsername: String?,
    val live: Boolean,
    val listeners: Int,
    /** التصنيف من `settings.category` — نفس اللي RN بتقراه في app/(tabs)/councils.tsx. */
    val category: String? = null,
    /** وسوم المجلس من `settings.tags`. */
    val tags: List<String> = emptyList(),
    /** حالة المجلس من `majlis_rooms.status` — `scheduled` معناها مجلس قادم (زي RN). */
    val status: String? = null,
)

data class Conversation(
    val peerId: String,
    val name: String,
    val username: String?,
    val lastBody: String,
    val lastAt: String,
    val unread: Int,
    val mine: Boolean,
    /** نوع آخر رسالة (`media_type`) — منه بنطلع معاينة زي RN. */
    val lastType: String? = null,
    /** صورة الطرف التاني موقّعة وجاهزة للعرض — زي `<Avatar userId>` في RN. */
    val avatarUrl: String? = null,
)

data class Person(
    val id: String,
    val name: String?,
    val username: String?,
    val avatarUrl: String?,
)

data class Profile(
    val id: String,
    val displayName: String?,
    val username: String?,
    val avatarUrl: String?,
    val coverUrl: String? = null,
    val bio: String? = null,
    val linkUrl: String? = null,
    val city: String? = null,
    val work: String? = null,
    val education: String? = null,
    val socialStatus: String? = null,
    val verified: Boolean = false,
    val tone: String? = null,
)

private const val KEY_TOKEN = "access_token"
private const val KEY_REFRESH = "refresh_token"
private const val KEY_USER = "user_id"
private val JSON = "application/json; charset=utf-8".toMediaType()

/** مبالغ الهدايا المسموحة — نفس قائمة RN بالحرف. */
val GIFT_AMOUNTS = listOf(1, 5, 10, 25, 50, 100)

data class Squad(
    val id: String,
    val name: String,
    val emoji: String,
    val theme: String,
    val maxMembers: Int,
    val inviteCode: String,
    val myRole: String? = null,
)

data class SquadMember(
    val userId: String,
    val name: String?,
    val username: String?,
    val role: String,
)

data class SquadInvite(
    val id: String,
    val squadId: String,
    val name: String,
    val emoji: String,
)

data class PagePost(
    val id: String,
    val body: String,
    val mediaUrl: String? = null,
    val mediaType: String? = null,
    val createdAt: String = "",
)

data class PageRow(
    val id: String,
    val name: String,
    val handle: String,
    val category: String?,
    val about: String?,
    val verified: Boolean,
    val avatarUrl: String? = null,
    val coverUrl: String? = null,
    val createdAt: String? = null,
    val mine: Boolean = true,
)

data class StarredMessage(
    val id: String,
    val peerName: String,
    val body: String,
    val at: String = "",
)

data class ProfileVisitor(val name: String, val at: String)

data class PrivacySettings(
    val hideFollowers: Boolean = false,
    val hideFollowing: Boolean = false,
    val hideFriends: Boolean = false,
    val locked: Boolean = false,
    val tagPolicy: String = "everyone",
)

data class SearchHit(val id: String, val title: String, val kind: String)

data class ThankCard(val id: String, val message: String, val at: String)
data class RemixRequest(
    val id: String,
    val postId: String,
    val incoming: Boolean,
    val status: String,
    val at: String,
)

data class Capsule(
    val id: String,
    val title: String,
    val body: String,
    val openAt: String,
    val openedAt: String,
    val audience: String,
)

data class MemoryItem(val id: String, val body: String, val yearsAgo: Int, val date: String)

data class StoryItem(
    val id: String,
    val userId: String,
    val mediaUrl: String,
    val mediaType: String?,
    val caption: String?,
    val audience: String?,
    val createdAt: String,
    val views: Int = 0,
)

data class PublicStoryItem(
    val id: String,
    val userId: String,
    val mediaUrl: String,
    val mediaType: String?,
    val caption: String?,
    val createdAt: String,
)

data class StickerRow(val id: String, val label: String?, val imagePath: String, val ownerId: String?)

data class StampRow(val id: String, val name: String, val imageUrl: String, val soundUrl: String?)

data class HighlightRow(
    val id: String,
    val title: String,
    val coverUrl: String?,
    val firstMedia: String?,
    val mediaType: String?,
    val caption: String?,
    val count: Int,
    val createdAt: String,
)

class SupabaseClient(context: Context) {

    /** أي فشل شبكة بيتسجل بمسمّاه — مفيش فشل صامت في الطبقة دي. */
    private fun netLog(where: String, detail: String) {
        android.util.Log.e("WanasNet", "$where: $detail")
    }
    private val prefs = context.getSharedPreferences("wanas.session", Context.MODE_PRIVATE)
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    val hasSession: Boolean get() = prefs.getString(KEY_TOKEN, null) != null

    /** رقم المستخدم الحالي من الجلسة المحفوظة. */
    fun myUserId(): String? = prefs.getString(KEY_USER, null)

    /**
     * بند ٢٢٩: هل المستخدم قبل قواعد المجتمع؟ بيقرا `user_metadata.rules_accepted_at`
     * من حساب المصادقة نفسه — نفس اللي RN بيعمله في `components/auth-gate.tsx`.
     */
    fun rulesAcceptedAt(): String? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        val request = Request.Builder()
            .url("${WanasConfig.SUPABASE_URL}/auth/v1/user")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer " + token)
            .get()
            .build()
        return try {
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val meta = JSONObject(response.body?.string().orEmpty()).optJSONObject("user_metadata")
                meta?.optString("rules_accepted_at")?.takeIf { it.isNotBlank() && it != "null" }
            }
        } catch (e: Exception) {
            null
        }
    }

    /** تصفير القبول (للاختبارات بس) — بيرجّع الحساب لحالة «أول دخول» عشان البوابة تتثبت كل ران. */
    fun resetRulesAcceptance(): Boolean {
        val token = prefs.getString(KEY_TOKEN, null) ?: return false
        val payload = JSONObject().put("data", JSONObject().put("rules_accepted_at", org.json.JSONObject.NULL)).toString()
        val request = Request.Builder()
            .url("${WanasConfig.SUPABASE_URL}/auth/v1/user")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer " + token)
            .addHeader("Content-Type", "application/json")
            .put(payload.toRequestBody(JSON))
            .build()
        return try {
            http.newCall(request).execute().use { response ->
                android.util.Log.i("WanasRules", "RULES_RESET ok=" + response.isSuccessful)
                response.isSuccessful
            }
        } catch (e: Exception) {
            android.util.Log.i("WanasRules", "RULES_RESET ok=false")
            false
        }
    }

    /** تسجيل القبول على الحساب — نفس `supabase.auth.updateUser({data:{rules_accepted_at}})` في RN. */
    fun acceptRules(): Boolean {
        val token = prefs.getString(KEY_TOKEN, null) ?: return false
        val at = java.time.Instant.now().toString()
        val payload = JSONObject().put("data", JSONObject().put("rules_accepted_at", at)).toString()
        val request = Request.Builder()
            .url("${WanasConfig.SUPABASE_URL}/auth/v1/user")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer " + token)
            .addHeader("Content-Type", "application/json")
            .put(payload.toRequestBody(JSON))
            .build()
        return try {
            http.newCall(request).execute().use { response ->
                val ok = response.isSuccessful
                android.util.Log.i("WanasRules", "RULES_ACCEPT_SAVED ok=$ok")
                ok
            }
        } catch (e: Exception) {
            android.util.Log.i("WanasRules", "RULES_ACCEPT_SAVED ok=false")
            false
        }
    }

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
                        // commit مش apply: لو العملية اتقتلت بعد تسجيل الدخول على طول
                        // (زي اختبار قفل التطبيق) الجلسة لازم تكون على القرص فعلًا.
                        prefs.edit()
                            .putString(KEY_TOKEN, token)
                            .putString(KEY_REFRESH, json.optString("refresh_token"))
                            .putString(KEY_USER, user.optString("id"))
                            .commit()
                        Result.success(Unit)
                    }
                }
            }
        } catch (e: Exception) {
            Result.failure(Exception("مش قادر أوصل للسيرفر. اتأكد من النت."))
        }
    }

    /**
     * حفظ جلسة جاية من رجوع الدخول (`/auth-callback`) — التوكن + الـrefresh + معرّف المستخدم.
     * المعرّف بيتقرا من `sub` جوّه الـJWT نفسه (مفيش نداء شبكة زيادة).
     */
    fun saveSessionFromTokens(access: String, refresh: String?): Boolean {
        val uid = jwtSubject(access)
        if (uid.isNullOrBlank()) {
            android.util.Log.w("WanasAuth", "AUTH_CALLBACK_SAVED ok=false reason=no_sub")
            return false
        }
        val ok = prefs.edit()
            .putString(KEY_TOKEN, access)
            .putString(KEY_REFRESH, refresh.orEmpty())
            .putString(KEY_USER, uid)
            .commit()
        android.util.Log.i("WanasAuth", "AUTH_CALLBACK_SAVED ok=$ok uid=$uid token_len=" + access.length)
        return ok
    }

    /** `sub` من حمولة الـJWT (base64url) — null لو مش JWT سليم. */
    private fun jwtSubject(jwt: String): String? = try {
        val parts = jwt.split(".")
        if (parts.size < 2) null else {
            val raw = android.util.Base64.decode(
                parts[1],
                android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING,
            )
            JSONObject(String(raw, Charsets.UTF_8)).optString("sub")
                .takeUnless { it.isEmpty() || it == "null" }
        }
    } catch (e: Exception) {
        android.util.Log.w("WanasAuth", "AUTH_CALLBACK_JWT " + e.message)
        null
    }

    /** الملف الشخصي من جدول profiles — قراءة حقيقية. */
    fun profile(): Profile? {
        if (!prefs.contains(KEY_TOKEN)) netLog("profile", "no token in session")
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        if (!prefs.contains(KEY_USER)) netLog("profile", "no uid in session")
        val uid = prefs.getString(KEY_USER, null) ?: return null
        val url = "${WanasConfig.SUPABASE_URL}/rest/v1/profiles" +
            "?select=id,display_name,username,avatar_url,cover_url,bio,link_url,city,work,education,social_status,is_verified,verification_tone" +
            "&id=eq.$uid&limit=1"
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
                        fun str(k: String): String? = row.optString(k).takeIf { it.isNotEmpty() && it != "null" }
                        Profile(
                            id = row.optString("id"),
                            displayName = str("display_name"),
                            username = str("username"),
                            avatarUrl = str("avatar_url"),
                            coverUrl = str("cover_url"),
                            bio = str("bio"),
                            linkUrl = str("link_url"),
                            city = str("city"),
                            work = str("work"),
                            education = str("education"),
                            socialStatus = str("social_status"),
                            verified = row.optBoolean("is_verified", false),
                            tone = str("verification_tone"),
                        )
                    }
                }
            }
        } catch (e: Exception) {
            netLog("profile", "threw ${e.message}")
            null
        }
    }


    /**
     * آخر إصدار منشور لنفس المنصة (بند ٢٨٩). صفوف RN مبتتحسبش للنيتيف.
     * لو عمود platform لسه مش موجود في الجدول، بنجيب آخر الصفوف ونفلترها عندنا —
     * ولو مفيش صف نيتيف بنرجع null (يعني مفيش تحديث)، مش بنقفل التطبيق.
     */
    fun latestRelease(platform: String = AppUpdate.PLATFORM_NATIVE): AppUpdate.Release? {
        val token = prefs.getString(KEY_TOKEN, null)
        val auth = "Bearer " + (token ?: WanasConfig.SUPABASE_ANON)
        val withPlatform = "${WanasConfig.SUPABASE_URL}/rest/v1/app_releases" +
            "?select=version,size_mb,notes,apk_url,mandatory,platform&order=created_at.desc&limit=20"
        val withoutPlatform = "${WanasConfig.SUPABASE_URL}/rest/v1/app_releases" +
            "?select=version,size_mb,notes,apk_url,mandatory&order=created_at.desc&limit=20"

        fun get(url: String): Pair<Int, String> = try {
            val request = Request.Builder()
                .url(url)
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", auth)
                .get()
                .build()
            http.newCall(request).execute().use { r -> r.code to r.body?.string().orEmpty() }
        } catch (e: Exception) {
            netLog("appUpdate", "release threw ${e.message}")
            0 to ""
        }

        var (code, body) = get(withPlatform)
        if (code == 400) {
            // العمود مش موجود بعد — بنقرا من غيره
            netLog("appUpdate", "release no platform column")
            val fallback = get(withoutPlatform)
            code = fallback.first
            body = fallback.second
        }
        if (code != 200) {
            netLog("appUpdate", "release http $code signedIn=${token != null}")
            return null
        }
        val releases = try {
            val arr = JSONArray(body)
            (0 until arr.length()).mapNotNull { AppUpdate.parseRelease(arr.optJSONObject(it)) }
        } catch (e: Exception) {
            netLog("appUpdate", "release parse ${e.message}")
            return null
        }
        val picked = AppUpdate.latestForPlatform(releases, platform)
        netLog("appUpdate", "release signedIn=${token != null} rows=${releases.size} platform=$platform picked=${picked?.version}")
        return picked
    }

    /** صفوف app_config الخام — بوابة الصيانة (بند ٢٩٠) بتقرا منها. */
    fun appConfigRows(): org.json.JSONArray? {
        val url = "${WanasConfig.SUPABASE_URL}/rest/v1/app_config?select=key,value"
        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer " + (prefs.getString(KEY_TOKEN, null) ?: WanasConfig.SUPABASE_ANON))
            .get()
            .build()
        return try {
            http.newCall(request).execute().use { r ->
                val body = r.body?.string().orEmpty()
                if (!r.isSuccessful) { netLog("appConfigRows", "http ${r.code}"); null } else org.json.JSONArray(body)
            }
        } catch (e: Exception) {
            netLog("appConfigRows", "threw ${e.message}")
            null
        }
    }

    /** إعدادات التطبيق من app_config (بند ٢٨٩) — بتتغيّر من السيرفر بدون نسخة جديدة. */
    fun appConfig(): AppUpdate.Config {
        val url = "${WanasConfig.SUPABASE_URL}/rest/v1/app_config?select=key,value"
        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer " + (prefs.getString(KEY_TOKEN, null) ?: WanasConfig.SUPABASE_ANON))
            .get()
            .build()
        return try {
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    netLog("appConfig", "http ${response.code}")
                    AppUpdate.Config.DEFAULTS
                } else {
                    AppUpdate.parseConfig(JSONArray(body))
                }
            }
        } catch (e: Exception) {
            netLog("appConfig", "threw ${e.message}")
            AppUpdate.Config.DEFAULTS
        }
    }

    /** بروفايل أي حد من رابطه (بند ٢٨٨): بالـusername أو بالـid. */
    fun profileByUsername(username: String?): Profile? =
        profileBy("username=eq." + android.net.Uri.encode(username.orEmpty().trim().removePrefix("@")))

    fun profileById(id: String?): Profile? =
        profileBy("id=eq." + android.net.Uri.encode(id.orEmpty().trim()))

    private fun profileBy(filter: String): Profile? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        if (filter.endsWith("eq.")) return null
        val url = "${WanasConfig.SUPABASE_URL}/rest/v1/profiles" +
            "?select=id,display_name,username,avatar_url,cover_url,bio,link_url,city,work,education,social_status,is_verified,verification_tone" +
            "&$filter&limit=1"
        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        return try {
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) null else {
                    val array = JSONArray(body)
                    if (array.length() == 0) null else {
                        val row = array.getJSONObject(0)
                        fun str(k: String): String? = row.optString(k).takeIf { it.isNotEmpty() && it != "null" }
                        Profile(
                            id = row.optString("id"),
                            displayName = str("display_name"),
                            username = str("username"),
                            avatarUrl = str("avatar_url"),
                            coverUrl = str("cover_url"),
                            bio = str("bio"),
                            linkUrl = str("link_url"),
                            city = str("city"),
                            work = str("work"),
                            education = str("education"),
                            socialStatus = str("social_status"),
                            verified = row.optBoolean("is_verified", false),
                            tone = str("verification_tone"),
                        )
                    }
                }
            }
        } catch (e: Exception) {
            netLog("profileBy", "threw ${e.message}")
            null
        }
    }

    /** أرقام ركنك: عدد المنشورات والمتابعين واللي بتتابعهم. */
    fun profileStats(): Triple<Int, Int, Int>? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        val uid = prefs.getString(KEY_USER, null) ?: return null
        fun count(url: String): Int = try {
            val request = Request.Builder()
                .url(url)
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Prefer", "count=exact")
                .addHeader("Range-Unit", "items")
                .addHeader("Range", "0-0")
                .head()
                .build()
            http.newCall(request).execute().use { r ->
                val cr = r.header("Content-Range").orEmpty()   // "0-0/12"
                cr.substringAfter('/', "0").trim().toIntOrNull() ?: 0
            }
        } catch (e: Exception) {
            netLog("profileStats", "count threw ${e.message}")
            0
        }
        val base = "${WanasConfig.SUPABASE_URL}/rest/v1"
        return try {
            // بند السرعة: التلات عدّادات بالتوازي بدل التتالي (كانوا ~٧١٠ مللي متتاليين)
            val counts: Triple<Int, Int, Int> = runBlocking {
                coroutineScope {
                    val a = async(Dispatchers.IO) {
                        count("$base/posts?select=id&author_id=eq.$uid&deleted_at=is.null")
                    }
                    val b = async(Dispatchers.IO) {
                        count("$base/follows?select=follower_id&followed_id=eq.$uid")
                    }
                    val c = async(Dispatchers.IO) {
                        count("$base/follows?select=followed_id&follower_id=eq.$uid")
                    }
                    Triple(a.await(), b.await(), c.await())
                }
            }
            val posts = counts.first
            val followers = counts.second
            val following = counts.third
            android.util.Log.i("WanasProfile", "stats posts=$posts followers=$followers following=$following")
            Triple(posts, followers, following)
        } catch (e: Exception) {
            netLog("profileStats", "threw ${e.message}")
            null
        }
    }

    /** قائمة المتابعين أو اللي بتتابعهم — من جدول follows مع بياناتهم من profiles. */
    fun follows(kind: String, limit: Int = 50): List<Person> {
        val token = prefs.getString(KEY_TOKEN, null) ?: return emptyList()
        val uid = prefs.getString(KEY_USER, null) ?: return emptyList()
        val (col, who, join) = when (kind) {
            "following" -> Triple("followed_id", "follower_id", "profiles!follows_followed_id_fkey")
            else -> Triple("follower_id", "followed_id", "profiles!follows_follower_id_fkey")
        }
        val url = "${WanasConfig.SUPABASE_URL}/rest/v1/follows" +
            "?select=$col,$join(id,display_name,username,avatar_url)&$who=eq.$uid&limit=$limit"
        return try {
            val request = Request.Builder()
                .url(url)
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()
            http.newCall(request).execute().use { r ->
                val body = r.body?.string().orEmpty()
                if (!r.isSuccessful) {
                    netLog("follows", "http ${r.code} ${body.take(160)}")
                    return emptyList()
                }
                val arr = JSONArray(body)
                val out = ArrayList<Person>(arr.length())
                for (i in 0 until arr.length()) {
                    val row = arr.getJSONObject(i)
                    val p = row.optJSONObject(join) ?: continue
                    out += Person(
                        id = p.optString("id"),
                        name = p.optString("display_name").takeIf { it.isNotEmpty() && it != "null" },
                        username = p.optString("username").takeIf { it.isNotEmpty() && it != "null" },
                        avatarUrl = p.optString("avatar_url").takeIf { it.isNotEmpty() && it != "null" },
                    )
                }
                android.util.Log.i("WanasProfile", "follows kind=$kind count=${out.size}")
                out
            }
        } catch (e: Exception) {
            netLog("follows", "threw ${e.message}")
            emptyList()
        }
    }

    /** متابعة/إلغاء متابعة حساب. */
    fun setFollow(otherId: String, on: Boolean): Boolean {
        val token = prefs.getString(KEY_TOKEN, null) ?: return false
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val base = "${WanasConfig.SUPABASE_URL}/rest/v1/follows"
        val request = if (on) {
            val body = JSONObject().put("follower_id", uid).put("followed_id", otherId).toString()
            Request.Builder()
                .url(base)
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
                .post(body.toRequestBody(JSON))
                .build()
        } else {
            Request.Builder()
                .url("$base?follower_id=eq.$uid&followed_id=eq.$otherId")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Prefer", "return=minimal")
                .delete()
                .build()
        }
        return try {
            http.newCall(request).execute().use { r ->
                android.util.Log.i("WanasProfile", "follow other=$otherId on=$on ok=${r.isSuccessful} code=${r.code}")
                if (!r.isSuccessful) android.util.Log.e("WanasProfile", "follow body=${r.body?.string()?.take(160)}")
                r.isSuccessful
            }
        } catch (e: Exception) {
            netLog("setFollow", "threw ${e.message}")
            false
        }
    }

    /** تعديل بيانات الركن: أي حقل بـnull بيتشال. */
    fun updateProfile(fields: Map<String, String?>): Boolean {
        val token = prefs.getString(KEY_TOKEN, null) ?: return false
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val body = JSONObject()
        for ((k, v) in fields) body.put(k, if (v == null) JSONObject.NULL else v)
        body.put("updated_at", java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).format(java.util.Date()))
        val request = Request.Builder()
            .url("${WanasConfig.SUPABASE_URL}/rest/v1/profiles?id=eq.$uid")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Prefer", "return=minimal")
            .patch(body.toString().toRequestBody(JSON))
            .build()
        return try {
            http.newCall(request).execute().use { r ->
                android.util.Log.i("WanasProfile", "update ok=${r.isSuccessful} code=${r.code} fields=${fields.keys}")
                if (!r.isSuccessful) android.util.Log.e("WanasProfile", "update body=${r.body?.string()?.take(200)}")
                r.isSuccessful
            }
        } catch (e: Exception) {
            netLog("updateProfile", "threw ${e.message}")
            false
        }
    }

    /** رفع صورة للركن (غلاف أو صورة شخصية) وترجّع مسارها في التخزين. */
    fun uploadProfileImage(bytes: ByteArray, ext: String, mime: String): String? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        val uid = prefs.getString(KEY_USER, null) ?: return null
        if (bytes.isEmpty()) return null
        val path = "$uid/profile-" + System.currentTimeMillis() + "." + ext
        return try {
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/storage/v1/object/chat-media/$path")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("x-upsert", "false")
                .post(bytes.toRequestBody(mime.toMediaTypeOrNull()))
                .build()
            http.newCall(request).execute().use { r ->
                if (r.isSuccessful) {
                    android.util.Log.i("WanasProfile", "upload ok=true path=$path bytes=${bytes.size}")
                    "chat-media/$path"
                } else {
                    android.util.Log.e("WanasProfile", "upload failed code=${r.code} body=${r.body?.string()?.take(200)}")
                    null
                }
            }
        } catch (e: Exception) {
            netLog("uploadProfileImage", "threw ${e.message}")
            null
        }
    }

    /**
     * بند ٨١ — تغيير صورة الملف + منشور اختياري في خطوة واحدة على السيرفر (`set_profile_image` زي RN).
     * بيرجّع true لو السيرفر قبل النداء.
     */
    fun setProfileImage(
        kind: String,
        path: String,
        media: String?,
        caption: String?,
        asPost: Boolean,
        hideProfile: Boolean,
    ): Boolean {
        if (path.isBlank()) return false
        val body = JSONObject()
        for ((k, v) in ProfilePhotoActions.payload(kind, path, media, caption, asPost, hideProfile)) {
            body.put(k, v ?: JSONObject.NULL)
        }
        val (code, text) = authedSend("POST", "/rest/v1/rpc/set_profile_image", body.toString())
        val ok = code in 200..299
        android.util.Log.i(
            "WanasProfile",
            "set_profile_image kind=" + ProfilePhotoActions.kindOf(kind) + " as_post=" + asPost + " ok=" + ok + " code=" + code,
        )
        if (!ok) android.util.Log.e("WanasProfile", "set_profile_image body=" + text.take(200))
        return ok
    }

    /**
     * بند ٨٢ — تعليق صوتي سريع: يرفع الملف على dm-media ويكتب صف في comments بنفس أعمدة RN
     * (post_id · author_id · audio_path).
     */
    fun addVoiceComment(postId: String, file: java.io.File): Boolean {
        if (postId.isBlank() || !file.exists() || file.length() < 512L) return false
        val bytes = try {
            file.readBytes()
        } catch (e: Exception) {
            null
        } ?: return false
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val path = uploadDmMedia(bytes, "m4a", QuickVoiceComment.MIME) ?: return false
        val body = JSONObject()
            .put("post_id", postId)
            .put("author_id", uid)
            .put("audio_path", path)
        val (code, text) = authedSend("POST", "/rest/v1/comments", body.toString(), "return=minimal")
        val ok = code in 200..299
        android.util.Log.i("WanasVoice", "quick_voice post=" + postId + " path=" + path + " ok=" + ok + " code=" + code)
        if (!ok) android.util.Log.e("WanasVoice", "quick_voice body=" + text.take(200))
        return ok
    }

    /** بيوقّع مسار الميديا الواحد وكل عناصر الكاروسيل في نداء واحد. */
    private fun withSignedMedia(token: String, posts: List<FeedPost>): List<FeedPost> {
        val paths = posts.flatMap { p ->
            listOfNotNull(p.mediaPath, p.coverPath) + p.media.map { it.url } +
                listOfNotNull(p.renditions?.p720, p.renditions?.p480)
        }.distinct()
        if (paths.isEmpty()) return posts
        val signed = signMedia(token, paths)
        return posts.map { p ->
            p.copy(
                mediaUrl = p.mediaPath?.let { signed[it] },
                mediaUrls = p.media.mapNotNull { signed[it.url] },
                renditionUrls = p.renditions?.let { r ->
                    VideoRenditions(p720 = r.p720?.let { signed[it] }, p480 = r.p480?.let { signed[it] })
                },
                coverUrl = p.coverPath?.let { signed[it] },
            )
        }
    }

    /**
     * هل البوست ده اتحفظ فعلًا في آخر شوية دقايق؟ (منع الحفظ مرتين)
     * الـworker ممكن يموت بعد ما الإدراج نجح وقبل ما الطابور يتفضّى، فالمحاولة الجاية
     * بتتأكد الأول بدل ما تنشر نسخة تانية.
     */
    fun postExistsSince(body: String, sinceMillis: Long): Boolean {
        val token = prefs.getString(KEY_TOKEN, null) ?: return false
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US)
        fmt.timeZone = java.util.TimeZone.getTimeZone("UTC")
        val since = fmt.format(java.util.Date(sinceMillis))
        val enc = java.net.URLEncoder.encode(body, "UTF-8")
        return try {
            val request = Request.Builder()
                .url(
                    WanasConfig.SUPABASE_URL + "/rest/v1/posts?select=id&author_id=eq." + uid +
                        "&body=eq." + enc + "&created_at=gte." + since + "&limit=1",
                )
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer " + token)
                .build()
            http.newCall(request).execute().use { r ->
                val text = r.body?.string().orEmpty()
                r.isSuccessful && text.trim().startsWith("[") && text.trim() != "[]"
            }
        } catch (e: Exception) {
            netLog("postExistsSince", "threw " + e.message)
            false
        }
    }

    /** الموجز: ترتيب السيرفر (rank_posts) ولو رجع فاضي نرجع لآخر المنشورات. */
    fun feed(limit: Int = 30): List<FeedPost> {
        if (!prefs.contains(KEY_TOKEN)) netLog("feed", "no token in session")
        val token = prefs.getString(KEY_TOKEN, null) ?: return emptyList()
        val ids = rankedIds(token, limit)
        val posts = if (ids.isNotEmpty()) postsByIds(token, ids) else recentPosts(token, limit)
        android.util.Log.i("WanasPosts", "mine count=${posts.size} media=${posts.map { it.mediaType }}")
        if (posts.isEmpty()) return emptyList()
        val ordered = if (ids.isEmpty()) posts else {
            val byId = posts.associateBy { it.id }
            ids.mapNotNull { byId[it] }
        }
        val withMedia = withSignedMedia(token, ordered)
        android.util.Log.i(
            "WanasFeed",
            "FEED_COUNT=" + withMedia.size + " RANKED=" + ids.size + " HAS_PUBLIC=" +
                withMedia.any { it.body.contains("بوست عام") },
        )
        // المشاركة: بنجيب البوست الأصلي اللي متضمّن جوه البوست الجديد
        val sharedIds = withMedia.mapNotNull { it.sharedPostId }.distinct()
        if (sharedIds.isEmpty()) return withMedia
        val originals = postsByIds(token, sharedIds).associateBy { it.id }
        val origSigned = signMedia(token, originals.values.mapNotNull { it.mediaPath })
        return withMedia.map { p ->
            val o = p.sharedPostId?.let { originals[it] }
            p.copy(shared = o?.copy(mediaUrl = o.mediaPath?.let { origSigned[it] }))
        }
    }

    /** نشر بوست نصي — كتابة حقيقية في posts. */
    /** حالة رفع قابل للاستكمال: رابط الرفع + اللي اترفع + اسم الكائن النهائي. */
    data class TusState(val uploadUrl: String, val offset: Long, val objectName: String)

    /** نتيجة محاولة رفع: إما مرجع جاهز، أو حالة تكمّل منها، أو خطأ. */
    data class TusResult(val ref: String?, val state: TusState?, val error: String?)

    /**
     * رفع ميديا منشور بالبايت زي ما هي (من غير أي ضغط) عبر TUS القابل للاستكمال.
     * الفيديو الكبير اللي اتقطع عند ٦٠٪ بيكمّل من ٦٠٪ في المحاولة اللي بعدها،
     * لأن الحالة (رابط الرفع + اللي اترفع) بتتحفظ في الطابور.
     */
    fun uploadPostMedia(
        file: File,
        mime: String,
        state: TusState?,
        onProgress: ((TusState) -> Unit)? = null,
    ): TusResult {
        val token = prefs.getString(KEY_TOKEN, null) ?: return TusResult(null, state, "مفيش جلسة")
        val uid = prefs.getString(KEY_USER, null) ?: return TusResult(null, state, "مفيش مستخدم")
        if (!file.exists() || file.length() <= 0L) return TusResult(null, state, "الملف مش موجود")
        val size = file.length()
        val ext = file.name.substringAfterLast('.', "bin").lowercase().filter { it.isLetterOrDigit() }.ifEmpty { "bin" }
        val bucket = "chat-media"
        var url = state?.uploadUrl
        var offset = state?.offset ?: 0L
        val objName = state?.objectName
            ?: ("$uid/" + System.currentTimeMillis() + "-" + (100000..999999).random() + "." + ext)
        try {
            if (url == null) {
                fun b64(v: String) = android.util.Base64.encodeToString(v.toByteArray(), android.util.Base64.NO_WRAP)
                val meta = "bucketName " + b64(bucket) + ",objectName " + b64(objName) +
                    ",contentType " + b64(mime) + ",cacheControl " + b64("31536000")
                val req = Request.Builder()
                    .url(WanasConfig.SUPABASE_URL + "/storage/v1/upload/resumable")
                    .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                    .addHeader("Authorization", "Bearer " + token)
                    .addHeader("Tus-Resumable", "1.0.0")
                    .addHeader("Upload-Length", size.toString())
                    .addHeader("Upload-Metadata", meta)
                    .post(ByteArray(0).toRequestBody(null))
                    .build()
                http.newCall(req).execute().use { r ->
                    if (r.code !in 200..299) {
                        netLog("uploadPostMedia", "create http=" + r.code + " " + (r.body?.string() ?: "").take(200))
                        return TusResult(null, null, "create " + r.code)
                    }
                    url = r.header("Location") ?: return TusResult(null, null, "no location")
                }
            } else {
                val head = Request.Builder().url(url!!)
                    .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                    .addHeader("Authorization", "Bearer " + token)
                    .addHeader("Tus-Resumable", "1.0.0")
                    .head().build()
                http.newCall(head).execute().use { r ->
                    if (r.isSuccessful) offset = r.header("Upload-Offset")?.toLongOrNull() ?: offset
                }
                android.util.Log.i("WanasUpload", "resume url ok offset=$offset size=$size")
            }
            val chunk = 6 * 1024 * 1024
            RandomAccessFile(file, "r").use { raf ->
                while (offset < size) {
                    val len = minOf(chunk.toLong(), size - offset).toInt()
                    val buf = ByteArray(len)
                    raf.seek(offset)
                    raf.readFully(buf)
                    val at = offset
                    val patch = Request.Builder().url(url!!)
                        .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                        .addHeader("Authorization", "Bearer " + token)
                        .addHeader("Tus-Resumable", "1.0.0")
                        .addHeader("Upload-Offset", at.toString())
                        .patch(buf.toRequestBody("application/offset+octet-stream".toMediaType()))
                        .build()
                    var failed = false
                    http.newCall(patch).execute().use { r ->
                        if (r.code !in 200..299) {
                            netLog("uploadPostMedia", "patch http=" + r.code + " at=$at " + (r.body?.string() ?: "").take(200))
                            failed = true
                        } else {
                            offset = r.header("Upload-Offset")?.toLongOrNull() ?: (at + len)
                        }
                    }
                    if (failed) return TusResult(null, TusState(url!!, at, objName), "patch failed at $at")
                    onProgress?.invoke(TusState(url!!, offset, objName))
                }
            }
            android.util.Log.i("WanasUpload", "uploaded obj=$objName size=$size mime=$mime")
            return TusResult(objName, null, null)
        } catch (e: Exception) {
            netLog("uploadPostMedia", "threw " + e.message)
            return TusResult(null, if (url != null) TusState(url!!, offset, objName) else null, e.message ?: "رفع فشل")
        }
    }

    fun createPost(
        body: String,
        sharedPostId: String? = null,
        media: List<PostMedia> = emptyList(),
        music: JSONObject? = null,
        /** بند ٢٣: ناس معيّنين يشوفوا البوست — بيتحفظوا في post_audience_members بعد الإنشاء. */
        audience: List<String> = emptyList(),
        /** بند ٢٣: وقت اختفاء البوست (ISO) أو null. */
        expiresAt: String? = null,
    ): Boolean = createPostReturningId(body, sharedPostId, media, music, audience, expiresAt) != null

    /**
     * نفس `createPost` بس بترجّع معرّف البوست اللي اتكتب (أو null لو فشل).
     * محتاجينه عشان صفوف الجمهور تتكتب على نفس البوست، وعشان نقدر نقرا اللي اتخزن فعلًا.
     */
    fun createPostReturningId(
        body: String,
        sharedPostId: String? = null,
        media: List<PostMedia> = emptyList(),
        music: JSONObject? = null,
        audience: List<String> = emptyList(),
        expiresAt: String? = null,
    ): String? {
        if (!prefs.contains(KEY_TOKEN)) netLog("createPost", "no token in session")
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        if (!prefs.contains(KEY_USER)) netLog("createPost", "no uid in session")
        val uid = prefs.getString(KEY_USER, null) ?: return null
        if (body.isBlank() && sharedPostId == null && media.isEmpty()) { netLog("createPost", "rejected locally: nothing to post"); return null }
        return try {
            val payload = JSONObject()
                .put("author_id", uid)
                .put("body", body)
                .apply { if (sharedPostId != null) put("shared_post_id", sharedPostId) }
                .apply {
                    // نفس عقد RN: كل العناصر في media، وأول عنصر في media_url/media_type
                    if (media.isNotEmpty()) {
                        put("media_url", media.first().url)
                        put("media_type", media.first().type)
                        put("media", JSONArray(PostMedia.toJsonArray(media)))
                    }
                    // جودات الفيديو والغلاف (posts.music) — نفس اللي RN بيكتبه
                    if (music != null) put("music", music)
                    if (expiresAt != null) put("expires_at", expiresAt)
                }
                .toString()
            if (audience.isNotEmpty() || expiresAt != null) {
                android.util.Log.i("WanasAudience", "AUDIENCE_PLAN rows=" + audience.size + " expires=" + (expiresAt ?: "none"))
            }
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/rest/v1/posts")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=representation")
                .post(payload.toRequestBody(JSON))
                .build()
            http.newCall(request).execute().use { r ->
                val text = r.body?.string().orEmpty()
                if (!r.isSuccessful) {
                    netLog("createPost", "http=" + r.code + " " + text.take(200))
                    return@use null
                }
                val postId = runCatching {
                    val arr = org.json.JSONArray(text)
                    if (arr.length() == 0) null else arr.getJSONObject(0).optString("id").takeIf { it.isNotEmpty() }
                }.getOrNull()
                if (postId == null) {
                    android.util.Log.w("WanasAudience", "AUDIENCE_SAVE ok=false reason=no_post_id")
                    return@use postId
                }
                if (audience.isEmpty()) return@use postId
                val rows = org.json.JSONArray()
                audience.forEach { member -> rows.put(JSONObject().put("post_id", postId).put("user_id", member)) }
                val ins = Request.Builder()
                    .url("${WanasConfig.SUPABASE_URL}/rest/v1/post_audience_members")
                    .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                    .addHeader("Authorization", "Bearer " + token)
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Prefer", "return=minimal")
                    .post(rows.toString().toRequestBody(JSON))
                    .build()
                val saved = runCatching { http.newCall(ins).execute().use { it.isSuccessful } }.getOrDefault(false)
                android.util.Log.i("WanasAudience", "AUDIENCE_SAVE ok=" + saved + " rows=" + audience.size + " expires=" + (expiresAt ?: "none"))
                postId
            }
        } catch (e: Exception) {
            netLog("createPost", "threw ${e.message}")
            null
        }
    }

    /** قراءة عمود واحد من صف بوست — للتحقق إن اللي اتبعت اتخزن فعلًا. */
    fun postField(postId: String, column: String): String? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        val request = Request.Builder()
            .url("${WanasConfig.SUPABASE_URL}/rest/v1/posts?id=eq.$postId&select=$column")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .build()
        return runCatching {
            http.newCall(request).execute().use { r ->
                if (!r.isSuccessful) return@use null
                val arr = org.json.JSONArray(r.body?.string().orEmpty())
                if (arr.length() == 0) null else arr.getJSONObject(0).optString(column).takeIf { it.isNotEmpty() && it != "null" }
            }
        }.getOrNull()
    }

    /** صفوف جمهور البوست من `post_audience_members` — null لو القراءة نفسها فشلت. */
    fun postAudienceIds(postId: String): List<String>? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        val request = Request.Builder()
            .url("${WanasConfig.SUPABASE_URL}/rest/v1/post_audience_members?post_id=eq.$postId&select=user_id")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .build()
        return runCatching {
            http.newCall(request).execute().use { r ->
                if (!r.isSuccessful) return@use null
                val arr = org.json.JSONArray(r.body?.string().orEmpty())
                (0 until arr.length()).map { arr.getJSONObject(it).optString("user_id") }.filter { it.isNotEmpty() }
            }
        }.getOrNull()
    }

    /** مسح بوست الاختبار وصفوف جمهوره — الاختبار ميسيبش أثر. */
    /** posts.music لمنشور — خصوصية التنزيل بتقرا منها (dl / dlt / wm) زي RN. */
    fun postMusicJson(postId: String): JSONObject? {
        val body = authedGet("/rest/v1/posts?select=music&id=eq." + postId) ?: return null
        return runCatching {
            val arr = JSONArray(body)
            if (arr.length() == 0) null else arr.getJSONObject(0).optJSONObject("music")
        }.getOrNull()
    }

    /** patch_post_music — نفس الـRPC اللي RN بينده؛ بيرجّع posts.music الجديد. */
    fun patchPostMusic(postId: String, patch: JSONObject): JSONObject? {
        val payload = JSONObject().put("p_post", postId).put("p_patch", patch).toString()
        val (code, body) = authedSend("POST", "/rest/v1/rpc/patch_post_music", payload)
        android.util.Log.i("WanasDownloadPrivacy", "DL_PRIVACY_PATCH code=" + code + " post=" + postId)
        if (code !in 200..299) return null
        return runCatching { JSONObject(body) }.getOrNull()
    }

    fun deletePostRow(postId: String): Boolean {
        val token = prefs.getString(KEY_TOKEN, null) ?: return false
        fun del(path: String): Boolean = runCatching {
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/rest/v1/$path")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .delete()
                .build()
            http.newCall(request).execute().use { it.isSuccessful }
        }.getOrDefault(false)
        del("post_audience_members?post_id=eq.$postId")
        return del("posts?id=eq.$postId")
    }

    // ===================== بند ٢٨٤: الكريتور والأرباح =====================

    /** عدّاد صفوف حقيقي من نفس مسار RN: HEAD + Prefer: count=exact وقراءة Content-Range. */
    private fun countRows(path: String): Int {
        val token = prefs.getString(KEY_TOKEN, null) ?: return 0
        val request = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + path)
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Prefer", "count=exact")
            .addHeader("Range", "0-0")
            .head()
            .build()
        return try {
            http.newCall(request).execute().use { r ->
                // Content-Range: 0-0/123  (أو */0 لما مفيش صفوف)
                val cr = r.header("Content-Range").orEmpty()
                cr.substringAfter('/', "0").trim().toIntOrNull() ?: 0
            }
        } catch (e: Exception) {
            netLog("countRows", "threw ${e.message}")
            0
        }
    }

    /** شارات التابات — غرف مجالس جديدة بعد آخر فتح (نفس شرط RN: مش منتهية ومش بتاعتي). */
    fun newCouncilsSince(seenIso: String): Int {
        val uid = myUserId() ?: return 0
        return countRows(BadgeQueries.councils(uid, seenIso))
    }

    /** شارات التابات — فيديوهات + قصص جديدة بعد آخر فتح، مجموعهم زي RN. */
    fun newVideosSince(seenIso: String, nowIso: String): Int {
        val uid = myUserId() ?: return 0
        return countRows(BadgeQueries.videoPosts(uid, seenIso)) + countRows(BadgeQueries.videoStories(uid, seenIso, nowIso))
    }

    /** لوحة المنشئ — نفس أرقام شاشة creator.tsx بالحرف، كلها من الداتا بيز. */
    fun creatorStats(): CreatorStats? {
        val uid = prefs.getString(KEY_USER, null) ?: return null
        val body = authedGet(
            "/rest/v1/posts?select=id,body,likes_count,comments_count,created_at" +
                "&author_id=eq.$uid&deleted_at=is.null&order=created_at.desc&limit=50",
        ) ?: return null
        val latest = ArrayList<CreatorPostRow>()
        var reactions = 0
        var comments = 0
        try {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val l = o.optInt("likes_count")
                val cm = o.optInt("comments_count")
                reactions += l
                comments += cm
                latest += CreatorPostRow(
                    id = o.optString("id"),
                    body = o.optString("body"),
                    likes = l,
                    comments = cm,
                    createdAt = o.optString("created_at").takeIf { it.isNotEmpty() && it != "null" },
                )
            }
        } catch (e: Exception) {
            netLog("creatorStats", "parse ${e.message}")
        }
        val storyViews = countRows("/rest/v1/story_views?select=story_id")
        val followers = countRows("/rest/v1/follows?select=follower_id&followed_id=eq.$uid")
        val earnings = earningsRows().sumOf { it.amount }
        val stats = CreatorStats(
            posts = latest.size,
            reactions = reactions,
            comments = comments,
            storyViews = storyViews,
            followers = followers,
            earningsEgp = earnings,
            latest = latest,
        )
        android.util.Log.i(
            "WanasCreator",
            "CREATOR_STATS posts=" + stats.posts + " reactions=" + stats.reactions + " comments=" + stats.comments +
                " views=" + stats.storyViews + " followers=" + stats.followers + " egp=" + stats.earningsEgp,
        )
        return stats
    }

    /** صفوف الأرباح الحقيقية من creator_earnings (نفس ترتيب RN). */
    fun earningsRows(): List<EarningRow> {
        val uid = prefs.getString(KEY_USER, null) ?: return emptyList()
        val body = authedGet(
            "/rest/v1/creator_earnings?select=id,creator_id,source,amount,note,created_at" +
                "&creator_id=eq.$uid&order=created_at.desc&limit=200",
        ) ?: return emptyList()
        val out = ArrayList<EarningRow>()
        try {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += EarningRow(
                    id = o.optString("id"),
                    source = o.optString("source"),
                    amount = o.optDouble("amount", 0.0),
                    note = o.optString("note").takeIf { it.isNotEmpty() && it != "null" },
                    createdAt = o.optString("created_at").takeIf { it.isNotEmpty() && it != "null" },
                )
            }
        } catch (e: Exception) {
            netLog("earningsRows", "parse ${e.message}")
        }
        return out
    }

    /** الرصيد المتاح للسحب — نفس RPC اللي RN بينده (`withdraw_available`). */
    fun withdrawAvailable(): Double? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        val request = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + "/rest/v1/rpc/withdraw_available")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .post("{}".toRequestBody(JSON))
            .build()
        return try {
            http.newCall(request).execute().use { r ->
                val t = r.body?.string().orEmpty().trim()
                t.toDoubleOrNull()
            }
        } catch (e: Exception) {
            netLog("withdrawAvailable", "threw ${e.message}")
            null
        }
    }

    fun withdrawals(): List<WithdrawRow> {
        val body = authedGet(
            "/rest/v1/withdraw_requests?select=id,amount,status,created_at&order=created_at.desc&limit=10",
        ) ?: return emptyList()
        val out = ArrayList<WithdrawRow>()
        try {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += WithdrawRow(
                    id = o.optString("id"),
                    amount = o.optDouble("amount", 0.0),
                    status = o.optString("status"),
                    createdAt = o.optString("created_at").takeIf { it.isNotEmpty() && it != "null" },
                )
            }
        } catch (e: Exception) {
            netLog("withdrawals", "parse ${e.message}")
        }
        return out
    }

    /**
     * طلب سحب — نفس RPC `request_withdrawal` في RN، بنفس رسايل الخطأ
     * (pending_exists · below_minimum). مفيش أي حساب فلوس على العميل.
     */
    fun requestWithdrawal(details: String): String? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return "مفيش جلسة"
        val payload = JSONObject().put("p_details", details.trim()).toString()
        val request = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + "/rest/v1/rpc/request_withdrawal")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .post(payload.toRequestBody(JSON))
            .build()
        return try {
            http.newCall(request).execute().use { r ->
                val t = r.body?.string().orEmpty()
                if (r.isSuccessful) null else {
                    when {
                        t.contains("pending_exists") -> "عندك طلب سحب لسه تحت المراجعة."
                        t.contains("below_minimum") -> "الرصيد أقل من الحد الأدنى للسحب."
                        else -> "ماتبعتش — جرّب تاني بعد شوية."
                    }
                }
            }
        } catch (e: Exception) {
            netLog("requestWithdrawal", "threw ${e.message}")
            "ماتبعتش — جرّب تاني بعد شوية."
        }
    }

    // ===================== اشتراكات ونس (بند ٢٨٤) =====================

    fun subscriptions(): List<SubscriptionRow> {
        val body = authedGet(
            "/rest/v1/subscriptions?select=id,user_id,plan,status,created_at,ends_at&order=created_at.desc&limit=50",
        ) ?: return emptyList()
        val out = ArrayList<SubscriptionRow>()
        try {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += SubscriptionRow(
                    id = o.optString("id"),
                    userId = o.optString("user_id"),
                    plan = o.optString("plan"),
                    status = o.optString("status"),
                    createdAt = o.optString("created_at").takeIf { it.isNotEmpty() && it != "null" },
                    endsAt = o.optString("ends_at").takeIf { it.isNotEmpty() && it != "null" },
                )
            }
        } catch (e: Exception) {
            netLog("subscriptions", "parse ${e.message}")
        }
        android.util.Log.i("WanasCreator", "SUBSCRIPTIONS count=" + out.size)
        return out
    }

    /** طلب اشتراك — نفس إدراج RN بالحرف (status=pending). */
    fun requestSubscription(plan: String): String? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return "مفيش جلسة"
        val uid = prefs.getString(KEY_USER, null) ?: return "مفيش مستخدم"
        val payload = JSONObject().put("user_id", uid).put("plan", plan).put("status", "pending").toString()
        val request = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + "/rest/v1/subscriptions")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=representation")
            .post(payload.toRequestBody(JSON))
            .build()
        return try {
            http.newCall(request).execute().use { r ->
                val t = r.body?.string().orEmpty()
                if (r.isSuccessful) null else t.take(200)
            }
        } catch (e: Exception) {
            netLog("requestSubscription", "threw ${e.message}")
            "جرّب تاني بعد شوية."
        }
    }

    /** موافقة/رفض طلب اشتراك — نفس RPC المالك في RN. */
    fun decideSubscription(id: String, approve: Boolean): String? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return "مفيش جلسة"
        val payload = JSONObject().put("p_id", id).put("p_approve", approve).toString()
        val request = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + "/rest/v1/rpc/decide_subscription")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .post(payload.toRequestBody(JSON))
            .build()
        return try {
            http.newCall(request).execute().use { r -> if (r.isSuccessful) null else "مقدرتش أنفّذ الطلب." }
        } catch (e: Exception) {
            netLog("decideSubscription", "threw ${e.message}")
            "جرّب تاني بعد شوية."
        }
    }

    fun isOwnerAdmin(): Boolean {
        val token = prefs.getString(KEY_TOKEN, null) ?: return false
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val request = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + "/rest/v1/rpc/is_owner_admin")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .post(JSONObject().put("p_uid", uid).toString().toRequestBody(JSON))
            .build()
        return try {
            http.newCall(request).execute().use { r -> r.body?.string()?.trim() == "true" }
        } catch (e: Exception) {
            false
        }
    }

    /**
     * هدية ونس — نفس `sendGift` في RN: صف في جدول gifts بمبلغ من ١/٥/١٠/٢٥/٥٠/١٠٠ نقطة.
     * الرصيد بيتحقق على السيرفر (مفيش حساب فلوس على العميل)، ورسالة الخطأ بترجع زي ما هي.
     */
    fun sendGift(recipientId: String, postId: String?, amount: Int, note: String?): String? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return "مفيش جلسة"
        val uid = prefs.getString(KEY_USER, null) ?: return "مفيش مستخدم"
        if (amount !in GIFT_AMOUNTS) return "مبلغ الهدية مش من الأرقام المتاحة."
        val payload = JSONObject()
            .put("sender_id", uid)
            .put("recipient_id", recipientId)
            .put("post_id", postId ?: JSONObject.NULL)
            .put("amount", amount)
            .put("note", note?.trim()?.takeIf { it.isNotEmpty() } ?: JSONObject.NULL)
            .toString()
        val request = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + "/rest/v1/gifts")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=representation")
            .post(payload.toRequestBody(JSON))
            .build()
        return try {
            http.newCall(request).execute().use { r ->
                val t = r.body?.string().orEmpty()
                if (r.isSuccessful) {
                    android.util.Log.i("WanasCreator", "GIFT_SENT amount=$amount recipient=$recipientId post=${postId ?: "-"}")
                    null
                } else {
                    android.util.Log.w("WanasCreator", "GIFT_FAILED amount=$amount err=" + t.take(160))
                    t.take(200)
                }
            }
        } catch (e: Exception) {
            netLog("sendGift", "threw ${e.message}")
            "جرّب تاني بعد شوية."
        }
    }

    // ===================== أوسمة ونس (بند ٢٨٦) =====================

    /** آخر ٣٠ وسام — كل واحد باسم صاحبه، نفس استعلام medals.tsx. */
    fun medalsOverview(): List<MedalAward> {
        val body = authedGet(
            "/rest/v1/medals?select=medal,week_start,user_id,profiles!medals_user_id_fkey(display_name,username)" +
                "&order=week_start.desc&limit=30",
        ) ?: return emptyList()
        val out = ArrayList<MedalAward>()
        try {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val p = o.optJSONObject("profiles")
                val name = p?.optString("display_name").orEmpty()
                    .ifEmpty { p?.optString("username").orEmpty() }
                    .ifEmpty { "ونس" }
                out += MedalAward(
                    medal = o.optString("medal"),
                    weekStart = o.optString("week_start").takeIf { it.isNotEmpty() && it != "null" },
                    name = name,
                )
            }
        } catch (e: Exception) {
            netLog("medalsOverview", "parse ${e.message}")
        }
        android.util.Log.i("WanasMedals", "MEDALS_READ count=" + out.size)
        return out
    }

    /** أوسمتي أنا — عدد كل نوع. */
    fun myMedalCounts(): Map<String, Int> {
        val uid = prefs.getString(KEY_USER, null) ?: return emptyMap()
        val body = authedGet(
            "/rest/v1/medals?select=id,medal,week_start,awarded_at&user_id=eq.$uid&order=awarded_at.desc&limit=20",
        ) ?: return emptyMap()
        val counts = HashMap<String, Int>()
        try {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val m = arr.getJSONObject(i).optString("medal")
                counts[m] = (counts[m] ?: 0) + 1
            }
        } catch (e: Exception) {
            netLog("myMedalCounts", "parse ${e.message}")
        }
        android.util.Log.i("WanasMedals", "MEDALS_MINE total=" + counts.values.sum())
        return counts
    }

    // ===================== الإشراف والبلاغات (بند ٢٨٦) =====================

    /** هل الحساب الحالي أدمن؟ (جدول admins — نفس بوّابة moderation.tsx). */
    fun isModerator(): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val body = authedGet("/rest/v1/admins?select=user_id,role&user_id=eq.$uid&limit=1") ?: return false
        val admin = runCatching { JSONArray(body).length() > 0 }.getOrDefault(false)
        android.util.Log.i("WanasMod", "MOD_GATE admin=" + admin)
        return admin
    }

    fun contentReports(): List<ContentReport> {
        val body = authedGet(
            "/rest/v1/content_reports?select=id,reason,status,kind,created_at,reporter_id,reported_user_id,post_id,comment_id" +
                "&order=created_at.desc&limit=80",
        ) ?: return emptyList()
        val out = ArrayList<ContentReport>()
        runCatching {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += ContentReport(
                    id = o.optString("id"),
                    reason = o.optString("reason").takeIf { it.isNotEmpty() && it != "null" },
                    status = o.optString("status").takeIf { it.isNotEmpty() && it != "null" },
                    kind = o.optString("kind").takeIf { it.isNotEmpty() && it != "null" },
                    createdAt = o.optString("created_at").takeIf { it.isNotEmpty() && it != "null" },
                    reporterId = o.optString("reporter_id").takeIf { it.isNotEmpty() && it != "null" },
                    reportedUserId = o.optString("reported_user_id").takeIf { it.isNotEmpty() && it != "null" },
                    postId = o.optString("post_id").takeIf { it.isNotEmpty() && it != "null" },
                    commentId = o.optString("comment_id").takeIf { it.isNotEmpty() && it != "null" },
                )
            }
        }.onFailure { netLog("contentReports", "parse ${it.message}") }
        android.util.Log.i("WanasMod", "MOD_REPORTS count=" + out.size)
        return out
    }

    fun councilReports(): List<CouncilReport> {
        val body = authedGet(
            "/rest/v1/majlis_reports?select=id,reason,created_at,reporter_id,room_id&order=created_at.desc&limit=60",
        ) ?: return emptyList()
        val out = ArrayList<CouncilReport>()
        runCatching {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += CouncilReport(
                    id = o.optString("id"),
                    reason = o.optString("reason").takeIf { it.isNotEmpty() && it != "null" },
                    createdAt = o.optString("created_at").takeIf { it.isNotEmpty() && it != "null" },
                    reporterId = o.optString("reporter_id").takeIf { it.isNotEmpty() && it != "null" },
                    roomId = o.optString("room_id").takeIf { it.isNotEmpty() && it != "null" },
                )
            }
        }.onFailure { netLog("councilReports", "parse ${it.message}") }
        android.util.Log.i("WanasMod", "MOD_COUNCIL_REPORTS count=" + out.size)
        return out
    }

    fun moderationActions(): List<ModerationAction> {
        val body = authedGet(
            "/rest/v1/moderation_actions?select=id,admin_id,action,target_type,target_id,reason,created_at" +
                "&order=created_at.desc&limit=80",
        ) ?: return emptyList()
        val out = ArrayList<ModerationAction>()
        runCatching {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += ModerationAction(
                    id = o.optString("id"),
                    adminId = o.optString("admin_id"),
                    action = o.optString("action"),
                    targetType = o.optString("target_type"),
                    targetId = o.optString("target_id").takeIf { it.isNotEmpty() && it != "null" },
                    reason = o.optString("reason").takeIf { it.isNotEmpty() && it != "null" },
                    createdAt = o.optString("created_at").takeIf { it.isNotEmpty() && it != "null" },
                )
            }
        }.onFailure { netLog("moderationActions", "parse ${it.message}") }
        android.util.Log.i("WanasMod", "MOD_AUDIT count=" + out.size)
        return out
    }

    /** الحالات المفتوحة في الإشراف التلقائي + اللي عليها اعتراض. */
    fun modCases(): List<ModCase> {
        val body = authedGet(
            "/rest/v1/mod_cases?select=id,kind,content_id,author_id,state,category,appeal_state,appeal_text,created_at" +
                "&or=(state.in.(hidden,banned,review,skipped),appeal_state.eq.pending)&order=created_at.desc&limit=60",
        ) ?: return emptyList()
        val out = ArrayList<ModCase>()
        runCatching {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += ModCase(
                    id = o.optString("id"),
                    kind = o.optString("kind").takeIf { it.isNotEmpty() && it != "null" },
                    contentId = o.optString("content_id").takeIf { it.isNotEmpty() && it != "null" },
                    authorId = o.optString("author_id").takeIf { it.isNotEmpty() && it != "null" },
                    state = o.optString("state").takeIf { it.isNotEmpty() && it != "null" },
                    category = o.optString("category").takeIf { it.isNotEmpty() && it != "null" },
                    appealState = o.optString("appeal_state").takeIf { it.isNotEmpty() && it != "null" },
                    appealText = o.optString("appeal_text").takeIf { it.isNotEmpty() && it != "null" },
                    createdAt = o.optString("created_at").takeIf { it.isNotEmpty() && it != "null" },
                )
            }
        }.onFailure { netLog("modCases", "parse ${it.message}") }
        android.util.Log.i("WanasMod", "MOD_CASES count=" + out.size)
        return out
    }

    /** استطلاع المنشور — RPC get_poll (بند ٧٢). null يعني مفيش استطلاع. */
    fun getPoll(postId: String): PostPoll? {
        val payload = JSONObject().put("p_post", postId).toString()
        val (code, body) = authedSend("POST", "/rest/v1/rpc/get_poll", payload)
        if (code !in 200..299) return null
        if (body.isBlank() || body.trim() == "null") return null
        return try {
            val o = JSONObject(body)
            val optArr = o.optJSONArray("options") ?: return null
            val cntArr = o.optJSONArray("counts")
            val options = ArrayList<String>()
            for (i in 0 until optArr.length()) options += optArr.optString(i)
            val counts = ArrayList<Int>()
            if (cntArr != null) for (i in 0 until cntArr.length()) counts += cntArr.optInt(i)
            val mine = if (o.isNull("mine")) null else o.optInt("mine", -1).takeIf { it >= 0 }
            android.util.Log.i("WanasPoll", "POLL_LOAD options=" + options.size + " votes=" + counts.sum())
            PostPoll(options = options, counts = counts, mine = mine)
        } catch (e: Exception) {
            null
        }
    }

    /** تصويت في استطلاع — RPC vote_poll (بند ٧٢). */
    fun votePoll(postId: String, option: Int): Boolean {
        val payload = JSONObject().put("p_post", postId).put("p_option", option).toString()
        val (code, _) = authedSend("POST", "/rest/v1/rpc/vote_poll", payload)
        android.util.Log.i("WanasPoll", "POLL_VOTE option=" + option + " code=" + code)
        return code in 200..299
    }

    /** حالة الإشراف الخاصة بالمستخدم — RPC mod_my_status (بند ٦٤). */
    fun modMyStatus(): ModStatus? {
        val (code, body) = authedSend("POST", "/rest/v1/rpc/mod_my_status", "{}")
        if (code !in 200..299) {
            android.util.Log.i("WanasModNotice", "MOD_MY_STATUS err=$code")
            return null
        }
        return try {
            val o = JSONObject(body)
            val banObj = o.optJSONObject("ban")
            val ban = if (banObj == null) null else ModBan(
                until = banObj.optString("until").takeIf { it.isNotEmpty() && it != "null" },
                permanent = banObj.optBoolean("permanent", false),
            )
            val cases = ArrayList<ModCaseNotice>()
            val arr = o.optJSONArray("cases")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val c = arr.optJSONObject(i) ?: continue
                    cases += ModCaseNotice(
                        id = c.optString("id"),
                        kind = c.optString("kind").takeIf { it.isNotEmpty() && it != "null" },
                        state = c.optString("state").takeIf { it.isNotEmpty() && it != "null" },
                        level = c.optString("level").takeIf { it.isNotEmpty() && it != "null" },
                        category = c.optString("category").takeIf { it.isNotEmpty() && it != "null" },
                        appeal = c.optString("appeal").takeIf { it.isNotEmpty() && it != "null" },
                        at = c.optString("at").takeIf { it.isNotEmpty() && it != "null" },
                    )
                }
            }
            android.util.Log.i("WanasModNotice", "MOD_MY_STATUS ban=" + (ban != null) + " cases=" + cases.size)
            ModStatus(ban = ban, cases = cases)
        } catch (e: Exception) {
            null
        }
    }

    /** اعتراض على حالة — RPC mod_appeal (بند ٦٤). */
    fun modAppeal(caseId: String, text: String): Pair<Boolean, String?> {
        val payload = JSONObject().put("p_case", caseId).put("p_text", text.trim()).toString()
        val (code, body) = authedSend("POST", "/rest/v1/rpc/mod_appeal", payload)
        val ok = code in 200..299
        android.util.Log.i("WanasModNotice", "MOD_APPEAL ok=$ok code=$code")
        return ok to (if (ok) null else body.take(200))
    }

    /** معاينة مموّهة لحالة إشراف تلقائي — RPC mod_case_preview (بند ٦٣). */
    fun modCasePreview(caseId: String): ModCasePreview? {
        val payload = JSONObject().put("p_case", caseId).toString()
        val (code, body) = authedSend("POST", "/rest/v1/rpc/mod_case_preview", payload)
        if (code !in 200..299) {
            android.util.Log.i("WanasMod", "MOD_CASE_PREVIEW err=$code")
            return null
        }
        return try {
            val o = JSONObject(body)
            val media = ArrayList<ModCaseMedia>()
            val arr = o.optJSONArray("media")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val m = arr.optJSONObject(i) ?: continue
                    val url = m.optString("url")
                    if (url.isEmpty()) continue
                    media += ModCaseMedia(url = url, type = m.optString("type").ifEmpty { "image" })
                }
            }
            ModCasePreview(text = o.optString("text").takeIf { it.isNotEmpty() && it != "null" }, media = media)
        } catch (e: Exception) {
            null
        }
    }

    /** قرار إشراف على الحالة — RPC mod_decide (restore / uphold / unban). */
    fun modDecide(caseId: String, action: String): Boolean {
        val payload = JSONObject().put("p_case", caseId).put("p_action", action).toString()
        val (code, body) = authedSend("POST", "/rest/v1/rpc/mod_decide", payload)
        android.util.Log.i("WanasMod", "MOD_DECIDE action=$action code=$code")
        return code in 200..299 && !body.contains("error")
    }

    fun verificationRequests(): List<VerificationRequest> {
        val body = authedGet(
            "/rest/v1/verification_requests?select=id,user_id,reason,link_url,created_at&status=eq.pending" +
                "&order=created_at.desc&limit=50",
        ) ?: return emptyList()
        val out = ArrayList<VerificationRequest>()
        runCatching {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += VerificationRequest(
                    id = o.optString("id"),
                    userId = o.optString("user_id"),
                    reason = o.optString("reason").takeIf { it.isNotEmpty() && it != "null" },
                    linkUrl = o.optString("link_url").takeIf { it.isNotEmpty() && it != "null" },
                    createdAt = o.optString("created_at").takeIf { it.isNotEmpty() && it != "null" },
                )
            }
        }.onFailure { netLog("verificationRequests", "parse ${it.message}") }
        android.util.Log.i("WanasMod", "MOD_VERIFY count=" + out.size)
        return out
    }

    /**
     * إبلاغ عن محتوى/حساب — نفس إدراج RN في content_reports.
     * المستخدم العادي هو اللي بيبلّغ، والأدمن هو اللي بيشوف الطابور (RLS).
     */
    fun reportContent(
        reason: String,
        kind: String = "post",
        postId: String? = null,
        commentId: String? = null,
        reportedUserId: String? = null,
    ): String? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return "مفيش جلسة"
        val uid = prefs.getString(KEY_USER, null) ?: return "مفيش مستخدم"
        val payload = JSONObject()
            .put("reporter_id", uid)
            .put("reason", reason)
            .put("kind", kind)
            .put("status", "open")
            .apply {
                if (postId != null) put("post_id", postId)
                if (commentId != null) put("comment_id", commentId)
                if (reportedUserId != null) put("reported_user_id", reportedUserId)
            }
            .toString()
        val request = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + "/rest/v1/content_reports")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=representation")
            .post(payload.toRequestBody(JSON))
            .build()
        return try {
            http.newCall(request).execute().use { r ->
                val t = r.body?.string().orEmpty()
                if (r.isSuccessful) {
                    val id = runCatching { JSONArray(t).getJSONObject(0).optString("id") }.getOrNull()
                    android.util.Log.i("WanasMod", "MOD_REPORT_CREATED id=" + id + " reason=" + reason)
                    null
                } else t.take(200)
            }
        } catch (e: Exception) {
            netLog("reportContent", "threw ${e.message}")
            "جرّب تاني بعد شوية."
        }
    }

    /** تحديث حالة بلاغ — نفس تحديث RN على content_reports. */
    fun setReportStatus(id: String, status: String): String? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return "مفيش جلسة"
        val request = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + "/rest/v1/content_reports?id=eq.$id")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .patch(JSONObject().put("status", status).toString().toRequestBody(JSON))
            .build()
        return try {
            http.newCall(request).execute().use { r -> if (r.isSuccessful) null else "مقدرتش أحدّث البلاغ." }
        } catch (e: Exception) {
            netLog("setReportStatus", "threw ${e.message}")
            "جرّب تاني بعد شوية."
        }
    }

    /** تسجيل إجراء إشراف في سجل التدقيق — نفس إدراج RN في moderation_actions. */
    fun logModerationAction(action: String, targetType: String, targetId: String?, reportId: String?, reason: String?): String? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return "مفيش جلسة"
        val uid = prefs.getString(KEY_USER, null) ?: return "مفيش مستخدم"
        val payload = JSONObject()
            .put("admin_id", uid)
            .put("action", action)
            .put("target_type", targetType)
            .put("target_id", targetId ?: JSONObject.NULL)
            .put("report_id", reportId ?: JSONObject.NULL)
            .put("reason", reason ?: JSONObject.NULL)
            .toString()
        val request = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + "/rest/v1/moderation_actions")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .post(payload.toRequestBody(JSON))
            .build()
        return try {
            http.newCall(request).execute().use { r ->
                if (r.isSuccessful) {
                    android.util.Log.i("WanasMod", "MOD_ACTION_LOGGED action=$action target=$targetType")
                    null
                } else "مقدرتش أسجّل الإجراء."
            }
        } catch (e: Exception) {
            netLog("logModerationAction", "threw ${e.message}")
            "جرّب تاني بعد شوية."
        }
    }

    /** رسائل محادثة واحدة مع شخص واحد — من direct_messages. */
    fun thread(peerId: String, limit: Int = 200): List<ChatMessage> {
        if (!prefs.contains(KEY_TOKEN)) netLog("thread", "no token in session")
        val token = prefs.getString(KEY_TOKEN, null) ?: return emptyList()
        if (!prefs.contains(KEY_USER)) netLog("thread", "no uid in session")
        val uid = prefs.getString(KEY_USER, null) ?: return emptyList()
        return try {
            val request = Request.Builder()
                .url(
                    "${WanasConfig.SUPABASE_URL}/rest/v1/direct_messages" +
                        "?select=id,sender_id,recipient_id,body,created_at,read_at,delivered_at,reply_to,media_type,media_url,pinned" +
                        "&or=(and(sender_id.eq.$uid,recipient_id.eq.$peerId),and(sender_id.eq.$peerId,recipient_id.eq.$uid))" +
                        "&order=created_at.desc&limit=$limit",
                )
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                netLog("thread", "http ${response.code}")
                if (!response.isSuccessful) return emptyList()
                val array = JSONArray(body)
                (0 until array.length()).mapNotNull { i ->
                    val o = array.optJSONObject(i) ?: return@mapNotNull null
                    ChatMessage(
                        id = o.optString("id"),
                        body = o.optString("body"),
                        mine = o.optString("sender_id") == uid,
                        createdAt = o.optString("created_at"),
                        // optString بترجع "null" نص لو القيمة null في JSON — لازم نستبعدها
                        delivered = o.optString("delivered_at").let { it.isNotEmpty() && it != "null" },
                        read = o.optString("read_at").let { it.isNotEmpty() && it != "null" },
                        replyTo = o.optString("reply_to").let { if (it.isEmpty() || it == "null") null else it },
                        mediaType = o.optString("media_type").let { if (it.isEmpty() || it == "null") null else it },
                        mediaUrl = o.optString("media_url").let { if (it.isEmpty() || it == "null") null else it },
                        pinned = o.optString("pinned").let { it == "true" },
                    )
                }.reversed()
            }
        } catch (e: Exception) {
            netLog("thread", "threw ${e.message}")
            emptyList()
        }
    }

    /**
     * إرسال تجربة على السيرفر (`send_test_push`) وقراءة حالة الإرسال.
     * بيرجّع الحالة النهائية للصف في `push_dispatch`: sent / error / pending.
     */
    fun pushDispatchStatus(attempts: Int = 30): String {
        val (code, body) = authedSend("POST", "/rest/v1/rpc/send_test_push", "{}")
        netLog("sendTestPush", "http $code body " + body.take(120))
        val uid = prefs.getString(KEY_USER, null) ?: return "no_user"
        var last = "unknown"
        for (i in 0 until attempts) {
            val read = authedGet("/rest/v1/push_dispatch?select=id,status&user_id=eq.$uid&order=created_at.desc&limit=1")
            if (read != null) {
                val status = try {
                    JSONArray(read).optJSONObject(0)?.optString("status").orEmpty()
                } catch (e: Exception) {
                    ""
                }
                if (status.isNotEmpty()) {
                    last = status
                    if (status != "pending" && status != "queued") return status
                }
            }
            Thread.sleep(2_000)
        }
        return last
    }

    /** حفظ توكن الجهاز في push_tokens (نفس عقد RN: on_conflict=token). */
    fun upsertPushToken(row: JSONObject): Boolean = try {
        val token = prefs.getString(KEY_TOKEN, null) ?: return false
        val request = Request.Builder()
            .url("${WanasConfig.SUPABASE_URL}/rest/v1/push_tokens?on_conflict=token")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
            .post(row.toString().toRequestBody(JSON))
            .build()
        http.newCall(request).execute().use { r ->
            netLog("upsertPushToken", "http ${r.code}")
            r.isSuccessful
        }
    } catch (e: Exception) {
        netLog("upsertPushToken", "threw " + e.message)
        false
    }

    /** هل التوكن ده متسجل فعلًا في الداتابيز؟ (قراءة رجوع، مش افتراض) */
    fun pushTokenExists(token: String): Boolean = try {
        val bearer = prefs.getString(KEY_TOKEN, null) ?: return false
        val request = Request.Builder()
            .url("${WanasConfig.SUPABASE_URL}/rest/v1/push_tokens?select=token,user_id&token=eq.$token&limit=1")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $bearer")
            .get()
            .build()
        http.newCall(request).execute().use { r ->
            val body = r.body?.string().orEmpty()
            netLog("pushTokenExists", "http ${r.code}")
            r.isSuccessful && JSONArray(body).length() > 0
        }
    } catch (e: Exception) {
        netLog("pushTokenExists", "threw " + e.message)
        false
    }

    /** تعليم رسايل الطرف التاني إنها اتقرأت — كتابة read_at. */
    fun markThreadRead(peerId: String): Boolean {
        if (!prefs.contains(KEY_TOKEN)) netLog("markThreadRead", "no token in session")
        val token = prefs.getString(KEY_TOKEN, null) ?: return false
        if (!prefs.contains(KEY_USER)) netLog("markThreadRead", "no uid in session")
        val uid = prefs.getString(KEY_USER, null) ?: return false
        return try {
            // RN بيكتب الاتنين مع بعض لما المحادثة تتفتح (chat/[id].tsx) —
            // من غير delivered_at علامة ✓✓ مبتظهرش أبدًا
            val now = java.time.Instant.now().toString()
            val payload = JSONObject().put("read_at", now).put("delivered_at", now).toString()
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/rest/v1/direct_messages?sender_id=eq.$peerId&recipient_id=eq.$uid&read_at=is.null")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=minimal")
                .patch(payload.toRequestBody(JSON))
                .build()
            http.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) {
            netLog("markThreadRead", "threw ${e.message}")
            false
        }
    }

    /** إرسال رسالة — كتابة حقيقية في direct_messages. */
    fun sendMessage(
        peerId: String,
        text: String,
        replyTo: String? = null,
        mediaType: String? = null,
        mediaUrl: String? = null,
    ): Boolean {
        if (!prefs.contains(KEY_TOKEN)) netLog("sendMessage", "no token in session")
        val token = prefs.getString(KEY_TOKEN, null) ?: return false
        if (!prefs.contains(KEY_USER)) netLog("sendMessage", "no uid in session")
        val uid = prefs.getString(KEY_USER, null) ?: return false
        // رسالة ميديا بتيجي من غير نص — كانت بترجع false هنا وتسكت، فالصورة ماكانتش بتتبعت خالص
        if (text.isBlank() && mediaUrl.isNullOrBlank()) { netLog("sendMessage", "rejected locally: text.isBlank() && mediaUrl.isNullOrBlank()"); return false }
        val body = text.ifBlank { if (mediaType == "image") "صورة" else "مرفق" }
        return try {
            val payload = JSONObject()
                .put("sender_id", uid)
                .put("recipient_id", peerId)
                .put("body", body)
                .apply { if (replyTo != null) put("reply_to", replyTo) }
                .apply { if (mediaType != null) put("media_type", mediaType) }
                .apply { if (mediaUrl != null) put("media_url", mediaUrl) }
                .toString()
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/rest/v1/direct_messages")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=minimal")
                .post(payload.toRequestBody(JSON))
                .build()
            http.newCall(request).execute().use { r ->
                if (!r.isSuccessful) {
                    val err = r.body?.string().orEmpty()
                    android.util.Log.e("WanasPick", "insert failed ${r.code} ${err.take(200)}")
                    lastSendError = when {
                        err.contains("recipient_not_accepting") -> "الشخص ده مش بيستقبل رسايل منك"
                        err.contains("blocked") -> "مينفعش تبعت رسالة لشخص محظور"
                        else -> "مقدرناش نبعت الرسالة (${r.code})"
                    }
                } else {
                    lastSendError = null
                }
                r.isSuccessful
            }
        } catch (e: Exception) {
            android.util.Log.e("WanasPick", "insert threw ${e.message}")
            false
        }
    }

    /** اهتمامات المستخدم من `profiles.interests` — زي ما RN بتقراها في تاب المجالس. */
    fun myInterests(): List<String> {
        val token = prefs.getString(KEY_TOKEN, null) ?: return emptyList()
        val uid = prefs.getString(KEY_USER, null) ?: return emptyList()
        return try {
            val request = Request.Builder()
                .url(WanasConfig.SUPABASE_URL + "/rest/v1/profiles?select=interests&id=eq." + uid)
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()
            http.newCall(request).execute().use { r ->
                val text = r.body?.string().orEmpty()
                if (!r.isSuccessful) return emptyList()
                val arr = JSONArray(text).optJSONObject(0)?.optJSONArray("interests") ?: return emptyList()
                (0 until arr.length()).mapNotNull { arr.optString(it).trim().ifEmpty { null } }.take(6)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * إنشاء مجلس — نفس عقد RN في `lib/councils.ts` + `app/(tabs)/councils.tsx`:
     * صف في `majlis_rooms`، وبعده المضيف عضو في `majlis_members` بدور host،
     * وبعدها بنكتب kind/speak_policy/status وsettings{category, tags, qa, joinPolicy}.
     * بيرجّع معرّف المجلس، أو null لو أي خطوة فشلت.
     */
    fun createCouncil(
        title: String,
        topic: String? = null,
        category: String? = null,
        kind: String = "public",
        policy: String = "request",
        qa: Boolean = false,
        joinPolicy: String = "all",
    ): String? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        val uid = prefs.getString(KEY_USER, null) ?: return null
        val body = JSONObject()
            .put("host_id", uid)
            .put("title", title.trim())
            .put("description", "")
            .put("visibility", kind)
            .put("scheduled_at", JSONObject.NULL)
            .put("is_recorded", false)
        val created = postJson(
            "/rest/v1/majlis_rooms?select=id",
            body,
            token,
            "return=representation",
        ) ?: return null
        val id = try {
            JSONArray(created).optJSONObject(0)?.optString("id")?.ifEmpty { null }
        } catch (e: Exception) {
            null
        } ?: return null
        postJson(
            "/rest/v1/majlis_members",
            JSONObject().put("room_id", id).put("user_id", uid).put("role", "host"),
            token,
            "return=minimal",
        )
        val settings = JSONObject()
            .put("qa", qa)
            .put("joinPolicy", joinPolicy)
            .put("tags", JSONArray())
        if (!category.isNullOrEmpty()) settings.put("category", category)
        patchJson(
            "/rest/v1/majlis_rooms?id=eq." + id,
            JSONObject()
                .put("topic", topic?.trim()?.ifEmpty { null } ?: JSONObject.NULL)
                .put("kind", kind)
                .put("speak_policy", policy)
                .put("status", "live")
                .put("is_live", true)
                .put("visibility", kind)
                .put("settings", settings),
            token,
        )
        return id
    }

    /**
     * حذف مجلس أنشأه التست — بقايا التست بس، مش بيانات مستخدم.
     * بيمسح عضويات المجلس الأول، وبعدين الصف نفسه.
     */
    fun deleteCouncil(id: String): Boolean {
        val token = prefs.getString(KEY_TOKEN, null) ?: return false
        deleteRows("/rest/v1/majlis_members?room_id=eq." + id, token)
        return deleteRows("/rest/v1/majlis_rooms?id=eq." + id, token)
    }

    private fun deleteRows(path: String, token: String): Boolean {
        return try {
            val request = Request.Builder()
                .url(WanasConfig.SUPABASE_URL + path)
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .delete()
                .build()
            http.newCall(request).execute().use { r ->
                netLog("deleteCouncil", "delete http ${r.code}")
                r.isSuccessful
            }
        } catch (e: Exception) {
            netLog("deleteCouncil", "delete threw ${e.message}")
            false
        }
    }

    private fun postJson(path: String, body: JSONObject, token: String, prefer: String): String? {
        return try {
            val request = Request.Builder()
                .url(WanasConfig.SUPABASE_URL + path)
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", prefer)
                .post(body.toString().toRequestBody("application/json".toMediaType()))
                .build()
            http.newCall(request).execute().use { r ->
                val text = r.body?.string().orEmpty()
                netLog("createCouncil", "post http ${r.code}")
                if (r.isSuccessful) text else null
            }
        } catch (e: Exception) {
            netLog("createCouncil", "post threw ${e.message}")
            null
        }
    }

    private fun patchJson(path: String, body: JSONObject, token: String): Boolean {
        return try {
            val request = Request.Builder()
                .url(WanasConfig.SUPABASE_URL + path)
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=minimal")
                .patch(body.toString().toRequestBody("application/json".toMediaType()))
                .build()
            http.newCall(request).execute().use { r ->
                netLog("createCouncil", "patch http ${r.code}")
                r.isSuccessful
            }
        } catch (e: Exception) {
            netLog("createCouncil", "patch threw ${e.message}")
            false
        }
    }

    /** المجالس: الغرف الحقيقية من majlis_rooms + عدد الأعضاء من majlis_members. */
    fun rooms(limit: Int = 30): List<MajlisRoom> {
        if (!prefs.contains(KEY_TOKEN)) netLog("rooms", "no token in session")
        val token = prefs.getString(KEY_TOKEN, null) ?: return emptyList()
        val rooms = mutableListOf<JSONObject>()
        try {
            val request = Request.Builder()
                .url(
                    "${WanasConfig.SUPABASE_URL}/rest/v1/majlis_rooms" +
                        "?select=id,title,topic,host_id,is_live,status,created_at,settings" +
                        "&status=neq.ended&order=created_at.desc&limit=$limit",
                )
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                netLog("rooms", "http ${response.code}")
                if (!response.isSuccessful) return emptyList()
                val array = JSONArray(body)
                for (i in 0 until array.length()) array.optJSONObject(i)?.let { rooms.add(it) }
            }
        } catch (e: Exception) {
            return emptyList()
        }
        if (rooms.isEmpty()) return emptyList()
        val ids = rooms.mapNotNull { it.optString("id").ifEmpty { null } }
        val counts = mutableMapOf<String, Int>()
        try {
            val request = Request.Builder()
                .url(
                    "${WanasConfig.SUPABASE_URL}/rest/v1/majlis_members?select=room_id" +
                        "&left_at=is.null&room_id=in.(${ids.joinToString(",")})&limit=2000",
                )
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val array = JSONArray(body)
                    for (i in 0 until array.length()) {
                        val rid = array.optJSONObject(i)?.optString("room_id") ?: continue
                        counts[rid] = (counts[rid] ?: 0) + 1
                    }
                }
            }
        } catch (e: Exception) {
            // العدد مش شرط
        }
        val hosts = mutableMapOf<String, Pair<String, String?>>()
        try {
            val hostIds = rooms.mapNotNull { it.optString("host_id").ifEmpty { null } }.distinct()
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/rest/v1/profiles?select=id,display_name,username&id=in.(${hostIds.joinToString(",")})")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val array = JSONArray(body)
                    for (i in 0 until array.length()) {
                        val o = array.optJSONObject(i) ?: continue
                        val username = o.optString("username").ifEmpty { null }
                        hosts[o.optString("id")] = Pair(
                            o.optString("display_name").ifEmpty { username.orEmpty() }.ifEmpty { "ونس" },
                            username,
                        )
                    }
                }
            }
        } catch (e: Exception) {
            // الاسم مش شرط
        }
        return rooms.map { r ->
            val host = hosts[r.optString("host_id")]
            MajlisRoom(
                id = r.optString("id"),
                title = r.optString("title").ifEmpty { "مجلس من غير عنوان" },
                topic = r.optString("topic").ifEmpty { null },
                hostName = host?.first ?: "ونس",
                hostUsername = host?.second,
                live = r.optBoolean("is_live"),
                listeners = counts[r.optString("id")] ?: 0,
                category = r.optJSONObject("settings")?.optString("category")?.ifEmpty { null },
                tags = r.optJSONObject("settings")?.optJSONArray("tags")?.let { arr ->
                    (0 until arr.length()).mapNotNull { arr.optString(it).ifEmpty { null } }
                } ?: emptyList(),
                status = r.optString("status").ifEmpty { null },
            )
        }
    }

    /** منشورات صاحب الحساب — للملف الشخصي. */
    fun myPosts(limit: Int = 50): List<FeedPost> {
        if (!prefs.contains(KEY_TOKEN)) netLog("myPosts", "no token in session")
        val token = prefs.getString(KEY_TOKEN, null) ?: return emptyList()
        if (!prefs.contains(KEY_USER)) netLog("myPosts", "no uid in session")
        val uid = prefs.getString(KEY_USER, null) ?: return emptyList()
        val posts = queryPosts(
            token,
            "select=$FEED_SELECT&author_id=eq.$uid&deleted_at=is.null&order=created_at.desc&limit=$limit",
        )
        android.util.Log.i("WanasPosts", "mine count=${posts.size} media=${posts.map { it.mediaType }}")
        if (posts.isEmpty()) return emptyList()
        return withSignedMedia(token, posts)
    }

    // ===== الأصدقاء (بند ٢٩٣) =====

    /** كل صداقاتي كمعرّفات — من `friends` (user_a/user_b). */
    fun friendIds(): List<String> {
        val uid = prefs.getString(KEY_USER, null) ?: return emptyList()
        val raw = authedGet("/rest/v1/friends?select=user_a,user_b&or=(user_a.eq.$uid,user_b.eq.$uid)&limit=1000")
            ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val ids = ArrayList<String>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                Friends.otherUser(o.optString("user_a"), o.optString("user_b"), uid)?.let { ids += it }
            }
            Friends.cleanIds(ids, uid)
        } catch (e: Exception) {
            netLog("friendIds", "threw ${e.message}")
            emptyList()
        }
    }

    /** طلبات الصداقة الواردة المعلّقة. */
    fun friendRequests(): List<Friends.Request> {
        val uid = prefs.getString(KEY_USER, null) ?: return emptyList()
        val raw = authedGet(
            "/rest/v1/friend_requests?select=id,from_user&to_user=eq.$uid&status=eq.pending&limit=100",
        ) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<Friends.Request>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += Friends.Request(
                    id = o.optString("id"),
                    fromUser = o.optString("from_user"),
                    name = null,
                    username = null,
                )
            }
            android.util.Log.i("WanasFriends", "FRIEND_REQUESTS count=${out.size}")
            out
        } catch (e: Exception) {
            netLog("friendRequests", "threw ${e.message}")
            emptyList()
        }
    }

    /** إرسال طلب صداقة (RPC زي RN). */
    fun sendFriendRequest(toUser: String): Boolean {
        val res = authedSend("POST", "/rest/v1/rpc/send_friend_request", JSONObject().put("p_to_user", toUser).toString())
        android.util.Log.i("WanasFriends", "FRIEND_REQUEST_SENT to=$toUser http=${res.first}")
        return res.first in 200..299
    }

    /** قبول/رفض طلب صداقة (RPC زي RN). */
    fun respondFriendRequest(requestId: String, accept: Boolean): Boolean {
        val payload = JSONObject()
            .put("p_request_id", requestId)
            .put("p_status", if (accept) "accepted" else "declined")
            .toString()
        val res = authedSend("POST", "/rest/v1/rpc/respond_friend_request", payload)
        android.util.Log.i("WanasFriends", "FRIEND_REQUEST_RESPOND id=$requestId accept=$accept http=${res.first}")
        return res.first in 200..299
    }

    /** منشورات حساب تاني (بند ٢٨٨) — بروفايل من رابط لازم يورّي شغل صاحبه. */
    fun postsByAuthor(authorId: String, limit: Int = 30): List<FeedPost> {
        val token = prefs.getString(KEY_TOKEN, null) ?: return emptyList()
        if (authorId.isBlank()) return emptyList()
        val posts = queryPosts(
            token,
            "select=$FEED_SELECT&author_id=eq.$authorId&deleted_at=is.null&order=created_at.desc&limit=$limit",
        )
        android.util.Log.i("WanasPosts", "author=$authorId count=${posts.size}")
        if (posts.isEmpty()) return emptyList()
        return withSignedMedia(token, posts)
    }

    /** الونسة: آخر رسالة لكل محادثة + عدد غير المقروء — من direct_messages. */
    /**
     * توقيع الميديا **بنداء واحد** مع كاش: اللي متوقّع قبل كده مبيتعملوش نداء،
     * والباقي بيتوقّع مرة واحدة ويترجع للكاش. النداء الواحد ده هو اللي بيخلّي صور
     * القايمة (٣٥٣ محادثة) ممكنة — صف‑بصف يبقى دقايق.
     */
    fun signCached(paths: List<String>): Map<String, String> {
        val real = paths.filter { it.isNotBlank() }
        val need = real.filter { !it.startsWith("http") && TabCache.signedUrl(it) == null }.distinct()
        if (need.isNotEmpty()) {
            TabCache.putSigned(signedMedia(need))
        }
        return real.associateWith { path ->
            if (path.startsWith("http")) path else TabCache.signedUrl(path).orEmpty()
        }.filterValues { it.isNotEmpty() }
    }

    fun conversations(): List<Conversation> {
        if (!prefs.contains(KEY_TOKEN)) netLog("conversations", "no token in session")
        val token = prefs.getString(KEY_TOKEN, null) ?: return emptyList()
        if (!prefs.contains(KEY_USER)) netLog("conversations", "no uid in session")
        val uid = prefs.getString(KEY_USER, null) ?: return emptyList()
        val rows = mutableListOf<JSONObject>()
        try {
            val request = Request.Builder()
                .url(
                    "${WanasConfig.SUPABASE_URL}/rest/v1/direct_messages" +
                        "?select=sender_id,recipient_id,body,media_type,created_at,read_at" +
                        "&or=(sender_id.eq.$uid,recipient_id.eq.$uid)&order=created_at.desc&limit=500",
                )
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                netLog("conversations", "http ${response.code}")
                if (!response.isSuccessful) return emptyList()
                val array = JSONArray(body)
                for (i in 0 until array.length()) array.optJSONObject(i)?.let { rows.add(it) }
            }
        } catch (e: Exception) {
            return emptyList()
        }
        val latest = LinkedHashMap<String, JSONObject>()
        val unread = mutableMapOf<String, Int>()
        rows.forEach { m ->
            val sender = m.optString("sender_id")
            val recipient = m.optString("recipient_id")
            val peer = if (sender == uid) recipient else sender
            if (!latest.containsKey(peer)) latest[peer] = m
            if (recipient == uid && m.optString("read_at").isEmpty()) {
                unread[peer] = (unread[peer] ?: 0) + 1
            }
        }
        if (latest.isEmpty()) return emptyList()
        val people = mutableMapOf<String, Triple<String, String?, String?>>()
        try {
            val ids = latest.keys.joinToString(",")
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/rest/v1/profiles?select=id,display_name,username,avatar_url&id=in.($ids)")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val array = JSONArray(body)
                    for (i in 0 until array.length()) {
                        val o = array.optJSONObject(i) ?: continue
                        val username = o.optString("username").ifEmpty { null }
                        people[o.optString("id")] = Triple(
                            o.optString("display_name").ifEmpty { username.orEmpty() },
                            username,
                            o.optString("avatar_url").ifEmpty { null },
                        )
                    }
                }
            }
        } catch (e: Exception) {
            // الاسم مش شرط لعرض المحادثة
        }
        // مسار الصورة بس — التوقيع بيحصل للصفوف اللي على الشاشة في ChatsTab (مش للقايمة كلها)
        return latest.map { (peer, m) ->
            val person = people[peer]
            val type = m.optString("media_type")
            // معاينة آخر رسالة — نفس ترتيب previewOf في app/(tabs)/messages.tsx بالحرف
            val text = m.optString("body").ifEmpty {
                when {
                    type.startsWith("image") -> "صورة"
                    type.startsWith("video") -> "فيديو"
                    type == "audio" -> "رسالة صوتية"
                    type == "file" -> "ملف"
                    type == "sticker" -> "ستيكر"
                    type == "location" -> "موقع"
                    type == "poll" -> "استفتاء"
                    else -> ""
                }
            }
            Conversation(
                peerId = peer,
                name = person?.first?.ifEmpty { null } ?: "مستخدم",
                username = person?.second,
                lastBody = text,
                lastAt = m.optString("created_at"),
                unread = unread[peer] ?: 0,
                mine = m.optString("sender_id") == uid,
                lastType = type.ifEmpty { null },
                avatarUrl = person?.third,
            )
        }
    }

    /** تبويب الفيديو: منشورات media_type = video، الأحدث الأول. */
    fun videos(limit: Int = 30, category: String? = null): List<FeedPost> {
        if (!prefs.contains(KEY_TOKEN)) netLog("videos", "no token in session")
        val token = prefs.getString(KEY_TOKEN, null) ?: return emptyList()
        // نفس applyVideoCategory في RN: «الكل» أو null = بدون فلتر
        val cat = if (category.isNullOrEmpty() || category == "all") "" else "&category=eq.$category"
        val posts = queryPosts(
            token,
            "select=$FEED_SELECT&media_type=eq.video&deleted_at=is.null&archived_at=is.null$cat&order=created_at.desc&limit=$limit",
        )
        android.util.Log.i("WanasPosts", "mine count=${posts.size} media=${posts.map { it.mediaType }}")
        if (posts.isEmpty()) return emptyList()
        return withSignedMedia(token, posts)
    }

    /** rank_posts_v2 — نفس فلترة rank_posts لكن الترتيب: متابعتك وانت الأول، وبعدها العام. */
    private fun rankedIdsV2(token: String, limit: Int): List<String> {
        return try {
            val payload = JSONObject().put("p_limit", limit).put("p_offset", 0).toString()
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/rest/v1/rpc/rank_posts_v2")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody(JSON))
                .build()
            http.newCall(request).execute().use { response ->
                netLog("rankedIdsV2", "http ${response.code}")
                if (!response.isSuccessful) return emptyList()
                val body = response.body?.string().orEmpty()
                val array = JSONArray(body)
                (0 until array.length()).mapNotNull { i ->
                    array.optJSONObject(i)?.optString("post_id")?.ifEmpty { null }
                }
            }
        } catch (e: Exception) {
            netLog("rankedIdsV2", "threw ${e.message}")
            emptyList()
        }
    }

    private fun rankedIds(token: String, limit: Int): List<String> {
        // النسخة الجديدة: متابعتك الأول وبعدها العام. لو مش موجودة على السيرفر نرجع للقديمة.
        val v2 = rankedIdsV2(token, limit)
        if (v2.isNotEmpty()) return v2
        return try {
            val payload = JSONObject()
                .put("p_surface", "feed")
                .put("p_limit", limit)
                .put("p_offset", 0)
                .put("p_category", JSONObject.NULL)
                .put("p_seed", (1..9999).random())
                .toString()
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/rest/v1/rpc/rank_posts")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody(JSON))
                .build()
            http.newCall(request).execute().use { response ->
                netLog("rankedIds", "http ${response.code}")
                if (!response.isSuccessful) return emptyList()
                val body = response.body?.string().orEmpty()
                val array = JSONArray(body)
                (0 until array.length()).mapNotNull { i ->
                    array.optJSONObject(i)?.optString("post_id")?.ifEmpty { null }
                }
            }
        } catch (e: Exception) {
            netLog("rankedIds", "threw ${e.message}")
            emptyList()
        }
    }

    private fun postsByIds(token: String, ids: List<String>): List<FeedPost> {
        val list = ids.joinToString(",") { it }
        return queryPosts(token, "select=$FEED_SELECT&id=in.($list)&deleted_at=is.null")
    }

    /** بوست واحد بالـid — للروابط العميقة (بند ٢٨٨). */
    fun postById(id: String): FeedPost? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        val rows = queryPosts(token, "select=$FEED_SELECT&id=eq.$id&deleted_at=is.null&limit=1")
        val post = rows.firstOrNull()
        android.util.Log.i("WanasDeepLink", "post id=$id found=${post != null} body=${post?.body?.take(30)}")
        if (post == null) return null
        return withSignedMedia(token, listOf(post)).first()
    }

    private fun recentPosts(token: String, limit: Int): List<FeedPost> {
        return queryPosts(
            token,
            "select=$FEED_SELECT&deleted_at=is.null&archived_at=is.null&order=created_at.desc&limit=$limit",
        )
    }

    private fun queryPosts(token: String, query: String): List<FeedPost> {
        return try {
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/rest/v1/posts?$query")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                netLog("queryPosts", "http ${response.code}")
                if (!response.isSuccessful) return emptyList()
                val array = JSONArray(body)
                (0 until array.length()).mapNotNull { i ->
                    array.optJSONObject(i)?.let { parsePost(it) }
                }
            }
        } catch (e: Exception) {
            netLog("queryPosts", "threw ${e.message}")
            emptyList()
        }
    }

    /**
     * رفع صورة في محادثة. البكت dm-media، والمسار لازم يبدأ بـ<user_id>/ وإلا RLS بيرفض (403).
     * بيرجع المرجع اللي بيتخزن في media_url: "dm-media/<path>".
     */
    fun uploadDmMedia(bytes: ByteArray, ext: String, mime: String): String? {
        if (!prefs.contains(KEY_TOKEN)) netLog("uploadDmMedia", "no token in session")
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        if (!prefs.contains(KEY_USER)) netLog("uploadDmMedia", "no uid in session")
        val uid = prefs.getString(KEY_USER, null) ?: return null
        if (bytes.isEmpty()) return null
        val path = "$uid/dm-" + System.currentTimeMillis() + "." + ext
        android.util.Log.i("WanasPick", "upload start path=$path bytes=${bytes.size} mime=$mime")
        return try {
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/storage/v1/object/dm-media/$path")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("x-upsert", "false")
                .post(bytes.toRequestBody(mime.toMediaTypeOrNull()))
                .build()
            http.newCall(request).execute().use { r ->
                if (r.isSuccessful) "dm-media/$path" else {
                    android.util.Log.e("WanasPick", "upload failed ${r.code} ${r.body?.string()?.take(200)} path=$path")
                    null
                }
            }
        } catch (e: Exception) {
            netLog("uploadDmMedia", "threw ${e.message}")
            null
        }
    }

    /**
     * توقيع مسارات ميديا المحادثات.
     * dm-media بيتوقّع من storage مباشرةً (دالة media-sign مش بتعرف البكت ده)،
     * وأي بكت تاني بيمشي على media-sign زي باقي التطبيق.
     */
    /** أسماء حسابات بمعرّفاتها — استعلام واحد بس. */
    fun profileNamesById(ids: List<String>): Map<String, String> {
        if (ids.isEmpty()) return emptyMap()
        val token = prefs.getString(KEY_TOKEN, null) ?: return emptyMap()
        val (code, body) = authedSend(
            "GET",
            "/rest/v1/profiles?id=in.(" + ids.joinToString(",") + ")&select=id,username,display_name",
            null,
        )
        if (code !in 200..299) return emptyMap()
        return try {
            val arr = JSONArray(body)
            val out = HashMap<String, String>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("display_name").takeUnless { it.isEmpty() || it == "null" }
                    ?: o.optString("username").takeUnless { it.isEmpty() || it == "null" }
                if (name != null) out[o.optString("id")] = name
            }
            out
        } catch (e: Exception) {
            emptyMap()
        }
    }

    /**
     * جملة الإشعار بالعربي — نفس خريطة RN (KIND_LABEL) مع أسماء بديلة مستخدمة في الداتابيز.
     * أي نوع مش معروف بيرجع جملة عامة مفهومة، مش المفتاح الخام.
     */
    fun notificationText(kind: String, payloadText: String?, payload: JSONObject?): String {
        val base = when (kind.lowercase()) {
            "founding_verify" -> "تقدر توثّق حسابك: إنت من أول ١٠٠ مستخدم"
            "moderation" -> "مراجعة المحتوى"
            "reaction", "like", "love" -> "تفاعل مع منشورك"
            "comment" -> "علّق على منشورك"
            "reply" -> "رد على تعليقك"
            "follow" -> "بدأ يتابعك"
            "friend_request" -> "بعتلك طلب صداقة"
            "friend_accept", "friend_accepted" -> "قبل طلب الصداقة"
            "follow_request" -> "عايز يتابعك"
            "follow_accept" -> "وافق على طلب المتابعة"
            "message", "dm" -> "بعتلك رسالة"
            "mention", "tag" -> "ذكرك في منشور"
            "story" -> "شاهد قصتك"
            "council" -> "مجلس جديد"
            "live" -> "بدأ بث مباشر"
            "thank", "thank_card" -> "بعتلك بطاقة شكر"
            "share" -> "شارك منشورك"
            "remix_request" -> "طلب ريميكس على فيديوك"
            "remix_auto" -> "عمل ريميكس لفيديوك"
            "remix_approved" -> "وافق على طلب الريميكس"
            "remix_declined" -> "رفض طلب الريميكس"
            "system" -> "إشعار من ونس"
            "morning" -> "ونسة الصباح"
            "call" -> "كلّمك"
            else -> "إشعار من ونس"
        }
        val extra = payload?.optString("title").orEmpty().takeUnless { it.isEmpty() || it == "null" }
        return when {
            kind.lowercase() in setOf("comment", "reply", "mention", "tag") && !payloadText.isNullOrBlank() ->
                base + ": «" + payloadText + "»"
            kind.equals("live", true) && extra != null -> base + ": «" + extra + "»"
            !payloadText.isNullOrBlank() && kind.lowercase() in setOf("moderation", "morning", "founding_verify") -> payloadText
            else -> base
        }
    }

    /** إشعارات المستخدم من جدول notifications (RLS بتمنع غير صاحبه). */
    fun notifications(limit: Int = 50): List<AppNotification> {
        val token = prefs.getString(KEY_TOKEN, null) ?: run { netLog("notifications", "no session token"); return emptyList() }
        val uid = prefs.getString(KEY_USER, null) ?: run { netLog("notifications", "no uid in session"); return emptyList() }
        return try {
            val request = Request.Builder()
                .url(
                    "${WanasConfig.SUPABASE_URL}/rest/v1/notifications" +
                        "?select=id,actor_id,kind,payload,read_at,created_at" +
                        "&recipient_id=eq.$uid&hidden_at=is.null&order=created_at.desc&limit=$limit",
                )
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .build()
            http.newCall(request).execute().use { r ->
                val body = r.body?.string().orEmpty()
                if (!r.isSuccessful) {
                    netLog("notifications", "http ${r.code} ${body.take(160)}")
                    return emptyList()
                }
                val arr = JSONArray(body)
                // أسماء الفاعلين: من payload لو موجود، وإلا من profiles بـactor_id
                val actorIds = HashSet<String>()
                for (i in 0 until arr.length()) {
                    val a = arr.getJSONObject(i).optString("actor_id")
                    if (a.isNotEmpty() && a != "null") actorIds.add(a)
                }
                val actorNames = profileNamesById(actorIds.toList())
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    val payload = o.optJSONObject("payload")
                    val kind = o.optString("kind")
                    val payloadText = payload?.optString("text").orEmpty()
                        .takeUnless { it.isEmpty() || it == "null" }
                    AppNotification(
                        id = o.optString("id"),
                        kind = kind,
                        text = notificationText(kind, payloadText, payload),
                        actorName = payload?.optString("actor")
                            .takeUnless { it.isNullOrEmpty() || it == "null" }
                            ?: actorNames[o.optString("actor_id")],
                        createdAt = o.optString("created_at"),
                        read = o.optString("read_at").let { it.isNotEmpty() && it != "null" },
                    )
                }
            }
        } catch (e: Exception) {
            netLog("notifications", "threw ${e.message}")
            emptyList()
        }
    }

    /** عدد الإشعارات اللي لسه ما اتقريتش — للعدّاد على الجرس. */
    fun unreadNotifications(): Int {
        val token = prefs.getString(KEY_TOKEN, null) ?: run { netLog("unreadNotifications", "no session token"); return 0 }
        val uid = prefs.getString(KEY_USER, null) ?: run { netLog("unreadNotifications", "no uid in session"); return 0 }
        return try {
            val request = Request.Builder()
                .url(
                    "${WanasConfig.SUPABASE_URL}/rest/v1/notifications" +
                        "?select=id&recipient_id=eq.$uid&read_at=is.null&hidden_at=is.null",
                )
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Prefer", "count=exact")
                .addHeader("Range", "0-0")
                .build()
            http.newCall(request).execute().use { r ->
                val range = r.header("Content-Range") ?: return 0
                range.substringAfter('/').trim().toIntOrNull() ?: 0
            }
        } catch (e: Exception) {
            netLog("unreadNotifications", "threw ${e.message}")
            0
        }
    }

    fun markNotificationsRead(): Boolean {
        val token = prefs.getString(KEY_TOKEN, null) ?: run { netLog("markNotificationsRead", "no session token"); return false }
        val uid = prefs.getString(KEY_USER, null) ?: run { netLog("markNotificationsRead", "no uid in session"); return false }
        return try {
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/rest/v1/notifications?recipient_id=eq.$uid&read_at=is.null")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=minimal")
                .patch(JSONObject().put("read_at", java.time.Instant.now().toString()).toString().toRequestBody(JSON))
                .build()
            http.newCall(request).execute().use { r ->
                if (!r.isSuccessful) netLog("markNotificationsRead", "http ${r.code}")
                android.util.Log.i("WanasNotifs", "mark read ok=${r.isSuccessful}")
                r.isSuccessful
            }
        } catch (e: Exception) {
            netLog("markNotificationsRead", "threw ${e.message}")
            false
        }
    }

    /** «مين يقدر يبعتلك ونسة» — نفس إعداد السيرفر (message_settings). */
    fun messageSettings(): String? {
        val token = prefs.getString(KEY_TOKEN, null) ?: run { netLog("messageSettings", "no session token"); return null }
        return try {
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/rest/v1/rpc/get_message_settings")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .post("{}".toRequestBody(JSON))
                .build()
            http.newCall(request).execute().use { r ->
                val body = r.body?.string().orEmpty()
                if (!r.isSuccessful) {
                    netLog("messageSettings", "http ${r.code} ${body.take(160)}")
                    return null
                }
                JSONObject(body).optString("who_can_message").ifEmpty { "everyone" }
            }
        } catch (e: Exception) {
            netLog("messageSettings", "threw ${e.message}")
            null
        }
    }

    fun setMessageSettings(who: String): Boolean {
        val token = prefs.getString(KEY_TOKEN, null) ?: run { netLog("setMessageSettings", "no session token"); return false }
        return try {
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/rest/v1/rpc/set_message_settings")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .post(JSONObject().put("p_who", who).toString().toRequestBody(JSON))
                .build()
            http.newCall(request).execute().use { r ->
                val body = r.body?.string().orEmpty()
                if (!r.isSuccessful) netLog("setMessageSettings", "http ${r.code} ${body.take(160)}")
                android.util.Log.i("WanasDmSettings", "set who=$who ok=${r.isSuccessful}")
                r.isSuccessful
            }
        } catch (e: Exception) {
            netLog("setMessageSettings", "threw ${e.message}")
            false
        }
    }

    /** آخر سبب فشل لإرسال رسالة — عشان الواجهة تقول السبب بدل ما تسكت. */
    @Volatile
    var lastSendError: String? = null
        private set

    /** تثبيت/فك تثبيت رسالة في المحادثة (عمود pinned + pinned_at على direct_messages). */
    fun setPinned(messageId: String, pinned: Boolean): Boolean {
        val token = prefs.getString(KEY_TOKEN, null) ?: run { netLog("setPinned", "no session token"); return false }
        return try {
            val payload = JSONObject()
                .put("pinned", pinned)
                .put("pinned_at", if (pinned) java.time.Instant.now().toString() else JSONObject.NULL)
                .toString()
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/rest/v1/direct_messages?id=eq.$messageId")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=minimal")
                .patch(payload.toRequestBody(JSON))
                .build()
            http.newCall(request).execute().use { r ->
                if (!r.isSuccessful) netLog("setPinned", "http ${r.code} ${r.body?.string()?.take(160)}")
                r.isSuccessful
            }
        } catch (e: Exception) {
            netLog("setPinned", "threw ${e.message}")
            false
        }
    }

    /** الرسايل المميزة للمستخدم (جدول starred_messages — تمييز شخصي مش بيبان للطرف التاني). */
    fun starredIds(): Set<String> {
        val token = prefs.getString(KEY_TOKEN, null) ?: run { netLog("starredIds", "no session token"); return emptySet() }
        val uid = prefs.getString(KEY_USER, null) ?: run { netLog("starredIds", "no uid in session"); return emptySet() }
        return try {
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/rest/v1/starred_messages?select=message_id&user_id=eq.$uid")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .build()
            http.newCall(request).execute().use { r ->
                val body = r.body?.string().orEmpty()
                if (!r.isSuccessful) {
                    netLog("starredIds", "http ${r.code} ${body.take(160)}")
                    return emptySet()
                }
                val arr = JSONArray(body)
                (0 until arr.length()).map { arr.getJSONObject(it).optString("message_id") }.toSet()
            }
        } catch (e: Exception) {
            netLog("starredIds", "threw ${e.message}")
            emptySet()
        }
    }

    fun setStar(messageId: String, on: Boolean): Boolean {
        val token = prefs.getString(KEY_TOKEN, null) ?: run { netLog("setStar", "no session token"); return false }
        val uid = prefs.getString(KEY_USER, null) ?: run { netLog("setStar", "no uid in session"); return false }
        return try {
            val url = if (on) {
                "${WanasConfig.SUPABASE_URL}/rest/v1/starred_messages"
            } else {
                "${WanasConfig.SUPABASE_URL}/rest/v1/starred_messages?user_id=eq.$uid&message_id=eq.$messageId"
            }
            val builder = Request.Builder()
                .url(url)
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=minimal")
            val request = if (on) {
                builder.post(JSONObject().put("user_id", uid).put("message_id", messageId).toString().toRequestBody(JSON))
                    .build()
            } else {
                builder.delete().build()
            }
            http.newCall(request).execute().use { r ->
                if (!r.isSuccessful) netLog("setStar", "http ${r.code} ${r.body?.string()?.take(160)}")
                r.isSuccessful
            }
        } catch (e: Exception) {
            netLog("setStar", "threw ${e.message}")
            false
        }
    }

    /** تحويل رسالة لمحادثة تانية: نفس نص التطبيق الحالي «↪ » + الميديا لو موجودة. */
    fun forwardMessage(m: ChatMessage, recipientId: String): Boolean {
        val mark = "\u21AA "
        val raw = m.body.removePrefix(mark)
        val body = mark + raw.ifBlank { "رسالة محوّلة" }
        return sendMessage(recipientId, body, null, m.mediaType, m.mediaUrl)
    }

    /** توليد صورة: دالة ai-image (سلسلة مزوّدات مجانية على السيرفر). بترجّع (mime, base64). */
    fun aiImage(prompt: String): Pair<String, String>? {
        val token = prefs.getString(KEY_TOKEN, null) ?: run { netLog("aiImage", "no session token"); return null }
        return try {
            val payload = JSONObject().put("prompt", prompt).put("size", "1024x1024").toString()
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/functions/v1/ai-image")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody(JSON))
                .build()
            http.newCall(request).execute().use { r ->
                val body = r.body?.string().orEmpty()
                if (!r.isSuccessful) {
                    netLog("aiImage", "http ${r.code} ${body.take(200)}")
                    return null
                }
                val o = JSONObject(body)
                val b64 = o.optString("image_base64")
                val mime = o.optString("mime").ifEmpty { "image/jpeg" }
                android.util.Log.i("WanasAi", "image ok=${o.optBoolean("ok")} bytes=${b64.length} mime=$mime")
                if (b64.isEmpty()) null else mime to b64
            }
        } catch (e: Exception) {
            netLog("aiImage", "threw ${e.message}")
            null
        }
    }

    /** مساعد ونس: نفس دالة السيرفر اللي التطبيق الحالي بيستخدمها (ai-chat). */
    fun aiChat(messages: List<Pair<String, String>>): String? {
        val token = prefs.getString(KEY_TOKEN, null) ?: run { netLog("aiChat", "no session token"); return null }
        return try {
            val arr = JSONArray()
            messages.forEach { (role, content) ->
                arr.put(JSONObject().put("role", role).put("content", content))
            }
            val payload = JSONObject().put("messages", arr).put("mode", "chat").toString()
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/functions/v1/ai-chat")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody(JSON))
                .build()
            http.newCall(request).execute().use { r ->
                val body = r.body?.string().orEmpty()
                if (!r.isSuccessful) {
                    netLog("aiChat", "http ${r.code} ${body.take(200)}")
                    return null
                }
                val reply = JSONObject(body).optString("reply").trim()
                android.util.Log.i("WanasAi", "reply=${reply.take(80)} len=${reply.length}")
                reply.ifEmpty { null }
            }
        } catch (e: Exception) {
            netLog("aiChat", "threw ${e.message}")
            null
        }
    }

    /**
     * تفريغ رسالة صوتية: نفس دالة السيرفر اللي التطبيق الحالي بيستخدمها (ai-stt2، وبعدها transcribe).
     * التفريغ بأمر المستخدم بس — مفيش تفريغ تلقائي.
     */
    fun transcribe(mediaPath: String): String? {
        val token = prefs.getString(KEY_TOKEN, null) ?: run { netLog("transcribe", "no session token"); return null }
        for (fn in listOf("ai-stt2", "transcribe")) {
            try {
                val request = Request.Builder()
                    .url("${WanasConfig.SUPABASE_URL}/functions/v1/$fn")
                    .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                    .addHeader("Authorization", "Bearer $token")
                    .addHeader("Content-Type", "application/json")
                    .post(JSONObject().put("path", mediaPath).toString().toRequestBody(JSON))
                    .build()
                http.newCall(request).execute().use { r ->
                    val body = r.body?.string().orEmpty()
                    if (!r.isSuccessful) {
                        netLog("transcribe", "$fn http ${r.code} ${body.take(160)}")
                    } else {
                        val text = JSONObject(body).optString("text", "").trim()
                        if (text.isNotEmpty() && text != "null") return text
                        netLog("transcribe", "$fn empty text")
                    }
                }
            } catch (e: Exception) {
                netLog("transcribe", "$fn threw ${e.message}")
            }
        }
        return null
    }

    fun signedMedia(paths: List<String>): Map<String, String> {
        if (!prefs.contains(KEY_TOKEN)) netLog("signedMedia", "no token in session")
        val token = prefs.getString(KEY_TOKEN, null) ?: return emptyMap()
        val dm = paths.filter { it.startsWith("dm-media/") }
        val rest = paths.filter { !it.startsWith("dm-media/") }
        val out = LinkedHashMap<String, String>()
        if (rest.isNotEmpty()) out.putAll(signMedia(token, rest))
        // اللي اتنقل لـB2 بيرجع تحويل من نفس الدالة بدل توقيع Supabase
        val moved = b2Refs(dm)
        moved.forEach { (path, ref) ->
            out[path] = "${WanasConfig.SUPABASE_URL}/functions/v1/media-sign?r=" +
                java.net.URLEncoder.encode(ref, "UTF-8").replace("%2F", "/")
        }
        // الأول: نجرب توقيع الـdm-media **بدفعات** عبر media-sign (نداء واحد لكل دفعة).
        // لو الدالة مش بتعرف توقّع الـbucket ده، بنرجع لنداء لكل صورة — نفس السلوك القديم بالظبط.
        val dmPending = dm.filter { !moved.containsKey(it) }
        if (dmPending.isNotEmpty()) {
            val batched = try {
                signMedia(token, dmPending)
            } catch (e: Exception) {
                emptyMap()
            }
            batched.forEach { (path, url) -> out[path] = url }
            val got = dmPending.count { out.containsKey(it) }
            android.util.Log.i(
                "WanasMedia",
                "dm_batch want=" + dmPending.size + " got=" + got + " calls=" + signCalls,
            )
        }
        // dm-media بيتوقّع كائن واحد لكل نداء (مفيش API جماعي عند السيرفر)، فبنمشي
        // **٦ نداءات متوازية كحد أقصى** بدل واحد ورا التاني — ٤٠ صورة كانت ١٦.٦ ثانية.
        val pending = dmPending.filter { !out.containsKey(it) }
        if (pending.isNotEmpty()) {
            signInFlight.set(0)
            signMaxInFlight = 0
            val pool = java.util.concurrent.Executors.newFixedThreadPool(SIGN_CONCURRENCY)
            try {
                val tasks = pending.map { ref ->
                    pool.submit<Pair<String, String?>> { signDmOne(token, ref) }
                }
                tasks.forEach { task ->
                    val (ref, url) = task.get(30, java.util.concurrent.TimeUnit.SECONDS)
                    if (url != null) out[ref] = url
                }
            } catch (e: Exception) {
                netLog("signedMedia", "dm pool ${e.message}")
            } finally {
                pool.shutdown()
            }
            android.util.Log.i(
                "WanasMedia",
                "dm_sign want=" + pending.size + " got=" +
                    pending.count { out.containsKey(it) } + " calls=" + signCalls +
                    " max_in_flight=" + signMaxInFlight + " errors=" + signErrors,
            )
        }
        return out
    }

    /** أقصى عدد نداءات توقيع شغالة في نفس اللحظة — السيرفر بيرفض لما تزيد. */
    private val SIGN_CONCURRENCY = 6
    private val signInFlight = java.util.concurrent.atomic.AtomicInteger(0)
    @Volatile private var signMaxInFlight: Int = 0
    @Volatile private var signErrors: Int = 0

    /** توقيع كائن dm-media واحد. بيرجّع (المسار، الرابط) والرابط null لو فشل. */
    private fun signDmOne(token: String, ref: String): Pair<String, String?> {
        val path = ref.removePrefix("dm-media/")
        val live = signInFlight.incrementAndGet()
        synchronized(this) { if (live > signMaxInFlight) signMaxInFlight = live }
        try {
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/storage/v1/object/sign/dm-media/$path")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .post(JSONObject().put("expiresIn", 21600).toString().toRequestBody(JSON))
                .build()
            signCalls++
            http.newCall(request).execute().use { r ->
                val body = r.body?.string().orEmpty()
                if (!r.isSuccessful) {
                    signErrors++
                    android.util.Log.i("WanasMedia", "dm_sign_err code=${r.code} path=$path")
                    return ref to null
                }
                val signed = JSONObject(body).optString("signedURL")
                if (signed.isEmpty()) return ref to null
                // الرد بيرجّع "/object/sign/..." — الرابط الكامل بيبدأ بـ/storage/v1
                val url = when {
                    signed.startsWith("http") -> signed
                    signed.startsWith("/storage/v1") -> WanasConfig.SUPABASE_URL + signed
                    else -> WanasConfig.SUPABASE_URL + "/storage/v1" + signed
                }
                return ref to url
            }
        } catch (e: Exception) {
            signErrors++
            android.util.Log.i("WanasMedia", "dm_sign_err threw=${e.message}")
            return ref to null
        } finally {
            signInFlight.decrementAndGet()
        }
    }

    /** توقيع مسارات الميديا في نداء واحد عبر دالة media-sign (نفس اللي التطبيق الحالي بيعمله). */
    /**
     * توقيع الميديا. مفيش حد أقصى بيقصّ المسارات في صمت: اللي أكتر من ٦٠ بيتقسّم دفعات
     * كل واحدة نداء واحد، والنتايج بتتجمع. أي مسار داخل لازم يرجع بـURL أو يبان في اللوج.
     */
    fun signMedia(token: String, paths: List<String>): Map<String, String> {
        val want = paths.filter { it.isNotBlank() && !it.startsWith("http") }.distinct()
        if (want.isEmpty()) return paths.filter { it.startsWith("http") }.associateWith { it }
        if (want.size > 60) {
            val out = LinkedHashMap<String, String>()
            want.chunked(60).forEach { chunk -> out.putAll(signMedia(token, chunk)) }
            val missing = want.filter { !out.containsKey(it) }
            if (missing.isNotEmpty()) netLog("signMedia", "missing ${missing.size} of ${want.size}")
            return out
        }
        // المسارات اللي اتنقلت لـB2 بترجع من media_map كتحويل من نفس الدالة — الباقي بيتوقّع من Supabase.
        val onB2 = b2Refs(want)
        val rest = want.filter { !onB2.containsKey(it) }
        val out = LinkedHashMap<String, String>()
        onB2.forEach { (path, ref) ->
            out[path] = "${WanasConfig.SUPABASE_URL}/functions/v1/media-sign?r=" +
                java.net.URLEncoder.encode(ref, "UTF-8").replace("%2F", "/")
        }
        if (out.isNotEmpty()) android.util.Log.i("WanasMedia", "sign b2=${onB2.size} supabase=${rest.size}")
        if (rest.isEmpty()) return out
        return try {
            val payload = JSONObject()
                .put("action", "sign")
                .put("paths", JSONArray(rest))
                .put("ttl", 21600)
                .toString()
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/functions/v1/media-sign")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody(JSON))
                .build()
            signCalls++
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                netLog("signMedia", "http ${response.code}")
                if (!response.isSuccessful) return out
                val urls = JSONObject(body).optJSONObject("urls") ?: return out
                urls.keys().asSequence().forEach { k -> out[k] = urls.optString(k) }
                out
            }
        } catch (e: Exception) {
            netLog("signMedia", "threw ${e.message}")
            out
        }
    }

    /** المسارات اللي اتنقلت لـB2 — من جدول media_map. أي فشل بيرجّع خريطة فاضية والتوقيع بيكمل من Supabase. */
    private fun b2Refs(paths: List<String>): Map<String, String> {
        if (paths.isEmpty()) return emptyMap()
        val list = paths.joinToString(",") {
            java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20")
        }
        signCalls++
        val body = authedGet("/rest/v1/media_map?select=old_path,b2_ref&old_path=in.($list)") ?: return emptyMap()
        return try {
            val arr = JSONArray(body)
            val out = LinkedHashMap<String, String>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val p = o.optString("old_path")
                val r = o.optString("b2_ref")
                if (p.isNotEmpty() && r.startsWith("b2/")) out[p] = r
            }
            android.util.Log.i("WanasMedia", "b2Refs want=${paths.size} found=${out.size}")
            out
        } catch (e: Exception) {
            netLog("b2Refs", "parse ${e.message}")
            emptyMap()
        }
    }


    /** عدّاد نداءات التوقيع الفعلية — الاختبار بيقيس عليه «كام نداء» مش «كام صورة». */
    @Volatile
    var signCalls: Int = 0
        private set

    fun resetSignCalls() {
        signCalls = 0
        signErrors = 0
        signMaxInFlight = 0
    }

    val userId: String? get() = prefs.getString(KEY_USER, null)

    /** التوكن الحالي — للتخويل في Realtime. */
    val accessToken: String get() = prefs.getString(KEY_TOKEN, "") ?: ""

    /** تفاعلات البوستات — القراءة من post_reactions نفسها (نفس المصدر اللي بنكتب فيه). */
    fun reactions(postIds: List<String>): List<ReactionRow> {
        if (!prefs.contains(KEY_TOKEN)) netLog("reactions", "no token in session")
        val token = prefs.getString(KEY_TOKEN, null) ?: return emptyList()
        if (postIds.isEmpty()) return emptyList()
        val ids = postIds.joinToString(",")
        val request = Request.Builder()
            .url("${WanasConfig.SUPABASE_URL}/rest/v1/post_reactions?select=post_id,user_id,reaction&post_id=in.($ids)&limit=2000")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        return try {
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                netLog("reactions", "http ${response.code}")
                if (!response.isSuccessful) return emptyList()
                val array = JSONArray(body)
                (0 until array.length()).mapNotNull { i ->
                    val o = array.optJSONObject(i) ?: return@mapNotNull null
                    ReactionRow(
                        postId = o.optString("post_id"),
                        userId = o.optString("user_id"),
                        reaction = o.optString("reaction"),
                    )
                }
            }
        } catch (e: Exception) {
            netLog("reactions", "threw ${e.message}")
            emptyList()
        }
    }

    /** مين تفاعل: صفوف post_reactions + بيانات صاحبها من profiles. */
    fun reactors(postIds: List<String>): List<Reactor> {
        val rows = reactions(postIds)
        if (rows.isEmpty()) return emptyList()
        if (!prefs.contains(KEY_TOKEN)) netLog("reactors", "no token in session")
        val token = prefs.getString(KEY_TOKEN, null) ?: return emptyList()
        val ids = rows.map { it.userId }.distinct().joinToString(",")
        val people = mutableMapOf<String, Triple<String, String, String?>>()
        try {
            val request = Request.Builder()
                .url("${WanasConfig.SUPABASE_URL}/rest/v1/profiles?select=id,display_name,username,avatar_url&id=in.($ids)")
                .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val array = JSONArray(body)
                    for (i in 0 until array.length()) {
                        val o = array.optJSONObject(i) ?: continue
                        val avatar = o.optString("avatar_url").ifEmpty { null }
                        people[o.optString("id")] = Triple(
                            o.optString("display_name"),
                            o.optString("username"),
                            avatar,
                        )
                    }
                }
            }
        } catch (e: Exception) {
            // الأسماء مش شرط — لو فشلت بنعرض التفاعل من غير اسم
        }
        val signed = people.values.mapNotNull { it.third }.let { signMedia(token, it) }
        return rows.map { r ->
            val p = people[r.userId]
            Reactor(
                postId = r.postId,
                reaction = r.reaction,
                name = p?.first?.ifEmpty { null } ?: p?.second.orEmpty().ifEmpty { "مستخدم" },
                username = p?.second.orEmpty(),
                avatarUrl = p?.third?.let { signed[it] },
                userId = r.userId,
            )
        }
    }

    /** تفاعل: upsert على (post_id,user_id) — أو حذف لو نفس التفاعل. */
    fun setReaction(postId: String, reaction: String?, previous: String?): Boolean {
        if (!prefs.contains(KEY_TOKEN)) netLog("setReaction", "no token in session")
        val token = prefs.getString(KEY_TOKEN, null) ?: return false
        if (!prefs.contains(KEY_USER)) netLog("setReaction", "no uid in session")
        val uid = prefs.getString(KEY_USER, null) ?: return false
        return try {
            val request = if (reaction == null) {
                Request.Builder()
                    .url("${WanasConfig.SUPABASE_URL}/rest/v1/post_reactions?post_id=eq.$postId&user_id=eq.$uid")
                    .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                    .addHeader("Authorization", "Bearer $token")
                    .delete()
                    .build()
            } else {
                val payload = JSONArray()
                    .put(JSONObject().put("post_id", postId).put("user_id", uid).put("reaction", reaction))
                    .toString()
                Request.Builder()
                    .url("${WanasConfig.SUPABASE_URL}/rest/v1/post_reactions?on_conflict=post_id,user_id")
                    .addHeader("apikey", WanasConfig.SUPABASE_ANON)
                    .addHeader("Authorization", "Bearer $token")
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
                    .post(payload.toRequestBody(JSON))
                    .build()
            }
            http.newCall(request).execute().use { response ->
                response.isSuccessful
            }
        } catch (e: Exception) {
            netLog("setReaction", "threw ${e.message}")
            false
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

    // ===== الشّلة (Squads) — نفس جداول ودوال التطبيق القديم =====

    /** التوكن بيخلص بعد ساعة — بنجدده بالـrefresh token ونعيد المحاولة مرة واحدة. */
    private fun refreshSession(): Boolean {
        val rt = prefs.getString(KEY_REFRESH, null) ?: return false
        val payload = JSONObject().put("refresh_token", rt).toString()
        val request = Request.Builder()
            .url("${WanasConfig.SUPABASE_URL}/auth/v1/token?grant_type=refresh_token")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Content-Type", "application/json")
            .post(payload.toRequestBody(JSON))
            .build()
        return try {
            http.newCall(request).execute().use { r ->
                val body = r.body?.string().orEmpty()
                if (!r.isSuccessful) {
                    netLog("refresh", "http ${r.code} ${body.take(140)}")
                    false
                } else {
                    val j = JSONObject(body)
                    val t = j.optString("access_token")
                    if (t.isEmpty()) {
                        false
                    } else {
                        prefs.edit()
                            .putString(KEY_TOKEN, t)
                            .putString(KEY_REFRESH, j.optString("refresh_token", rt))
                            .apply()
                        android.util.Log.i("WanasAuth", "token refreshed")
                        true
                    }
                }
            }
        } catch (e: Exception) {
            netLog("refresh", "threw ${e.message}")
            false
        }
    }

    private fun authedGet(path: String): String? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        val request = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + path)
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()
        return try {
            http.newCall(request).execute().use { r ->
                val body = r.body?.string().orEmpty()
                if (r.code == 401 && refreshSession()) {
                    return authedGet(path)
                }
                if (!r.isSuccessful) {
                    netLog("GET $path", "http ${r.code} ${body.take(160)}")
                    null
                } else body
            }
        } catch (e: Exception) {
            netLog("GET $path", "threw ${e.message}")
            null
        }
    }

    private fun authedSend(method: String, path: String, body: String?, prefer: String? = null): Pair<Int, String> {
        val token = prefs.getString(KEY_TOKEN, null) ?: return 401 to "no session"
        val b = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + path)
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
        if (prefer != null) b.addHeader("Prefer", prefer)
        when (method) {
            "POST" -> b.post((body ?: "{}").toRequestBody(JSON))
            "PATCH" -> b.patch((body ?: "{}").toRequestBody(JSON))
            "DELETE" -> b.delete()
            else -> b.get()
        }
        return try {
            http.newCall(b.build()).execute().use { r ->
                val text = r.body?.string().orEmpty()
                if (r.code == 401 && refreshSession()) {
                    return authedSend(method, path, body, prefer)
                }
                r.code to text
            }
        } catch (e: Exception) {
            netLog("$method $path", "threw ${e.message}")
            0 to ""
        }
    }

    /** شللي أنا عضو فيها. */
    fun mySquads(): List<Squad> {
        val uid = prefs.getString(KEY_USER, null) ?: return emptyList()
        val members = authedGet("/rest/v1/squad_members?select=squad_id,role&user_id=eq.$uid") ?: return emptyList()
        val roles = HashMap<String, String>()
        try {
            val arr = JSONArray(members)
            for (i in 0 until arr.length()) {
                val row = arr.getJSONObject(i)
                roles[row.optString("squad_id")] = row.optString("role")
            }
        } catch (e: Exception) {
            netLog("mySquads", "parse ${e.message}")
            return emptyList()
        }
        if (roles.isEmpty()) return emptyList()
        val ids = roles.keys.joinToString(",")
        val body = authedGet("/rest/v1/squads?select=id,name,emoji,theme,max_members,invite_code&id=in.($ids)") ?: return emptyList()
        val out = ArrayList<Squad>()
        try {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id")
                out += Squad(
                    id = id,
                    name = o.optString("name"),
                    emoji = o.optString("emoji").ifEmpty { "🤝" },
                    theme = o.optString("theme").ifEmpty { "masri" },
                    maxMembers = o.optInt("max_members", 15),
                    inviteCode = o.optString("invite_code"),
                    myRole = roles[id],
                )
            }
        } catch (e: Exception) {
            netLog("mySquads", "parse2 ${e.message}")
        }
        android.util.Log.i("WanasSquad", "my count=${out.size}")
        return out
    }

    fun squad(id: String): Squad? {
        val body = authedGet("/rest/v1/squads?select=id,name,emoji,theme,max_members,invite_code&id=eq.$id&limit=1") ?: return null
        return try {
            val arr = JSONArray(body)
            if (arr.length() == 0) null else {
                val o = arr.getJSONObject(0)
                Squad(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    emoji = o.optString("emoji").ifEmpty { "🤝" },
                    theme = o.optString("theme").ifEmpty { "masri" },
                    maxMembers = o.optInt("max_members", 15),
                    inviteCode = o.optString("invite_code"),
                )
            }
        } catch (e: Exception) {
            netLog("squad", "parse ${e.message}")
            null
        }
    }

    fun squadMembers(id: String): List<SquadMember> {
        val body = authedGet(
            "/rest/v1/squad_members?select=user_id,role,profiles:user_id(display_name,username)&squad_id=eq.$id"
        ) ?: return emptyList()
        val out = ArrayList<SquadMember>()
        try {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val p = o.optJSONObject("profiles")
                out += SquadMember(
                    userId = o.optString("user_id"),
                    name = p?.optString("display_name")?.takeIf { it.isNotEmpty() && it != "null" },
                    username = p?.optString("username")?.takeIf { it.isNotEmpty() && it != "null" },
                    role = o.optString("role").ifEmpty { "member" },
                )
            }
        } catch (e: Exception) {
            netLog("squadMembers", "parse ${e.message}")
        }
        android.util.Log.i("WanasSquad", "members squad=$id count=${out.size}")
        return out
    }

    /** إنشاء شلّة — دالة السيرفر create_squad. */
    fun createSquad(name: String, emoji: String, theme: String, max: Int): String? {
        val payload = JSONObject()
            .put("p_name", name)
            .put("p_emoji", emoji)
            .put("p_theme", theme)
            .put("p_max", max)
            .toString()
        val (code, body) = authedSend("POST", "/rest/v1/rpc/create_squad", payload)
        val ok = code in 200..299
        android.util.Log.i("WanasSquad", "create ok=$ok code=$code body=${body.take(120)}")
        if (!ok) return null
        return body.trim().trim('"').ifEmpty { null }
    }

    /** الانضمام بكود — دالة السيرفر join_squad_by_code. */
    fun joinSquad(code: String): Pair<Boolean, String> {
        val payload = JSONObject().put("p_code", code).toString()
        val (status, body) = authedSend("POST", "/rest/v1/rpc/join_squad_by_code", payload)
        val ok = status in 200..299
        android.util.Log.i("WanasSquad", "join ok=$ok code=$status body=${body.take(120)}")
        val msg = when {
            ok -> "اتضفت للشلّة"
            body.contains("SQUAD_NOT_FOUND") -> "مفيش شلّة بالكود ده"
            body.contains("SQUAD_FULL") -> "الشلّة وصلت للحد الأقصى"
            else -> "الانضمام فشل"
        }
        return ok to msg
    }

    /**
     * دعوة ناس لشلّة — نفس `inviteToSquad` في RN: صفوف في `squad_invites`
     * (squad_id · inviter_id · invitee_id · status=pending) بـupsert على (squad_id, invitee_id).
     */
    fun inviteToSquad(squadId: String, invitees: List<String>): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return false
        if (squadId.isEmpty() || invitees.isEmpty()) return false
        val payload = squadInviteRows(squadId, uid, invitees).toString()
        val (code, body) = authedSend(
            "POST",
            "/rest/v1/squad_invites?on_conflict=squad_id,invitee_id",
            payload,
            "resolution=merge-duplicates,return=minimal",
        )
        android.util.Log.i("WanasSquad", "invite ok=" + (code in 200..299) + " code=" + code + " " + body.take(100))
        return code in 200..299
    }

    fun squadInvites(): List<SquadInvite> {
        val uid = prefs.getString(KEY_USER, null) ?: return emptyList()
        val body = authedGet(
            "/rest/v1/squad_invites?select=id,squad_id,squads:squad_id(name,emoji)&invitee_id=eq.$uid&status=eq.pending"
        ) ?: return emptyList()
        val out = ArrayList<SquadInvite>()
        try {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val sq = o.optJSONObject("squads")
                out += SquadInvite(
                    id = o.optString("id"),
                    squadId = o.optString("squad_id"),
                    name = sq?.optString("name").orEmpty(),
                    emoji = sq?.optString("emoji").orEmpty().ifEmpty { "🤝" },
                )
            }
        } catch (e: Exception) {
            netLog("squadInvites", "parse ${e.message}")
        }
        android.util.Log.i("WanasSquad", "invites count=${out.size}")
        return out
    }

    fun respondInvite(invite: SquadInvite, accept: Boolean): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val (code, _) = authedSend(
            "PATCH",
            "/rest/v1/squad_invites?id=eq.${invite.id}",
            JSONObject().put("status", if (accept) "accepted" else "declined").toString(),
            "return=minimal",
        )
        if (code !in 200..299) return false
        if (!accept) return true
        val (jc, _) = authedSend(
            "POST",
            "/rest/v1/squad_members",
            JSONObject().put("squad_id", invite.squadId).put("user_id", uid).put("role", "member").toString(),
            "resolution=merge-duplicates,return=minimal",
        )
        android.util.Log.i("WanasSquad", "invite accept=$accept join=$jc")
        return jc in 200..299
    }

    fun leaveSquad(squadId: String): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val (code, body) = authedSend("DELETE", "/rest/v1/squad_members?squad_id=eq.$squadId&user_id=eq.$uid", null, "return=minimal")
        val ok = code in 200..299
        android.util.Log.i("WanasSquad", "leave ok=$ok code=$code body=${body.take(100)}")
        return ok
    }

    // ===== صفحات ونس (Pages) — جدول pages نفسه =====

    fun myPages(): List<PageRow> {
        val uid = prefs.getString(KEY_USER, null) ?: return emptyList()
        val body = authedGet(
            "/rest/v1/pages?select=id,name,handle,category,about,is_verified,avatar_url,cover_url,created_at&owner_id=eq.$uid&order=created_at.desc"
        ) ?: return emptyList()
        val out = ArrayList<PageRow>()
        try {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += PageRow(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    handle = o.optString("handle"),
                    category = o.optString("category").takeIf { it.isNotEmpty() && it != "null" },
                    about = o.optString("about").takeIf { it.isNotEmpty() && it != "null" },
                    verified = o.optBoolean("is_verified", false),
                    avatarUrl = o.optString("avatar_url").takeIf { it.isNotEmpty() && it != "null" },
                    coverUrl = o.optString("cover_url").takeIf { it.isNotEmpty() && it != "null" },
                    createdAt = o.optString("created_at").takeIf { it.isNotEmpty() && it != "null" },
                )
            }
        } catch (e: Exception) {
            netLog("myPages", "parse ${e.message}")
        }
        android.util.Log.i("WanasPage", "my count=${out.size}")
        return out
    }

    /** صفحات المستخدمين التانيين — عشان أي حد يقدر يفتح صفحة غيره ويتابعها. */
    fun otherPages(): List<PageRow> {
        val uid = prefs.getString(KEY_USER, null)
        val filter = if (uid.isNullOrBlank()) "" else "&owner_id=neq.$uid"
        val body = authedGet(
            "/rest/v1/pages?select=id,name,handle,category,about,is_verified,avatar_url,cover_url,created_at" +
                filter + "&order=created_at.desc&limit=50"
        ) ?: return emptyList()
        val out = ArrayList<PageRow>()
        try {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += PageRow(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    handle = o.optString("handle"),
                    category = o.optString("category").takeIf { it.isNotEmpty() && it != "null" },
                    about = o.optString("about").takeIf { it.isNotEmpty() && it != "null" },
                    verified = o.optBoolean("is_verified", false),
                    avatarUrl = o.optString("avatar_url").takeIf { it.isNotEmpty() && it != "null" },
                    coverUrl = o.optString("cover_url").takeIf { it.isNotEmpty() && it != "null" },
                    createdAt = o.optString("created_at").takeIf { it.isNotEmpty() && it != "null" },
                )
            }
        } catch (e: Exception) {
            netLog("otherPages", "parse ${e.message}")
        }
        android.util.Log.i("WanasPage", "others count=${out.size}")
        return out
    }

    // ===== متابعين الصفحة ومنشوراتها — جداول page_followers و page_posts =====

    /** عدد متابعين الصفحة من الجدول نفسه. */
    fun pageFollowersCount(pageId: String): Int {
        val body = authedGet("/rest/v1/page_followers?select=user_id&page_id=eq.$pageId") ?: return 0
        return try {
            JSONArray(body).length()
        } catch (e: Exception) {
            netLog("pageFollowersCount", "parse ${e.message}")
            0
        }
    }

    /**
     * صديق ولا لأ — نفس استعلام RN (`friends` بالاتجاهين).
     * لو الفحص نفسه فشل بنرجّع true: مانحجبش مكالمة بسبب عطل في الشبكة.
     */
    fun isFriend(other: String): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return true
        if (other.isEmpty()) return true
        val body = authedGet(
            "/rest/v1/friends?select=user_a&or=(and(user_a.eq.$uid,user_b.eq.$other),and(user_a.eq.$other,user_b.eq.$uid))&limit=1"
        ) ?: return true
        return try {
            JSONArray(body).length() > 0
        } catch (e: Exception) {
            android.util.Log.i("WanasCalls", "isFriend parse=" + e.message)
            true
        }
    }

    /**
     * شيت «مين تفاعل»: مين من الناس دي أنا متابعه فعلًا.
     * بيرجّع set فاضي لو مفيش جلسة — الشيت بيعرض «متابعة» في الحالتين، مش بيكدب.
     */
    fun followingAmong(userIds: List<String>): Set<String> {
        val uid = prefs.getString(KEY_USER, null) ?: return emptySet()
        val ids = userIds.filter { it.isNotEmpty() }.distinct()
        if (ids.isEmpty()) return emptySet()
        val body = authedGet(
            "/rest/v1/follows?select=followed_id&follower_id=eq.$uid&followed_id=in.(${ids.joinToString(",")})"
        ) ?: return emptySet()
        return try {
            val array = JSONArray(body)
            val out = mutableSetOf<String>()
            for (i in 0 until array.length()) out.add(array.optJSONObject(i)?.optString("followed_id").orEmpty())
            out.filter { it.isNotEmpty() }.toSet()
        } catch (e: Exception) {
            android.util.Log.i("WanasReactors", "followingAmong parse=${e.message}")
            emptySet()
        }
    }

    /**
     * متابعة/إلغاء متابعة مستخدم من شيت «مين تفاعل».
     * بيرجّع "followed" أو "unfollowed" أو "requested" (حساب مقفول: الطلب بقى معلّق) أو "error".
     */
    fun toggleFollowUser(userId: String, follow: Boolean): String {
        if (userId.isEmpty()) return "error"
        val uid = prefs.getString(KEY_USER, null) ?: return "error"
        if (userId == uid) return "error"
        val result = if (follow) {
            val (code, body) = authedSend(
                "POST",
                "/rest/v1/rpc/follow_user",
                JSONObject().put("p_target", userId).toString(),
            )
            val requested = body.contains("requested")
            android.util.Log.i("WanasReactors", "follow_user target=$userId http=$code body=${body.take(80)}")
            when {
                !requested && code in 200..299 -> "followed"
                requested -> "requested"
                else -> "error"
            }
        } else {
            val (code, body) = authedSend(
                "DELETE",
                "/rest/v1/follows?follower_id=eq.$uid&followed_id=eq.$userId",
                null,
                "return=minimal",
            )
            android.util.Log.i("WanasReactors", "unfollow target=$userId http=$code body=${body.take(80)}")
            if (code in 200..299) "unfollowed" else "error"
        }
        return result
    }

    /** هل أنا متابع الصفحة دي؟ */
    fun isFollowingPage(pageId: String): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val body = authedGet(
            "/rest/v1/page_followers?select=user_id&page_id=eq.$pageId&user_id=eq.$uid&limit=1"
        ) ?: return false
        return try {
            JSONArray(body).length() > 0
        } catch (e: Exception) {
            false
        }
    }

    fun followPage(pageId: String): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val payload = JSONObject().put("page_id", pageId).put("user_id", uid).toString()
        val (code, body) = authedSend(
            "POST",
            "/rest/v1/page_followers",
            payload,
            "resolution=merge-duplicates,return=minimal",
        )
        android.util.Log.i("WanasPage", "follow page=$pageId http=$code body=${body.take(100)}")
        return code in 200..299
    }

    fun unfollowPage(pageId: String): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val (code, body) = authedSend(
            "DELETE",
            "/rest/v1/page_followers?page_id=eq.$pageId&user_id=eq.$uid",
            null,
            "return=minimal",
        )
        android.util.Log.i("WanasPage", "unfollow page=$pageId http=$code body=${body.take(100)}")
        return code in 200..299
    }

    /** منشورات الصفحة — الأحدث الأول. */
    fun pagePosts(pageId: String): List<PagePost> {
        val body = authedGet(
            "/rest/v1/page_posts?select=id,body,media_url,media_type,created_at" +
                "&page_id=eq.$pageId&deleted_at=is.null&order=created_at.desc&limit=30"
        ) ?: return emptyList()
        val out = ArrayList<PagePost>()
        try {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += PagePost(
                    id = o.optString("id"),
                    body = o.optString("body"),
                    mediaUrl = o.optString("media_url").takeIf { it.isNotEmpty() && it != "null" },
                    mediaType = o.optString("media_type").takeIf { it.isNotEmpty() && it != "null" },
                    createdAt = o.optString("created_at"),
                )
            }
        } catch (e: Exception) {
            netLog("pagePosts", "parse ${e.message}")
        }
        android.util.Log.i("WanasPage", "posts page=$pageId count=${out.size}")
        return out
    }

    /** نشر باسم الصفحة — لصاحبها بس (الـRLS بتمنع غيره). */
    fun createPagePost(pageId: String, body: String): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return false
        if (body.isBlank()) return false
        val payload = JSONObject()
            .put("page_id", pageId)
            .put("author_id", uid)
            .put("body", body.trim())
            .toString()
        val (code, resp) = authedSend("POST", "/rest/v1/page_posts", payload, "return=minimal")
        android.util.Log.i("WanasPage", "post create page=$pageId http=$code body=${resp.take(120)}")
        return code in 200..299
    }

    /** حذف صفحة من صاحبها. */
    fun deletePage(id: String): Boolean {
        val (code, body) = authedSend("DELETE", "/rest/v1/pages?id=eq.$id", null, "return=minimal")
        android.util.Log.i("WanasPage", "delete id=$id http=$code body=${body.take(120)}")
        return code in 200..299
    }

    fun page(id: String): PageRow? {
        val uid = prefs.getString(KEY_USER, null)
        val body = authedGet(
            "/rest/v1/pages?select=id,name,handle,category,about,is_verified,avatar_url,cover_url,created_at,owner_id&id=eq.$id&limit=1"
        ) ?: return null
        return try {
            val arr = JSONArray(body)
            if (arr.length() == 0) null else {
                val o = arr.getJSONObject(0)
                PageRow(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    handle = o.optString("handle"),
                    category = o.optString("category").takeIf { it.isNotEmpty() && it != "null" },
                    about = o.optString("about").takeIf { it.isNotEmpty() && it != "null" },
                    verified = o.optBoolean("is_verified", false),
                    avatarUrl = o.optString("avatar_url").takeIf { it.isNotEmpty() && it != "null" },
                    coverUrl = o.optString("cover_url").takeIf { it.isNotEmpty() && it != "null" },
                    createdAt = o.optString("created_at").takeIf { it.isNotEmpty() && it != "null" },
                    mine = o.optString("owner_id") == uid,
                )
            }
        } catch (e: Exception) {
            netLog("page", "parse ${e.message}")
            null
        }
    }

    /** إنشاء صفحة — نفس قواعد التطبيق القديم: الهاندل إنجليزي/أرقام، ٣ حروف على الأقل. */
    fun createPage(name: String, handle: String, category: String, about: String?): Pair<Boolean, String> {
        val uid = prefs.getString(KEY_USER, null) ?: return false to "مفيش جلسة"
        val clean = handle.trim().lowercase().filter { it.isLetterOrDigit() || it == '_' || it == '.' }
        if (name.isBlank()) {
            android.util.Log.i("WanasPage", "create rejected: empty name")
            return false to "اكتب اسم الصفحة"
        }
        if (clean.length < 3) {
            android.util.Log.i("WanasPage", "create rejected: handle='$handle' clean='$clean'")
            return false to "الهاندل لازم ٣ حروف على الأقل (إنجليزي/أرقام)"
        }
        val payload = JSONObject()
            .put("owner_id", uid)
            .put("name", name.trim())
            .put("handle", clean)
            .put("category", category)
            .put("about", about?.trim()?.ifEmpty { null } ?: JSONObject.NULL)
            .toString()
        val (code, body) = authedSend("POST", "/rest/v1/pages", payload, "return=representation")
        val ok = code in 200..299
        android.util.Log.i("WanasPage", "create ok=$ok code=$code body=${body.take(120)}")
        return if (ok) true to "الصفحة اتعملت" else {
            if (code == 409 || body.contains("23505")) false to "الهاندل ده محجوز لصفحة تانية" else false to "الإنشاء فشل"
        }
    }
    // ===== الرسائل المميزة والزوار والذكريات =====

    fun starred(): List<StarredMessage> {
        val uid = prefs.getString(KEY_USER, null) ?: return emptyList()
        val raw = authedGet(
            "/rest/v1/starred_messages?select=message_id,created_at&user_id=eq.$uid&order=created_at.desc&limit=300"
        ) ?: return emptyList()
        val ids = ArrayList<String>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) ids += arr.getJSONObject(i).optString("message_id")
        } catch (e: Exception) {
            netLog("starred", "parse ${e.message}")
        }
        if (ids.isEmpty()) return emptyList()
        val body = authedGet(
            "/rest/v1/direct_messages?select=id,sender_id,recipient_id,body,media_type,created_at" +
                "&id=in.(${ids.joinToString(",")})&deleted_at=is.null"
        ) ?: return emptyList()
        val peers = LinkedHashSet<String>()
        val rows = ArrayList<Triple<String, String, String>>()
        try {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val sender = o.optString("sender_id")
                val recipient = o.optString("recipient_id")
                val peer = if (sender == uid) recipient else sender
                peers += peer
                val text = o.optString("body").ifBlank {
                    when (o.optString("media_type")) {
                        "image" -> "[صورة]"
                        "audio" -> "[رسالة صوتية]"
                        "video" -> "[فيديو]"
                        else -> "[مرفق]"
                    }
                }
                rows += Triple(o.optString("id"), peer, text)
            }
        } catch (e: Exception) {
            netLog("starred", "parse2 ${e.message}")
        }
        if (rows.isEmpty()) return emptyList()
        val names = HashMap<String, String>()
        val profs = authedGet("/rest/v1/profiles?select=id,username,display_name&id=in.(${peers.joinToString(",")})")
        try {
            val arr = JSONArray(profs ?: "[]")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                names[o.optString("id")] = o.optString("display_name").takeIf { it.isNotEmpty() && it != "null" }
                    ?: o.optString("username").takeIf { it.isNotEmpty() && it != "null" } ?: "مستخدم"
            }
        } catch (e: Exception) {
            netLog("starred", "parse3 ${e.message}")
        }
        val out = rows.map { r ->
            StarredMessage(id = r.first, peerName = names[r.second] ?: "مستخدم", body = r.third)
        }
        android.util.Log.i("WanasStarred", "count=" + out.size)
        return out
    }

    fun visitors(): List<ProfileVisitor> {
        val uid = prefs.getString(KEY_USER, null) ?: return emptyList()
        val raw = authedGet(
            "/rest/v1/profile_visits?select=id,visitor_id,visited_at,profiles:visitor_id(username,display_name)" +
                "&profile_id=eq.$uid&order=visited_at.desc&limit=60"
        ) ?: return emptyList()
        val out = ArrayList<ProfileVisitor>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val p = o.optJSONObject("profiles")
                val name = p?.optString("display_name")?.takeIf { it.isNotEmpty() && it != "null" }
                    ?: p?.optString("username")?.takeIf { it.isNotEmpty() && it != "null" }
                    ?: "مستخدم"
                out += ProfileVisitor(name = name, at = o.optString("visited_at"))
            }
        } catch (e: Exception) {
            netLog("visitors", "parse ${e.message}")
        }
        android.util.Log.i("WanasVisitors", "count=" + out.size)
        return out
    }

    fun memories(): List<MemoryItem> {
        val payload = JSONObject().put("p_limit", 50).toString()
        val res = authedSend("POST", "/rest/v1/rpc/wanas_memories", payload)
        val code = res.first
        val body = res.second
        if (code !in 200..299) {
            netLog("memories", "http $code ${body.take(120)}")
            return emptyList()
        }
        val out = ArrayList<MemoryItem>()
        try {
            val arr = JSONArray(body)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val media = o.optString("media_type")
                out += MemoryItem(
                    id = o.optString("id"),
                    body = o.optString("body").ifBlank {
                        if (media.isEmpty() || media == "null") "منشور" else "منشور وسائط"
                    },
                    yearsAgo = o.optInt("years_ago", 1),
                    date = o.optString("created_at"),
                )
            }
        } catch (e: Exception) {
            netLog("memories", "parse ${e.message}")
        }
        android.util.Log.i("WanasMemories", "count=" + out.size)
        return out
    }
    // ===== كبسولة الزمن =====

    fun capsules(): List<Capsule> {
        val uid = prefs.getString(KEY_USER, null) ?: return emptyList()
        val raw = authedGet(
            "/rest/v1/memory_capsules?select=id,title,body,open_at,opened_at,audience" +
                "&owner_id=eq.$uid&order=open_at.asc&limit=60"
        ) ?: return emptyList()
        val out = ArrayList<Capsule>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += Capsule(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    body = o.optString("body").let { if (it == "null") "" else it },
                    openAt = o.optString("open_at"),
                    openedAt = o.optString("opened_at").let { if (it == "null") "" else it },
                    audience = o.optString("audience").let { if (it == "null") "me" else it },
                )
            }
        } catch (e: Exception) {
            netLog("capsules", "parse ${e.message}")
        }
        android.util.Log.i("WanasCapsules", "count=" + out.size)
        return out
    }

    /** إنشاء كبسولة تفتح بعد عدد شهور. بيرجع null لو نجح، أو رسالة الخطأ. */
    fun createCapsule(title: String, body: String, months: Int): String? {
        val uid = prefs.getString(KEY_USER, null) ?: return "مفيش جلسة"
        if (title.isBlank()) return "اكتب عنوان للكبسولة"
        val openAt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }.format(java.util.Calendar.getInstance().apply { add(java.util.Calendar.MONTH, months) }.time)
        val payload = JSONObject()
            .put("owner_id", uid)
            .put("title", title.trim())
            .put("body", body.trim().ifBlank { null })
            .put("media_type", "none")
            .put("audience", "me")
            .put("open_at", openAt)
            .toString()
        val res = authedSend("POST", "/rest/v1/memory_capsules", payload, prefer = "return=representation")
        android.util.Log.i("WanasCapsules", "create http=${res.first} open_at=$openAt ${res.second.take(120)}")
        if (res.first !in 200..299) return "مقدرتش أحفظ: HTTP ${res.first}"
        return null
    }

    /** فتح الكبسولة لما ميعادها يجي — عن طريق دالة السيرفر open_capsule. */
    fun openCapsule(id: String): String? {
        val res = authedSend("POST", "/rest/v1/rpc/open_capsule", JSONObject().put("p_id", id).toString())
        android.util.Log.i("WanasCapsules", "open http=${res.first} ${res.second.take(140)}")
        if (res.first in 200..299) return null
        return try {
            JSONObject(res.second).optString("message").ifBlank { "HTTP ${res.first}" }
        } catch (e: Exception) {
            "HTTP ${res.first}"
        }
    }
    // ===== بطاقات الشكر =====

    fun thankCards(): List<ThankCard> {
        val uid = prefs.getString(KEY_USER, null) ?: return emptyList()
        val raw = authedGet(
            "/rest/v1/thank_cards?select=id,message,stamp_id,created_at&recipient_id=eq.$uid" +
                "&order=created_at.desc&limit=60"
        ) ?: return emptyList()
        val out = ArrayList<ThankCard>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += ThankCard(
                    id = o.optString("id"),
                    message = o.optString("message").let { if (it == "null") "" else it },
                    at = o.optString("created_at"),
                )
            }
        } catch (e: Exception) {
            netLog("thankCards", "parse ${e.message}")
        }
        android.util.Log.i("WanasThanks", "count=" + out.size)
        return out
    }

    /**
     * بند ٦٠: بحث المنشن — بادئة (username% أو display_name%) مع نفس escaping RN،
     * وبيرجّع اليوزر نيم والاسم الظاهر زي `MentionUser`.
     */
    fun searchMentions(needle: String, limit: Int = app.wanas.data.Mentions.LIMIT): List<app.wanas.data.MentionUser> {
        val n = app.wanas.data.Mentions.escapeLike(needle.trim())
        if (n.isEmpty()) return emptyList()
        val enc = java.net.URLEncoder.encode(n, "UTF-8")
        val raw = authedGet(
            "/rest/v1/profiles?select=id,username,display_name" +
                "&or=(username.ilike.$enc*,display_name.ilike.$enc*)&limit=$limit"
        ) ?: return emptyList()
        val out = ArrayList<app.wanas.data.MentionUser>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val username = o.optString("username").takeIf { it.isNotEmpty() && it != "null" } ?: continue
                val display = o.optString("display_name").takeIf { it.isNotEmpty() && it != "null" }
                out += app.wanas.data.MentionUser(o.optString("id"), username, display)
            }
        } catch (e: Exception) {
            netLog("searchMentions", "parse ${e.message}")
        }
        android.util.Log.i("WanasMentions", "MENTION_SEARCH needle=$n n=" + out.size)
        return out
    }

    fun findPeople(q: String): List<Person> {
        if (q.trim().length < 2) return emptyList()
        val enc = java.net.URLEncoder.encode(q.trim(), "UTF-8")
        val raw = authedGet(
            "/rest/v1/profiles?select=id,username,display_name" +
                "&or=(username.ilike.*$enc*,display_name.ilike.*$enc*)&limit=15"
        ) ?: return emptyList()
        val out = ArrayList<Person>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val name = o.optString("display_name").takeIf { it.isNotEmpty() && it != "null" }
                    ?: o.optString("username").takeIf { it.isNotEmpty() && it != "null" } ?: "مستخدم"
                out += Person(
                    id = o.optString("id"),
                    name = name,
                    username = o.optString("username").let { if (it == "null") null else it },
                    avatarUrl = null,
                )
            }
        } catch (e: Exception) {
            netLog("findPeople", "parse ${e.message}")
        }
        return out
    }

    /** بطاقة شكر مجهولة: بتتسجل في thank_cards وإشعار من غير اسم المرسل. */
    fun sendThank(recipientId: String, message: String): String? {
        val uid = prefs.getString(KEY_USER, null) ?: return "مفيش جلسة"
        if (recipientId == uid) return "مش هتبعت لنفسك شكر"
        val payload = JSONObject()
            .put("sender_id", uid)
            .put("recipient_id", recipientId)
            .put("message", message.trim().ifBlank { null })
            .toString()
        val res = authedSend("POST", "/rest/v1/thank_cards", payload, prefer = "return=representation")
        android.util.Log.i("WanasThanks", "send http=${res.first} ${res.second.take(120)}")
        if (res.first !in 200..299) return "مقدرتش أبعت: HTTP ${res.first}"
        val cardId = try {
            JSONArray(res.second).optJSONObject(0)?.optString("id") ?: ""
        } catch (e: Exception) {
            ""
        }
        val note = JSONObject()
            .put("recipient_id", recipientId)
            .put("kind", "thank_card")
            .put("payload", JSONObject().put("thank_card_id", cardId).put("anonymous", true))
            .toString()
        val nres = authedSend("POST", "/rest/v1/notifications", note)
        android.util.Log.i("WanasThanks", "notify http=${nres.first}")
        return null
    }

    // ===== الريمكس =====

    /**
     * طلب ريميكس على فيديو — نفس `requestRemix` في RN (`rpc/request_remix`).
     * بيرجّع الحالة زي ما السيرفر قالها: none/pending/approved/declined/…
     */
    fun requestRemix(postId: String): String {
        if (postId.isEmpty()) return "missing"
        val (code, body) = authedSend("POST", "/rest/v1/rpc/request_remix", JSONObject().put("p_post", postId).toString())
        android.util.Log.i("WanasRemix", "REMIX_REQUEST post=$postId http=$code body=" + body.take(120))
        if (code !in 200..299) return "none"
        return try {
            JSONObject(body).optString("status").ifEmpty { "pending" }
        } catch (e: Exception) {
            "pending"
        }
    }

    /**
     * حالة الريميكس لفيديو — نفس `remixStatus` في RN (`rpc/remix_status`، p_post).
     * بترجّع: self/none/pending/approved/declined/disabled/blocked/missing/anon
     */
    fun remixStatus(postId: String): String {
        if (postId.isEmpty()) return "missing"
        val (code, body) = authedSend("POST", "/rest/v1/rpc/remix_status", JSONObject().put("p_post", postId).toString())
        if (code !in 200..299) {
            android.util.Log.i("WanasRemix", "REMIX_STATUS post=$postId http=$code")
            return "none"
        }
        return try {
            JSONObject(body).optString("status").ifEmpty { "none" }
        } catch (e: Exception) {
            "none"
        }
    }

    fun remixSettings(): Pair<Boolean, Boolean> {
        val res = authedSend("POST", "/rest/v1/rpc/remix_settings_get", "{}")
        if (res.first !in 200..299) {
            netLog("remixSettings", "http ${res.first} ${res.second.take(100)}")
            return true to false
        }
        return try {
            val o = JSONObject(res.second)
            o.optBoolean("allow", true) to o.optBoolean("auto_approve", false)
        } catch (e: Exception) {
            true to false
        }
    }

    fun setRemixSettings(allow: Boolean, auto: Boolean): String? {
        val payload = JSONObject().put("p_allow", allow).put("p_auto", auto).toString()
        val res = authedSend("POST", "/rest/v1/rpc/remix_settings_set", payload)
        android.util.Log.i("WanasRemix", "set allow=$allow auto=$auto http=${res.first} ${res.second.take(100)}")
        return if (res.first in 200..299) null else "HTTP ${res.first}"
    }

    fun remixRequests(): List<RemixRequest> {
        val uid = prefs.getString(KEY_USER, null) ?: return emptyList()
        val raw = authedGet(
            "/rest/v1/remix_requests?select=id,post_id,requester_id,owner_id,status,created_at" +
                "&or=(owner_id.eq.$uid,requester_id.eq.$uid)&order=created_at.desc&limit=50"
        ) ?: return emptyList()
        val out = ArrayList<RemixRequest>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += RemixRequest(
                    id = o.optString("id"),
                    postId = o.optString("post_id"),
                    incoming = o.optString("owner_id") == uid,
                    status = o.optString("status"),
                    at = o.optString("created_at"),
                )
            }
        } catch (e: Exception) {
            netLog("remixRequests", "parse ${e.message}")
        }
        android.util.Log.i("WanasRemix", "requests=" + out.size)
        return out
    }

    fun respondRemix(id: String, approve: Boolean): String? {
        val payload = JSONObject().put("p_request", id).put("p_approve", approve).toString()
        val res = authedSend("POST", "/rest/v1/rpc/respond_remix", payload)
        android.util.Log.i("WanasRemix", "respond approve=$approve http=${res.first} ${res.second.take(100)}")
        return if (res.first in 200..299) null else "HTTP ${res.first}"
    }
    // ===== البحث =====

    fun searchPosts(q: String): List<SearchHit> {
        val enc = java.net.URLEncoder.encode(q.trim(), "UTF-8")
        val raw = authedGet(
            "/rest/v1/posts?select=id,body,media_type&deleted_at=is.null&body=ilike.*$enc*&order=created_at.desc&limit=30"
        ) ?: return emptyList()
        val out = ArrayList<SearchHit>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val body = o.optString("body").let { if (it == "null") "" else it }
                out += SearchHit(
                    id = o.optString("id"),
                    title = body.ifBlank {
                        if (o.optString("media_type") == "video") "[فيديو]" else "[صورة]"
                    },
                    kind = "post",
                )
            }
        } catch (e: Exception) {
            netLog("searchPosts", "parse ${e.message}")
        }
        return out
    }

    fun searchRooms(q: String): List<SearchHit> {
        val enc = java.net.URLEncoder.encode(q.trim(), "UTF-8")
        val raw = authedGet(
            "/rest/v1/majlis_rooms?select=id,title,status&title=ilike.*$enc*&limit=20"
        ) ?: return emptyList()
        val out = ArrayList<SearchHit>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out += SearchHit(o.optString("id"), o.optString("title"), "room")
            }
        } catch (e: Exception) {
            netLog("searchRooms", "parse ${e.message}")
        }
        return out
    }

    fun searchHistory(): List<String> {
        val raw = prefs.getString("search_recent", "") ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** آخر البحثات محلية على الجهاز — مفيش اعتماد على جدول سيرفر. */
    fun addSearchTerm(term: String, tab: String) {
        val t = term.trim()
        if (t.isBlank()) return
        val list = searchHistory().toMutableList()
        list.removeAll { it.equals(t, ignoreCase = true) }
        list.add(0, t)
        val trimmed = list.take(12)
        val arr = JSONArray()
        trimmed.forEach { arr.put(it) }
        prefs.edit().putString("search_recent", arr.toString()).apply()
        android.util.Log.i("WanasSearch", "recent saved term=$t tab=$tab total=${trimmed.size}")
    }
    // ===== إعدادات الخصوصية =====

    fun privacy(): PrivacySettings {
        val uid = prefs.getString(KEY_USER, null) ?: return PrivacySettings()
        val raw = authedGet(
            "/rest/v1/profiles?select=hide_followers,hide_following,hide_friends,account_locked,tag_policy&id=eq.$uid"
        ) ?: return PrivacySettings()
        return try {
            val o = JSONArray(raw).optJSONObject(0) ?: return PrivacySettings()
            PrivacySettings(
                hideFollowers = o.optBoolean("hide_followers", false),
                hideFollowing = o.optBoolean("hide_following", false),
                hideFriends = o.optBoolean("hide_friends", false),
                locked = o.optBoolean("account_locked", false),
                tagPolicy = o.optString("tag_policy").let { if (it == "null" || it.isEmpty()) "everyone" else it },
            )
        } catch (e: Exception) {
            netLog("privacy", "parse ${e.message}")
            PrivacySettings()
        }
    }

    fun savePrivacy(s: PrivacySettings): String? {
        val uid = prefs.getString(KEY_USER, null) ?: return "مفيش جلسة"
        val payload = JSONObject()
            .put("hide_followers", s.hideFollowers)
            .put("hide_following", s.hideFollowing)
            .put("hide_friends", s.hideFriends)
            .put("account_locked", s.locked)
            .put("tag_policy", s.tagPolicy)
            .toString()
        val res = authedSend("PATCH", "/rest/v1/profiles?id=eq.$uid", payload)
        android.util.Log.i(
            "WanasPrivacy",
            "save http=${res.first} body=${res.second.take(140)} followers=${s.hideFollowers} " +
                "following=${s.hideFollowing} friends=${s.hideFriends} locked=${s.locked} tags=${s.tagPolicy}",
        )
        return if (res.first in 200..299) null else "الحفظ فشل: HTTP ${res.first}"
    }

    /**
     * لغة الواجهة بتتحفظ على الجهاز وبالمرة على profiles.lang — لو العمود مش موجود
     * على السيرفر بنكمّل باللغة المحلية ومش بنفشل الشاشة.
     */
    // ===== دوال شاشات الحزم (saves · tagged · stories · verification) =====

    fun savedPostIds(): List<String> {
        val uid = prefs.getString(KEY_USER, null) ?: return emptyList()
        val (code, body) = authedSend(
            "GET",
            "/rest/v1/saves?select=post_id&user_id=eq." + uid + "&order=created_at.desc&limit=100",
            null,
        )
        if (code !in 200..299) return emptyList()
        return try {
            val arr = JSONArray(body)
            (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.optString("post_id")?.ifEmpty { null } }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun savedPosts(limit: Int = 30): List<FeedPost> {
        val token = prefs.getString(KEY_TOKEN, null) ?: return emptyList()
        val ids = savedPostIds().take(limit)
        if (ids.isEmpty()) return emptyList()
        return withSignedMedia(token, postsByIds(token, ids))
    }

    fun setSaved(postId: String, saved: Boolean): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return false
        return if (saved) {
            val payload = JSONObject().put("user_id", uid).put("post_id", postId).toString()
            val (code, body) = authedSend("POST", "/rest/v1/saves", payload, "return=minimal")
            android.util.Log.i("WanasSaves", "save http=$code ${body.take(100)}")
            code in 200..299 || code == 409
        } else {
            val (code, body) = authedSend("DELETE", "/rest/v1/saves?user_id=eq." + uid + "&post_id=eq." + postId, null)
            android.util.Log.i("WanasSaves", "unsave http=$code ${body.take(100)}")
            code in 200..299
        }
    }

    fun taggedPosts(username: String, limit: Int = 30): List<FeedPost> {
        val token = prefs.getString(KEY_TOKEN, null) ?: return emptyList()
        val handle = username.trim().removePrefix("@")
        val (code, body) = authedSend(
            "GET",
            "/rest/v1/posts?select=id&body=ilike.*%40" + handle + "*&deleted_at=is.null&order=created_at.desc&limit=" + limit,
            null,
        )
        if (code !in 200..299) return emptyList()
        val ids = try {
            val arr = JSONArray(body)
            (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.optString("id")?.ifEmpty { null } }
        } catch (e: Exception) {
            emptyList()
        }
        if (ids.isEmpty()) return emptyList()
        return withSignedMedia(token, postsByIds(token, ids))
    }

    fun storiesOf(userId: String): List<StoryItem> {
        val (code, body) = authedSend(
            "GET",
            "/rest/v1/stories?select=id,user_id,media_url,media_type,caption,audience,created_at,expires_at,deleted_at" +
                "&user_id=eq." + userId + "&deleted_at=is.null&order=created_at.desc&limit=60",
            null,
        )
        if (code !in 200..299) return emptyList()
        return try {
            val arr = JSONArray(body)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                StoryItem(
                    id = o.optString("id"),
                    userId = o.optString("user_id"),
                    mediaUrl = o.optString("media_url"),
                    mediaType = o.optString("media_type").ifEmpty { null },
                    caption = o.optString("caption").ifEmpty { null },
                    audience = o.optString("audience").ifEmpty { null },
                    createdAt = o.optString("created_at"),
                )
            }.let { list ->
                val counts = storyViewCounts(list.map { it.id })
                // الصور على chat-media مش public — لازم رابط موقّع زي باقي الميديا
                val paths = list.mapNotNull { st ->
                    val marker = "/object/public/chat-media/"
                    val at = st.mediaUrl.indexOf(marker)
                    if (at >= 0) st.mediaUrl.substring(at + marker.length) else null
                }
                val signed = if (paths.isEmpty()) emptyMap() else signedMedia(paths)
                list.map { st ->
                    val marker = "/object/public/chat-media/"
                    val at = st.mediaUrl.indexOf(marker)
                    val fixed = if (at >= 0) {
                        signed[st.mediaUrl.substring(at + marker.length)] ?: st.mediaUrl
                    } else {
                        st.mediaUrl
                    }
                    st.copy(mediaUrl = fixed, views = counts[st.id] ?: 0)
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** عدد المشاهدات لكل قصة من جدول story_views (زي RN). */
    fun storyViewCounts(ids: List<String>): Map<String, Int> {
        // سقف ٢٠ قصة: استعلام واحد بس، عشان الداتابيز خرجت من تكدّس أقفال وميزانية الـIO محدودة
        val capped = ids.filter { it.isNotBlank() }.distinct().take(20)
        if (capped.isEmpty()) return emptyMap()
        val token = prefs.getString(KEY_TOKEN, null) ?: return emptyMap()
        val (code, body) = authedSend(
            "GET",
            "/rest/v1/story_views?select=story_id&story_id=in.(" + capped.joinToString(",") + ")",
            null,
        )
        if (code !in 200..299) return emptyMap()
        return try {
            val arr = JSONArray(body)
            val counts = HashMap<String, Int>()
            for (i in 0 until arr.length()) {
                val id = arr.optJSONObject(i)?.optString("story_id").orEmpty()
                if (id.isNotEmpty()) counts[id] = (counts[id] ?: 0) + 1
            }
            counts
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun publicStories(limit: Int = 30): List<PublicStoryItem> {
        val nowIso = java.time.Instant.now().toString()
        val (code, body) = authedSend(
            "GET",
            "/rest/v1/stories?select=id,user_id,media_url,media_type,caption,created_at" +
                "&audience=eq.public&deleted_at=is.null&expires_at=gt." + nowIso +
                "&order=created_at.desc&limit=" + limit,
            null,
        )
        if (code !in 200..299) return emptyList()
        return try {
            val arr = JSONArray(body)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                PublicStoryItem(
                    id = o.optString("id"),
                    userId = o.optString("user_id"),
                    mediaUrl = o.optString("media_url"),
                    mediaType = o.optString("media_type").ifEmpty { null },
                    caption = o.optString("caption").ifEmpty { null },
                    createdAt = o.optString("created_at"),
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /** شيل وسمي من منشور — نفس RPC اللي RN بينده (remove_my_tag). */
    fun removeMyTag(postId: String): Boolean {
        val (code, _) = authedSend(
            "POST",
            "/rest/v1/rpc/remove_my_tag",
            JSONObject().put("p_post", postId).toString(),
        )
        return code in 200..299
    }

    fun createStory(mediaUrl: String, mediaType: String, caption: String?, audience: String = "public"): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val payload = JSONObject()
            .put("user_id", uid)
            .put("media_url", mediaUrl)
            .put("media_type", mediaType)
            .put("audience", audience)
            .put("caption", caption)
            .toString()
        val (code, body) = authedSend("POST", "/rest/v1/stories", payload, "return=minimal")
        android.util.Log.i("WanasStory", "create http=$code ${body.take(120)}")
        return code in 200..299
    }

    /** حالة طلب التوثيق: null لو مفيش طلب، وإلا "pending"/"approved"/"rejected". */
    fun myVerificationRequest(): String? {
        val uid = prefs.getString(KEY_USER, null) ?: return null
        val (code, body) = authedSend(
            "GET",
            "/rest/v1/verification_requests?select=id,status&user_id=eq." + uid + "&order=created_at.desc&limit=1",
            null,
        )
        if (code !in 200..299) return null
        return try {
            val arr = JSONArray(body)
            arr.optJSONObject(0)?.optString("status")?.ifEmpty { null }
        } catch (e: Exception) {
            null
        }
    }

    fun requestVerification(reason: String, linkUrl: String?): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val payload = JSONObject().put("user_id", uid).put("reason", reason.trim())
        if (!linkUrl.isNullOrBlank()) payload.put("link_url", linkUrl.trim())
        val (code, body) = authedSend("POST", "/rest/v1/verification_requests", payload.toString(), "return=minimal")
        android.util.Log.i("WanasVerify", "request http=$code ${body.take(120)}")
        return code in 200..299
    }

    // ===== تعديل المنشور · الحظر/الكتم · الستيكرات والأختام =====

    fun updatePost(id: String, body: String, media: List<PostMedia>? = null): Boolean {
        val payload = JSONObject().put("body", body.trim()).put("edited_at", java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date()))
        if (media != null) {
            val arr = JSONArray()
            media.forEach { arr.put(it.toJson()) }
            payload.put("media", arr)
            payload.put("media_url", media.firstOrNull()?.url)
            payload.put("media_type", media.firstOrNull()?.type)
        }
        val (code, res) = authedSend("PATCH", "/rest/v1/posts?id=eq." + id, payload.toString(), "return=minimal")
        android.util.Log.i("WanasPost", "update http=$code ${res.take(120)}")
        return code in 200..299
    }

    fun replacePostMedia(id: String, media: List<PostMedia>): Boolean {
        val arr = JSONArray()
        media.forEach { arr.put(it.toJson()) }
        val payload = JSONObject()
            .put("media", arr)
            .put("media_url", media.firstOrNull()?.url)
            .put("media_type", media.firstOrNull()?.type)
            .toString()
        val (code, res) = authedSend("PATCH", "/rest/v1/posts?id=eq." + id, payload, "return=minimal")
        android.util.Log.i("WanasPost", "replaceMedia http=$code ${res.take(120)}")
        return code in 200..299
    }

    /**
     * كتم محادثة — نفس RN بالحرف: صف في `muted_users` (muter_id · muted_user_id)،
     * وإلغاء الكتم بيحذف الصف. مش تفضيل محلي.
     */
    fun muteUser(target: String): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val payload = JSONObject().put("muter_id", uid).put("muted_user_id", target).toString()
        val (code, res) = authedSend("POST", "/rest/v1/muted_users", payload, "return=minimal")
        android.util.Log.i("WanasMute", "MUTE http=" + code + " " + res.take(100))
        // 409/23505 = مكتوم أصلًا، وده نجاح
        return code in 200..299 || code == 409
    }

    fun unmuteUser(target: String): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val path = "/rest/v1/muted_users?muter_id=eq." + uid + "&muted_user_id=eq." + target
        val (code, res) = authedSend("DELETE", path, null, "return=minimal")
        android.util.Log.i("WanasMute", "UNMUTE http=" + code + " " + res.take(100))
        return code in 200..299
    }

    /** «اكتم لمدة»: بيكتب `muted_until` على صف الكتم — نفس RN (ساعة · ٨ ساعات · لحد ما أفتح = null). */
    fun setMuteUntil(target: String, untilIso: String?): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val payload = JSONObject().put("muted_until", untilIso ?: JSONObject.NULL).toString()
        val path = "/rest/v1/muted_users?muter_id=eq." + uid + "&muted_user_id=eq." + target
        val (code, res) = authedSend("PATCH", path, payload, "return=minimal")
        android.util.Log.i("WanasMute", "MUTE_UNTIL http=" + code + " until=" + untilIso + " " + res.take(80))
        return code in 200..299
    }

    /** `muted_until` لصف الكتم (null = مكتوم لحد ما أفتح). */
    fun muteUntil(target: String): String? {
        val uid = prefs.getString(KEY_USER, null) ?: return null
        val (code, body) = authedSend(
            "GET",
            "/rest/v1/muted_users?select=muted_until&muter_id=eq." + uid + "&muted_user_id=eq." + target,
            null,
        )
        if (code !in 200..299) return null
        return try {
            val arr = JSONArray(body)
            val o = arr.optJSONObject(0) ?: return null
            if (o.isNull("muted_until")) null else o.optString("muted_until").ifEmpty { null }
        } catch (e: Exception) {
            null
        }
    }

    /** المكتومين عندي — نفس `muted_users` اللي RN بيقرا منها. */
    fun mutedPeers(): Set<String> {
        val uid = prefs.getString(KEY_USER, null) ?: return emptySet()
        val (code, body) = authedSend(
            "GET",
            "/rest/v1/muted_users?select=muted_user_id&muter_id=eq." + uid,
            null,
        )
        if (code !in 200..299) {
            android.util.Log.w("WanasMute", "MUTED_LIST http=" + code + " " + body.take(100))
            return emptySet()
        }
        return try {
            val arr = JSONArray(body)
            val out = linkedSetOf<String>()
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.optString("muted_user_id")?.takeIf { it.isNotEmpty() }?.let { out.add(it) }
            }
            out
        } catch (e: Exception) {
            android.util.Log.e("WanasMute", "MUTED_PARSE " + e.message)
            emptySet()
        }
    }

    fun blockUser(target: String): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val payload = JSONObject().put("blocker_id", uid).put("blocked_id", target).toString()
        val (code, res) = authedSend("POST", "/rest/v1/blocks", payload, "return=minimal")
        android.util.Log.i("WanasBlocks", "block http=$code ${res.take(100)}")
        return code in 200..299 || code == 409
    }

    /** المحظورين بأسمائهم — ids من `blocks` وبعدها أسماء من `profiles`. */
    fun blockedPeople(): List<Pair<String, String>> {
        val ids = blockedUsers()
        if (ids.isEmpty()) return emptyList()
        val (code, body) = authedSend(
            "GET",
            "/rest/v1/profiles?select=id,display_name,username&id=in.(" + ids.joinToString(",") + ")",
            null,
        )
        if (code !in 200..299) return ids.map { it to it }
        return try {
            val arr = JSONArray(body)
            val names = mutableMapOf<String, String>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id")
                val name = o.optString("display_name").ifEmpty { o.optString("username") }
                names[id] = name.ifEmpty { id }
            }
            ids.map { it to (names[it] ?: it) }
        } catch (e: Exception) {
            ids.map { it to it }
        }
    }

    fun unblockUser(target: String): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val (code, res) = authedSend(
            "DELETE",
            "/rest/v1/blocks?blocker_id=eq." + uid + "&blocked_id=eq." + target,
            null,
        )
        android.util.Log.i("WanasBlocks", "unblock http=$code ${res.take(100)}")
        return code in 200..299
    }

    /**
     * النسخة الاحتياطية — نفس `createBackup` عند RN: آخر [limit] رسالة للمستخدم
     * + التفضيلات المحلية، كـ JSON جاهز للكتابة في ملف.
     */
    fun backupBundle(localPreferences: Map<String, Boolean>, limit: Int = 5000): String? {
        val uid = prefs.getString(KEY_USER, null) ?: return null
        val select = "id,sender_id,recipient_id,body,media_type,media_url,created_at," +
            "read_at,delivered_at,reply_to,pinned,disappear_after,reaction"
        val (code, body) = authedSend(
            "GET",
            "/rest/v1/direct_messages?select=" + select +
                "&or=(sender_id.eq." + uid + ",recipient_id.eq." + uid + ")" +
                "&order=created_at.desc&limit=" + limit,
            null,
        )
        if (code !in 200..299) {
            android.util.Log.w("WanasBackup", "backupBundle http=$code ${body.take(160)}")
            return null
        }
        val msgs = try {
            JSONArray(body)
        } catch (e: Exception) {
            android.util.Log.w("WanasBackup", "backupBundle parse ${e.message}")
            return null
        }
        val prefJson = JSONObject()
        localPreferences.forEach { (k, v) -> prefJson.put(k, v) }
        val stamp = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }.format(java.util.Date())
        return JSONObject()
            .put("exportedAt", stamp)
            .put("messages", msgs)
            .put("localPreferences", prefJson)
            .toString(2)
    }

    /** «طلبات الونسة» — نفس `held_message_peers` عند RN: (peer_id, status) للحاجات المحجوزة. */
    fun heldMessagePeers(): List<Pair<String, String>> {
        val (code, body) = authedSend("POST", "/rest/v1/rpc/held_message_peers", "{}")
        if (code !in 200..299) {
            android.util.Log.w("WanasRequests", "heldMessagePeers http=$code ${body.take(160)}")
            return emptyList()
        }
        return try {
            val arr = JSONArray(body)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val peer = o.optString("peer_id")
                if (peer.isEmpty()) null else peer to o.optString("status")
            }
        } catch (e: Exception) {
            android.util.Log.w("WanasRequests", "heldMessagePeers parse ${e.message}")
            emptyList()
        }
    }

    /** قبول/رفض طلب ونسة — نفس `respond_message_request`. */
    fun respondMessageRequest(peerId: String, accept: Boolean): Boolean {
        val payload = JSONObject().put("p_sender", peerId).put("p_accept", accept).toString()
        val (code, body) = authedSend("POST", "/rest/v1/rpc/respond_message_request", payload)
        android.util.Log.i("WanasRequests", "respond peer=$peerId accept=$accept http=$code ${body.take(120)}")
        return code in 200..299
    }

    fun blockedUsers(): List<String> {
        val uid = prefs.getString(KEY_USER, null) ?: return emptyList()
        val (code, body) = authedSend("GET", "/rest/v1/blocks?select=blocked_id&blocker_id=eq." + uid + "&limit=200", null)
        if (code !in 200..299) return emptyList()
        return try {
            val arr = JSONArray(body)
            (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.optString("blocked_id")?.ifEmpty { null } }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun stickers(limit: Int = 80): List<StickerRow> {
        val (code, body) = authedSend(
            "GET",
            "/rest/v1/stickers?select=id,label,image_path,owner_id&order=created_at.desc&limit=" + limit,
            null,
        )
        if (code !in 200..299) return emptyList()
        return try {
            val arr = JSONArray(body)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                StickerRow(
                    id = o.optString("id"),
                    label = o.optString("label").ifEmpty { null },
                    imagePath = o.optString("image_path"),
                    ownerId = o.optString("owner_id").ifEmpty { null },
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun createSticker(label: String?, imagePath: String): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val payload = JSONObject()
            .put("owner_id", uid)
            .put("label", label)
            .put("image_path", imagePath)
            .toString()
        val (code, res) = authedSend("POST", "/rest/v1/stickers", payload, "return=minimal")
        android.util.Log.i("WanasStickers", "create http=$code ${res.take(120)}")
        return code in 200..299
    }

    fun stamps(limit: Int = 60): List<StampRow> {
        val (code, body) = authedSend(
            "GET",
            "/rest/v1/stamps?select=id,name,image_url,sound_url,pack,is_public&limit=" + limit,
            null,
        )
        if (code !in 200..299) return emptyList()
        return try {
            val arr = JSONArray(body)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                StampRow(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    imageUrl = o.optString("image_url"),
                    soundUrl = o.optString("sound_url").ifEmpty { null },
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun createStamp(name: String, imageUrl: String, pack: String = "mine", isPublic: Boolean = false): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val payload = JSONObject()
            .put("owner_id", uid)
            .put("name", name)
            .put("image_url", imageUrl)
            .put("pack", pack)
            .put("is_public", isPublic)
            .toString()
        val (code, res) = authedSend("POST", "/rest/v1/stamps", payload, "return=minimal")
        android.util.Log.i("WanasStamps", "create http=$code ${res.take(120)}")
        return code in 200..299
    }

    fun saveLang(code: String): Boolean {
        val uid = prefs.getString(KEY_USER, null) ?: return false
        val res = authedSend("PATCH", "/rest/v1/profiles?id=eq.$uid", JSONObject().put("lang", code).toString())
        android.util.Log.i("WanasLang", "save http=${res.first} code=$code body=${res.second.take(120)}")
        return res.first in 200..299
    }

    // ===== دوال فريق ب: إشعارات الإشراف والهايلايتس =====

    /** معرّف المستخدم الحالي من الجلسة المحفوظة (null لو مفيش جلسة). */
    fun myId(): String? = prefs.getString(KEY_USER, null)

    /** إشعارات الإشراف بس (`notifications.kind = 'moderation'`) — النص من `payload.body` زي RN. */
    fun modNotices(limit: Int = 50): List<AppNotification> {
        val uid = prefs.getString(KEY_USER, null) ?: run { netLog("modNotices", "no uid in session"); return emptyList() }
        val (code, body) = authedSend(
            "GET",
            "/rest/v1/notifications?select=id,kind,payload,read_at,created_at" +
                "&recipient_id=eq.$uid&kind=eq.moderation&hidden_at=is.null&order=created_at.desc&limit=$limit",
            null,
        )
        if (code !in 200..299) {
            netLog("modNotices", "http $code ${body.take(160)}")
            return emptyList()
        }
        return try {
            val arr = JSONArray(body)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val payload = o.optJSONObject("payload")
                val text = payload?.optString("body").orEmpty()
                    .takeUnless { it.isEmpty() || it == "null" }
                    ?: payload?.optString("text").orEmpty().takeUnless { it.isEmpty() || it == "null" }
                    ?: "مراجعة المحتوى"
                AppNotification(
                    id = o.optString("id"),
                    kind = o.optString("kind"),
                    text = text,
                    actorName = payload?.optString("actor")?.takeUnless { it.isEmpty() || it == "null" },
                    createdAt = o.optString("created_at"),
                    read = o.optString("read_at").let { it.isNotEmpty() && it != "null" },
                )
            }
        } catch (e: Exception) {
            netLog("modNotices", "parse ${e.message}")
            emptyList()
        }
    }

    /** هايلايتس مستخدم: `wanas_highlights` + أول عنصر من `wanas_highlight_items`. */
    fun highlights(userId: String, limit: Int = 50): List<HighlightRow> {
        if (userId.isBlank()) return emptyList()
        val (code, body) = authedSend(
            "GET",
            "/rest/v1/wanas_highlights?select=id,title,cover_url,created_at," +
                "wanas_highlight_items(media_url,media_type,caption)" +
                "&owner_id=eq.$userId&order=created_at.desc&limit=$limit",
            null,
        )
        if (code !in 200..299) {
            netLog("highlights", "http $code ${body.take(160)}")
            return emptyList()
        }
        return try {
            val arr = JSONArray(body)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val items = o.optJSONArray("wanas_highlight_items")
                val first = if (items != null && items.length() > 0) items.optJSONObject(0) else null
                HighlightRow(
                    id = o.optString("id"),
                    title = o.optString("title").ifEmpty { "هايلايت" },
                    coverUrl = o.optString("cover_url").takeUnless { it.isEmpty() || it == "null" },
                    firstMedia = first?.optString("media_url")?.takeUnless { it.isEmpty() || it == "null" },
                    mediaType = first?.optString("media_type")?.takeUnless { it.isEmpty() || it == "null" },
                    caption = first?.optString("caption")?.takeUnless { it.isEmpty() || it == "null" },
                    count = items?.length() ?: 0,
                    createdAt = o.optString("created_at"),
                )
            }
        } catch (e: Exception) {
            netLog("highlights", "parse ${e.message}")
            emptyList()
        }
    }
}

/** صفوف دعوة الشلّة — نفس `inviteToSquad` في RN: (squad_id · inviter_id · invitee_id · status=pending). */
internal fun squadInviteRows(squadId: String, inviterId: String, invitees: List<String>): org.json.JSONArray {
    val arr = org.json.JSONArray()
    invitees.forEach { invitee ->
        arr.put(
            org.json.JSONObject()
                .put("squad_id", squadId)
                .put("inviter_id", inviterId)
                .put("invitee_id", invitee)
                .put("status", "pending"),
        )
    }
    return arr
}
