package app.wanas.ui

/**
 * لغة الواجهة — عربي / إنجليزي / فرنسي / ألماني (بند ٢٧٩).
 *
 * - الاختيار بيتحفظ على الجهاز في `wanas_lang` وبيتبعت كمان على `profiles.lang`.
 * - `Lang.t("key")` بترجّع النص بلغة الواجهة؛ لو المفتاح مش مترجم بيرجع للإنجليزي وبعده للعربي.
 * - العربي هو الوحيد RTL في اللغات الأربعة، والباقي LTR — والاتجاه بيتغيّر فورًا من غير إعادة تشغيل.
 */
object LangMode {
    private val state = androidx.compose.runtime.mutableStateOf("ar")
    var code: String
        get() = state.value
        set(v) {
            state.value = v
        }
}

object Lang {

    data class Option(val code: String, val label: String, val native: String)

    val OPTIONS = listOf(
        Option("ar", "العربي", "العربية"),
        Option("en", "الإنجليزي", "English"),
        Option("fr", "الفرنسي", "Français"),
        Option("de", "الألماني", "Deutsch"),
    )

    /** لغات RTL — العربي بس من الأربعة، والقايمة مفتوحة لو اتضافت لغات تانية. */
    private val RTL = setOf("ar", "ur", "fa", "he", "ckb", "ps", "sd", "ug", "yi", "dv")

    fun isRtl(code: String = LangMode.code): Boolean = code in RTL

    private val AR = mapOf(
        "home.feed" to "الموجز",
        "home.loading" to "بنجيب المنشورات…",
        "home.empty" to "مفيش منشورات تظهر دلوقتي",
        "home.emptyHint" to "حساب الاختبار لسه متابعش حد — مفيش منشورات في الموجز.",
        "home.whoReacted" to "اللي تفاعلوا",
        "home.noReactions" to "لسه محدش تفاعل على البوست ده.",
        "home.accountLoading" to "بنجيب حسابك…",
        "home.accountConnected" to "متصل بحسابك على ونس",
        "home.accountMissing" to "مفيش بيانات من السيرفر",
        "common.placeholder" to "الشاشة دي لسه فاضية — هتتبني في المرحلة الجاية.",
        "tab.home" to "الرئيسية",
        "tab.video" to "الفيديو",
        "tab.councils" to "المجالس",
        "tab.chat" to "الونسة",
        "tab.profile" to "الملف الشخصي",
        "shell.greeting" to "هتونسنا النهارده؟",
        "shell.assistant" to "مساعد ونس",
        "shell.notifications" to "الإشعارات",
        "shell.search" to "بحث",
        "common.back" to "رجوع",
        "common.cancel" to "إلغاء",
        "common.save" to "احفظ",
        "common.send" to "إرسال",
        "common.loading" to "بنجهّز…",
        "common.error" to "حصلت مشكلة — جرّب تاني",
        "common.retry" to "جرّب تاني",
        "common.soon" to "الشاشة دي جاية في الجولة الجاية.",
        "settings.title" to "الإعدادات",
        "settings.subtitle" to "الخصوصية والأمان — بيتحفظوا على السيرفر",
        "settings.hideFollowers" to "اخفي متابعيني",
        "settings.hideFollowing" to "اخفي اللي بتتابعهم",
        "settings.hideFriends" to "اخفي أصدقائي",
        "settings.lockAccount" to "اقفل حسابي",
        "settings.whoMentions" to "مين يقدر يعمل منشن لك",
        "settings.everyone" to "الكل",
        "settings.friends" to "الأصدقاء",
        "settings.nobody" to "محدش",
        "settings.theme" to "الثيم",
        "settings.dark" to "داكن",
        "settings.light" to "فاتح",
        "settings.system" to "حسب النظام",
        "settings.language" to "اللغة",
        "settings.languageHint" to "لما تختار لغة، واجهة البرنامج كلها بتتحول لها.",
        "settings.saved" to "اتحفظ",
        "settings.rtl" to "اتجاه الواجهة",
        "settings.rtlRtl" to "من اليمين للشمال",
        "settings.rtlLtr" to "من الشمال لليمين",
    )

