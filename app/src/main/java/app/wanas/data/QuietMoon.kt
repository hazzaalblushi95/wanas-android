package app.wanas.data

/**
 * بند ٨٣ — قمر الهدوء في الشريط العلوي: ضغطة تشغّل/تطفي الهدوء اليدوي، وضغطة طويلة تفتح
 * إعدادات الهدوء. القمر بيضيء لما الإشعارات صامتة لأي سبب (يدوي · جدول ليلي · وقت صلاة) —
 * نفس `components/quiet-moon.tsx` في RN.
 */
object QuietMoon {

    const val MANUAL_KEY = "quiet.manual"

    const val REASON_MANUAL = "manual"
    const val REASON_NIGHT = "night"
    const val REASON_PRAYER = "prayer"

    fun icon(on: Boolean): String = if (on) "moon" else "moon-outline"

    fun label(): String = "الوضع الهادئ"

    fun settingsLabel(): String = "إعدادات الهدوء"

    /**
     * سبب الصمت دلوقتي بنفس ترتيب RN: اليدوي الأول، وبعده الجدول الليلي، وبعده وقت الصلاة.
     * بيرجّع null لو الإشعارات مش صامتة.
     */
    fun reasonNow(
        manual: Boolean,
        quietHours: WanasPrefs.QuietHours,
        hour: Int,
        prayerSilent: Boolean,
    ): String? = when {
        manual -> REASON_MANUAL
        quietHours.covers(hour) -> REASON_NIGHT
        prayerSilent -> REASON_PRAYER
        else -> null
    }

    /** القمر مضيء لو فيه أي سبب صمت. */
    fun isOn(manual: Boolean, quietHours: WanasPrefs.QuietHours, hour: Int, prayerSilent: Boolean): Boolean =
        reasonNow(manual, quietHours, hour, prayerSilent) != null

    /** نص الوضع بيقول السبب — بيستخدم في وصف قارئ الشاشة. */
    fun description(reason: String?): String = when (reason) {
        REASON_MANUAL -> "الإشعارات صامتة: وضع هادئ يدوي"
        REASON_NIGHT -> "الإشعارات صامتة: جدول الهدوء الليلي"
        REASON_PRAYER -> "الإشعارات صامتة: وقت صلاة"
        else -> "الإشعارات مش صامتة"
    }
}
