package app.wanas.ui.pkg_c

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import app.wanas.data.WanasConfig
import io.livekit.android.LiveKit
import io.livekit.android.events.RoomEvent
import io.livekit.android.events.collect
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.room.Room
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * الصوت والفيديو الحقيقي للمجالس واللايف والمكالمات — LiveKit 2.x.
 *
 * التوكن من نفس دالة السيرفر المتحققة: `POST /functions/v1/voice-token`
 * بجسم `{kind: "council"|"live"|"call", id, action?}` وبيرجّع `{token, url, room, identity}`.
 *
 * الـAPI هنا مقصور على اللي محتاجينه فعلًا (اتصال · مايك · كاميرا · مسار فيديو خارجي)
 * عشان السطح اللي ممكن يتكسر يبقى صغير.
 */

internal data class VoiceToken(val url: String, val token: String, val room: String?, val identity: String?)

private val voiceHttp = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .build()
private val voiceJson = "application/json; charset=utf-8".toMediaType()

/**
 * نوع الغرفة في `voice-token` — نفس عقد RN بالحرف:
 * المكالمة الصوتية `call`، والفيديو `vcall`، والسيرفر بيبني اسم الغرفة `wanas-<kind>-<id>`.
 * (كان الفيديو بيتبعت `call` كمان، فالفيديو والصوت بيقعوا في نفس الغرفة ومش بيلاقوا مكالمات RN.)
 */
internal fun callKind(video: Boolean): String = if (video) "vcall" else "call"

/** جسم طلب التوكن — مفصول عشان يتقاس بتست من غير شبكة. */
internal fun voiceTokenBody(kind: String, id: String, action: String? = null, mode: String? = null): JSONObject {
    val body = JSONObject().put("kind", kind).put("id", id)
    if (action != null) body.put("action", action)
    if (mode != null) body.put("mode", mode)
    return body
}

internal fun fetchVoiceToken(
    ctx: Context,
    kind: String,
    id: String,
    action: String? = null,
    mode: String? = null,
): VoiceToken? {
    val access = ctx.getSharedPreferences("wanas.session", Context.MODE_PRIVATE)
        .getString("access_token", null) ?: return null
    val body = voiceTokenBody(kind, id, action, mode)
    val request = Request.Builder()
        .url(WanasConfig.SUPABASE_URL + "/functions/v1/voice-token")
        .addHeader("apikey", WanasConfig.SUPABASE_ANON)
        .addHeader("Authorization", "Bearer $access")
        .addHeader("Content-Type", "application/json")
        .post(body.toString().toRequestBody(voiceJson))
        .build()
    return try {
        voiceHttp.newCall(request).execute().use { r ->
            val text = r.body?.string().orEmpty()
            if (!r.isSuccessful) {
                Log.w("WanasVoice", "voice-token http ${r.code} ${text.take(160)}")
                return null
            }
            val o = JSONObject(text)
            val token = o.optString("token").ifEmpty { o.optString("access_token") }
            val url = o.optString("url").ifEmpty { o.optString("server_url") }
            if (token.isEmpty() || url.isEmpty()) {
                Log.w("WanasVoice", "voice-token missing fields: ${text.take(160)}")
                null
            } else {
                VoiceToken(
                    url = url,
                    token = token,
                    room = o.optString("room").takeIf { it.isNotEmpty() && it != "null" },
                    identity = o.optString("identity").takeIf { it.isNotEmpty() && it != "null" },
                )
            }
        }
    } catch (e: Exception) {
        Log.e("WanasVoice", "voice-token threw ${e.message}")
        null
    }
}

/** حالة غرفة صوت/فيديو واحدة — بتعيش مع الشاشة وبتتقفل معاها. */
internal class VoiceSession(val kind: String, val id: String, val mode: String? = null) {

    var status by mutableStateOf("idle")          // idle · connecting · connected · failed
    var error by mutableStateOf<String?>(null)
    var micOn by mutableStateOf(false)
    var camOn by mutableStateOf(false)
    var remoteVideo by mutableStateOf<VideoTrack?>(null)
    var localVideo by mutableStateOf<VideoTrack?>(null)
    /** اللي بيتكلموا دلوقتي (identity من LiveKit). */
    var speakers by mutableStateOf<Set<String>>(emptySet())

    private var room: Room? = null
    private var job: Job? = null

