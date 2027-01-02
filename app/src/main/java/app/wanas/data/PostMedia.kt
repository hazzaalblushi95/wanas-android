package app.wanas.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * عنصر ميديا في منشور — نفس عقد `posts.media` في تطبيق RN بالحرف:
 * `[{url, type, w?, h?, dur?}]`، وأول عنصر بيتكرر في `media_url`/`media_type`
 * عشان أي نسخة قديمة من التطبيق تفضل شغالة.
 *
 * ممنوع أي ضغط أو تصغير: الملف بيترفع بالبايت زي ما هو (أمر عبدالله).
 */
data class PostMedia(
    /** مسار التخزين زي ما هو مخزّن في posts.media_url (بكت chat-media = مسار من غير بادئة). */
    val url: String,
    val type: String,
    val w: Int? = null,
    val h: Int? = null,
    val dur: Int? = null,
    /** وسوم الأشخاص على العنصر (بند ٧٧) — نفس `item.tags` في RN. */
    val tags: List<TaggedPerson> = emptyList(),
) {
    fun toJson(): JSONObject = JSONObject()
        .put("url", url)
        .put("type", type)
        .apply {
            w?.let { put("w", it) }
            h?.let { put("h", it) }
            dur?.let { put("dur", it) }
            if (tags.isNotEmpty()) {
                put(
                    "tags",
                    JSONArray().apply {
                        tags.forEach { t ->
                            put(
                                JSONObject()
                                    .put("id", t.id)
                                    .put("username", t.username)
                                    .apply {
                                        t.name?.let { n -> put("name", n) }
                                        t.avatar?.let { a -> put("avatar", a) }
                                    },
                            )
                        }
                    },
                )
            }
        }

    companion object {
        /** أقصى عدد عناصر في منشور واحد — نفس MAX_POST_MEDIA في RN. */
        const val MAX = 20

        fun fromJson(o: JSONObject): PostMedia? {
            val url = o.optString("url").trim()
            if (url.isEmpty()) return null
            val t = o.optString("type").lowercase()
            val type = when {
                t.startsWith("video") -> "video"
                t.startsWith("image") || t == "photo" -> "image"
                else -> return null
            }
            val tagsArr = o.optJSONArray("tags")
            val tags = ArrayList<TaggedPerson>()
            if (tagsArr != null) {
                for (i in 0 until tagsArr.length()) {
                    val t = tagsArr.optJSONObject(i) ?: continue
                    val id = t.optString("id")
                    val username = t.optString("username")
                    if (id.isEmpty() || username.isEmpty()) continue
                    tags += TaggedPerson(
                        id = id,
                        username = username,
                        name = t.optString("name").takeIf { n -> n.isNotEmpty() && n != "null" },
                        avatar = t.optString("avatar").takeIf { a -> a.isNotEmpty() && a != "null" },
                    )
                }
            }
            return PostMedia(
                url = url,
                type = type,
                w = o.optInt("w", 0).takeIf { it > 0 },
                h = o.optInt("h", 0).takeIf { it > 0 },
                dur = o.optInt("dur", 0).takeIf { it > 0 },
                tags = tags,
            )
        }

        fun listFromJson(raw: String?): List<PostMedia> {
            if (raw.isNullOrBlank() || raw == "null") return emptyList()
            return try {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { fromJson(arr.optJSONObject(it) ?: JSONObject()) }.take(MAX)
            } catch (t: Throwable) {
                emptyList()
            }
        }

        fun toJsonArray(items: List<PostMedia>): String {
            val arr = JSONArray()
            items.take(MAX).forEach { arr.put(it.toJson()) }
            return arr.toString()
        }
    }
}
