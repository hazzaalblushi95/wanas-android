package app.wanas.ui.pkg_c

import android.content.Context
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.ui.icons.IonIcon
import app.wanas.data.ActiveCall
import app.wanas.data.CallAudio
import app.wanas.data.CallRoom
import app.wanas.data.CallHost
import app.wanas.data.Profile
import app.wanas.data.SupabaseClient
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.LtrText
import app.wanas.ui.arDigits
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * المكالمات — `/call/[id]` (فيديو) و `/voice-call` (صوت) و `/call-settings`.
 *
 * الصوت/الفيديو من LiveKit بنفس دالة التوكن: `kind: "call"`، و`id` = اسم الغرفة،
 * و`mode` = `audio`/`video`. اسم الغرفة نفسه عقد RN: معرّف الطرفين مرتبين أبجورديًا
 * ومفصولين بـ`-` (`lib/calls.ts:4`) — عشان الطرفين يقعوا في نفس الغرفة.
 */

private const val CALL_PREFS = "wanas_calls"

private fun callPrefs(ctx: Context) = ctx.getSharedPreferences(CALL_PREFS, Context.MODE_PRIVATE)

/** نفس عقد RN بالحرف: معرّف الغرفة = معرّف الطرفين مرتبين أبجورديًا ومفصولين بـ`-`. */
internal fun callRoomId(me: String?, peerId: String): String {
    val a = me.orEmpty()
    if (a.isEmpty()) return peerId
    return listOf(a, peerId).sorted().joinToString("-")
}

@Composable
fun CallIdContent(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    CallStarter(client = client, onBack = onBack, peerId = arg, video = true)
}

@Composable
fun VoiceCallContent(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    CallStarter(client = client, onBack = onBack, peerId = arg, video = false)
}

/**
 * بند ٢٤: المسار بيفتح المكالمة في المضيف العالمي ويرجع — الغرفة بتفضل متركّبة فوق التطبيق
 * بعد ما تخرج من الشاشة، وبتتصغّر لنافذة عائمة بدل ما المكالمة تتقطع.
 */
@Composable
private fun CallStarter(client: SupabaseClient, onBack: () -> Unit, peerId: String?, video: Boolean) {
    LaunchedEffect(peerId) {
        if (peerId == null) {
            onBack()
            return@LaunchedEffect
        }
        val p = withContext(Dispatchers.IO) { client.profileById(peerId) }
        val me = client.myUserId()
        CallHost.start(
            ActiveCall(
                room = callRoomId(me, peerId),
                name = p?.displayName ?: p?.username ?: "",
                video = video,
                peer = peerId,
                self = me,
            ),
        )
        onBack()
    }
}

