package app.wanas.ui.pkg_b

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.PostMedia
import app.wanas.data.SupabaseClient
import app.wanas.data.UploadQueue
import app.wanas.data.UploadScheduler
import app.wanas.data.VideoPrep
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.arNum
import coil.compose.AsyncImage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * `/post/new` — كتابة بوست جديد كشاشة كاملة (مش شيت): نص + لحد ٢٠ صورة/فيديو.
 *
 * النشر بيمشي على نفس طابور الرفع بتاع التطبيق (`UploadQueue` + `UploadScheduler`):
 * نجح = البوست ظهر، فشل = البوست وميديته محفوظين وينشروا لوحدهم لما النت يرجع.
 * ممنوع أي ضغط أو تصغير: الملف بينتسخ بالبايت زي ما هو، واللي بيترفع هو اللي اتختار.
 */
@Composable
fun PostNewScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    val appCtx = LocalContext.current.applicationContext
    var text by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var progress by remember { mutableIntStateOf(-1) }
    var note by remember { mutableStateOf<String?>(null) }
    var posted by remember { mutableStateOf(false) }
    // بند ٢٣: «مين يشوف» — ناس معيّنين + اختفاء البوست
    var audienceOpen by remember { mutableStateOf(false) }
    var audienceIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var expiry by remember { mutableStateOf(app.wanas.data.Expiry.none) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(PostMedia.MAX),
    ) { uris ->
        if (uris.isNotEmpty()) picked = (picked + uris).take(PostMedia.MAX)
        android.util.Log.i("WanasPostB", "POST_NEW picked=" + picked.size)
    }


    Box(Modifier.fillMaxSize()) {
    BScreen(
        title = StringsB.s("newPost.title"),
        backDesc = "رجوع من كتابة بوست",
        onBack = onBack,
        actions = {
            Text(
                text = if (busy) StringsB.s("newPost.publishing") else StringsB.s("newPost.publish"),
                style = MaterialTheme.typography.labelLarge,
                color = if (busy) c.muted else c.background,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (busy) c.surface2 else c.gold)
                    .clickable(enabled = !busy) {
                        if (text.isBlank() && picked.isEmpty()) {
                            note = StringsB.s("newPost.empty")
                            return@clickable
                        }
                        busy = true
                        note = null
                        progress = -1
                        scope.launch {
                            val body = text.trim()
                            val itemId = "up-" + System.currentTimeMillis()
                            // الملفات بتنتسخ بالبايت لمكان دائم قبل أي محاولة رفع
                            val inputs = withContext(Dispatchers.IO) {
                                picked.mapIndexedNotNull { i, uri ->
                                    val mime = appCtx.contentResolver.getType(uri) ?: "image/jpeg"
                                    val ext = mime.substringAfterLast('/').replace("jpeg", "jpg")
                                    UploadQueue.importUri(appCtx, uri, itemId, i, mime, "media.$ext")
                                }
                            }
                            if (inputs.size != picked.size) {
                                busy = false
                                note = StringsB.s("newPost.readFailed")
                                android.util.Log.e("WanasPostB", "POST_NEW import failed " + inputs.size + "/" + picked.size)
                                return@launch
                            }
                            // نسخ 720/480 + غلاف للفيديو — الأصل بيفضل زي ما هو، والفشل مش بيمنع النشر
                            val prepared = withContext(Dispatchers.IO) {
                                inputs.map { m ->
                                    if (m.kind != "video") m else {
                                        val dir = File(UploadQueue.queueDir(appCtx), itemId + "-rd")
                                        val p = VideoPrep.prepare(appCtx, m.localPath, dir)
                                        if (p.renditions.isEmpty() && p.cover == null) m
                                        else m.copy(renditions = p.renditions, cover = p.cover)
                                    }
                                }
                            }
                            withContext(Dispatchers.IO) {
                                UploadQueue.enqueue(
                                    appCtx,
                                    body,
                                    null,
                                    prepared,
                                    itemId,
                                    audience = audienceIds,
                                    expiresAt = app.wanas.data.AudiencePicker.expiryToIso(
                                        System.currentTimeMillis(),
                                        expiry,
                                    ),
                                )
                                UploadScheduler.schedule(appCtx)
                            }
                            val drained = withContext(Dispatchers.IO) {
                                UploadQueue.drain(appCtx, client) { p ->
                                    Handler(Looper.getMainLooper()).post { progress = p }
                                }
                            }
                            busy = false
                            progress = -1
                            android.util.Log.i(
                                "WanasPostB",
                                "POST_NEW publish drained=" + drained + " bodyLen=" + body.length + " media=" + prepared.size,
                            )
                            if (drained >= 1) {
                                posted = true
                                note = StringsB.s("newPost.done")
                                onBack()
                            } else {
                                note = StringsB.s("newPost.queued")
                            }
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics { contentDescription = "نشر البوست" },
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
                .semantics { contentDescription = "شاشة بوست جديد" },
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = {
                    Text(
                        text = StringsB.s("newPost.placeholder"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.muted,
                    )
                },
                shape = RoundedCornerShape(18.dp),
                textStyle = MaterialTheme.typography.bodyMedium,
                minLines = 4,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = c.surface2,
                    unfocusedContainerColor = c.surface2,
                    focusedTextColor = c.text,
                    unfocusedTextColor = c.text,
                    focusedIndicatorColor = c.gold,
                    unfocusedIndicatorColor = c.border,
                    cursorColor = c.gold,
                ),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "نص البوست الجديد" },
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = StringsB.s("newPost.pick"),
                    style = MaterialTheme.typography.labelLarge,
                    color = c.text,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(c.surface2)
                        .clickable(enabled = !busy && picked.size < PostMedia.MAX) {
                            picker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                            )
                        }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                        .semantics { contentDescription = "أرفق ميديا للبوست" },
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (audienceIds.isEmpty()) "مين يشوف" else "مين يشوف (" + arNum(audienceIds.size) + ")",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (audienceIds.isEmpty()) c.text else c.background,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (audienceIds.isEmpty()) c.surface2 else c.gold)
                        .clickable(enabled = !busy) { audienceOpen = true }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                        .testTag("post-audience")
                        .semantics { contentDescription = "مين يشوف البوست" },
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = arNum(picked.size) + " / " + arNum(PostMedia.MAX),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    modifier = Modifier.semantics { contentDescription = "عدد الميديا " + arNum(picked.size) },
                )
            }

            if (picked.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = "ميديا البوست " + picked.size },
                ) {
                    itemsIndexed(picked) { idx, uri ->
                        Box(modifier = Modifier.size(88.dp)) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "ميديا " + (idx + 1),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(c.surface2),
                            )
                            Text(
                                text = "×",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.text,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .background(c.surface2, RoundedCornerShape(999.dp))
                                    .clickable {
                                        picked = picked.filterIndexed { i, _ -> i != idx }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                                    .semantics { contentDescription = "شيل ميديا " + (idx + 1) },
                            )
                        }
                    }
                }
                Text(
                    text = StringsB.s("newPost.limit"),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                )
            }

            if (progress >= 0) {
                Text(
                    text = StringsB.s("newPost.uploading") + arNum(progress) + "%",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.goldText,
                    modifier = Modifier.semantics { contentDescription = "نسبة الرفع " + arNum(progress) },
                )
            }

            val n = note
            if (n != null) {
                Text(
                    text = n,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (posted) c.green else c.goldText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                        .semantics { contentDescription = "حالة النشر" },
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    app.wanas.ui.AudiencePickerSheet(
        visible = audienceOpen,
        onClose = { audienceOpen = false },
        selected = audienceIds,
        onChange = { audienceIds = it },
        expiry = expiry,
        onExpiry = { expiry = it },
        loadPeople = {
            withContext(Dispatchers.IO) {
                runCatching {
                    client.friendIds().take(100).mapNotNull { fid ->
                        client.profileById(fid)?.let { pr ->
                            app.wanas.data.AudiencePerson(pr.id, pr.displayName ?: pr.username ?: "—")
                        }
                    }
                }.getOrDefault(emptyList())
            }
        },
    )
    }
}
