package app.wanas.ui.pkg_b

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.CallRing
import app.wanas.data.ChatMessage
import app.wanas.data.ChatPrefsStore
import app.wanas.data.Profile
import app.wanas.data.SupabaseClient
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.Nav
import app.wanas.ui.LtrText
import app.wanas.ui.arNum
import app.wanas.ui.VerifiedBadge
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * `/chat/info/[id]` — معلومات المحادثة: بروفايل الطرف التاني الحقيقي، إحصائيات
 * الرسايل والميديا والمميزة من `direct_messages`، إعداد «مين يقدر يبعتلك» من
 * الدوال `get_message_settings`/`set_message_settings`، وإبلاغ في `content_reports`.
 *
 * مفيش حظر ولا كتم من الشاشة دي: العميل ماعندوش دالة حظر، وزر بلا سيرفر = زر ميت.
 */
@Composable
fun ChatInfoIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    val peerId = bid(arg, "chat")

    val ctx = LocalContext.current
    val chatPrefs = remember { ChatPrefsStore(ctx.applicationContext) }
    val prefsPeer = peerId.orEmpty()
    var muted by remember(peerId) { mutableStateOf(chatPrefs.isMuted(prefsPeer)) }
    LaunchedEffect(peerId) {
        // الحقيقة في `muted_users` (زي RN)؛ التفضيل المحلي مجرد ذاكرة للقايمة
        if (prefsPeer.isNotEmpty()) {
            val server = withContext(Dispatchers.IO) { client.mutedPeers() }
            muted = server.contains(prefsPeer)
            chatPrefs.setMuted(prefsPeer, muted)
        }
    }
    var hideActivity by remember(peerId) { mutableStateOf(chatPrefs.isHiddenFrom(prefsPeer)) }
    var ringtone by remember(peerId) { mutableStateOf(chatPrefs.ringtone(prefsPeer)) }
    var hideTyping by remember(peerId) { mutableStateOf(chatPrefs.hideTyping(prefsPeer)) }
    var receipts by remember(peerId) { mutableStateOf(chatPrefs.readReceipts(prefsPeer) ?: true) }
    var restricted by remember(peerId) { mutableStateOf(chatPrefs.restricted(prefsPeer)) }
    var autoSave by remember(peerId) { mutableStateOf(chatPrefs.autoSaveMedia(prefsPeer)) }
    val lockStore = remember { app.wanas.data.ChatLockStore(ctx.applicationContext) }
    var locked by remember(peerId) { mutableStateOf(lockStore.isLocked(prefsPeer)) }
    var sharedType by remember { mutableStateOf<String?>(null) }
    var nickname by remember(peerId) { mutableStateOf(chatPrefs.nickname(prefsPeer)) }
    var nickDraft by remember(peerId) { mutableStateOf(chatPrefs.nickname(prefsPeer) ?: "") }
    var nickEditing by remember { mutableStateOf(false) }
    var profile by remember(peerId) { mutableStateOf<Profile?>(null) }
    var messages by remember(peerId) { mutableStateOf<List<ChatMessage>?>(null) }
    var starredCount by remember(peerId) { mutableStateOf(0) }
    var who by remember { mutableStateOf<String?>(null) }
    var loaded by remember(peerId) { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var blocked by remember(peerId) { mutableStateOf(false) }

    LaunchedEffect(peerId) {
        if (peerId == null) {
            loaded = true
            return@LaunchedEffect
        }
        val p = withContext(Dispatchers.IO) { client.profileById(peerId) }
        val msgs = withContext(Dispatchers.IO) { client.thread(peerId) }
        val stars = withContext(Dispatchers.IO) { client.starredIds() }
        val setting = withContext(Dispatchers.IO) { client.messageSettings() }
        val blocks = withContext(Dispatchers.IO) { client.blockedUsers() }
        profile = p
        messages = msgs
        starredCount = msgs.count { it.id in stars }
        who = setting
        blocked = blocks.contains(peerId)
        loaded = true
        android.util.Log.i(
            "WanasChatB",
            "CHAT_INFO peer=" + peerId + " msgs=" + msgs.size + " who=" + setting,
        )
    }

    BScreen(
        title = StringsB.s("info.title"),
        backDesc = "رجوع من معلومات المحادثة",
        onBack = onBack,
    ) {
        when {
            !loaded -> BState(StringsB.s("info.loading"), "معلومات المحادثة بتتحمّل")
            peerId == null -> BState(StringsB.s("chat.notFound"), "المحادثة مش موجودة")
            else -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
                    .semantics { contentDescription = "شاشة معلومات المحادثة" },
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val p = profile
                val msgs = messages.orEmpty()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.surface)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier.size(72.dp).clip(CircleShape).background(c.surface2),
                        contentAlignment = Alignment.Center,
                    ) {
                        val avatar = p?.avatarUrl
                        if (avatar != null) {
                            AsyncImage(
                                model = avatar,
                                contentDescription = "صورة الطرف التاني",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(72.dp).clip(CircleShape),
                            )
                        } else {
                            Text(
                                text = (p?.displayName ?: "و").trim().take(1),
                                style = MaterialTheme.typography.titleLarge,
                                color = c.goldText,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = p?.displayName ?: "مستخدم ونس",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.text,
                        )
                        if (p?.verified == true) {
                            Spacer(Modifier.width(6.dp))
                            VerifiedBadge(tone = p?.tone ?: "yellow")
                        }
                    }
                    val uname = p?.username
                    if (!uname.isNullOrBlank()) {
                        LtrText(
                            text = "@" + uname,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                    }
                    val bio = p?.bio
                    Text(
                        text = bio?.takeIf { it.isNotBlank() } ?: StringsB.s("info.noBio"),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    val city = p?.city
                    if (!city.isNullOrBlank()) {
                        Text(
                            text = city,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatBox(StringsB.s("info.messages"), arNum(msgs.size), "عدد الرسايل")
                    StatBox(
                        StringsB.s("info.media"),
                        arNum(msgs.count { !it.mediaUrl.isNullOrBlank() }),
                        "عدد الميديا",
                    )
                    // RN: رسالة · مرفق · ملف
                    StatBox("ملف", arNum(fileCount(msgs)), "عدد الملفات")
                }

                // أكشنات سريعة — نصوص RN بالحرف (app/chat/info/[id].tsx)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickChip("مكالمة", "اتصل بيه مكالمة صوت") {
                        Nav.to("/voice-call/" + prefsPeer)
                        android.util.Log.i("WanasChatB", "CHAT_INFO_ACTION call peer=" + peerId)
                    }
                    QuickChip("فيديو", "اتصل بيه فيديو") {
                        Nav.to("/call/" + prefsPeer)
                        android.util.Log.i("WanasChatB", "CHAT_INFO_ACTION video peer=" + peerId)
                    }
                    QuickChip("المثبتة", "الرسائل المثبتة") { sharedType = "pinned" }
                    QuickChip(if (muted) "مكتوم" else "كتم", if (muted) "إلغاء كتم المحادثة" else "كتم المحادثة") {
                        val target = !muted
                        muted = target
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                if (target) client.muteUser(prefsPeer) else client.unmuteUser(prefsPeer)
                            }
                            // نفس RN: التفضيل المحلي بيتكتب بعد نجاح صف `muted_users`
                            if (ok) chatPrefs.setMuted(prefsPeer, target) else muted = !target
                            android.util.Log.i("WanasChatB", "CHAT_INFO_ACTION mute=" + target + " ok=" + ok)
                        }
                    }
                }

                // نغمة الرنين — الضغط بيلف على نفس نغمات RN وبيحفظها للمحادثة
                val toneLabel = CallRing.RINGTONES.firstOrNull { it.first == ringtone }?.first ?: "ring"
                val toneArabic = mapOf(
                    "ring" to "نغمة ونس", "abkani" to "أبكاني", "adaamo" to "أضعامو",
                    "mobhir" to "مبهر", "wrood" to "ورود", "wansatni" to "ونستني",
                )[toneLabel] ?: "نغمة ونس"
                InfoRow("نغمة الرنين: " + toneArabic, "نغمة الرنين") {
                    val i = CallRing.RINGTONES.indexOfFirst { it.first == toneLabel }
                    val next = CallRing.RINGTONES[(i + 1) % CallRing.RINGTONES.size].first
                    ringtone = next
                    chatPrefs.setRingtone(prefsPeer, next)
                    android.util.Log.i("WanasChatB", "CHAT_INFO_RINGTONE key=" + next + " saved=1")
                }

                // حضوري مع الشخص ده — بيغذّي hideFrom في قناة الحضور
                InfoRow(if (hideActivity) "حضوري: مقفول" else "حضوري: شغّال", "حضوري") {
                    hideActivity = !hideActivity
                    chatPrefs.setHideActivity(prefsPeer, hideActivity)
                    android.util.Log.i("WanasChatB", "CHAT_INFO_PRESENCE hidden=" + hideActivity)
                }

                // «تلوين» — نفس ألوان RN الستة + «بدون لون»
                val tintNow = chatPrefs.tint(prefsPeer)
                Text(
                    text = "تلوين",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    modifier = Modifier.semantics { contentDescription = "تلوين" },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val colors = listOf(
                        "بدون لون" to null,
                        "لون #4FC3C7" to "#4FC3C7",
                        "لون #F07BA8" to "#F07BA8",
                        "لون #5B8DEF" to "#5B8DEF",
                        "لون #6FD593" to "#6FD593",
                        "لون #F0A152" to "#F0A152",
                        "لون #9B6DE8" to "#9B6DE8",
                    )
                    colors.forEach { (label, hex) ->
                        val selected = tintNow == hex
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (hex == null) c.surface2 else androidx.compose.ui.graphics.Color(
                                        android.graphics.Color.parseColor(hex),
                                    ),
                                )
                                .clickable {
                                    chatPrefs.setTint(prefsPeer, hex)
                                    android.util.Log.i("WanasChatB", "CHAT_INFO_TINT color=" + (hex ?: "none") + " saved=1")
                                }
                                .semantics { contentDescription = label + if (selected) " (مختار)" else "" },
                        )
                    }
                }

                // «اكتم لمدة» — نصوص RN بالحرف: ساعة · 8 ساعات · لحد ما أفتح
                Text(
                    text = "اكتم لمدة",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    modifier = Modifier.semantics { contentDescription = "اكتم لمدة" },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("ساعة" to 3_600_000L, "8 ساعات" to 28_800_000L).forEach { (label, ms) ->
                        QuickChip(label, "اكتم لمدة " + label) {
                            scope.launch {
                                val until = java.time.Instant.now().plusMillis(ms).toString()
                                val ok = withContext(Dispatchers.IO) { client.setMuteUntil(prefsPeer, until) }
                                android.util.Log.i("WanasChatB", "CHAT_INFO_MUTE_UNTIL label=" + label + " ok=" + ok + " until=" + until)
                            }
                        }
                    }
                    QuickChip("لحد ما أفتح", "اكتم لحد ما أفتح") {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { client.setMuteUntil(prefsPeer, null) }
                            android.util.Log.i("WanasChatB", "CHAT_INFO_MUTE_UNTIL label=لحد ما أفتح ok=" + ok)
                        }
                    }
                }

                // الخصوصية — نصوص RN بالحرف
                ToggleRow("إخفاء حالة النشاط", "لن يعرف الطرف الآخر إن كنت نشطًا الآن", hideActivity) {
                    hideActivity = !hideActivity
                    chatPrefs.setHideActivity(prefsPeer, hideActivity)
                    android.util.Log.i("WanasChatB", "CHAT_INFO_PRIVACY hideActivity=" + hideActivity)
                }
                ToggleRow("إخفاء الكتابة", "لن يظهر أنك تكتب", hideTyping) {
                    hideTyping = !hideTyping
                    chatPrefs.setHideTyping(prefsPeer, hideTyping)
                    android.util.Log.i("WanasChatB", "CHAT_INFO_PRIVACY hideTyping=" + hideTyping)
                }
                ToggleRow("إشعار القراءة", "عند الإيقاف سيظهر التسليم فقط", receipts) {
                    receipts = !receipts
                    chatPrefs.setReadReceipts(prefsPeer, receipts)
                    android.util.Log.i("WanasChatB", "CHAT_INFO_PRIVACY readReceipts=" + receipts)
                }
                ToggleRow(
                    "حفظ الصور تلقائيًا",
                    "الصور الواردة من الونسة دي تتحفظ في معرض الهاتف",
                    autoSave,
                ) {
                    autoSave = !autoSave
                    chatPrefs.setAutoSaveMedia(prefsPeer, autoSave)
                    android.util.Log.i("WanasChatB", "CHAT_INFO_AUTOSAVE on=" + autoSave)
                }
                ToggleRow(
                    "قفل المحادثة بالبصمة",
                    "بتحتاج تحقق الجهاز قبل فتح الرسائل",
                    locked,
                ) {
                    locked = !locked
                    lockStore.setLocked(prefsPeer, locked)
                    android.util.Log.i("WanasChatB", "CHAT_INFO_LOCK locked=" + locked)
                }
                ToggleRow(
                    "تقييد",
                    "كلامه بيوصلك بدون ما يعرف إنك شفته أو نشط أو بتكتب",
                    restricted,
                ) {
                    // نفس RN: تقييد = إخفاء النشاط والكتابة وإشعار القراءة في مرة واحدة
                    val next = !restricted
                    restricted = next
                    chatPrefs.setRestricted(prefsPeer, next)
                    chatPrefs.setHideActivity(prefsPeer, next)
                    chatPrefs.setHideTyping(prefsPeer, next)
                    chatPrefs.setReadReceipts(prefsPeer, !next)
                    hideActivity = next
                    hideTyping = next
                    receipts = !next
                    android.util.Log.i("WanasChatB", "CHAT_INFO_PRIVACY restricted=" + next)
                }

                // «ونسة جماعية معاه (شلّة جديدة)» — نصوص RN: الاسم «ونسة مع X» · 💬 · masri · 20
                InfoRow("ونسة جماعية معاه (شلّة جديدة)", "ونسة جماعية معاه") {
                    scope.launch {
                        val label = (profile?.displayName ?: profile?.username ?: "صاحبك")
                        val plan = squadForChatPayload(label)
                        val sid = withContext(Dispatchers.IO) {
                            client.createSquad(plan.name, plan.emoji, plan.theme, plan.max)
                        }
                        android.util.Log.i("WanasChatB", "CHAT_INFO_GROUP squad=" + sid + " name=" + plan.name)
                        if (sid != null) {
                            val invited = withContext(Dispatchers.IO) { client.inviteToSquad(sid, listOf(prefsPeer)) }
                            android.util.Log.i("WanasChatB", "CHAT_INFO_GROUP invited=" + invited)
                            Nav.to("/squad/" + sid)
                        }
                    }
                }

                InfoRow("الوسائط المشتركة", "الوسائط المشتركة") { sharedType = "media" }
                InfoRow("الرسائل المثبتة", "الرسائل المثبتة") { sharedType = "pinned" }
                InfoRow("الروابط", "الروابط") { sharedType = "links" }
                InfoRow("الملفات", "الملفات") { sharedType = "files" }
                InfoRow(
                    if (nickname != null) "اللقب: " + nickname else "لقب للطرف ده (عندك بس)",
                    "لقب للطرف",
                ) { nickEditing = !nickEditing }

                if (nickEditing) {
                    androidx.compose.material3.OutlinedTextField(
                        value = nickDraft,
                        onValueChange = { if (it.length <= 30) nickDraft = it },
                        singleLine = true,
                        label = { Text("اكتب لقب (يظهر عندك بس)") },
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "حقل اللقب" },
                    )
                    Text(
                        text = "حفظ",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.goldText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.surface2)
                            .clickable {
                                chatPrefs.setNickname(prefsPeer, nickDraft)
                                nickname = chatPrefs.nickname(prefsPeer)
                                nickEditing = false
                                android.util.Log.i("WanasChatB", "CHAT_INFO_NICKNAME saved=" + (nickname != null))
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .semantics { contentDescription = "حفظ اللقب" },
                    )
                }

                val st = sharedType
                if (st != null) {
                    val rows = sharedRows(msgs, st)
                    val title = when (st) {
                        "media" -> "الوسائط المشتركة"
                        "files" -> "الملفات"
                        "links" -> "الروابط"
                        else -> "الرسائل المثبتة"
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.surface)
                            .padding(12.dp)
                            .semantics { contentDescription = "قايمة " + title },
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(title, style = MaterialTheme.typography.labelLarge, color = c.text)
                        if (rows.isEmpty()) {
                            Text(
                                "مفيش محتوى من النوع ده في المحادثة لحد دلوقتي.",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
                            )
                        } else {
                            rows.take(30).forEach { m ->
                                Text(
                                    text = (m.body.trim().ifEmpty { m.mediaType ?: "مرفق" }).take(60),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.text,
                                )
                            }
                        }
                        Text(
                            "إغلاق",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.goldText,
                            modifier = Modifier
                                .clickable { sharedType = null }
                                .padding(vertical = 6.dp)
                                .semantics { contentDescription = "إغلاق القايمة" },
                        )
                        android.util.Log.i("WanasChatB", "CHAT_INFO_SHARED type=" + st + " rows=" + rows.size)
                    }
                }

                val last = msgs.lastOrNull()
                if (last != null) {
                    Text(
                        text = StringsB.s("info.since") + bdate(last.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                        modifier = Modifier.semantics { contentDescription = "وقت آخر رسالة" },
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(c.surface)
                        .padding(14.dp),
                ) {
                    Text(
                        text = StringsB.s("info.whoCanMessage"),
                        style = MaterialTheme.typography.labelLarge,
                        color = c.muted,
                    )
                    Spacer(Modifier.width(8.dp))
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            "everyone" to StringsB.s("info.everyone"),
                            "friends" to StringsB.s("info.friends"),
                            "nobody" to StringsB.s("info.nobody"),
                        ).forEach { (key, label) ->
                            BChip(label, who == key, "مين يقدر يبعتلك " + label) {
                                val prev = who
                                who = key
                                note = null
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { client.setMessageSettings(key) }
                                    android.util.Log.i("WanasChatB", "CHAT_INFO who=" + key + " ok=" + ok)
                                    if (ok) {
                                        note = StringsB.s("info.saved")
                                    } else {
                                        who = prev
                                        note = StringsB.s("info.saveFailed")
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = if (blocked) "إلغاء حظر الشخص" else "حظر الشخص",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (blocked) c.goldText else c.red,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(c.surface)
                        .clickable {
                            val target = !blocked
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    if (target) client.blockUser(peerId) else client.unblockUser(peerId)
                                }
                                android.util.Log.i("WanasChatB", "CHAT_INFO block=" + target + " ok=" + ok)
                                if (ok) {
                                    blocked = target
                                    note = if (target) "الشخص اتحظر — مش هيقدر يبعتلك." else "الحظر اتشال."
                                } else {
                                    note = "الحظر ماحصلش — جرّب تاني."
                                }
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 13.dp)
                        .semantics { contentDescription = if (blocked) "إلغاء حظر الشخص" else "حظر الشخص" },
                )

                Text(
                    text = StringsB.s("info.report"),
                    style = MaterialTheme.typography.labelLarge,
                    color = c.red,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(c.surface)
                        .clickable {
                            scope.launch {
                                val err = withContext(Dispatchers.IO) {
                                    client.reportContent(
                                        reason = "إبلاغ عن شخص من معلومات المحادثة",
                                        kind = "user",
                                        reportedUserId = peerId,
                                    )
                                }
                                note = err ?: StringsB.s("info.reported")
                                android.util.Log.i("WanasChatB", "CHAT_INFO report err=" + err)
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 13.dp)
                        .semantics { contentDescription = "إبلاغ عن الشخص" },
                )

                val n = note
                if (n != null) {
                    Text(
                        text = n,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.goldText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface2, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .semantics { contentDescription = "حالة الحفظ" },
                    )
                }
            }
        }
    }
}

