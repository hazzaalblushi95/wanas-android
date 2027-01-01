package app.wanas.ui.pkg_c

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import app.wanas.data.SupabaseClient
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.LtrText
import app.wanas.ui.arNum
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * /council/[id] — غرفة المجلس.
 *
 * صوت · رسائل · أسئلة · تصويت · طلب التحدث · قائمة الأعضاء.
 * كل حاجة بتقرا وتكتب على السيرفر الحقيقي (majlis_rooms · majlis_members · majlis_messages ·
 * majlis_questions · majlis_polls_list · majlis_requests …) — مفيش داتا وهمية.
 *
 * الصوت نفسه (WebRTC/LiveKit) محتاج مكتبة في build.gradle.kts — ده مش من حق الحزمة،
 * فبيتسجل BLOCKED ومكانه في الواجهة بيقول الحقيقة بدل ما يبقى زر مش شغال.
 */

private data class CouncilSnapshot(
    val info: CouncilInfo?,
    val members: List<CouncilPerson>,
    val messages: List<CouncilMessage>,
    val questions: List<CouncilQuestion>,
    val polls: List<CouncilPoll>,
    val speak: Pair<String, String>?,
)

@Composable
fun CouncilRoomScreen(client: SupabaseClient, onBack: () -> Unit, arg: String?) {
    val ctx = LocalContext.current
    val api = remember { CouncilApi(ctx.applicationContext) }
    var openId by remember { mutableStateOf(arg) }
    val id = openId
    if (id.isNullOrBlank()) {
        CouncilPicker(api = api, onBack = onBack, onPick = { openId = it })
    } else {
        CouncilRoom(client = client, api = api, roomId = id, onBack = onBack)
    }
}

