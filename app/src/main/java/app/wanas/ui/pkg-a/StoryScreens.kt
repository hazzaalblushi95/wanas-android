package app.wanas.ui.pkg_a

import app.wanas.ui.arDigits
import app.wanas.ui.arNum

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.Profile
import app.wanas.data.PublicStoryItem
import app.wanas.data.StoryItem
import app.wanas.data.SupabaseClient
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.LtrText
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * شاشات القصص — على الدوال الحقيقية في data/Supabase.kt:
 * storiesOf · publicStories · createStory (جدول stories + public_stories).
 */

private fun audienceLabel(key: String?): String = when (key) {
    "friends" -> StringsA.Stories.friends
    "close" -> StringsA.Stories.close
    else -> StringsA.Stories.public
}

/** بطاقة قصة عامة أو خاصة — نفس الشكل، والفرق في صف صاحبها. */
@Composable
private fun StoryCard(
    media: String?,
    caption: String?,
    createdAt: String?,
    audience: String?,
    signed: Map<String, String>,
    authorName: String? = null,
    authorUsername: String? = null,
    authorAvatar: String? = null,
    views: Int? = null,
) {
    val c = LocalWanasColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .background(c.surface, RoundedCornerShape(20.dp))
            .padding(12.dp)
            .semantics { contentDescription = StringsA.Stories.story },
    ) {
        if (authorName != null || authorUsername != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PkgAvatar(url = mediaUrl(authorAvatar, signed), name = authorName ?: authorUsername, size = 36.dp)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        authorName ?: authorUsername ?: StringsA.Common.unknown,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        maxLines = 1,
                    )
                    authorUsername?.let {
                        LtrLtrText("@" + it, style = MaterialTheme.typography.labelSmall, color = c.muted)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        val url = mediaUrl(media, signed)
        Box(
            Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(c.surface2),
            contentAlignment = Alignment.Center,
        ) {
            if (url != null) {
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        caption?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium, color = c.text)
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (views != null) {
                Text(
                    if (views > 0) arNum(views) + " " + StringsA.Stories.views else StringsA.Stories.noViews,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (views > 0) c.goldText else c.muted,
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                audienceLabel(audience),
                style = MaterialTheme.typography.labelSmall,
                color = c.muted,
                modifier = Modifier.weight(1f),
            )
            arDate(createdAt)?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = c.muted)
            }
        }
    }
}

/** /stories — قصصي أنا من جدول stories. */
@Composable
fun StoriesScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<StoryItem>?>(null) }
    var signed by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var failed by remember { mutableStateOf(false) }

    var refreshing by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableStateOf(0) }

    LaunchedEffect(reloadKey) {
        runCatching {
            val me = withContext(Dispatchers.IO) { client.myUserId() }
            val raw = if (me == null) emptyList() else withContext(Dispatchers.IO) { client.storiesOf(me) }
            val list = raw.filter { isFreshStory(it.createdAt) }
            rows = list
            signed = signPaths(client, list.map { it.mediaUrl })
        }.onFailure {
            android.util.Log.e("WanasPkgA", "stories ${it.message}")
            failed = true
        }
    
        refreshing = false
    }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(StringsA.Stories.myTitle, StringsA.Stories.myTitle, onBack)
        val list = rows
        when {
            failed -> PkgError()
            list == null -> PkgLoading()
            list.isEmpty() -> PkgEmpty(StringsA.Stories.emptyMine)
            else -> PkgRefresh(
                refreshing = refreshing,
                onRefresh = {
                    refreshing = true
                    reloadKey += 1
                },
            ) {
                LazyColumn(Modifier.fillMaxSize()) {
                                items(list, key = { it.id }) { s ->
                                    StoryCard(
                                        media = s.mediaUrl,
                                        caption = s.caption,
                                        createdAt = s.createdAt,
                                        audience = s.audience,
                                        signed = signed,
                                        views = s.views,
                                    )
                                }
                                item { Spacer(Modifier.height(24.dp)) }
                            }
            }
        }
    }
}

