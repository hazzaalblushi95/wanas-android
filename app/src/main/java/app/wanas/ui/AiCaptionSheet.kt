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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.wanas.data.AiCaption
import kotlinx.coroutines.launch

/**
 * شيت «اكتبلي كابشن» — نسخة Compose من `AiCaptionModal` في `rn/components/ai-caption.tsx`.
 *
 * نفس السلوك: عنوان، خانة موضوع (فاضية = بيستخدم كلام المنشور [seed])، ٥ شرائح نبرة،
 * زرار «اكتبلي»/«غيّرهم»، رسالة خطأ واحدة، ولحد ٣ اقتراحات — والضغط على واحد بيرجّعه.
 * [generate] بيتحقن من برّه (في الشاشة بيستخدم `ai-chat`)، فالاختبار بيقيس الشيت من غير شبكة.
 */
@Composable
fun AiCaptionSheet(
    visible: Boolean,
    seed: String,
    onClose: () -> Unit,
    onPick: (String) -> Unit,
    generate: suspend (String) -> String?,
) {
    if (!visible) return
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var tone by remember { mutableStateOf(AiCaption.DEFAULT_TONE) }
    var topic by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var opts by remember { mutableStateOf<List<String>>(emptyList()) }
    var err by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x8C000000))
                .clickable { onClose() }
                .testTag("ai-caption-backdrop"),
            contentAlignment = Alignment.BottomCenter,
        ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(c.background)
                .padding(16.dp)
                .testTag("ai-caption"),
        ) {
            Text("اكتبلي كابشن", style = MaterialTheme.typography.titleMedium, color = c.text)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it },
                placeholder = {
                    Text(
                        if (seed.isNotBlank()) "هنستخدم كلام المنشور، أو اكتب فكرة تانية" else "المنشور عن إيه؟",
                        color = c.muted,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai-caption-topic"),
                minLines = 2,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                AiCaption.TONES.forEach { t ->
                    val on = tone == t.key
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (on) c.gold else c.surface2)
                            .clickable { tone = t.key }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .semantics { contentDescription = "نبرة " + t.label }
                            .testTag("ai-tone-" + t.key),
                    ) {
                        Text(t.label, style = MaterialTheme.typography.labelMedium, color = if (on) c.background else c.text)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (busy) c.surface2 else c.gold)
                    .clickable(enabled = !busy) {
                        val about = topic.ifBlank { seed }.trim()
                        if (about.isEmpty()) {
                            err = "اكتب فكرة أو كلمتين عن المنشور الأول."
                        } else {
                            busy = true
                            err = null
                            opts = emptyList()
                            scope.launch {
                                val reply = runCatching { generate(AiCaption.prompt(tone, about)) }.getOrNull()
                                if (reply == null) {
                                    err = "الكاتب مش متاح دلوقتي. جرّب بعد شوية."
                                } else {
                                    opts = AiCaption.parse(reply)
                                }
                                busy = false
                            }
                        }
                    }
                    .padding(horizontal = 18.dp, vertical = 10.dp)
                    .semantics { contentDescription = "اكتبلي" }
                    .testTag("ai-caption-go"),
            ) {
                Text(
                    if (opts.isNotEmpty()) "غيّرهم" else "اكتبلي",
                    style = MaterialTheme.typography.labelLarge,
                    color = c.background,
                )
            }
            err?.let {
                Spacer(Modifier.height(8.dp))
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.goldText,
                    modifier = Modifier.testTag("ai-caption-err"),
                )
            }
            if (opts.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Column(
                    Modifier
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    opts.forEachIndexed { i, o ->
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(c.surface2)
                                .clickable { onPick(o) }
                                .padding(12.dp)
                                .testTag("ai-caption-opt-$i"),
                        ) {
                            Text(o, style = MaterialTheme.typography.bodyMedium, color = c.text)
                        }
                    }
                }
            }
        }
    }
}
}

/**
 * شيب «كابشن ذكي» + الشيت بتاعه — الحاجة اللي شيت الكتابة بيستخدمها فعلاً.
 * الشيب بيفتح الشيت، والاختيار بيرجع النص لصاحب الشيب.
 */
@Composable
fun AiCaptionChip(
    currentText: String,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
    generate: suspend (String) -> String?,
    enabled: Boolean = true,
    onVisibilityChange: (Boolean) -> Unit = {},
) {
    val c = LocalWanasColors.current
    var open by remember { mutableStateOf(false) }
    Box(
        modifier
            .clip(RoundedCornerShape(999.dp))
            .background(c.surface2)
            .clickable(enabled = enabled) {
                open = true
                onVisibilityChange(true)
            }
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .semantics { contentDescription = "اكتبلي كابشن" }
            .testTag("composer-ai-caption"),
    ) {
        Text("كابشن ذكي", style = MaterialTheme.typography.labelLarge, color = c.goldText)
    }
    AiCaptionSheet(
        visible = open,
        seed = currentText,
        onClose = {
            open = false
            onVisibilityChange(false)
        },
        onPick = {
            open = false
            onVisibilityChange(false)
            onPick(it)
        },
        generate = generate,
    )
}
