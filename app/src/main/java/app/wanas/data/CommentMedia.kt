package app.wanas.data

/**
 * بند ٣١: ميديا التعليقات — `rn/components/comment-media.tsx`.
 *
 * صورة أو فيديو في تعليق: مصغّرة، وضغطة بتفتح عارض بملء الشاشة، وفيه زر تنزيل
 * بينزّل الملف ويحفظه في المعرض. النصوص والأرقام هنا منقولة من ملف RN، والفيكستشر متولّد منه.
 */
object CommentMedia {

    const val TAG = "WanasCommentMedia"

    const val DONE = "تم التحميل"
    const val FAIL = "تعذّر الحفظ، جرّب تاني"

    const val BACKDROP_ALPHA = 0.96f
    const val BAR_PADDING_X = 18
    const val BAR_PADDING_TOP = 44
    const val BAR_PADDING_BOTTOM = 10
    const val CLOSE_ICON = 26
    const val DOWNLOAD_ICON = 24
    const val DISC_SIZE = 56
    const val DISC_RADIUS = 28
    const val DISC_ALPHA = 0.25f

    const val FILE_PREFIX = "wanas-c-"
    const val OK_STATUS = 200

    enum class Kind { Image, Video }

    /** الامتداد اللي الملف بيتحفظ بيه — زي RN بالحرف (jpg للصور، mp4 للفيديو). */
    fun ext(kind: Kind): String = if (kind == Kind.Image) "jpg" else "mp4"

    /** نوع الميديا من الرابط — RN بيعتمد على المكوّن (CommentImage/CommentVideo). */
    fun kindOf(url: String): Kind {
        val path = url.substringBefore('?').lowercase()
        return if (path.endsWith(".mp4") || path.endsWith(".mov") || path.endsWith(".webm") || path.endsWith(".m4v")) {
            Kind.Video
        } else {
            Kind.Image
        }
    }

    /** اسم الملف اللي بيتحفظ في الكاش: `wanas-c-<ms>.<ext>` */
    fun fileName(nowMs: Long, ext: String): String = FILE_PREFIX + nowMs + "." + ext

    /** التنزيل ناجح بس لو الحالة ٢٠٠ — غير كده بنقول للمستخدم إنه فشل. */
    fun accepts(status: Int): Boolean = status == OK_STATUS

    /** نص الحالة اللي بيتقال للمستخدم */
    fun snack(ok: Boolean): String = if (ok) DONE else FAIL
}
