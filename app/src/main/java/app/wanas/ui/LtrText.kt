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


private val AR_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

/**
 * أرقام عربية للعرض. أي رقم بيتعرض جوه واجهة عربية يعدي من هنا.
 * ملاحظة: دي للأرقام بس. التاريخ العربي مايتلفّش في LtrText — LRE بيقلب ترتيبه.
 */
fun arDigits(text: String): String {
    val sb = StringBuilder(text.length)
    for (ch in text) {
        sb.append(if (ch in '0'..'9') AR_DIGITS[ch - '0'] else ch)
    }
    return sb.toString()
}

fun arNum(n: Int): String = arDigits(n.toString())

/** رقم عشري بأرقام عربية بعدد منازل محدد. */
fun arNum(v: Double, decimals: Int = 2): String =
    arDigits(String.format(java.util.Locale.US, "%." + decimals + "f", v))

fun ltr(text: String): String = if (text.isEmpty()) text else LRE + text + PDF

@Composable
fun LtrText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    fontSize: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
) {
    Text(
        text = ltr(text),
        style = if (fontSize == androidx.compose.ui.unit.TextUnit.Unspecified) style else style.copy(fontSize = fontSize),
        color = color,
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Left,
    )
}