    fun connect(
        ctx: Context,
        scope: CoroutineScope,
        withCamera: Boolean = false,
        publishMic: Boolean = true,
    ) {
        if (job != null || status == "connected") return
        status = "connecting"
        error = null
        job = scope.launch {
            try {
                val v = withContext(Dispatchers.IO) { fetchVoiceToken(ctx, kind, id, mode = mode) }
                if (v == null) {
                    status = "failed"
                    error = StringsC.t("voice.noToken")
                    job = null
                    return@launch
                }
                val r = LiveKit.create(ctx.applicationContext)
                room = r
                launch {
                    r.events.collect { event ->
                        when (event) {
                            is RoomEvent.TrackSubscribed -> {
                                val t = event.track
                                if (t is VideoTrack) remoteVideo = t
                            }
                            is RoomEvent.TrackUnsubscribed -> remoteVideo = null
                            is RoomEvent.ActiveSpeakersChanged ->
                                speakers = event.speakers.mapNotNull { it.identity?.value }.toSet()
                            is RoomEvent.Disconnected -> {
                                status = "idle"
                                micOn = false
                                camOn = false
                                remoteVideo = null
                                localVideo = null
                                speakers = emptySet()
                            }
                            else -> {}
                        }
                    }
                }
                r.connect(v.url, v.token)
                status = "connected"
                // المشاهد في اللايف مابينشرش مايك — بس المضيف/المتحدث.
                if (publishMic) {
                    r.localParticipant.setMicrophoneEnabled(true)
                    micOn = true
                }
                if (withCamera) {
                    r.localParticipant.setCameraEnabled(true)
                    camOn = true
                    localVideo = r.localParticipant.getTrackPublication(Track.Source.CAMERA)?.track as? LocalVideoTrack
                }
                Log.i("WanasVoice", "connected kind=$kind id=$id room=${v.room} identity=${v.identity}")
            } catch (e: Exception) {
                Log.e("WanasVoice", "connect ${e.message}")
                status = "failed"
                error = e.message ?: StringsC.t("voice.failed")
                job = null
            }
        }
    }

    fun setMic(on: Boolean, scope: CoroutineScope) {
        scope.launch {
            try {
                room?.localParticipant?.setMicrophoneEnabled(on)
                micOn = on
            } catch (e: Exception) {
                Log.e("WanasVoice", "mic ${e.message}")
            }
        }
    }

    fun setCamera(on: Boolean, scope: CoroutineScope) {
        scope.launch {
            try {
                room?.localParticipant?.setCameraEnabled(on)
                camOn = on
                localVideo = if (on) {
                    room?.localParticipant?.getTrackPublication(Track.Source.CAMERA)?.track as? LocalVideoTrack
                } else {
                    null
                }
            } catch (e: Exception) {
                Log.e("WanasVoice", "camera ${e.message}")
            }
        }
    }

    fun disconnect() {
        job?.cancel()
        job = null
        try {
            room?.disconnect()
        } catch (e: Exception) {
            Log.e("WanasVoice", "disconnect ${e.message}")
        }
        room = null
        status = "idle"
        micOn = false
        camOn = false
        remoteVideo = null
        localVideo = null
        speakers = emptySet()
    }
}

@Composable
internal fun rememberVoiceSession(kind: String, id: String, mode: String? = null): VoiceSession =
    remember(kind, id, mode) { VoiceSession(kind, id, mode) }

/**
 * طلب أذونات المايك/الكاميرا وقت التشغيل. بترجّع دالة بتناديها قبل الاتصال،
 * وبتنادي `onResult(true)` لو الإذن موجود أصلًا.
 */
@Composable
internal fun rememberMediaPermission(camera: Boolean, onResult: (Boolean) -> Unit): () -> Unit {
    val ctx = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        onResult(grants.values.all { it })
    }
    return {
        val needed = ArrayList<String>()
        needed.add(Manifest.permission.RECORD_AUDIO)
        if (camera) needed.add(Manifest.permission.CAMERA)
        val missing = needed.filter {
            ContextCompat.checkSelfPermission(ctx, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) onResult(true) else launcher.launch(missing.toTypedArray())
    }
}

/** مسار فيديو (كاميرا الطرف التاني أو كاميرتي) جوه Compose. */
@Composable
internal fun VoiceVideo(track: VideoTrack, modifier: Modifier = Modifier) {
    key(track) {
        AndroidView(
            modifier = modifier,
            factory = { context ->
                TextureViewRenderer(context).also { renderer ->
                    try {
                        track.addRenderer(renderer)
                    } catch (e: Exception) {
                        Log.e("WanasVoice", "addRenderer ${e.message}")
                    }
                }
            },
        )
    }
}
