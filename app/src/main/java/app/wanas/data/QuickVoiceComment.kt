package app.wanas.data

/**
 * بند ٨٢ — تعليق صوتي سريع من أيقونة التعليق (ضغطة طويلة) من غير ما تفتح المنشور.
 * نفس `components/quick-voice-comment.tsx` في RN: أقصى مدة ٦٠ ثانية، أقل حاجة ثانية واحدة
 * عشان يتبعت، والتسجيل بيتوقف لوحده عند الدقيقة.
 */
object QuickVoiceComment {
    const val MAX_SECONDS = 60
    const val MIN_SECONDS = 1
    const val MIME = "audio/mp4"

    fun title(): String = "تعليق صوتي"

    /** mm:ss زي RN بالحرف. */
    fun formatTime(secs: Int): String {
        val s = secs.coerceAtLeast(0)
        val m = s / 60
        val r = s % 60
        return (if (m < 10) "0" else "") + m + ":" + (if (r < 10) "0" else "") + r
    }

    /** نص الحالة تحت الزراير — نفس ترتيب RN: بيبعت ← بيسجّل ← جاهز. */
    fun note(recording: Boolean, sending: Boolean): String = when {
        sending -> "بنبعت…"
        recording -> "بتسجّل… اضغط إرسال أو سلة"
        else -> "اضغط الميكروفون وابدأ، أقصى مدة دقيقة."
    }

    fun canSend(secs: Int): Boolean = secs >= MIN_SECONDS
    fun shouldAutoStop(secs: Int): Boolean = secs >= MAX_SECONDS

    fun fileName(nowMillis: Long): String = "comment-" + nowMillis + ".m4a"

    fun micDeniedTitle(): String = "الميكروفون مقفول"
    fun micDeniedBody(): String = "اسمح بالوصول للميكروفون عشان تبعت تعليق صوتي."
    fun sendErrorTitle(): String = "التعليق الصوتي مش اتبعت"
    fun sendErrorFallback(): String = "جرّب تاني"
    fun loginRequired(): String = "سجّل دخولك الأول"
}
