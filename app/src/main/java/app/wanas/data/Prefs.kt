package app.wanas.data

import android.content.Context
import android.content.SharedPreferences

/**
 * تفضيلات محلية بحتة (مش على السيرفر) — الوضع الهادئ وتفضيلات المحتوى.
 *
 * ليه محلية؟ لأن RN نفسه بيحفظها على الجهاز (`dialect_prefs` والوضع الهادئ)،
 * ومفيش جدول سيرفر ليها. القيم بتتقرا في الإشعارات والأصوات والموجز.
 */
object WanasPrefs {

    private const val FILE = "wanas.prefs"

    private fun sp(ctx: Context): SharedPreferences =
        ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    // ---------------- الوضع الهادئ ----------------

    data class QuietHours(val enabled: Boolean, val fromHour: Int, val toHour: Int) {
        /** هل الساعة دي جوّه فترة الهدوء؟ (الفترة ممكن تعدّي منتصف الليل) */
        fun covers(hour: Int): Boolean {
            if (!enabled) return false
            return if (fromHour <= toHour) hour in fromHour until toHour
            else hour >= fromHour || hour < toHour
        }
    }

    /** الهدوء اليدوي — نفس مفتاح RN (quiet.manual) اللي بيقراه قمر الهدوء. */
    fun isManualQuiet(ctx: Context): Boolean = sp(ctx).getBoolean(QuietMoon.MANUAL_KEY, false)

    fun setManualQuiet(ctx: Context, on: Boolean) {
        sp(ctx).edit().putBoolean(QuietMoon.MANUAL_KEY, on).apply()
        android.util.Log.i("WanasPrefs", "QUIET_MANUAL on=$on")
    }

    fun quietHours(ctx: Context): QuietHours = QuietHours(
        enabled = sp(ctx).getBoolean("quiet.enabled", false),
        fromHour = sp(ctx).getInt("quiet.from", 23),
        toHour = sp(ctx).getInt("quiet.to", 7),
    )

    fun setQuietHours(ctx: Context, q: QuietHours) {
        sp(ctx).edit()
            .putBoolean("quiet.enabled", q.enabled)
            .putInt("quiet.from", q.fromHour.coerceIn(0, 23))
            .putInt("quiet.to", q.toHour.coerceIn(0, 23))
            .apply()
        android.util.Log.i("WanasPrefs", "QUIET_SET enabled=${q.enabled} from=${q.fromHour} to=${q.toHour}")
    }

    // ---------------- تفضيلات المحتوى ----------------

    data class ContentPrefs(
        val showImages: Boolean = true,
        val showVideos: Boolean = true,
        val showText: Boolean = true,
        val suggestFromFollows: Boolean = true,
        val suggestFromPeople: Boolean = true,
    )

    fun contentPrefs(ctx: Context): ContentPrefs = ContentPrefs(
        showImages = sp(ctx).getBoolean("content.images", true),
        showVideos = sp(ctx).getBoolean("content.videos", true),
        showText = sp(ctx).getBoolean("content.text", true),
        suggestFromFollows = sp(ctx).getBoolean("content.suggest.follows", true),
        suggestFromPeople = sp(ctx).getBoolean("content.suggest.people", true),
    )

    fun setContentPrefs(ctx: Context, c: ContentPrefs) {
        sp(ctx).edit()
            .putBoolean("content.images", c.showImages)
            .putBoolean("content.videos", c.showVideos)
            .putBoolean("content.text", c.showText)
            .putBoolean("content.suggest.follows", c.suggestFromFollows)
            .putBoolean("content.suggest.people", c.suggestFromPeople)
            .apply()
        android.util.Log.i(
            "WanasPrefs",
            "CONTENT_SET images=${c.showImages} videos=${c.showVideos} text=${c.showText}",
        )
    }
}
