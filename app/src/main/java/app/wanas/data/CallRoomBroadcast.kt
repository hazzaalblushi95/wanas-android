package app.wanas.data

import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicInteger

/**
 * بند ٢٤: إعلان التسجيل في غرفة المكالمة — نفس `rn/components/call-host.tsx`:
 * قناة بث اسمها `wanas-call-room-<room>`، والحدث اسمه `recording`، والحمولة `{on}`.
 *
 * الإعلان حقيقي في الغرفة: الطرفين بيشوفوه. مفيش تسجيل خفي، والبث مش بيتخزن —
 * مفيش أثر بيفضل بعد ما القناة تقفل.
 */
class CallRoomBroadcast(
    private val baseUrl: String,
    private val anonKey: String,
    private val accessToken: String,
) {
    private val client = OkHttpClient()
    private val ref = AtomicInteger(1)
    private var socket: WebSocket? = null
    private var topic: String? = null

    @Volatile
    private var joined = false

    @Volatile
    var isOpen: Boolean = false
        private set

    @Volatile
    var peerRecording: Boolean = false
        private set

    private var onPeer: ((Boolean) -> Unit)? = null

    fun start(room: String, listener: (Boolean) -> Unit) {
        onPeer = listener
        val t = topicFor(room)
        topic = t
        val wsUrl = baseUrl.replace("https://", "wss://").replace("http://", "ws://") +
            "/realtime/v1/websocket?apikey=" + anonKey + "&vsn=1.0.0" +
            (if (accessToken.isNotEmpty()) "&access_token=" + accessToken else "")
        val request = Request.Builder().url(wsUrl).build()
        socket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                isOpen = true
                Log.i(TAG, "ROOM_OPEN topic=$t")
                join(webSocket, t)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (!text.contains("\"event\":\"broadcast\"")) return
                val on = parseRecording(text) ?: return
                peerRecording = on
                Log.i(TAG, "ROOM_IN recording=$on")
                onPeer?.invoke(on)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                isOpen = false
                joined = false
                Log.e(TAG, "ROOM_FAIL " + t.message)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                isOpen = false
                joined = false
                Log.i(TAG, "ROOM_CLOSED code=$code")
            }
        })
    }

    /** بيناديها زر «سجّل» — بترجّع true لو الإعلان اتبعت فعلًا. */
    fun sendRecording(on: Boolean): Boolean {
        val ws = socket ?: return false
        val t = topic ?: return false
        val body = JSONObject()
            .put("topic", t)
            .put("event", "broadcast")
            .put(
                "payload",
                JSONObject()
                    .put("type", "broadcast")
                    .put("event", "recording")
                    .put("payload", JSONObject().put("on", on)),
            )
            .put("ref", ref.getAndIncrement().toString())
        val ok = ws.send(body.toString())
        Log.i(TAG, "ROOM_SEND recording=$on sent=$ok")
        return ok
    }

    fun close() {
        try {
            socket?.close(1000, "bye")
        } catch (_: Exception) {
        }
        socket = null
        topic = null
        joined = false
        isOpen = false
        peerRecording = false
    }

    private fun topicFor(room: String) = "realtime:wanas-call-room-$room"

    private fun join(ws: WebSocket, t: String) {
        if (joined) return
        joined = true
        val payload = JSONObject().put(
            "config",
            JSONObject().put("broadcast", JSONObject().put("self", false).put("ack", false)),
        )
        val join = JSONObject()
            .put("topic", t)
            .put("event", "phx_join")
            .put("payload", payload)
            .put("ref", ref.getAndIncrement().toString())
        ws.send(join.toString())
    }

    companion object {
        const val TAG = "WanasCallRoom"

        /** الحمولة جوه غلاف phoenix: `{payload:{payload:{on}}}` — نفس عقد `lib/calls.ts`. */
        fun parseRecording(text: String): Boolean? = try {
            val inner = JSONObject(text).optJSONObject("payload")?.optJSONObject("payload") ?: return null
            if (!inner.has("on")) null else inner.optBoolean("on")
        } catch (e: Exception) {
            Log.e(TAG, "ROOM_PARSE " + e.message)
            null
        }
    }
}
