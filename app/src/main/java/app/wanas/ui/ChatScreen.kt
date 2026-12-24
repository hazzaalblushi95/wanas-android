package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.ChatMessage
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** شاشة محادثة واحدة — قراءة وإرسال على direct_messages. */
@Composable
fun ChatScreen(
    client: SupabaseClient,
    peerId: String,
    peerName: String,
    onBack: () -> Unit,
) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var messages by remember(peerId) { mutableStateOf<List<ChatMessage>?>(null) }
    var draft by remember(peerId) { mutableStateOf("") }
    var sending by remember(peerId) { mutableStateOf(false) }

    fun reload() {
        scope.launch {
            messages = withContext(Dispatchers.IO) { client.thread(peerId) }
        }
    }

    LaunchedEffect(peerId) {
        reload()
        // فتح المحادثة = قراءة: بنعلّم رسايل الطرف التاني
        withContext(Dispatchers.IO) { client.markThreadRead(peerId) }
        reload()
    }

    Column(modifier = Modifier.fillMaxSize().semantics { contentDescription = "شاشة محادثة" }) {
        TabHeader(peerName) {
            androidx.compose.material3.Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "رجوع",
                tint = c.goldText,
                modifier = Modifier.size(26.dp).clickable { onBack() },
            )
        }
        val list = messages
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("بنجيب الرسايل…", style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
                list.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "مفيش رسايل في المحادثة دي.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                        textAlign = TextAlign.Center,
                    )
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(list, key = { it.id }) { m -> Bubble(m) }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("اكتب رسالة…", style = MaterialTheme.typography.bodySmall, color = c.muted) },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                textStyle = MaterialTheme.typography.bodyMedium,
                keyboardOptions = KeyboardOptions.Default,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = c.surface2,
                    unfocusedContainerColor = c.surface2,
                    focusedTextColor = c.text,
                    unfocusedTextColor = c.text,
                    focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    cursorColor = c.gold,
                ),
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, c.muted.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .semantics { contentDescription = "خانة الرسالة" },
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(c.gold.copy(alpha = if (draft.isBlank() || sending) 0.45f else 1f))
                    .clickable(enabled = draft.isNotBlank() && !sending) {
                        val text = draft.trim()
                        draft = ""
                        sending = true
                        scope.launch {
                            withContext(Dispatchers.IO) { client.sendMessage(peerId, text) }
                            sending = false
                            reload()
                        }
                    }
                    .semantics { contentDescription = "إرسال" },
                contentAlignment = Alignment.Center,
            ) {
                Text("\u27A4", style = MaterialTheme.typography.titleMedium, color = c.background)
            }
        }
    }
}

@Composable
private fun Bubble(m: ChatMessage) {
    val c = LocalWanasColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (m.mine) Arrangement.Start else Arrangement.End,
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(if (m.mine) c.surface2 else c.gold)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                m.body,
                style = MaterialTheme.typography.bodyMedium,
                color = if (m.mine) c.text else c.background,
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    m.createdAt.substringAfter('T').take(5),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (m.mine) c.muted else c.background,
                    fontSize = 9.sp,
                )
                if (m.mine) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (m.delivered || m.read) "\u2713\u2713" else "\u2713",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (m.read) c.goldText else c.muted,
                        fontSize = 9.sp,
                        modifier = Modifier.semantics {
                            contentDescription = when {
                                m.read -> "اتقرأت"
                                m.delivered -> "اتسلمت"
                                else -> "اتبعتت"
                            }
                        },
                    )
                }
            }
        }
    }
}
