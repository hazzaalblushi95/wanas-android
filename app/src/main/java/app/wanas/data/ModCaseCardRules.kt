package app.wanas.data

/**
 * بند ٦٣ — قواعد كارت حالة الإشراف التلقائي، منقولة من `components/mod-case-card.tsx`:
 * النوع · الحالة · الفئة · الاعتراض · ثقة النموذج · الأزرار اللي تظهر لكل حالة · التمويه.
 */
object ModCaseCardRules {

    val KIND = mapOf("post" to "منشور", "story" to "لقطة", "public_story" to "كليب")

    val STATE = mapOf(
        "hidden" to "مخفي (من غير حظر)",
        "banned" to "مخفي + حظر",
        "review" to "حظر لحد المراجعة",
        "skipped" to "ما اتفحصش",
        "restored" to "اترجّع",
        "upheld" to "اتثبّت",
    )

    val CATEGORY = mapOf(
        "explicit_sexual" to "محتوى جنسي صريح",
        "suggestive" to "إيحاء",
        "graphic_violence" to "عنف صادم",
        "text" to "نص مسيء",
    )

    val APPEAL = mapOf(
        "pending" to "فيه اعتراض",
        "accepted" to "الاعتراض اتقبل",
        "rejected" to "الاعتراض اترفض",
    )

    val CONFIDENCE = mapOf("high" to "عالية", "medium" to "متوسطة", "low" to "قليلة")

    const val RESTORE = "restore"
    const val UPHOLD = "uphold"
    const val UNBAN = "unban"

    /** عنوان الكارت: «النوع · الاسم» — زي RN. */
    fun title(kind: String?, name: String): String = (KIND[kind] ?: kind ?: "حالة") + " · " + name

    /** السطر الوصفي: الحالة · الفئة · ثقة النموذج (لو موجودة). */
    fun meta(state: String?, category: String?, confidence: String?): String {
        val s = STATE[state] ?: state ?: "—"
        val c = CATEGORY[category ?: ""] ?: category ?: "—"
        val conf = confidence?.let { CONFIDENCE[it] ?: it }
        return if (conf == null) "$s · $c" else "$s · $c · ثقة $conf"
    }

    /** «مخفي/محظور/مراجعة» = الحالة المفتوحة اللي ليها قرار. */
    fun isOpen(state: String?): Boolean = state == "hidden" || state == "banned" || state == "review"

    /** الأزرار اللي تظهر للحالة دي — نفس شروط RN بالحرف. */
    fun actions(state: String?): List<String> {
        val out = ArrayList<String>()
        if (isOpen(state) || state == "skipped") out += RESTORE
        if (isOpen(state)) out += UPHOLD
        if (state == "banned" || state == "review") out += UNBAN
        return out
    }

    /** تمويه المعاينة: ٤٠ لحد ما تتكشف، وصفر بعدها. */
    fun blur(reveal: Boolean): Float = if (reveal) 0f else 40f

    /** سطر الاعتراض — فاضي لو مفيش اعتراض. */
    fun appeal(state: String?, text: String?): String? {
        if (state == null || state == "none") return null
        val head = APPEAL[state] ?: return null
        return if (text.isNullOrBlank()) head else "$head: $text"
    }

    /** اسم الزرار بالعربي. */
    fun actionLabel(action: String): String = when (action) {
        RESTORE -> "رجّع المحتوى"
        UPHOLD -> "ثبّت القرار"
        UNBAN -> "ارفع الحظر"
        else -> action
    }
}