    private val EN = mapOf(
        "home.feed" to "Feed",
        "home.loading" to "Fetching posts…",
        "home.empty" to "No posts to show right now",
        "home.emptyHint" to "This test account follows nobody yet — the feed is empty.",
        "home.whoReacted" to "Who reacted",
        "home.noReactions" to "Nobody reacted to this post yet.",
        "home.accountLoading" to "Loading your account…",
        "home.accountConnected" to "Connected to your Wanas account",
        "home.accountMissing" to "No data from the server",
        "common.placeholder" to "This screen is still empty — it comes in the next stage.",
        "tab.home" to "Home",
        "tab.video" to "Video",
        "tab.councils" to "Councils",
        "tab.chat" to "Chat",
        "tab.profile" to "Profile",
        "shell.greeting" to "Shall we hang out today?",
        "shell.assistant" to "Wanas assistant",
        "shell.notifications" to "Notifications",
        "shell.search" to "Search",
        "common.back" to "Back",
        "common.cancel" to "Cancel",
        "common.save" to "Save",
        "common.send" to "Send",
        "common.loading" to "Getting ready…",
        "common.error" to "Something went wrong — try again",
        "common.retry" to "Try again",
        "common.soon" to "This screen is coming in the next round.",
        "settings.title" to "Settings",
        "settings.subtitle" to "Privacy and safety — saved on the server",
        "settings.hideFollowers" to "Hide my followers",
        "settings.hideFollowing" to "Hide who I follow",
        "settings.hideFriends" to "Hide my friends",
        "settings.lockAccount" to "Lock my account",
        "settings.whoMentions" to "Who can mention you",
        "settings.everyone" to "Everyone",
        "settings.friends" to "Friends",
        "settings.nobody" to "Nobody",
        "settings.theme" to "Theme",
        "settings.dark" to "Dark",
        "settings.light" to "Light",
        "settings.system" to "System",
        "settings.language" to "Language",
        "settings.languageHint" to "Pick a language and the whole interface follows it.",
        "settings.saved" to "Saved",
        "settings.rtl" to "Layout direction",
        "settings.rtlRtl" to "Right to left",
        "settings.rtlLtr" to "Left to right",
    )

    private val FR = mapOf(
        "home.feed" to "Fil",
        "home.loading" to "Chargement des publications…",
        "home.empty" to "Aucune publication pour le moment",
        "home.emptyHint" to "Ce compte de test ne suit personne — le fil est vide.",
        "home.whoReacted" to "Qui a réagi",
        "home.noReactions" to "Personne n a réagi à cette publication.",
        "home.accountLoading" to "Chargement de votre compte…",
        "home.accountConnected" to "Connecté à votre compte Wanas",
        "home.accountMissing" to "Aucune donnée du serveur",
        "common.placeholder" to "Cet écran est encore vide — il arrive à la prochaine étape.",
        "tab.home" to "Accueil",
        "tab.video" to "Vidéo",
        "tab.councils" to "Conseils",
        "tab.chat" to "Discussion",
        "tab.profile" to "Profil",
        "shell.greeting" to "On se retrouve aujourd'hui ?",
        "shell.assistant" to "Assistant Wanas",
        "shell.notifications" to "Notifications",
        "shell.search" to "Recherche",
        "common.back" to "Retour",
        "common.cancel" to "Annuler",
        "common.save" to "Enregistrer",
        "common.send" to "Envoyer",
        "common.loading" to "Préparation…",
        "common.error" to "Un problème est survenu — réessayez",
        "common.retry" to "Réessayer",
        "common.soon" to "Cet écran arrive au prochain tour.",
        "settings.title" to "Paramètres",
        "settings.subtitle" to "Confidentialité et sécurité — enregistrées sur le serveur",
        "settings.hideFollowers" to "Masquer mes abonnés",
        "settings.hideFollowing" to "Masquer mes abonnements",
        "settings.hideFriends" to "Masquer mes amis",
        "settings.lockAccount" to "Verrouiller mon compte",
        "settings.whoMentions" to "Qui peut vous mentionner",
        "settings.everyone" to "Tout le monde",
        "settings.friends" to "Amis",
        "settings.nobody" to "Personne",
        "settings.theme" to "Thème",
        "settings.dark" to "Sombre",
        "settings.light" to "Clair",
        "settings.system" to "Système",
        "settings.language" to "Langue",
        "settings.languageHint" to "Choisissez une langue : toute l'interface la suit.",
        "settings.saved" to "Enregistré",
        "settings.rtl" to "Sens de l'interface",
        "settings.rtlRtl" to "De droite à gauche",
        "settings.rtlLtr" to "De gauche à droite",
    )

