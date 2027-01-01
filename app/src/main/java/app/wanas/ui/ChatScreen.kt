package app.wanas.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import app.wanas.ui.icons.IonIcon
import app.wanas.data.ChatMessage
import app.wanas.data.Conversation
import app.wanas.data.RealtimeWatcher
import app.wanas.data.AttachmentBag
import app.wanas.data.BagContact
import app.wanas.data.BagKind
import app.wanas.data.BagLocation
import app.wanas.data.BagPayload
import app.wanas.data.ContactsResult
import app.wanas.data.PickedMedia
import app.wanas.data.SupabaseClient
import app.wanas.data.TypingSignal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** شاشة محادثة واحدة — قراءة وإرسال على direct_messages، بثيم من الخمسة. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    client: SupabaseClient,
    peerId: String,
    peerName: String,
    onBack: () -> Unit,
) {
    val c = LocalWanasColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var messages by remember(peerId) { mutableStateOf<List<ChatMessage>?>(null) }
    var draft by remember(peerId) { mutableStateOf("") }
    // منتقي الإيموجي — زي RN: بيضيف على المسودة ويقفل
    var emojiOpen by remember(peerId) { mutableStateOf(false) }
    // منتقي GIF — زي RN: بيبعت الرابط كرسالة صورة
    var gifOpen by remember(peerId) { mutableStateOf(false) }
    var sending by remember(peerId) { mutableStateOf(false) }
    var theme by remember { mutableStateOf(ChatThemeStore.load(context)) }
    var themeSheet by remember { mutableStateOf(false) }
    var replyTo by remember(peerId) { mutableStateOf<ChatMessage?>(null) }
    val listState = rememberLazyListState()
    var signed by remember(peerId) { mutableStateOf<Map<String, String>>(emptyMap()) }
    val prefsStore = remember { app.wanas.data.ChatPrefsStore(context.applicationContext) }

    /** «حفظ الصور تلقائيًا»: الصور الواردة بتتحفظ في المعرض مرة واحدة لكل رسالة. */
    suspend fun autoSaveIncoming(list: List<app.wanas.data.ChatMessage>, signedMap: Map<String, String>) {
        val prefOn = prefsStore.autoSaveMedia(peerId)
        if (!prefOn) return
        val targets = app.wanas.data.autoSaveTargets(list, prefsStore.savedMedia(peerId), prefOn)
        if (targets.isEmpty()) return
        val saved = withContext(Dispatchers.IO) {
            targets.mapNotNull { m ->
                val url = m.mediaUrl?.let { u -> signedMap[u] ?: if (u.startsWith("http")) u else null }
                if (url == null) return@mapNotNull null
                val bytes = runCatching { java.net.URL(url).openStream().use { it.readBytes() } }.getOrNull()
                if (bytes == null || bytes.isEmpty()) return@mapNotNull null
                val uri = app.wanas.data.MediaSave.saveImage(context, bytes, "wanas-" + m.id.take(8) + ".png")
                if (uri != null) {
                    prefsStore.markMediaSaved(peerId, m.id)
                    android.util.Log.i("WanasMediaSave", "AUTOSAVE ok=true msg=" + m.id + " bytes=" + bytes.size)
                }
                uri
            }
        }
        android.util.Log.i("WanasMediaSave", "AUTOSAVE_BATCH ok=true saved=" + saved.size + " targets=" + targets.size)
    }

    fun reload() {
        scope.launch {
            val list = withContext(Dispatchers.IO) { client.thread(peerId) }
            messages = list
            val paths = list.mapNotNull { it.mediaUrl }.filter { !it.startsWith("http") }
            if (paths.isNotEmpty()) {
                val got = withContext(Dispatchers.IO) { client.signedMedia(paths) }
                signed = signed + got
                autoSaveIncoming(list, signed)
            } else {
                autoSaveIncoming(list, signed)
            }
        }
    }

    // اختيار صورة من المعرض ورفعها في المحادثة
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        android.util.Log.i("WanasPick", "picked uri=$uri")
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            sending = true
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            val mime = withContext(Dispatchers.IO) { context.contentResolver.getType(uri) } ?: "image/jpeg"
            val ext = when {
                mime.contains("png") -> "png"
                mime.contains("webp") -> "webp"
                mime.contains("gif") -> "gif"
                else -> "jpg"
            }
            android.util.Log.i("WanasPick", "bytes=${bytes?.size} mime=$mime ext=$ext")
            if (bytes != null) {
                val ref = withContext(Dispatchers.IO) { client.uploadDmMedia(bytes, ext, mime) }
                android.util.Log.i("WanasPick", "uploaded ref=$ref")
                if (ref != null) {
                    val ok = withContext(Dispatchers.IO) {
                        client.sendMessage(peerId, "", replyTo?.id, "image", ref)
                    }
                    android.util.Log.i("WanasPick", "insert ok=$ok")
                    if (ok) replyTo = null
                }
            }
            sending = false
            reload()
        }
    }

    // «الحقيبة» (بند ٢١): الشيت بيطلب ملف، إحنا بنفتح المنتقي ونرجّع النتيجة ليه
    var bagOpen by remember { mutableStateOf(false) }
    var bagPending by remember { mutableStateOf<kotlinx.coroutines.CompletableDeferred<PickedMedia?>?>(null) }

    fun pickedFromUri(uri: android.net.Uri?): PickedMedia? {
        if (uri == null) return null
        val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
        val name = uri.lastPathSegment?.substringAfterLast('/') ?: "ملف"
        val size = runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
        }.getOrNull()
        return PickedMedia(uri.toString(), name, mime, size)
    }

    // أذونات الحقيبة: بتتطلب وقت الحاجة بس (ضغطة «موقعي»/«جهة اتصال»)، والرفض بيرجّع رسالة RN
    var permPending by remember { mutableStateOf<kotlinx.coroutines.CompletableDeferred<Boolean>?>(null) }
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val d = permPending
        permPending = null
        d?.complete(granted)
    }
    val askContacts = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val d = permPending
        permPending = null
        d?.complete(granted)
    }
    fun hasPerm(p: String): Boolean = androidx.core.content.ContextCompat.checkSelfPermission(
        context,
        p,
    ) == android.content.pm.PackageManager.PERMISSION_GRANTED

    suspend fun grantOrAsk(p: String, ask: androidx.activity.result.ActivityResultLauncher<String>): Boolean {
        if (hasPerm(p)) return true
        val d = kotlinx.coroutines.CompletableDeferred<Boolean>()
        permPending = d
        ask.launch(p)
        return d.await()
    }

    suspend fun bagLocate(): BagLocation? {
        if (!grantOrAsk(android.Manifest.permission.ACCESS_FINE_LOCATION, askLocation)) return null
        return try {
            val lm = context.getSystemService(android.content.Context.LOCATION_SERVICE) as? android.location.LocationManager
                ?: return null
            val last = lm.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER)
                ?: lm.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER)
                ?: return null
            // الموقع بيتحط في الرسالة بس لما المستخدم يبعتها — مفيش تسجيل ولا ملف
            BagLocation(last.latitude, last.longitude)
        } catch (t: Throwable) {
            null
        }
    }

    suspend fun bagContacts(): ContactsResult {
        if (!grantOrAsk(android.Manifest.permission.READ_CONTACTS, askContacts)) {
            return ContactsResult(denied = true)
        }
        return try {
            val out = mutableListOf<BagContact>()
            context.contentResolver.query(
                android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER,
                ),
                null, null,
                android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC",
            )?.use { c ->
                val nameIdx = c.getColumnIndex(android.provider.ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = c.getColumnIndex(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (c.moveToNext() && out.size < 3000) {
                    val name = if (nameIdx >= 0) c.getString(nameIdx) else null
                    val num = if (numIdx >= 0) c.getString(numIdx) else null
                    if (!name.isNullOrBlank() || !num.isNullOrBlank()) {
                        out.add(BagContact(name ?: "بدون اسم", num))
                    }
                }
            }
            ContactsResult(denied = false, list = out)
        } catch (t: Throwable) {
            ContactsResult(denied = true)
        }
    }

    val bagImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val d = bagPending
        bagPending = null
        d?.complete(pickedFromUri(uri))
    }
    val bagFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val d = bagPending
        bagPending = null
        d?.complete(pickedFromUri(uri))
    }

    var queuedNote by remember { mutableStateOf<String?>(null) }
    suspend fun sendFromBag(p: BagPayload) {
        if (p.kind == BagKind.scheduled) {
            val at = p.scheduledAt?.let {
                runCatching { java.time.Instant.parse(it).toEpochMilli() }.getOrNull()
            } ?: throw IllegalStateException("حدد موعد الإرسال الأول")
            app.wanas.data.ScheduledStore(context.applicationContext).add(peerId, p.body, at)
            queuedNote = app.wanas.data.ScheduledStore.queuedNote(at)
            android.util.Log.i("WanasBag", "BAG_SENT kind=scheduled at=$at note=$queuedNote")
            return
        }
        var url: String? = null
        val m = p.media
        if (m != null) {
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(android.net.Uri.parse(m.uri))?.use { it.readBytes() }
            } ?: throw IllegalStateException("مقدرناش نقرا الملف")
            val ext = m.name.substringAfterLast('.', "bin")
            url = withContext(Dispatchers.IO) { client.uploadDmMedia(bytes, ext, m.mime) }
                ?: throw IllegalStateException("الرفع فشل")
        }
        val body = AttachmentBag.bodyFor(p)
        val type = AttachmentBag.mediaTypeFor(p)
        val ok = withContext(Dispatchers.IO) { client.sendMessage(peerId, body, replyTo?.id, type, url) }
        if (!ok) throw IllegalStateException(client.lastSendError ?: "مقدرناش نبعت الرسالة")
        android.util.Log.i(
            "WanasBag",
            "BAG_SENT kind=${p.kind.key} type=$type media=${url != null} once=${p.onceView} secs=${p.onceSeconds} disappear=${p.disappearAfter}",
        )
        reload()
    }

    // قائمة الضغطة الطويلة: ردّ / تثبيت / تمييز / تحويل
    var actionsFor by remember { mutableStateOf<ChatMessage?>(null) }
    var forwardFor by remember { mutableStateOf<ChatMessage?>(null) }
    var starred by remember { mutableStateOf<Set<String>>(emptySet()) }
    var peerTyping by remember { mutableStateOf(false) }
    var lastTypingAt by remember { mutableStateOf(0L) }
    var sendError by remember { mutableStateOf<String?>(null) }
    // نفس sendGif في RN: الرسالة بتبقى صورة والرابط هو الـmedia_url
    fun sendGif(url: String) {
        if (sending) return
        sending = true
        val replyId = replyTo?.id
        replyTo = null
        scope.launch {
            val ok = withContext(Dispatchers.IO) { client.sendMessage(peerId, "", replyId, "image", url) }
            sendError = if (ok) null else (client.lastSendError ?: "الـGIF مش اتبعت")
            sending = false
            reload()
        }
    }
    var scheduleOpen by remember { mutableStateOf(false) }
    val scheduled = remember { app.wanas.data.ScheduledStore(context.applicationContext) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQ by remember { mutableStateOf("") }

    // رسالة صوتية: تسجيل من الميكروفون ← رفع على dm-media ← صف direct_messages
    val recorder = remember { VoiceRecorder(context) }
    var recording by remember { mutableStateOf(false) }
    var transcripts by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var transcribing by remember { mutableStateOf<String?>(null) }
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        android.util.Log.i("WanasVoice", "mic permission granted=$granted")
        if (granted) {
            if (recorder.start()) recording = true
        }
    }
    fun startRecording() {
        if (recorder.start()) {
            recording = true
        } else {
            askMic.launch(android.Manifest.permission.RECORD_AUDIO)
        }
    }
    fun stopRecordingAndSend() {
        if (!recording) return
        recording = false
        val f = recorder.stop()
        if (f == null) {
            android.util.Log.i("WanasVoice", "nothing sent: recording was empty or too short")
            return
        }
        sending = true
        scope.launch {
            val bytes = withContext(Dispatchers.IO) { f.readBytes() }
            val ref = withContext(Dispatchers.IO) { client.uploadDmMedia(bytes, "m4a", "audio/mp4") }
            android.util.Log.i("WanasVoice", "uploaded ref=$ref bytes=${bytes.size}")
            var ok = false
            if (ref != null) {
                ok = withContext(Dispatchers.IO) { client.sendMessage(peerId, "رسالة صوتية", replyTo?.id, "audio", ref) }
                android.util.Log.i("WanasVoice", "insert ok=$ok")
            }
            if (ok) replyTo = null
            f.delete()
            sending = false
            reload()
        }
    }
    fun transcribe(m: ChatMessage) {
        val path = m.mediaUrl ?: return
        transcribing = m.id
        scope.launch {
            val text = withContext(Dispatchers.IO) { client.transcribe(path) }
            android.util.Log.i("WanasVoice", "transcript=${text?.take(60)}")
            transcribing = null
            if (text != null) transcripts = transcripts + (m.id to text)
        }
    }

    // إشارة «بيكتب…» على نفس قناة التطبيق الحالي (typing-to-<id>)
    val typingSignal = remember(peerId) {
        TypingSignal(
            baseUrl = app.wanas.data.WanasConfig.SUPABASE_URL,
            anonKey = app.wanas.data.WanasConfig.SUPABASE_ANON,
            accessToken = client.accessToken,
        )
    }
    DisposableEffect(peerId) {
        val uid = client.userId
        if (uid != null) {
            typingSignal.start(uid) { from, typing ->
                if (from == peerId) peerTyping = typing
            }
        }
        onDispose { typingSignal.close() }
    }

    val globalPrefs = remember { app.wanas.data.GlobalChatSettings(context.applicationContext) }
    val hideTyping = remember(peerId) { !shouldSendTyping(globalPrefs.hideTyping(), prefsStore.hideTyping(peerId)) }
    val sendReceipts = remember(peerId) { shouldMarkRead(globalPrefs.readReceipts(), prefsStore.readReceipts(peerId)) }

    LaunchedEffect(peerId) {
        reload()
        starred = withContext(Dispatchers.IO) { client.starredIds() }
        // فتح المحادثة = قراءة: بنعلّم رسايل الطرف التاني — إلا لو إشعار القراءة مقفول
        if (sendReceipts) {
            withContext(Dispatchers.IO) { client.markThreadRead(peerId) }
        } else {
            android.util.Log.i("WanasChat", "READ_RECEIPTS_OFF peer=" + peerId)
        }
        reload()
    }

    // محادثة مقفولة: بصمة/رمز الجهاز الأول، وبعدها رمز PIN بتاع ونس — زي `useChatUnlock` في RN
    val lockStore = remember { app.wanas.data.ChatLockStore(context.applicationContext) }
    var unlockedNow by remember(peerId) { mutableStateOf(lockStore.hasAccess(peerId)) }
    if (lockStore.isLocked(peerId) && !unlockedNow) {
        val pin = remember { app.wanas.data.PinStore(context.applicationContext) }
        val gate = remember { app.wanas.data.AndroidBiometricGate(context.applicationContext) }
        var step by remember(peerId) { mutableStateOf<app.wanas.data.ChatUnlock.Step?>(null) }
        var value by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(peerId) {
            val s = app.wanas.data.ChatUnlockFlow.run(gate, pin.hasPin(), peerName)
            android.util.Log.i("WanasChatUnlock", "flow step=${s::class.simpleName} hasPin=${pin.hasPin()}")
            if (s is app.wanas.data.ChatUnlock.Step.Unlocked) {
                lockStore.grantAccess(peerId)
                unlockedNow = true
            } else {
                step = s
            }
        }
        when (val s = step) {
            null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = app.wanas.data.ChatUnlock.BACKDROP_ALPHA))
                    .testTag("chat-unlock-checking"),
                contentAlignment = Alignment.Center,
            ) {
                Text("بنتحقق…", color = Color.White, style = MaterialTheme.typography.bodySmall)
            }

            is app.wanas.data.ChatUnlock.Step.AskPin -> app.wanas.ui.ChatUnlockSheet(
                title = s.title,
                onCancel = { onBack() },
                pinEntry = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = value,
                            onValueChange = { v -> value = v.filter { it.isDigit() }.take(8); err = null },
                            singleLine = true,
                            placeholder = { Text("الرمز", style = MaterialTheme.typography.bodySmall, color = theme.muted) },
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword),
                            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "رمز فتح المحادثة" },
                        )
                        if (err != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "فتح المحادثة",
                            style = MaterialTheme.typography.titleSmall,
                            color = theme.accentText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(theme.accent, RoundedCornerShape(999.dp))
                                .clickable {
                                    android.util.Log.i("WanasChatLock", "unlock tapped digits=${value.length}")
                                    val check = pin.verify(value)
                                    if (check.ok) {
                                        lockStore.grantAccess(peerId)
                                        unlockedNow = true
                                    } else {
                                        err = if (check.waitMs > 0) {
                                            "استنى " + ((check.waitMs + 999) / 1000) + " ثانية وجرّب تاني"
                                        } else {
                                            "الرمز غلط"
                                        }
                                        value = ""
                                    }
                                }
                                .padding(vertical = 12.dp)
                                .semantics { contentDescription = "تأكيد فتح المحادثة" },
                        )
                    }
                },
            )

            is app.wanas.data.ChatUnlock.Step.TellToSetPin -> app.wanas.ui.ChatUnlockAlert(
                title = s.title,
                body = s.body,
                onClose = { onBack() },
            )

            else -> Box(Modifier.fillMaxSize().testTag("chat-unlock-open"))
        }
        return
    }

    // البحث بيشتغل على الرسايل المحمّلة في المحادثة (زي التطبيق الحالي)
    val shown = messages?.let { all ->
        if (searchOpen && searchQ.isNotBlank()) all.filter { it.body.contains(searchQ.trim(), ignoreCase = true) } else all
    }

    // «تلوين» المحادثة — RN بيرسم لون الشاشة بـ`${meta.tint}1F` (شفافية ١٢٪)
    val chatTint = remember(peerId) { app.wanas.data.ChatPrefsStore(context.applicationContext).tint(peerId) }
    val tintBg = tintBackground(chatTint)
    ChatThemeSurface(theme, Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (tintBg != null) Modifier.background(tintBg) else Modifier)
                .semantics { contentDescription = "شاشة محادثة" },
        ) {
            // هيدر المحادثة زي باقي التطبيق (مش متأثر بالثيم): رجوع + الاسم + منتقي الثيم
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.background)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IonIcon(
                    name = "chevron-back",
                    contentDescription = Lang.t("common.back"),
                    tint = c.goldText,
                    size = 26.dp,
                    modifier = Modifier.clickable { onBack() },
                )
                Spacer(Modifier.width(12.dp))
                Text(peerName, style = MaterialTheme.typography.titleMedium, color = c.text)
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { searchOpen = !searchOpen; if (!searchOpen) searchQ = "" }
                        .semantics { contentDescription = "بحث جوه المحادثة" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("\uD83D\uDD0D", fontSize = 16.sp)
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { themeSheet = true }
                        .semantics { contentDescription = "ثيم المحادثة" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("\uD83C\uDFA8", fontSize = 17.sp)
                }
            }
            if (peerTyping) {
                Text(
                    "بيكتب…",
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.accent,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(theme.surface)
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .semantics { contentDescription = "بيكتب" },
                )
            }
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.border))

            // شريط الرسالة المثبتة — أول رسالة مثبتة، وضغطة على «فك التثبيت» بتشيلها
            val pinnedFirst = messages?.firstOrNull { it.pinned }
            if (pinnedFirst != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(theme.surface)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .semantics { contentDescription = "رسالة مثبتة" },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("\uD83D\uDCCC", fontSize = 13.sp)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("رسالة مثبتة", style = MaterialTheme.typography.bodySmall, color = theme.accent, fontSize = 10.sp)
                        Text(
                            pinnedFirst.body.ifBlank { "مرفق" }.take(60),
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.text,
                            fontSize = 11.sp,
                            maxLines = 1,
                        )
                    }
                    Text(
                        "فك التثبيت",
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.muted,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .clickable {
                                scope.launch {
                                    withContext(Dispatchers.IO) { client.setPinned(pinnedFirst.id, false) }
                                    reload()
                                }
                            }
                            .padding(6.dp)
                            .semantics { contentDescription = "فك التثبيت" },
                    )
                }
            }

            if (searchOpen) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(theme.surface).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = searchQ,
                        onValueChange = { searchQ = it },
                        placeholder = { Text("ابحث في الرسايل", style = MaterialTheme.typography.bodySmall, color = theme.muted) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f).semantics { contentDescription = "بحث جوه المحادثة" },
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "إلغاء",
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.accent,
                        modifier = Modifier
                            .clickable { searchOpen = false; searchQ = "" }
                            .padding(6.dp)
                            .semantics { contentDescription = "اقفل البحث" },
                    )
                }
            }

            val list = messages
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // بند ٢٧: خلفية المحادثة حسب الثيم (موجات · نقط · زخرفة · مسطّحة)
                ChatBackdropLayer(theme = theme)
                when {
                    list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("بنجيب الرسايل…", style = MaterialTheme.typography.bodySmall, color = theme.muted)
                    }
                    (shown ?: list).isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "مفيش رسايل في المحادثة دي.",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.muted,
                            textAlign = TextAlign.Center,
                        )
                    }
                    else -> LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        // مساحة تحت آخر رسالة بقدر شريط الكتابة — من غيرها الفقاعة الطويلة
                        // (زي الصورة) بتختفي جزء منها تحت الشريط حتى بعد التمرير لآخر رسالة
                        contentPadding = PaddingValues(bottom = 96.dp),
                    ) {
                        items(shown ?: list, key = { it.id }) { m ->
                            Bubble(
                                m = m,
                                theme = theme,
                                quoted = m.replyTo?.let { rid -> list.firstOrNull { it.id == rid } },
                                signedUrl = m.mediaUrl?.let { u -> signed[u] ?: if (u.startsWith("http")) u else null },
                                onLongPress = { actionsFor = m },
                                starred = starred.contains(m.id),
                                transcript = transcripts[m.id],
                                transcribing = transcribing == m.id,
                                onTranscribe = { transcribe(m) },
                            )
                        }
                    }
                }
            }
            val target = replyTo
            if (target != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(theme.surface2)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (target.mine) "الرد على رسالتك" else "الرد على " + peerName,
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.accent,
                            fontSize = 11.sp,
                        )
                        Text(
                            target.body.take(80),
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.muted,
                            maxLines = 1,
                            fontSize = 11.sp,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "\u2715",
                        color = theme.muted,
                        modifier = Modifier
                            .clickable { replyTo = null }
                            .semantics { contentDescription = "إلغاء الرد" },
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(theme.surface)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (recording) theme.accent else theme.inputBg)
                        .clickable(enabled = !sending) {
                            if (recording) stopRecordingAndSend() else startRecording()
                        }
                        .semantics { contentDescription = if (recording) "إيقاف التسجيل" else "رسالة صوتية" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (recording) "\u23F9" else "\uD83C\uDFA4", fontSize = 16.sp)
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(theme.inputBg)
                        .clickable(enabled = !sending) { gifOpen = true }
                        .semantics { contentDescription = "GIF" }
                        .testTag("chat-gif"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("GIF", fontSize = 11.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = theme.text)
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(theme.inputBg)
                        .clickable(enabled = !sending) { emojiOpen = true }
                        .semantics { contentDescription = "إيموجي" }
                        .testTag("chat-emoji"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("\uD83D\uDE00", fontSize = 15.sp)
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(theme.inputBg)
                        .clickable(enabled = draft.isNotBlank()) { scheduleOpen = true }
                        .semantics { contentDescription = "جدولة الرسالة" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("\u23F0", fontSize = 15.sp)
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(theme.inputBg)
                        .clickable(enabled = !sending) {
                            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .semantics { contentDescription = "إرفاق صورة" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("\uD83D\uDCCE", fontSize = 16.sp)
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(theme.inputBg)
                        .clickable(enabled = !sending) { bagOpen = true }
                        .testTag("bag-open")
                        .semantics { contentDescription = "الحقيبة" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("\uD83C\uDF92", fontSize = 16.sp)
                }
                EmojiPicker(
                    visible = emojiOpen,
                    onClose = { emojiOpen = false },
                    onPick = { e -> draft = draft + e },
                )
                GifPicker(
                    visible = gifOpen,
                    onClose = { gifOpen = false },
                    onPick = { url -> sendGif(url) },
                )
                if (bagOpen) {
                    Dialog(
                        onDismissRequest = { bagOpen = false },
                        properties = DialogProperties(usePlatformDefaultWidth = false),
                    ) {
                        AttachmentBagSheet(
                            visible = true,
                            onClose = { bagOpen = false },
                            onSend = { payload -> sendFromBag(payload) },
                            sending = sending,
                            pickMedia = { k ->
                                val d = kotlinx.coroutines.CompletableDeferred<PickedMedia?>()
                                bagPending = d
                                when (k) {
                                    BagKind.image, BagKind.camera ->
                                        bagImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    BagKind.video -> bagFile.launch(arrayOf("video/*"))
                                    BagKind.audio -> bagFile.launch(arrayOf("audio/*"))
                                    else -> bagFile.launch(arrayOf("*/*"))
                                }
                                d.await()
                            },
                            locate = { bagLocate() },
                            contacts = { bagContacts() },
                            translate = { null },
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { v ->
                        draft = v
                        val now = System.currentTimeMillis()
                        if (v.isNotBlank() && now - lastTypingAt > 2500) {
                            lastTypingAt = now
                            if (!hideTyping) typingSignal.send(peerId, true)
                        }
                    },
                    placeholder = { Text("اكتب رسالة…", style = MaterialTheme.typography.bodySmall, color = theme.muted) },
                    singleLine = true,
                    shape = RoundedCornerShape(theme.radius.dp),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    keyboardOptions = KeyboardOptions.Default,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = theme.inputBg,
                        unfocusedContainerColor = theme.inputBg,
                        focusedTextColor = theme.text,
                        unfocusedTextColor = theme.text,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = theme.accent,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .border(
                            if (theme.outline > 0f) theme.outline.dp else 1.dp,
                            if (theme.outline > 0f) theme.border else theme.muted.copy(alpha = 0.45f),
                            RoundedCornerShape(theme.radius.dp),
                        )
                        .semantics { contentDescription = "خانة الرسالة" },
                )
                if (queuedNote != null) {
                    Text(
                        queuedNote!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.accentText,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .semantics { contentDescription = "تأكيد الجدولة" },
                    )
                }
                if (sendError != null) {
                    Text(
                        sendError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .semantics { contentDescription = "خطأ الإرسال" },
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(theme.accent.copy(alpha = if (draft.isBlank() || sending) 0.45f else 1f))
                        .clickable(enabled = draft.isNotBlank() && !sending) {
                            val text = draft.trim()
                            val replyId = replyTo?.id
                            draft = ""
                            replyTo = null
                            sending = true
                            typingSignal.send(peerId, false)
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { client.sendMessage(peerId, text, replyId) }
                                sendError = if (ok) null else (client.lastSendError ?: "مقدرناش نبعت الرسالة")
                                sending = false
                                reload()
                            }
                        }
                        .semantics { contentDescription = "إرسال" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("\u27A4", style = MaterialTheme.typography.titleMedium, color = theme.accentText)
                }
            }
        }
    }

    // Realtime أولًا: أي تحديث على direct_messages بيوصل فورًا
    val watcher = remember(peerId) {
        RealtimeWatcher(
            baseUrl = app.wanas.data.WanasConfig.SUPABASE_URL,
            anonKey = app.wanas.data.WanasConfig.SUPABASE_ANON,
            accessToken = client.accessToken,
            onUpdate = {
                android.util.Log.i("WanasRealtime", "RELOAD_FROM_REALTIME")
                reload()
            },
        )
    }
    DisposableEffect(peerId) {
        watcher.start()
        onDispose { watcher.stop() }
    }

    // بولنج احتياطي بس: لو الـrealtime مش متصل أو مجابتش أي حدث
    LaunchedEffect(peerId) {
        kotlinx.coroutines.delay(12000)
        while (true) {
            kotlinx.coroutines.delay(10000)
            // بولنج احتياطي بس: بيشتغل لما القناة تقع، مش وهي متصلة
            if (!watcher.connected) {
                val fresh = withContext(Dispatchers.IO) { client.thread(peerId) }
                val current = messages
                val changed = current == null || fresh.size != current.size ||
                    fresh.zip(current).any { (a, b) -> a.delivered != b.delivered || a.read != b.read || a.body != b.body }
                if (changed) {
                    android.util.Log.i("WanasRealtime", "RELOAD_FROM_POLL")
                    messages = fresh
                }
            }
        }
    }

    // المحادثة بتفتح على آخر رسالة، وأي رسالة جديدة بتنزّل ليها.
    // التمرير بيتكرر بعد مهلة لأن فقاعة الصورة ارتفاعها بيكبر بعد ما الصورة تتحمّل،
    // فتمريرة واحدة بتسيب الصورة نصها تحت الشاشة.
    LaunchedEffect(messages?.size, signed.size) {
        val n = messages?.size ?: 0
        if (n > 0) {
            listState.animateScrollToItem(n - 1)
            kotlinx.coroutines.delay(700)
            listState.animateScrollToItem(n - 1)
            kotlinx.coroutines.delay(900)
            listState.animateScrollToItem(n - 1)
        }
    }

    // قائمة الضغطة الطويلة: ردّ · تثبيت/فك · تمييز/شيل · تحويل
    val actionTarget = actionsFor
    if (actionTarget != null) {
        ModalBottomSheet(
            onDismissRequest = { actionsFor = null },
            // RN components/action-sheet.tsx: backgroundColor: colors.surface
            containerColor = LocalWanasColors.current.surface,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(
                    actionTarget.body.ifBlank { "مرفق" }.take(80),
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.muted,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                ChatAction("\u21A9  ردّ", "ردّ") {
                    replyTo = actionTarget
                    actionsFor = null
                }
                ChatAction(if (actionTarget.pinned) "\uD83D\uDCCC  فك التثبيت" else "\uD83D\uDCCC  تثبيت", if (actionTarget.pinned) "فك التثبيت" else "تثبيت") {
                    val on = !actionTarget.pinned
                    actionsFor = null
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { client.setPinned(actionTarget.id, on) }
                        android.util.Log.i("WanasChatActions", "pin=$on ok=$ok id=${actionTarget.id}")
                        reload()
                    }
                }
                val isStarred = starred.contains(actionTarget.id)
                ChatAction(if (isStarred) "\u2605  شيل التمييز" else "\u2606  رسالة مميزة", if (isStarred) "شيل التمييز" else "رسالة مميزة") {
                    val on = !isStarred
                    actionsFor = null
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { client.setStar(actionTarget.id, on) }
                        android.util.Log.i("WanasChatActions", "star=$on ok=$ok id=${actionTarget.id}")
                        starred = withContext(Dispatchers.IO) { client.starredIds() }
                    }
                }
                ChatAction("\u21AA  تحويل", "تحويل") {
                    forwardFor = actionTarget
                    actionsFor = null
                }
            }
        }
    }

    // تحويل: اختيار المحادثة اللي هتستقبل الرسالة (القراءة في الخلفية مش على خيط الواجهة)
    var fwdConvs by remember { mutableStateOf<List<Conversation>>(emptyList()) }
    LaunchedEffect(forwardFor?.id) {
        if (forwardFor != null) fwdConvs = withContext(Dispatchers.IO) { client.conversations() }
    }
    val fwd = forwardFor
    if (fwd != null) {
        val convs = fwdConvs
        ModalBottomSheet(
            onDismissRequest = { forwardFor = null },
            // RN app/chat/[id].tsx forwardSheet: backgroundColor: colors.surface
            containerColor = LocalWanasColors.current.surface,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("تحويل إلى…", style = MaterialTheme.typography.titleSmall, color = theme.text, modifier = Modifier.padding(bottom = 8.dp))
                convs.forEach { c ->
                    ChatAction(c.name.ifBlank { c.peerId }, "تحويل إلى " + c.name) {
                        val target = c.peerId
                        forwardFor = null
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { client.forwardMessage(fwd, target) }
                            android.util.Log.i("WanasChatActions", "forward ok=$ok to=$target id=${fwd.id}")
                        }
                    }
                }
            }
        }
    }

    if (scheduleOpen) {
        // خيارات الموعد من نفس مصدر RN: 1 · 10 · 60 · 1440 بنصوص «بعد 1 د» · «بعد 10 د» · «بعد ساعة» · «بكرة»
        val options = app.wanas.data.AttachmentBag.SCHEDULED_MINUTES.map {
            app.wanas.data.AttachmentBag.scheduledLabel(it) to (it * 60_000L)
        }
        ModalBottomSheet(
            onDismissRequest = { scheduleOpen = false },
            // RN components/schedule-picker.tsx: backgroundColor: colors.background
            containerColor = LocalWanasColors.current.background,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("ابعت الرسالة بعد…", style = MaterialTheme.typography.titleSmall, color = theme.text)
                Text(
                    app.wanas.data.AttachmentBag.SCHEDULED_HINT,
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.muted,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
                )
                options.forEach { (label, delayMs) ->
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val body = draft.trim()
                                if (body.isNotEmpty()) {
                                    val at = System.currentTimeMillis() + delayMs
                                    val item = scheduled.add(peerId, body, at)
                                    queuedNote = app.wanas.data.ScheduledStore.queuedNote(at)
                                    android.util.Log.i(
                                        "WanasScheduled",
                                        "queued ${item.id} in=${delayMs / 1000}s note=$queuedNote",
                                    )
                                    draft = ""
                                }
                                scheduleOpen = false
                            }
                            .padding(vertical = 12.dp)
                            .semantics { contentDescription = label },
                    )
                }
            }
        }
    }

    if (themeSheet) {
        ModalBottomSheet(
            onDismissRequest = { themeSheet = false },
            containerColor = LocalWanasColors.current.background,
        ) {
            ChatThemePicker(current = theme, onPick = {
                theme = it
                ChatThemeStore.save(context, it)
                themeSheet = false
            })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Bubble(
    m: ChatMessage,
    theme: ChatTheme,
    quoted: ChatMessage? = null,
    signedUrl: String? = null,
    onLongPress: () -> Unit = {},
    transcript: String? = null,
    transcribing: Boolean = false,
    onTranscribe: () -> Unit = {},
    starred: Boolean = false,
) {
    val mine = m.mine
    val shape = RoundedCornerShape(theme.radius.dp)
    val bgModifier = if (mine && theme.bubbleOutGradient != null) {
        Modifier.background(Brush.linearGradient(theme.bubbleOutGradient), shape)
    } else {
        Modifier.background(if (mine) theme.bubbleOut else theme.bubbleIn, shape)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.Start else Arrangement.End,
    ) {
        Column(
            modifier = Modifier
                .clip(shape)
                .then(bgModifier)
                .combinedClickable(onClick = {}, onLongClick = onLongPress)
                .semantics { contentDescription = "فقاعة رسالة" }
                .then(
                    if (theme.outline > 0f && !mine)
                        Modifier.border(theme.outline.dp, theme.border, shape)
                    else Modifier
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            if (quoted != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .padding(bottom = 4.dp)
                        .background(
                            (if (mine) theme.bubbleOutText else theme.bubbleInText).copy(alpha = 0.10f),
                            RoundedCornerShape(8.dp),
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        if (quoted.mine) "رسالتك" else "رسالته",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (mine) theme.bubbleOutText else theme.accent,
                        fontSize = 9.sp,
                    )
                    Text(
                        quoted.body.take(70),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (mine) theme.bubbleOutText.copy(alpha = 0.8f) else theme.bubbleInText.copy(alpha = 0.8f),
                        maxLines = 1,
                        fontSize = 10.sp,
                    )
                }
            }
            if (m.mediaType?.startsWith("image") == true && signedUrl != null) {
                AsyncImage(
                    model = signedUrl,
                    contentDescription = "صورة في المحادثة",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .sizeIn(maxWidth = 220.dp, maxHeight = 260.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .padding(bottom = 4.dp),
                )
            }
            if (m.mediaType == "audio") {
                VoiceBubble(
                    url = signedUrl,
                    mine = mine,
                    theme = theme,
                    transcript = transcript,
                    transcribing = transcribing,
                    onPlayed = {},
                    onTranscribe = onTranscribe,
                    onLongPress = onLongPress,
                )
            }
            if (m.body.isNotBlank() && m.mediaType != "audio") {
                Text(
                    m.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (mine) theme.bubbleOutText else theme.bubbleInText,
                )
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (starred) {
                    Text("\u2605", fontSize = 9.sp, color = if (mine) theme.bubbleOutText else theme.accent)
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    m.createdAt.substringAfter('T').take(5),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (mine) theme.bubbleOutText.copy(alpha = 0.65f) else theme.muted,
                    fontSize = 9.sp,
                )
                if (mine) {
                    Spacer(Modifier.width(4.dp))
                    val label = readTickLabel(m.read, m.delivered)
                    val glyph = readTickGlyph(m.read, m.delivered)
                    if (m.read) {
                        // مقروءة = شارة معكوسة (خلفية بلون نص الفقاعة ونص بلون الفقاعة) — تبان في كل الثيمات
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(theme.bubbleOutText)
                                .padding(horizontal = 3.dp, vertical = 1.dp)
                                .semantics { contentDescription = label },
                        ) {
                            Text(glyph, color = theme.bubbleOut, fontSize = 8.sp)
                        }
                    } else {
                        Text(
                            glyph,
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.tickMuted,
                            fontSize = 9.sp,
                            modifier = Modifier.semantics { contentDescription = label },
                        )
                    }
                }
            }
        }
    }
}

/** صف في قائمة إجراءات الرسالة. */
@Composable
private fun ChatAction(label: String, description: String, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp)
            .semantics { contentDescription = description },
    )
}

