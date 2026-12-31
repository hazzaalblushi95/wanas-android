package app.wanas.data

/**
 * فهرس شاشات الإعدادات — **ملف مولّد** من `rn/lib/settings-index.ts` و`rn/lib/settings-keys.json`
 * بـ`scripts/gen_settings_index.py`. متعدّلش بالإيد.
 */
data class SettingsEntry(
    val title: String,
    val sub: String,
    val icon: String,
    val route: String,
    /** كلمات البحث العربية/الإنجليزية من `settings-keys.json` */
    val keys: String,
)

object SettingsIndex {
    val entries: List<SettingsEntry> = listOf(
        SettingsEntry(title = "حسابي وبياناتي", sub = "الاسم واسم المستخدم والإيميل والبيانات", icon = "person-outline", route = "/account", keys = "account profile username email password data export delete حساب بيانات باسورد كلمة السر ايميل مسح حذف الحساب"),
        SettingsEntry(title = "الخصوصية والقفل", sub = "مين يشوف إيه، وقفل التطبيق", icon = "lock-closed-outline", route = "/privacy", keys = "privacy lock pin close circle blocked block حظر الدائرة القريبة قفل خصوصية"),
        SettingsEntry(title = "المحظورين", sub = "قايمة المحظورين وفك الحظر", icon = "ban-outline", route = "/(tabs)/messages?focus=blocked", keys = "blocked block list unblock المحظورين حظر فك الحظر محظور"),
        SettingsEntry(title = "حالة النشاط", sub = "مين يشوفك نشط دلوقتي", icon = "pulse-outline", route = "/(tabs)/messages?focus=activity", keys = "activity status online last seen hide نشط اونلاين اخر ظهور اخفاء حالة النشاط"),
        SettingsEntry(title = "الإشعارات", sub = "التنبيهات والرنّات", icon = "notifications-outline", route = "/notifications", keys = "notifications alerts push تنبيهات اشعارات"),
        SettingsEntry(title = "الصوتيات", sub = "أصوات التطبيق", icon = "volume-high-outline", route = "/sounds", keys = "sounds sfx volume صوت اصوات صوتيات"),
        SettingsEntry(title = "الوضع الهادئ", sub = "كتم التنبيهات في أوقات محددة", icon = "moon-outline", route = "/quiet-mode", keys = "quiet mode do not disturb dnd هادي هادئ"),
        SettingsEntry(title = "اللغة", sub = "لغة التطبيق", icon = "language-outline", route = "/language", keys = "language لغة عربي english francais"),
        SettingsEntry(title = "اللغات والترجمة", sub = "اللهجة والترجمة", icon = "chatbubbles-outline", route = "/dialect", keys = "translate translation dialect لهجة ترجمة"),
        SettingsEntry(title = "التشغيل والبيانات", sub = "تشغيل تلقائي وتوفير البيانات وجودة الميديا", icon = "play-circle-outline", route = "/settings-media", keys = "autoplay data saver wifi quality media تشغيل تلقائي توفير بيانات واي فاي جودة"),
        SettingsEntry(title = "التحقق بخطوتين", sub = "حماية حسابك بتطبيق مصادقة", icon = "shield-checkmark-outline", route = "/two-factor", keys = "2fa two factor authenticator security خطوتين حماية مصادقة"),
        SettingsEntry(title = "مركز الأمان", sub = "حماية الحساب والأجهزة", icon = "shield-outline", route = "/safety", keys = "safety security devices sessions امان أمان اجهزة"),
        SettingsEntry(title = "كلمات مكتومة", sub = "اخفي منشورات فيها كلمات معينة", icon = "volume-mute-outline", route = "/muted-words", keys = "muted words filter كلمات مكتومة كتم"),
        SettingsEntry(title = "حدود صحية", sub = "تنبيهات وقت الاستخدام", icon = "heart-outline", route = "/wellbeing", keys = "wellbeing screen time limit health وقت الاستخدام صحة حدود"),
        SettingsEntry(title = "إعدادات ركنك", sub = "كل اللي يخص ملفك", icon = "settings-outline", route = "/profile-settings", keys = "profile settings corner ركن ملف شخصي"),
        SettingsEntry(title = "بصمة صوتي وخصوصية البيانات", sub = "مين يشوف مدينتك وشغلك ورابطك", icon = "mic-outline", route = "/profile-extras", keys = "voice print city work link بصمة صوت مدينة شغل"),
        SettingsEntry(title = "التوثيق وشارات ونس", sub = "اطلب الشارة", icon = "ribbon-outline", route = "/verification", keys = "verification badge توثيق شارة"),
        SettingsEntry(title = "الزوار", sub = "مين زار ركنك", icon = "eye-outline", route = "/visitors", keys = "visitors زوار"),
        SettingsEntry(title = "بطاقتي", sub = "كود يفتح ركنك بمسحة", icon = "qr-code-outline", route = "/my-card", keys = "my card qr بطاقة كود"),
        SettingsEntry(title = "مركز المساعدة", sub = "أسئلة وإجابات", icon = "help-circle-outline", route = "/help", keys = "help faq support مساعدة اسئلة"),
        SettingsEntry(title = "الشروط والخصوصية", sub = "السياسات", icon = "document-text-outline", route = "/legal", keys = "terms legal policy شروط سياسة"),
    )

    /** يشيل التشكيل ويوحّد الألف والياء والتاء المربوطة — نفس `normSearch` في RN. */
    fun normSearch(input: String): String {
        val noTashkeel = Regex("[\\u064B-\\u065F\\u0670\\u0640]").replace(input.lowercase(), "")
        return noTashkeel
            .replace(Regex("[\\u0623\\u0625\\u0622]"), "\\u0627")
            .replace(Regex("\\u0649"), "\\u064A")
            .replace(Regex("\\u0629"), "\\u0647")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * نتيجة البحث: كل كلمة في الاستعلام لازم تكون موجودة في (العنوان · الشرح · الكلمات المفتاحية)،
     * وبترجع ٨ نتائج بالكتير — نفس `searchSettings` في RN.
     */
    fun search(query: String, extra: List<SettingsEntry> = emptyList(), limit: Int = 8): List<SettingsEntry> {
        val n = normSearch(query)
        if (n.isEmpty()) return emptyList()
        val words = n.split(" ").filter { it.isNotEmpty() }
        return (extra + entries).filter { e ->
            val hay = normSearch(e.title + " " + e.sub + " " + e.keys)
            words.all { hay.contains(it) }
        }.take(limit)
    }
}