/** مربع رقم صغير — إحصائيات المحادثة. */
@Composable
private fun StatBox(label: String, value: String, desc: String) {
    val c = LocalWanasColors.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .semantics { contentDescription = desc },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = c.goldText)
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
            fontSize = 11.sp,
        )
    }
}

/** شريحة أكشن سريع بنصوص RN. */
@Composable
private fun QuickChip(label: String, desc: String, onPress: () -> Unit) {
    val c = LocalWanasColors.current
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = c.text,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(c.surface2)
            .clickable { onPress() }
            .padding(horizontal = 14.dp, vertical = 11.dp)
            .semantics { contentDescription = desc },
    )
}

/** صف إعداد بسيط: النص على اليمين والضغط بيغيّر القيمة. */
@Composable
private fun InfoRow(label: String, desc: String, onPress: () -> Unit) {
    val c = LocalWanasColors.current
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = c.text,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.surface)
            .clickable { onPress() }
            .padding(horizontal = 14.dp, vertical = 13.dp)
            .semantics { contentDescription = desc },
    )
}

/** صفوف المحتوى المشترك — نفس فلترة RN بالحرف (media · files · links · pinned). */
internal fun sharedRows(msgs: List<ChatMessage>, type: String): List<ChatMessage> = when (type) {
    "media" -> msgs.filter { m ->
        val t = m.mediaType
        t != null && (t.startsWith("image") || t.startsWith("video") || t.startsWith("audio") || t == "sticker")
    }
    "files" -> msgs.filter { it.mediaType == "file" }
    "links" -> msgs.filter { Regex("https?://\\S+", RegexOption.IGNORE_CASE).containsMatchIn(it.body) }
    "pinned" -> msgs.filter { it.pinned }
    else -> emptyList()
}

/** إحصائية «ملف» في RN: عدد الرسايل اللي نوعها file. */
internal fun fileCount(msgs: List<ChatMessage>): Int = msgs.count { it.mediaType == "file" }

/** صف مفتاح بسيط بنص RN: العنوان + الشرح + علامة الحالة. */
@Composable
private fun ToggleRow(label: String, hint: String, on: Boolean, onPress: () -> Unit) {
    val c = LocalWanasColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.surface)
            .clickable { onPress() }
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = c.text)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = c.muted, fontSize = 11.sp)
        }
        Text(if (on) "✓" else "—", style = MaterialTheme.typography.titleSmall, color = if (on) c.goldText else c.muted)
    }
}

/** بيانات الشلّة اللي بتتعمل من «ونسة جماعية معاه» — نفس قيم RN بالحرف. */
internal data class SquadPlan(val name: String, val emoji: String, val theme: String, val max: Int)

internal fun squadForChatPayload(label: String): SquadPlan = SquadPlan(
    name = "ونسة مع " + label,
    emoji = "\uD83D\uDCAC",
    theme = "masri",
    max = 20,
)
