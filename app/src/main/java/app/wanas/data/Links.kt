package app.wanas.data

/**
 * بند ٢٨٨ — روابط ونس، نفس `lib/links.ts` في RN بالحرف:
 * - رابط ويب حقيقي للمشاركة (wanas.surge.sh) + الدومين القديم لسه شغال.
 * - رابط التطبيق `wanas://…`.
 * - نص المشاركة: مقتطف + رابط الويب + رابط التطبيق.
 */
object Links {
    const val WEB_BASE = "https://wanas.surge.sh"
    const val LEGACY_WEB_BASE = "https://aiproaz2026-jpg.github.io"

    /** /u/<username> للبروفايل، وأي مسار تاني زي ما هو. */
    fun webLink(path: String, username: String? = null): String {
        if (path.startsWith("/user/") && !username.isNullOrBlank()) {
            return WEB_BASE + "/u/" + android.net.Uri.encode(username)
        }
        val clean = if (path.startsWith("/")) path else "/$path"
        return WEB_BASE + clean
    }

    fun appLink(path: String): String = "wanas://" + path.removePrefix("/")

    /** نص المشاركة زي RN: مقتطف (١٢٠ حرف) + رابط الويب + رابط التطبيق. */
    fun shareText(path: String, snippet: String? = null, username: String? = null): String {
        val s = if (snippet.isNullOrBlank()) "" else snippet.take(120) + "\n"
        return s + webLink(path, username) + "\nلو معاك تطبيق ونس: " + appLink(path)
    }

    fun postPath(postId: String): String = "/post/" + postId

    fun profilePath(userId: String, username: String?): String =
        if (!username.isNullOrBlank()) "/u/" + username else "/user/" + userId
}
