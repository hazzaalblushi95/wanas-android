package app.wanas.data

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricPrompt
import android.hardware.fingerprint.FingerprintManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * بند ٢٨: بوابة البصمة — `expo-local-authentication` في RN
 * (`hasHardwareAsync` · `isEnrolledAsync` · `authenticateAsync`).
 *
 * الواجهة موجودة عشان القرار يتقاس على الحالات التلاتة من غير هاردوير،
 * والتنفيذ الحقيقي بيتقاس على الجهاز في نفس الوقت.
 */
enum class BioOutcome {
    /** المستخدم اتأكد. */
    Succeeded,

    /** المستخدم لغى، أو فشلت المحاولة، أو البرومبت مقدرش يظهر. */
    Failed,

    /** الجهاز مش بيدعم، أو مفيش بصمة مسجّلة — منعرضش برومبت أصلًا. */
    Unsupported,
}

interface BiometricGate {
    fun hasHardware(): Boolean
    fun isEnrolled(): Boolean

    /** بيبني برومبت النظام من غير ما يعرضه — عشان التنفيذ الحقيقي يتقاس على الجهاز. */
    fun buildPrompt(title: String): Boolean = true

    suspend fun authenticate(promptMessage: String): BioOutcome
}

/**
 * التنفيذ الحقيقي على `android.hardware.biometrics.BiometricPrompt` (API 28+)
 * مع `FingerprintManager` للتأكد إن فيه بصمة مسجّلة.
 */
class AndroidBiometricGate(private val context: Context) : BiometricGate {

    private companion object {
        /** نفس قيمة `PackageManager.FEATURE_BIOMETRIC` (API 29) — مكتوبة كنص عشان أي compileSdk. */
        const val FEATURE_BIOMETRIC = "android.hardware.biometric"
    }

    private fun executor(): Executor {
        val handler = Handler(Looper.getMainLooper())
        return Executor { r -> handler.post(r) }
    }

    override fun hasHardware(): Boolean = try {
        val pm = context.packageManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            pm.hasSystemFeature(FEATURE_BIOMETRIC) || pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
        } else {
            pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
        }
    } catch (t: Throwable) {
        android.util.Log.w("WanasBiometric", "hasHardware failed: ${t.message}")
        false
    }

    override fun isEnrolled(): Boolean = try {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            false
        } else {
            @Suppress("DEPRECATION")
            val fm = context.getSystemService(Context.FINGERPRINT_SERVICE) as? FingerprintManager
            @Suppress("DEPRECATION")
            fm?.isHardwareDetected == true && fm.hasEnrolledFingerprints()
        }
    } catch (t: Throwable) {
        android.util.Log.w("WanasBiometric", "isEnrolled failed: ${t.message}")
        false
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun builder(title: String): BiometricPrompt.Builder =
        BiometricPrompt.Builder(context)
            .setTitle(title)
            .setNegativeButton(ChatUnlock.BIO_CANCEL, executor()) { _, _ -> }

    override fun buildPrompt(title: String): Boolean = try {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            false
        } else {
            builder(title).build()
            true
        }
    } catch (t: Throwable) {
        android.util.Log.w("WanasBiometric", "buildPrompt failed: ${t.message}")
        false
    }

    override suspend fun authenticate(promptMessage: String): BioOutcome {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return BioOutcome.Unsupported
        if (!hasHardware() || !isEnrolled()) return BioOutcome.Unsupported
        return suspendCancellableCoroutine { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { runCatching { signal.cancel() } }
            val prompt = try {
                builder(promptMessage).build()
            } catch (t: Throwable) {
                android.util.Log.w("WanasBiometric", "prompt build failed: ${t.message}")
                if (cont.isActive) cont.resume(BioOutcome.Failed)
                return@suspendCancellableCoroutine
            }
            val cb = object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    if (cont.isActive) cont.resume(BioOutcome.Succeeded)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    android.util.Log.i("WanasBiometric", "auth error code=$errorCode")
                    if (cont.isActive) cont.resume(BioOutcome.Failed)
                }

                // محاولة فاشلة والبرومبت لسه مفتوح — مش بنقفل الفلو
                override fun onAuthenticationFailed() {
                    android.util.Log.i("WanasBiometric", "auth attempt failed")
                }
            }
            try {
                prompt.authenticate(signal, executor(), cb)
            } catch (t: Throwable) {
                android.util.Log.w("WanasBiometric", "authenticate failed: ${t.message}")
                if (cont.isActive) cont.resume(BioOutcome.Failed)
            }
        }
    }
}

/**
 * فلو الفتح كامل زي `useChatUnlock` في RN:
 * نجرب البصمة لو فيه هاردوير ومسجّل، وبعدين القرار (`ChatUnlock.decide`).
 */
object ChatUnlockFlow {
    suspend fun run(gate: BiometricGate, hasPin: Boolean, title: String): ChatUnlock.Step {
        val canTry = ChatUnlock.canTryBiometric(gate.hasHardware(), gate.isEnrolled())
        val outcome = if (canTry) gate.authenticate(title) else BioOutcome.Unsupported
        return ChatUnlock.decide(biometricOk = outcome == BioOutcome.Succeeded, hasPin = hasPin)
    }
}
