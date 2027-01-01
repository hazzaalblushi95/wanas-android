package app.wanas.data

/**
 * بند ٦٠ — اقتراحات المنشن، المكافئ لـ`components/mention-suggest.tsx`:
 * أول ما تكتب `@` بتظهر حروف (أ–ي + A–Z)، واختيار حرف بيجيب الأسماء اللي بتبدأ بيه
 * (اليوزر نيم أو الاسم الظاهر)، ولو كتبت بعد @ كام حرف النتائج بتتفلتر فورًا.
 */
data class MentionUser(val id: String, val username: String, val displayName: String?)

object Mentions {
    val AR_LETTERS: List<String> = "ابتثجحخدذرزسشصضطظعغفقكلمنهوي".map { it.toString() }
    val EN_LETTERS: List<String> = ('A'..'Z').map { it.toString() }
    const val LIMIT = 8
    const val DEBOUNCE_MS = 220L

    /** نفس escapeLike في RN: بيهرّب \ و% و_ وبيشيل , ( ) " */
    fun escapeLike(v: String): String =
        v.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
            .replace(",", "").replace("(", "").replace(")", "").replace("\"", "")

    /** النص اللي بعد آخر @ في المسودة، أو null لو مفيش منشن شغال. */
    fun activeQuery(text: String): String? {
        val at = text.lastIndexOf('@')
        if (at < 0) return null
        // لازم @ تكون في أول النص أو قبلها مسافة/سطر جديد
        if (at > 0) {
            val before = text[at - 1]
            if (!before.isWhitespace()) return null
        }
        val tail = text.substring(at + 1)
        if (tail.contains('\n')) return null
        return tail
    }

    /** هل الاقتراحات تظهر؟ (بعد @ مباشرة، أو فيه حرف/كلمة) */
    fun visible(text: String): Boolean = activeQuery(text) != null

    /** النص اللي بيتحط مكان المؤشر زي mentionToken في RN. */
    fun token(u: MentionUser): String = "@" + u.username + " "

    /** بيستبدل آخر @query بالمنشن الكامل. */
    fun applyMention(text: String, u: MentionUser): String {
        val at = text.lastIndexOf('@')
        if (at < 0) return text + token(u)
        return text.substring(0, at) + token(u)
    }

    fun displayName(u: MentionUser): String = u.displayName?.takeIf { it.isNotBlank() } ?: u.username

    fun initial(u: MentionUser): String = displayName(u).take(1)
}
