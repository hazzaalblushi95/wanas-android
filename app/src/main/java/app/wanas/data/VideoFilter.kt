package app.wanas.data

/**
 * تصنيفات الفيديو + فلترة التبويب — نسخة Kotlin من `rn/lib/video-category.ts`.
 *
 * التصنيف جاي من عمود `posts.category` (معناه بس لما `media_type = 'video'`).
 * `null` = فيديو قديم مش مصنّف، وبيظهر في «الكل» بس.
 */
object VideoFilter {

    /** نفس القايمة في RN بالحرف والترتيب. */
    val CATEGORIES: List<Pair<String, String>> = listOf(
        "religious" to "ديني",
        "funny" to "مضحك",
        "cooking" to "طبخ",
        "culture" to "ثقافة",
        "sports" to "رياضة",
        "arts" to "فنون",
        "drawing" to "رسم",
        "other" to "أخرى",
    )

    fun labelOf(key: String): String = CATEGORIES.firstOrNull { it.first == key }?.second ?: key

    /**
     * الفلترة اللي الشاشة بتستخدمها: تصنيف (أو «الكل») + نص بحث في النص أو اسم الصاحب.
     * البحث مش حساس لحالة الحروف للاتيني، وبيتجاهل المسافات الزايدة.
     */
    fun apply(posts: List<FeedPost>, category: String?, query: String): List<FeedPost> {
        val q = query.trim()
        return posts.filter { p ->
            val byCat = category.isNullOrEmpty() || category == "all" || p.category == category
            val byText = q.isEmpty() ||
                p.body.contains(q, ignoreCase = true) ||
                p.authorName.contains(q, ignoreCase = true) ||
                (p.authorUsername?.contains(q, ignoreCase = true) == true)
            byCat && byText
        }
    }
}
