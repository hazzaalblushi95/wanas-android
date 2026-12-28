package app.wanas.data

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/**
 * إشعارات الخلفية (FCM) — بند ٢٥٦.
 *
 * التطبيق الحالي (RN) بيسجّل توكن الجهاز في جدول `push_tokens` بصيغة `fcm:<token>`،
 * والسيرفر (`push-drain`) هو اللي بيبعت. الكوتلن بيعمل نفس الحاجة بنفس المشروع
 * الموجود أصلًا في الريبو (`google-services.json` · project wanas-push-2026) —
 * مش مشروع جديد ومش مزوّد جديد.
 */
object PushSetup {

    private const val TAG = "WanasPush"

    // نفس القيم اللي في google-services.json بتاع التطبيق الحالي
    const val PROJECT_ID = "wanas-push-2026"
    const val SENDER_ID = "1057019818636"
    const val API_KEY = "AIzaSyA54B6-AIDyltYsCcsLVTnl2ieaC3kQTv8"
    const val APP_ID = "1:1057019818636:android:ea8c2f7f1665ba1386c1a9"

    private val http = OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS).build()

    /** Firebase بيتعمل يدوي بالقيم دي — من غير google-services plugin، عشان الحزمة مختلفة. */
    fun ensureApp(context: Context): Boolean = try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setProjectId(PROJECT_ID)
                .setApplicationId(APP_ID)
                .setApiKey(API_KEY)
                .setGcmSenderId(SENDER_ID)
                .build()
            FirebaseApp.initializeApp(context, options)
        }
        FirebaseApp.getApps(context).isNotEmpty()
    } catch (e: Exception) {
        Log.e(TAG, "PUSH_FIREBASE_INIT_FAILED " + e.message)
        false
    }

    suspend fun token(context: Context): String? {
        if (!ensureApp(context)) return null
        return suspendCancellableCoroutine { cont ->
            FirebaseMessaging.getInstance().token
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val t = task.result
                        Log.i(TAG, "PUSH_FCM_TOKEN ok=" + (!t.isNullOrEmpty()) + " prefix=" + t?.take(12))
                        cont.resume(t)
                    } else {
                        Log.e(TAG, "PUSH_FCM_TOKEN_FAILED " + task.exception?.message)
                        cont.resume(null)
                    }
                }
        }
    }

    /** نفس شكل الصف اللي RN بيكتبه في push_tokens. */
    fun register(client: SupabaseClient, context: Context, token: String): Boolean {
        val uid = client.userId ?: return false
        val row = JSONObject()
            .put("user_id", uid)
            .put("platform", "android")
            .put("token", "fcm:$token")
            .put("app_version", appVersion(context))
            .put("last_seen_at", java.time.Instant.now().toString())
        val ok = client.upsertPushToken(row)
        Log.i(TAG, "PUSH_TOKEN_SAVED ok=$ok token=fcm:" + token.take(12) + " uid=$uid")
        return ok
    }

    fun savedTokenFor(client: SupabaseClient, context: Context, token: String): Boolean =
        client.pushTokenExists("fcm:$token")

    private fun appVersion(context: Context): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "android"
    } catch (_: Exception) {
        "android"
    }
}
