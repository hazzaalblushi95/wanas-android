package app.wanas.data

/**
 * بند ٦١ — حالة فتح قفل الونسة، المكافئ لـ`lib/lock-state.ts`:
 * لو المستخدم فتح القفل من شاشة، مش بنسأله تاني وهو داخل نفس الجلسة (أقل من دقيقة)،
 * وأي خروج للتطبيق للخلفية بيصفّر الحالة عشان القفل يرجع.
 */
object LockState {
    const val FRESH_MS = 60_000L
    private var unlockedAt = 0L

    fun markUnlocked(now: Long = System.currentTimeMillis()) {
        unlockedAt = now
    }

    fun resetUnlock() {
        unlockedAt = 0L
    }

    fun isUnlockFresh(now: Long = System.currentTimeMillis(), ms: Long = FRESH_MS): Boolean =
        unlockedAt > 0L && now - unlockedAt < ms

    fun unlockedAt(): Long = unlockedAt
}

/**
 * بوابة قفل المحادثات: بتشتغل لما «قفل الونسة» مفعّل. الخروج للخلفية بيقفل،
 * والرجوع بيجرّب البصمة مرة واحدة أوتوماتيك، ولو مش متاحة بيسأل رمز PIN.
 */
data class MessageLockState(
    val enabled: Boolean = false,
    val locked: Boolean = false,
    val pinSet: Boolean = false,
    val bioReady: Boolean? = null,
    val error: String? = null,
    val autoTried: Boolean = false,
)

object MessageLockRules {
    const val TITLE = "الونسة مقفولة"
    const val OPEN_BIO = "افتح بالبصمة"
    const val HINT_PIN = "أو اكتب رمز PIN تحت"
    const val ERR_BIO = "البصمة مش متاحة على الجهاز ده — افتح برمز PIN."
    const val ERR_FAILED = "ما قدرناش نتحقق من البصمة. افتح برمز PIN."

    /** نص تحت العنوان — نفس تفريعات RN. */
    fun subtitle(pinSet: Boolean, bioReady: Boolean?): String = when {
        bioReady == false -> "افتحها برمز PIN."
        pinSet -> "افتحها ببصمة الإصبع أو رمز PIN."
        else -> "افتحها ببصمة الإصبع أو رمز قفل الجهاز."
    }

    /** القفل بيظهر لما يكون مفعّل ومتقفل. */
    fun visible(enabled: Boolean, locked: Boolean): Boolean = enabled && locked

    /** هل نعرض لوحة PIN؟ (فيه رمز، والبصمة مش متاحة أو فيه خطأ) */
    fun showPinEntry(pinSet: Boolean, bioReady: Boolean?, error: String?): Boolean =
        pinSet && (bioReady == false || error != null)

    /** هل نعرض زرار البصمة؟ (مش متأكدين إنها مش متاحة) */
    fun showBioButton(bioReady: Boolean?): Boolean = bioReady != false

    /** الخروج للخلفية: بيقفل لو مفعّل وبيصفّر «الفتح الطازج». */
    fun onBackground(s: MessageLockState): MessageLockState {
        LockState.resetUnlock()
        return if (s.enabled) s.copy(locked = true, autoTried = false, error = null) else s.copy(locked = false, autoTried = false, error = null)
    }

    /** الرجوع للتطبيق: بيفضل مقفول لحد ما يفتح. */
    fun onActive(s: MessageLockState): MessageLockState = s

    /** نجاح الفتح. */
    fun onUnlocked(s: MessageLockState, now: Long = System.currentTimeMillis()): MessageLockState {
        LockState.markUnlocked(now)
        return s.copy(locked = false, error = null, autoTried = false)
    }

    /** فشل البصمة (إلغاء المستخدم مش خطأ). */
    fun onBioResult(s: MessageLockState, success: Boolean, cancelled: Boolean): MessageLockState = when {
        success -> onUnlocked(s)
        cancelled -> s
        else -> s.copy(error = ERR_FAILED)
    }

    /** البصمة مش متاحة على الجهاز. */
    fun onNoBiometrics(s: MessageLockState): MessageLockState =
        s.copy(bioReady = false, error = ERR_BIO)
}
