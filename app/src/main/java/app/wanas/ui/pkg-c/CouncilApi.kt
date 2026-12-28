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
 * طبقة بيانات المجلس — كلها جوه الحزمة ج عشان ما نلمسش data/Supabase.kt.
 *
 * بتكلّم نفس المشروع بنفس التوكن المحفوظ في `wanas.session` (نفس اللي SupabaseClient
 * بيستخدمه)، وبتنادي نفس الـRPCs اللي متحققة على السيرفر:
 * join_room · leave_room · ask_question · finish_question · pick_question · vote_question ·
 * majlis_poll_create · majlis_poll_vote · majlis_poll_close · majlis_polls_list ·
 * majlis_join_decide · majlis_join_requests_list · invite_to_room · mark_highlight.
 *
 * ملاحظة معمارية: الدوال دي المفروض تعيش في data/Supabase.kt وتتنده من `client`.
 * لحد ما الوالد يضيفها هناك، بتعيش هنا في ملف واحد عشان الشاشة تشتغل بداتا حقيقية.
 */

internal data class CouncilResult(val ok: Boolean, val message: String? = null)

internal data class CouncilInfo(
    val id: String,
    val title: String,
    val topic: String?,
    val hostId: String,
    val hostName: String,
    val hostUsername: String?,
    val hostAvatar: String?,
    val live: Boolean,
    val listeners: Int,
    val visibility: String,
    val kind: String,
)

internal data class CouncilPerson(
    val userId: String,
    val name: String,
    val username: String?,
    val avatar: String?,
    /** دور العضو في المجلس: host · moderator · speaker · listener (زي majlis_members.role) */
    val role: String = "listener",
)

internal data class CouncilMessage(
    val id: String,
    val body: String,
    val senderId: String,
    val senderName: String,
    val createdAt: String,
    val mine: Boolean,
)

internal data class CouncilQuestion(
    val id: String,
    val body: String,
    val authorId: String,
    val authorName: String,
    val votes: Int,
    val picked: Boolean,
    val answered: Boolean,
)

internal data class CouncilPoll(
    val id: String,
    val question: String,
    val options: List<String>,
    val counts: List<Int>,
    val mine: Int?,
    val closed: Boolean,
) {
    val total: Int get() = counts.sum()
}

/** رسالة السيرفر الخام بتتحوّل جملة عربية — أي مفتاح إنجليزي مش بيوصل للمستخدم. */
internal fun serverError(raw: String, generic: String): String {
    val m = raw.lowercase()
    if (m.isBlank()) return generic
    Log.w("WanasServerErr", raw.take(200))
    return when {
        m.contains("staff only") || m.contains("only host") || m.contains("host only") ->
            StringsC.t("err.staffOnly")
        m.contains("not allowed") || m.contains("permission denied") || m.contains("violates row-level") ->
            StringsC.t("err.notAllowed")
        m.contains("room ended") || m.contains("ended") -> StringsC.t("err.roomEnded")
        m.contains("not found") || m.contains("p0002") -> StringsC.t("err.notFound")
        m.contains("already") || m.contains("duplicate") -> StringsC.t("err.already")
        m.contains("not_authenticated") || m.contains("jwt") -> StringsC.t("auth.sessionEnded")
        else -> generic
    }
}

