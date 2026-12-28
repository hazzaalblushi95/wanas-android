package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import app.wanas.data.PagePost
import app.wanas.data.PageRow
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val PAGE_CATEGORIES = listOf("عام", "أعمال", "فن", "رياضة", "تعليم", "تقنية")

/** صفحات ونس — بيانات حقيقية من جدول pages، وإنشاء صفحة بهاندل. */
@Composable
fun PagesScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var pages by remember { mutableStateOf<List<PageRow>?>(null) }
    var mode by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(PAGE_CATEGORIES[0]) }
    var about by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var openPage by remember { mutableStateOf<String?>(null) }
    var othersList by remember { mutableStateOf<List<PageRow>?>(null) }

    fun reload() {
        scope.launch {
            val list = withContext(Dispatchers.IO) { client.myPages() }
            othersList = withContext(Dispatchers.IO) { client.otherPages() }
            pages = list
            android.util.Log.i("WanasPage", "screen pages=${list.size}")
        }
    }

    LaunchedEffect(Unit) { reload() }

    val current = openPage
    if (current != null) {
        PageDetail(client = client, pageId = current, onBack = { openPage = null; reload() })
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .semantics { contentDescription = "شاشة الصفحات" },
    ) {
        Text(
            Lang.t("common.back"),
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من الصفحات" },
        )
        Spacer(Modifier.height(8.dp))
        Text("الصفحات", style = MaterialTheme.typography.titleMedium, color = c.text)
        Spacer(Modifier.height(4.dp))
        Text(
            "صفحة باسم وهاندل — للأعمال والفن والمحتوى.",
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
        )
        Spacer(Modifier.height(14.dp))
        Text(
            if (mode) "إلغاء" else "اعمل صفحة",
            style = MaterialTheme.typography.titleSmall,
            color = if (mode) c.text else c.background,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .background(if (mode) c.surface2 else c.gold, RoundedCornerShape(999.dp))
                .clickable { mode = !mode }
                .padding(vertical = 13.dp)
                .semantics { contentDescription = if (mode) "إلغاء الصفحة" else "اعمل صفحة" },
        )

        if (mode) {
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface, RoundedCornerShape(16.dp))
                    .padding(12.dp)
                    .semantics { contentDescription = "استمارة الصفحة" },
            ) {
                Text("اسم الصفحة", style = MaterialTheme.typography.bodySmall, color = c.muted)
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                    cursorBrush = SolidColor(c.gold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface2, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                        .semantics { contentDescription = "اسم الصفحة" },
                )
                Spacer(Modifier.height(10.dp))
                Text("الهاندل (إنجليزي/أرقام)", style = MaterialTheme.typography.bodySmall, color = c.muted)
                BasicTextField(
                    value = handle,
                    onValueChange = { handle = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                    cursorBrush = SolidColor(c.gold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface2, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                        .semantics { contentDescription = "هاندل الصفحة" },
                )
                Spacer(Modifier.height(10.dp))
                Text("التصنيف", style = MaterialTheme.typography.bodySmall, color = c.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PAGE_CATEGORIES.take(3).forEach { cat ->
                        Text(
                            cat,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (category == cat) c.background else c.text,
                            modifier = Modifier
                                .background(if (category == cat) c.gold else c.surface2, RoundedCornerShape(999.dp))
                                .clickable { category = cat }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .semantics { contentDescription = "تصنيف $cat" },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("نبذة", style = MaterialTheme.typography.bodySmall, color = c.muted)
                BasicTextField(
                    value = about,
                    onValueChange = { about = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                    cursorBrush = SolidColor(c.gold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface2, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                        .semantics { contentDescription = "نبذة الصفحة" },
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    if (busy) "…" else "أنشئ الصفحة",
                    style = MaterialTheme.typography.titleSmall,
                    color = c.background,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.gold, RoundedCornerShape(999.dp))
                        .clickable(enabled = !busy) {
                            if (name.isBlank() || handle.isBlank()) {
                                note = "اكتب اسم الصفحة والهاندل الأول"
                                return@clickable
                            }
                            busy = true
                            note = null
                            scope.launch {
                                val (ok, msg) = withContext(Dispatchers.IO) {
                                    client.createPage(name, handle, category, about)
                                }
                                note = msg
                                if (ok) {
                                    name = ""
                                    handle = ""
                                    about = ""
                                    mode = false
                                }
                                busy = false
                                reload()
                            }
                        }
                        .padding(vertical = 13.dp)
                        .semantics { contentDescription = "أنشئ الصفحة" },
                )
            }
        }

        note?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = c.goldText)
        }

        Spacer(Modifier.height(16.dp))
        Text("صفحاتي", style = MaterialTheme.typography.titleSmall, color = c.text)
        Spacer(Modifier.height(8.dp))
        val list = pages
        when {
            list == null -> Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            list.isEmpty() -> Text(
                "لسه مفيش صفحة.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            else -> list.forEach { pg ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(c.surface, RoundedCornerShape(16.dp))
                        .clickable { openPage = pg.id }
                        .padding(14.dp)
                        .semantics { contentDescription = "صف الصفحة ${pg.name}" },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(pg.name, style = MaterialTheme.typography.bodyMedium, color = c.text)
                        LtrText(
                            "@" + pg.handle + (pg.category?.let { " · " + it } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(Lang.t("pages.othersTitle"), style = MaterialTheme.typography.titleSmall, color = c.text)
        Spacer(Modifier.height(8.dp))
        val others = othersList
        when {
            others == null -> Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            others.isEmpty() -> Text(
                Lang.t("pages.othersEmpty"),
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            else -> others.forEach { pg ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(c.surface, RoundedCornerShape(16.dp))
                        .clickable { openPage = pg.id }
                        .padding(14.dp)
                        .semantics { contentDescription = "صفحة تانية ${pg.name}" },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(pg.name, style = MaterialTheme.typography.bodyMedium, color = c.text)
                        LtrText(
                            "@" + pg.handle + (pg.category?.let { " · " + it } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PageDetail(client: SupabaseClient, pageId: String, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf<PageRow?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var coverUrl by remember { mutableStateOf<String?>(null) }
    var avatarUrl by remember { mutableStateOf<String?>(null) }
    var confirming by remember { mutableStateOf(false) }
    var followers by remember { mutableStateOf<Int?>(null) }
    var following by remember { mutableStateOf(false) }
    var posts by remember { mutableStateOf<List<PagePost>?>(null) }
    var draft by remember { mutableStateOf("") }
    var posting by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }

    suspend fun sign(path: String?): String? {
        if (path.isNullOrBlank()) return null
        if (path.startsWith("http")) return path
        return withContext(Dispatchers.IO) { client.signedMedia(listOf(path))[path] }
    }

    LaunchedEffect(pageId) {
        val pg = withContext(Dispatchers.IO) { client.page(pageId) }
        page = pg
        coverUrl = sign(pg?.coverUrl)
        avatarUrl = sign(pg?.avatarUrl)
        loaded = true
        val fc = withContext(Dispatchers.IO) { client.pageFollowersCount(pageId) }
        val fol = withContext(Dispatchers.IO) { client.isFollowingPage(pageId) }
        val ps = withContext(Dispatchers.IO) { client.pagePosts(pageId) }
        followers = fc
        following = fol
        posts = ps
        android.util.Log.i(
            "WanasPage",
            "detail id=$pageId name=${pg?.name} handle=${pg?.handle} mine=${pg?.mine} " +
                "cover=${pg?.coverUrl != null} avatar=${pg?.avatarUrl != null} " +
                "followers=$fc following=$fol posts=${ps.size}",
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .semantics { contentDescription = "تفاصيل الصفحة" },
    ) {
        // الغلاف
        Box(modifier = Modifier.fillMaxWidth().height(130.dp)) {
            if (coverUrl != null) {
                coil.compose.AsyncImage(
                    model = coverUrl,
                    contentDescription = "غلاف الصفحة",
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    Modifier.fillMaxSize().background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(c.goldSoft, c.surface),
                        ),
                    ),
                )
            }
            Text(
                Lang.t("common.back"),
                style = MaterialTheme.typography.labelLarge,
                color = c.text,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .background(c.surface.copy(alpha = 0.85f), RoundedCornerShape(999.dp))
                    .clickable { onBack() }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .semantics { contentDescription = "رجوع من تفاصيل الصفحة" },
            )
        }

        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            // الصورة والاسم فوق الغلاف شوية
            Box(
                modifier = Modifier
                    .padding(top = 0.dp)
                    .size(72.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(c.surface2),
                contentAlignment = Alignment.Center,
            ) {
                if (avatarUrl != null) {
                    coil.compose.AsyncImage(
                        model = avatarUrl,
                        contentDescription = "صورة الصفحة",
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        (page?.name ?: "و").trim().take(1),
                        style = MaterialTheme.typography.titleLarge,
                        color = c.goldText,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            val pg = page
            if (pg == null) {
                Text(
                    if (loaded) Lang.t("pages.missing") else "…",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(pg.name, style = MaterialTheme.typography.titleMedium, color = c.text)
                    if (pg.verified) {
                        Spacer(Modifier.padding(horizontal = 3.dp))
                        VerifiedBadge(tone = "yellow", size = 15.dp)
                    }
                }
                Spacer(Modifier.height(3.dp))
                LtrText(
                    text = "@" + pg.handle,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    pg.category ?: Lang.t("pages.categoryFallback"),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.goldText,
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${followers ?: 0} ${Lang.t("pages.followers")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.text,
                        modifier = Modifier.semantics { contentDescription = "عدد متابعين الصفحة" },
                    )
                    if (!pg.mine) {
                        Spacer(Modifier.padding(horizontal = 6.dp))
                        Text(
                            if (following) Lang.t("pages.following") else Lang.t("pages.follow"),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (following) c.muted else c.background,
                            modifier = Modifier
                                .background(
                                    if (following) c.surface2 else c.gold,
                                    RoundedCornerShape(999.dp),
                                )
                                .clickable {
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) {
                                            if (following) client.unfollowPage(pg.id) else client.followPage(pg.id)
                                        }
                                        if (ok) {
                                            val now = withContext(Dispatchers.IO) { client.pageFollowersCount(pg.id) }
                                            followers = now
                                            following = !following
                                            note = null
                                            android.util.Log.i(
                                                "WanasPage",
                                                "follow ok=true page=${pg.id} following=$following count=$now",
                                            )
                                        } else {
                                            note = Lang.t("pages.followFailed")
                                            android.util.Log.i("WanasPage", "follow ok=false page=${pg.id}")
                                        }
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                .semantics {
                                    contentDescription = if (following) "إلغاء متابعة الصفحة" else "متابعة الصفحة"
                                },
                        )
                    }
                }
                note?.let { msg ->
                    Spacer(Modifier.height(6.dp))
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    pg.about?.takeIf { it.isNotBlank() } ?: Lang.t("pages.noAbout"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (pg.about.isNullOrBlank()) c.muted else c.text,
                )
                pg.createdAt?.let { iso ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        Lang.t("pages.createdAt") + iso.take(10),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                }

                Spacer(Modifier.height(16.dp))
                Text(Lang.t("pages.postsTitle"), style = MaterialTheme.typography.titleSmall, color = c.text)
                Spacer(Modifier.height(6.dp))
                val list = posts
                if (list == null) {
                    Text(
                        Lang.t("pages.loadingPosts"),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                } else if (list.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                            .semantics { contentDescription = "منشورات الصفحة فاضية" },
                    ) {
                        Text(
                            if (pg.mine) Lang.t("pages.postsEmptyMine") else Lang.t("pages.postsEmptyOther"),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                    }
                } else {
                    list.forEach { post ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .background(c.surface, RoundedCornerShape(16.dp))
                                .padding(14.dp)
                                .semantics { contentDescription = "منشور صفحة" },
                        ) {
                            Text(post.body, style = MaterialTheme.typography.bodyMedium, color = c.text)
                            post.mediaType?.let { kind ->
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    if (kind.startsWith("video")) Lang.t("pages.postVideo") else Lang.t("pages.postImage"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.goldText,
                                )
                            }
                            post.createdAt?.let { iso ->
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    iso.take(10),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.muted,
                                )
                            }
                        }
                    }
                }

                if (pg.mine) {
                    Spacer(Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface2, RoundedCornerShape(16.dp))
                            .padding(12.dp)
                            .semantics { contentDescription = "محرر منشور الصفحة" },
                    ) {
                        BasicTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                            cursorBrush = SolidColor(c.gold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { contentDescription = "نص منشور الصفحة" },
                            decorationBox = { inner ->
                                if (draft.isEmpty()) {
                                    Text(
                                        Lang.t("pages.postPlaceholder"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = c.muted,
                                    )
                                }
                                inner()
                            },
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (posting) Lang.t("common.loading") else Lang.t("pages.publish"),
                            style = MaterialTheme.typography.labelLarge,
                            color = c.background,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(c.gold, RoundedCornerShape(999.dp))
                                .clickable(enabled = !posting && draft.isNotBlank()) {
                                    scope.launch {
                                        posting = true
                                        val ok = withContext(Dispatchers.IO) {
                                            client.createPagePost(pg.id, draft)
                                        }
                                        if (ok) {
                                            draft = ""
                                            posts = withContext(Dispatchers.IO) { client.pagePosts(pg.id) }
                                            note = Lang.t("pages.published")
                                            android.util.Log.i(
                                                "WanasPage",
                                                "post created ok=true page=${pg.id} count=${posts?.size}",
                                            )
                                        } else {
                                            note = Lang.t("pages.publishFailed")
                                            android.util.Log.i("WanasPage", "post created ok=false page=${pg.id}")
                                        }
                                        posting = false
                                    }
                                }
                                .padding(vertical = 12.dp)
                                .semantics { contentDescription = "نشر منشور الصفحة" },
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                if (pg.mine) {
                    if (confirming) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                Lang.t("pages.deleteConfirm"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.text,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "احذف",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.red,
                                modifier = Modifier
                                    .clickable {
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) { client.deletePage(pg.id) }
                                            android.util.Log.i("WanasPage", "delete ok=$ok id=${pg.id}")
                                            if (ok) onBack()
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .semantics { contentDescription = "تأكيد حذف الصفحة" },
                            )
                            Text(
                                Lang.t("common.cancel"),
                                style = MaterialTheme.typography.labelLarge,
                                color = c.muted,
                                modifier = Modifier
                                    .clickable { confirming = false }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .semantics { contentDescription = "إلغاء حذف الصفحة" },
                            )
                        }
                    } else {
                        Text(
                            Lang.t("pages.delete"),
                            style = MaterialTheme.typography.labelLarge,
                            color = c.red,
                            modifier = Modifier
                                .clickable { confirming = true }
                                .padding(vertical = 8.dp)
                                .semantics { contentDescription = "حذف الصفحة" },
                        )
                    }
                } else {
                    Text(
                        Lang.t("pages.notMine"),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}