/** تسمية حالة الرسالة — دالة نقية عشان تتقاس لوحدها (بند ٢٥٤). */
internal fun readTickLabel(read: Boolean, delivered: Boolean): String = when {
    read -> "اتقرأت"
    delivered -> "اتسلمت"
    else -> "اتبعتت"
}

/** علامة الحالة: علامة واحدة = اتبعتت، علامتين = اتسلمت أو اتقرأت (بند ٢٥٤). */
internal fun readTickGlyph(read: Boolean, delivered: Boolean): String =
    if (delivered || read) "\u2713\u2713" else "\u2713"

/**
 * لون خلفية المحادثة من «تلوين» — نفس RN: `${tint}1F` يعني نفس اللون بشفافية ١٢٪.
 * بيرجّع null لو مفيش لون أو الصيغة مش #RRGGBB.
 */
internal fun tintBackground(tint: String?): androidx.compose.ui.graphics.Color? {
    val raw = tint?.trim()?.removePrefix("#") ?: return null
    if (raw.length != 6) return null
    return try {
        val rgb = raw.toLong(16)
        androidx.compose.ui.graphics.Color(
            red = ((rgb shr 16) and 0xFF).toInt(),
            green = ((rgb shr 8) and 0xFF).toInt(),
            blue = (rgb and 0xFF).toInt(),
            alpha = 0x1F,
        )
    } catch (e: NumberFormatException) {
        null
    }
}

/** «إخفاء الكتابة»: أي واحد من الاتنين بيقفل الإشارة — نفس RN (محلي أو عام). */
internal fun shouldSendTyping(globalHide: Boolean, perConversationHide: Boolean): Boolean =
    !(globalHide || perConversationHide)

/** «إشعار القراءة»: تفضيل المحادثة بيغلب العام، ولو مفيش تفضيل نرجع للعام. */
internal fun shouldMarkRead(globalReceipts: Boolean, perConversation: Boolean?): Boolean =
    perConversation ?: globalReceipts