internal class CouncilApi(private val ctx: Context) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private fun prefs() = ctx.getSharedPreferences("wanas.session", Context.MODE_PRIVATE)

    private fun token(): String? = prefs().getString("access_token", null)

    /** رقم المستخدم الحالي — نفس المفتاح اللي SupabaseClient بيكتبه. */
    fun myId(): String? = prefs().getString("user_id", null)

    private fun req(method: String, path: String, body: String? = null, prefer: String? = null): Pair<Int, String> {
        val token = token() ?: return 401 to "no_session"
        val b = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + path)
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
        if (prefer != null) b.addHeader("Prefer", prefer)
        when (method) {
            "POST" -> b.post((body ?: "{}").toRequestBody(jsonType))
            "PATCH" -> b.patch((body ?: "{}").toRequestBody(jsonType))
            "DELETE" -> b.delete()
            else -> b.get()
        }
        return try {
            http.newCall(b.build()).execute().use { r ->
                val text = r.body?.string().orEmpty()
                if (!r.isSuccessful) Log.w("WanasCouncil", "$method $path -> ${r.code} ${text.take(180)}")
                r.code to text
            }
        } catch (e: Exception) {
            Log.e("WanasCouncil", "$method $path threw ${e.message}")
            0 to ""
        }
    }

    private fun rpc(name: String, params: JSONObject): Pair<Int, String> =
        req("POST", "/rest/v1/rpc/$name", params.toString())

    private fun arr(text: String): JSONArray = try {
        JSONArray(text)
    } catch (e: Exception) {
        JSONArray()
    }

    /** جسم الرد ممكن يكون مصفوفة، أو كائن فيه المصفوفة جوه مفتاح. */
    private fun anyArr(text: String): JSONArray {
        val t = text.trim()
        if (t.startsWith("[")) return arr(t)
        if (t.startsWith("{")) {
            val o = try { JSONObject(t) } catch (e: Exception) { JSONObject() }
            for (k in listOf("polls", "requests", "data", "items", "result", "rows")) {
                o.optJSONArray(k)?.let { return it }
            }
        }
        return JSONArray()
    }

    private fun errText(code: Int, text: String): String {
        if (code == 401 || code == 403) return StringsC.t("council.sessionEnded")
        if (code == 0) return StringsC.t("council.failed")
        val body = try { JSONObject(text) } catch (e: Exception) { null }
        val msg = body?.optString("message").orEmpty().ifEmpty { body?.optString("error").orEmpty() }
        return serverError(msg, StringsC.t("council.failed"))
    }

    private fun result(code: Int, text: String): CouncilResult =
        if (code in 200..299) CouncilResult(true) else CouncilResult(false, errText(code, text))

    // ---------------------------------------------------------------- قراءة

    /** بروفايلات بالجملة: الاسم الظاهر، اليوزر، وصورة البروفايل (مسار أو رابط). */
    fun profiles(ids: List<String>): Map<String, CouncilPerson> {
        val clean = ids.filter { it.isNotBlank() && it != "null" }.distinct()
        if (clean.isEmpty()) return emptyMap()
        val (code, text) = req(
            "GET",
            "/rest/v1/profiles?select=id,display_name,username,avatar_url&id=in.(${clean.joinToString(",")})&limit=500",
        )
        if (code != 200) return emptyMap()
        val out = HashMap<String, CouncilPerson>()
        val a = arr(text)
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val id = o.optString("id")
            if (id.isEmpty()) continue
            val username = o.optString("username").takeIf { it.isNotEmpty() && it != "null" }
            out[id] = CouncilPerson(
                userId = id,
                name = o.optString("display_name").takeIf { it.isNotEmpty() && it != "null" }
                    ?: username ?: "ونس",
                username = username,
                avatar = o.optString("avatar_url").takeIf { it.isNotEmpty() && it != "null" },
            )
        }
        return out
    }

    fun room(roomId: String): CouncilInfo? {
        val (code, text) = req(
            "GET",
            "/rest/v1/majlis_rooms?select=id,title,topic,host_id,is_live,status,visibility,kind" +
                "&id=eq.$roomId&limit=1",
        )
        if (code != 200) return null
        val o = arr(text).optJSONObject(0) ?: return null
        val hostId = o.optString("host_id")
        val host = profiles(listOf(hostId))[hostId]
        val (mCode, mText) = req(
            "GET",
            "/rest/v1/majlis_members?select=room_id,user_id,left_at&room_id=eq.$roomId&left_at=is.null&limit=500",
        )
        val listeners = if (mCode == 200) arr(mText).length() else 0
        return CouncilInfo(
            id = o.optString("id"),
            title = o.optString("title").ifEmpty { "مجلس من غير عنوان" },
            topic = o.optString("topic").takeIf { it.isNotEmpty() && it != "null" },
            hostId = hostId,
            hostName = host?.name ?: "ونس",
            hostUsername = host?.username,
            hostAvatar = host?.avatar,
            live = o.optBoolean("is_live") && o.optString("status") != "ended",
            listeners = listeners,
            visibility = o.optString("visibility").ifEmpty { "public" },
            kind = o.optString("kind").ifEmpty { "voice" },
        )
    }

    /** المجالس المفتوحة — للاختيار لما الراوت ييجي من غير معرّف. */
    fun liveRooms(limit: Int = 30): List<CouncilInfo> {
        val (code, text) = req(
            "GET",
            "/rest/v1/majlis_rooms?select=id,title,topic,host_id,is_live,status,visibility,kind" +
                "&status=neq.ended&order=created_at.desc&limit=$limit",
        )
        if (code != 200) return emptyList()
        val a = arr(text)
        val ids = ArrayList<String>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val id = o.optString("id")
            if (id.isNotEmpty()) ids.add(id)
        }
        if (ids.isEmpty()) return emptyList()
        val hostIds = ArrayList<String>()
        for (i in 0 until a.length()) {
            a.optJSONObject(i)?.optString("host_id")?.let { if (it.isNotEmpty()) hostIds.add(it) }
        }
        val people = profiles(hostIds)
        val counts = HashMap<String, Int>()
        val (mCode, mText) = req(
            "GET",
            "/rest/v1/majlis_members?select=room_id,user_id,left_at&room_id=in.(${ids.joinToString(",")})" +
                "&left_at=is.null&limit=2000",
        )
        if (mCode == 200) {
            val m = arr(mText)
            for (i in 0 until m.length()) {
                val rid = m.optJSONObject(i)?.optString("room_id").orEmpty()
                if (rid.isNotEmpty()) counts[rid] = (counts[rid] ?: 0) + 1
            }
        }
        val out = ArrayList<CouncilInfo>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val hostId = o.optString("host_id")
            val host = people[hostId]
            out.add(
                CouncilInfo(
                    id = o.optString("id"),
                    title = o.optString("title").ifEmpty { "مجلس من غير عنوان" },
                    topic = o.optString("topic").takeIf { it.isNotEmpty() && it != "null" },
                    hostId = hostId,
                    hostName = host?.name ?: "ونس",
                    hostUsername = host?.username,
                    hostAvatar = host?.avatar,
                    live = o.optBoolean("is_live") && o.optString("status") != "ended",
                    listeners = counts[o.optString("id")] ?: 0,
                    visibility = o.optString("visibility").ifEmpty { "public" },
                    kind = o.optString("kind").ifEmpty { "voice" },
                ),
            )
        }
        return out
    }

    /** المجالس اللي أنا مضيفها — لإعدادات المجلس. */
    fun hostedRooms(limit: Int = 50): List<CouncilInfo> {
        val me = myId() ?: return emptyList()
        val (code, text) = req(
            "GET",
            "/rest/v1/majlis_rooms?select=id,title,topic,host_id,is_live,status,visibility,kind" +
                "&host_id=eq.$me&order=created_at.desc&limit=$limit",
        )
        if (code != 200) return emptyList()
        val a = arr(text)
        val ids = ArrayList<String>()
        for (i in 0 until a.length()) {
            a.optJSONObject(i)?.optString("id")?.let { if (it.isNotEmpty()) ids.add(it) }
        }
        if (ids.isEmpty()) return emptyList()
        val counts = HashMap<String, Int>()
        val (mCode, mText) = req(
            "GET",
            "/rest/v1/majlis_members?select=room_id,user_id,left_at&room_id=in.(${ids.joinToString(",")})" +
                "&left_at=is.null&limit=2000",
        )
        if (mCode == 200) {
            val m = arr(mText)
            for (i in 0 until m.length()) {
                val rid = m.optJSONObject(i)?.optString("room_id").orEmpty()
                if (rid.isNotEmpty()) counts[rid] = (counts[rid] ?: 0) + 1
            }
        }
        val host = profiles(listOf(me))[me]
        val out = ArrayList<CouncilInfo>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            out.add(
                CouncilInfo(
                    id = o.optString("id"),
                    title = o.optString("title").ifEmpty { "مجلس من غير عنوان" },
                    topic = o.optString("topic").takeIf { it.isNotEmpty() && it != "null" },
                    hostId = me,
                    hostName = host?.name ?: "ونس",
                    hostUsername = host?.username,
                    hostAvatar = host?.avatar,
                    live = o.optBoolean("is_live") && o.optString("status") != "ended",
                    listeners = counts[o.optString("id")] ?: 0,
                    visibility = o.optString("visibility").ifEmpty { "public" },
                    kind = o.optString("kind").ifEmpty { "voice" },
                ),
            )
        }
        return out
    }

    /** تعديل عنوان/موضوع/خصوصية المجلس — للمضيف. */
    fun updateRoom(roomId: String, title: String, topic: String?, visibility: String): CouncilResult {
        val payload = JSONObject()
            .put("title", title)
            .put("topic", topic ?: JSONObject.NULL)
            .put("visibility", visibility)
        val (code, text) = req("PATCH", "/rest/v1/majlis_rooms?id=eq.$roomId", payload.toString(), "return=minimal")
        return result(code, text)
    }

    /** إقفال المجلس — status=ended و is_live=false. */
    fun endRoom(roomId: String): CouncilResult {
        val payload = JSONObject().put("status", "ended").put("is_live", false)
        val (code, text) = req("PATCH", "/rest/v1/majlis_rooms?id=eq.$roomId", payload.toString(), "return=minimal")
        return result(code, text)
    }

    fun members(roomId: String): List<CouncilPerson> {
        val (code, text) = req(
            "GET",
            "/rest/v1/majlis_members?select=room_id,user_id,role,left_at&room_id=eq.$roomId&left_at=is.null&limit=500",
        )
        if (code != 200) return emptyList()
        val a = arr(text)
        val ids = ArrayList<String>()
        val roles = HashMap<String, String>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val uid = o.optString("user_id")
            if (uid.isEmpty()) continue
            ids.add(uid)
            roles[uid] = o.optString("role").ifEmpty { "listener" }
        }
        val people = profiles(ids)
        return ids.map { uid ->
            val p = people[uid] ?: CouncilPerson(uid, "ونس", null, null)
            p.copy(role = roles[uid] ?: p.role)
        }
    }

    fun messages(roomId: String, limit: Int = 150): List<CouncilMessage> {
        var (code, text) = req(
            "GET",
            "/rest/v1/majlis_messages?select=id,room_id,sender_id,body,created_at" +
                "&room_id=eq.$roomId&order=created_at.asc&limit=$limit",
        )
        if (code != 200) {
            // بعض النسخ من الجدول مفيهاش created_at — نقرا من غيره بدل ما الشاشة تفضل فاضية.
            val retry = req(
                "GET",
                "/rest/v1/majlis_messages?select=id,room_id,sender_id,body&room_id=eq.$roomId&limit=$limit",
            )
            code = retry.first
            text = retry.second
        }
        if (code != 200) return emptyList()
        val a = arr(text)
        val ids = ArrayList<String>()
        for (i in 0 until a.length()) {
            a.optJSONObject(i)?.optString("sender_id")?.let { if (it.isNotEmpty()) ids.add(it) }
        }
        val people = profiles(ids)
        val me = myId()
        val out = ArrayList<CouncilMessage>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            val sender = o.optString("sender_id")
            out.add(
                CouncilMessage(
                    id = o.optString("id"),
                    body = o.optString("body"),
                    senderId = sender,
                    senderName = people[sender]?.name ?: "ونس",
                    createdAt = o.optString("created_at"),
                    mine = me != null && sender == me,
                ),
            )
        }
        return out
    }

    fun questions(roomId: String): List<CouncilQuestion> {
        val (code, text) = req(
            "GET",
            "/rest/v1/majlis_questions?select=id,room_id,author_id,body,created_at,hidden,votes,picked_at,answered_at" +
                "&room_id=eq.$roomId&order=votes.desc,created_at.asc&limit=100",
        )
        if (code != 200) return emptyList()
        val a = arr(text)
        val ids = ArrayList<String>()
        for (i in 0 until a.length()) {
            a.optJSONObject(i)?.optString("author_id")?.let { if (it.isNotEmpty()) ids.add(it) }
        }
        val people = profiles(ids)
        val out = ArrayList<CouncilQuestion>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            if (o.optBoolean("hidden")) continue
            val author = o.optString("author_id")
            out.add(
                CouncilQuestion(
                    id = o.optString("id"),
                    body = o.optString("body"),
                    authorId = author,
                    authorName = people[author]?.name ?: "ونس",
                    votes = o.optInt("votes", 0),
                    picked = o.optString("picked_at").let { it.isNotEmpty() && it != "null" },
                    answered = o.optString("answered_at").let { it.isNotEmpty() && it != "null" },
                ),
            )
        }
        return out
    }

    fun polls(roomId: String): List<CouncilPoll> {
        val (code, text) = rpc("majlis_polls_list", JSONObject().put("p_room", roomId))
        if (code != 200) return emptyList()
        val a = anyArr(text)
        val out = ArrayList<CouncilPoll>()
        for (i in 0 until a.length()) {
            val o = a.optJSONObject(i) ?: continue
            parsePoll(o)?.let { out.add(it) }
        }
        return out
    }

    private fun parsePoll(o: JSONObject): CouncilPoll? {
        val id = o.optString("id").ifEmpty { o.optString("p_poll") }
        if (id.isEmpty()) return null
        val question = o.optString("question").ifEmpty { o.optString("p_question") }
        val labels = ArrayList<String>()
        val counts = ArrayList<Int>()
        val rawOptions = o.optJSONArray("options") ?: o.optJSONArray("p_options")
        if (rawOptions != null) {
            for (i in 0 until rawOptions.length()) {
                val item = rawOptions.opt(i)
                if (item is JSONObject) {
                    labels.add(item.optString("text").ifEmpty { item.optString("label") }.ifEmpty { "—" })
                    counts.add(item.optInt("votes", 0))
                } else {
                    labels.add(item?.toString().orEmpty())
                    counts.add(0)
                }
            }
        }
        val tally = o.optJSONArray("votes") ?: o.optJSONArray("counts") ?: o.optJSONArray("tally")
        if (tally != null) {
            for (i in 0 until tally.length()) {
                if (i >= counts.size) break
                val v = tally.opt(i)
                counts[i] = when (v) {
                    is Number -> v.toInt()
                    is JSONObject -> v.optInt("votes", counts[i])
                    else -> counts[i]
                }
            }
        }
        val mineRaw = o.optInt("my_vote", o.optInt("p_idx", -1))
        val mine = if (mineRaw >= 0) mineRaw else null
        val closed = o.optBoolean("closed") || o.optBoolean("is_closed") ||
            o.optString("status") == "closed"
        return CouncilPoll(
            id = id,
            question = question.ifEmpty { "—" },
            options = labels,
            counts = counts,
            mine = mine,
            closed = closed,
        )
    }

    fun joinRequests(roomId: String): List<CouncilPerson> {
        val (code, text) = rpc("majlis_join_requests_list", JSONObject().put("p_room", roomId))
        val ids = ArrayList<String>()
        if (code == 200) {
            val a = anyArr(text)
            for (i in 0 until a.length()) {
                val o = a.optJSONObject(i) ?: continue
                val uid = o.optString("user_id").ifEmpty { o.optString("p_user") }
                if (uid.isNotEmpty()) ids.add(uid)
            }
        }
        if (ids.isEmpty()) {
            val (tCode, tText) = req(
                "GET",
                "/rest/v1/majlis_requests?select=id,room_id,user_id,status" +
                    "&room_id=eq.$roomId&status=eq.pending&limit=100",
            )
            if (tCode == 200) {
                val a = arr(tText)
                for (i in 0 until a.length()) {
                    val uid = a.optJSONObject(i)?.optString("user_id").orEmpty()
                    if (uid.isNotEmpty()) ids.add(uid)
                }
            }
        }
        val people = profiles(ids)
        return ids.distinct().map { people[it] ?: CouncilPerson(it, "ونس", null, null) }
    }

    /** طلب التحدث بتاعي: (id, status) أو null لو مفيش طلب. */
    fun mySpeakRequest(roomId: String): Pair<String, String>? {
        val me = myId() ?: return null
        val (code, text) = req(
            "GET",
            "/rest/v1/majlis_speaking_requests?select=id,room_id,user_id,status,responded_at" +
                "&room_id=eq.$roomId&user_id=eq.$me&limit=1",
        )
        if (code != 200) return null
        val o = arr(text).optJSONObject(0) ?: return null
        val id = o.optString("id")
        if (id.isEmpty()) return null
        return id to o.optString("status").ifEmpty { "pending" }
    }

    // ---------------------------------------------------------------- كتابة

    fun join(roomId: String): CouncilResult {
        val (code, text) = rpc("join_room", JSONObject().put("p_room", roomId))
        return result(code, text)
    }

    fun leave(roomId: String): CouncilResult {
        val (code, text) = rpc("leave_room", JSONObject().put("p_room", roomId))
        return result(code, text)
    }

    fun ask(roomId: String, body: String): CouncilResult {
        val params = JSONObject().put("p_room", roomId).put("p_body", body)
        val (code, text) = rpc("ask_question", params)
        return result(code, text)
    }

    fun voteQuestion(questionId: String): CouncilResult {
        val (code, text) = rpc("vote_question", JSONObject().put("p_question", questionId))
        return result(code, text)
    }

    fun pickQuestion(questionId: String, on: Boolean): CouncilResult {
        val params = JSONObject().put("p_question", questionId).put("p_on", on)
        val (code, text) = rpc("pick_question", params)
        return result(code, text)
    }

    fun finishQuestion(questionId: String, hide: Boolean): CouncilResult {
        val params = JSONObject().put("p_question", questionId).put("p_hide", hide)
        val (code, text) = rpc("finish_question", params)
        return result(code, text)
    }

    fun pollCreate(roomId: String, question: String, options: List<String>, multi: Boolean): CouncilResult {
        val opts = JSONArray()
        options.forEach { opts.put(it) }
        val params = JSONObject()
            .put("p_room", roomId)
            .put("p_question", question)
            .put("p_options", opts)
            .put("p_multi", multi)
        val (code, text) = rpc("majlis_poll_create", params)
        return result(code, text)
    }

    fun pollVote(pollId: String, index: Int): CouncilResult {
        val params = JSONObject().put("p_poll", pollId).put("p_idx", index)
        val (code, text) = rpc("majlis_poll_vote", params)
        return result(code, text)
    }

    fun pollClose(pollId: String): CouncilResult {
        val (code, text) = rpc("majlis_poll_close", JSONObject().put("p_poll", pollId))
        return result(code, text)
    }

    fun joinDecide(roomId: String, userId: String, approve: Boolean): CouncilResult {
        val params = JSONObject()
            .put("p_room", roomId)
            .put("p_user", userId)
            .put("p_approve", approve)
        val (code, text) = rpc("majlis_join_decide", params)
        return result(code, text)
    }

    fun inviteToRoom(roomId: String, targetId: String): CouncilResult {
        val params = JSONObject().put("p_room", roomId).put("p_target", targetId)
        val (code, text) = rpc("invite_to_room", params)
        return result(code, text)
    }

    /** رسالة في الغرفة — مفيش RPC ليها، الجدول مباشر (زي ما الـRN كان بيعمل). */
    fun sendMessage(roomId: String, body: String): CouncilResult {
        val me = myId() ?: return CouncilResult(false, StringsC.t("council.sessionEnded"))
        val payload = JSONObject()
            .put("room_id", roomId)
            .put("sender_id", me)
            .put("body", body)
        val (code, text) = req("POST", "/rest/v1/majlis_messages", payload.toString(), "return=minimal")
        return result(code, text)
    }

    /** طلب التحدث — صف في majlis_speaking_requests بحالة pending. */
    fun requestSpeak(roomId: String): CouncilResult {
        val me = myId() ?: return CouncilResult(false, StringsC.t("council.sessionEnded"))
        val payload = JSONObject()
            .put("room_id", roomId)
            .put("user_id", me)
            .put("status", "pending")
        val (code, text) = req("POST", "/rest/v1/majlis_speaking_requests", payload.toString(), "return=minimal")
        return result(code, text)
    }

    /** تنزيل الإيد — بنشيل صف الطلب بتاعي. */
    fun cancelSpeak(requestId: String): CouncilResult {
        val (code, text) = req("DELETE", "/rest/v1/majlis_speaking_requests?id=eq.$requestId")
        return result(code, text)
    }
}
