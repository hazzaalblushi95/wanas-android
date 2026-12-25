package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import app.wanas.data.SupabaseClient
import app.wanas.data.UploadQueue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** كتابة بوست جديد — كتابة حقيقية في posts، وبعدها الموجز بيتحدّث. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComposerSheet(
    client: SupabaseClient,
    onClose: () -> Unit,
    onPosted: () -> Unit,
    sharedPost: app.wanas.data.FeedPost? = null,
) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    var text by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onClose) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .semantics { contentDescription = "شيت كتابة بوست" },
        ) {
            Text("بوست جديد", style = MaterialTheme.typography.titleMedium, color = c.text)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = {
                    Text("هتونسنا في إيه؟", style = MaterialTheme.typography.bodyMedium, color = c.muted)
                },
                shape = RoundedCornerShape(18.dp),
                textStyle = MaterialTheme.typography.bodyMedium,
                minLines = 3,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = c.surface2,
                    unfocusedContainerColor = c.surface2,
                    focusedTextColor = c.text,
                    unfocusedTextColor = c.text,
                    focusedIndicatorColor = c.gold,
                    unfocusedIndicatorColor = c.border,
                    cursorColor = c.gold,
                ),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "نص البوست" },
            )
            error?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = c.goldText)
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (text.isBlank() || busy) c.surface2 else c.gold)
                        .clickable(enabled = text.isNotBlank() && !busy) {
                            busy = true
                            error = null
                            scope.launch {
                                val ctx = context
                                val offline = withContext(Dispatchers.IO) { !UploadQueue.isOnline(ctx) }
                                if (offline) {
                                    // مفيش نت: البوست بيتحفظ في الطابور وبيطلع لوحده لما النت يرجع
                                    withContext(Dispatchers.IO) { UploadQueue.enqueue(ctx, text.trim(), sharedPost?.id) }
                                    busy = false
                                    error = "النت واقف — البوست في الطابور وهينشر لوحده لما يرجع."
                                    return@launch
                                }
                                val ok = withContext(Dispatchers.IO) { client.createPost(text.trim(), sharedPost?.id) }
                                if (!ok) {
                                    val queued = withContext(Dispatchers.IO) {
                                        if (!UploadQueue.isOnline(ctx)) {
                                            UploadQueue.enqueue(ctx, text.trim(), sharedPost?.id)
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                    busy = false
                                    if (queued) error = "النت قطع — البوست في الطابور وهينشر لوحده." else error = "النشر ماحصلش. جرّب تاني."
                                    return@launch
                                }
                                busy = false
                                onPosted()
                            }
                        }
                        .padding(horizontal = 22.dp, vertical = 10.dp)
                        .semantics { contentDescription = "نشر البوست" },
                ) {
                    Text(
                        if (busy) "بننشر…" else "انشر",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.background,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}
