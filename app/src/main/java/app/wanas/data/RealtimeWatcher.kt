package app.wanas.data

import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicInteger

/**
 * متابعة تغييرات direct_messages من Supabase Realtime (WebSocket) — بديل البولنج.
 * بيفتح قناة على الجدول، وأي تحديث (تسليم/قراءة) بينادي onUpdate.
 */
class RealtimeWatcher(
    private val baseUrl: String,
    private val anonKey: String,
    private val accessToken: String,
    private val onUpdate: () -> Unit,
    /** الجدول اللي بنتابعه — افتراضيًا الرسائل المباشرة. */
    private val table: String = "direct_messages",
    /** نوع الحدث: UPDATE للرسائل، INSERT للإشعارات. */
    private val event: String = "UPDATE",
    /** فلتر اختياري زي recipient_id=eq.<uid> (نفس فلتر RN). */
    private val filter: String? = null,
) {
    private val client = OkHttpClient()
    private val ref = AtomicInteger(1)
    private var socket: WebSocket? = null

    @Volatile
    var connected: Boolean = false
        private set

    @Volatile
    var gotEvent: Boolean = false
        private set

    private val topic = "realtime:public:" + table

    fun start() {
        val wsUrl = baseUrl.replace("https://", "wss://").replace("http://", "ws://") +
            "/realtime/v1/websocket?apikey=" + anonKey + "&vsn=1.0.0"
        val request = Request.Builder().url(wsUrl).build()
        socket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                connected = true
                Log.i(TAG, "REALTIME_OPEN")
                val change = JSONObject()
                    .put("event", event)
                    .put("schema", "public")
                    .put("table", table)
                if (filter != null) change.put("filter", filter)
                val changes = JSONArray().put(change)
                val join = JSONObject()
                    .put("topic", topic)
                    .put("event", "phx_join")
                    .put(
                        "payload",
                        JSONObject()
                            .put("config", JSONObject().put("postgres_changes", changes))
                            // التوكن لازم يتبعت مع الانضمام عشان RLS تسمح ببث الصفوف
                            .put("access_token", accessToken),
                    )
                    .put("ref", ref.getAndIncrement().toString())
                webSocket.send(join.toString())
                val auth = JSONObject()
                    .put("topic", topic)
                    .put("event", "access_token")
                    .put("payload", JSONObject().put("access_token", accessToken))
                    .put("ref", ref.getAndIncrement().toString())
                webSocket.send(auth.toString())
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (text.contains("postgres_changes")) {
                    gotEvent = true
                    Log.i(TAG, "REALTIME_EVENT")
                    onUpdate()
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                connected = false
                Log.i(TAG, "REALTIME_FAIL " + (t.message ?: ""))
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                connected = false
                Log.i(TAG, "REALTIME_CLOSED $code")
            }
        })
    }

    fun stop() {
        socket?.close(1000, null)
        socket = null
        connected = false
    }

    private companion object {
        const val TAG = "WanasRealtime"
    }
}
