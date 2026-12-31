package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.wanas.data.PrivacySettings
import app.wanas.data.SettingsEntry
import app.wanas.data.SettingsIndex
import app.wanas.ui.icons.IonIcon
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


@Composable
private fun SettingsRow(label: String, desc: String, value: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalWanasColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(c.surface, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = c.text,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = value,
            onCheckedChange = onChange,
            modifier = Modifier.semantics { contentDescription = desc },
        )
    }
}


/**
 * مسارات فهرس RN ← التنقل بتاعنا.
 * `/(tabs)/…` مش راوت عندنا (التابات بتتبدّل من الشل)، و`?kind=` بيتشال لأن
 * شاشة المحتوى بتفتح على نوعها من جوّه.
 */
object SettingsRoutes {
    const val BACK_TO_TAB = "back"

    /** ترتيب التابات في RN ← ترتيبنا في HomeShell (`TABS`): home · video · councils · chat · profile. */
    private val RN_TAB_INDEX = mapOf(
        "/(tabs)/index" to 0,
        "/(tabs)/home" to 0,
        "/(tabs)/video" to 1,
        "/(tabs)/councils" to 2,
        "/(tabs)/messages" to 3,
        "/(tabs)/chat" to 3,
        "/(tabs)/profile" to 4,
    )

    /** مسارات RN اللي عندنا شاشة تانية بتعمل نفس الشغل. */
    private val RN_ALIAS = mapOf(
        "/(tabs)/stories" to "/stories",
        "/clips" to "tab:1",
    )

    fun tabIndex(route: String?): Int? = RN_TAB_INDEX[route]

    fun target(route: String?): String? = when {
        route == null -> null
        RN_TAB_INDEX.containsKey(route) -> BACK_TO_TAB
        RN_ALIAS.containsKey(route) -> RN_ALIAS[route]
        else -> route.substringBefore("?")
    }

    /** المدخل بيودّي لشاشة حقيقية (مش Placeholder) — ولا إجراء حقيقي زي إشعار التجربة. */
    fun works(route: String?, label: String): Boolean {
        val t = target(route)
        if (t == null) return label == TEST_PUSH_LABEL
        if (t == BACK_TO_TAB) return true
        if (t.startsWith("tab:")) return t.removePrefix("tab:").toIntOrNull() in 0..4
        return Routes.ALL.contains(t)
    }

    const val TEST_PUSH_LABEL = "ابعتلي إشعار تجربة"
}


/** صف واحد من فهرس RN: أيقونة (أو إيموجي للمميزات) + العنوان + سهم. */
@Composable
private fun IndexRow(entry: SettingsEntry, onClick: () -> Unit) {
    val c = LocalWanasColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .background(c.surface, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .semantics { contentDescription = "مدخل " + entry.label },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (entry.kind == "extra") {
            Text(entry.icon, style = MaterialTheme.typography.bodyMedium)
        } else {
            IonIcon(name = entry.icon, size = 18.dp, tint = c.goldText)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(entry.label, style = MaterialTheme.typography.bodyMedium, color = c.text)
            entry.sub?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
        }
        Text("‹", style = MaterialTheme.typography.bodyMedium, color = c.muted)
    }
}

