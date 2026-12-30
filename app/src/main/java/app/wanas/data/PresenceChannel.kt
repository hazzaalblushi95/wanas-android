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
 * حضور «النشطون» — نفس قناة التطبيق الحالي (app/(tabs)/messages.tsx):
 * قناة اسمها wanas-messages-presence بـpresence key = user id، وكل واحد بيعمل
 * track بـ{userId, online, hideFrom, at} إلا لو «إخفاء حالة النشاط» العام مفعّل.
 *
 * اللي حد أخفى نشاطه عنه (hideFrom فيه الـid بتاعي) بيتشال من «متصل» عنده — نفس شرط RN.
 */
class PresenceChannel(
    private val baseUrl: String,
    private val anonKey: String,
    private val accessToken: String,
) {
    private val client = OkHttpClient()
    private val ref = AtomicInteger(1)
    private var socket: WebSocket? = null
    private var joined = false
    private var myUid: String? = null
    private var onOnline: ((Set<String>) -> Unit)? = null

    /** presence_state كامل، وpresence_diff بيعدّله — زي ما RN بيقرا channel.presenceState(). */
    private val state = JSONObject()

    @Volatile
    private var open = false

    fun start(uid: String, track: Boolean, hideFrom: List<String>, listener: (Set<String>) -> Unit) {
        myUid = uid
        onOnline = listener
        val wsUrl = baseUrl.replace("https://", "wss://").replace("http://", "ws://") +
            "/realtime/v1/websocket?apikey=" + anonKey + "&vsn=1.0.0"
        socket = client.newWebSocket(Request.Builder().url(wsUrl).build(), object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                open = true
                Log.i(TAG, "PRESENCE_OPEN uid=$uid track=$track hide_from=${hideFrom.size}")
                join(webSocket, uid)
                if (track) track(webSocket, uid, hideFrom)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val root = JSONObject(text)
                    when (root.optString("event")) {
                        "presence_state" -> {
                            val payload = root.optJSONObject("payload") ?: return
                            state.keys().forEach { state.remove(it) }
                            payload.keys().forEach { state.put(it, payload.opt(it)) }
                            publish()
                        }
                        "presence_diff" -> {
                            val payload = root.optJSONObject("payload") ?: return
                            payload.optJSONObject("joins")?.let { j ->
                                j.keys().forEach { state.put(it, j.opt(it)) }
                            }
                            payload.optJSONObject("leaves")?.let { l ->
                                l.keys().forEach { state.remove(it) }
                            }
                            publish()
                        }
                        "phx_reply" -> Log.i(TAG, "PRESENCE_REPLY " + text.take(160))
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "PRESENCE_PARSE " + e.message)
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                open = false
                Log.e(TAG, "PRESENCE_FAILED " + t.message)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                open = false
            }
        })
    }

    private fun publish() {
        val me = myUid ?: return
        val ids = onlineFrom(state, me)
        Log.i(TAG, "PRESENCE_SYNC online=" + ids.size + " ids=" + ids.joinToString(","))
        onOnline?.invoke(ids)
    }

    private fun join(ws: WebSocket, uid: String) {
        if (joined) return
        joined = true
        val payload = JSONObject().put("config", JSONObject().put("presence", JSONObject().put("key", uid)))
        ws.send(
            JSONObject()
                .put("topic", TOPIC)
                .put("event", "phx_join")
                .put("payload", payload)
                .put("ref", ref.getAndIncrement().toString())
                .toString(),
        )
    }

    private fun track(ws: WebSocket, uid: String, hideFrom: List<String>) {
        val meta = JSONObject()
            .put("userId", uid)
            .put("online", true)
            .put("hideFrom", org.json.JSONArray(hideFrom))
            .put("at", System.currentTimeMillis().toString())
        ws.send(
            JSONObject()
                .put("topic", TOPIC)
                .put("event", "presence")
                .put(
                    "payload",
                    JSONObject()
                        .put("type", "presence")
                        .put("event", "track")
                        .put("payload", meta),
                )
                .put("ref", ref.getAndIncrement().toString())
                .toString(),
        )
        Log.i(TAG, "PRESENCE_TRACK uid=$uid hide_from=${hideFrom.size}")
    }

    fun close() {
        try {
            socket?.close(1000, "bye")
        } catch (_: Exception) {
        }
        socket = null
        open = false
        joined = false
    }

    companion object {
        const val TAG = "WanasPresence"
        const val TOPIC = "realtime:wanas-messages-presence"

        /**
         * نفس شرط RN بالحرف:
         * Object.keys(state).filter(k => !(state[k] ?? []).every(m => (m.hideFrom ?? []).includes(me)))
         */
        fun onlineFrom(state: JSONObject, me: String): Set<String> {
            val out = linkedSetOf<String>()
            state.keys().forEach { key ->
                val metas = state.optJSONArray(key)
                var everyHides = true
                if (metas != null && metas.length() > 0) {
                    for (i in 0 until metas.length()) {
                        val m = metas.optJSONObject(i) ?: continue
                        val hide = m.optJSONArray("hideFrom") ?: continue
                        var hidesMe = false
                        for (j in 0 until hide.length()) if (hide.optString(j) == me) hidesMe = true
                        if (!hidesMe) {
                            everyHides = false
                            break
                        }
                    }
                }
                if (!everyHides) out.add(key)
            }
            return out
        }
    }
}

/** حقن نسخة تسجيلية في التست — نفس فكرة Haptics: من غير سيرفر ولا سوكيت. */
object PresenceFeed {
    @Volatile
    var injected: ((uid: String, onOnline: (Set<String>) -> Unit) -> Unit)? = null
}
