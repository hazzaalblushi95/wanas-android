package app.wanas.data

import android.content.Context

/**
 * تفضيلات الميديا — نفس `rn/lib/media-prefs.ts`.
 *
 * دي إعدادات محفوظة (بتفضل بعد ما تقفل التطبيق)، مش حالة جلسة:
 * التشغيل التلقائي، والتشغيل التلقائي على داتا الموبايل.
 * اختيار الجودة ليه مكانه في `VideoQuality` (نفس ملف التفضيلات عند RN).
 */
object MediaPrefs {

    private const val PREFS = "wanas_media_prefs"
    private const val K_AUTOPLAY = "autoplay"
    private const val K_WIFI_ONLY = "wifi_only"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** «تشغيل تلقائي» — مفتوح افتراضيًا زي RN. */
    fun autoplay(context: Context): Boolean = prefs(context).getBoolean(K_AUTOPLAY, true)

    fun setAutoplay(context: Context, on: Boolean) {
        prefs(context).edit().putBoolean(K_AUTOPLAY, on).apply()
        android.util.Log.i("WanasMediaPrefs", "autoplay=$on")
    }

    /**
     * «التشغيل التلقائي على داتا الموبايل» — في RN الصف بيقرا `!wifiOnly`،
     * فالمفتوح = التشغيل على الداتا مسموح.
     */
    fun cellularAutoplay(context: Context): Boolean = !prefs(context).getBoolean(K_WIFI_ONLY, false)

    fun setCellularAutoplay(context: Context, on: Boolean) {
        prefs(context).edit().putBoolean(K_WIFI_ONLY, !on).apply()
        android.util.Log.i("WanasMediaPrefs", "cellular_autoplay=$on wifiOnly=${!on}")
    }

    /** هل نشغّل الفيديو تلقائيًا دلوقتي؟ (نفس شرط RN: autoplay، ومش داتا لو الداتا مقفولة) */
    fun shouldAutoPlay(context: Context, cellular: Boolean): Boolean {
        if (!autoplay(context)) return false
        if (cellular && !cellularAutoplay(context)) return false
        return true
    }
}
