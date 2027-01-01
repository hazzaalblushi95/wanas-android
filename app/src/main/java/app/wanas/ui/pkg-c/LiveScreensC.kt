package app.wanas.ui.pkg_c

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.ui.icons.IonIcon
import app.wanas.data.SupabaseClient
import app.wanas.ui.LiveReactionLayer
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.arNum
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * اللايف — `/live/new` و `/live/[id]`.
 * الجلسة من `live_sessions`، البدء بـ`start_live`، التعليقات بـ`live_comment`،
 * والخروج بـ`live_leave`. الصوت/الفيديو LiveKit بـ`kind: "live"` (المضيف بينشر الكاميرا).
 */

@Composable
fun LiveNewContent(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val ctx = LocalContext.current
    val api = remember { LiveApi(ctx.applicationContext) }
    val scope = rememberCoroutineScope()
    val c = LocalWanasColors.current

    var title by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf("public") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var started by remember { mutableStateOf<String?>(null) }

    val liveId = started
    if (liveId != null) {
        LiveRoom(client = client, api = api, sessionId = liveId, onBack = onBack, isHostFresh = true)
        return
    }

    Column(Modifier.fillMaxSize().background(c.background).semantics { contentDescription = "شاشة بث جديد" }) {
        CBackHeader(StringsC.t("live.new"), StringsC.t("live.newHint"), onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CField(
                value = title,
                onValueChange = { title = it; error = null },
                label = StringsC.t("live.titleField"),
                ltr = false,
            )
            Text(StringsC.t("live.visibility"), style = MaterialTheme.typography.bodySmall, color = c.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CInlineButton(
                    label = StringsC.t("majlis.public"),
                    gold = visibility == "public",
                    desc = "بث عام",
                ) { visibility = "public" }
                CInlineButton(
                    label = StringsC.t("majlis.private"),
                    gold = visibility == "private",
                    desc = "بث خاص",
                ) { visibility = "private" }
            }
            CButton(
                label = if (busy) StringsC.t("live.starting") else StringsC.t("live.start"),
                enabled = title.trim().isNotEmpty() && !busy,
                desc = "ابدأ البث",
            ) {
                if (busy) return@CButton
                busy = true
                error = null
                scope.launch {
                    val (id, msg) = withContext(Dispatchers.IO) { api.startLive(title.trim(), visibility) }
                    busy = false
                    if (id != null) started = id else error = msg
                }
            }
            error?.let { CNote(it, error = true) }
            CNote(StringsC.t("live.hostNote"))
        }
    }
}

