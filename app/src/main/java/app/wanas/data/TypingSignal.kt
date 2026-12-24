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
 * مؤشر «بيكتب…» — نفس بروتوكول التطبيق الحالي:
 * قناة بث لكل مستخدم اسمها typing-to-<id>، والحدث اسمه typing والحمولة {from, typing}.
 * (lib/typing-signal.ts في التطبيق الحالي.)
 *
 * البث مش بيتخزن في الداتابيز، فمفيش أثر بيفضل بعد ما القناة تقفل — وده المطلوب.
 */
class TypingSignal(
    private val baseUrl: String,
    private val anonKey: String,
    private val accessToken: String,
) {
    private val client = OkHttpClient()
    private val ref = AtomicInteger(1)
    private var socket: WebSocket? = null
    private val joined = mutableSetOf<String>()
    private var myUid: String? = null
    private var onTyping: ((String, Boolean) -> Unit)? = null

    @Volatile
    private var open = false

    fun start(uid: String, listener: (from: String, typing: Boolean) -> Unit) {
        myUid = uid
        onTyping = listener
        val wsUrl = baseUrl.replace("https://", "wss://").replace("http://", "ws://") +
            "/realtime/v1/websocket?apikey=" + anonKey + "&vsn=1.0.0"
        val request = Request.Builder().url(wsUrl).build()
        socket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                open = true
                Log.i(TAG, "TYPING_OPEN uid=$uid")
                join(webSocket, topicFor(uid))
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (text.contains("\"event\":\"broadcast\"")) {
                    try {
                        val root = JSONObject(text)
                        val payload = root.optJSONObject("payload")?.optJSONObject("payload") ?: return
                        val from = payload.optString("from")
                        val typing = payload.optBoolean("typing")
                        if (from.isNotEmpty() && from != myUid) {
                            Log.i(TAG, "TYPING_IN from=$from typing=$typing")
                            onTyping?.invoke(from, typing)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "TYPING_PARSE ${e.message}")
                    }
                } else if (text.contains("phx_reply")) {
                    Log.i(TAG, "TYPING_JOINED $text".take(200))
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                open = false
                Log.e(TAG, "TYPING_FAILED ${t.message}")
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                open = false
            }
        })
    }

    private fun topicFor(id: String) = "realtime:typing-to-$id"

    private fun join(ws: WebSocket, topic: String) {
        if (joined.contains(topic)) return
        joined.add(topic)
        val payload = JSONObject().put(
            "config",
            JSONObject().put("broadcast", JSONObject().put("self", false).put("ack", false)),
        )
        val join = JSONObject()
            .put("topic", topic)
            .put("event", "phx_join")
            .put("payload", payload)
            .put("ref", ref.getAndIncrement().toString())
        ws.send(join.toString())
    }

    /** بينبّه إن اللي بيكتب دلوقتي هو أنا، في المحادثة اللي معاها. */
    fun send(peerId: String, typing: Boolean) {
        val ws = socket ?: run {
            Log.e(TAG, "TYPING_SEND_NO_SOCKET peer=$peerId")
            return
        }
        val me = myUid ?: return
        if (!open) {
            Log.e(TAG, "TYPING_SEND_NOT_OPEN peer=$peerId")
            return
        }
        val topic = topicFor(peerId)
        join(ws, topic)
        val body = JSONObject()
            .put("topic", topic)
            .put("event", "broadcast")
            .put(
                "payload",
                JSONObject()
                    .put("type", "broadcast")
                    .put("event", "typing")
                    .put("payload", JSONObject().put("from", me).put("typing", typing)),
            )
            .put("ref", ref.getAndIncrement().toString())
        val ok = ws.send(body.toString())
        Log.i(TAG, "TYPING_SEND peer=$peerId typing=$typing sent=$ok")
    }

    fun close() {
        try {
            socket?.close(1000, "bye")
        } catch (_: Exception) {
        }
        socket = null
        open = false
        joined.clear()
    }

    private companion object {
        const val TAG = "WanasTyping"
    }
}
