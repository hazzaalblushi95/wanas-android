package app.wanas.data

/**
 * بند ٢١: «الحقيبة» — `rn/components/attachment-bag.tsx`.
 *
 * الأنواع التسعة وترتيبها ونصوصها وألوانها **اتولّدت من ملف RN نفسه بسكربت** (`attachment_bag_rn.json`)،
 * وقواعد الأهلية (`canSubmit`) منقولة حرفيًا من الشرط اللي في المكوّن. الملف ده نقي (من غير Compose)
 * عشان يتقاس لوحده.
 */
enum class BagKind(val key: String) {
    image("image"),
    camera("camera"),
    video("video"),
    file("file"),
    location("location"),
    contact("contact"),
    audio("audio"),
    poll("poll"),
    stamp("stamp"),
    scheduled("scheduled"),
    temporary("temporary"),
    translate("translate"),
}

data class BagOption(val kind: BagKind, val label: String, val emoji: String)

/** أيقونة Ionicons ولون النوع — `ACCENT` في RN. الأيقونة محفوظة كاسمها الأصلي للمراجعة. */
data class BagAccent(val icon: String, val color: Long)

data class TemporaryOption(val value: String, val label: String)

/** الملف المختار قبل الرفع — يقابل `PickedMedia` في `lib/media.ts`. */
data class PickedMedia(val uri: String, val name: String, val mime: String, val size: Long? = null)

data class BagLocation(val latitude: Double, val longitude: Double)

data class BagContact(val name: String, val phone: String? = null)

/**
 * نتيجة قراءة جهات الاتصال: الرفض مش زي «مفيش جهات اتصال» — RN بيفرّق بينهم في الرسالة،
 * فلازم النوع ده يفرّق كمان.
 */
data class ContactsResult(val denied: Boolean, val list: List<BagContact> = emptyList())

/** الحمولة اللي بتوصل لـ`onSend` — نفس `BagPayload` في RN. */
data class BagPayload(
    val kind: BagKind,
    val body: String = "",
    val media: PickedMedia? = null,
    val location: BagLocation? = null,
    val contact: BagContact? = null,
    val onceView: Boolean = false,
    val onceSeconds: Int = 15,
    val scheduledAt: String? = null,
    val disappearAfter: String? = null,
    val translateBeforeSend: Boolean = false,
)

object AttachmentBag {
    const val TITLE = "الحقيبة"
    const val HINT = "اختار اللي عايز تبعته"
    const val PREVIEW_TITLE = "معاينة قبل الإرسال"
    const val CHANGE = "تغيير"
    const val SEND = "ابعت"
    const val ONCE_LABEL = "1 · تفتح لمرة واحدة"
    const val ONCE_SECONDS_LABEL = "مدة العرض بعد الفتح:"
    const val SCHEDULED_HINT = "موعد الإرسال — هتتبعت أول ما تفتح ونس بعد الموعد لو التطبيق كان مقفول."
    const val CONTACT_SEARCH = "دوّر على جهة اتصال"
    const val POLL_QUESTION = "سؤال الاستفتاء"
    const val POLL_ADD = "+ خيار تاني"

    const val ERR_LOCATION_PERM = "محتاجين إذن الموقع"
    const val ERR_CONTACTS_PERM = "محتاجين إذن جهات الاتصال"
    const val ERR_NO_CONTACTS = "مفيش جهات اتصال"
    const val ERR_AUDIO_ONLY = "اختار ملف صوتي"
    const val ERR_SCHEDULED = "اكتب الرسالة وحدد موعد إرسالها"
    const val ERR_TEMPORARY = "اكتب محتوى الرسالة المؤقتة الأول"
    const val ERR_TRANSLATE = "اطلب الترجمة الأول وشوفها قبل الإرسال"
    const val ERR_POLL = "الاستفتاء محتاج سؤال وخيارين على الأقل"
    const val ERR_TRANSLATE_NOW = "الترجمة مش متاحة دلوقتي"
    const val ERR_TOO_BIG = "الملف أكبر من 300 ميجا"
    const val ERR_MIME = "نوع الملف مش مدعوم"
    const val ERR_GENERIC = "حصلت مشكلة"

    const val DEFAULT_ONCE_SECONDS = 15
    const val DEFAULT_DISAPPEAR = "01:00:00"
    const val MAX_BYTES = 300L * 1024 * 1024
    /** أول موعد جاهز لما تختار «رسالة مجدولة»: بعد ١٠ دقايق. */
    const val DEFAULT_SCHEDULE_MINUTES = 10

    val KINDS: List<BagKind> = BagKind.values().toList()

    /** نفس ترتيب الشبكة في RN — ٩ أنواع. */
    val OPTIONS: List<BagOption> = listOf(
        BagOption(BagKind.image, "صورة", "🖼"),
        BagOption(BagKind.camera, "كاميرا", "📷"),
        BagOption(BagKind.video, "فيديو", "🎬"),
        BagOption(BagKind.file, "ملف", "📄"),
        BagOption(BagKind.location, "موقعي", "📍"),
        BagOption(BagKind.contact, "جهة اتصال", "👤"),
        BagOption(BagKind.scheduled, "رسالة مجدولة", "🕒"),
        BagOption(BagKind.temporary, "رسالة مؤقتة", "⏱"),
        BagOption(BagKind.translate, "ترجمة قبل الإرسال", "🌐"),
    )

