package app.wanas.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * استقبال إشعارات FCM والتطبيق مقفول — بند ٢٥٦.
 *
 * السيرفر (`push-drain`) هو اللي بيبعت، والصف في `push_tokens` هو اللي بيربط الجهاز
 * بالحساب. الخدمة دي بتستقبل، وبتوري الإشعار في قناة، وبتسجّل ماركر للتشخيص.
 */
class WanasMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        Log.i(TAG, "PUSH_NEW_TOKEN ok=true prefix=" + token.take(12))
        val client = SupabaseClient(applicationContext)
        if (client.hasSession) PushSetup.register(client, applicationContext, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: message.data["title"] ?: "ونس"
        val body = message.notification?.body ?: message.data["body"] ?: ""
        Log.i(TAG, "PUSH_RECEIVED ok=true title=" + title.take(40) + " has_data=" + message.data.isNotEmpty())
        show(title, body)
    }

    private fun show(title: String, body: String) {
        val mgr = getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            mgr.createNotificationChannel(
                NotificationChannel(CHANNEL, "إشعارات ونس", NotificationManager.IMPORTANCE_DEFAULT),
            )
        }
        val n = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()
        try {
            mgr.notify(System.currentTimeMillis().toInt(), n)
        } catch (e: Exception) {
            Log.e(TAG, "PUSH_NOTIFY_FAILED " + e.message)
        }
    }

    private companion object {
        const val TAG = "WanasPush"
        const val CHANNEL = "wanas_push"
    }
}
