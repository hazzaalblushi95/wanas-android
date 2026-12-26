package app.wanas.data

import android.net.Uri

/**
 * الروابط العميقة (بند ٢٨٨): wanas://post/<id> · wanas://u/<username>
 * وكمان روابط الويب https://wanas.app/p/<id> و /u/<username>.
 *
 * الرابط بيتخزّن هنا لحد ما الواجهة تبقى جاهزة، وبعدها بتفتح الشاشة المطلوبة.
 */
object DeepLinks {

    const val TAG = "WanasDeepLink"

    /** post:<id> أو profile:<username> — null لو مفيش رابط معلّق. */
    var pending: String? = null
        private set

    fun parse(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val uri = try {
            Uri.parse(raw)
        } catch (t: Throwable) {
            return null
        }
        val scheme = uri.scheme?.lowercase().orEmpty()
        val segments = uri.pathSegments.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }
        val host = uri.host?.lowercase().orEmpty()
        return when {
            // wanas://post/<id>
            scheme == "wanas" && host == "post" && segments.isNotEmpty() -> "post:" + segments[0]
            // wanas://u/<username>
            scheme == "wanas" && host == "u" && segments.isNotEmpty() -> "profile:" + segments[0]
            // روابط الويب: wanas.app (القديم) + دومينات المشاركة الحقيقية (wanas.surge.sh و github.io)
            (scheme == "https" || scheme == "http") && isShareHost(host) &&
                segments.size >= 2 && (segments[0] == "p" || segments[0] == "post") ->
                "post:" + segments[1]
            (scheme == "https" || scheme == "http") && isShareHost(host) &&
                segments.size >= 2 && segments[0] == "u" -> "profile:" + segments[1]
            (scheme == "https" || scheme == "http") && isShareHost(host) &&
                segments.size >= 2 && segments[0] == "user" -> "userid:" + segments[1]
            else -> null
        }
    }

    /** كل الدومينات اللي بنشارك بيها فعليًا (نفس WEB_BASE و LEGACY_WEB_BASE في RN). */
    fun isShareHost(host: String): Boolean =
        host.endsWith("wanas.app") ||
            host == "wanas.surge.sh" ||
            host == "aiproaz2026-jpg.github.io"

    /** بيتنادى من MainActivity لما التطبيق يتفتح برابط. */
    fun handle(raw: String?): Boolean {
        val target = parse(raw) ?: return false
        pending = target
        android.util.Log.i(TAG, "DEEPLINK_PARSED target=$target raw=$raw")
        return true
    }

    fun take(): String? {
        val t = pending
        pending = null
        return t
    }
}
