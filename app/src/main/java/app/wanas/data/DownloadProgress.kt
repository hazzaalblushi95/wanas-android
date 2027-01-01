package app.wanas.data

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** حالة تنزيل واحدة — نفس شكل العنصر في `lib/download-progress` بتاع RN. */
data class DownloadItem(
    val id: Long,
    val label: String,
    val received: Long = 0L,
    val total: Long = 0L,
    /** running · done · failed · canceled */
    val status: String = "running",
    val uri: String? = null,
) {
    val pct: Int? get() = if (total > 0) ((received * 100) / total).coerceIn(0, 100).toInt() else null
}

/**
 * متابعة التنزيلات الحقيقية — بنسأل DownloadManager عن الحجم المستلم/الكلي كل ٤٠٠ مللي
 * لحد ما التنزيل يخلص، والشريط بيترسم من الحالة دي (زي useDownloads في RN).
 */
object DownloadProgress {

    private val state = mutableStateOf<List<DownloadItem>>(emptyList())
    val items: List<DownloadItem> get() = state.value

    /** حقن للاختبار — لما يتحدد، الشريط بيرسم من غير DownloadManager. */
    @Volatile
    var override: ((List<DownloadItem>) -> Unit)? = null

    private val jobs = mutableMapOf<Long, Job>()
    private val scope = CoroutineScope(Dispatchers.IO + Job())

    fun setForTest(list: List<DownloadItem>) {
        state.value = list
    }

    fun track(context: Context, id: Long, label: String) {
        if (id <= 0) return
        val app = context.applicationContext
        state.value = state.value + DownloadItem(id = id, label = label)
        jobs[id]?.cancel()
        jobs[id] = scope.launch {
            val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return@launch
            var last = 0L
            while (true) {
                val q = DownloadManager.Query().setFilterById(id)
                var done = false
                runCatching {
                    dm.query(q).use { c ->
                        if (!c.moveToFirst()) return@use
                        val recv = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                        val total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                        val st = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        last = recv
                        val status = when (st) {
                            DownloadManager.STATUS_SUCCESSFUL -> "done"
                            DownloadManager.STATUS_FAILED -> "failed"
                            else -> "running"
                        }
                        done = status != "running"
                        state.value = state.value.map {
                            if (it.id == id) it.copy(received = recv, total = total, status = status) else it
                        }
                        if (status == "done") {
                            android.util.Log.i("WanasDownload", "DOWNLOAD_DONE id=$id bytes=$recv")
                        }
                    }
                }
                if (done) break
                delay(400)
            }
            jobs.remove(id)
        }
    }

    fun cancel(context: Context, id: Long) {
        val app = context.applicationContext
        runCatching {
            val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            dm?.remove(id)
        }
        jobs[id]?.cancel()
        jobs.remove(id)
        state.value = state.value.map { if (it.id == id) it.copy(status = "canceled") else it }
        android.util.Log.i("WanasDownload", "DOWNLOAD_CANCELED id=$id")
    }

    fun dismiss(id: Long) {
        jobs[id]?.cancel()
        jobs.remove(id)
        state.value = state.value.filterNot { it.id == id }
    }

    /** فتح الملف بعد ما نزل — بيفتح عارض النظام. */
    fun open(context: Context, id: Long) {
        val item = state.value.firstOrNull { it.id == id } ?: return
        val name = item.label
        runCatching {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return
            val uri = dm.getUriForDownloadedFile(id) ?: return
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "video/*")
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            android.util.Log.i("WanasDownload", "DOWNLOAD_OPEN ok=true id=$id name=$name")
        }.onFailure {
            android.util.Log.i("WanasDownload", "DOWNLOAD_OPEN ok=false id=$id reason=${it.message}")
        }
        dismiss(id)
    }
}
