package app.wanas.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OutOfQuotaPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * رفع الطابور في الخلفية (بند ٢٨٢) — التطبيق مش مفتوح.
 *
 * الفيديو الكبير بياخد دقايق، والمستخدم مش هيفضل فاتح التطبيق. الـworker بينادي نفس
 * `UploadQueue.drain` المختبر، فالحالة (offset + tus_url) محفوظة على القرص والرفع بيكمّل
 * من مكانه لو العملية اتقتلت. و`ExistingWorkPolicy.KEEP` مع اسم ثابت بتضمن **شغّال واحد**
 * مهما اتنادى من الكومپوزر أو من فتح التطبيق.
 *
 * التقدّم بيظهر في إشعار عادي (NotificationManager) مش foreground service: خدمة
 * foreground من الشغل الخلفي على أندرويد ١٤ ممكن ترفض أو تعلّق، والإشعار بيعمل نفس الغرض.
 */
class UploadWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    private val channelId = "wanas-upload"
    private val notifId = 4711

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

        if (UploadQueue.pendingFiles(ctx) > 0) notify(ctx, "بنرفع اللي في الطابور…", 0)
        val done = UploadQueue.drain(ctx, client) { pct ->
            Log.i("WanasUpload", "worker progress=" + pct + "%")
            notify(ctx, "بنرفع… " + pct + "%", pct)
        }
        val left = UploadQueue.size(ctx)
        Log.i("WanasUpload", "worker done uploaded=$done left=$left")
        if (left == 0) {
            runCatching { notificationManager(ctx).cancel(notifId) }
            return Result.success()
        }
        notify(ctx, "الرفع لسه شغال — هيكمّل لوحده", 0)
        // backoff أسّي (٣٠ ثانية × ٢^n) — الشبكة/السيرفر مش جاهزين دلوقتي
        return if (runAttemptCount >= 8) Result.failure() else Result.retry()
    }

    private fun notificationManager(ctx: Context) =
        ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun notify(ctx: Context, text: String, percent: Int) {
        runCatching {
            val nm = notificationManager(ctx)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(channelId) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(channelId, "رفع الميديا", NotificationManager.IMPORTANCE_LOW),
                )
            }
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(ctx, channelId)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(ctx)
            }
            val n = builder
                .setContentTitle("ونس")
                .setContentText(text)
                .setSmallIcon(android.R.drawable.stat_sys_upload)
                .setOngoing(percent in 1..99)
                .setOnlyAlertOnce(true)
                .setProgress(100, percent.coerceIn(0, 100), percent <= 0)
                .build()
            nm.notify(notifId, n)
        }
    }
}

/** جدولة رفع الطابور — شغّال واحد بس، بشبكة، وbackoff أسّي. */
object UploadScheduler {

    private const val WORK = "wanas-upload-queue"

    fun schedule(ctx: Context) {
        if (UploadQueue.size(ctx) == 0) return
        val req = OneTimeWorkRequestBuilder<UploadWorker>()
            // expedited: الشغل العادي في الخلفية على أندرويد ١٤ بيتأجل بالساعات حسب
            // bucket التطبيق (اتأكدنا: ١٠ دقايق والتطبيق في الخلفية = مفيش رفع أصلًا).
            // الـexpedited بيشغّله على طول وWorkManager بيدير الإشعار بنفسه.
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(WORK)
            .build()
        WorkManager.getInstance(ctx.applicationContext)
            .enqueueUniqueWork(WORK, ExistingWorkPolicy.KEEP, req)
        Log.i("WanasUpload", "worker scheduled pending=${UploadQueue.size(ctx)}")
    }
}
