package app.wanas.data

import androidx.compose.runtime.mutableStateOf

/**
 * إشارة إن جلسة اتحفظت من رابط (`wanas://auth-callback`).
 *
 * المشكلة اللي بتحلها: `WanasApp` بيقرا الجلسة مرة واحدة عند الإقلاع. لو المستخدم
 * رجع من المتصفح والتطبيق شغال، الجلسة بتتحفظ على القرص بس الشاشة بتفضل على
 * تسجيل الدخول لحد ما التطبيق يتقفل ويتفتح. الإشارة دي بتخلي الشاشة تعرف فورًا.
 */
object AuthSignal {
    /** بيزيد واحد كل مرة تتحفظ فيها جلسة من رابط. */
    val tick = mutableStateOf(0)

    fun saved() {
        tick.value = tick.value + 1
    }
}
