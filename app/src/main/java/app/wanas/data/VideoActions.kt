package app.wanas.data

/**
 * ريميكس + تنزيل الفيديو — نسخة Kotlin من `rn/lib/remix.ts` و`downloadPostMedia`.
 *
 * قاعدة التنزيل (أمر عبدالله): **بننزّل الأصل زي ما هو — مفيش أي ضغط ولا إعادة ترميز.**
 * ولو الأصل مش موجود، بنقولها صريح بدل ما ننزّل نسخة ٤٨٠ ونسكت.
 */
object VideoActions {

    /** نفس قايمة `REMIX_LABEL` في `rn/components/video-options.tsx` بالحرف. */
    val REMIX_LABELS: Map<String, String> = linkedMapOf(
        "self" to "ده فيديوك",
        "none" to "ابعت طلب لصاحب الفيديو",
        "pending" to "طلبك مستني موافقته",
        "approved" to "موافق — اعمل ريميكس دلوقتي",
        "declined" to "صاحب الفيديو رفض",
        "disabled" to "صاحب الفيديو قافل الريميكس",
        "blocked" to "مش متاح",
        "missing" to "الفيديو مش متاح",
        "anon" to "سجّل دخولك الأول",
    )

    fun remixLabel(status: String?): String = REMIX_LABELS[status ?: "none"] ?: REMIX_LABELS.getValue("none")

    /** الطلب بيتبعت بس لو مفيش طلب ولا موافقة ولا الفيديو بتاعي. */
    fun canRequestRemix(status: String?): Boolean = (status ?: "none") == "none"

    /**
     * اللي بيتنزّل: **الأصل** دايمًا. لو الأصل مش موجود، بنرجّع null —
     * مش بنستبدله بنسخة مضغوطة.
     */
    fun downloadUrl(original: String?, renditions: VideoRenditions?): String? {
        val o = original?.trim().orEmpty()
        if (o.isEmpty()) return null
        // لو الرابط اللي وصلنا نسخة مضغوطة (720/480) بنرفضه — التنزيل لازم يكون الأصل
        if (renditions != null && (o == renditions.p720 || o == renditions.p480)) return null
        return o
    }

    /** اسم الملف في التنزيل — ثابت وواضح، وبيوضح إنه الأصل. */
    fun fileName(postId: String, mediaType: String? = "video"): String {
        val ext = when (mediaType?.lowercase()) {
            "video" -> "mp4"
            "image" -> "jpg"
            "audio" -> "m4a"
            else -> "bin"
        }
        return "wanas-$postId-original.$ext"
    }
}
