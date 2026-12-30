package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.wanas.data.CallSignal
import app.wanas.data.CallSignals
import app.wanas.data.SupabaseClient
import app.wanas.data.WanasConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * شاشة المكالمة الواردة — نفس `components/incoming-call.tsx` في التطبيق الحالي:
 * «رنّة واردة» / «وش لوش وارد»، الاسم، «بيرن عليك في ونس…»،
 * «رد برسالة: «مش فاضي دلوقتي»»، وزرار رفض ورد. والمكالمة الفايتة بعد ٣٠ ثانية.
 */
@Composable
fun IncomingCallScreen(
    name: String,
    mode: String,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onRejectWithMessage: () -> Unit,
    autoDismissMs: Long = 30_000L,
    onTimeout: () -> Unit = {},
) {
    val video = mode == "video"
    LaunchedEffect(name, mode, autoDismissMs) {
        if (autoDismissMs > 0) {
            delay(autoDismissMs)
            onTimeout()
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF0000000))
            .semantics { contentDescription = "شاشة مكالمة واردة" },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            Text(
                if (video) "وش لوش وارد" else "رنّة واردة",
                style = MaterialTheme.typography.labelLarge,
                color = LocalWanasColors.current.goldText,
                modifier = Modifier.semantics { contentDescription = "نوع المكالمة الواردة" },
            )
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF2A2A2A)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    name.take(1).ifEmpty { "؟" },
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                name,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "بيرن عليك في ونس…",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.65f),
            )
            Spacer(Modifier.height(18.dp))
            Text(
                "رد برسالة: «مش فاضي دلوقتي»",
                style = MaterialTheme.typography.bodySmall,
                color = LocalWanasColors.current.goldText,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onRejectWithMessage() }
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .semantics { contentDescription = "رد برسالة" },
            )
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(60.dp)) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFE5484D))
                        .clickable { onReject() }
                        .semantics { contentDescription = "رفض" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("✕", fontSize = 28.sp, color = Color.White)
                }
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF5BC98A))
                        .clickable { onAccept() }
                        .semantics { contentDescription = "رد" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (video) "🎥" else "📞", fontSize = 26.sp, color = Color.White)
                }
            }
        }
    }
}

/**
 * مستمع المكالمات الواردة على مستوى التطبيق — زي `IncomingCallListener` في RN:
 * بيسمع قناة `wanas-calls-<uid>`، وبيفتح الشاشة فوق أي شاشة تانية،
 * وبيرد/يرفض/يبعت «مش فاضي دلوقتي» على نفس القناة.
 */
@Composable
fun IncomingCallHost(client: SupabaseClient) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var incoming by remember { mutableStateOf<CallSignal?>(null) }
    val signals = remember { CallSignals(WanasConfig.SUPABASE_URL, WanasConfig.SUPABASE_ANON, client.accessToken) }
    val callPrefs = remember { context.getSharedPreferences("wanas_calls", android.content.Context.MODE_PRIVATE) }
    val chatPrefs = remember { app.wanas.data.ChatPrefsStore(context.applicationContext) }

    DisposableEffect(Unit) {
        val uid = client.userId
        val handler = Handler(Looper.getMainLooper())
        if (uid != null) {
            val prefs = context.getSharedPreferences("wanas_calls", android.content.Context.MODE_PRIVATE)
            val blockNonFriends = prefs.getBoolean("block_non_friends", false)
            signals.start(uid) { s ->
                handler.post {
                    when (s.type) {
                        "ring" -> {
                            if (incoming != null) {
                                Log.i("WanasIncomingCall", "CALL_RING busy from=" + s.from)
                                signals.send(s.from, CallSignal("rejected", uid))
                                return@post
                            }
                            if (!blockNonFriends) {
                                Log.i(
                                    "WanasIncomingCall",
                                    "CALL_RING from=" + s.from + " mode=" + s.mode + " decision=ring",
                                )
                                incoming = s
                                return@post
                            }
                            // محجوب غير الأصدقاء: الفحص الحقيقي على السيرفر قبل ما نقرر
                            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                val friend = client.isFriend(s.from)
                                handler.post {
                                    val decision = CallSignal.decideRing(uid, s.from, true, friend, false)
                                    Log.i(
                                        "WanasIncomingCall",
                                        "CALL_BLOCK ok=true from=" + s.from + " friend=" + friend +
                                            " decision=" + decision,
                                    )
                                    if (decision == "ring") incoming = s
                                    else signals.send(s.from, CallSignal("rejected", uid))
                                }
                            }
                        }
                        "cancelled", "ended" -> if (incoming?.from == s.from) incoming = null
                        "accepted" -> Unit
                        "rejected" -> Unit
                    }
                }
            }
        }
        onDispose { signals.close() }
    }

    // النغمة والاهتزاز بيشتغلوا مع ظهور الشاشة وبيقفوا أول ما تتحل (رد/رفض/فايتة)
    val ringPlayer = remember { androidx.compose.runtime.mutableStateOf<android.media.MediaPlayer?>(null) }
    LaunchedEffect(incoming) {
        val cur = incoming
        if (cur != null) {
            // «رنين هادئ» = اهتزاز من غير صوت، ونغمة المحادثة لو متسجّلة — نفس ترتيب RN
            val plan = app.wanas.data.CallRing.plan(
                quiet = callPrefs.getBoolean("quiet_ring", false),
                ringtoneKey = chatPrefs.ringtone(cur.from),
            )
            ringPlayer.value = plan.sound?.let { app.wanas.data.CallRing.play(context, it) }
            android.util.Log.i(
                "WanasIncomingCall",
                "CALL_RING_PLAN quiet=" + callPrefs.getBoolean("quiet_ring", false) +
                    " sound=" + (plan.sound != null) + " vibrate=" + plan.vibrate +
                    " ringtone=" + (chatPrefs.ringtone(cur.from) ?: "default"),
            )
            if (plan.vibrate) app.wanas.data.CallRing.vibrate(context)
        } else {
            app.wanas.data.CallRing.stop(ringPlayer.value)
            ringPlayer.value = null
            app.wanas.data.CallRing.stopVibrate(context)
        }
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            app.wanas.data.CallRing.stop(ringPlayer.value)
            app.wanas.data.CallRing.stopVibrate(context)
        }
    }

    val ring = incoming ?: return
    val me = client.userId ?: ""
    IncomingCallScreen(
        name = ring.name.ifEmpty { "ونس" },
        mode = ring.mode,
        onAccept = {
            Log.i("WanasIncomingCall", "CALL_ACCEPT from=" + ring.from + " mode=" + ring.mode)
            signals.send(ring.from, CallSignal("accepted", me, mode = ring.mode))
            incoming = null
            Nav.to(if (ring.mode == "video") "/call/" + ring.from else "/voice-call/" + ring.from)
        },
        onReject = {
            Log.i("WanasIncomingCall", "CALL_REJECT from=" + ring.from)
            signals.send(ring.from, CallSignal("rejected", me))
            incoming = null
        },
        onRejectWithMessage = {
            Log.i("WanasIncomingCall", "CALL_REJECT_MESSAGE from=" + ring.from)
            signals.send(ring.from, CallSignal("rejected", me, message = true))
            incoming = null
            scope.launch(Dispatchers.IO) {
                withContext(Dispatchers.IO) { client.sendMessage(ring.from, "مش فاضي دلوقتي، هكلمك بعدين") }
            }
        },
        onTimeout = {
            Log.i("WanasIncomingCall", "CALL_MISSED from=" + ring.from)
            incoming = null
        },
    )
}