/** جسم غرفة المكالمة — بيرسمه المضيف العالمي (كامل أو مصغّر)، ومش مربوط بمسار. */
@Composable
internal fun CallRoomBody(
    client: SupabaseClient,
    peerId: String?,
    video: Boolean,
    onEnd: () -> Unit,
    onMinimize: () -> Unit = {},
    minimized: Boolean = false,
) {
    val c = LocalWanasColors.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { callPrefs(ctx) }

    var speakerOn by remember { mutableStateOf(CallRoom.speakerDefault(video)) }
    var peer by remember { mutableStateOf<Profile?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var avatarUrl by remember { mutableStateOf<String?>(null) }
    var seconds by remember { mutableStateOf(0) }
    var note by remember { mutableStateOf<String?>(null) }

    val withCamera = video && prefs.getBoolean("video_on", true)
    val me = remember { client.myUserId() }
    val voice = rememberVoiceSession(
        kind = app.wanas.ui.pkg_c.callKind(video),
        id = peerId?.let { callRoomId(me, it) } ?: "",
        mode = if (video) "video" else "audio",
    )
    val askPermission = rememberMediaPermission(camera = withCamera) { granted ->
        if (granted && peerId != null) {
            voice.connect(ctx.applicationContext, scope, withCamera = withCamera)
            if (prefs.getBoolean("muted_start", false)) voice.setMic(false, scope)
        } else {
            note = StringsC.t("voice.permission")
        }
    }

    LaunchedEffect(peerId) {
        if (peerId == null) {
            loaded = true
            return@LaunchedEffect
        }
        val p = withContext(Dispatchers.IO) { client.profileById(peerId) }
        peer = p
        val path = p?.avatarUrl
        avatarUrl = when {
            path.isNullOrBlank() -> null
            path.startsWith("http") -> path
            else -> withContext(Dispatchers.IO) { client.signedMedia(listOf(path))[path] }
        }
        loaded = true
        askPermission()
    }

    LaunchedEffect(voice.status) {
        while (voice.status == "connected") {
            delay(1000L)
            seconds += 1
        }
    }

    fun hangUp() {
        voice.disconnect()
        CallAudio.reset(ctx)
        onEnd()
    }

    Box(
        Modifier.fillMaxSize().background(c.background)
            .testTag("call-room")
            .semantics { contentDescription = if (video) "شاشة مكالمة فيديو" else "شاشة مكالمة صوت" },
    ) {
        // بند ٢٦: ترويسة الغرفة — العنوان، زر السماعة (صوت بس)، وزر الإقفال
        if (!minimized) {
            CallRoomHeader(
                video = video,
                speakerOn = speakerOn,
                onToggleSpeaker = {
                    val next = CallRoom.toggleSpeaker(speakerOn)
                    speakerOn = next
                    CallAudio.setSpeaker(ctx.applicationContext, next)
                },
                onClose = { hangUp() },
            )
        }
        // زر «تصغير» (بند ٢٤): المكالمة تفضل شغالة في نافذة عائمة فوق التطبيق
        if (!minimized) {
            Text(
                text = CallHost.MINIMIZE,
                style = MaterialTheme.typography.bodySmall,
                color = c.text,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(c.surface2)
                    .clickable { onMinimize() }
                    .padding(horizontal = 14.dp, vertical = 9.dp)
                    .testTag("call-minimize-room")
                    .semantics { contentDescription = CallHost.A11Y_MINIMIZE },
            )
        }
        // فيديو الطرف التاني في النص، وكاميرتي في مربع صغير
        val remote = voice.remoteVideo
        val local = voice.localVideo
        if (video && remote != null) {
            VoiceVideo(remote, Modifier.fillMaxSize())
        }
        Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(40.dp))
            if (!(video && remote != null)) {
                Box(
                    modifier = Modifier.size(120.dp).clip(CircleShape).background(c.surface2),
                    contentAlignment = Alignment.Center,
                ) {
                    if (avatarUrl != null) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(
                            (peer?.displayName ?: peer?.username ?: "؟").trim().firstOrNull()?.toString() ?: "؟",
                            style = MaterialTheme.typography.displaySmall,
                            color = c.goldText,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    peer?.displayName ?: peer?.username ?: if (loaded) StringsC.t("call.peerUnknown") else "…",
                    style = MaterialTheme.typography.titleMedium,
                    color = c.text,
                )
                peer?.username?.let { LtrText("@" + it, style = MaterialTheme.typography.bodySmall, color = c.muted) }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                when (voice.status) {
                    "connecting" -> StringsC.t("call.connecting")
                    "connected" -> arDigits(formatSeconds(seconds))
                    "failed" -> voice.error ?: StringsC.t("call.failed")
                    else -> StringsC.t("call.idle")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (voice.status == "failed") c.red else c.muted,
                modifier = Modifier.semantics { contentDescription = "حالة المكالمة" },
            )

            Spacer(Modifier.weight(1f))

            if (video && local != null) {
                Box(
                    modifier = Modifier
                        .width(110.dp)
                        .aspectRatio(3f / 4f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surface2),
                ) {
                    VoiceVideo(local, Modifier.fillMaxSize())
                }
                Spacer(Modifier.height(12.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundAction(
                    icon = if (voice.micOn) "mic" else "mic-off-outline",
                    label = if (voice.micOn) StringsC.t("call.mute") else StringsC.t("call.unmute"),
                    on = !voice.micOn,
                    enabled = voice.status == "connected",
                    desc = if (voice.micOn) "اكتم المايك" else "شغّل المايك",
                ) { voice.setMic(!voice.micOn, scope) }

                if (video) {
                    RoundAction(
                        icon = if (voice.camOn) "videocam" else "videocam-off-outline",
                        label = if (voice.camOn) StringsC.t("call.camOff") else StringsC.t("call.camOn"),
                        on = !voice.camOn,
                        enabled = voice.status == "connected",
                        desc = if (voice.camOn) "اقفل الكاميرا" else "شغّل الكاميرا",
                    ) { voice.setCamera(!voice.camOn, scope) }
                }

                RoundAction(
                    icon = "call",
                    label = StringsC.t("call.end"),
                    on = false,
                    danger = true,
                    enabled = true,
                    desc = "اقفل المكالمة",
                ) { hangUp() }
            }
            note?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

/**
 * ترويسة غرفة المكالمة (بند ٢٦): «مكالمة فيديو · داخل ونس» أو «غرفة الصوت · داخل ونس»،
 * وزر السماعة في المكالمة الصوتية بس، وزر إقفال — زي `rn/components/call-room.tsx`.
 */
@Composable
internal fun CallRoomHeader(
    video: Boolean,
    speakerOn: Boolean,
    onToggleSpeaker: () -> Unit,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("call-room-header"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = CallRoom.title(video),
            color = Color.White,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f).testTag("call-room-title"),
        )
        if (CallRoom.showsSpeakerButton(video)) {
            Text(
                text = if (speakerOn) "🔊" else "🔈",
                fontSize = 18.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onToggleSpeaker() }
                    .padding(6.dp)
                    .testTag("call-room-speaker")
                    .semantics { contentDescription = CallRoom.A11Y_SPEAKER },
            )
        }
        Text(
            text = "✕",
            color = Color.White,
            fontSize = 16.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable { onClose() }
                .padding(6.dp)
                .testTag("call-room-close")
                .semantics { contentDescription = CallRoom.A11Y_CLOSE },
        )
    }
}

@Composable
private fun RoundAction(
    icon: String,
    label: String,
    on: Boolean,
    danger: Boolean = false,
    enabled: Boolean,
    desc: String,
    onClick: () -> Unit,
) {
    val c = LocalWanasColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(if (danger) c.red else if (on) c.gold else c.surface2)
                .clickable(enabled = enabled) { onClick() }
                .semantics { contentDescription = desc },
            contentAlignment = Alignment.Center,
        ) {
            IonIcon(
                name = icon,
                contentDescription = desc,
                tint = if (danger || on) c.background else c.text,
                // زي RN بالظبط: إنهاء المكالمة أيقونة call ملفوفة ١٣٥° (call-host.tsx / incoming-call.tsx)
                rotation = if (icon == "call") 135f else 0f,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = c.muted)
    }
}

private fun formatSeconds(total: Int): String {
    val m = total / 60
    val s = total % 60
    return String.format("%02d:%02d", m, s)
}

/** `/call-settings` — إعدادات المكالمة اللي شاشات المكالمة بتقراها فعلًا. */
@Composable
fun CallSettingsContent(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val ctx = LocalContext.current
    val c = LocalWanasColors.current
    val prefs = remember { callPrefs(ctx) }
    var videoOn by remember { mutableStateOf(prefs.getBoolean("video_on", true)) }
    var mutedStart by remember { mutableStateOf(prefs.getBoolean("muted_start", false)) }
    var blockNonFriends by remember { mutableStateOf(prefs.getBoolean("block_non_friends", false)) }
    var quietRing by remember { mutableStateOf(prefs.getBoolean("quiet_ring", false)) }

    Column(Modifier.fillMaxSize().background(c.background).semantics { contentDescription = "شاشة إعدادات المكالمات" }) {
        CBackHeader(StringsC.t("call.settingsTitle"), StringsC.t("call.settingsHint"), onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface2, RoundedCornerShape(18.dp))
                    .clickable {
                        videoOn = !videoOn
                        prefs.edit().putBoolean("video_on", videoOn).apply()
                    }
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .semantics { contentDescription = "ابدأ مكالمة الفيديو بالكاميرا" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(StringsC.t("call.settingsVideo"), style = MaterialTheme.typography.bodyMedium, color = c.text)
                    Text(StringsC.t("call.settingsVideoHint"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
                Text(if (videoOn) "✓" else "—", style = MaterialTheme.typography.titleSmall, color = if (videoOn) c.goldText else c.muted)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface2, RoundedCornerShape(18.dp))
                    .clickable {
                        mutedStart = !mutedStart
                        prefs.edit().putBoolean("muted_start", mutedStart).apply()
                    }
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .semantics { contentDescription = "ابدأ المكالمة والمايك مقفول" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(StringsC.t("call.settingsMuted"), style = MaterialTheme.typography.bodyMedium, color = c.text)
                    Text(StringsC.t("call.settingsMutedHint"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
                Text(if (mutedStart) "✓" else "—", style = MaterialTheme.typography.titleSmall, color = if (mutedStart) c.goldText else c.muted)
            }
            // «رنين هادئ» — نص RN بالحرف (app/call-settings.tsx)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface2, RoundedCornerShape(18.dp))
                    .clickable {
                        quietRing = !quietRing
                        prefs.edit().putBoolean("quiet_ring", quietRing).apply()
                        android.util.Log.i(
                            "WanasCallSettings",
                            "CALL_QUIET_PREF ok=true quiet_ring=" + quietRing,
                        )
                    }
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .semantics { contentDescription = "رنين هادئ" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("رنين هادئ", style = MaterialTheme.typography.bodyMedium, color = c.text)
                    Text("اهتزاز فقط من غير صوت نغمة.", style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
                Text(if (quietRing) "✓" else "—", style = MaterialTheme.typography.titleSmall, color = if (quietRing) c.goldText else c.muted)
            }
            // بند ٢٤٨: منع المكالمات من غير الأصدقاء — نفس إعداد RN
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface2, RoundedCornerShape(18.dp))
                    .clickable {
                        blockNonFriends = !blockNonFriends
                        prefs.edit().putBoolean("block_non_friends", blockNonFriends).apply()
                        android.util.Log.i(
                            "WanasCallSettings",
                            "CALL_BLOCK_PREF ok=true block_non_friends=" + blockNonFriends,
                        )
                    }
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .semantics { contentDescription = "منع المكالمات من غير الأصدقاء" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("منع المكالمات من غير الأصدقاء", style = MaterialTheme.typography.bodyMedium, color = c.text)
                    Text("اللي مش صاحبك مش هيقدر يرن عليك", style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
                Text(if (blockNonFriends) "✓" else "—", style = MaterialTheme.typography.titleSmall, color = if (blockNonFriends) c.goldText else c.muted)
            }
        }
    }
}
