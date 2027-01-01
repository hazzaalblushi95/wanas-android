package app.wanas.data

import org.json.JSONArray
import org.json.JSONObject

data class FeedPost(
    val id: String,
    val authorName: String,
    val authorUsername: String?,
    val verified: Boolean,
    val tone: String? = null,
    /** صاحب البوست — محتاجه للهدايا (recipient_id). */
    val authorId: String = "",
    val body: String,
    val mediaType: String?,
    val mediaPath: String?,
    val mediaUrl: String?,
    val likes: Int,
    val comments: Int,
    val createdAt: String?,
    val sharedPostId: String? = null,
    val shared: FeedPost? = null,
    /** كل عناصر الميديا (كاروسيل) — نفس posts.media في RN. */
    val media: List<PostMedia> = emptyList(),
    /** نفس العناصر بعد التوقيع، بنفس الترتيب. */
    val mediaUrls: List<String> = emptyList(),
    /** جودات الفيديو (posts.music.rd) — مسارات خام قبل التوقيع. */
    val renditions: VideoRenditions? = null,
    /** نفس المسارات بعد التوقيع. */
    val renditionUrls: VideoRenditions? = null,
    /** غلاف الفيديو (posts.music.vc) — مسار خام ثم موقّع. */
    val coverPath: String? = null,
    val coverUrl: String? = null,
    /** عدّاد المشاهدات (posts.views_count) — بيظهر في تبويب الفيديو زي RN. */
    val views: Int = 0,
    /** تصنيف الفيديو (posts.category) — معناة بس لما media_type = video. */
    val category: String? = null,
    /** المقطع الموسيقي المختار (posts.music) — نفس MusicChip في RN. */
    val music: MusicMeta? = null,
)

internal const val FEED_SELECT =
    "id,author_id,body,media_type,media_url,media,music,created_at,likes_count,comments_count,views_count,category,shared_post_id," +
        "profiles!posts_author_id_fkey(username,display_name,is_verified,verification_tone)"

internal fun parsePost(o: JSONObject): FeedPost {
    val profile = o.optJSONObject("profiles")
    val display = profile?.optString("display_name").orEmpty()
    val username = profile?.optString("username").orEmpty()
    // types معروفة بس — أي قيمة تانية (زي "text") معناها مفيش مرفق
    val mediaType = o.optString("media_type").ifEmpty { null }
        ?.takeIf { it.lowercase() in setOf("image", "video", "audio", "file", "pdf", "gif") }
    val mediaUrl = o.optString("media_url").ifEmpty { null }
    return FeedPost(
        id = o.optString("id"),
        authorName = display.ifEmpty { username.ifEmpty { "ونس" } },
        authorUsername = username.ifEmpty { null },
        verified = profile?.optBoolean("is_verified") == true,
        tone = profile?.optString("verification_tone")?.takeIf { it.isNotEmpty() && it != "null" },
        authorId = o.optString("author_id"),
        body = o.optString("body"),
        mediaType = mediaType,
        mediaPath = mediaUrl,
        mediaUrl = null,
        likes = o.optInt("likes_count"),
        comments = o.optInt("comments_count"),
        createdAt = o.optString("created_at").ifEmpty { null },
        sharedPostId = o.optString("shared_post_id").let { if (it.isEmpty() || it == "null") null else it },
        renditions = VideoRenditions.fromMusic(o.optJSONObject("music")),
        coverPath = VideoRenditions.coverFromMusic(o.optJSONObject("music")),
        media = PostMedia.listFromJson(
            when (val raw = o.opt("media")) {
                is JSONArray -> raw.toString()
                is String -> raw
                else -> null
            },
        ),
        views = o.optInt("views_count"),
        category = o.optString("category").ifEmpty { null },
        music = musicFromJson(o.optJSONObject("music")),

    )
}
