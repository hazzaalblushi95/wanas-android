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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.asImageBitmap
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class AiTurn(
    val mine: Boolean,
    val text: String,
    val image: android.graphics.Bitmap? = null,
    val video: String? = null,
)

/** مساعد ونس — بيستخدم دالة ai-chat اللي على السيرفر (نفس اللي التطبيق الحالي بيستخدمها). */
@Composable
fun AssistantScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    var turns by remember { mutableStateOf(listOf<AiTurn>()) }
    var draft by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var imageMode by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    fun send() {
        val text = draft.trim()
        if (text.isEmpty() || busy) return
        draft = ""
        error = null
        turns = turns + AiTurn(true, text)
        busy = true
        val wantImage = imageMode
        scope.launch {
            if (wantImage) {
                val img = withContext(Dispatchers.IO) { client.aiImage(text) }
                busy = false
                if (img == null) {
                    error = "مقدرتش أعمل الصورة دلوقتي، جرّب وصف تاني"
                } else {
                    val bytes = android.util.Base64.decode(img.second, android.util.Base64.DEFAULT)
                    val bmp = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    android.util.Log.i("WanasAi", "image decoded bytes=${bytes.size} bitmap=${bmp?.width}x${bmp?.height}")
                    turns = turns + AiTurn(false, "اتفضل الصورة", bmp)
                }
                return@launch
            }
            val history = turns.map { if (it.mine) "user" to it.text else "assistant" to it.text }
            val reply = withContext(Dispatchers.IO) { client.aiChat(history) }
            busy = false
            if (reply == null) {
                error = "المساعد مش متاح دلوقتي، جرّب تاني"
            } else {
                turns = turns + AiTurn(false, reply)
            }
        }
    }

    LaunchedEffect(turns.size) {
        if (turns.isNotEmpty()) listState.animateScrollToItem(turns.size - 1)
    }

    Column(modifier = Modifier.fillMaxSize().semantics { contentDescription = "مساعد ونس" }) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                Lang.t("common.back"),
                style = MaterialTheme.typography.bodySmall,
                color = c.goldText,
                modifier = Modifier
                    .background(c.surface2, RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .semantics { contentDescription = "رجوع من المساعد" },
            )
            Spacer(Modifier.width(10.dp))
            Text("مساعد ونس", style = MaterialTheme.typography.titleMedium, color = c.text)
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.border))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (turns.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text("\u2728", fontSize = 30.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "اسألني أي حاجة — ونساعدك تكتب بوست، تلخّص كلام، أو تفكّر بفكرة",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.muted,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    items(turns.size) { i ->
                        val t = turns[i]
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = if (t.mine) Arrangement.Start else Arrangement.End,
                        ) {
                            if (t.video != null) {
                                // بند ٢٩: فيديو في فقاعة المساعد — نفس مشغّل RN (عناصر تحكم النظام، contain)
                                Box(Modifier.testTag("assistant-video")) {
                                    ChatVideoView(url = t.video)
                                }
                                return@Row
                            }
                            if (t.image != null) {
                                androidx.compose.foundation.Image(
                                    bitmap = t.image.asImageBitmap(),
                                    contentDescription = "صورة من المساعد",
                                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth(0.8f)
                                        .background(c.surface2, RoundedCornerShape(14.dp)),
                                )
                                return@Row
                            }
                            Text(
                                t.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (t.mine) c.goldText else c.text,
                                modifier = Modifier
                                    .background(if (t.mine) c.goldSoft else c.surface2, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
        if (error != null) {
            Text(
                error!!,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).semantics { contentDescription = "خطأ المساعد" },
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium,
                placeholder = { Text("اكتب سؤالك…", style = MaterialTheme.typography.bodySmall, color = c.muted) },
                keyboardOptions = KeyboardOptions.Default,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .semantics { contentDescription = "سؤال للمساعد" },
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .width(48.dp)
                    .background(if (imageMode) c.gold else c.surface2, RoundedCornerShape(999.dp))
                    .clickable { imageMode = !imageMode }
                    .semantics { contentDescription = "وضع الصور" },
                contentAlignment = Alignment.Center,
            ) {
                Text("\uD83D\uDDBC", fontSize = 17.sp)
            }
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .width(64.dp)
                    .background(c.gold, RoundedCornerShape(999.dp))
                    .clickable(enabled = !busy) { send() }
                    .semantics { contentDescription = "ابعت للمساعد" },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (busy) "…" else "ابعت",
                    style = MaterialTheme.typography.titleSmall,
                    color = c.background,
                )
            }
        }
    }
}
