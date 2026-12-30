package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import app.wanas.data.Conversation

/**
 * «طلبات الونسة» — نفس منطق RN في `visibleConversations`:
 * قسم الطلبات = المحادثات اللي `held_message_peers` راجعة بـstatus=pending،
 * وأي peer محجوز بيتشال من كل الأقسام التانية.
 */
internal fun requestsOf(
    chats: List<Conversation>,
    held: List<Pair<String, String>>,
): List<Conversation> {
    val pending = held.filter { it.second == "pending" }.map { it.first }.toSet()
    return chats.filter { pending.contains(it.peerId) }
}

internal fun withoutHeld(
    chats: List<Conversation>,
    held: List<Pair<String, String>>,
): List<Conversation> {
    val heldIds = held.map { it.first }.toSet()
    return chats.filter { !heldIds.contains(it.peerId) }
}

/** كارت الطلب — نفس `renderRequest`: الاسم + معاينة + «قبول» · «رفض» · «حظر». */
@Composable
internal fun RequestList(
    requests: List<Conversation>?,
    onOpen: (Conversation) -> Unit,
    onAnswer: (Conversation, Boolean) -> Unit,
    onBlock: (Conversation) -> Unit,
    emptyText: String = "مفيش ونسات لسه. ابدأ ونسة من صفحة أي صاحب.",
) {
    val c = LocalWanasColors.current
    if (requests == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("بنجيب الطلبات…", style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
        return
    }
    if (requests.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(emptyText, style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
        return
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .semantics { contentDescription = "قايمة طلبات الونسة" },
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 6.dp, bottom = 24.dp),
    ) {
        items(requests, key = { it.peerId }) { item ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 5.dp)
                    .background(c.surface, RoundedCornerShape(16.dp))
                    .padding(12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(item) }
                        .semantics { contentDescription = "فتح طلب " + item.name },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(c.surface2),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            item.name.replace("@", "").take(1).ifEmpty { "؟" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.goldText,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            item.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.text,
                            maxLines = 1,
                        )
                        Text(
                            item.lastBody.ifEmpty { "طلب ونسة" },
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                            fontSize = 12.sp,
                            maxLines = 2,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "قبول",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.background,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .background(c.gold, RoundedCornerShape(12.dp))
                            .clickable { onAnswer(item, true) }
                            .semantics { contentDescription = "قبول طلب " + item.name }
                            .padding(vertical = 10.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Text(
                        "رفض",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.text,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .background(c.surface2, RoundedCornerShape(12.dp))
                            .clickable { onAnswer(item, false) }
                            .semantics { contentDescription = "رفض طلب " + item.name }
                            .padding(vertical = 10.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Text(
                        "حظر",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.red,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .background(c.surface2, RoundedCornerShape(12.dp))
                            .clickable { onBlock(item) }
                            .semantics { contentDescription = "حظر طلب " + item.name }
                            .padding(vertical = 10.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }
    }
}
