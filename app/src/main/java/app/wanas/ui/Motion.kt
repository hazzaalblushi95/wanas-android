package app.wanas.ui

import androidx.compose.runtime.compositionLocalOf

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween

/**
 * مدد الحركة في ونس (بند ٨).
 *
 * ١٥٠ للتفاعلات الصغيرة (ضغطة، إغلاق) · ٢٠٠ للحركة العادية (تبويب، ظهور عنصر) ·
 * ٢٥٠ للألواح اللي بتطلع من تحت. كل حركة في التطبيق بتاخد من هنا، مش رقم مكتوب في مكانها.
 */
object WanasMotion {
    /** ضغطة أو إغلاق سريع. */
    const val Fast = 150

    /** الحركة الافتراضية: تبديل تبويب، ظهور عنصر. */
    const val Base = 200

    /** لوح بيطلع من تحت. */
    const val Sheet = 250
}

fun <T> wanasTween(ms: Int): TweenSpec<T> =
    tween(durationMillis = ms, easing = FastOutSlowInEasing)

/**
 * «تقليل الحركة» من إعدادات النظام — نفس اللي `useReducedMotion` بيقراه في RN:
 * مقياس مدة الحركة العام لو صفر، الحركة مقفولة.
 */
fun reduceMotion(ctx: android.content.Context): Boolean {
    val scale = runCatching {
        android.provider.Settings.Global.getFloat(
            ctx.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
    }.getOrDefault(1f)
    return scale == 0f
}

/**
 * «تقليل الحركة» اللي الشاشة بتقراه. `null` = اقرا إعداد النظام ([reduceMotion]).
 * الاختبارات بتحقن `false` عشان المحاكي في الـCI بيقفل الحركة كلها (`disable-animations`).
 */
val LocalReduceMotion = compositionLocalOf<Boolean?> { null }
