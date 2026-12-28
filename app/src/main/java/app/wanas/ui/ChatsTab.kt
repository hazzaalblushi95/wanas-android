package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.Conversation
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** الونسة — قائمة المحادثات الحقيقية من direct_messages. */
@OptIn(ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ChatsTab(client: SupabaseClient) {
    val c = LocalWanasColors.current
    var chats by remember { mutableStateOf<List<Conversation>?>(null) }
    var openPeer by remember { mutableStateOf<Conversation?>(null) }
    var lockTarget by remember { mutableStateOf<Conversation?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val lockStore = remember { app.wanas.data.ChatLockStore(context.applicationContext) }

    LaunchedEffect(Unit) {
        chats = withContext(Dispatchers.IO) { client.conversations() }
    }

    openPeer?.let { peer ->
        ChatScreen(
            client = client,
            peerId = peer.peerId,
            peerName = peer.name,
            onBack = { openPeer = null },
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabHeader(Lang.t("tab.chat")) {
            Text("بحث", style = MaterialTheme.typography.bodySmall, color = c.muted)
            Spacer(Modifier.width(12.dp))
            Text("جديد", style = MaterialTheme.typography.bodySmall, color = c.goldText)
        }
        ChatsBody(chats, onOpen = { openPeer = it }, onLongPress = { lockTarget = it })
    }

    // ضغطة طويلة على محادثة: قفلها برمز PIN أو فك القفل
    val target = lockTarget
    if (target != null) {
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { lockTarget = null },
            containerColor = LocalWanasColors.current.background,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(
                    target.name.ifBlank { target.peerId },
                    style = MaterialTheme.typography.titleSmall,
                    color = c.text,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                val locked = lockStore.isLocked(target.peerId)
                Text(
                    if (locked) "\uD83D\uDD13  فك قفل المحادثة" else "\uD83D\uDD12  قفل المحادثة برمز PIN",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.text,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (!locked && !app.wanas.data.PinStore(context.applicationContext).hasPin()) {
                                android.util.Log.e("WanasChatLock", "no app PIN set; cannot lock chat")
                            } else {
                                lockStore.setLocked(target.peerId, !locked)
                            }
                            lockTarget = null
                        }
                        .padding(vertical = 14.dp)
                        .semantics { contentDescription = if (locked) "فك قفل المحادثة" else "قفل المحادثة" },
                )
                if (!locked && !app.wanas.data.PinStore(context.applicationContext).hasPin()) {
                    Text(
                        "اعمل رمز PIN للتطبيق الأول من الملف الشخصي عشان تقدر تقفل المحادثة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatsBody(chats: List<Conversation>?, onOpen: (Conversation) -> Unit, onLongPress: (Conversation) -> Unit = {}) {
    val c = LocalWanasColors.current
    val list = chats
    when {
        list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("بنجيب المحادثات…", style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
        list.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "مفيش محادثات لسه.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                textAlign = TextAlign.Center,
            )
        }
        else -> LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = "قائمة المحادثات" },
            contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 4.dp, bottom = 24.dp),
        ) {
            items(list, key = { it.peerId }) { chat -> ChatRow(chat, onOpen, onLongPress) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatRow(chat: Conversation, onOpen: (Conversation) -> Unit, onLongPress: (Conversation) -> Unit = {}) {
    val c = LocalWanasColors.current
    val initial = chat.name.trim().firstOrNull()?.toString() ?: "و"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = { onOpen(chat) }, onLongClick = { onLongPress(chat) })
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(48.dp).clip(CircleShape).background(c.surface2),
            contentAlignment = Alignment.Center,
        ) {
            Text(initial, style = MaterialTheme.typography.titleMedium, color = c.goldText)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(
                chat.name,
                style = MaterialTheme.typography.titleSmall,
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = (if (chat.mine) "أنت: " else "") + chat.lastBody,
                style = MaterialTheme.typography.bodySmall,
                color = if (chat.unread > 0) c.text else c.muted,
                fontWeight = if (chat.unread > 0) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = chat.lastAt.substringAfter('T').take(5),
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                fontSize = 11.sp,
            )
            if (chat.unread > 0) {
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(c.gold)
                        .semantics { contentDescription = "غير مقروء" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        chat.unread.toString(),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.background,
                        fontSize = 10.sp,
                    )
                }
            }
        }
    }
}
