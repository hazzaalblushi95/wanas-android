package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import app.wanas.data.QuickVoiceComment

/**
 * بند ٨٢ — شيت التعليق الصوتي السريع: العنوان، المؤقّت، الميكروفون، وسلة/إرسال وقت التسجيل.
 * نفس `quick-voice-comment.tsx` في RN: التسجيل بيبدأ من الميكروفون، والسلة تلغي، والإرسال يبعت.
 */
@Composable
fun QuickVoiceCommentSheet(
    recording: Boolean,
    seconds: Int,
    sending: Boolean,
    onMic: () -> Unit = {},
    onSend: () -> Unit = {},
    onCancel: () -> Unit = {},
) {
    val c = LocalWanasColors.current
    Dialog(onDismissRequest = { if (!sending) onCancel() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.background, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .padding(20.dp)
                .testTag("quickvoice-sheet")
                .semantics { contentDescription = QuickVoiceComment.title() },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                QuickVoiceComment.title(),
                style = MaterialTheme.typography.titleMedium,
                color = c.text,
                modifier = Modifier.testTag("quickvoice-title"),
            )
            LtrText(
                text = QuickVoiceComment.formatTime(seconds),
                style = MaterialTheme.typography.headlineSmall,
                color = c.goldText,
                modifier = Modifier.testTag("quickvoice-time"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!recording) {
                    MicButton(tag = "quickvoice-mic", enabled = !sending, desc = QuickVoiceComment.title(), onClick = onMic)
                } else {
                    MicButton(
                        tag = "quickvoice-trash",
                        enabled = !sending,
                        desc = "إلغاء التسجيل",
                        background = c.surface2,
                        onClick = onCancel,
                    )
                    MicButton(tag = "quickvoice-send", enabled = !sending, desc = "إرسال التعليق الصوتي", onClick = onSend)
                }
            }
            Text(
                QuickVoiceComment.note(recording, sending),
                color = c.muted,
                fontSize = 12.sp,
                modifier = Modifier.testTag("quickvoice-note"),
            )
        }
    }
}

@Composable
private fun MicButton(
    tag: String,
    enabled: Boolean,
    desc: String,
    background: androidx.compose.ui.graphics.Color? = null,
    onClick: () -> Unit,
) {
    val c = LocalWanasColors.current
    Box(
        modifier = Modifier
            .size(64.dp)
            .background(background ?: c.gold, CircleShape)
            .clickable(enabled = enabled) { onClick() }
            .testTag(tag)
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (tag == "quickvoice-trash") "✕" else if (tag == "quickvoice-send") "➤" else "🎙",
            color = c.background,
            fontSize = 24.sp,
        )
    }
}

/** غلاف بيملأ الشاشة بخلفية معتمة — بيتنادى من الكارت وقت الضغطة الطويلة. */
@Composable
fun QuickVoiceCommentHost(
    recording: Boolean,
    seconds: Int,
    sending: Boolean,
    onMic: () -> Unit = {},
    onSend: () -> Unit = {},
    onCancel: () -> Unit = {},
) {
    Box(Modifier.fillMaxSize()) {
        QuickVoiceCommentSheet(recording, seconds, sending, onMic, onSend, onCancel)
    }
}
