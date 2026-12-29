package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.ChatUnlock

/**
 * بند ٢٨: مودال فتح محادثة مقفولة — `rn/components/chat-unlock.tsx`.
 *
 * نفس الكارت: خلفية معتمة، كارت غامق بحدود، عنوان المحادثة، «اكتب رمز PIN بتاع ونس»،
 * وحقل الرمز مع زر الإلغاء. الحقل نفسه هو [pinEntry] اللي بيتحط من الشاشة.
 */
@Composable
fun ChatUnlockSheet(
    title: String,
    onCancel: () -> Unit,
    pinEntry: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = ChatUnlock.BACKDROP_ALPHA))
            .clickable { onCancel() }
            .testTag("chat-unlock-backdrop"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = ChatUnlock.CARD_MAX_WIDTH.dp)
                .background(Color(ChatUnlock.CARD_BG), RoundedCornerShape(ChatUnlock.CARD_RADIUS.dp))
                .border(1.dp, Color(ChatUnlock.CARD_BORDER), RoundedCornerShape(ChatUnlock.CARD_RADIUS.dp))
                .padding(ChatUnlock.CARD_PADDING.dp)
                .testTag("chat-unlock-card")
                .semantics { contentDescription = "فتح محادثة مقفولة" },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = ChatUnlock.TITLE_SIZE.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().testTag("chat-unlock-title"),
            )
            Text(
                text = ChatUnlock.SUB,
                color = Color(0xFFAAAAAA),
                fontSize = ChatUnlock.SUB_SIZE.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = ChatUnlock.SUB_TOP.dp).testTag("chat-unlock-sub"),
            )
            Box(Modifier.padding(top = 12.dp).testTag("chat-unlock-pin")) { pinEntry() }
            Text(
                text = ChatUnlock.CANCEL,
                color = Color(0xFFAAAAAA),
                fontSize = ChatUnlock.CANCEL_SIZE.sp,
                modifier = Modifier
                    .padding(top = ChatUnlock.CANCEL_TOP.dp)
                    .clickable { onCancel() }
                    .padding(10.dp)
                    .testTag("chat-unlock-cancel")
                    .semantics { contentDescription = ChatUnlock.CANCEL },
            )
        }
    }
}

/** تنبيه «اعمل PIN الأول» — نفس نص RN، لمّا مفيش بصمة ومفيش PIN. */
@Composable
fun ChatUnlockAlert(title: String, body: String, onClose: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = ChatUnlock.BACKDROP_ALPHA))
            .clickable { onClose() }
            .testTag("chat-unlock-alert-backdrop"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = ChatUnlock.CARD_MAX_WIDTH.dp)
                .background(Color(ChatUnlock.CARD_BG), RoundedCornerShape(ChatUnlock.CARD_RADIUS.dp))
                .border(1.dp, Color(ChatUnlock.CARD_BORDER), RoundedCornerShape(ChatUnlock.CARD_RADIUS.dp))
                .padding(ChatUnlock.CARD_PADDING.dp)
                .testTag("chat-unlock-alert")
                .semantics { contentDescription = "اعمل PIN الأول" },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = ChatUnlock.TITLE_SIZE.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = body,
                color = Color(0xFFAAAAAA),
                fontSize = ChatUnlock.SUB_SIZE.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = ChatUnlock.SUB_TOP.dp).testTag("chat-unlock-alert-body"),
            )
            Text(
                text = ChatUnlock.CANCEL,
                color = Color(0xFFAAAAAA),
                fontSize = ChatUnlock.CANCEL_SIZE.sp,
                modifier = Modifier
                    .padding(top = ChatUnlock.CANCEL_TOP.dp)
                    .clickable { onClose() }
                    .padding(10.dp)
                    .testTag("chat-unlock-alert-close"),
            )
        }
    }
}
