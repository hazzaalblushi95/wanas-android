package app.wanas.data

/**
 * فهرس الإعدادات — **ملف مولّد** من `rn/app/guide.tsx` بـ`scripts/gen_settings_index.py`.
 * متعدّلش بالإيد: عدّل المولّد وشغّله تاني، والاختبار بيقارن الناتج بالفيكستشر.
 */
data class SettingsEntry(
    val label: String,
    val icon: String,
    val route: String?,
    val sub: String?,
    /** key · menu · extra */
    val kind: String,
    /** النص في RN فيه رقم متغيّر (عدد الأصدقاء/المحفوظات…) */
    val dynamic: Boolean,
)

data class SettingsSection(val title: String, val entries: List<SettingsEntry>)

object SettingsIndex {
    val sections: List<SettingsSection> = listOf(
        SettingsSection(
            title = "مفاتيحك",
            entries = listOf(
                SettingsEntry(label = "ركنك", icon = "person", route = "/(tabs)/profile", sub = null, kind = "key", dynamic = false),
                SettingsEntry(label = "مجالس", icon = "mic", route = "/(tabs)/councils", sub = null, kind = "key", dynamic = false),
                SettingsEntry(label = "قصص", icon = "albums", route = "/(tabs)/stories", sub = null, kind = "key", dynamic = false),
                SettingsEntry(label = "الشّلة", icon = "people", route = "/squad", sub = null, kind = "key", dynamic = false),
                SettingsEntry(label = "الأختام", icon = "pricetags", route = "/stamps", sub = null, kind = "key", dynamic = false),
                SettingsEntry(label = "اكتشف", icon = "compass", route = "/discover", sub = null, kind = "key", dynamic = false),
            ),
        ),
        SettingsSection(
            title = "الأقسام الأساسية",
            entries = listOf(
                SettingsEntry(label = "الأصدقاء", icon = "people-outline", route = "/friends", sub = null, kind = "menu", dynamic = true),
                SettingsEntry(label = "ثيم التطبيق والتبويبات", icon = "color-palette-outline", route = "/chat-theme", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "لوحة معلومات المنشئ", icon = "stats-chart-outline", route = "/creator", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "المحفوظات", icon = "bookmark-outline", route = "/saved", sub = null, kind = "menu", dynamic = true),
                SettingsEntry(label = "ذكريات ونس", icon = "time-outline", route = "/memories", sub = null, kind = "menu", dynamic = true),
                SettingsEntry(label = "اكتشف مع AI", icon = "sparkles-outline", route = "/discover", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "تنزيل محتواي", icon = "cloud-download-outline", route = "/account", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "الستيكرات والأوسمة", icon = "chatbubble-ellipses-outline", route = "/stickers", sub = null, kind = "menu", dynamic = false),
            ),
        ),
        SettingsSection(
            title = "الإعدادات والخصوصية",
            entries = listOf(
                SettingsEntry(label = "الملف الشخصي", icon = "person-outline", route = "/(tabs)/profile", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "الأصدقاء", icon = "people-outline", route = "/friends", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "التوثيق", icon = "shield-checkmark-outline", route = "/verification", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "الخصوصية والأمان", icon = "lock-closed-outline", route = "/account", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "إعدادات المكالمات", icon = "call-outline", route = "/call-settings", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "الأصوات والاهتزاز", icon = "volume-high-outline", route = "/sounds", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "التحقق بخطوتين", icon = "key-outline", route = "/two-factor", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "الإشعارات", icon = "notifications-outline", route = "/notifications", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "التشغيل والجودة وتوفير البيانات", icon = "play-circle-outline", route = "/settings-media", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "إعدادات الرسائل", icon = "chatbubbles-outline", route = "/content-settings?kind=messages", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "إعدادات المنشورات", icon = "newspaper-outline", route = "/content-settings?kind=posts", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "إعدادات المجلس", icon = "people-circle-outline", route = "/content-settings?kind=majlis", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "إعدادات الكليبات", icon = "film-outline", route = "/content-settings?kind=clips", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "الوضع الهادئ", icon = "moon-outline", route = "/quiet-mode", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "كلمات مكتومة", icon = "eye-off-outline", route = "/muted-words", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "الشروط والخصوصية", icon = "document-text-outline", route = "/legal", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "قواعد المجتمع", icon = "people-circle-outline", route = "/community-rules", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "ابعتلي إشعار تجربة", icon = "notifications-outline", route = null, sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "تحديث التطبيق", icon = "arrow-up-circle-outline", route = "/whatsnew", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "مركز الأمان والبلاغات", icon = "shield-outline", route = "/safety", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "بلّغ عن مشكلة", icon = "flag-outline", route = "/support?mode=bug", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "تواصل معنا", icon = "mail-outline", route = "/support?mode=contact", sub = null, kind = "menu", dynamic = false),
                SettingsEntry(label = "لوحة الإشراف", icon = "briefcase-outline", route = "/moderation", sub = null, kind = "menu", dynamic = false),
            ),
        ),
        SettingsSection(
            title = "اللغات والترجمة",
            entries = listOf(
                SettingsEntry(label = "اللغات والترجمة · فصحى ↔ عامية", icon = "language-outline", route = "/dialect", sub = null, kind = "menu", dynamic = false),
            ),
        ),
        SettingsSection(
            title = "المميزات الإضافية",
            entries = listOf(
                SettingsEntry(label = "هدوء الصلاة", icon = "🕌", route = "/prayer", sub = "مواقيت اليوم والتقويم الهجري", kind = "extra", dynamic = false),
                SettingsEntry(label = "كبسولة الذكرى", icon = "🎁", route = "/capsule", sub = "رسالة لنفسك بعد سنة", kind = "extra", dynamic = false),
                SettingsEntry(label = "الشّلة", icon = "👥", route = "/squad", sub = "دائرة صغيرة بونسة ومجلس", kind = "extra", dynamic = false),
                SettingsEntry(label = "بطاقة شكر", icon = "💌", route = "/thank-card", sub = "شكر صوتي قصير لصاحب منشور", kind = "extra", dynamic = false),
                SettingsEntry(label = "حدود صحية", icon = "🌿", route = "/wellbeing", sub = "«ارتاح شوية» بلطف", kind = "extra", dynamic = false),
                SettingsEntry(label = "ونسة الصباح", icon = "☀️", route = "/morning", sub = "سؤال يومي ترد عليه بصوتك", kind = "extra", dynamic = false),
                SettingsEntry(label = "رمضان", icon = "🌙", route = "/ramadan", sub = "تذكير السحور والإفطار", kind = "extra", dynamic = false),
                SettingsEntry(label = "قاموس ونس", icon = "📖", route = "/glossary", sub = "معاني كلمات ونس", kind = "extra", dynamic = false),
                SettingsEntry(label = "اللقطات", icon = "🎬", route = "/clips", sub = "مشغّل الفيديو بالمقاسين", kind = "extra", dynamic = false),
            ),
        ),
        SettingsSection(
            title = "مركز المساعدة",
            entries = listOf(
                SettingsEntry(label = "مركز المساعدة والأسئلة الشائعة", icon = "help-circle-outline", route = "/help", sub = null, kind = "menu", dynamic = false),
            ),
        ),
    )
}
