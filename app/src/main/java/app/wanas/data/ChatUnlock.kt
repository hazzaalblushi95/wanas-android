package app.wanas.data

/**
 * بند ٢٨: فتح محادثة مقفولة — `rn/components/chat-unlock.tsx`.
 *
 * الفلو في RN: بصمة/رمز الجهاز الأول. لو نجحت → فتح. لو فشلت أو اتلغت أو مفيش هاردوير →
 * لو فيه PIN للتطبيق نطلبه، ولو مفيش PIN → تنبيه «اعمل PIN الأول».
 *
 * النصوص والأرقام هنا منقولة من الملف بالحرف، والفيكستشر (`chat_unlock_rn.json`)
 * بيتولّد منه بسكربت.
 */
object ChatUnlock {

    const val TAG = "WanasChatUnlock"

    // ===== نصوص المودال =====
    const val SUB = "اكتب رمز PIN بتاع ونس"
    const val CANCEL = "إلغاء"

    // ===== نصوص التنبيه (مفيش بصمة ومفيش PIN) =====
    const val ALERT_TITLE = "اعمل PIN الأول"
    const val ALERT_BODY = "الجهاز ده مفيهوش بصمة. افتح الرسائل > القفل واعمل رمز PIN عشان تفتح المحادثات المقفولة."

    // ===== نصوص أزرار نظام البصمة =====
    const val BIO_CANCEL = "استخدم الـPIN"
    const val BIO_FALLBACK = "استخدم رمز الجهاز"

    // ===== شكل الكارت (نفس أرقام RN) =====
    const val BACKDROP_ALPHA = 0.7f
    const val CARD_BG = 0xFF1B1B1F
    const val CARD_BORDER = 0xFF333333
    const val CARD_RADIUS = 20f
    const val CARD_PADDING = 20f
    const val CARD_MAX_WIDTH = 340f
    const val TITLE_SIZE = 17f
    const val SUB_SIZE = 13f
    const val CANCEL_SIZE = 14f
    const val SUB_TOP = 6f
    const val CANCEL_TOP = 14f

    /** إيه اللي المفروض يحصل بعد محاولة البصمة؟ */
    sealed class Step {
        /** اتفتحت — مفيش أي حاجة تتعرض. */
        object Unlocked : Step()

        /** نطلب رمز PIN بتاع ونس. */
        data class AskPin(val title: String) : Step()

        /** مفيش بصمة ومفيش PIN — تنبيه، والمحادثة تفضل مقفولة. */
        data class TellToSetPin(val title: String, val body: String) : Step()
    }

    /**
     * قرار الفتح — نفس ترتيب RN:
     * بصمة نجحت → فتح · غير كده لو فيه PIN → اطلبه · غير كده → نبّه إنه يعمل PIN.
     */
    fun decide(biometricOk: Boolean, hasPin: Boolean): Step = when {
        biometricOk -> Step.Unlocked
        hasPin -> Step.AskPin(SUB)
        else -> Step.TellToSetPin(ALERT_TITLE, ALERT_BODY)
    }

    /** هل نجرّب البصمة أصلًا؟ RN بيجرّب لو فيه هاردوير ومسجّل فيه بصمة. */
    fun canTryBiometric(hasHardware: Boolean, enrolled: Boolean): Boolean = hasHardware && enrolled

    /** هل المحادثة تفضل مقفولة بعد الخطوة دي؟ */
    fun staysLocked(step: Step): Boolean = step !is Step.Unlocked
}
