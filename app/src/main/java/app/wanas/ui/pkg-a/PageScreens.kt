package app.wanas.ui.pkg_a

import app.wanas.ui.arDigits
import app.wanas.ui.arNum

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.wanas.data.PagePost
import app.wanas.data.PageRow
import app.wanas.data.SupabaseClient
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.LtrText
import app.wanas.ui.VerifiedBadge
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** تصنيفات الصفحة — نفس قايمة RN. */
private val PAGE_CATEGORIES_A = listOf("عام", "أعمال", "فن", "رياضة", "تعليم", "تقنية")

/**
 * /page/[id] — صفحة ونس حقيقية من جدول pages + منشوراتها من page_posts
 * + المتابعين من page_followers. لو الراوت وصل من غير معرّف، الشاشة بتعرض
 * صفحاتك وصفحات الناس عشان تختار واحدة (لحد ما Routes.kt يبعت الـid).
 */
@Composable
fun PageIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    var openId by remember { mutableStateOf(arg) }

    if (openId == null) {
        PagePicker(client = client, onBack = onBack, onOpen = { openId = it })
    } else {
        PageDetailA(client = client, pageId = openId!!, onBack = {
            if (arg == null) openId = null else onBack()
        })
    }
}

@Composable
private fun PagePicker(client: SupabaseClient, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var mine by remember { mutableStateOf<List<PageRow>?>(null) }
    var others by remember { mutableStateOf<List<PageRow>?>(null) }
    var failed by remember { mutableStateOf(false) }

    suspend fun load() {
        failed = false
        mine = withContext(Dispatchers.IO) { client.myPages() }
        others = withContext(Dispatchers.IO) { client.otherPages() }
    }

    LaunchedEffect(Unit) {
        runCatching { load() }.onFailure {
            android.util.Log.e("WanasPkgA", "pages picker ${it.message}")
            failed = true
        }
    }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(StringsA.Page.pickTitle, StringsA.Page.backDesc, onBack)
        when {
            failed -> PkgError(onRetry = { scope.launch { runCatching { load() } } })
            mine == null || others == null -> PkgLoading()
            else -> Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            ) {
                Text(
                    StringsA.Page.noIdHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                )
                Spacer(Modifier.height(10.dp))
                PkgSectionTitle(StringsA.Page.mine)
                val m = mine.orEmpty()
                if (m.isEmpty()) {
                    Text(StringsA.Page.noMine, style = MaterialTheme.typography.bodySmall, color = c.muted)
                } else {
                    m.forEach { pg -> PageRowItem(pg, onOpen) }
                }
                Spacer(Modifier.height(12.dp))
                PkgSectionTitle(StringsA.Page.others)
                val o = others.orEmpty()
                if (o.isEmpty()) {
                    Text(StringsA.Page.noOthers, style = MaterialTheme.typography.bodySmall, color = c.muted)
                } else {
                    o.forEach { pg -> PageRowItem(pg, onOpen) }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun PageRowItem(pg: PageRow, onOpen: (String) -> Unit) {
    val c = LocalWanasColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(c.surface, RoundedCornerShape(16.dp))
            .clickable { onOpen(pg.id) }
            .padding(14.dp)
            .semantics { contentDescription = "صفحة " + pg.name },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(c.goldSoft),
            contentAlignment = Alignment.Center,
        ) {
            Text(pg.name.trim().take(1), style = MaterialTheme.typography.titleMedium, color = c.goldText)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(pg.name, style = MaterialTheme.typography.bodyMedium, color = c.text, maxLines = 1)
                if (pg.verified) {
                    Spacer(Modifier.width(4.dp))
                    VerifiedBadge(tone = "yellow", size = 14.dp)
                }
            }
            LtrLtrText(
                "@" + pg.handle + (pg.category?.let { " · " + it } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
        }
    }
}

@Composable
private fun PageDetailA(client: SupabaseClient, pageId: String, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf<PageRow?>(null) }
    var posts by remember { mutableStateOf<List<PagePost>?>(null) }
    var followers by remember { mutableStateOf(0) }
    var following by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var coverUrl by remember { mutableStateOf<String?>(null) }
    var avatarUrl by remember { mutableStateOf<String?>(null) }
    var body by remember { mutableStateOf("") }
    var publishing by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }

    suspend fun load() {
        loading = true
        failed = false
        val pg = withContext(Dispatchers.IO) { client.page(pageId) }
        page = pg
        if (pg == null) {
            failed = true
            loading = false
            return
        }
        posts = withContext(Dispatchers.IO) { client.pagePosts(pageId) }
        followers = withContext(Dispatchers.IO) { client.pageFollowersCount(pageId) }
        following = withContext(Dispatchers.IO) { client.isFollowingPage(pageId) }
        val signed = signPaths(client, listOf(pg.avatarUrl, pg.coverUrl))
        avatarUrl = mediaUrl(pg.avatarUrl, signed)
        coverUrl = mediaUrl(pg.coverUrl, signed)
        loading = false
    }

    LaunchedEffect(pageId) { runCatching { load() }.onFailure { failed = true; loading = false } }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(
            title = page?.name ?: StringsA.Page.pickTitle,
            backDesc = StringsA.Page.backDesc,
            onBack = onBack,
        )
        when {
            loading -> PkgLoading()
            failed || page == null -> PkgError(StringsA.Page.loadFailed, onRetry = { scope.launch { runCatching { load() } } })
            else -> {
                val pg = page!!
                LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                    item {
                        Box(
                            Modifier.fillMaxWidth().height(120.dp).background(c.surface2),
                        ) {
                            if (coverUrl != null) {
                                AsyncImage(
                                    model = coverUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                    item {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                            Row(
                                Modifier.fillMaxWidth().padding(top = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(c.goldSoft),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (avatarUrl != null) {
                                        AsyncImage(
                                            model = avatarUrl,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Text(
                                            pg.name.trim().take(1),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = c.goldText,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            pg.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = c.text,
                                            maxLines = 1,
                                        )
                                        if (pg.verified) {
                                            Spacer(Modifier.width(4.dp))
                                            VerifiedBadge(tone = "yellow", size = 15.dp)
                                        }
                                    }
                                    LtrLtrText(
                                        "@" + pg.handle + " · " + (pg.category ?: StringsA.Page.category),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.muted,
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    arNum(followers) + " " + StringsA.Page.followers,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.muted,
                                    modifier = Modifier.weight(1f),
                                )
                                arDate(pg.createdAt)?.let {
                                    Text(
                                        StringsA.Page.created + " " + it,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.muted,
                                    )
                                }
                            }
                            if (!pg.mine) {
                                Spacer(Modifier.height(10.dp))
                                PkgButton(
                                    text = if (following) StringsA.Page.unfollow else StringsA.Page.follow,
                                    desc = if (following) StringsA.Page.unfollow else StringsA.Page.follow,
                                    onClick = {
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) {
                                                if (following) client.unfollowPage(pageId) else client.followPage(pageId)
                                            }
                                            if (ok) {
                                                following = !following
                                                followers = withContext(Dispatchers.IO) {
                                                    client.pageFollowersCount(pageId)
                                                }
                                            } else {
                                                note = StringsA.Common.error
                                            }
                                        }
                                    },
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                pg.about ?: StringsA.Page.noAbout,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (pg.about == null) c.muted else c.text,
                            )
                            Spacer(Modifier.height(14.dp))
                            if (pg.mine) {
                                PkgSectionTitle(StringsA.Page.publish)
                                PkgField(
                                    label = StringsA.Page.postPlaceholder,
                                    value = body,
                                    onChange = { body = it },
                                    desc = StringsA.Page.postPlaceholder,
                                    singleLine = false,
                                )
                                PkgButton(
                                    text = if (publishing) StringsA.Common.saving else StringsA.Page.publish,
                                    enabled = !publishing,
                                    desc = StringsA.Page.publish,
                                    onClick = {
                                        if (body.trim().isEmpty()) {
                                            note = StringsA.Page.postPlaceholder
                                            return@PkgButton
                                        }
                                        publishing = true
                                        note = null
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) {
                                                client.createPagePost(pageId, body.trim())
                                            }
                                            note = if (ok) StringsA.Page.published else StringsA.Page.publishFailed
                                            if (ok) {
                                                body = ""
                                                posts = withContext(Dispatchers.IO) { client.pagePosts(pageId) }
                                            }
                                            publishing = false
                                        }
                                    },
                                )
                            }
                            note?.let {
                                Spacer(Modifier.height(8.dp))
                                Text(it, style = MaterialTheme.typography.bodySmall, color = c.goldText)
                            }
                            Spacer(Modifier.height(12.dp))
                            PkgSectionTitle(StringsA.Page.posts)
                        }
                    }
                    val list = posts.orEmpty()
                    if (list.isEmpty()) {
                        item { PkgEmpty(StringsA.Page.noPosts) }
                    } else {
                        items(list, key = { it.id }) { p ->
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .background(c.surface, RoundedCornerShape(16.dp))
                                    .padding(14.dp)
                                    .semantics { contentDescription = "منشور صفحة" },
                            ) {
                                Text(
                                    p.body.ifBlank { StringsA.Creator.mediaPost },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.text,
                                )
                                arDate(p.createdAt)?.let {
                                    Spacer(Modifier.height(4.dp))
                                    Text(it, style = MaterialTheme.typography.labelSmall, color = c.muted)
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

/**
 * /page/new — إنشاء صفحة بهاندل، بنفس قواعد السيرفر (createPage):
 * الهاندل لاتيني/أرقام، ٣ حروف على الأقل، والتصنيف من قايمة ونس.
 */
@Composable
fun PageNewScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(PAGE_CATEGORIES_A[0]) }
    var about by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var done by remember { mutableStateOf<PageRow?>(null) }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(StringsA.Page.newTitle, StringsA.Page.newBack, onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            PkgField(StringsA.Page.name, name, { name = it }, StringsA.Page.name)
            PkgField(StringsA.Page.handle, handle, { handle = it.lowercase() }, StringsA.Page.handle)
            Text(StringsA.Page.cat, style = MaterialTheme.typography.bodySmall, color = c.muted)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PAGE_CATEGORIES_A.take(3).forEach { cat ->
                    PkgChip(
                        text = cat,
                        selected = category == cat,
                        desc = StringsA.Page.cat + " " + cat,
                        onClick = { category = cat },
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PAGE_CATEGORIES_A.drop(3).forEach { cat ->
                    PkgChip(
                        text = cat,
                        selected = category == cat,
                        desc = StringsA.Page.cat + " " + cat,
                        onClick = { category = cat },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            PkgField(StringsA.Page.about, about, { about = it }, StringsA.Page.about, singleLine = false)
            PkgButton(
                text = if (busy) StringsA.Page.creating else StringsA.Page.create,
                enabled = !busy,
                desc = StringsA.Page.create,
                onClick = {
                    if (name.trim().isEmpty() || handle.trim().isEmpty()) {
                        note = StringsA.Page.nameRequired
                        return@PkgButton
                    }
                    busy = true
                    note = null
                    scope.launch {
                        val (ok, msg) = withContext(Dispatchers.IO) {
                            client.createPage(name.trim(), handle.trim(), category, about.trim())
                        }
                        note = when {
                            ok -> StringsA.Page.created_ok
                            msg.contains("محجوز") -> StringsA.Page.handleTaken
                            msg.contains("٣ حروف") -> StringsA.Page.handleShort
                            else -> msg.ifBlank { StringsA.Page.createFailed }
                        }
                        if (ok) {
                            done = withContext(Dispatchers.IO) { client.myPages() }.firstOrNull { it.handle == handle.trim().lowercase() }
                            name = ""
                            handle = ""
                            about = ""
                        }
                        busy = false
                    }
                },
            )
            note?.let {
                Spacer(Modifier.height(10.dp))
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (done != null) c.goldText else c.text,
                    textAlign = TextAlign.Start,
                )
            }
            done?.let { pg ->
                Spacer(Modifier.height(12.dp))
                PkgCard {
                    Text(pg.name, style = MaterialTheme.typography.bodyMedium, color = c.text)
                    LtrLtrText("@" + pg.handle, style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
