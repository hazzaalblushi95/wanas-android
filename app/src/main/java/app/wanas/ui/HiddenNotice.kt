package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.ui.icons.IonIcon

/**
 * بند ٤٦ (مكوّن hidden-notice) — نفس `rn/components/hidden-notice.tsx`:
 * إشعار «اتخبّى لحد المراجعة» بيظهر مكان المحتوى اللي الإشراف خبّاه، والضغط بيفتح القواعد.
 */
const val HIDDEN_TEXT = "المحتوى ده اتخبّى لحد مراجعة الإشراف"
const val HIDDEN_SUB = "الفحص التلقائي بيشمل المحتوى العام بس. اعرف القواعد."

/** نفس `isHiddenBody`: النص بيبدأ بالجملة دي بعد أي رموز في أوله. */
fun isHiddenBody(body: String?): Boolean {
    if (body.isNullOrBlank()) return false
    var i = 0
    while (i < body.length && !(body[i] in '\u0600'..'\u06FF')) i++
    return body.substring(i).startsWith(HIDDEN_TEXT)
}

@Composable
fun HiddenNotice(
    modifier: Modifier = Modifier,
    onOpenRules: () -> Unit = {},
) {
    val c = LocalWanasColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(14.dp))
            .clickable { onOpenRules() }
            .padding(12.dp)
            .semantics { contentDescription = HIDDEN_TEXT },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IonIcon(name = "shield-outline", tint = c.goldText, size = 26.dp, contentDescription = null)
        Column(Modifier.weight(1f)) {
            Text(
                text = HIDDEN_TEXT,
                color = c.text,
                fontFamily = Cairo,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
            Text(
                text = HIDDEN_SUB,
                color = c.muted,
                fontFamily = Cairo,
                fontSize = 12.sp,
            )
        }
    }
}
