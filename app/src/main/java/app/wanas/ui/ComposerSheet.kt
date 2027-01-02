package app.wanas.ui

import android.net.Uri
import android.os.Handler
import android.os.Looper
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import app.wanas.data.StoryEffects
import app.wanas.data.toMusicJson
import app.wanas.ui.icons.IonIcon
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.PostMedia
import app.wanas.data.SupabaseClient
import app.wanas.data.UploadQueue
import app.wanas.data.VideoPrep
import java.io.File
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * كتابة بوست جديد — نص + ميديا (لغاية ٢٠ صورة/فيديو)، والنشر بيمشي على الطابور
 * في الحالتين: نجح = البوست ظهر، فشل = البوست والميديا بيتحفظوا وينشروا لوحدهم.
 *
 * ممنوع أي ضغط أو تصغير: الملف بينتسخ بالبايت لمكان دائم جوه التطبيق، واللي بيترفع
 * هو نفسه اللي المستخدم اختاره.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComposerSheet(
    client: SupabaseClient,
    onClose: () -> Unit,
    onPosted: () -> Unit,
    sharedPost: app.wanas.data.FeedPost? = null,
    /** ريميكس: الفيديو الأصلي وهاندل صاحبه — النشر بيربط بالأصل وبيكتب الكريدت (من غير تركيب). */
    remixOf: String? = null,
    remixHandle: String? = null,
    /** حقن للاختبار: مولّد الكابشن. الافتراضي بيروح لدالة ai-chat على السيرفر. */
    aiGenerate: (suspend (String) -> String?)? = null,
) {
    // موسيقى المنشور — نفس MusicPicker/MusicChip في RN
    var music by remember { mutableStateOf<app.wanas.data.MusicMeta?>(null) }
    var musicOpen by remember { mutableStateOf(false) }
    // «بيحس إنه …» — نفس feelings-sheet في RN
    var feeling by remember { mutableStateOf<String?>(null) }
    var feelingsOpen by remember { mutableStateOf(false) }
    // فلتر الميديا — نفس media-filters في RN (المعاينة بـfx-canvas)
    var mediaFilter by remember { mutableStateOf("") }
    var filterStrength by remember { mutableFloatStateOf(1f) }
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    Box(Modifier.fillMaxSize()) {
    var text by remember { mutableStateOf("") }
    // بند ٦٠: اقتراحات المنشن — بتظهر بعد @ وتتفلتر بالكلمة
    var mentionUsers by remember { mutableStateOf<List<app.wanas.data.MentionUser>>(emptyList()) }
    var mentionLoading by remember { mutableStateOf(false) }
    var mentionLetter by remember { mutableStateOf<String?>(null) }
    val mentionQuery = app.wanas.data.Mentions.activeQuery(text)
    val mentionVisible = mentionQuery != null
    LaunchedEffect(mentionQuery, mentionLetter) {
        if (mentionQuery == null) {
            mentionUsers = emptyList()
            return@LaunchedEffect
        }
        val needle = if (mentionQuery.isNotEmpty()) mentionQuery else (mentionLetter ?: "")
        if (needle.isEmpty()) {
            mentionUsers = emptyList()
            return@LaunchedEffect
        }
        mentionLoading = true
        kotlinx.coroutines.delay(app.wanas.data.Mentions.DEBOUNCE_MS)
        mentionUsers = withContext(Dispatchers.IO) { client.searchMentions(needle) }
        mentionLoading = false
    }
    var busy by remember { mutableStateOf(false) }
    // بند ٧٨: استوديو قوالب الكتابة — البطاقة بتتحوّل PNG وتتضاف كميديا للمنشور
    var templatesOpen by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var picked by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var progress by remember { mutableIntStateOf(-1) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(PostMedia.MAX),
    ) { uris ->
        if (uris.isNotEmpty()) picked = (picked + uris).take(PostMedia.MAX)
    }

    if (templatesOpen) {
        app.wanas.ui.TemplateStudio(
            visible = true,
            initialText = text,
            onClose = { templatesOpen = false },
            onUse = { t, spec ->
                text = t
                scope.launch {
                    val file = withContext(Dispatchers.IO) {
                        app.wanas.data.PostTemplates.saveCard(context, t, spec)
                    }
                    if (file == null) {
                        error = "مقدرناش نحوّل القالب لصورة. جرّب تاني أو قصّر النص."
                        android.util.Log.i("WanasTemplates", "TEMPLATES_WIRED ok=false")
                    } else {
                        picked = (picked + android.net.Uri.fromFile(file)).take(PostMedia.MAX)
                        templatesOpen = false
                        android.util.Log.i("WanasTemplates", "TEMPLATES_WIRED ok=true media=" + picked.size)
                    }
                }
            },
        )
        return
    }

    ModalBottomSheet(
        onDismissRequest = onClose,
        containerColor = LocalWanasColors.current.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .semantics { contentDescription = "شيت كتابة بوست" },
        ) {
            Text("بوست جديد", style = MaterialTheme.typography.titleMedium, color = c.text)
            if (remixOf != null) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.surface2)
                        .padding(10.dp)
                        .testTag("composer-remix-banner")
                        .semantics { contentDescription = app.wanas.data.Remix.credit(remixHandle) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = app.wanas.data.Remix.credit(remixHandle),
                        style = MaterialTheme.typography.labelLarge,
                        color = c.goldText,
                    )
                }
            }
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
            // بند ٦٠: اقتراحات المنشن تحت خانة النص
            if (mentionVisible) {
                Spacer(Modifier.height(8.dp))
                MentionSuggest(
                    query = mentionQuery.orEmpty(),
                    visible = true,
                    users = mentionUsers,
                    loading = mentionLoading,
                    onLetter = { mentionLetter = it },
                    onPick = { u ->
                        text = app.wanas.data.Mentions.applyMention(text, u)
                        mentionUsers = emptyList()
                        mentionLetter = null
                        android.util.Log.i("WanasMentions", "MENTION_PICK @" + u.username)
                    },
                )
            }
            if (picked.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = "ميديا مرفقة " + picked.size },
                ) {
                    itemsIndexed(picked) { idx, uri ->
                        Box(modifier = Modifier.size(78.dp)) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "ميديا " + (idx + 1),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(78.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(c.surface2),
                            )
                            Text(
                                "×",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.text,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .background(c.surface2, RoundedCornerShape(999.dp))
                                    .clickable { picked = picked.filterIndexed { i, _ -> i != idx } }
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                                    .semantics { contentDescription = "شيل ميديا " + (idx + 1) },
                            )
                        }
                    }
                }
                Text(
                    picked.size.toString() + "/" + PostMedia.MAX + " · بتترفع بجودتها الأصلية زي ما هي",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            error?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = c.goldText)
            }
            if (progress >= 0) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "بنرفع… " + progress + "%",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.goldText,
                    modifier = Modifier.semantics { contentDescription = "نسبة الرفع " + progress },
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(c.surface2)
                        .clickable(enabled = !busy && picked.size < PostMedia.MAX) {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .semantics { contentDescription = "أرفق ميديا" },
                ) {
                    Text("ميديا", style = MaterialTheme.typography.labelLarge, color = c.text)
                }
                Spacer(Modifier.size(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(c.surface2)
                        .clickable(enabled = !busy && picked.size < PostMedia.MAX) { templatesOpen = true }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("composer-templates")
                        .semantics { contentDescription = "قوالب كتابة" },
                ) {
                    Text("قوالب كتابة", style = MaterialTheme.typography.labelLarge, color = c.text)
                }
                Spacer(Modifier.size(8.dp))
                AiCaptionChip(
                    currentText = text,
                    onPick = { text = it },
                    enabled = !busy,
                    generate = aiGenerate ?: { prompt ->
                        withContext(Dispatchers.IO) { client.aiChat(listOf("user" to prompt)) }
                    },
                )
                Spacer(Modifier.weight(1f))
                val canPost = text.isNotBlank() || picked.isNotEmpty() || sharedPost != null
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (!canPost || busy) c.surface2 else c.gold)
                        .clickable(enabled = canPost && !busy) {
                            busy = true
                            error = null
                            progress = -1
                            scope.launch {
                                // زي RN: لو الكابشن فاضي والبوست ريميكس، الكريدت هو الكابشن
                                val body = text.trim().ifEmpty {
                                    if (remixOf != null) app.wanas.data.Remix.credit(remixHandle) else ""
                                }
                                val itemId = "up-" + System.currentTimeMillis()
                                // الملفات بتنتسخ بالبايت لمكان دائم قبل أي محاولة رفع
                                val inputs = withContext(Dispatchers.IO) {
                                    picked.mapIndexedNotNull { i, uri ->
                                        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                                        val name = "media." + mime.substringAfterLast('/').replace("jpeg", "jpg")
                                        UploadQueue.importUri(context, uri, itemId, i, mime, name)
                                    }
                                }
                                // بند ٢٨٣: نسخ 720/480 + غلاف للفيديو — الأصل بيتفضل زي ما هو.
                                // أي فشل هنا مش بيمنع النشر: بنكمّل بالأصل.
                                val prepared = withContext(Dispatchers.IO) {
                                    inputs.map { m ->
                                        if (m.kind != "video") m else {
                                            val dir = File(UploadQueue.queueDir(context), itemId + "-rd")
                                            val p = VideoPrep.prepare(context, m.localPath, dir)
                                            if (p.isEmpty) m else m.copy(renditions = p.renditions, cover = p.cover)
                                        }
                                    }
                                }
                                if (inputs.size != picked.size) {
                                    busy = false
                                    error = "فيه ملف مقدرتش أقراه — جرّب تختاره تاني."
                                    return@launch
                                }
                                withContext(Dispatchers.IO) {
                                    UploadQueue.enqueue(
                                        context,
                                        // «بيحس إنه …» زي RN: بادئة على نص المنشور
                                        feeling?.let { "— بيحس إنه " + it + " —\n" + body.trim() } ?: body,
                                        sharedPost?.id,
                                        prepared,
                                        itemId,
                                        remix = remixOf?.let { app.wanas.data.Remix.music(it, remixHandle) },
                                        track = music?.toMusicJson(),
                                        filter = mediaFilter.ifEmpty { null },
                                        strength = filterStrength,
                                    )
                                    // الرفع في الخلفية بياخد الطابور لو المستخدم قفل التطبيق
                                    app.wanas.data.UploadScheduler.schedule(context)
                                }
                                // بنحاول على طول؛ لو فشل، البوست والميديا بيفضلوا في الطابور
                                val drained = withContext(Dispatchers.IO) {
                                    UploadQueue.drain(context, client) { p ->
                                        Handler(Looper.getMainLooper()).post { progress = p }
                                    }
                                }
                                busy = false
                                progress = -1
                                if (drained >= 1) {
                                    app.wanas.sound.UiSounds.play(
                                        context,
                                        app.wanas.sound.UiSounds.Name.Publish,
                                    )
                                    onPosted()
                                } else {
                                    error = if (picked.isEmpty()) {
                                        "النشر ماحصلش — البوست في الطابور وهينشر لوحده لما النت يرجع."
                                    } else {
                                        "النشر ماحصلش — البوست وميدياه في الطابور وهيرفعوا لوحدهم لما النت يرجع."
                                    }
                                }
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
            // فلتر الميديا لصورة واحدة — معاينة حقيقية بالمؤثّر
            val firstImage = picked.firstOrNull()
                ?.takeIf { (context.contentResolver.getType(it) ?: "").startsWith("image") }
            if (firstImage != null && picked.size == 1) {
                val bmp = remember(firstImage) {
                    runCatching {
                        context.contentResolver.openInputStream(firstImage)?.use {
                            android.graphics.BitmapFactory.decodeStream(it)
                        }
                    }.getOrNull()
                }
                Spacer(Modifier.height(10.dp))
                MediaFilterStrip(
                    bitmap = bmp,
                    selected = mediaFilter.ifEmpty { StoryEffects.EFFECTS.first().key },
                    strength = filterStrength,
                    onSelect = { mediaFilter = it },
                    onStrength = { filterStrength = it },
                )
            }
            Spacer(Modifier.height(10.dp))
            // الموسيقى: زر «موسيقى» + الشريط المختار (زي RN)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.surface2)
                        .clickable { musicOpen = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("composer-music")
                        .semantics { contentDescription = "موسيقى" },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
                    ) {
                        IonIcon("musical-notes-outline", size = 18.dp, tint = c.goldText)
                        Text(
                            music?.title?.take(16) ?: "موسيقى",
                            color = c.goldText,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.surface2)
                        .clickable { feelingsOpen = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("composer-feeling")
                        .semantics { contentDescription = "شعور" },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
                    ) {
                        IonIcon("happy-outline", size = 18.dp, tint = c.goldText)
                        Text(
                            feeling?.let { "بيحس إنه " + it } ?: "شعور",
                            color = c.goldText,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                music?.let { m ->
                    MusicChip(m, compact = true)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clickable { music = null }
                            .semantics { contentDescription = "شيل الموسيقى" },
                        contentAlignment = Alignment.Center,
                    ) {
                        IonIcon("close-circle-outline", size = 18.dp, tint = c.muted)
                    }
                }
            }
            FeelingsSheet(visible = feelingsOpen, onClose = { feelingsOpen = false }, onSelect = { feeling = it })
            MusicPicker(visible = musicOpen, onClose = { musicOpen = false }, onPick = {
                music = it
                musicOpen = false
            })
            Spacer(Modifier.height(18.dp))
        }
    }
    }
}