@Composable
fun LiveIdContent(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val ctx = LocalContext.current
    val api = remember { LiveApi(ctx.applicationContext) }
    val c = LocalWanasColors.current
    var list by remember { mutableStateOf<List<LiveSession>?>(null) }
    var picked by remember { mutableStateOf(arg) }

    val id = picked
    if (id != null && id.isNotBlank()) {
        LiveRoom(client = client, api = api, sessionId = id, onBack = onBack, isHostFresh = false)
        return
    }

    LaunchedEffect(Unit) {
        // من غير معرّف: البثوث الشغالة دلوقتي من live_sessions
        list = withContext(Dispatchers.IO) {
            val ids = ArrayList<String>()
            // نقرا القايمة عن طريق نفس الـAPI (session لكل صف)
            ids.addAll(api.liveIdsNow())
            ids.mapNotNull { api.session(it) }
        }
    }

    Column(Modifier.fillMaxSize().background(c.background).semantics { contentDescription = "شاشة اللايف" }) {
        CBackHeader(StringsC.t("live.title"), StringsC.t("live.listHint"), onBack)
        val lives = list
        when {
            lives == null -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(StringsC.t("auth.loading"), style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
            lives.isEmpty() -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(StringsC.t("live.noLives"), style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
            else -> Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                lives.forEach { s ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface2, RoundedCornerShape(18.dp))
                            .clickable { picked = s.id }
                            .padding(14.dp)
                            .semantics { contentDescription = "افتح بث ${s.title}" },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(c.red), contentAlignment = Alignment.Center) {
                            Text("●", color = c.background, fontSize = 14.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.title, style = MaterialTheme.typography.titleSmall, color = c.text)
                            Text(
                                s.hostName + " · " + arNum(s.peakViewers) + " " + StringsC.t("live.viewers"),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveRoom(
    client: SupabaseClient,
    api: LiveApi,
    sessionId: String,
    onBack: () -> Unit,
    isHostFresh: Boolean,
) {
    val c = LocalWanasColors.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val me = remember { api.me() }
    val voice = rememberVoiceSession("live", sessionId)

    var session by remember { mutableStateOf<LiveSession?>(null) }
    var comments by remember { mutableStateOf<List<LiveComment>>(emptyList()) }
    var commentsError by remember { mutableStateOf<String?>(null) }
    var commentsTick by remember { mutableStateOf(0) }
    var hostAvatarUrl by remember { mutableStateOf<String?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    // بند ٥٥: ضيوف اللايف — صفوف + أسماء + مشاهدين + مفاتيح
    var guestRows by remember { mutableStateOf<List<GuestRow>>(emptyList()) }
    var guestNames by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var guestViewers by remember { mutableStateOf<List<String>>(emptyList()) }
    var guestFlags by remember { mutableStateOf(GuestFlags()) }
    // بند ٥٦: عدّادات الطبقة + تجميع التفاعلات
    var viewersCount by remember { mutableStateOf(0) }
    var likesCount by remember { mutableStateOf(0) }
    val reactBatch = remember { app.wanas.data.LiveReactions.Batch() }

    fun react(kind: String) {
        app.wanas.ui.LiveReactionBus.push()
        val now = System.currentTimeMillis()
        if (reactBatch.add(kind, now)) {
            scope.launch {
                delay(app.wanas.data.LiveReactions.BATCH_MS)
                val batch = reactBatch.flush()
                batch.forEach { (k, n) ->
                    withContext(Dispatchers.IO) {
                        api.guestCall("live_react", sessionId, org.json.JSONObject().put("p_kind", k).put("p_n", n))
                    }
                }
                android.util.Log.i("WanasLive", "LIVE_REACT sent=" + batch.joinToString(",") { it.first + ":" + it.second })
            }
        }
    }

    val isHost = (session?.hostId != null && session?.hostId == me) || isHostFresh
    val askCam = rememberMediaPermission(camera = isHost) { granted ->
        if (granted) voice.connect(ctx.applicationContext, scope, withCamera = isHost, publishMic = isHost)
        else note = StringsC.t("voice.permission")
    }

    fun exit() {
        scope.launch {
            withContext(Dispatchers.IO) { api.leave(sessionId) }
            voice.disconnect()
            onBack()
        }
    }

    // الجلسة كل ٢٠ ثانية، والتعليقات كل ٥ — التعليقات هي اللي بتتغير فعلًا.
    LaunchedEffect(sessionId) {
        while (true) {
            val s = withContext(Dispatchers.IO) { api.session(sessionId) }
            session = s
            loaded = true
            if (s != null && !s.live) break
            delay(20000L)
        }
    }

    // `live_comments_list` — سقف ٤٠، الأقدم الأول. بنسحب كل ٥ ثواني، و«جرّب تاني» بتعيد الدورة فورًا.
    LaunchedEffect(sessionId, commentsTick) {
        while (true) {
            val page = withContext(Dispatchers.IO) { api.comments(sessionId) }
            comments = page.items
            commentsError = page.error
            delay(5000L)
        }
    }

    // المضيف بس هو اللي محتاج إذن الكاميرا/المايك؛ المشاهد بيدخل من غير أي إذن.
    LaunchedEffect(loaded, isHost) {
        if (!loaded) return@LaunchedEffect
        if (isHost) {
            askCam()
        } else {
            voice.connect(ctx.applicationContext, scope, withCamera = false, publishMic = false)
        }
    }

    val hostAvatarPath = session?.hostAvatar
    LaunchedEffect(hostAvatarPath) {
        val path = hostAvatarPath
        hostAvatarUrl = when {
            path.isNullOrBlank() -> null
            path.startsWith("http") -> path
            else -> withContext(Dispatchers.IO) { client.signedMedia(listOf(path))[path] }
        }
    }

    // الضيوف كل ٥ ثواني زي RN (والمشاهدين للمضيف بس، بحد ٤٥ ثانية)
    LaunchedEffect(sessionId, isHost) {
        while (true) {
            val r = withContext(Dispatchers.IO) { api.guests(sessionId) }
            guestRows = r
            if (isHost) {
                val v = withContext(Dispatchers.IO) { api.viewers(sessionId) }
                guestViewers = v
                guestNames = withContext(Dispatchers.IO) { api.names(v + r.map { it.userId }) }
            }
            delay(LiveGuestsRules.POLL_MS)
        }
    }

    // نبضة الطبقة كل ١٢ ثانية: مشاهدين · قلوب · مفاتيح · ونهاية البث
    LaunchedEffect(sessionId) {
        while (true) {
            val p = withContext(Dispatchers.IO) { api.ping(sessionId) }
            if (p != null) {
                p.viewers?.let { viewersCount = it }
                p.likes?.let { likesCount = it }
                if (p.comments != null || p.reactions != null || p.guests != null) {
                    guestFlags = guestFlags.copy(
                        comments = p.comments ?: guestFlags.comments,
                        reactions = p.reactions ?: guestFlags.reactions,
                        guests = p.guests ?: guestFlags.guests,
                    )
                }
                if (LiveOverlayRules.ended(p)) {
                    session = session?.copy(live = false)
                    android.util.Log.i("WanasLive", "LIVE_ENDED_BY_PING")
                    break
                }
            }
            delay(LiveOverlayRules.PING_MS)
        }
    }

    fun guestAction(fn: String, extra: org.json.JSONObject = org.json.JSONObject(), syncTarget: String? = null) {
        scope.launch {
            val (ok, msg) = withContext(Dispatchers.IO) { api.guestCall(fn, sessionId, extra) }
            if (!ok) {
                note = msg
            } else {
                if (syncTarget != null) withContext(Dispatchers.IO) { api.voiceSync(sessionId, syncTarget) }
                guestRows = withContext(Dispatchers.IO) { api.guests(sessionId) }
                android.util.Log.i("WanasLive", "LIVE_GUEST fn=" + fn + " ok=true rows=" + guestRows.size)
            }
        }
    }

    Column(Modifier.fillMaxSize().background(c.background).semantics { contentDescription = "غرفة اللايف" }) {
        // الهيدر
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
                    .clickable { exit() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .semantics { contentDescription = "رجوع من اللايف" },
            )
            Spacer(Modifier.width(10.dp))
            Box(Modifier.size(32.dp).clip(CircleShape).background(c.surface2), contentAlignment = Alignment.Center) {
                val url = hostAvatarUrl
                if (url != null) {
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        (session?.hostName ?: "و").trim().firstOrNull()?.toString() ?: "و",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.goldText,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        session?.title ?: StringsC.t("live.title"),
                        style = MaterialTheme.typography.titleSmall,
                        color = c.text,
                        maxLines = 1,
                    )
                    if (session?.live == true) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(c.red)
                                .padding(horizontal = 7.dp, vertical = 1.dp),
                        ) {
                            Text(StringsC.t("council.live"), style = MaterialTheme.typography.bodySmall, color = c.background, fontSize = 9.sp)
                        }
                    }
                }
                Text(
                    (session?.hostName ?: "…") + " · " + arNum(session?.peakViewers ?: 0) + " " + StringsC.t("live.viewers"),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                )
            }
            if (isHost) {
                CInlineButton(
                    label = if (voice.camOn) StringsC.t("voice.camOff") else StringsC.t("voice.camOn"),
                    gold = voice.camOn,
                    enabled = voice.status == "connected",
                    desc = "تشغيل أو إيقاف الكاميرا",
                ) { voice.setCamera(!voice.camOn, scope) }
                Spacer(Modifier.width(6.dp))
                // بند ٥٧: إنهاء البث للمضيف — نفس end_live في RN
                Text(
                    StringsC.t("live.end"),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.background,
                    modifier = Modifier
                        .background(c.red, RoundedCornerShape(999.dp))
                        .clickable(enabled = !busy) {
                            busy = true
                            scope.launch {
                                val (ok, msg) = withContext(Dispatchers.IO) { api.endLive(sessionId) }
                                busy = false
                                android.util.Log.i("WanasLive", "LIVE_END ok=" + ok + " session=" + sessionId.takeLast(6))
                                if (ok) exit() else note = msg
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("live-end")
                        .semantics { contentDescription = "إنهاء البث" },
                )
            }
        }

        // طبقة التفاعل (بند ٥٦): عدّادات + مفاتيح المضيف + أزرار التفاعل
        LiveOverlayBar(
            viewers = viewersCount,
            likes = likesCount,
            host = isHost,
            flags = guestFlags,
            onToggleComments = {
                val next = !guestFlags.comments
                guestFlags = guestFlags.copy(comments = next)
                scope.launch {
                    withContext(Dispatchers.IO) { api.setSettings(sessionId, next, guestFlags.reactions) }
                }
            },
            onToggleReactions = {
                val next = !guestFlags.reactions
                guestFlags = guestFlags.copy(reactions = next)
                scope.launch {
                    withContext(Dispatchers.IO) { api.setSettings(sessionId, guestFlags.comments, next) }
                }
            },
            onReact = { kind -> react(kind) },
        )

        // شريط الضيوف (بند ٥٥) فوق الفيديو
        LiveGuestsBar(
            rows = guestRows,
            names = guestNames,
            viewers = guestViewers,
            me = me,
            host = isHost,
            flags = guestFlags,
            onRequest = { guestAction("live_guest_request") },
            onCancelMine = { guestAction("live_guest_end") },
            onInvite = { u -> guestAction("live_guest_invite", org.json.JSONObject().put("p_user", u)) },
            onEndGuest = { u ->
                guestAction("live_guest_end", org.json.JSONObject().put("p_user", u), syncTarget = u)
            },
            onMuteGuest = { u, m ->
                guestAction("live_guest_mute", org.json.JSONObject().put("p_user", u).put("p_muted", m), syncTarget = u)
            },
            onRespond = { accept ->
                guestAction("live_guest_respond", org.json.JSONObject().put("p_accept", accept))
            },
            onToggleGuests = {
                val next = !guestFlags.guests
                guestFlags = guestFlags.copy(guests = next)
                scope.launch { withContext(Dispatchers.IO) { api.setGuestsFlag(sessionId, next) } }
            },
        )

        // الفيديو
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(9f / 12f)
                .background(c.surface2),
            contentAlignment = Alignment.Center,
        ) {
            val remote = voice.remoteVideo
            val local = voice.localVideo
            when {
                isHost && local != null -> VoiceVideo(local, Modifier.fillMaxSize())
                remote != null -> VoiceVideo(remote, Modifier.fillMaxSize())
                else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // مفيش فيديو → أيقونة كاميرا مقفولة وسط المساحة بدل فراغ أسود
                    IonIcon(
                        name = "videocam-off-outline",
                        contentDescription = "الكاميرا مقفولة",
                        tint = c.muted,
                        size = 46.dp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        when (voice.status) {
                            "connected" -> if (voice.camOn) StringsC.t("live.waitVideo") else StringsC.t("voice.camOff")
                            "connecting" -> StringsC.t("voice.connecting")
                            "failed" -> voice.error ?: StringsC.t("voice.failed")
                            else -> StringsC.t("voice.idle")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                }
            }
            if (session?.live == false) {
                Box(Modifier.fillMaxSize().background(c.background.copy(alpha = 0.75f)), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(StringsC.t("live.ended"), style = MaterialTheme.typography.titleMedium, color = c.text)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            StringsC.t("back"),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.goldText,
                            modifier = Modifier
                                .clickable { exit() }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .semantics { contentDescription = "رجوع من بث خلص" },
                        )
                    }
                }
            }
            // بند ٥٧: فقاعات التفاعل فوق الفيديو (بند ٥٦ هو اللي بيبعت الضغطات)
            LiveReactionLayer(sessionId = sessionId, host = isHost, modifier = Modifier.fillMaxSize())
        }

        // التعليقات
        val state = rememberLazyListState()
        LaunchedEffect(comments.size) {
            if (comments.isNotEmpty()) state.animateScrollToItem(comments.size - 1)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (comments.isEmpty() && commentsError != null) {
                // خطأ = رسالة عربية + «جرّب تاني»، مش لودر بيلف على الفاضي.
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        commentsError ?: StringsC.t("live.commentsError"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        StringsC.t("council.retry"),
                        style = MaterialTheme.typography.labelLarge,
                        color = c.background,
                        modifier = Modifier
                            .background(c.gold, RoundedCornerShape(999.dp))
                            .clickable { commentsTick += 1 }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .semantics { contentDescription = "جرّب تحميل التعليقات تاني" },
                    )
                }
            } else if (comments.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(StringsC.t("live.noComments"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
            } else {
                LazyColumn(state = state, modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                    items(comments, key = { it.id }) { cm ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                            Text(
                                cm.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.goldText,
                                modifier = Modifier.padding(end = 6.dp),
                            )
                            Text(cm.body, style = MaterialTheme.typography.bodyMedium, color = c.text)
                        }
                    }
                }
            }
        }

        // الإدخال
        Column(Modifier.fillMaxWidth().background(c.surface).padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(c.surface2, RoundedCornerShape(999.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    if (draft.isEmpty()) {
                        Text(StringsC.t("live.commentHint"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                        cursorBrush = SolidColor(c.gold),
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "نص تعليق اللايف" },
                    )
                }
                Spacer(Modifier.width(8.dp))
                val canSend = draft.trim().isNotEmpty() && !busy && session?.commentsOn != false
                Text(
                    StringsC.t("council.send"),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (canSend) c.background else c.muted,
                    modifier = Modifier
                        .background(if (canSend) c.gold else c.surface2, RoundedCornerShape(999.dp))
                        .clickable(enabled = canSend) {
                            val body = draft.trim()
                            if (body.isEmpty()) return@clickable
                            busy = true
                            scope.launch {
                                val (ok, msg) = withContext(Dispatchers.IO) { api.comment(sessionId, body) }
                                busy = false
                                if (ok) {
                                    draft = ""
                                    val page = withContext(Dispatchers.IO) { api.comments(sessionId) }
                                    comments = page.items
                                    commentsError = page.error
                                } else {
                                    note = msg
                                }
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .semantics { contentDescription = "أرسل تعليق اللايف" },
                )
            }
            note?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
        }
    }
}
