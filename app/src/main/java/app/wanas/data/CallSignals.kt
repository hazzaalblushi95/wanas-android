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
 * إشارات المكالمات — نفس بروتوكول التطبيق الحالي (lib/calls.ts):
 * قناة بث لكل مستخدم اسمها `wanas-calls-<id>`، والحدث اسمه `call`،
 * والحمولة `{type, from, name, mode}`.
 *
 * الأنواع: ring · accepted · rejected · cancelled · ended.
 * البث مش بيتخزن في الداتابيز — مفيش أثر بيفضل بعد ما القناة تقفل.
 */
class CallSignals(
    private val baseUrl: String,
    private val anonKey: String,
    private val accessToken: String,
) {
    private val client = OkHttpClient()
    private val ref = AtomicInteger(1)
    private var socket: WebSocket? = null
    private val joined = mutableSetOf<String>()
    private var myUid: String? = null
    private var onSignal: ((CallSignal) -> Unit)? = null
    /** إشارة مستنية القناة تفتح (إشعار «المكالمة خلصت» بيتفتح له قناة لمرة واحدة). */
    private var pending: Pair<String, CallSignal>? = null

    @Volatile
    private var open = false

    /** الاختبار بيستنى الاتصال يفتح قبل ما يبعت — البث محتاج join الأول. */
    val isOpen: Boolean get() = open

    fun start(uid: String, listener: (CallSignal) -> Unit) {
        myUid = uid
        onSignal = listener
        val wsUrl = baseUrl.replace("https://", "wss://").replace("http://", "ws://") +
            "/realtime/v1/websocket?apikey=" + anonKey + "&vsn=1.0.0" +
            (if (accessToken.isNotEmpty()) "&access_token=" + accessToken else "")
        val request = Request.Builder().url(wsUrl).build()
        socket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                open = true
                Log.i(TAG, "CALLS_OPEN uid=$uid")
                join(webSocket, topicFor(uid))
                flushPending()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (text.contains("\"event\":\"broadcast\"")) {
                    val signal = parseEnvelope(text) ?: return
                    if (signal.from.isNotEmpty() && signal.from != myUid) {
                        Log.i(
                            TAG,
                            "CALLS_IN type=" + signal.type + " from=" + signal.from +
                                " mode=" + signal.mode,
                        )
                        onSignal?.invoke(signal)
                    }
                } else if (text.contains("phx_reply")) {
                    Log.i(TAG, "CALLS_JOINED " + text.take(160))
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                open = false
                Log.e(TAG, "CALLS_FAILED " + t.message)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                open = false
            }
        })
    }

    /** إشارة لطرف تاني: بنشترك في قناته الأول وبعدين نبعت. */
    fun send(to: String, signal: CallSignal) {
        val ws = socket
        val me = myUid
        if (ws == null || me == null || !open) {
            Log.e(TAG, "CALLS_SEND_NO_SOCKET to=$to type=" + signal.type)
            return
        }
        val topic = topicFor(to)
        join(ws, topic)
        val body = JSONObject()
            .put("topic", topic)
            .put("event", "broadcast")
            .put(
                "payload",
                JSONObject()
                    .put("type", "broadcast")
                    .put("event", "call")
                    .put("payload", signal.toJson()),
            )
            .put("ref", ref.getAndIncrement().toString())
        val ok = ws.send(body.toString())
        Log.i(TAG, "CALLS_SEND to=$to type=" + signal.type + " sent=" + ok)
    }

    /**
     * إرسال إشارة من غير مستمع شغال: بتفتح القناة، بتبعت أول ما تفتح، وبعدها بتقفلها.
     * مستخدمة في إنهاء المكالمة — الطرف التاني لازم يعرف فورًا إنها خلصت.
     */
    fun sendOnStart(uid: String, to: String, signal: CallSignal) {
        pending = to to signal
        if (open) {
            flushPending()
            return
        }
        if (socket == null) {
            start(uid) {}
        } else {
            Log.i(TAG, "CALLS_PENDING type=" + signal.type)
        }
    }

    private fun flushPending() {
        val p = pending ?: return
        pending = null
        send(p.first, p.second)
        Thread {
            try {
                Thread.sleep(1500L)
            } catch (_: InterruptedException) {
            }
            close()
        }.start()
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

    private fun topicFor(id: String) = "realtime:wanas-calls-$id"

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

    private companion object {
        const val TAG = "WanasCalls"

        /** الحمولة جوه غلاف phoenix: {event:broadcast, payload:{payload:{...}}} */
        fun parseEnvelope(text: String): CallSignal? = try {
            val payload = JSONObject(text).optJSONObject("payload")
                ?.optJSONObject("payload") ?: return null
            CallSignal.parse(payload.toString())
        } catch (e: Exception) {
            Log.e(TAG, "CALLS_PARSE " + e.message)
            null
        }
    }
}

/** إشارة واحدة على القناة — نفس شكل `CallSignal` في lib/calls.ts. */
data class CallSignal(
    val type: String,
    val from: String,
    val name: String = "",
    val mode: String = "audio",
    val message: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("type", type)
        .put("from", from)
        .put("name", name)
        .put("mode", mode)
        .put("message", message)

    companion object {
        val KINDS = listOf("ring", "accepted", "rejected", "cancelled", "ended")

        /** بيرجّع null لأي نوع مش معروف — مش بنخترع سلوك لحاجة مش مفهومة. */
        fun parse(json: String): CallSignal? = try {
            val o = JSONObject(json)
            val type = o.optString("type")
            val from = o.optString("from")
            if (type !in KINDS || from.isEmpty()) {
                null
            } else {
                CallSignal(
                    type = type,
                    from = from,
                    name = o.optString("name"),
                    mode = o.optString("mode").ifEmpty { "audio" },
                    message = o.optBoolean("message"),
                )
            }
        } catch (e: Exception) {
            null
        }

        /**
         * قرار الاستقبال — نفس شروط RN بالظبط:
         * مفيش رنّة من نفسي لنفسي · «منع غير الأصدقاء» بيرفض · وفيه مكالمة شغالة بيرفض.
         */
        fun decideRing(
            me: String,
            from: String,
            blockNonFriends: Boolean,
            isFriend: Boolean,
            busy: Boolean,
        ): String = when {
            from == me -> "self"
            blockNonFriends && !isFriend -> "blocked"
            busy -> "busy"
            else -> "ring"
        }
    }
}
