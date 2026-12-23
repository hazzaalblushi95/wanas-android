package app.wanas.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow

/**
 * نص لاتيني جوه واجهة عربية (أسماء مستخدمين · إيميلات · روابط · أرقام إصدارات).
 * بيلفّه بـ LRE…PDF عشان علامات زي @ و . و : ماتتحركش لآخر السطر في سياق RTL.
 * أي نص لاتيني في التطبيق لازم يعدي من هنا — مش إصلاح موضعي.
 */
private const val LRE = "\u202A"
private const val PDF = "\u202C"

fun ltr(text: String): String = if (text.isEmpty()) text else LRE + text + PDF

@Composable
fun LtrText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    Text(
        text = ltr(text),
        style = style,
        color = color,
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Left,
    )
}
