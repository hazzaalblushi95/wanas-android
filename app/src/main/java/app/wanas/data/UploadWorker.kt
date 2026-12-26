package app.wanas.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

/**
 * رفع الطابور في الخلفية (بند ٢٨٢) — التطبيق مش مفتوح.
 *
 * الفيديو الكبير بياخد دقايق، والمستخدم مش هيفضل فاتح التطبيق. الـworker بينادي نفس
 * `UploadQueue.drain` المختبر، فالحالة (offset + tus_url) محفوظة على القرص والرفع بيكمّل
 * من مكانه لو العملية اتقتلت. و`ExistingWorkPolicy.KEEP` مع اسم ثابت بتضمن **شغّال واحد**
 * مهما اتنادى من الكومپوزر أو من فتح التطبيق.
 */
class UploadWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    private val channelId = "wanas-upload"

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val pending = UploadQueue.size(ctx)
        Log.i("WanasUpload", "worker start pending=$pending attempt=$runAttemptCount")
        if (pending == 0) return Result.success()

        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            Log.i("WanasUpload", "worker stop: no session")
            return Result.success()
        }

        if (UploadQueue.pendingFiles(ctx) > 0) {
            runCatching { setForeground(foreground("بنرفع اللي في الطابور…", 0)) }
        }
        val done = UploadQueue.drain(ctx, client) { pct ->
            Log.i("WanasUpload", "worker progress=" + pct + "%")
            runCatching {
                setProgressAsync(workDataOf("percent" to pct))
                setForegroundAsync(foreground("بنرفع… " + pct + "%", pct))
            }
        }
        val left = UploadQueue.size(ctx)
        Log.i("WanasUpload", "worker done uploaded=$done left=$left")
        return if (left == 0) {
            Result.success()
        } else {
            // backoff أسّي (٣٠ ثانية × ٢^n) — الشبكة/السيرفر مش جاهزين دلوقتي
            if (runAttemptCount >= 8) Result.failure() else Result.retry()
        }
    }

    private fun foreground(text: String, percent: Int): ForegroundInfo {
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(channelId) == null) {
            nm.createNotificationChannel(
                NotificationChannel(channelId, "رفع الميديا", NotificationManager.IMPORTANCE_LOW),
            )
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(applicationContext, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(applicationContext)
        }
        val n = builder
            .setContentTitle("ونس")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setOngoing(true)
            .setProgress(100, percent.coerceIn(0, 100), percent <= 0)
            .build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(4711, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(4711, n)
        }
    }
}

/** جدولة رفع الطابور — شغّال واحد بس، بشبكة، وbackoff أسّي. */
object UploadScheduler {

    private const val WORK = "wanas-upload-queue"

    fun schedule(ctx: Context) {
        if (UploadQueue.size(ctx) == 0) return
        val req = OneTimeWorkRequestBuilder<UploadWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(WORK)
            .build()
        WorkManager.getInstance(ctx.applicationContext)
            .enqueueUniqueWork(WORK, ExistingWorkPolicy.KEEP, req)
        Log.i("WanasUpload", "worker scheduled pending=${UploadQueue.size(ctx)}")
    }
}
