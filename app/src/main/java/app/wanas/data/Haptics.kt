package app.wanas.data

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** اهتزاز خفيف للتفاعلات — زي ما كان في النسخة القديمة (selection / light impact). */
object Haptics {

    /**
     * الواجهة اللي التست بيقيس عليها: التنفيذ الفيزيائي بيتحصل في النظام (Vibrator)،
     * فاللي يخصنا إن **النداء** حصل. التست بيحقن نسخة تسجيلية ويعدّ النداءات.
     */
    interface Api {
        fun tap()
        fun select()
        fun impact()
    }

    /** نسخة تسجيلية للتستات — لو موجودة بتتنداء مع كل نداء حقيقي. */
    @Volatile
    var injected: Api? = null

    private fun vibrator(ctx: Context): Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (e: Exception) {
        null
    }

    private fun buzz(ctx: Context, kind: String, ms: Long, amplitude: Int) {
        val v = vibrator(ctx)
        val has = v?.hasVibrator() == true
        if (v != null && has) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createOneShot(ms, amplitude))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(ms)
                }
            } catch (e: Exception) {
                android.util.Log.e("WanasHaptics", "$kind failed: ${e.message}")
                return
            }
        }
        android.util.Log.i("WanasHaptics", "$kind ok=$has ms=$ms")
    }

    /** اختيار: تبديل تبويب أو تفاعل. */
    fun select(ctx: Context) {
        injected?.select()
        buzz(ctx, "select", 12, VibrationEffect.DEFAULT_AMPLITUDE)
    }

    /** ضغطة خفيفة: عدّ السبحة وأمثاله. */
    fun tap(ctx: Context) {
        injected?.tap()
        buzz(ctx, "tap", 18, VibrationEffect.DEFAULT_AMPLITUDE)
    }

    /** ضغط مطوّل / إجراء أهم. */
    fun impact(ctx: Context) {
        injected?.impact()
        buzz(ctx, "impact", 30, VibrationEffect.DEFAULT_AMPLITUDE)
    }
}