/** /public-stories — القصص العامة من جدول public_stories + اسم صاحبها من profiles. */
@Composable
fun PublicStoriesScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<PublicStoryItem>?>(null) }
    var authors by remember { mutableStateOf<Map<String, Profile>>(emptyMap()) }
    var signed by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var failed by remember { mutableStateOf(false) }

    var refreshing by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableStateOf(0) }

    LaunchedEffect(reloadKey) {
        runCatching {
            val list = withContext(Dispatchers.IO) { client.publicStories() }
            rows = list
            val ids = list.map { it.userId }.distinct().take(20)
            val people = coroutineScope {
                ids.map { id -> async(Dispatchers.IO) { id to client.profileById(id) } }.awaitAll()
            }.toMap()
            authors = people.filterValues { it != null }.mapValues { it.value!! }
            signed = signPaths(client, list.map { it.mediaUrl } + authors.values.map { it.avatarUrl })
        }.onFailure {
            android.util.Log.e("WanasPkgA", "public stories ${it.message}")
            failed = true
        }
    
        refreshing = false
    }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(StringsA.Stories.publicTitle, StringsA.Stories.publicTitle, onBack)
        val list = rows
        when {
            failed -> PkgError()
            list == null -> PkgLoading()
            list.isEmpty() -> Column(Modifier.fillMaxWidth()) {
                PkgEmpty(StringsA.Stories.emptyPublic)
                PkgOutlineButton(
                    text = StringsA.Common.retry,
                    desc = StringsA.Common.retry,
                    onClick = { failed = false; rows = null; reloadKey += 1 },
                )
            }
            else -> PkgRefresh(
                refreshing = refreshing,
                onRefresh = {
                    refreshing = true
                    reloadKey += 1
                },
            ) {
                LazyColumn(Modifier.fillMaxSize()) {
                                items(list, key = { it.id }) { s ->
                                    val p = authors[s.userId]
                                    StoryCard(
                                        media = s.mediaUrl,
                                        caption = s.caption,
                                        createdAt = s.createdAt,
                                        audience = "public",
                                        signed = signed,
                                        authorName = p?.displayName,
                                        authorUsername = p?.username,
                                        authorAvatar = p?.avatarUrl,
                                    )
                                }
                                item { Spacer(Modifier.height(24.dp)) }
                            }
            }
        }
    }
}

/**
 * منشئ القصة: بيرفع الصورة على نفس مسار رفع الشات (uploadDmMedia) وبعدها
 * بينشئ الصف بـcreateStory. مفيش أي ضغط للصورة.
 */
@Composable
private fun StoryComposer(client: SupabaseClient, onBack: () -> Unit, fixedAudience: String?) {
    val c = LocalWanasColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var picked by remember { mutableStateOf<android.net.Uri?>(null) }
    var audience by remember { mutableStateOf(fixedAudience ?: "public") }
    var caption by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var done by remember { mutableStateOf(false) }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) picked = uri
    }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(
            title = if (fixedAudience == null) StringsA.Stories.newTitle else StringsA.Stories.publicNewTitle,
            backDesc = StringsA.Common.back,
            onBack = onBack,
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.surface2)
                    .clickable {
                        pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    .semantics { contentDescription = StringsA.Stories.pick },
                contentAlignment = Alignment.Center,
            ) {
                if (picked != null) {
                    AsyncImage(
                        model = picked,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(StringsA.Stories.pick, style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
            }

            Spacer(Modifier.height(12.dp))
            if (fixedAudience == null) {
                Text(StringsA.Stories.audience, style = MaterialTheme.typography.bodySmall, color = c.muted)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("public", "friends", "close").forEach { key ->
                        PkgChip(
                            text = audienceLabel(key),
                            selected = audience == key,
                            desc = StringsA.Stories.audience + " " + audienceLabel(key),
                            onClick = { audience = key },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            PkgField(
                label = StringsA.Stories.caption,
                value = caption,
                onChange = { caption = it },
                desc = StringsA.Stories.caption,
                singleLine = false,
            )

            PkgButton(
                text = if (busy) StringsA.Common.saving else StringsA.Stories.publish,
                enabled = !busy && picked != null,
                desc = StringsA.Stories.publish,
                onClick = {
                    val uri = picked ?: return@PkgButton
                    busy = true
                    note = null
                    scope.launch {
                        val bytes = withContext(Dispatchers.IO) {
                            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        }
                        if (bytes == null) {
                            note = StringsA.Stories.readFailed
                            busy = false
                            return@launch
                        }
                        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                        val ext = when {
                            mime.contains("png") -> "png"
                            mime.contains("webp") -> "webp"
                            else -> "jpg"
                        }
                        val path = withContext(Dispatchers.IO) { client.uploadDmMedia(bytes, ext, mime) }
                        if (path == null) {
                            note = StringsA.Stories.uploadFailed
                            busy = false
                            return@launch
                        }
                        val ok = withContext(Dispatchers.IO) {
                            client.createStory(path, "image", caption.trim().ifEmpty { null }, audience)
                        }
                        note = if (ok) StringsA.Stories.published else StringsA.Stories.failed
                        if (ok) {
                            done = true
                            picked = null
                            caption = ""
                        }
                        busy = false
                    }
                },
            )
            note?.let {
                Spacer(Modifier.height(8.dp))
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (done) c.goldText else c.text,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** /story/new — قصة جديدة بجمهور تختاره. */
@Composable
fun StoryNewScreen(client: SupabaseClient, onBack: () -> Unit) {
    StoryComposer(client = client, onBack = onBack, fixedAudience = null)
}

/** /public-story/new — قصة عامة (الجمهور public مثبّت). */
@Composable
fun PublicStoryNewScreen(client: SupabaseClient, onBack: () -> Unit) {
    StoryComposer(client = client, onBack = onBack, fixedAudience = "public")
}
