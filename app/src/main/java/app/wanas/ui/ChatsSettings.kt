package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.GlobalChatSettings
import app.wanas.data.PinStore
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * قسم «الإعدادات» في تاب الونسة — نفس ترتيب ونصوص `messages.tsx` (section === "settings"):
 * الخصوصية (٣ سويتشات + «مين يقدر يراسلني») · الشكل (ثيم الونسة) · عام (٣ سويتشات + PIN + النسخ
 * الاحتياطي) · المحادثات المحظورة.
 */
@Composable
internal fun ChatsSettingsScreen(
    client: SupabaseClient,
    onBack: () -> Unit,
    onOpenTheme: () -> Unit,
) {
    val c = LocalWanasColors.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { GlobalChatSettings(ctx.applicationContext) }
    val pin = remember { PinStore(ctx.applicationContext) }

    var hideActivity by remember { mutableStateOf(store.hideActivity()) }
    var hideTyping by remember { mutableStateOf(store.hideTyping()) }
    var readReceipts by remember { mutableStateOf(store.readReceipts()) }
    var notifications by remember { mutableStateOf(store.notifications()) }
    var sounds by remember { mutableStateOf(store.sounds()) }
    var appLock by remember { mutableStateOf(store.appLock()) }

    var whoCan by remember { mutableStateOf<String?>(null) }
    var whoCanSaved by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    var blocked by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    var backupInfo by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val (who, people) = withContext(Dispatchers.IO) {
            client.messageSettings() to client.blockedPeople()
        }
        whoCan = who
        blocked = people
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "الإعدادات",
                style = MaterialTheme.typography.titleSmall,
                color = c.text,
                modifier = Modifier.weight(1f),
            )
            Text(
                "رجوع",
                style = MaterialTheme.typography.bodySmall,
                color = c.goldText,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.surface2)
                    .clickable { onBack() }
                    .semantics { contentDescription = "رجوع من الإعدادات" }
                    .testTag("chats-settings-back")
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp)
                .semantics { contentDescription = "شاشة إعدادات الونسة" }
                .testTag("chats-settings"),
        ) {
            SectionTitle("الخصوصية")

            GlobalSwitchRow(
                label = "إخفاء حالة النشاط",
                hint = "لكل المحادثات على الجهاز ده",
                value = hideActivity,
                onToggle = { hideActivity = it; store.setHideActivity(it) },
            )
            GlobalSwitchRow(
                label = "إخفاء الكتابة",
                hint = "لكل المحادثات على الجهاز ده",
                value = hideTyping,
                onToggle = { hideTyping = it; store.setHideTyping(it) },
            )
            GlobalSwitchRow(
                label = "إشعار القراءة",
                hint = "لو اتقفل، الطرف الآخر هيشوف تم التسليم فقط",
                value = readReceipts,
                onToggle = { readReceipts = it; store.setReadReceipts(it) },
            )

            // «مين يقدر يراسلني» — بيتطبّق من السيرفر (نفس rpc get/set_message_settings)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface2, RoundedCornerShape(14.dp))
                    .padding(12.dp),
            ) {
                Text(
                    "مين يقدر يراسلني",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.text,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "بيتطبّق من السيرفر: اللي مش مسموح له مش هيقدر يبعتلك. اللي كلمته إنت أولًا يقدر يرد عليك.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "everyone" to "الجميع",
                        "friends" to "الأصدقاء بس",
                        "nobody" to "محدش",
                    ).forEach { (key, label) ->
                        val on = whoCan == key
                        Text(
                            label,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (on) c.background else c.text,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .background(if (on) c.gold else c.surface2, RoundedCornerShape(12.dp))
                                .clickable {
                                    whoCan = key
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { client.setMessageSettings(key) }
                                        val after = withContext(Dispatchers.IO) { client.messageSettings() }
                                        whoCan = after
                                        whoCanSaved = if (ok) after else null
                                        note = if (ok && after == key) null else "ما قدرناش نحفظ الاختيار"
                                        android.util.Log.i(
                                            "WanasChatSettings",
                                            "CHATS_WHO_CAN want=$key saved=$ok after=$after",
                                        )
                                    }
                                }
                                .semantics { contentDescription = "مين يقدر يراسلني $label" }
                                .testTag("chats-who-" + key)
                                .padding(vertical = 13.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
                Text(
                    "الحالي: " + (whoCan ?: "…"),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("chats-who-current"),
                )
            }

            SectionTitle("الشكل")
            UtilityRow(
                title = "ثيم الونسة",
                hint = "شكل الرسائل والمحادثة والمجالس",
                onClick = onOpenTheme,
            )

            SectionTitle("عام")
            GlobalSwitchRow(
                label = "الإشعارات",
                hint = "يتحكم في عرض التنبيهات داخل التطبيق؛ تنبيهات الخلفية من إعدادات Android",
                value = notifications,
                onToggle = { notifications = it; store.setNotifications(it) },
            )
            GlobalSwitchRow(
                label = "الأصوات",
                hint = "يكتم صوت التنبيهات أثناء استخدام التطبيق",
                value = sounds,
                onToggle = { sounds = it; store.setSounds(it) },
            )
            GlobalSwitchRow(
                label = "قفل الونسة",
                hint = "بالبصمة أو رمز PIN لما تخرج من التطبيق أو ترجع له",
                value = appLock,
                onToggle = { on ->
                    // نفس شرط RN: مينفعش تفتح القفل قبل ما تحدد PIN
                    val blockedByPin = on && !pin.hasPin()
                    if (blockedByPin) {
                        note = "حدد رمز PIN الأول (من «رمز PIN» تحت) وبعدها فعّل القفل"
                        android.util.Log.i("WanasChatSettings", "CHATS_APP_LOCK refused=no-pin")
                    } else {
                        appLock = on
                        store.setAppLock(on)
                    }
                },
            )
            PinSettingsCard(pin = pin)
            UtilityRow(
                title = "النسخ الاحتياطي",
                hint = "مشاركة ملف JSON لآخر 5000 رسالة وتفضيلاتك",
                onClick = {
                    android.util.Log.i("WanasChatSettings", "CHATS_BACKUP click=1")
                    scope.launch {
                        val bundle = withContext(Dispatchers.IO) { client.backupBundle(store.asMap()) }
                        if (bundle == null) {
                            backupInfo = "تعذّر إنشاء النسخة الاحتياطية"
                            android.util.Log.w("WanasChatSettings", "CHATS_BACKUP ok=false reason=bundle-null")
                            return@launch
                        }
                        // لازم جوه cache/share عشان الـFileProvider يشاركها (نفس RN: كتابة ثم مشاركة)
                        val file = withContext(Dispatchers.IO) {
                            runCatching {
                                val dir = java.io.File(ctx.cacheDir, "share").apply { mkdirs() }
                                val f = java.io.File(dir, "wanas-messages-backup-" + System.currentTimeMillis() + ".json")
                                f.writeText(bundle)
                                f
                            }.getOrNull()
                        }
                        val shared = if (file == null) false else withContext(Dispatchers.Main) {
                            runCatching {
                                val uri = androidx.core.content.FileProvider.getUriForFile(
                                    ctx,
                                    ctx.packageName + ".fileprovider",
                                    file,
                                )
                                val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                val chooser = android.content.Intent
                                    .createChooser(send, "حفظ نسخة رسائل WANAS")
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                ctx.startActivity(chooser)
                                true
                            }.getOrElse { t ->
                                android.util.Log.w("WanasChatSettings", "CHATS_BACKUP share=false ${t.javaClass.simpleName}: ${t.message}")
                                false
                            }
                        }
                        backupInfo = if (file != null) {
                            "اتجهز ملف النسخة وفتحنا مشاركة Android؛ اختار مكان آمن تحفظه فيه"
                        } else {
                            "تعذّر كتابة الملف"
                        }
                        android.util.Log.i(
                            "WanasChatSettings",
                            "CHATS_BACKUP ok=" + (file != null) + " bytes=" + bundle.length +
                                " path=" + (file?.name ?: "-") + " share=" + shared,
                        )
                    }
                },
            )
            backupInfo?.let { msg ->
                Text(
                    msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .testTag("chats-backup-info"),
                )
            }
            note?.let { msg ->
                Text(
                    msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.goldText,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .semantics { contentDescription = "ملاحظة الإعدادات" },
                )
            }

            SectionTitle("المحادثات المحظورة")
            val people = blocked
            if (people != null && people.isEmpty()) {
                Text(
                    "مفيش حسابات محظورة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                )
            }
            people.orEmpty().forEach { person ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(c.surface, RoundedCornerShape(12.dp))
                        .semantics { contentDescription = "محظور في الإعدادات " + person.second }
                        .padding(13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        person.second,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "فك الحظر",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.goldText,
                        modifier = Modifier
                            .clickable {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { client.unblockUser(person.first) }
                                    val after = withContext(Dispatchers.IO) { client.blockedPeople() }
                                    blocked = after
                                    android.util.Log.i(
                                        "WanasChatSettings",
                                        "CHATS_SETTINGS_UNBLOCK id=" + person.first + " ok=" + ok + " left=" + after.size,
                                    )
                                }
                            }
                            .semantics { contentDescription = "فك الحظر من الإعدادات " + person.second }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = LocalWanasColors.current.text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 6.dp),
    )
}

@Composable
private fun GlobalSwitchRow(
    label: String,
    hint: String,
    value: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val c = LocalWanasColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Switch(
            checked = value,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = c.background,
                checkedTrackColor = c.gold,
                uncheckedTrackColor = c.surface2,
            ),
            modifier = Modifier
                .semantics { contentDescription = label }
                .testTag("chats-switch"),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = c.text)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = c.muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun UtilityRow(title: String, hint: String, onClick: () -> Unit) {
    val c = LocalWanasColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(c.surface)
            .clickable { onClick() }
            .semantics { contentDescription = title }
            .testTag("chats-utility-" + title)
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = c.text)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = c.muted, fontSize = 11.sp)
        }
        Text("‹", style = MaterialTheme.typography.bodyMedium, color = c.muted)
    }
}
