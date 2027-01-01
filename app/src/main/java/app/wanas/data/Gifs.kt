package app.wanas.data

import app.wanas.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * منتقي GIF حقيقي من Giphy — المكافئ لـ`components/gif-picker.tsx`.
 *
 * المفتاح بييجي من نسخة البناء (GIPHY_API_KEY) ومش بيتكتب في الكود ولا في الريبو،
 * ولو مش موجود بنقول للمستخدم كده بوضوح بدل ما نعرض صور وهمية.
 */
data class Gif(val id: String, val title: String, val preview: String, val url: String)

object Gifs {
    /** نفس رقم RN بالحرف. */
    const val LIMIT = 24
    const val RATING = "pg-13"
    const val LANG = "ar"

    const val NO_KEY = "مفتاح GIF مش مضبوط في نسخة البناء دي. اضبط GIPHY_API_KEY وابني نسخة جديدة."
    const val OFFLINE = "تعذّر الاتصال بخدمة GIF"
    const val EMPTY = "مفيش نتائج."

    fun key(): String = BuildConfig.GIPHY_API_KEY

    /** نفس الـendpoint بتاع RN: trending من غير كلمة، search بكلمة. */
    fun endpoint(query: String, offset: Int, key: String): String {
        val q = query.trim()
        val base = if (q.isEmpty()) "https://api.giphy.com/v1/gifs/trending" else "https://api.giphy.com/v1/gifs/search"
        val sb = StringBuilder(base)
        sb.append("?api_key=").append(enc(key))
        sb.append("&limit=").append(LIMIT)
        sb.append("&offset=").append(offset)
        sb.append("&rating=").append(RATING)
        sb.append("&lang=").append(LANG)
        if (q.isNotEmpty()) sb.append("&q=").append(enc(q))
        return sb.toString()
    }

    private fun enc(s: String): String = java.net.URLEncoder.encode(s, "UTF-8")

    /** نفس ترتيب RN: المعاينة fixed_width ← downsized_medium ← original، والرابط medium ← original ← fixed. */
    fun parse(json: String): List<Gif> {
        val arr = runCatching { JSONObject(json).optJSONArray("data") }.getOrNull() ?: return emptyList()
        val out = ArrayList<Gif>()
        for (i in 0 until arr.length()) {
            val g = arr.optJSONObject(i) ?: continue
            val images = g.optJSONObject("images")
            val fixed = images?.optJSONObject("fixed_width")?.optString("url").orEmpty()
            val medium = images?.optJSONObject("downsized_medium")?.optString("url").orEmpty()
            val original = images?.optJSONObject("original")?.optString("url").orEmpty()
            val preview = listOf(fixed, medium, original).firstOrNull { it.isNotEmpty() }.orEmpty()
            val url = listOf(medium, original, fixed).firstOrNull { it.isNotEmpty() }.orEmpty()
            if (url.isEmpty()) continue
            out.add(
                Gif(
                    id = g.optString("id"),
                    title = g.optString("title").ifEmpty { "GIF" },
                    preview = preview,
                    url = url,
                ),
            )
        }
        return out
    }

    /** نتيجة الصفحة: صور أو خطأ بالعربي، زي `{ gifs, error }` في RN. */
    data class Page(val gifs: List<Gif>, val error: String?)

    suspend fun fetch(
        client: OkHttpClient,
        query: String,
        offset: Int = 0,
        key: String = key(),
    ): Page {
        if (key.isEmpty()) return Page(emptyList(), NO_KEY)
        return withContext(Dispatchers.IO) {
            runCatching {
                client.newCall(Request.Builder().url(endpoint(query, offset, key)).build()).execute().use { res ->
                    if (!res.isSuccessful) {
                        Page(emptyList(), "خدمة GIF ردت بخطأ (${res.code})")
                    } else {
                        Page(parse(res.body?.string().orEmpty()), null)
                    }
                }
            }.getOrElse { Page(emptyList(), it.message ?: OFFLINE) }
        }
    }
}
