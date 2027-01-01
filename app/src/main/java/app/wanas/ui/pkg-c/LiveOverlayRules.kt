package app.wanas.ui.pkg_c

import app.wanas.data.LiveReactions
import org.json.JSONObject

/**
 * بند ٥٦ — قواعد طبقة التفاعل فوق البث، المكافئ لـ`components/live-overlay.tsx`:
 * نبضة `live_ping` كل ١٢ ثانية بترجّع عدد المشاهدين والقلوب وحالة التعليقات/التفاعلات/الضيوف،
 * والتعليقات بتتجمّع من غير تكرار وبسقف ٨٠ سطر، وسطور «دخل البث / خرج من البث» للنظام.
 */
data class LivePing(
    val status: String? = null,
    val viewers: Int? = null,
    val likes: Int? = null,
    val comments: Boolean? = null,
    val reactions: Boolean? = null,
    val guests: Boolean? = null,
)

data class LiveCommentRow(val id: String, val userId: String, val kind: String, val body: String?)

object LiveOverlayRules {
    const val PING_MS = 12_000L
    const val COMMENTS_MS = 6_000L
    const val MAX_ROWS = 80

    fun parsePing(body: String): LivePing? {
        val o = runCatching { JSONObject(body) }.getOrNull() ?: return null
        fun boolOrNull(k: String): Boolean? = if (o.has(k) && !o.isNull(k)) o.optBoolean(k) else null
        fun intOrNull(k: String): Int? = if (o.has(k) && !o.isNull(k)) o.optInt(k) else null
        val status = o.optString("status").takeIf { it.isNotEmpty() && it != "null" }
        return LivePing(
            status = status,
            viewers = intOrNull("viewers"),
            likes = intOrNull("likes"),
            comments = boolOrNull("comments"),
            reactions = boolOrNull("reactions"),
            guests = boolOrNull("guests"),
        )
    }

    fun ended(p: LivePing?): Boolean = p?.status == "ended" || p?.status == "gone"

    /** التعليقات: الجديد بس، مرتبة بالوقت، وبسقف ٨٠ — زي addRows في RN. */
    fun mergeRows(
        current: List<LiveCommentRow>,
        incoming: List<LiveCommentRow>,
        seen: MutableSet<String>,
    ): List<LiveCommentRow> {
        val fresh = incoming.filter { seen.add(it.id) }
        if (fresh.isEmpty()) return current
        return (current + fresh).takeLast(MAX_ROWS)
    }

    /** سطر النظام: «{اسم} دخل البث» أو «{اسم} خرج من البث». */
    fun systemLine(kind: String, name: String): String? = when (kind) {
        "join" -> name + " دخل البث"
        "leave" -> name + " خرج من البث"
        else -> null
    }

    fun isComment(kind: String): Boolean = kind == "comment"

    /** تفاعل مسموح؟ لو المضيف قافل التفاعلات مفيش بعت. */
    fun canReact(flags: GuestFlags): Boolean = flags.reactions

    /** أنواع التفاعل اللي بتظهر كأزرار — نفس الأربعة. */
    fun reactionKinds(): List<String> = LiveReactions.KINDS
}
