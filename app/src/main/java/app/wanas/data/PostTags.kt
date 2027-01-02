package app.wanas.data

/**
 * بند ٧٧ — وسوم الأشخاص على ميديا المنشور، منقول من `components/post-tags.tsx`:
 * شيب صغير فوق الصورة/الفيديو (مش دبوس على الوش) بيفتح كارت حساب،
 * وورقة اختيار الناس للوسم (بحث + اختيار متعدد).
 */
data class TaggedPerson(
    val id: String,
    val username: String,
    val name: String? = null,
    val avatar: String? = null,
)

/** أرقام كارت الحساب. */
data class TagStats(val posts: Int?, val followers: Int?, val following: Int?)

object PostTagsRules {

    const val SHEET_TITLE = "وسم أشخاص على العنصر ده"
    const val SEARCH_HINT = "ابحث بالاسم أو اليوزرنيم"
    const val EMPTY = "مفيش نتايج"
    const val DONE_EMPTY = "اختار حد الأول"
    const val PROFILE_TITLE = "عرض البروفايل كامل"
    const val PROFILE_SUB = "منشوراتها ومتابعينها وكل حاجة عنها"
    const val FOLLOW = "متابعة"
    const val FOLLOWING = "متابَع"
    const val MESSAGE = "رسالة"
    const val STAT_POST = "منشور"
    const val STAT_FOLLOWERS = "متابع"
    const val STAT_FOLLOWING = "يتابع"
    const val MAX_ROWS = 30

    /** الاسم اللي بيتكتب على الشيب: الاسم الظاهر وإلا اليوزرنيم. */
    fun chipLabel(p: TaggedPerson): String = p.name?.takeIf { it.isNotBlank() } ?: p.username

    /** أول حرف للأفاتار البديل. */
    fun initial(p: TaggedPerson): String = chipLabel(p).take(1)

    /** «+N» لما فيه ناس زيادة على الشيب. */
    fun moreLabel(extra: Int?): String? = if (extra != null && extra > 0) "+" + extra else null

    /** سطر اليوزرنيم في الكارت. */
    fun userLine(username: String): String = "@" + username

    fun followLabel(following: Boolean): String = if (following) FOLLOWING else FOLLOW

    /** قيمة عدّاد: «—» لو لسه مجابتش. */
    fun statValue(v: Int?): String = if (v == null) "—" else v.toString()

    /** نص زرار الورقة: «وسم N» أو «اختار حد الأول». */
    fun doneLabel(pickedCount: Int): String =
        if (pickedCount > 0) "وسم " + pickedCount else DONE_EMPTY

    /** تصفية نتايج البحث: الاسم/اليوزرنيم، وبعدين المسموح ليك توسمه، وبعدين اللي متوسم قبل كده. */
    fun filterRows(
        rows: List<TaggedPerson>,
        query: String,
        already: List<String>,
        allowed: Set<String>? = null,
    ): List<TaggedPerson> {
        val q = query.trim().lowercase()
        return rows
            .filter { q.isEmpty() || it.username.lowercase().contains(q) || (it.name ?: "").lowercase().contains(q) }
            .filter { allowed == null || allowed.contains(it.id) }
            .filter { !already.contains(it.id) }
            .take(MAX_ROWS)
    }

    /** ضغط على شخص: بيتضاف أو بيتشال. */
    fun toggle(picked: List<TaggedPerson>, person: TaggedPerson): List<TaggedPerson> =
        if (picked.any { it.id == person.id }) picked.filter { it.id != person.id } else picked + person

    /** الشيب بيظهر بس لو فيه وسم واحد على الأقل. */
    fun chipVisible(tags: List<TaggedPerson>): Boolean = tags.isNotEmpty()

    /** هل نعرض أزرار المتابعة/الرسالة؟ مش على حسابك. */
    fun showActions(meId: String?, personId: String): Boolean = meId != personId
}
