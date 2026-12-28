package app.wanas.data

/**
 * فلاتر «منشوراتي» — الكل / صور / فيديو / كتابة + بحث في النص.
 * كانت مكتوبة جوه الشاشة ومش مغطّاة بأي اختبار، فطلعناها هنا عشان تتقاس.
 */
object PostFilters {

    val KINDS = listOf("all", "image", "video", "text")

    fun byKind(posts: List<FeedPost>, kind: String, query: String): List<FeedPost> = posts.filter { p ->
        val byTab = when (kind) {
            "image" -> p.mediaType == "image"
            "video" -> p.mediaType == "video"
            "text" -> p.mediaType == null
            else -> true
        }
        byTab && (query.isBlank() || p.body.contains(query, ignoreCase = true))
    }
}