    val ACCENT: Map<BagKind, BagAccent> = mapOf(
        BagKind.image to BagAccent("image-outline", 0xFFF2C85B),
        BagKind.camera to BagAccent("camera-outline", 0xFFE8923A),
        BagKind.video to BagAccent("videocam-outline", 0xFFE0607E),
        BagKind.file to BagAccent("document-outline", 0xFF5B9BE6),
        BagKind.location to BagAccent("location-outline", 0xFF3CC59B),
        BagKind.contact to BagAccent("person-outline", 0xFFA66BDF),
        BagKind.scheduled to BagAccent("time-outline", 0xFFF2C85B),
        BagKind.temporary to BagAccent("timer-outline", 0xFFE07A4F),
        BagKind.translate to BagAccent("language-outline", 0xFF38C1C9),
    )

    /** مدد العرض بعد الفتح (ثواني) — `[10, 15, 30, 60]`. */
    val ONCE_SECONDS: List<Int> = listOf(10, 15, 30, 60)

    /** اختيارات الموعد (دقايق) — `[1, 10, 60, 1440]`. */
    val SCHEDULED_MINUTES: List<Int> = listOf(1, 10, 60, 1440)

    val TEMPORARY: List<TemporaryOption> = listOf(
        TemporaryOption("01:00:00", "تختفي بعد ساعة"),
        TemporaryOption("24:00:00", "تختفي بعد يوم"),
    )

    fun accent(kind: BagKind): BagAccent = ACCENT[kind] ?: BagAccent("ellipse-outline", 0xFFF2C85B)

    /** نص زرار الموعد زي RN: «بكرة» / «بعد ساعة» / «بعد ١٠ د». */
    fun scheduledLabel(minutes: Int): String = when {
        minutes == 1440 -> "بكرة"
        minutes < 60 -> "بعد $minutes د"
        else -> "بعد ساعة"
    }

    /** نص مدة العرض: «دقيقة» للستين، وغير كده «Nث». */
    fun onceLabel(seconds: Int): String = if (seconds == 60) "دقيقة" else "${seconds}ث"

    /** نفس شرط `canSubmit` في RN بالحرف. */
    fun canSubmit(
        kind: BagKind?,
        hasMedia: Boolean,
        hasLocation: Boolean,
        hasContact: Boolean,
        caption: String,
        hasTranslation: Boolean,
        hasScheduledAt: Boolean,
    ): Boolean = when (kind) {
        BagKind.image, BagKind.camera, BagKind.video, BagKind.file, BagKind.audio -> hasMedia
        BagKind.location -> hasLocation
        BagKind.contact -> hasContact
        BagKind.scheduled -> caption.isNotBlank() && hasScheduledAt
        BagKind.temporary -> caption.isNotBlank()
        BagKind.translate -> hasTranslation
        else -> false
    }

    /** جسم الرسالة اللي بيتحفظ — نفس صياغة `sendFromBag` في RN. */
    fun bodyFor(payload: BagPayload): String {
        payload.media?.let { m -> return payload.body.ifBlank { if (m.mime.startsWith("image")) "صورة" else "مرفق" } }
        payload.location?.let { l ->
            return payload.body.ifBlank {
                "📍 " + String.format(java.util.Locale.US, "%.4f, %.4f", l.latitude, l.longitude)
            }
        }
        payload.contact?.let { c ->
            return payload.body.ifBlank { "👤 " + c.name + (c.phone?.let { " · " + it } ?: "") }
        }
        return payload.body
    }

    /** نوع الميديا اللي بيتخزن في `direct_messages.media_type` زي RN. */
    fun mediaTypeFor(payload: BagPayload): String? {
        payload.media?.let { m ->
            val mime = m.mime.lowercase()
            return when {
                mime.startsWith("image") -> mime
                mime.startsWith("video") -> "video"
                mime.startsWith("audio") -> "audio"
                else -> payload.kind.key
            }
        }
        payload.location?.let { return "location" }
        payload.contact?.let { return "contact" }
        return when (payload.kind) {
            BagKind.temporary, BagKind.translate -> null
            else -> payload.kind.key
        }
    }

    /**
     * الحمولة اللي بتتبعت — نفس تفريعات `submit()` في RN (كل نوع بياخد حقوله وبس).
     * الشيت بينده على الدالة دي، والاختبار بيقيسها من غير أي واجهة.
     */
    fun payloadFor(
        kind: BagKind,
        body: String,
        media: PickedMedia? = null,
        location: BagLocation? = null,
        contact: BagContact? = null,
        onceView: Boolean = false,
        onceSeconds: Int = DEFAULT_ONCE_SECONDS,
        scheduledAt: String? = null,
        disappearAfter: String? = null,
        translation: String = "",
    ): BagPayload = when (kind) {
        BagKind.scheduled -> BagPayload(kind, body.trim(), scheduledAt = scheduledAt)
        BagKind.temporary -> BagPayload(kind, body.trim(), disappearAfter = disappearAfter ?: DEFAULT_DISAPPEAR)
        BagKind.translate -> BagPayload(kind, translation, translateBeforeSend = true)
        else -> BagPayload(
            kind = kind,
            body = body,
            media = media,
            location = location,
            contact = contact,
            onceView = onceView,
            onceSeconds = onceSeconds,
        )
    }

    /** رسالة حالة جهات الاتصال: الرفض ليه رسالته، والفاضي ليه رسالته، والجاهز مالوش رسالة. */
    fun contactsMessage(denied: Boolean, count: Int): String? = when {
        denied -> ERR_CONTACTS_PERM
        count == 0 -> ERR_NO_CONTACTS
        else -> null
    }

    /** رسالة التحقق من الملف — `validateMedia` في RN. */
    fun validateMedia(m: PickedMedia): String? {
        if (m.size != null && m.size > MAX_BYTES) return ERR_TOO_BIG
        val allowed = listOf("image/", "video/", "audio/", "application/", "text/")
        if (allowed.none { m.mime.startsWith(it) }) return ERR_MIME
        return null
    }
}
