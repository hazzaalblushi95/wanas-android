package app.wanas.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * طابور الرفع (بند ٢٨٢): أي بوست مش قادر يطلع للنت بيتحفظ على الجهاز،
 * وبيفضل مستني لحد ما النت يرجع — وبعدها بيطلع لوحده من غير ما المستخدم يعيد الكتابة.
 *
 * التخزين ملف JSON في مجلد التطبيق (بيفضل بعد قفل التطبيق)، والمحاولة بتتكرر
 * كل ما النت يرجع أو التطبيق يفتح.
 */
object UploadQueue {

    private const val TAG = "WanasUpload"
    private const val FILE_NAME = "upload_queue.json"
    private val lock = Any()

    private fun file(ctx: Context): File = File(ctx.applicationContext.filesDir, FILE_NAME)

    private fun read(ctx: Context): MutableList<JSONObject> {
        val out = mutableListOf<JSONObject>()
        val f = file(ctx)
        if (!f.exists()) return out
        return try {
            val arr = JSONArray(f.readText())
            for (i in 0 until arr.length()) out.add(arr.getJSONObject(i))
            out
        } catch (t: Throwable) {
            Log.w(TAG, "read failed ${t.javaClass.simpleName}: ${t.message}")
            out
        }
    }

    private fun write(ctx: Context, items: List<JSONObject>) {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        try {
            file(ctx).writeText(arr.toString())
        } catch (t: Throwable) {
            Log.w(TAG, "write failed ${t.javaClass.simpleName}: ${t.message}")
        }
    }

    fun size(ctx: Context): Int = synchronized(lock) { read(ctx).size }

    /** بيحط البوست في الطابور ويرجّع رقمه. */
    fun enqueue(ctx: Context, body: String, sharedPostId: String?): String = synchronized(lock) {
        val items = read(ctx)
        val id = "up-" + System.currentTimeMillis()
        items.add(
            JSONObject()
                .put("id", id)
                .put("body", body)
                .put("shared_post_id", sharedPostId)
                .put("created_at", System.currentTimeMillis())
                .put("attempts", 0),
        )
        write(ctx, items)
        Log.i(TAG, "queued id=$id pending=${items.size}")
        id
    }

    fun isOnline(ctx: Context): Boolean = try {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork
        val caps = net?.let { cm.getNetworkCapabilities(it) }
        caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (t: Throwable) {
        true
    }

    /**
     * بيحاول يرفع كل اللي في الطابور. بيرجّع عدد اللي طلع فعلًا.
     * اللي بيفشل بيفضل في الطابور وبيزود عدد المحاولات.
     */
    fun drain(ctx: Context, client: SupabaseClient): Int = synchronized(lock) {
        if (!isOnline(ctx)) {
            Log.i(TAG, "drain skipped offline pending=${read(ctx).size}")
            return 0
        }
        val items = read(ctx)
        if (items.isEmpty()) return 0
        val left = mutableListOf<JSONObject>()
        var done = 0
        items.forEach { item ->
            val body = item.optString("body")
            val shared = if (item.isNull("shared_post_id")) null else item.optString("shared_post_id")
            val ok = client.createPost(body, shared)
            if (ok) {
                done++
                Log.i(TAG, "drained id=${item.optString("id")} ok=true")
            } else {
                item.put("attempts", item.optInt("attempts") + 1)
                left.add(item)
                Log.w(TAG, "drained id=${item.optString("id")} ok=false attempts=${item.optInt("attempts")}")
            }
        }
        write(ctx, left)
        Log.i(TAG, "drain done uploaded=$done pending=${left.size}")
        done
    }
}
