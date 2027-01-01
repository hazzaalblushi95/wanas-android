package app.wanas.ui.pkg_c

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.LiveReactions

/**
 * بند ٥٦ — طبقة التفاعل فوق البث، المكافئ لـ`components/live-overlay.tsx`:
 * عدّاد المشاهدين والقلوب، مفاتيح المضيف (التعليقات · التفاعلات)، وأزرار التفاعل الأربعة
 * اللي بتبعت `live_react` وتولّع فقاعة في الغرفة عن طريق `LiveReactionBus`.
 */
@Composable
fun LiveOverlayBar(
    viewers: Int,
    likes: Int,
    host: Boolean,
    flags: GuestFlags,
    onToggleComments: () -> Unit = {},
    onToggleReactions: () -> Unit = {},
    onReact: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp).testTag("lo-bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Chip("\uD83D\uDC41 " + viewers, "lo-viewers", "عدد المشاهدين")
        Chip("\u2764\uFE0F " + likes, "lo-likes", "عدد التفاعلات")
        if (host) {
            Chip(
                text = if (flags.comments) "التعليقات" else "التعليقات مقفولة",
                tag = "lo-comments",
                desc = "التعليقات",
                off = !flags.comments,
                onClick = onToggleComments,
            )
            Chip(
                text = if (flags.reactions) "التفاعلات" else "التفاعلات مقفولة",
                tag = "lo-reactions",
                desc = "التفاعلات",
                off = !flags.reactions,
                onClick = onToggleReactions,
            )
        } else if (flags.reactions) {
            LiveOverlayRules.reactionKinds().forEach { kind ->
                Chip(
                    text = LiveReactions.glyph(kind),
                    tag = "lo-react-" + kind,
                    desc = "تفاعل " + kind,
                ) { onReact(kind) }
            }
        }
    }
}

@Composable
private fun Chip(
    text: String,
    tag: String,
    desc: String,
    off: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    Text(
        text,
        color = if (off) Color(0xFFFF8A8A) else Color.White,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .heightIn(min = 44.dp)
            .background(if (off) Color(0xCC3A1212) else Color(0x80000000), RoundedCornerShape(14.dp))
            .let { m -> if (onClick != null) m.clickable { onClick() } else m }
            .padding(horizontal = 10.dp, vertical = 12.dp)
            .testTag(tag)
            .semantics { contentDescription = desc },
    )
}
