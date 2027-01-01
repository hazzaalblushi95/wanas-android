package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.Conversation
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collectLatest

/** الونسة — قائمة المحادثات الحقيقية من direct_messages. */
@OptIn(ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ChatsTab(client: SupabaseClient) {
    val c = LocalWanasColors.current
    // البذر من الكاش: الرجوع للتاب بيعرض اللي عندنا فورًا وبعدين يجدّد (stale-while-revalidate)
    var chats by remember { mutableStateOf<List<Conversation>?>(app.wanas.data.TabCache.conversations) }
    var openPeer by remember { mutableStateOf<Conversation?>(null) }
    var search by remember { mutableStateOf("") }
    var lockTarget by remember { mutableStateOf<Conversation?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val lockStore = remember { app.wanas.data.ChatLockStore(context.applicationContext) }
    val prefsStore = remember { app.wanas.data.ChatPrefsStore(context.applicationContext) }
    var section by remember { mutableStateOf("inbox") }
    var menuOpen by remember { mutableStateOf(false) }
    var blocked by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    // «طلبات الونسة» — held_message_peers (نفس RN): المحجوز بيتشال من كل الأقسام التانية
    var held by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    // التغييرات المحلية (تثبيت/أرشفة/قفل) لازم تعيد رسم القايمة
    var prefsVersion by remember { mutableStateOf(0) }
    // «يكتب الآن» — نفس قناة التطبيق الحالي typing-to-<uid>
    var typingIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    // «النشطون» — قناة الحضور wanas-messages-presence (نفس RN)
    var onlineIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    // المكتومين — الحقيقة في `muted_users` على السيرفر (زي RN)، والمحلي مرآة
    var serverMuted by remember { mutableStateOf<Set<String>>(emptySet()) }
    val typingSignal = remember {
        app.wanas.data.TypingSignal(
            baseUrl = app.wanas.data.WanasConfig.SUPABASE_URL,
            anonKey = app.wanas.data.WanasConfig.SUPABASE_ANON,
            accessToken = client.accessToken,
        )
    }
    DisposableEffect(Unit) {
        val uid = client.userId
        if (uid != null) {
            typingSignal.start(uid) { from, typing ->
                typingIds = if (typing) typingIds + from else typingIds - from
                android.util.Log.i("WanasChatsTab", "CHATS_TYPING from=$from typing=$typing")
            }
        }
        onDispose { typingSignal.close() }
    }

    // الحضور: الـtrack بيتشغّل إلا لو «إخفاء حالة النشاط» العام مفعّل — زي RN
    DisposableEffect(Unit) {
        val uid = client.userId
        val hideActivity = app.wanas.data.GlobalChatSettings(context.applicationContext).hideActivity()
        val feed = app.wanas.data.PresenceFeed.injected
        var presence: app.wanas.data.PresenceChannel? = null
        if (uid != null && feed != null) {
            feed(uid) { ids -> onlineIds = ids }
        } else if (uid != null) {
            presence = app.wanas.data.PresenceChannel(
                baseUrl = app.wanas.data.WanasConfig.SUPABASE_URL,
                anonKey = app.wanas.data.WanasConfig.SUPABASE_ANON,
                accessToken = client.accessToken,
            )
            // hideFrom: المحادثات اللي إخفيت نشاطي فيها (بيشيلوني من «متصل» عندهم) — نفس RN
            val hidden = prefsStore.hiddenFrom().toList()
            presence.start(uid, track = !hideActivity, hideFrom = hidden) { ids ->
                onlineIds = ids
                android.util.Log.i("WanasChatsTab", "CHATS_ONLINE count=" + ids.size)
            }
        }
        onDispose { presence?.close() }
    }

    // قسم الطلبات بيعيد القراءة كل مرة يتفتح — الطلب ممكن يوصل والتطبيق مفتوح (زي RN)
    LaunchedEffect(section) {
        if (section == "requests") {
            held = withContext(Dispatchers.IO) { client.heldMessagePeers() }
            android.util.Log.i("WanasChatsTab", "CHATS_REQUESTS_RELOAD pending=" +
                held.orEmpty().count { it.second == "pending" })
        }
    }

    LaunchedEffect(Unit) {
        val t0 = app.wanas.data.Perf.mark()
        app.wanas.data.Perf.log("CHATS", "effect_start")
        // التلاتة مع بعض مش ورا بعض (كانوا ٨٣٦ مللي متتاليين)
        val (conv, heldRows, mutedRows) = withContext(Dispatchers.IO) {
            val a = async { client.conversations() }
            val b = async { client.heldMessagePeers() }
            val c = async { client.mutedPeers() }
            Triple(a.await(), b.await(), c.await())
        }
        app.wanas.data.Perf.log("CHATS", "conversations_done", t0)
        chats = conv
        app.wanas.data.TabCache.setConversations(conv)
        held = heldRows
        serverMuted = mutedRows
        app.wanas.data.Perf.log("CHATS", "held_done", t0)
        android.util.Log.i("WanasChatsTab", "CHATS_MUTED_SYNC count=" + mutedRows.size)
        android.util.Log.i("WanasChatsTab", "CHATS_REQUESTS held=" + held.orEmpty().size +
            " pending=" + held.orEmpty().count { it.second == "pending" })
    }

    openPeer?.let { peer ->
        ChatScreen(
            client = client,
            peerId = peer.peerId,
            peerName = peer.name,
            onBack = { openPeer = null },
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabHeader(Lang.t("tab.chat")) {
            Text("جديد", style = MaterialTheme.typography.bodySmall, color = c.goldText)
        }
        // قسم «الإعدادات» — شاشة لوحدها زي RN (section === "settings")
        if (section == "settings") {
            ChatsSettingsScreen(
                client = client,
                onBack = { section = "inbox" },
                onOpenTheme = { Nav.to("/chat-theme") },
            )
            return@Column
        }
        // بحث في المحادثات — نفس نص RN «ابحث بالاسم أو @المستخدم»
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(c.surface2),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (search.isEmpty()) {
                Text(
                    "ابحث بالاسم أو @المستخدم",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    modifier = Modifier.padding(horizontal = 14.dp),
                )
            }
            androidx.compose.foundation.text.BasicTextField(
                value = search,
                onValueChange = { search = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(color = c.text),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .semantics { contentDescription = "بحث المحادثات" }
                    .testTag("chats-search"),
            )
        }
        // زرار فلتر المحادثات — نفس قائمة RN «الرسائل»
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 2.dp),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Text(
                "فلتر المحادثات",
                style = MaterialTheme.typography.bodySmall,
                color = c.goldText,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.surface2)
                    .clickable { menuOpen = true }
                    .semantics { contentDescription = "فلتر المحادثات" }
                    .testTag("chats-filter")
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        // شرائح الأقسام — نفس أقسام RN (المحادثات · القفل · الأرشيف)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CHAT_SECTIONS.forEach { (key, label) ->
                val on = section == key
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (on) c.gold else c.surface2)
                        .clickable { section = key }
                        .semantics { selected = on }
                        .testTag("chats-section-" + key)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (on) c.background else c.muted,
                    )
                }
            }
        }
        // فلترة القسم + البحث + الترتيب: المثبتة الأول وبعدها الأحدث (زي RN)
        @Suppress("UNUSED_EXPRESSION") prefsVersion
        // مجموعات الـheld بتتحسب مرة واحدة قبل الفلترة (طلبات = pending، والباقي محجوز ومتشال من القوائم)
        val heldList = held.orEmpty()
        val requestIds = requestsOf(chats.orEmpty(), heldList).map { it.peerId }.toSet()
        val visibleIds = withoutHeld(chats.orEmpty(), heldList).map { it.peerId }.toSet()
        val shown = chats
            ?.filter { conv ->
                val q = search.trim().lowercase()
                val bySearch = q.isEmpty() ||
                    ((conv.name + " " + (conv.username ?: "")).lowercase().contains(q))
                val locked = lockStore.isLocked(conv.peerId)
                val archived = prefsStore.isArchived(conv.peerId)
                val bySection = when (section) {
                    "requests" -> requestIds.contains(conv.peerId)
                    "locked" -> locked
                    "archive" -> archived
                    // «النشطون»: اللي ظاهر أونلاين بس — نفس RN (من غير شرط القفل/الأرشيف)
                    "active" -> onlineIds.contains(conv.peerId)
                    else -> !locked && !archived
                }
                // المحجوز (طلبه لسه معلّق) مش بيظهر في القوائم العادية — زي RN
                val notHeld = section == "requests" || visibleIds.contains(conv.peerId)
                bySearch && bySection && notHeld
            }
            ?.sortedWith(
                compareByDescending<Conversation> { prefsStore.isPinned(it.peerId) }
                    .thenByDescending { it.lastAt },
            )
        if (section == "requests") {
            RequestList(
                requests = shown,
                onOpen = { conv -> openPeer = conv },
                onAnswer = { conv, accept ->
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { client.respondMessageRequest(conv.peerId, accept) }
                        android.util.Log.i(
                            "WanasChatsTab",
                            "CHATS_REQUEST_ANSWER peer=" + conv.peerId + " accept=" + accept + " ok=" + ok,
                        )
                        chats = withContext(Dispatchers.IO) { client.conversations() }
                        held = withContext(Dispatchers.IO) { client.heldMessagePeers() }
                    }
                },
                onBlock = { conv ->
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { client.blockUser(conv.peerId) }
                        android.util.Log.i("WanasChatsTab", "CHATS_REQUEST_BLOCK peer=" + conv.peerId + " ok=" + ok)
                        chats = withContext(Dispatchers.IO) { client.conversations() }
                        held = withContext(Dispatchers.IO) { client.heldMessagePeers() }
                    }
                },
            )
            return@Column
        }
        if (section == "blocked") {
            LaunchedEffect(Unit) {
                if (blocked == null) {
                    blocked = withContext(Dispatchers.IO) { client.blockedPeople() }
                }
            }
            BlockedList(
                people = blocked,
                onUnblock = { id ->
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { client.unblockUser(id) }
                        android.util.Log.i("WanasChatsTab", "CHATS_UNBLOCK id=" + id + " ok=" + ok)
                        blocked = withContext(Dispatchers.IO) { client.blockedPeople() }
                    }
                },
            )
            return@Column
        }
        val emptyText = sectionEmptyText(section)
        val emptySub = when (section) {
            "archive" -> "المحادثات المؤرشفة مش هتظهر في القائمة الرئيسية."
            "locked" -> "المحادثات المقفولة بتتفتح ببصمة أو رمز قفل الجهاز."
            else -> null
        }
        ChatsBody(
            chats = shown,
            signAvatars = { paths -> withContext(Dispatchers.IO) { client.signCached(paths) } },
            onOpen = { openPeer = it },
            onLongPress = { lockTarget = it },
            emptyText = emptyText,
            emptySub = emptySub,
            typingIds = typingIds,
            onlineIds = onlineIds,
        )
    }

    if (menuOpen) {
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { menuOpen = false },
            containerColor = LocalWanasColors.current.background,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("الرسائل", style = MaterialTheme.typography.titleSmall, color = c.text)
                Spacer(Modifier.height(6.dp))
                listOf(
                    Triple("القفل", "المحادثات المقفولة", "locked"),
                    Triple("الأرشيف", "المحادثات المؤرشفة", "archive"),
                ).forEach { (label, hint, key) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { section = key; menuOpen = false }
                            .semantics { contentDescription = label }
                            .padding(vertical = 10.dp),
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.text)
                        Text(hint, style = MaterialTheme.typography.bodySmall, color = c.muted, fontSize = 11.sp)
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { menuOpen = false; section = "blocked" }
                        .semantics { contentDescription = "المحظورين" }
                        .padding(vertical = 10.dp),
                ) {
                    Text("المحظورين", style = MaterialTheme.typography.bodyMedium, color = c.text)
                    Text("حسابات مش بتبعتلك ومش بتوصلها", style = MaterialTheme.typography.bodySmall, color = c.muted, fontSize = 11.sp)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { menuOpen = false; section = "requests" }
                        .semantics { contentDescription = "طلبات الونسة" }
                        .testTag("chats-menu-requests")
                        .padding(vertical = 10.dp),
                ) {
                    val pendingCount = held.orEmpty().count { it.second == "pending" }
                    Text(
                        if (pendingCount > 0) "طلبات الونسة ($pendingCount)" else "طلبات الونسة",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                    )
                    Text("الونسات اللي مستنية موافقتك", style = MaterialTheme.typography.bodySmall, color = c.muted, fontSize = 11.sp)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { menuOpen = false; section = "settings" }
                        .semantics { contentDescription = "الإعدادات" }
                        .testTag("chats-menu-settings")
                        .padding(vertical = 10.dp),
                ) {
                    Text("الإعدادات", style = MaterialTheme.typography.bodyMedium, color = c.text)
                    Text("الخصوصية · الشكل · المحظورين · النسخ الاحتياطي", style = MaterialTheme.typography.bodySmall, color = c.muted, fontSize = 11.sp)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { menuOpen = false; Nav.to("/starred") }
                        .semantics { contentDescription = "رسائل مميزة" }
                        .padding(vertical = 10.dp),
                ) {
                    Text("رسائل مميزة", style = MaterialTheme.typography.bodyMedium, color = c.text)
                    Text("الرسائل اللي علّمتها بنجمة", style = MaterialTheme.typography.bodySmall, color = c.muted, fontSize = 11.sp)
                }
            }
        }
    }

    // ضغطة طويلة على محادثة: قفلها برمز PIN أو فك القفل
    val target = lockTarget
    if (target != null) {
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { lockTarget = null },
            containerColor = LocalWanasColors.current.background,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(
                    target.name.ifBlank { target.peerId },
                    style = MaterialTheme.typography.titleSmall,
                    color = c.text,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                val locked = lockStore.isLocked(target.peerId)
                val pinned = prefsStore.isPinned(target.peerId)
                val muted = serverMuted.contains(target.peerId)
                val archived = prefsStore.isArchived(target.peerId)
                // إجراءات RN بنفس النصوص والشرح (app/(tabs)/messages.tsx)
                listOf(
                    Triple(
                        if (pinned) "فك تثبيت المحادثة" else "تثبيت المحادثة",
                        if (pinned) "هترجع لترتيب آخر رسالة" else "تفضل فوق القائمة",
                        "pin",
                    ),
                    Triple(
                        if (muted) "إلغاء كتم المحادثة" else "كتم المحادثة",
                        if (muted) "هترجع تنبهك تاني" else "بدون تنبيهات لحد ما تفكّه",
                        "mute",
                    ),
                    Triple(
                        if (archived) "إلغاء الأرشفة" else "أرشفة المحادثة",
                        if (archived) "هترجع للقائمة الرئيسية" else "تتشال من القائمة الرئيسية",
                        "archive",
                    ),
                ).forEach { (label, hint, key) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                when (key) {
                                    "pin" -> prefsStore.setPinned(target.peerId, !pinned)
                                    // الكتم صف في `muted_users` زي RN — التفضيل المحلي مرآة بعد نجاح الصف
                                    "mute" -> {
                                        val next = !muted
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) {
                                                if (next) client.muteUser(target.peerId) else client.unmuteUser(target.peerId)
                                            }
                                            if (ok) {
                                                prefsStore.setMuted(target.peerId, next)
                                                serverMuted = if (next) serverMuted + target.peerId else serverMuted - target.peerId
                                            }
                                            android.util.Log.i(
                                                "WanasChatsTab",
                                                "CHATS_MUTE peer=" + target.peerId + " muted=" + next + " ok=" + ok,
                                            )
                                            prefsVersion++
                                        }
                                    }
                                    else -> prefsStore.setArchived(target.peerId, !archived)
                                }
                                prefsVersion++
                                lockTarget = null
                            }
                            .semantics { contentDescription = label }
                            .padding(vertical = 10.dp),
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.text)
                        Text(hint, style = MaterialTheme.typography.bodySmall, color = c.muted, fontSize = 11.sp)
                    }
                }
                Text(
                    if (locked) "\uD83D\uDD13  فك قفل المحادثة" else "\uD83D\uDD12  قفل المحادثة برمز PIN",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.text,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (!locked && !app.wanas.data.PinStore(context.applicationContext).hasPin()) {
                                android.util.Log.e("WanasChatLock", "no app PIN set; cannot lock chat")
                            } else {
                                lockStore.setLocked(target.peerId, !locked)
                            }
                            lockTarget = null
                        }
                        .padding(vertical = 14.dp)
                        .semantics { contentDescription = if (locked) "فك قفل المحادثة" else "قفل المحادثة" },
                )
                if (!locked && !app.wanas.data.PinStore(context.applicationContext).hasPin()) {
                    Text(
                        "اعمل رمز PIN للتطبيق الأول من الملف الشخصي عشان تقدر تقفل المحادثة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun ChatsBody(
    chats: List<Conversation>?,
    onOpen: (Conversation) -> Unit,
    onLongPress: (Conversation) -> Unit = {},
    emptyText: String = "مفيش ونسات لسه. ابدأ ونسة من صفحة أي صاحب.",
    emptySub: String? = null,
    typingIds: Set<String> = emptySet(),
    onlineIds: Set<String> = emptySet(),
    signAvatars: (suspend (List<String>) -> Map<String, String>)? = null,
) {
    val c = LocalWanasColors.current
    var unreadOnly by remember { mutableStateOf(false) }
    val list = chats
    when {
        list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("بنجيب المحادثات…", style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
        list.isEmpty() -> Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                textAlign = TextAlign.Center,
            )
            if (emptySub != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    emptySub,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    textAlign = TextAlign.Center,
                    fontSize = 11.sp,
                )
            }
        }
        else -> Column(Modifier.fillMaxSize()) {
            // شريط مساعد WANAS + شرائح الكل/غير المقروء — نفس نصوص RN
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.surface2)
                    .clickable { Nav.to("/ai-chat") }
                    .semantics { contentDescription = "مساعدك في WANAS" }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Text("مساعدك في WANAS", style = MaterialTheme.typography.titleSmall, color = c.text)
                    Text(
                        "اسأله أو اطلب منه أي حاجة، بيرد عليك فورًا",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val unreadCount = list.count { it.unread > 0 }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(false to "الكل", true to (if (unreadCount > 0) "غير المقروء " + unreadCount else "غير المقروء"))
                    .forEach { (onlyUnread, label) ->
                        val on = unreadOnly == onlyUnread
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (on) c.gold else c.surface2)
                                .clickable { unreadOnly = onlyUnread }
                                .semantics { selected = on }
                                .testTag(if (onlyUnread) "chats-unread" else "chats-all")
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (on) c.background else c.muted,
                            )
                        }
                    }
            }
            val rows = if (unreadOnly) list.filter { it.unread > 0 } else list
            // صور الصفوف: بنوقّع اللي على الشاشة بس، وكل صف بيدخل الشاشة بيتوقّع لو مش في الكاش.
            // كده مفيش صف ظاهر من غير صورة، والشبكة ثابتة مهما كبر عدد المحادثات.
            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            var signedAvatars by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
            LaunchedEffect(rows) {
                snapshotFlow {
                    val info = listState.layoutInfo
                    info.visibleItemsInfo.mapNotNull { rows.getOrNull(it.index)?.avatarUrl }
                }.collectLatest { paths ->
                    if (paths.isEmpty()) return@collectLatest
                    val missing = paths.filter { app.wanas.data.TabCache.signedUrl(it) == null }.distinct()
                    if (missing.isNotEmpty() && signAvatars != null) {
                        signAvatars(missing)
                    }
                    val now = paths.mapNotNull { p -> app.wanas.data.TabCache.signedUrl(p)?.let { p to it } }.toMap()
                    if (now.isNotEmpty()) {
                        signedAvatars = signedAvatars + now
                        app.wanas.data.Perf.log("CHATS", "avatars_visible n=" + now.size)
                    }
                }
            }
            LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = "قائمة المحادثات" },
            contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 4.dp, bottom = 24.dp),
        ) {
            items(rows, key = { it.peerId }) { chat ->
                ChatRow(
                    chat,
                    onOpen,
                    onLongPress,
                    typing = typingIds.contains(chat.peerId),
                    online = onlineIds.contains(chat.peerId),
                    avatarUrl = chat.avatarUrl?.let { signedAvatars[it] },
                )
            }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ChatRow(
    chat: Conversation,
    onOpen: (Conversation) -> Unit,
    onLongPress: (Conversation) -> Unit = {},
    typing: Boolean = false,
    online: Boolean = false,
    avatarUrl: String? = null,
) {
    val c = LocalWanasColors.current
    val initial = chat.name.trim().firstOrNull()?.toString() ?: "و"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = { onOpen(chat) }, onLongClick = { onLongPress(chat) })
            .semantics { contentDescription = "محادثة " + chat.name }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(c.surface2)
                    .testTag("chats-avatar"),
                contentAlignment = Alignment.Center,
            ) {
                // زي RN: صورة الطرف التاني (موقّعة مجمّعة)، والحرف الأول بديل لو مفيش صورة
                if (avatarUrl != null) {
                    coil.compose.AsyncImage(
                        model = avatarUrl,
                        contentDescription = "صورة " + chat.name,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(initial, style = MaterialTheme.typography.titleMedium, color = c.goldText)
                }
            }
            // النقطة الخضرا — نفس RN (styles.onlineDot: تحت-شمال الصورة)
            if (online) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(c.green)
                        .semantics { contentDescription = "متصل" }
                        .testTag("chats-online-dot"),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(
                chat.name,
                style = MaterialTheme.typography.titleSmall,
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (typing) "يكتب الآن" else (if (chat.mine) "أنت: " else "") + chat.lastBody.ifBlank { "ابدأ الونسة…" },
                style = MaterialTheme.typography.bodySmall,
                color = if (chat.unread > 0) c.text else c.muted,
                fontWeight = if (chat.unread > 0) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = chat.lastAt.substringAfter('T').take(5),
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                fontSize = 11.sp,
            )
            if (chat.unread > 0) {
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(c.gold)
                        .semantics { contentDescription = "غير مقروء" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        chat.unread.toString(),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.background,
                        fontSize = 10.sp,
                    )
                }
            }
        }
    }
}

