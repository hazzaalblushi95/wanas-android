package app.wanas.data

/**
 * بند ٧٩ — أيقونات مواقيت الصلاة، منقولة من `components/prayer-icon.tsx`:
 * كل وقت ليه رسمته المميزة (فجر · شمس · شمس بسحابة · غروب · عشاء)، وأي مفتاح غريب
 * بيرجع للقمر — نفس `?? "moon"` في RN.
 */
object PrayerIcons {

    /** مفتاح `PrayerIconKey` في RN → اسم الرسمة في `WanasIcons.art`. */
    val MAP = mapOf(
        "prayer-fajr" to "fajr",
        "prayer-dhuhr" to "sun",
        "prayer-asr" to "cloudsun",
        "prayer-maghrib" to "sunset",
        "prayer-isha" to "isha",
    )

    /** مفاتيح مواقيت الحساب (`PrayerTimesCalc.PRAYER_KEYS`) → نفس الرسومات. */
    val BY_KEY = mapOf(
        "fajr" to "fajr",
        "dhuhr" to "sun",
        "asr" to "cloudsun",
        "maghrib" to "sunset",
        "isha" to "isha",
    )

    const val FALLBACK = "moon"
    const val DEFAULT_SIZE = 20

    /** اسم الرسمة لمفتاح `prayer-*`. */
    fun artName(name: String?): String = MAP[name ?: ""] ?: FALLBACK

    /** اسم الرسمة لمفتاح وقت الحساب (fajr/dhuhr/...). */
    fun artForKey(key: String?): String = BY_KEY[key ?: ""] ?: FALLBACK

    /** الوصف العربي للأيقونة (للـaccessibility). */
    fun description(name: String?): String {
        val key = name ?: ""
        val label = PrayerTimesCalc.PRAYER_LABELS[BY_KEY.entries.firstOrNull { it.value == MAP[key] }?.key ?: ""]
            ?: PrayerTimesCalc.PRAYER_LABELS[key]
        return if (label == null) "أيقونة وقت الصلاة" else "أيقونة " + label
    }

    /** الحجم المعروض — ٢٠ افتراضيًا زي RN. */
    fun size(size: Int = DEFAULT_SIZE): Int = if (size <= 0) DEFAULT_SIZE else size
}
