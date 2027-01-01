package app.wanas.data

/**
 * بند ٦٢ — قواعد بوابة التحقق بخطوتين (TOTP)، منقولة من `components/mfa-gate.tsx`:
 * لو الجلسة موجودة وSupabase بيقول إن المستوى الجاي aal2 والحالي مش aal2،
 * وفيه عامل TOTP متحقَّق منه، بنطلب الكود قبل أي شاشة.
 */
object MfaGate {

    const val TITLE = "التحقق بخطوتين"
    const val SUB = "اكتب الكود المكوّن من 6 أرقام من تطبيق المصادقة."
    const val BTN = "تأكيد"
    const val OUT = "تسجيل الخروج"
    const val ERR_BAD = "الكود غلط، جرّب تاني."

    /** أرقام بس، ٦ كحد أقصى — نفس `replace(/\D/g,"").slice(0,6)` في RN. */
    fun codeDigits(raw: String): String = raw.filter { it.isDigit() }.take(6)

    /** الزرار بيتفعّل لما الكود ٦ أرقام ومفيش طلب شغال. */
    fun canSubmit(code: String, busy: Boolean): Boolean = code.length == 6 && !busy

    /** هل نعرض البوابة؟ (نفس شرط RN بالحرف) */
    fun needsGate(hasSession: Boolean, currentLevel: String, nextLevel: String): Boolean =
        hasSession && nextLevel == "aal2" && currentLevel != "aal2"

    /** أول عامل TOTP متحقَّق منه — ده اللي بيتطلب كوده. */
    fun pickFactor(factors: List<Triple<String, String, String>>): String? =
        factors.firstOrNull { it.second == "verified" && it.third == "totp" }?.first

    /** المستوى الجاي: aal2 لو فيه عامل متحقَّق، وإلا نفس الحالي. */
    fun nextLevel(currentLevel: String, hasVerifiedTotp: Boolean): String =
        if (hasVerifiedTotp) "aal2" else currentLevel

    /** مستوى الأمان الحالي من JWT (`aal` claim، والافتراضي aal1 زي Supabase). */
    fun currentLevel(claim: String?): String = if (claim.isNullOrBlank()) "aal1" else claim
}
