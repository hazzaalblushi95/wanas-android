package app.wanas.ui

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
