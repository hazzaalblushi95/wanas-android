package app.wanas.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/**
 * اتجاه التخطيط على مستوى الـroot — بيتبع **لغة التطبيق المختارة** (LangMode)،
 * مش لغة النظام. التطبيق عربي افتراضيًا، فالواجهة من اليمين للشمال حتى لو
 * الموبايل لغته إنجليزية.
 *
 * متعمولش بـ`android:supportsRtl` في المانيفست: ده بيتبع لغة النظام، وده بالظبط
 * اللي بيكسر الواجهة على موبايل إنجليزي.
 *
 * الحاجة دي مستخدمة في مكانين: `WanasApp` (التطبيق الحقيقي) واختبارات الكومبوز
 * (عشان الاختبار يقيس نفس الـroot اللي المستخدم بيشوفه، مش نسخة تانية).
 */
@Composable
fun WanasDirection(
    code: String = LangMode.code,
    content: @Composable () -> Unit,
) {
    val rtl = Lang.isRtl(code)
    CompositionLocalProvider(
        LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        content = content,
    )
}
