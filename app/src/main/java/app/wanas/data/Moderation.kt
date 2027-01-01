package app.wanas.data

/** صف بلاغ — content_reports (نفس أعمدة moderation.tsx). */
data class ContentReport(
    val id: String,
    val reason: String?,
    val status: String?,
    val kind: String?,
    val createdAt: String?,
    val reporterId: String?,
    val reportedUserId: String?,
    val postId: String?,
    val commentId: String?,
)

/** بلاغ مجلس — majlis_reports. */
data class CouncilReport(
    val id: String,
    val reason: String?,
    val createdAt: String?,
    val reporterId: String?,
    val roomId: String?,
)

/** صف سجل التدقيق — moderation_actions. */
data class ModerationAction(
    val id: String,
    val adminId: String,
    val action: String,
    val targetType: String,
    val targetId: String?,
    val reason: String?,
    val createdAt: String?,
)

/** حالة الإشراف التلقائي — mod_cases. */
data class ModCase(
    val id: String,
    val kind: String?,
    val contentId: String?,
    val authorId: String?,
    val state: String?,
    val category: String?,
    val appealState: String?,
    val appealText: String?,
    val createdAt: String?,
)

/** ميديا معاينة حالة الإشراف. */
data class ModCaseMedia(val url: String, val type: String)

/** معاينة الحالة: نص + ميديا (بند ٦٣). */
data class ModCasePreview(val text: String?, val media: List<ModCaseMedia>)

/** طلب توثيق — verification_requests. */
data class VerificationRequest(
    val id: String,
    val userId: String,
    val reason: String?,
    val linkUrl: String?,
    val createdAt: String?,
)

val MOD_ACTION_LABEL = mapOf(
    "dismiss" to "تجاهل البلاغ",
    "hide_content" to "إخفاء المحتوى",
    "restore_content" to "استرجاع المحتوى",
    "warn_user" to "تنبيه الحساب",
    "ban_user" to "حظر الحساب",
    "unban_user" to "رفع الحظر",
    "note" to "ملاحظة",
)

val MOD_TARGET_LABEL = mapOf(
    "post" to "منشور",
    "comment" to "تعليق",
    "message" to "رسالة",
    "story" to "لقطة",
    "council" to "مجلس",
    "page" to "صفحة",
    "user" to "حساب",
    "report" to "بلاغ",
)

val MOD_REASON_LABEL = mapOf(
    "spam" to "إزعاج/سبام",
    "harassment" to "تحرش أو تنمر",
    "hate" to "خطاب كراهية",
    "violence" to "عنف",
    "sexual" to "محتوى غير لائق",
    "scam" to "نصب",
    "other" to "سبب آخر",
)
