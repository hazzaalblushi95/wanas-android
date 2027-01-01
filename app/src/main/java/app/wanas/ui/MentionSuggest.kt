package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.MentionUser
import app.wanas.data.Mentions

/**
 * بند ٦٠ — اقتراحات المنشن، المكافئ لـ`components/mention-suggest.tsx`:
 * صندوق فيه رأس «المنشن» وشريحة الحرف المختار، وصف حروف (أ–ي + A–Z)،
 * وقايمة نتائج (حرف أول · الاسم · @اليوزر نيم)، وحالة «مفيش حد بالاسم ده».
 */
@Composable
fun MentionSuggest(
    query: String,
    visible: Boolean,
    users: List<MentionUser>,
    loading: Boolean = false,
    title: String = "المنشن",
    onPick: (MentionUser) -> Unit = {},
    onLetter: (String?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (!visible) return
    val c = LocalWanasColors.current
    var letter by remember { mutableStateOf<String?>(null) }
    val term = query.trim()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(20.dp))
            .testTag("mention-suggest"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("@", color = c.goldText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(title, color = c.muted, fontSize = 11.sp, modifier = Modifier.weight(1f))
            val picked = letter
            if (picked != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.background)
                        .clickable {
                            letter = null
                            onLetter(null)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("mention-letter-chip")
                        .semantics { contentDescription = "إلغاء الحرف " + picked },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text("\u2715", color = c.muted, fontSize = 10.sp)
                    Text(picked, color = c.muted, fontSize = 11.sp)
                }
            }
        }
        if (term.isEmpty() && letter == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("mention-letters"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                (Mentions.AR_LETTERS + Mentions.EN_LETTERS).forEach { l ->
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .border(1.dp, c.border, CircleShape)
                            .clickable {
                                letter = l
                                onLetter(l)
                            }
                            .testTag("mention-letter-" + l)
                            .semantics { contentDescription = "حرف " + l },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(l, color = c.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (loading) {
            Text(
                "بندوّر…",
                color = c.muted,
                fontSize = 11.5.sp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag("mention-loading"),
            )
        }
        if (!loading && (term.isNotEmpty() || letter != null) && users.isEmpty()) {
            Text(
                "مفيش حد بالاسم ده",
                color = c.muted,
                fontSize = 11.5.sp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag("mention-empty"),
            )
        }
        users.forEach { u ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clickable { onPick(u) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("mention-user-" + u.username)
                    .semantics { contentDescription = "منشن " + Mentions.displayName(u) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier.size(26.dp).clip(CircleShape).background(c.background),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(Mentions.initial(u), color = c.goldText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    Mentions.displayName(u),
                    color = c.text,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                // الهاندل لاتيني — لازم يعدي على LtrText (بوابة فحص الاتجاه)
                LtrText(
                    text = "@" + u.username,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    fontSize = 11.sp,
                )
            }
        }
    }
}
