package app.wanas.data

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment

/**
 * تنزيل ميديا المنشور — **الأصل زي ما هو، من غير أي ضغط أو إعادة ترميز**.
 *
 * `VideoActions.downloadUrl` هي اللي بتحدد الرابط (وبترفض أي نسخة مضغوطة)،
 * وده الكلاس بيسلّمه لـDownloadManager بتاع النظام.
 */
object MediaDownloader {

    /** بيرجّع رقم الطلب، أو -1 لو الرابط مش أصل/مش موجود. */
    fun enqueue(context: Context, originalUrl: String?, renditions: VideoRenditions?, postId: String, mediaType: String? = "video"): Long {
        val url = VideoActions.downloadUrl(originalUrl, renditions) ?: return -1L
        val name = VideoActions.fileName(postId, mediaType)
        return try {
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle(name)
                .setDescription("ونس — الملف الأصلي")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
                .setAllowedOverMetered(true)
            val dm = context.applicationContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val id = dm.enqueue(request)
            android.util.Log.i("WanasDownload", "DOWNLOAD_ENQUEUED ok=true id=" + id + " name=" + name + " original=true")
            id
        } catch (t: Throwable) {
            android.util.Log.i("WanasDownload", "DOWNLOAD_ENQUEUED ok=false reason=" + t.message)
            -1L
        }
    }
}
