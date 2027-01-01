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
 * اللايف — من كود RN نفسه: `start_live(p_title, p_visibility)` بتبدأ الجلسة،
 * والقايمة من `live_sessions` بشرط `status='live'`، والتعليقات من `live_comments`
 * عن طريق `live_comment(p_id, p_body)`، والخروج بـ`live_leave(p_id)`.
 * الصوت/الفيديو من LiveKit بـ`kind: "live"` (نفس `voice-token`).
 */

internal data class LiveSession(
    val id: String,
    val hostId: String,
    val hostName: String,
    val hostAvatar: String?,
    val title: String,
    val live: Boolean,
    val visibility: String,
    val likes: Int,
    val peakViewers: Int,
    val commentsOn: Boolean,
)

/** صفحة تعليقات: العناصر + رسالة خطأ عربية (null لو تمام). */
internal data class CommentPage(val items: List<LiveComment>, val error: String? = null)

internal data class LiveComment(
    val id: String,
    val userId: String,
    val name: String,
    val body: String,
    val createdAt: String,
)

internal class LiveApi(private val ctx: Context) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private fun token(): String? =
        ctx.getSharedPreferences("wanas.session", Context.MODE_PRIVATE).getString("access_token", null)

    fun me(): String? =
        ctx.getSharedPreferences("wanas.session", Context.MODE_PRIVATE).getString("user_id", null)

    private fun req(method: String, path: String, body: JSONObject? = null, prefer: String? = null): Pair<Int, String> {
        val t = token() ?: return 401 to "no_session"
        val b = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + path)
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $t")
            .addHeader("Content-Type", "application/json")
        if (prefer != null) b.addHeader("Prefer", prefer)
        when (method) {
            "POST" -> b.post((body ?: JSONObject()).toString().toRequestBody(jsonType))
            "PATCH" -> b.patch((body ?: JSONObject()).toString().toRequestBody(jsonType))
            else -> b.get()
        }
        return try {
            http.newCall(b.build()).execute().use { r ->
                val text = r.body?.string().orEmpty()
                if (!r.isSuccessful) Log.w("WanasLive", "$method $path -> ${r.code} ${text.take(160)}")
                r.code to text
            }
        } catch (e: Exception) {
            Log.e("WanasLive", "$method $path threw ${e.message}")
            0 to ""
        }
    }

    private fun rpc(name: String, params: JSONObject): Pair<Int, String> =
        req("POST", "/rest/v1/rpc/$name", params)

    private fun err(code: Int, text: String): String {
        if (code == 401 || code == 403) return StringsC.t("auth.sessionEnded")
        val msg = try { JSONObject(text).optString("message") } catch (e: Exception) { "" }
        return serverError(msg, StringsC.t("council.failed"))
    }

    private fun profiles(ids: List<String>): Map<String, Pair<String, String?>> {
        val clean = ids.filter { it.isNotBlank() && it != "null" }.distinct()
        if (clean.isEmpty()) return emptyMap()
        val (code, text) = req(
            "GET",
            "/rest/v1/profiles?select=id,display_name,username,avatar_url&id=in.(${clean.joinToString(",")})&limit=200",
        )
        if (code != 200) return emptyMap()
        val out = HashMap<String, Pair<String, String?>>()
        val a = try { JSONArray(text) } catch (e: Exception) { JSONArray() }
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val username = o.optString("username").takeIf { it.isNotEmpty() && it != "null" }
            val name = o.optString("display_name").takeIf { it.isNotEmpty() && it != "null" } ?: username ?: "ونس"
            out[o.optString("id")] = name to o.optString("avatar_url").takeIf { it.isNotEmpty() && it != "null" }
        }
        return out
    }

    /** معرّفات البثوث الشغالة دلوقتي — `live_sessions` بشرط status='live'. */
    fun liveIdsNow(limit: Int = 20): List<String> {
        val (code, text) = req(
            "GET",
            "/rest/v1/live_sessions?select=id&status=eq.live&order=started_at.desc&limit=$limit",
        )
        if (code != 200) return emptyList()
        val a = try { JSONArray(text) } catch (e: Exception) { JSONArray() }
        val out = ArrayList<String>()
        for (i in 0 until a.length()) {
            val id = a.optJSONObject(i)?.optString("id").orEmpty()
            if (id.isNotEmpty()) out.add(id)
        }
        return out
    }

    fun session(id: String): LiveSession? {
        val (code, text) = req(
            "GET",
            "/rest/v1/live_sessions?select=id,host_id,title,status,visibility,likes_count,peak_viewers,comments_on" +
                "&id=eq.$id&limit=1",
        )
        if (code != 200) return null
        val o = try { JSONArray(text).optJSONObject(0) } catch (e: Exception) { null } ?: return null
        val hostId = o.optString("host_id")
        val host = profiles(listOf(hostId))[hostId]
        return LiveSession(
            id = o.optString("id"),
            hostId = hostId,
            hostName = host?.first ?: "ونس",
            hostAvatar = host?.second,
            title = o.optString("title").ifEmpty { "بث مباشر" },
            live = o.optString("status") == "live",
            visibility = o.optString("visibility").ifEmpty { "public" },
            likes = o.optInt("likes_count", 0),
            peakViewers = o.optInt("peak_viewers", 0),
            commentsOn = o.optBoolean("comments_on", true),
        )
    }

    /**
     * تعليقات اللايف — من `live_comments_list(p_session)` (security definer، سقف ٤٠ صف، `created_at desc`).
     * الأعمدة بالحرف: id · body · created_at · user_id · display_name · username · avatar_url.
     * بترجّع صفر صف لو البث مش `status='live'` — ده مش خطأ.
     * بترجّع (التعليقات، رسالة الخطأ) — الخطأ عربي جاهز للعرض، والخام بيروح اللوج بس.
     */
    fun comments(id: String): CommentPage {
        val (code, text) = rpc("live_comments_list", JSONObject().put("p_session", id))
        if (code !in 200..299) {
            Log.w("WanasLive", "live_comments_list $code ${text.take(200)}")
            return CommentPage(emptyList(), err(code, text))
        }
        val a = try { JSONArray(text) } catch (e: Exception) { JSONArray() }
        if (a.length() > 0 && a.optJSONObject(0) == null) {
            // شكل غير متوقع (مصفوفة قيم بدل كائنات) — بنسجّل الشكل ونرجع خطأ مفهوم بدل قايمة فاضية كدّابة.
            Log.w("WanasLive", "live_comments_list unexpected row: ${text.take(200)}")
            return CommentPage(emptyList(), StringsC.t("live.commentsError"))
        }
        val out = ArrayList<LiveComment>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val body = o.optString("body")
            if (body.isEmpty() || body == "null") continue
            out.add(
                LiveComment(
                    id = o.optString("id"),
                    userId = o.optString("user_id"),
                    name = commentAuthor(o),
                    body = body,
                    createdAt = o.optString("created_at"),
                ),
            )
        }
        // الدالة بترجّع الأحدث الأول؛ بنعكسها عشان الأحدث يبقى تحت جنب خانة الكتابة.
        out.reverse()
        return CommentPage(out, null)
    }

    /** `display_name` و`username` ممكن يكونوا null (left join على profiles) — بديل مفهوم بدل ما الشاشة تقع. */
    private fun commentAuthor(o: JSONObject): String {
        val d = o.optString("display_name")
        if (d.isNotEmpty() && d != "null") return d
        val u = o.optString("username")
        if (u.isNotEmpty() && u != "null") return u
        return StringsC.t("live.userFallback")
    }

    /** `start_live(p_title, p_visibility)` — بيرجّع (id, رسالة الخطأ). */
    fun startLive(title: String, visibility: String): Pair<String?, String?> {
        val params = JSONObject().put("p_title", title).put("p_visibility", visibility)
        val (code, text) = rpc("start_live", params)
        if (code !in 200..299) return null to err(code, text)
        val id = try {
            val t = text.trim()
            when {
                t.startsWith("\"") -> t.trim('"')
                t.startsWith("{") -> JSONObject(t).optString("id").ifEmpty { JSONObject(t).optString("session_id") }
                t.startsWith("[") -> JSONArray(t).optJSONObject(0)?.optString("id").orEmpty()
                else -> t
            }
        } catch (e: Exception) {
            ""
        }
        return if (id.isNullOrBlank()) null to StringsC.t("council.failed") else id to null
    }

    fun comment(sessionId: String, body: String): Pair<Boolean, String?> {
        val params = JSONObject().put("p_id", sessionId).put("p_body", body)
        val (code, text) = rpc("live_comment", params)
        return if (code in 200..299) true to null else false to err(code, text)
    }

    // ---------------------------------------------------------------- ضيوف اللايف (بند ٥٥)

    /** صفوف live_guests للحالات الشغالة بس — نفس استعلام RN بالحرف. */
    fun guests(sessionId: String): List<GuestRow> {
        val (code, text) = req(
            "GET",
            "/rest/v1/live_guests?select=user_id,status,muted_by_host&session_id=eq.$sessionId" +
                "&status=in.(requested,invited,live)&limit=50",
        )
        if (code != 200) return emptyList()
        val a = try { JSONArray(text) } catch (e: Exception) { JSONArray() }
        val out = ArrayList<GuestRow>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val uid = o.optString("user_id")
            if (uid.isEmpty()) continue
            out.add(GuestRow(uid, o.optString("status"), o.optBoolean("muted_by_host", false)))
        }
        return out
    }

    /** المشاهدين اللي لسه موجودين — RN بياخد آخر ٤٥ ثانية بس. */
    fun viewers(sessionId: String): List<String> {
        val (code, text) = req(
            "GET",
            "/rest/v1/live_viewers?select=user_id,last_seen&session_id=eq.$sessionId&left_at=is.null&limit=200",
        )
        if (code != 200) return emptyList()
        val a = try { JSONArray(text) } catch (e: Exception) { JSONArray() }
        val out = ArrayList<String>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val uid = o.optString("user_id")
            val seen = o.optString("last_seen")
            if (uid.isNotEmpty() && LiveGuestsRules.viewerAlive(seen)) out.add(uid)
        }
        return out
    }

    /** أسماء الضيوف/المشاهدين من profiles. */
    fun names(ids: List<String>): Map<String, String> = profiles(ids).mapValues { it.value.first }

    fun guestCall(fn: String, sessionId: String, extra: JSONObject = JSONObject()): Pair<Boolean, String?> {
        val body = JSONObject().put("p_id", sessionId)
        val keys = extra.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            body.put(k, extra.get(k))
        }
        val (code, text) = rpc(fn, body)
        if (code in 200..299) return true to null
        val msg = try { JSONObject(text).optString("message") } catch (e: Exception) { "" }
        return false to LiveGuestsRules.guestError(msg)
    }

    /**
     * كتم الضيف على سيرفر LiveKit — نفس `voice-token action=sync` في RN.
     * بنستدعي الدالة الموجودة زي ما هي، من غير أي تعديل عليها، والخطأ بيتبلع زي RN.
     */
    fun voiceSync(sessionId: String, target: String) {
        val body = JSONObject()
            .put("kind", "live")
            .put("id", sessionId)
            .put("action", "sync")
            .put("target", target)
        runCatching { req("POST", "/functions/v1/voice-token", body) }
    }

    /** بند ٥٦: نبضة المشاهدين/القلوب/المفاتيح — نفس live_ping في RN. */
    fun ping(sessionId: String): LivePing? {
        val (code, text) = rpc("live_ping", JSONObject().put("p_id", sessionId))
        if (code !in 200..299) return null
        return LiveOverlayRules.parsePing(text)
    }

    /** بند ٥٦: مفاتيح المضيف (التعليقات/التفاعلات) — نفس live_settings. */
    fun setSettings(sessionId: String, comments: Boolean, reactions: Boolean): Boolean {
        val (code, _) = rpc(
            "live_settings",
            JSONObject().put("p_id", sessionId).put("p_comments", comments).put("p_reactions", reactions),
        )
        return code in 200..299
    }

    fun setGuestsFlag(sessionId: String, guests: Boolean): Boolean {
        val (code, _) = rpc("live_settings", JSONObject().put("p_id", sessionId).put("p_guests", guests))
        return code in 200..299
    }

    /** بند ٥٧: إنهاء البث — نفس `end_live` في RN (المضيف بس). */
    fun endLive(sessionId: String): Pair<Boolean, String?> {
        val (code, body) = rpc("end_live", JSONObject().put("p_id", sessionId))
        if (code in 200..299) return true to null
        return false to err(code, body)
    }

    fun leave(sessionId: String): Pair<Boolean, String?> {
        val (code, text) = rpc("live_leave", JSONObject().put("p_id", sessionId))
        return if (code in 200..299) true to null else false to err(code, text)
    }
}
