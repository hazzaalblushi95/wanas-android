package app.wanas.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.hardware.fingerprint.FingerprintManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper

/**
 * بند ٦١ — بصمة الإصبع لقفل الونسة، زي `expo-local-authentication` في RN:
 * بصمة لو الجهاز بيدعمها وفيها بصمة مسجّلة، ورمز PIN كبديل دايم.
 * من غير أي مكتبة جديدة — BiometricPrompt بتاع النظام (API 28+).
 */
object Biometrics {

    /** المسار المختار: بصمة أو رمز. */
    fun path(sdk: Int, hasHardware: Boolean, enrolled: Boolean): String =
        if (sdk >= Build.VERSION_CODES.P && hasHardware && enrolled) "bio" else "pin"

    /** الجهاز ده يقدر يستخدم البصمة دلوقتي؟ */
    fun canUse(ctx: Context): Boolean {
        val pm = ctx.packageManager
        val hw = pm.hasSystemFeature(android.content.pm.PackageManager.FEATURE_FINGERPRINT) ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                pm.hasSystemFeature(android.content.pm.PackageManager.FEATURE_FACE))
        if (!hw) return false
        val enrolled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            BiometricManager.from(ctx).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
                BiometricManager.BIOMETRIC_SUCCESS
        } else {
            @Suppress("DEPRECATION")
            ctx.getSystemService(FingerprintManager::class.java)?.hasEnrolledFingerprints() == true
        }
        return path(Build.VERSION.SDK_INT, hw, enrolled) == "bio"
    }

    /** الـActivity من أي سياق متلفّف (الـCompose بيسلّم سياق مش Activity مباشرة). */
    fun activityOf(ctx: Context?): Activity? {
        var c = ctx
        while (c is ContextWrapper) {
            if (c is Activity) return c
            c = c.baseContext
        }
        return null
    }

    /** نافذة البصمة. cancelled=true لما المستخدم يلغي أو يقفل — مش خطأ. */
    fun prompt(activity: Activity, onResult: (ok: Boolean, cancelled: Boolean) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onResult(false, true)
            return
        }
        val executor = activity.mainExecutor
        val cb = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                onResult(true, false)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                onResult(false, true)
            }

            override fun onAuthenticationFailed() {
                // بصمة مش متطابقة: النسخة بتسمح بالمحاولة تاني، فمش خطأ نهائي.
            }
        }
        val dialog = BiometricPrompt.Builder(activity)
            .setTitle("قفل الونسة")
            .setSubtitle("افتحها ببصمة الإصبع أو رمز PIN.")
            .setNegativeButton("إلغاء", executor) { _, _ -> onResult(false, true) }
            .build()
        @Suppress("DEPRECATION")
        dialog.authenticate(CancellationSignal(), executor, cb)
    }
}
