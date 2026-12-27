package app.wanas.ui.pkg_b

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.StampRow
import app.wanas.data.StickerRow
import app.wanas.data.SupabaseClient
import app.wanas.ui.LocalWanasColors
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * `/stickers` — ملصقات ونس من جدول `stickers` (قراءة من `stickers()`، وإضافة بـ`createSticker`).
 * الصورة بتترفع في `dm-media` بنفس مسار رفع المحادثات (`uploadDmMedia`) وبعدين بيتسجل
 * مسارها في الصف — مفيش أي ضغط للصورة.
 */
@Composable
fun StickersScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    val appCtx = LocalContext.current.applicationContext
    var rows by remember { mutableStateOf<List<StickerRow>?>(null) }
    var urls by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var label by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }

    fun load() {
        scope.launch {
            val list = withContext(Dispatchers.IO) { client.stickers() }
            rows = list
            val paths = list.map { it.imagePath }.filter { !it.startsWith("http") }
            if (paths.isNotEmpty()) {
                urls = withContext(Dispatchers.IO) { client.signedMedia(paths) }
            }
            android.util.Log.i("WanasStickersB", "STICKERS_LOAD count=" + list.size)
        }
    }
    LaunchedEffect(Unit) { load() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        note = null
        scope.launch {
            val mime = withContext(Dispatchers.IO) { appCtx.contentResolver.getType(uri) } ?: "image/png"
            val ext = when {
                mime.contains("png") -> "png"
                mime.contains("webp") -> "webp"
                else -> "png"
            }
            val bytes = withContext(Dispatchers.IO) {
                appCtx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            if (bytes == null) {
                busy = false
                note = "مقدرتش أقرا الصورة — جرّب تختارها تاني."
                return@launch
            }
            val ref = withContext(Dispatchers.IO) { client.uploadDmMedia(bytes, ext, mime) }
            val ok = if (ref == null) false else {
                withContext(Dispatchers.IO) { client.createSticker(label.trim().ifEmpty { null }, ref) }
            }
            busy = false
            note = if (ok) "الملصق اتضاف." else "إضافة الملصق ماحصلتش — جرّب تاني."
            android.util.Log.i("WanasStickersB", "STICKER_CREATE ok=" + ok + " ref=" + ref)
            if (ok) {
                label = ""
                load()
            }
        }
    }

    BScreen(
        title = "ملصقات ونس",
        backDesc = "رجوع من الملصقات",
        onBack = onBack,
        actions = {
            Text(
                text = if (busy) "بنرفع…" else "ضيف ملصق",
                style = MaterialTheme.typography.labelLarge,
                color = if (busy) c.muted else c.background,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (busy) c.surface2 else c.gold)
                    .clickable(enabled = !busy) {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .semantics { contentDescription = "ضيف ملصق" },
            )
        },
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp).semantics { contentDescription = "شاشة الملصقات" }) {
            OutlinedTextField(
                value = label,
                onValueChange = { if (it.length <= 30) label = it },
                placeholder = { Text("اسم الملصق (اختياري)", style = MaterialTheme.typography.bodySmall, color = c.muted) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                textStyle = MaterialTheme.typography.bodySmall,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = c.surface2,
                    unfocusedContainerColor = c.surface2,
                    focusedTextColor = c.text,
                    unfocusedTextColor = c.text,
                    focusedIndicatorColor = c.gold,
                    unfocusedIndicatorColor = c.border,
                    cursorColor = c.gold,
                ),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "اسم الملصق" },
            )
            val n = note
            if (n != null) {
                Text(
                    text = n,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.goldText,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            val list = rows
            when {
                list == null -> BState(StringsB.s("common.loading"), "الملصقات بتتحمّل")
                list.isEmpty() -> BState("لسه مفيش ملصقات — ضيف أول واحد.", "مفيش ملصقات")
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(list, key = { it.id }) { s ->
                        Column(
                            modifier = Modifier.semantics {
                                contentDescription = "ملصق " + (s.label ?: "من غير اسم")
                            },
                        ) {
                            val url = urls[s.imagePath] ?: s.imagePath
                            AsyncImage(
                                model = url,
                                contentDescription = s.label ?: "ملصق",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(c.surface),
                            )
                            val l = s.label
                            if (!l.isNullOrBlank()) {
                                Text(
                                    text = l,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.muted,
                                    modifier = Modifier.padding(top = 3.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * `/stamps` — طوابع ونس من جدول `stamps` (`stamps()` / `createStamp`).
 * الطابع ليه صورة وصوت اختياري، وبيتسجل باسمه وباكته.
 */
@Composable
fun StampsScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    val appCtx = LocalContext.current.applicationContext
    var rows by remember { mutableStateOf<List<StampRow>?>(null) }
    var name by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }

    fun load() {
        scope.launch {
            val list = withContext(Dispatchers.IO) { client.stamps() }
            rows = list
            android.util.Log.i("WanasStampsB", "STAMPS_LOAD count=" + list.size)
        }
    }
    LaunchedEffect(Unit) { load() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        note = null
        scope.launch {
            val mime = withContext(Dispatchers.IO) { appCtx.contentResolver.getType(uri) } ?: "image/png"
            val ext = if (mime.contains("webp")) "webp" else "png"
            val bytes = withContext(Dispatchers.IO) {
                appCtx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            if (bytes == null) {
                busy = false
                note = "مقدرتش أقرا الصورة — جرّب تختارها تاني."
                return@launch
            }
            val ref = withContext(Dispatchers.IO) { client.uploadDmMedia(bytes, ext, mime) }
            val ok = if (ref == null) false else {
                withContext(Dispatchers.IO) {
                    client.createStamp(name.trim().ifEmpty { "طابع" }, ref, pack = "mine", isPublic = false)
                }
            }
            busy = false
            note = if (ok) "الطابع اتضاف." else "إضافة الطابع ماحصلتش — جرّب تاني."
            android.util.Log.i("WanasStampsB", "STAMP_CREATE ok=" + ok + " ref=" + ref)
            if (ok) {
                name = ""
                load()
            }
        }
    }

    BScreen(
        title = "طوابع ونس",
        backDesc = "رجوع من الطوابع",
        onBack = onBack,
        actions = {
            Text(
                text = if (busy) "بنرفع…" else "ضيف طابع",
                style = MaterialTheme.typography.labelLarge,
                color = if (busy) c.muted else c.background,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (busy) c.surface2 else c.gold)
                    .clickable(enabled = !busy) {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .semantics { contentDescription = "ضيف طابع" },
            )
        },
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp).semantics { contentDescription = "شاشة الطوابع" }) {
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 30) name = it },
                placeholder = { Text("اسم الطابع", style = MaterialTheme.typography.bodySmall, color = c.muted) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                textStyle = MaterialTheme.typography.bodySmall,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = c.surface2,
                    unfocusedContainerColor = c.surface2,
                    focusedTextColor = c.text,
                    unfocusedTextColor = c.text,
                    focusedIndicatorColor = c.gold,
                    unfocusedIndicatorColor = c.border,
                    cursorColor = c.gold,
                ),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "اسم الطابع" },
            )
            val n = note
            if (n != null) {
                Text(text = n, style = MaterialTheme.typography.bodySmall, color = c.goldText, modifier = Modifier.padding(top = 6.dp))
            }
            Spacer(Modifier.height(10.dp))
            val list = rows
            when {
                list == null -> BState(StringsB.s("common.loading"), "الطوابع بتتحمّل")
                list.isEmpty() -> BState("لسه مفيش طوابع — ضيف أول واحد.", "مفيش طوابع")
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(list, key = { it.id }) { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(c.surface)
                                .padding(10.dp)
                                .semantics { contentDescription = "طابع " + s.name },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AsyncImage(
                                model = s.imageUrl,
                                contentDescription = s.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.width(52.dp).height(52.dp).clip(RoundedCornerShape(12.dp)),
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(text = s.name, style = MaterialTheme.typography.bodyMedium, color = c.text)
                                val sound = s.soundUrl
                                Text(
                                    text = if (sound.isNullOrBlank()) "من غير صوت" else "فيه صوت",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.muted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
