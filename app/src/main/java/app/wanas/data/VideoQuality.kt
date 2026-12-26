package app.wanas.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/**
 * جودات الفيديو — نفس عقد RN بالحرف.
 *
 * عند الرفع بيتعمل نسختين 720 و480 على الجهاز، والأصل بيتفضل **زي ما هو بدون أي ضغط**
 * (أمر عبدالله). النسخ بتترفع كملفات إضافية في نفس البكت، ومساراتها بتتخزن في
 * `posts.music.rd = {"720": path, "480": path}` — وده اللي تطبيق RN بيقراه كمان.
 *
 * المشغّل بيختار: اختيار صريح من المستخدم، أو تلقائي حسب الشبكة
 * (بيانات موبايل = الأخف، واي فاي = 720).
 */
data class VideoRenditions(val p720: String? = null, val p480: String? = null) {
    val isEmpty: Boolean get() = p720 == null && p480 == null

    companion object {
        fun fromMusic(o: org.json.JSONObject?): VideoRenditions? {
            val rd = o?.optJSONObject("rd") ?: return null
            fun p(k: String) = rd.optString(k).trim().takeIf { it.isNotEmpty() && it != "null" }
            val out = VideoRenditions(p("720"), p("480"))
            return out.takeIf { !it.isEmpty }
        }

        /** غلاف الفيديو (`music.vc`) — صورة مصغّرة بتترفع مع الفيديو. */
        fun coverFromMusic(o: org.json.JSONObject?): String? =
            o?.optString("vc")?.trim()?.takeIf { it.isNotEmpty() && it != "null" }
    }
}

enum class VideoQualityChoice(val key: String, val label: String) {
    AUTO("auto", "تلقائي"),
    ORIGINAL("original", "الأصلي"),
    P720("720", "720p"),
    P480("480", "480p");

    companion object {
        fun of(key: String?): VideoQualityChoice =
            values().firstOrNull { it.key == key } ?: AUTO
    }
}

object VideoQuality {
    private const val PREFS = "wanas_media"
    private const val KEY = "video_quality"

    fun choice(ctx: Context): VideoQualityChoice =
        VideoQualityChoice.of(ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null))

    fun setChoice(ctx: Context, c: VideoQualityChoice) {
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, c.key).apply()
    }

    fun next(ctx: Context): VideoQualityChoice {
        val all = VideoQualityChoice.values()
        val n = all[(all.indexOf(choice(ctx)) + 1) % all.size]
        setChoice(ctx, n)
        return n
    }

    /** هل الشبكة الحالية بيانات موبايل؟ (نفس دور expo-network في RN) */
    fun isCellular(ctx: Context): Boolean = try {
        val cm = ctx.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val caps = cm?.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) &&
            !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    } catch (t: Throwable) {
        false
    }

    /** نفس `pickRendition` في RN بالحرف — وكل اختيار بيرجع للأصل لو النسخة مش موجودة. */
    fun pick(original: String?, r: VideoRenditions?, choice: VideoQualityChoice, cellular: Boolean): String? {
        val o = original
        val r720 = r?.p720
        val r480 = r?.p480
        return when (choice) {
            VideoQualityChoice.P480 -> r480 ?: r720 ?: o
            VideoQualityChoice.P720 -> r720 ?: r480 ?: o
            VideoQualityChoice.ORIGINAL -> o ?: r720 ?: r480
            VideoQualityChoice.AUTO -> if (cellular) r480 ?: r720 ?: o else r720 ?: o ?: r480
        }
    }

    fun label(url: String?, original: String?, r: VideoRenditions?): String = when {
        url == null -> "—"
        r?.p720 != null && url == r.p720 -> "720p"
        r?.p480 != null && url == r.p480 -> "480p"
        original != null && url == original -> "الأصلي"
        else -> "—"
    }
}
