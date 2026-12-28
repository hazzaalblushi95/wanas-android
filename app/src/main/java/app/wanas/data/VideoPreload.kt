package app.wanas.data

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/**
 * preload — البلاير بتاع الفيديو اللي بعده بيتجهّز قبل ما توصل له الصفحة.
 *
 * اللي بيتقاس: بلاير حقيقي اتعمله `setMediaItem` + `prepare()` **قبل** العرض،
 * وحالته مش IDLE. يعني الفيديو التالي جاهز فعلاً، مش بس الرابط محفوظ.
 */
object VideoPreload {

    private const val TAG = "WanasVideoPreload"
    private const val MAX = 2

    private val pool = LinkedHashMap<String, ExoPlayer>()

    fun prepare(context: Context, url: String?) {
        if (url.isNullOrBlank()) return
        if (pool.containsKey(url)) return
        while (pool.size >= MAX) {
            val first = pool.keys.firstOrNull() ?: break
            pool.remove(first)?.release()
        }
        val player = ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(url)))
            prepare()
        }
        pool[url] = player
        Log.i(TAG, "VIDEO_PRELOAD ok=true url=" + url.takeLast(48) + " state=" + player.playbackState + " pool=" + pool.size)
    }

    /** البلاير المجهّز لو موجود — وإلا null (فيتعمل عادي). */
    fun take(url: String?): ExoPlayer? {
        if (url.isNullOrBlank()) return null
        val player = pool.remove(url) ?: return null
        Log.i(TAG, "VIDEO_PRELOAD_HIT ok=true url=" + url.takeLast(48) + " state=" + player.playbackState)
        return player
    }

    fun size(): Int = pool.size

    fun release() {
        for (p in pool.values) p.release()
        pool.clear()
    }
}