@Composable
private fun CouncilPicker(api: CouncilApi, onBack: () -> Unit, onPick: (String) -> Unit) {
    val c = LocalWanasColors.current
    var rooms by remember { mutableStateOf<List<CouncilInfo>?>(null) }

    LaunchedEffect(Unit) {
        rooms = withContext(Dispatchers.IO) { api.liveRooms() }
    }

    Column(Modifier.fillMaxSize().background(c.background).semantics { contentDescription = "شاشة اختيار مجلس" }) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                StringsC.t("back"),
                style = MaterialTheme.typography.bodySmall,
                color = c.goldText,
                modifier = Modifier
                    .background(c.surface2, RoundedCornerShape(999.dp))
                    .clickable { onBack() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .semantics { contentDescription = "رجوع من المجالس" },
            )
            Spacer(Modifier.width(10.dp))
            Text(StringsC.t("council.pickTitle"), style = MaterialTheme.typography.titleMedium, color = c.text)
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.border))
        Text(
            StringsC.t("council.pickHint"),
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
        val list = rooms
        when {
            list == null -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(StringsC.t("council.loading"), style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
            list.isEmpty() -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(StringsC.t("council.noRooms"), style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(list, key = { it.id }) { room ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.surface2)
                            .clickable { onPick(room.id) }
                            .padding(14.dp)
                            .semantics { contentDescription = "افتح مجلس ${room.title}" },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(c.background),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("\uD83C\uDF99", fontSize = 18.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    room.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = c.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (room.live) {
                                    Spacer(Modifier.width(6.dp))
                                    LivePill()
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                room.hostName + (room.topic?.let { " · " + it } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            arNum(room.listeners) + " " + StringsC.t("council.listeners"),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                            fontSize = 11.sp,
                        )
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun LivePill() {
    val c = LocalWanasColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(c.red)
            .padding(horizontal = 7.dp, vertical = 1.dp),
    ) {
        Text(
            StringsC.t("council.live"),
            style = MaterialTheme.typography.bodySmall,
            color = c.background,
            fontSize = 9.sp,
        )
    }
}

@Composable
private fun CouncilRoom(client: SupabaseClient, api: CouncilApi, roomId: String, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val me = remember { api.myId() }
    val voice = rememberVoiceSession("council", roomId)

    var info by remember { mutableStateOf<CouncilInfo?>(null) }
    var members by remember { mutableStateOf<List<CouncilPerson>>(emptyList()) }
    var messages by remember { mutableStateOf<List<CouncilMessage>>(emptyList()) }
    var questions by remember { mutableStateOf<List<CouncilQuestion>>(emptyList()) }
    var polls by remember { mutableStateOf<List<CouncilPoll>>(emptyList()) }
    var requests by remember { mutableStateOf<List<CouncilPerson>>(emptyList()) }
    var speak by remember { mutableStateOf<Pair<String, String>?>(null) }
    var avatars by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var tab by remember { mutableStateOf("chat") }
    var draft by remember { mutableStateOf("") }
    var note by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf<String?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var found by remember { mutableStateOf<List<app.wanas.data.Person>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var invited by remember { mutableStateOf<Set<String>>(emptySet()) }

    val isMember = me != null && members.any { it.userId == me }
    val isHost = me != null && info?.hostId == me

    // بند ٥٨: حضور الغرفة — المتكلمين من LiveKit، والمكتوم = أنا لما المايك مقفول
    val presence = app.wanas.data.RoomPresence.current
    LaunchedEffect(voice.speakers, voice.micOn, voice.status, me) {
        val muted = if (me != null && voice.status == "connected" && !voice.micOn) listOf(me) else emptyList()
        app.wanas.data.RoomPresence.set(voice.speakers.toList(), muted)
        android.util.Log.i("WanasPresence", "ROOM_PRESENCE speaking=" + presence.speaking.size + " muted=" + presence.muted.size)
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { app.wanas.data.RoomPresence.clear() }
    }

    fun applySnapshot(s: CouncilSnapshot) {
        info = s.info
        members = s.members
        messages = s.messages
        questions = s.questions
        polls = s.polls
        speak = s.speak
        loaded = true
    }

    suspend fun fetch(): CouncilSnapshot = withContext(Dispatchers.IO) {
        CouncilSnapshot(
            info = api.room(roomId),
            members = api.members(roomId),
            messages = api.messages(roomId),
            questions = api.questions(roomId),
            polls = api.polls(roomId),
            speak = api.mySpeakRequest(roomId),
        )
    }

    fun reload() {
        scope.launch { applySnapshot(fetch()) }
    }

    fun perform(action: suspend () -> CouncilResult, after: (() -> Unit)? = null) {
        if (busy) return
        busy = true
        scope.launch {
            val r = action()
            busy = false
            note = if (r.ok) null else r.message
            if (r.ok) {
                applySnapshot(fetch())
                after?.invoke()
            }
        }
    }

    // الحركة السريعة (رسائل/أسئلة/تصويت) كل ٦ ثواني، والأعضاء/حالة الإيد كل ٢٥ —
    // عشان الغرفة المفتوحة ما تعملش ٥ طلبات كل ٧ ثواني على بيانات الموبايل.
    LaunchedEffect(roomId) {
        while (true) {
            val s = withContext(Dispatchers.IO) {
                CouncilSnapshot(
                    info = null,
                    members = emptyList(),
                    messages = api.messages(roomId),
                    questions = api.questions(roomId),
                    polls = api.polls(roomId),
                    speak = null,
                )
            }
            messages = s.messages
            questions = s.questions
            polls = s.polls
            delay(if (info?.live == true) 6000L else 20000L)
        }
    }

    LaunchedEffect(roomId) {
        while (true) {
            applySnapshot(fetch())
            delay(if (info?.live == true) 25000L else 45000L)
        }
    }

    // صور الأعضاء: مسارات المخزن الخاص بتتحول لروابط موقعة.
    val avatarPaths = (members.mapNotNull { it.avatar } + listOfNotNull(info?.hostAvatar))
        .filter { it.isNotBlank() && !it.startsWith("http") }
        .distinct()
    LaunchedEffect(avatarPaths) {
        if (avatarPaths.isNotEmpty()) {
            val signed = withContext(Dispatchers.IO) { client.signedMedia(avatarPaths) }
            avatars = avatars + signed
        }
    }

    fun avatarUrl(path: String?): String? {
        if (path.isNullOrBlank()) return null
        if (path.startsWith("http")) return path
        return avatars[path]
    }

    val live = info?.live == true

    // الصوت: بنطلبه بعد ما الأعضاء وحالة الغرفة يبقوا معروفين، عشان الإذن ما يتطلبش بدري.
    val askAudio = rememberMediaPermission(camera = false) { granted ->
        if (granted) voice.connect(ctx.applicationContext, scope) else note = StringsC.t("voice.permission")
    }

    // أول ما أبقى عضو في غرفة شغالة، اطلب إذن الصوت واتوصل.
    LaunchedEffect(isMember, live) {
        if (isMember && live && voice.status == "idle") askAudio()
    }

    // الخروج من الشاشة وأنا عضو = خروج من الغرفة فعلًا، وإلا العدّاد بيكبر بمستمعين وهميين.
    fun exitRoom() {
        voice.disconnect()
        if (!isMember) {
            onBack()
            return
        }
        scope.launch {
            withContext(Dispatchers.IO) { api.leave(roomId) }
            onBack()
        }
    }

    Column(Modifier.fillMaxSize().background(c.background).semantics { contentDescription = "غرفة المجلس" }) {

        // ---------------------------------------------------------- الهيدر
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                StringsC.t("back"),
                style = MaterialTheme.typography.bodySmall,
                color = c.goldText,
                modifier = Modifier
                    .background(c.surface2, RoundedCornerShape(999.dp))
                    .clickable { exitRoom() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .semantics { contentDescription = "رجوع من غرفة المجلس" },
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        info?.title ?: StringsC.t("council.title"),
                        style = MaterialTheme.typography.titleMedium,
                        color = c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (live) {
                        Spacer(Modifier.width(6.dp))
                        LivePill()
                    }
                }
                Spacer(Modifier.height(2.dp))
                val hostLine = info?.let {
                    StringsC.t("council.host") + ": " + it.hostName +
                        if (it.topic != null) " · " + it.topic else ""
                } ?: ""
                Text(
                    hostLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isHost) {
                Text(
                    StringsC.t("council.invite"),
                    style = MaterialTheme.typography.labelLarge,
                    color = c.goldText,
                    modifier = Modifier
                        .background(c.surface2, RoundedCornerShape(999.dp))
                        .clickable { sheet = "invite" }
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                        .semantics { contentDescription = "ادعو حد للمجلس" },
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                arNum(members.size),
                style = MaterialTheme.typography.labelLarge,
                color = c.text,
                modifier = Modifier
                    .background(c.surface2, RoundedCornerShape(999.dp))
                    .clickable { sheet = "members" }
                    .padding(horizontal = 11.dp, vertical = 7.dp)
                    .semantics { contentDescription = "أعضاء المجلس" },
            )
            if (isHost && requests.isNotEmpty()) {
                Spacer(Modifier.width(6.dp))
                Text(
                    arNum(requests.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = c.background,
                    modifier = Modifier
                        .background(c.gold, RoundedCornerShape(999.dp))
                        .clickable { sheet = "requests" }
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                        .semantics { contentDescription = arNum(requests.size) + " طلبات انضمام" },
                )
            }
        }

        // ---------------------------------------------------------- المسرح
        Stage(
            info = info,
            members = members,
            me = me,
            picked = questions.firstOrNull { it.picked }?.body,
            speakers = presence.speaking.toSet(),
            muted = presence.muted.toSet(),
            avatarUrl = { avatarUrl(it) },
        )

        if (note != null) {
            Text(
                note!!,
                style = MaterialTheme.typography.bodySmall,
                color = if (note == StringsC.t("council.staffOnly")) c.muted else c.red,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface2)
                    .clickable { note = null }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .semantics { contentDescription = "رسالة حالة المجلس" },
            )
        }

        // ---------------------------------------------------------- التابات
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SegPill(StringsC.t("council.tabChat"), tab == "chat") { tab = "chat" }
            SegPill(StringsC.t("council.tabQuestions") + if (questions.isNotEmpty()) " " + arNum(questions.size) else "", tab == "qa") { tab = "qa" }
            SegPill(StringsC.t("council.tabPolls") + if (polls.any { !it.closed }) " " + arNum(polls.count { !it.closed }) else "", tab == "polls") { tab = "polls" }
        }

        // ---------------------------------------------------------- المحتوى
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                !loaded -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(StringsC.t("council.loading"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
                info == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(StringsC.t("council.missing"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
                tab == "chat" -> ChatTab(
                    messages = messages,
                    myId = me,
                    avatarUrl = { avatarUrl(it) },
                    emptyText = StringsC.t("council.noMessages"),
                )
                tab == "qa" -> QuestionsTab(
                    questions = questions,
                    isStaff = isHost,
                    onVote = { q -> perform({ api.voteQuestion(q.id) }) },
                    onPick = { q -> perform({ api.pickQuestion(q.id, !q.picked) }) },
                    onFinish = { q -> perform({ api.finishQuestion(q.id, false) }) },
                )
                else -> PollsTab(
                    polls = polls,
                    isHost = isHost,
                    onVote = { p, i -> perform({ api.pollVote(p.id, i) }) },
                    onClose = { p -> perform({ api.pollClose(p.id) }) },
                    onNew = { sheet = "poll" },
                )
            }
        }

        // ---------------------------------------------------------- الشريط السفلي
        Column(Modifier.fillMaxWidth().background(c.surface).padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // الإيد + الانضمام
                if (!isMember) {
                    ActionPill(
                        label = StringsC.t("council.join"),
                        gold = true,
                        enabled = live && !busy,
                        desc = "ادخل المجلس",
                    ) { perform({ api.join(roomId) }) { askAudio() } }
                } else {
                    val pending = speak?.second == "pending"
                    // والمايك شغال، «ارفع إيدك» بيبقى ثانوي (إطار ذهبي بدون تعبئة) عشان يبان إن المايك هو الأساسي
                    val micPrimary = voice.micOn && voice.status == "connected"
                    ActionPill(
                        label = if (pending) StringsC.t("council.speakPending") else StringsC.t("council.speak"),
                        gold = !pending && !micPrimary,
                        outline = !pending && micPrimary,
                        enabled = live && !busy,
                        desc = if (pending) "طلب التحدث قيد الانتظار" else "ارفع إيدك للتحدث",
                    ) {
                        if (pending) {
                            val rid = speak?.first
                            if (rid != null) perform({ api.cancelSpeak(rid) })
                        } else {
                            perform({ api.requestSpeak(roomId) })
                        }
                    }
                }
                if (isMember && live) {
                    ActionPill(
                        label = StringsC.t("council.leave"),
                        gold = false,
                        enabled = !busy,
                        desc = "اخرج من المجلس",
                    ) { perform({ api.leave(roomId) }) }
                }
                if (isMember) {
                    ActionPill(
                        label = if (voice.micOn) StringsC.t("voice.micOn") else StringsC.t("voice.micOff"),
                        gold = voice.micOn,
                        enabled = voice.status == "connected",
                        desc = if (voice.micOn) "اكتم صوتك" else "شغّل المايك",
                    ) { voice.setMic(!voice.micOn, scope) }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (tab == "chat" || tab == "qa") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(c.surface2, RoundedCornerShape(999.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        if (draft.isEmpty()) {
                            Text(
                                if (tab == "qa") StringsC.t("council.askHint") else StringsC.t("council.msgHint"),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
                            )
                        }
                        BasicTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            singleLine = false,
                            maxLines = 4,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                            cursorBrush = SolidColor(c.gold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { contentDescription = if (tab == "qa") "نص السؤال" else "نص رسالة المجلس" },
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    val canSend = draft.trim().isNotEmpty() && !busy && live && isMember
                    Text(
                        if (tab == "qa") StringsC.t("council.ask") else StringsC.t("council.send"),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (canSend) c.background else c.muted,
                        modifier = Modifier
                            .background(if (canSend) c.gold else c.surface2, RoundedCornerShape(999.dp))
                            .clickable(enabled = canSend) {
                                val body = draft.trim()
                                if (body.isEmpty()) return@clickable
                                if (tab == "qa") {
                                    perform({ api.ask(roomId, body) }) { draft = "" }
                                } else {
                                    perform({ api.sendMessage(roomId, body) }) { draft = "" }
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .semantics { contentDescription = if (tab == "qa") "أرسل السؤال" else "أرسل رسالة المجلس" },
                    )
                }
            }
            Text(
                voiceLine(voice),
                style = MaterialTheme.typography.bodySmall,
                color = if (voice.status == "failed") c.red else c.muted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .semantics { contentDescription = "حالة الصوت" },
            )
        }
    }

    // ---------------------------------------------------------- النوافذ
    val openSheet = sheet
    if (openSheet == "members") {
        SheetDialog(title = StringsC.t("council.members"), onDismiss = { sheet = null }) {
            MemberList(members = members, hostId = info?.hostId, myId = me, avatarUrl = { avatarUrl(it) })
        }
    }
    if (openSheet == "requests") {
        SheetDialog(title = StringsC.t("council.requests"), onDismiss = { sheet = null }) {
            if (requests.isEmpty()) {
                Text(StringsC.t("council.noRequests"), style = MaterialTheme.typography.bodySmall, color = c.muted)
            } else {
                requests.forEach { p ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(name = p.name, url = avatarUrl(p.avatar), size = 36)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.name, style = MaterialTheme.typography.bodyMedium, color = c.text)
                            p.username?.let { LtrText("@" + it, style = MaterialTheme.typography.bodySmall, color = c.muted) }
                        }
                        ActionPill(StringsC.t("council.approve"), true, !busy, "اقبل ${p.username ?: p.name}") {
                            perform({ api.joinDecide(roomId, p.userId, true) }) { requests = requests.filterNot { it.userId == p.userId } }
                        }
                        Spacer(Modifier.width(6.dp))
                        ActionPill(StringsC.t("council.reject"), false, !busy, "ارفض ${p.username ?: p.name}") {
                            perform({ api.joinDecide(roomId, p.userId, false) }) { requests = requests.filterNot { it.userId == p.userId } }
                        }
                    }
                }
            }
        }
    }
    if (openSheet == "invite") {
        SheetDialog(title = StringsC.t("council.invite"), onDismiss = { sheet = null }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(c.surface2, RoundedCornerShape(999.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    if (search.isEmpty()) {
                        Text(
                            StringsC.t("council.inviteSearch"),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                    }
                    BasicTextField(
                        value = search,
                        onValueChange = { search = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                        cursorBrush = SolidColor(c.gold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = "بحث عن شخص لدعوته" },
                    )
                }
                ActionPill(
                    label = if (searching) "…" else StringsC.t("council.search"),
                    gold = true,
                    enabled = search.trim().length >= 2 && !searching,
                    desc = "ابحث عن شخص",
                ) {
                    if (searching) return@ActionPill
                    searching = true
                    scope.launch {
                        found = withContext(Dispatchers.IO) { client.findPeople(search.trim()) }
                        searching = false
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            if (found.isEmpty()) {
                Text(StringsC.t("council.noPeople"), style = MaterialTheme.typography.bodySmall, color = c.muted)
            } else {
                found.take(20).forEach { person ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(name = person.name ?: person.username ?: "ونس", url = avatarUrl(person.avatarUrl), size = 36)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                person.name ?: person.username ?: "—",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.text,
                            )
                            person.username?.let {
                                LtrText("@" + it, style = MaterialTheme.typography.bodySmall, color = c.muted)
                            }
                        }
                        if (person.id in invited) {
                            Text(StringsC.t("council.invited"), style = MaterialTheme.typography.bodySmall, color = c.green)
                        } else {
                            ActionPill(
                                label = StringsC.t("council.invite"),
                                gold = false,
                                enabled = !busy,
                                desc = "ادعو ${person.username ?: person.name ?: ""}",
                            ) {
                                perform({ api.inviteToRoom(roomId, person.id) }) {
                                    invited = invited + person.id
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (openSheet == "poll") {
        NewPollDialog(
            onDismiss = { sheet = null },
            onCreate = { q, opts ->
                perform({ api.pollCreate(roomId, q, opts, false) }) { sheet = null }
            },
        )
    }

    // طلبات الانضمام بتتحدث من غير ما تفتح النافذة (للمضيف بس).
    LaunchedEffect(roomId, isHost) {
        if (!isHost) return@LaunchedEffect
        while (true) {
            val list = withContext(Dispatchers.IO) { api.joinRequests(roomId) }
            requests = list
            delay(15000L)
        }
    }
}

// ------------------------------------------------------------------ أجزاء الواجهة

private fun voiceLine(voice: VoiceSession): String = when (voice.status) {
    "connecting" -> StringsC.t("voice.connecting")
    "connected" -> StringsC.t("voice.connected")
    "failed" -> voice.error ?: StringsC.t("voice.failed")
    else -> StringsC.t("voice.idle")
}

@Composable
private fun SegPill(label: String, on: Boolean, onClick: () -> Unit) {
    val c = LocalWanasColors.current
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = if (on) c.background else c.muted,
        modifier = Modifier
            .background(if (on) c.gold else c.surface2, RoundedCornerShape(999.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp)
            .semantics { contentDescription = "تاب $label" },
    )
}

@Composable
private fun ActionPill(
    label: String,
    gold: Boolean,
    enabled: Boolean,
    desc: String,
    outline: Boolean = false,
    onClick: () -> Unit,
) {
    val c = LocalWanasColors.current
    val shape = RoundedCornerShape(999.dp)
    val outlined = outline && enabled
    val bg = if (!enabled) c.surface2 else if (gold) c.gold else c.surface2
    val fg = when {
        !enabled -> c.muted
        gold -> c.background
        outlined -> c.gold
        else -> c.text
    }
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = fg,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .background(if (outlined) c.surface else bg, shape)
            .then(if (outlined) Modifier.border(1.5.dp, c.gold, shape) else Modifier)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .semantics { contentDescription = desc },
    )
}

@Composable
private fun Avatar(name: String, url: String?, size: Int, ring: Boolean = false) {
    val c = LocalWanasColors.current
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(c.surface2)
            .then(if (ring) Modifier.border(2.dp, c.gold, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                name.trim().firstOrNull()?.toString() ?: "و",
                style = MaterialTheme.typography.titleSmall,
                color = c.goldText,
            )
        }
    }
}

@Composable
internal fun Stage(
    info: CouncilInfo?,
    members: List<CouncilPerson>,
    me: String?,
    picked: String?,
    speakers: Set<String>,
    avatarUrl: (String?) -> String?,
    muted: Set<String> = emptySet(),
) {
    val c = LocalWanasColors.current
    // المسرح = المضيف + المشرفين + المتحدثين بس (زي RN) — المستمعين في المدرّج
    val onStage = members.filter {
        it.role == "host" || it.role == "moderator" || it.role == "speaker"
    }
    val shown = onStage.take(7)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.surface)
            .padding(vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (info != null) {
                val hostLabel = info.hostName + " · مضيف"
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.semantics { contentDescription = "على المسرح · " + hostLabel },
                ) {
                    Avatar(name = info.hostName, url = avatarUrl(info.hostAvatar), size = 56, ring = true)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        hostLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.goldText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            shown.forEach { p ->
                if (info == null || p.userId != info.hostId) {
                    val who = if (me != null && p.userId == me) "انت" else p.name
                    // نفس لواحق الأدوار في RN: «· مضيف» و«· مشرف»
                    val label = when (p.role) {
                        "host" -> who + " · مضيف"
                        "moderator" -> who + " · مشرف"
                        else -> who
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.semantics { contentDescription = "على المسرح · " + label },
                    ) {
                        Avatar(name = p.name, url = avatarUrl(p.avatar), size = 44, ring = p.userId in speakers)
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // بند ٥٨: ميكروفون مقفول — من حضور الغرفة
                            if (p.userId in muted) {
                                Text(
                                    "\uD83D\uDD07",
                                    fontSize = 9.sp,
                                    modifier = Modifier
                                        .testTag("council-muted-" + p.userId)
                                        .semantics { contentDescription = "الميكروفون مقفول · " + label },
                                )
                                Spacer(Modifier.width(3.dp))
                            }
                            Text(
                                label,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            if (onStage.size > shown.size) {
                Text(
                    "+" + arNum(onStage.size - shown.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = c.muted,
                    modifier = Modifier.semantics {
                        contentDescription = "باقي على المسرح " + arNum(onStage.size - shown.size)
                    },
                )
            }
        }
        if (onStage.isEmpty()) {
            Text(
                "مفيش متحدثين على المرسح لسه",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .semantics { contentDescription = "المسرح فاضي" },
            )
        }
        if (picked != null) {
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .background(c.goldSoft, RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .semantics { contentDescription = "السؤال المطروح على المسرح" },
            ) {
                Text(
                    StringsC.t("council.picked"),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.goldText,
                    fontSize = 10.sp,
                )
                Spacer(Modifier.height(2.dp))
                Text(picked, style = MaterialTheme.typography.bodyMedium, color = c.text)
            }
        }
        if (info != null && info.topic != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                info.topic,
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun ChatTab(
    messages: List<CouncilMessage>,
    myId: String?,
    avatarUrl: (String?) -> String?,
    emptyText: String,
) {
    val c = LocalWanasColors.current
    val state = rememberLazyListState()
    if (messages.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(emptyText, style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
        return
    }
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) state.animateScrollToItem(messages.size - 1)
    }
    LazyColumn(
        state = state,
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(messages, key = { it.id }) { m ->
            val mine = myId != null && m.senderId == myId
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
            ) {
                if (!mine) {
                    Text(m.senderName, style = MaterialTheme.typography.bodySmall, color = c.goldText, fontSize = 10.sp)
                    Spacer(Modifier.height(2.dp))
                }
                Text(
                    m.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (mine) c.background else c.text,
                    modifier = Modifier
                        .background(if (mine) c.gold else c.surface2, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun QuestionsTab(
    questions: List<CouncilQuestion>,
    isStaff: Boolean,
    onVote: (CouncilQuestion) -> Unit,
    onPick: (CouncilQuestion) -> Unit,
    onFinish: (CouncilQuestion) -> Unit,
) {
    val c = LocalWanasColors.current
    if (questions.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(StringsC.t("council.noQuestions"), style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(questions, key = { it.id }) { q ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (q.picked) c.goldSoft else c.surface2, RoundedCornerShape(18.dp))
                    .padding(12.dp),
            ) {
                if (q.picked) {
                    Text(
                        StringsC.t("council.picked"),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.goldText,
                        fontSize = 10.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Text(q.body, style = MaterialTheme.typography.bodyMedium, color = c.text)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(q.authorName, style = MaterialTheme.typography.bodySmall, color = c.muted)
                    Spacer(Modifier.weight(1f))
                    Text(
                        arNum(q.votes) + " " + StringsC.t("council.votes"),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                    Spacer(Modifier.width(8.dp))
                    ActionPill("▲ " + StringsC.t("council.vote"), false, true, "صوّت للسؤال") { onVote(q) }
                    if (isStaff) {
                        Spacer(Modifier.width(6.dp))
                        ActionPill(
                            if (q.picked) StringsC.t("council.hide") else StringsC.t("council.pick"),
                            q.picked,
                            true,
                            if (q.picked) "شيل السؤال من المسرح" else "اطرح السؤال",
                        ) { onPick(q) }
                        Spacer(Modifier.width(6.dp))
                        ActionPill(StringsC.t("council.finish"), false, true, "خلّص السؤال") { onFinish(q) }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun PollsTab(
    polls: List<CouncilPoll>,
    isHost: Boolean,
    onVote: (CouncilPoll, Int) -> Unit,
    onClose: (CouncilPoll) -> Unit,
    onNew: () -> Unit,
) {
    val c = LocalWanasColors.current
    Column(Modifier.fillMaxSize()) {
        if (isHost) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                ActionPill(StringsC.t("council.newPoll"), true, true, "تصويت جديد") { onNew() }
            }
        }
        if (polls.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(StringsC.t("council.noPolls"), style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
            return@Column
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(polls, key = { it.id }) { p ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface2, RoundedCornerShape(18.dp))
                        .padding(12.dp),
                ) {
                    Text(p.question, style = MaterialTheme.typography.titleSmall, color = c.text)
                    Spacer(Modifier.height(8.dp))
                    p.options.forEachIndexed { i, label ->
                        val count = p.counts.getOrElse(i) { 0 }
                        val pct = if (p.total > 0) (count * 100) / p.total else 0
                        val mine = p.mine == i
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (mine) c.goldSoft else c.background)
                                .clickable(enabled = !p.closed) { onVote(p, i) }
                                .padding(horizontal = 10.dp, vertical = 9.dp)
                                .semantics { contentDescription = "صوّت على $label" },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.text,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                arNum(count) + " · " + arNum(pct) + "%",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (mine) c.goldText else c.muted,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (p.closed) StringsC.t("council.pollClosed") else arNum(p.total) + " " + StringsC.t("council.votes"),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                        Spacer(Modifier.weight(1f))
                        if (isHost && !p.closed) {
                            ActionPill(StringsC.t("council.close"), false, true, "اقفل التصويت") { onClose(p) }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun MemberList(
    members: List<CouncilPerson>,
    hostId: String?,
    myId: String?,
    avatarUrl: (String?) -> String?,
) {
    val c = LocalWanasColors.current
    if (members.isEmpty()) {
        Text(StringsC.t("council.noRequests"), style = MaterialTheme.typography.bodySmall, color = c.muted)
        return
    }
    LazyColumn(Modifier.fillMaxWidth().height(320.dp)) {
        items(members, key = { it.userId }) { p ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(name = p.name, url = avatarUrl(p.avatar), size = 38, ring = p.userId == hostId)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        p.name + if (myId != null && p.userId == myId) " (انت)" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                    )
                    p.username?.let { LtrText("@" + it, style = MaterialTheme.typography.bodySmall, color = c.muted) }
                }
                if (p.userId == hostId) {
                    Text(StringsC.t("council.host"), style = MaterialTheme.typography.bodySmall, color = c.goldText, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun SheetDialog(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val c = LocalWanasColors.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.surface, RoundedCornerShape(24.dp))
                .padding(16.dp)
                .semantics { contentDescription = "نافذة $title" },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = c.text)
                Spacer(Modifier.weight(1f))
                Text(
                    StringsC.t("council.close2"),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.goldText,
                    modifier = Modifier
                        .clickable { onDismiss() }
                        .padding(6.dp)
                        .semantics { contentDescription = "اقفل نافذة $title" },
                )
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun NewPollDialog(onDismiss: () -> Unit, onCreate: (String, List<String>) -> Unit) {
    val c = LocalWanasColors.current
    var question by remember { mutableStateOf("") }
    var options by remember { mutableStateOf(listOf("", "")) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.surface, RoundedCornerShape(24.dp))
                .padding(16.dp)
                .semantics { contentDescription = "نافذة تصويت جديد" },
        ) {
            Text(StringsC.t("council.newPoll"), style = MaterialTheme.typography.titleMedium, color = c.text)
            Spacer(Modifier.height(10.dp))
            Text(StringsC.t("council.pollQuestion"), style = MaterialTheme.typography.bodySmall, color = c.muted)
            Spacer(Modifier.height(4.dp))
            BasicTextField(
                value = question,
                onValueChange = { question = it },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                cursorBrush = SolidColor(c.gold),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface2, RoundedCornerShape(12.dp))
                    .padding(12.dp)
                    .semantics { contentDescription = "سؤال التصويت" },
            )
            Spacer(Modifier.height(10.dp))
            options.forEachIndexed { i, value ->
                Spacer(Modifier.height(6.dp))
                BasicTextField(
                    value = value,
                    onValueChange = { v -> options = options.toMutableList().also { it[i] = v } },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                    cursorBrush = SolidColor(c.gold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface2, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                        .semantics { contentDescription = "اختيار ${i + 1}" },
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionPill(StringsC.t("council.pollAddOption"), false, options.size < 6, "زود اختيار") {
                    if (options.size < 6) options = options + ""
                }
                ActionPill(StringsC.t("council.cancel"), false, true, "إلغاء التصويت") { onDismiss() }
                Spacer(Modifier.weight(1f))
                val ready = question.trim().isNotEmpty() && options.count { it.trim().isNotEmpty() } >= 2
                ActionPill(StringsC.t("council.create"), true, ready, "اعمل التصويت") {
                    val clean = options.map { it.trim() }.filter { it.isNotEmpty() }
                    if (question.trim().isNotEmpty() && clean.size >= 2) {
                        onCreate(question.trim(), clean)
                    }
                }
            }
        }
    }
}
