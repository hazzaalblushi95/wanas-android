package app.wanas.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalView

/**
 * بند ٢٩٠ — حماية الشاشة (زي ScreenGuard في RN على أندرويد):
 * لما قفل التطبيق شغال بنحط FLAG_SECURE فتمنع اللقطة وتسجيل الشاشة، وبتمنع ظهور
 * المحتوى في معاينة التطبيقات الأخيرة. أي حالة تانية بترجع عادي.
 */
@Composable
fun SecureWindow(enabled: Boolean) {
    val view = LocalView.current
    LaunchedEffect(enabled) {
        val activity = view.context as? android.app.Activity ?: return@LaunchedEffect
        val window = activity.window
        if (enabled) {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
        val has = (window.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_SECURE) != 0
        android.util.Log.i("WanasGuard", "SCREEN_GUARD secure=$enabled flag=$has")
    }
}