/** أقسام تاب الونسة — نصوص وترتيب SECTION_TABS في RN بالحرف. */
internal val CHAT_SECTIONS: List<Pair<String, String>> = listOf(
    "inbox" to "المحادثات",
    "requests" to "طلبات الونسة",
    "locked" to "القفل",
    "active" to "النشطون",
    "archive" to "الأرشيف",
)

/** نص القايمة الفاضية لكل قسم — منقولة من RN بالحرف. */
internal fun sectionEmptyText(section: String): String = when (section) {
    "archive" -> "لا توجد محادثات مؤرشفة"
    "locked" -> "مفيش محادثات مقفولة"
    "active" -> "مفيش حد ظاهر نشط دلوقتي"
    else -> "مفيش ونسات لسه. ابدأ ونسة من صفحة أي صاحب."
}

/** قايمة المحظورين — بنصوص RN: اسم الحساب + «فك الحظر»، ونص فاضي «مفيش حسابات محظورة.». */
@Composable
internal fun BlockedList(people: List<Pair<String, String>>?, onUnblock: (String) -> Unit) {
    val c = LocalWanasColors.current
    if (people == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("بنجيب المحظورين…", style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
        return
    }
    if (people.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("مفيش حسابات محظورة.", style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().semantics { contentDescription = "قائمة المحظورين" },
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 4.dp, bottom = 24.dp),
    ) {
        items(people, key = { it.first }) { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "محظور " + row.second }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    row.second,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.text,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "فك الحظر",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.goldText,
                    modifier = Modifier
                        .clickable { onUnblock(row.first) }
                        .semantics { contentDescription = "فك الحظر " + row.second }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}
