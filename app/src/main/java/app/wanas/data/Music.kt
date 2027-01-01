package app.wanas.data

import org.json.JSONObject

/** مقطع موسيقى مختار — نفس `MusicMeta` في RN بالحرف (بيتخزن في posts.music). */
data class MusicMeta(
    val id: String? = null,
    val title: String,
    val artist: String? = null,
    val preview: String,
    val artwork: String? = null,
)

/** JSON للمقطع زي ما بيتخزن في posts.music — نفس عقد RN. */
fun MusicMeta.toMusicJson(): JSONObject = JSONObject().apply {
    id?.let { put("id", it) }
    put("title", title)
    artist?.let { put("artist", it) }
    put("preview", preview)
    artwork?.let { put("artwork", it) }
}

/** قراءة المقطع من posts.music — بترجع null لو مفيش معاينة (مش مقطع). */
fun musicFromJson(o: JSONObject?): MusicMeta? {
    if (o == null) return null
    val preview = o.optString("preview")
    val title = o.optString("title")
    if (preview.isEmpty() || title.isEmpty()) return null
    return MusicMeta(
        id = o.optString("id").ifEmpty { null },
        title = title,
        artist = o.optString("artist").ifEmpty { null },
        preview = preview,
        artwork = o.optString("artwork").ifEmpty { null },
    )
}
