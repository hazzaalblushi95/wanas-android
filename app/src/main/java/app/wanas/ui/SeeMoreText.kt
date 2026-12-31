package app.wanas.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * بند ٩٧ (مكوّن see-more-text) — نفس `rn/components/see-more-text.tsx`:
 * نص طويل بيظهر أول ٥ سطور بس + «عرض المزيد» وبيتفتح مكانه، والروابط جوّاه بتتفتح.
 */
const val SEE_MORE_LINES = 5
const val SEE_MORE_GUESS_CHARS = 220

@Composable
fun SeeMoreText(
    text: String,
    modifier: Modifier = Modifier,
    lines: Int = SEE_MORE_LINES,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color? = null,
) {
    val c = LocalWanasColors.current
    var expanded by remember(text) { mutableStateOf(false) }
    // نفس تقدير RN قبل ما نقيس السطور: أطول من ٢٢٠ حرف أو فيه سطور أكتر من الحد
    var overflow by remember(text) {
        mutableStateOf(text.length > SEE_MORE_GUESS_CHARS || text.count { it == '\n' } >= lines)
    }
    Column(modifier) {
        LinkifyText(
            text = text,
            style = style,
            color = color,
            maxLines = if (expanded) Int.MAX_VALUE else lines,
            onTextLayout = { r -> if (!expanded && r.lineCount > lines) overflow = true },
        )
        if (overflow && !expanded) {
            Text(
                text = "عرض المزيد",
                color = c.goldText,
                fontSize = 13.sp,
                fontFamily = Cairo,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .clickable { expanded = true }
                    .semantics { contentDescription = "عرض المزيد" },
            )
        }
    }
}
