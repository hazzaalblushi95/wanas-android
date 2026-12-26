package app.wanas.data

import android.content.Context
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * بند ٢٩١ — الإبلاغ عن الأعطال، نفس `lib/crash-report.ts` و`lib/boot-trace.ts` في RN:
 * - أي كراش (استثناء غير ملتقط) بيتبعت لجدول `client_error_reports` بالـanon (INSERT مسموح، القراءة للمشرفين).
 * - تتبّع الإقلاع: بنسجّل آخر مرحلة وصلها التطبيق على الجهاز؛ لو التشغيل اللي قبله مات قبل «ready»
 *   التشغيل الجديد بيبلّغ بالمرحلة اللي وقف عندها — من غير adb.
 * كل حاجة best-effort: لو الشبكة واقعة، الكراش نفسه هو الأهم.
 */
object CrashReporter {

    const val PHASE_LAUNCH = "launch"
    const val PHASE_UNHANDLED = "unhandled"

    private const val PREFS = "wanas_crash"
    private const val KEY_STAGE = "boot_stage"
    private const val KEY_REPORTED = "boot_reported"

    private val sent = java.util.Collections.synchronizedSet(HashSet<String>())

    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    /** بصمة بتمنع تكرار نفس البلاغ في نفس التشغيل. */
    fun fingerprint(phase: String, message: String): String = (phase + ":" + message).take(300)

    fun alreadySent(phase: String, message: String): Boolean = sent.contains(fingerprint(phase, message))

    fun markSent(phase: String, message: String) {
        sent.add(fingerprint(phase, message))
    }

    /** مرحلة الإقلاع الحالية — بنخزّنها على الجهاز عشان التشغيل اللي بعده يعرف وقف فين. */
    fun markBoot(context: Context, stage: String) {
        runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_STAGE, stage).apply()
        }
        android.util.Log.i("WanasCrash", "BOOT_STAGE stage=$stage")
    }

    fun lastBootStage(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_STAGE, null)

    /**
     * بيتنادى أول ما التطبيق يقوم: لو التشغيل اللي فات مات قبل «ready»، بنبلّغ بالمرحلة اللي وقف عندها.
     * بيرجع المرحلة اللي اتبلّغت (أو null لو مفيش حاجة).
     */
    fun reportPreviousBoot(context: Context): String? {
        val prev = lastBootStage(context)
        if (prev.isNullOrBlank() || prev == "ready") return null
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_REPORTED, null) == prev) return null
        prefs.edit().putString(KEY_REPORTED, prev).apply()
        android.util.Log.i("WanasCrash", "BOOT_PREVIOUS_DIED stage=$prev")
        report(context, PHASE_LAUNCH, "التطبيق قفل قبل ما يخلص الإقلاع عند مرحلة: " + prev, null)
        return prev
    }

    /** يبعت بلاغ واحد. بيرجع true لو السيرفر قبل الصف. */
    fun report(context: Context, phase: String, message: String, stack: String?): Boolean {
        if (alreadySent(phase, message)) {
            android.util.Log.i("WanasCrash", "CRASH_DEDUP phase=$phase")
            return false
        }
        markSent(phase, message)
        val payload = JSONObject()
            .put("phase", phase)
            .put("message", message.take(2000))
            .put("stack", stack?.take(8000))
            .put("platform", "android")
            .put("os_version", android.os.Build.VERSION.RELEASE ?: "")
            .put("app_version", runCatching { app.wanas.BuildConfig.VERSION_NAME }.getOrDefault(""))
            .put("extra", JSONObject().put("device", android.os.Build.MODEL ?: ""))
        // الجدول بيرفض الـanon (42501) — فبنبعت بتوكن المستخدم لو فيه جلسة، وبنرجع للـanon كحاولة أخيرة
        val sessionToken = runCatching {
            context.getSharedPreferences("wanas.session", Context.MODE_PRIVATE).getString("access_token", null)
        }.getOrNull()
        val request = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + "/rest/v1/client_error_reports")
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer " + (sessionToken ?: WanasConfig.SUPABASE_ANON))
            .addHeader("Prefer", "return=minimal")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        return try {
            http.newCall(request).execute().use { r ->
                android.util.Log.i("WanasCrash", "CRASH_REPORT phase=$phase ok=${r.isSuccessful} code=${r.code}")
                r.isSuccessful
            }
        } catch (t: Throwable) {
            android.util.Log.i("WanasCrash", "CRASH_REPORT_FAILED phase=$phase err=${t.message}")
            false
        }
    }

    /** هاندلر عام لأي استثناء غير ملتقط — بيسجّل ويبعت، وبعدين يسلّم للهاندلر الأصلي. */
    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                android.util.Log.e("WanasCrash", "CRASH_UNCAUGHT thread=${thread.name} msg=${error.message}")
                report(appContext, PHASE_UNHANDLED, error.message ?: error.javaClass.name, error.stackTraceToString())
            }
            previous?.uncaughtException(thread, error)
        }
        android.util.Log.i("WanasCrash", "CRASH_HANDLER_INSTALLED")
    }
}
