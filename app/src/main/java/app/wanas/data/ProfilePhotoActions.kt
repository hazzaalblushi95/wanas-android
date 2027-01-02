package app.wanas.data

/**
 * بند ٨١ — إجراءات صورة الملف: تغيير الصورة الشخصية أو الغلاف، وبعدها منشور اختياري.
 * نفس `app/(tabs)/profile.tsx` في RN بالحرف: النافذة «صورتك الشخصية الجديدة» / «صورة الغلاف الجديدة»
 * فيها «انشر كمنشور» + عنوان (١٢٠ حرف) + «اخفيه من ملفي»، وكلها بتتبعت للسيرفر في نداء واحد
 * `set_profile_image` (p_kind · p_path · p_media · p_title · p_as_post · p_hide_profile).
 */
object ProfilePhotoActions {
    const val CAPTION_MAX = 120
    const val AVATAR = "avatar"
    const val COVER = "cover"

    /** الغلاف أو الصورة الشخصية — أي حاجة تانية بترجع للصورة الشخصية زي RN. */
    fun kindOf(field: String?): String = if (field == COVER) COVER else AVATAR

    /** شكل محرّر القص: الغلاف مستطيل والصورة دايرة. */
    fun shape(kind: String): String = if (kindOf(kind) == COVER) "cover" else "circle"

    fun title(kind: String): String =
        if (kindOf(kind) == COVER) "صورة الغلاف الجديدة" else "صورتك الشخصية الجديدة"

    fun captionHint(kind: String): String =
        if (kindOf(kind) == COVER) "عنوان المنشور (غيّر صورة الغلاف)" else "عنوان المنشور (غيّر صورته الشخصية)"

    fun asPostLabel(): String = "انشر كمنشور"
    fun hideLabel(): String = "اخفيه من ملفي (يفضل في الموجز)"
    fun confirmLabel(): String = "تأكيد"
    fun cancelLabel(): String = "إلغاء"
    fun errorTitle(): String = "مقدرناش نرفع الصورة"
    fun errorFallback(): String = "جرّب تاني"

    /** العنوان بيتبعت null لو فاضي — نفس `caption.trim() || null` في RN. */
    fun caption(text: String?): String? = text?.trim()?.takeIf { it.isNotEmpty() }

    /** ١٢٠ حرف بالظبط زي `maxLength={120}`. */
    fun clampCaption(text: String?): String = (text ?: "").take(CAPTION_MAX)

    /** صف «اخفيه من ملفي» بيظهر بس لما «انشر كمنشور» شغّال. */
    fun hideRowVisible(asPost: Boolean): Boolean = asPost

    /** الحفظ ممنوع وانت بترفع. */
    fun confirmEnabled(saving: Boolean): Boolean = !saving

    /** جسم نداء `set_profile_image` — نفس أسماء الباراميترز اللي RN بيبعتها. */
    fun payload(
        kind: String,
        path: String,
        media: String?,
        caption: String?,
        asPost: Boolean,
        hideProfile: Boolean,
    ): Map<String, Any?> = linkedMapOf(
        "p_kind" to kindOf(kind),
        "p_path" to path,
        "p_media" to media,
        "p_title" to caption(caption),
        "p_as_post" to asPost,
        "p_hide_profile" to (asPost && hideProfile),
    )
}
