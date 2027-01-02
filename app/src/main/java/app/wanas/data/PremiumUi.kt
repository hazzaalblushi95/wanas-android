package app.wanas.data

/**
 * بند ٨٠ — لغة التصميم المعتمدة للكروت والعناوين، منقولة من `components/premium-ui.tsx`:
 * عنوان قسم بأيقونة في بلاطة، بلاطة كبيرة بهالة ذهبية، أيقونة مرسومة لو ليها مقابل،
 * وحالة فاضية بأيقونة كبيرة ونص.
 */
object PremiumUi {

    /** أيقونة Ionicons → اسم الرسمة المرسومة (نفس الجدول في RN). */
    val ION_TO_ART = mapOf(
        "image-outline" to "camera", "images-outline" to "camera", "videocam-outline" to "videocam",
        "document-outline" to "doc", "document-text-outline" to "doc",
        "mic-outline" to "mic", "sparkles-outline" to "sparkle", "musical-notes-outline" to "music",
        "link-outline" to "link", "pin-outline" to "pushpin", "pricetag-outline" to "tag",
        "notifications-off-outline" to "mute", "people-circle-outline" to "users", "location-outline" to "pin",
        "briefcase-outline" to "briefcase", "school-outline" to "cap", "heart-outline" to "heart",
        "flag-outline" to "sign", "ban-outline" to "close", "radio-button-on-outline" to "record",
        "lock-closed-outline" to "lock", "create-outline" to "pencil", "add-circle-outline" to "sparkle",
        "stats-chart-outline" to "chart", "mail-unread-outline" to "envelope", "radio-outline" to "record",
        "archive-outline" to "briefcase", "settings-outline" to "gear", "mic" to "mic",
        "play-circle-outline" to "clapper", "shield-checkmark-outline" to "shield",
        "cloud-download-outline" to "doc", "trash-outline" to "close", "key-outline" to "key",
        "call-outline" to "phone", "volume-high-outline" to "speaker", "moon-outline" to "moon",
        "bookmark-outline" to "star", "time-outline" to "clock", "people-outline" to "users",
        "gift-outline" to "gift", "camera-outline" to "camera", "chatbubble-ellipses-outline" to "chat",
        "trophy-outline" to "trophy", "eye-outline" to "user", "qr-code-outline" to "link", "cash-outline" to "bag",
    )

    /** البلاطة الصغيرة جنب العنوان. */
    const val TILE = 36
    /** البلاطة الكبيرة للهيرو. */
    const val HERO = 64
    /** أيقونة الحالة الفاضية. */
    const val EMPTY_ICON = 52
    const val EMPTY_TILE = 84

    /** اسم الرسمة لو الأيقونة ليها مقابل مرسوم، وإلا null (يعني أيقونة النظام). */
    fun artFor(name: String?): String? = ION_TO_ART[name ?: ""]

    /** الأيقونة المرسومة بتتعرض أكبر ١.٢٥× زي RN. */
    fun drawnSize(size: Int): Int = Math.round(size * 1.25f)

    /** مقاس بلاطة الهيرو = المقاس + ١٤، ونصف قطرها = المقاس ÷ ٢.٤. */
    fun heroTileSize(size: Int): Int = size + 14

    fun heroRadius(size: Int): Float = (size + 14) / 2.4f

    /** المقاسات الافتراضية محمية من القيم الصفرية أو السالبة. */
    fun safeSize(size: Int, fallback: Int): Int = if (size <= 0) fallback else size
}