/** الإعدادات — فهرس RN كامل + الخصوصية والأمان اللي بتتحفظ على السيرفر في profiles. */
@Composable
fun SettingsScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    val ctx2 = androidx.compose.ui.platform.LocalContext.current
    var s by remember { mutableStateOf(PrivacySettings()) }
    var loaded by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }

    fun save(next: PrivacySettings) {
        s = next
        scope.launch {
            val err = withContext(Dispatchers.IO) { client.savePrivacy(next) }
            // بنخزّن علامة بدل النص المترجم: النص بيتحسب وقت الرسم، فلو المستخدم
            // غيّر اللغة بعد الحفظ السطر مايفضلش بلغة قديمة.
            note = err ?: "__saved__"
        }
    }

    LaunchedEffect(Unit) {
        val p = withContext(Dispatchers.IO) { client.privacy() }
        s = p
        loaded = true
        android.util.Log.i(
            "WanasSettings",
            "loaded followers=${p.hideFollowers} following=${p.hideFollowing} friends=${p.hideFriends} " +
                "locked=${p.locked} tags=${p.tagPolicy}",
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .padding(bottom = 28.dp)
            .semantics { contentDescription = "شاشة الإعدادات" },
    ) {
        Text(
            Lang.t("common.back"),
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من الإعدادات" },
        )
        Spacer(Modifier.height(6.dp))
        Text(Lang.t("settings.title"), style = MaterialTheme.typography.titleMedium, color = c.text)
        Text(
            Lang.t("settings.subtitle"),
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
        )
        Spacer(Modifier.height(12.dp))
        // ── فهرس RN كامل (بند ٢٧٧) — نفس الأقسام والترتيب والنصوص ──
        SettingsIndex.sections.forEach { section ->
            Spacer(Modifier.height(10.dp))
            Text(section.title, style = MaterialTheme.typography.labelLarge, color = c.muted)
            Spacer(Modifier.height(4.dp))
            section.entries.forEach { entry ->
                IndexRow(entry) {
                    val t = SettingsRoutes.target(entry.route)
                    when {
                        t == SettingsRoutes.BACK_TO_TAB -> {
                            val idx = SettingsRoutes.tabIndex(entry.route)
                            if (idx != null && idx != 4) Nav.toTab(idx) else onBack()
                        }
                        t != null && t.startsWith("tab:") -> Nav.toTab(t.removePrefix("tab:").toInt())
                        t != null -> {
                            android.util.Log.i("WanasSettings", "INDEX_OPEN label=${entry.label} route=$t")
                            Nav.to(t)
                        }
                        entry.label == SettingsRoutes.TEST_PUSH_LABEL -> scope.launch {
                            note = ""
                            val st = withContext(Dispatchers.IO) { client.pushDispatchStatus(8) }
                            note = if (st == "sent") "اتبعت، هيوصلك في دقيقة تقريبًا" else "حالة إشعار التجربة: $st"
                            android.util.Log.i("WanasSettings", "TEST_PUSH status=$st")
                        }
                        else -> android.util.Log.i(
                            "WanasSettings",
                            "INDEX_NO_ROUTE label=${entry.label} route=${entry.route}",
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("الخصوصية والأمان", style = MaterialTheme.typography.labelLarge, color = c.muted)
        Spacer(Modifier.height(6.dp))
        if (!loaded) {
            Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            return@Column
        }
        SettingsRow(Lang.t("settings.hideFollowers"), "سويتش اخفاء المتابعين", s.hideFollowers) { save(s.copy(hideFollowers = it)) }
        SettingsRow(Lang.t("settings.hideFollowing"), "سويتش اخفاء المتابَعين", s.hideFollowing) { save(s.copy(hideFollowing = it)) }
        SettingsRow(Lang.t("settings.hideFriends"), "سويتش اخفاء الأصدقاء", s.hideFriends) { save(s.copy(hideFriends = it)) }
        SettingsRow(Lang.t("settings.lockAccount"), "سويتش قفل الحساب", s.locked) { save(s.copy(locked = it)) }
        Spacer(Modifier.height(10.dp))
        Text(
            Lang.t("settings.whoMentions"),
            style = MaterialTheme.typography.labelLarge,
            color = c.muted,
        )
        Spacer(Modifier.height(6.dp))
        Row {
            listOf("everyone" to Lang.t("settings.everyone"), "friends" to Lang.t("settings.friends"), "nobody" to Lang.t("settings.nobody")).forEach { (key, label) ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (s.tagPolicy == key) c.goldText else c.muted,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .background(c.surface, RoundedCornerShape(20.dp))
                        .clickable { save(s.copy(tagPolicy = key)) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .semantics { contentDescription = "منشن $label" },
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(Lang.t("settings.language"), style = MaterialTheme.typography.labelLarge, color = c.muted)
        Spacer(Modifier.height(4.dp))
        Text(
            Lang.t("settings.languageHint"),
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
        )
        Spacer(Modifier.height(6.dp))
        val langPrefs = remember { ctx2.getSharedPreferences("wanas_lang", android.content.Context.MODE_PRIVATE) }
        val langCode = LangMode.code
        Row {
            Lang.OPTIONS.forEach { opt ->
                Text(
                    opt.native,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (langCode == opt.code) c.goldText else c.muted,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .background(if (langCode == opt.code) c.goldSoft else c.surface, RoundedCornerShape(20.dp))
                        .clickable {
                            LangMode.code = opt.code
                            langPrefs.edit().putString("code", opt.code).apply()
                            scope.launch {
                                withContext(Dispatchers.IO) { client.saveLang(opt.code) }
                            }
                            android.util.Log.i(
                                "WanasLang",
                                "LANG_SET code=${opt.code} rtl=${Lang.isRtl(opt.code)} dir=${if (Lang.isRtl(opt.code)) "rtl" else "ltr"}",
                            )
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .semantics { contentDescription = "لغة ${opt.native}" },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            Lang.t("settings.rtl") + ": " + if (Lang.isRtl(langCode)) Lang.t("settings.rtlRtl") else Lang.t("settings.rtlLtr"),
            style = MaterialTheme.typography.bodySmall,
            color = c.goldText,
        )

        Spacer(Modifier.height(14.dp))
        Text(Lang.t("settings.theme"), style = MaterialTheme.typography.labelLarge, color = c.muted)
        Spacer(Modifier.height(6.dp))
        val themePrefs = remember { ctx2.getSharedPreferences("wanas_theme", android.content.Context.MODE_PRIVATE) }
        val themeMode = ThemeMode.value
        Row {
            listOf("dark" to Lang.t("settings.dark"), "light" to Lang.t("settings.light"), "system" to Lang.t("settings.system")).forEach { (key, label) ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (themeMode == key) c.goldText else c.muted,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .background(c.surface, RoundedCornerShape(20.dp))
                        .clickable {
                            ThemeMode.value = key
                            themePrefs.edit().putString("mode", key).apply()
                            android.util.Log.i("WanasTheme", "chosen=$key")
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .semantics { contentDescription = "ثيم $label" },
                )
            }
        }
        if (note.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                if (note == "__saved__") Lang.t("settings.saved") else note,
                style = MaterialTheme.typography.bodySmall,
                color = if (note == "__saved__") c.goldText else c.red,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface2, RoundedCornerShape(999.dp))
                    .padding(horizontal = 14.dp, vertical = 9.dp)
                    .semantics { contentDescription = "حالة حفظ الإعدادات" },
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}