    private val DE = mapOf(
        "home.feed" to "Feed",
        "home.loading" to "Beiträge werden geladen…",
        "home.empty" to "Gerade keine Beiträge",
        "home.emptyHint" to "Dieses Testkonto folgt niemandem — der Feed ist leer.",
        "home.whoReacted" to "Wer reagiert hat",
        "home.noReactions" to "Noch hat niemand auf diesen Beitrag reagiert.",
        "home.accountLoading" to "Konto wird geladen…",
        "home.accountConnected" to "Mit deinem Wanas-Konto verbunden",
        "home.accountMissing" to "Keine Daten vom Server",
        "common.placeholder" to "Dieser Bildschirm ist noch leer — er kommt in der nächsten Stufe.",
        "tab.home" to "Start",
        "tab.video" to "Video",
        "tab.councils" to "Runden",
        "tab.chat" to "Chat",
        "tab.profile" to "Profil",
        "shell.greeting" to "Wollen wir uns heute treffen?",
        "shell.assistant" to "Wanas-Assistent",
        "shell.notifications" to "Mitteilungen",
        "shell.search" to "Suche",
        "common.back" to "Zurück",
        "common.cancel" to "Abbrechen",
        "common.save" to "Speichern",
        "common.send" to "Senden",
        "common.loading" to "Wird vorbereitet…",
        "common.error" to "Etwas ist schiefgelaufen — versuch es erneut",
        "common.retry" to "Erneut versuchen",
        "common.soon" to "Dieser Bildschirm kommt in der nächsten Runde.",
        "settings.title" to "Einstellungen",
        "settings.subtitle" to "Privatsphäre und Sicherheit — auf dem Server gespeichert",
        "settings.hideFollowers" to "Meine Follower verbergen",
        "settings.hideFollowing" to "Wem ich folge verbergen",
        "settings.hideFriends" to "Meine Freunde verbergen",
        "settings.lockAccount" to "Mein Konto sperren",
        "settings.whoMentions" to "Wer dich erwähnen darf",
        "settings.everyone" to "Alle",
        "settings.friends" to "Freunde",
        "settings.nobody" to "Niemand",
        "settings.theme" to "Design",
        "settings.dark" to "Dunkel",
        "settings.light" to "Hell",
        "settings.system" to "System",
        "settings.language" to "Sprache",
        "settings.languageHint" to "Wähle eine Sprache — die ganze Oberfläche folgt ihr.",
        "settings.saved" to "Gespeichert",
        "settings.rtl" to "Schreibrichtung",
        "settings.rtlRtl" to "Von rechts nach links",
        "settings.rtlLtr" to "Von links nach rechts",
    )

    private fun dict(code: String): Map<String, String> = when (code) {
        "en" -> EN
        "fr" -> FR
        "de" -> DE
        else -> AR
    }

    /** النص بلغة الواجهة الحالية، وبيرجع للإنجليزي وبعده للعربي وبعده للمفتاح نفسه. */
    fun t(key: String): String {
        val code = LangMode.code
        return dict(code)[key] ?: EN[key] ?: AR[key] ?: key
    }
}
