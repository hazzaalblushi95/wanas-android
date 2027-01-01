package app.wanas.data

/**
 * بند ٥٧ — تفاعلات اللايف: نفس منطق `live-room-html.ts` + الشاشة في RN.
 * أربع أنواع بس (قلب · نار · نجمة · برق)، وأي نوع تاني بيبقى قلب،
 * والضغطات بتتجمّع في نافذة ١٢٠٠ مللي وبعدها بتتبعت مرة واحدة لكل نوع
 * عن طريق `live_react` بـ p_kind و p_n.
 */
object LiveReactions {
    val KINDS = listOf("heart", "fire", "star", "bolt")
    const val BATCH_MS = 1200L

    fun normalize(kind: String?): String = if (kind != null && kind in KINDS) kind else "heart"

    /** المجمّع: بيعدّ الضغطات ويطلّع دفعة واحدة عند الـflush. */
    class Batch(private val windowMs: Long = BATCH_MS) {
        private val counts = LinkedHashMap<String, Int>()
        private var openedAt = 0L
        private var open = false

        fun add(kind: String?, nowMs: Long): Boolean {
            val k = normalize(kind)
            counts[k] = (counts[k] ?: 0) + 1
            if (!open) {
                open = true
                openedAt = nowMs
                return true // لازم نبدأ تايمر
            }
            return false
        }

        fun isOpen(): Boolean = open

        fun dueAt(): Long = openedAt + windowMs

        fun ready(nowMs: Long): Boolean = open && nowMs - openedAt >= windowMs

        /** بيطلّع الدفعة ويفضّي المجمّع. */
        fun flush(): List<Pair<String, Int>> {
            val out = counts.toList()
            counts.clear()
            open = false
            openedAt = 0L
            return out
        }

        fun size(): Int = counts.size
    }

    /** سطر الـRPC زي RN بالحرف. */
    fun reactBody(kind: String, n: Int): Map<String, Any> =
        mapOf("p_kind" to normalize(kind), "p_n" to n)

    /** ألوان الفقاعات — نفس ترتيب RN. */
    fun glyph(kind: String): String = when (normalize(kind)) {
        "fire" -> "\uD83D\uDD25"
        "star" -> "\u2B50"
        "bolt" -> "\u26A1"
        else -> "\u2764\uFE0F"
    }
}
