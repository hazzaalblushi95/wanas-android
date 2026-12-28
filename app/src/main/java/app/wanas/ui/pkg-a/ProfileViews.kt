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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.wanas.data.FeedPost
import app.wanas.data.Links
import app.wanas.data.Profile
import app.wanas.data.ProfileVisitor
import app.wanas.data.StarredMessage
import app.wanas.data.SupabaseClient
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.LtrText
import app.wanas.ui.PostCard
import app.wanas.ui.VerifiedBadge
import app.wanas.ui.badgeLabel
import app.wanas.ui.shareWanasLink
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * جسم ركن أي مستخدم — بيستخدمه /user/[id] و/u/[username].
 * البيانات: profiles (profileById / profileByUsername) + منشوراته (postsByAuthor)
 * + حالة المتابعة من follows (بتتابع مين).
 */
@Composable
private fun UserProfileBody(
    client: SupabaseClient,
    profile: Profile,
    isSelf: Boolean,
    onBack: () -> Unit,
) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var posts by remember { mutableStateOf<List<FeedPost>?>(null) }
    var loadingPosts by remember { mutableStateOf(true) }
    var following by remember { mutableStateOf<Boolean?>(null) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var avatarUrl by remember { mutableStateOf<String?>(null) }
    var coverUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(profile.id) {
        val signed = signPaths(client, listOf(profile.avatarUrl, profile.coverUrl))
        avatarUrl = mediaUrl(profile.avatarUrl, signed)
        coverUrl = mediaUrl(profile.coverUrl, signed)
        posts = withContext(Dispatchers.IO) { client.postsByAuthor(profile.id) }
        loadingPosts = false
        if (!isSelf) {
            val mine = withContext(Dispatchers.IO) { client.follows("following", 100) }
            following = mine.any { it.id == profile.id }
        }
    }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(
            title = profile.displayName ?: profile.username ?: StringsA.Common.unknown,
            backDesc = StringsA.UserProfile.backDesc,
            onBack = onBack,
        )
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            item {
                Box(Modifier.fillMaxWidth().height(130.dp).background(c.surface2)) {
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
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PkgAvatar(url = avatarUrl, name = profile.displayName ?: profile.username, size = 72.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    profile.displayName ?: profile.username ?: StringsA.Common.unknown,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.text,
                                    maxLines = 1,
                                )
                                if (profile.verified) {
                                    Spacer(Modifier.width(4.dp))
                                    VerifiedBadge(tone = profile.tone, size = 16.dp)
                                }
                            }
                            profile.username?.let {
                                LtrLtrText("@" + it, style = MaterialTheme.typography.bodySmall, color = c.muted)
                            }
                        }
                    }
                    profile.bio?.takeIf { it.isNotBlank() }?.let {
                        Spacer(Modifier.height(10.dp))
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = c.text)
                    }
                    profile.linkUrl?.takeIf { it.isNotBlank() }?.let {
                        Spacer(Modifier.height(6.dp))
                        LtrText(it, style = MaterialTheme.typography.bodySmall, color = c.goldText)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            arNum(posts?.size ?: 0) + " " + StringsA.UserProfile.posts,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                            modifier = Modifier.weight(1f),
                        )
                        if (isSelf) {
                            Text(
                                StringsA.Common.you,
                                style = MaterialTheme.typography.labelSmall,
                                color = c.goldText,
                            )
                        } else {
                            val isFollowing = following == true
                            Text(
                                if (isFollowing) StringsA.UserProfile.unfollow else StringsA.UserProfile.follow,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isFollowing) c.muted else Color(0xFF000000),
                                modifier = Modifier
                                    .background(
                                        if (isFollowing) c.surface2 else c.gold,
                                        RoundedCornerShape(999.dp),
                                    )
                                    .clickable(enabled = !busy && following != null) {
                                        busy = true
                                        note = null
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) {
                                                client.setFollow(profile.id, !isFollowing)
                                            }
                                            if (ok) following = !isFollowing else note = StringsA.UserProfile.followFailed
                                            busy = false
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .semantics { contentDescription = StringsA.UserProfile.follow + " " + profile.id },
                            )
                        }
                    }
                    note?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall, color = c.goldText)
                    }
                    Spacer(Modifier.height(12.dp))
                    PkgSectionTitle(StringsA.UserProfile.postsTitle)
                }
            }
            val list = posts
            when {
                loadingPosts -> item { PkgLoading() }
                list == null -> item { PkgError(onRetry = null) }
                list.isEmpty() -> item { PkgEmpty(StringsA.UserProfile.noPosts) }
                else -> items(list, key = { it.id }) { p ->
                    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp)) {
                        PostCard(post = p)
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

/** /user/[id] — ركن مستخدم بمعرّفه. من غير معرّف بيعرض ركنك انت. */
@Composable
fun UserIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var profile by remember { mutableStateOf<Profile?>(null) }
    var isSelf by remember { mutableStateOf(false) }

    LaunchedEffect(arg) {
        loading = true
        failed = false
        runCatching {
            val me = withContext(Dispatchers.IO) { client.myUserId() }
            val target = arg ?: me
            val p = if (target.isNullOrBlank()) null else withContext(Dispatchers.IO) { client.profileById(target) }
            profile = p
            isSelf = target != null && target == me
            failed = p == null
        }.onFailure {
            android.util.Log.e("WanasPkgA", "user screen ${it.message}")
            failed = true
        }
        loading = false
    }

    when {
        loading -> Column(Modifier.fillMaxSize().background(LocalWanasColors.current.background)) {
            PkgHeader(StringsA.UserProfile.title, StringsA.UserProfile.backDesc, onBack)
            PkgLoading()
        }
        failed || profile == null -> Column(Modifier.fillMaxSize().background(LocalWanasColors.current.background)) {
            PkgHeader(StringsA.UserProfile.title, StringsA.UserProfile.backDesc, onBack)
            PkgError(StringsA.UserProfile.notFound)
        }
        else -> UserProfileBody(client = client, profile = profile!!, isSelf = isSelf, onBack = onBack)
    }
}

/** /u/[username] — ركن مستخدم باسم المستخدم (لينكات المشاركة). */
@Composable
fun UUsernameScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var profile by remember { mutableStateOf<Profile?>(null) }
    var isSelf by remember { mutableStateOf(false) }

    LaunchedEffect(arg) {
        loading = true
        failed = false
        runCatching {
            val me = withContext(Dispatchers.IO) { client.myUserId() }
            val p = if (arg.isNullOrBlank()) {
                withContext(Dispatchers.IO) { client.profile() }
            } else {
                withContext(Dispatchers.IO) { client.profileByUsername(arg) }
            }
            profile = p
            isSelf = p != null && p.id == me
            failed = p == null
        }.onFailure {
            android.util.Log.e("WanasPkgA", "username screen ${it.message}")
            failed = true
        }
        loading = false
    }

    when {
        loading -> Column(Modifier.fillMaxSize().background(LocalWanasColors.current.background)) {
            PkgHeader(StringsA.UserProfile.title, StringsA.UserProfile.backDesc, onBack)
            PkgLoading()
        }
        failed || profile == null -> Column(Modifier.fillMaxSize().background(LocalWanasColors.current.background)) {
            PkgHeader(StringsA.UserProfile.title, StringsA.UserProfile.backDesc, onBack)
            PkgError(StringsA.UserProfile.notFound)
        }
        else -> UserProfileBody(client = client, profile = profile!!, isSelf = isSelf, onBack = onBack)
    }
}

/** /visitors — زوار ركنك من profile_visits (الاسم من profiles). */
@Composable
fun VisitorsScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<ProfileVisitor>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableStateOf(0) }

    LaunchedEffect(reloadKey) {
        runCatching { withContext(Dispatchers.IO) { client.visitors() } }
            .onSuccess { rows = it }
            .onFailure { failed = true }
    
        refreshing = false
    }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(StringsA.Visitors.title, StringsA.Visitors.backDesc, onBack)
        val list = rows
        when {
            failed -> PkgError()
            list == null -> PkgLoading()
            list.isEmpty() -> PkgEmpty(StringsA.Visitors.empty)
            else -> Column(Modifier.fillMaxSize()) {
                Text(
                    arNum(list.map { it.name }.distinct().size) + " " + StringsA.Visitors.distinct +
                        " · " + arNum(list.size) + " " + StringsA.Visitors.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.goldText,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
                PkgRefresh(
                refreshing = refreshing,
                onRefresh = {
                    refreshing = true
                    reloadKey += 1
                },
            ) {
                LazyColumn(Modifier.fillMaxSize()) {
                                    items(list) { v ->
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                                .background(c.surface, RoundedCornerShape(14.dp))
                                                .padding(12.dp)
                                                .semantics { contentDescription = "زائر " + v.name },
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            PkgAvatar(url = null, name = v.name, size = 36.dp)
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                v.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = c.text,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                            )
                                            arDate(v.at)?.let {
                                                Text(it, style = MaterialTheme.typography.labelSmall, color = c.muted)
                                            }
                                        }
                                    }
                                    item { Spacer(Modifier.height(24.dp)) }
                                }
            }
            }
        }
    }
}

/** /starred — الرسائل المميزة من starred_messages. */
@Composable
fun StarredScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<StarredMessage>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableStateOf(0) }

    LaunchedEffect(reloadKey) {
        runCatching { withContext(Dispatchers.IO) { client.starred() } }
            .onSuccess { rows = it }
            .onFailure { failed = true }
    
        refreshing = false
    }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(StringsA.Starred.title, StringsA.Starred.backDesc, onBack)
        val list = rows
        when {
            failed -> PkgError()
            list == null -> PkgLoading()
            list.isEmpty() -> PkgEmpty(StringsA.Starred.empty)
            else -> PkgRefresh(
                refreshing = refreshing,
                onRefresh = {
                    refreshing = true
                    reloadKey += 1
                },
            ) {
                LazyColumn(Modifier.fillMaxSize()) {
                                items(list, key = { it.id }) { m ->
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 4.dp)
                                            .background(c.surface, RoundedCornerShape(14.dp))
                                            .padding(14.dp)
                                            .semantics { contentDescription = "رسالة مميزة " + m.peerName },
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                m.peerName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = c.goldText,
                                                modifier = Modifier.weight(1f),
                                            )
                                            arDate(m.at)?.let {
                                                Text(it, style = MaterialTheme.typography.labelSmall, color = c.muted)
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(m.body, style = MaterialTheme.typography.bodyMedium, color = c.text)
                                    }
                                }
                                item { Spacer(Modifier.height(24.dp)) }
                            }
            }
        }
    }
}

/**
 * /profile-extras — تفاصيل ركنك وأرقامك وشارتك.
 * شاشة بيانات حقيقية (profiles + profileStats)، مش قايمة تنقّل.
 */
@Composable
fun ProfileExtrasScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    var me by remember { mutableStateOf<Profile?>(null) }
    var stats by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching {
            val p = withContext(Dispatchers.IO) { client.profile() }
            val s = withContext(Dispatchers.IO) { client.profileStats() }
            me = p
            stats = s
            failed = p == null
        }.onFailure {
            android.util.Log.e("WanasPkgA", "profile extras ${it.message}")
            failed = true
        }
        loading = false
    }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(StringsA.ProfileExtras.title, StringsA.ProfileExtras.backDesc, onBack)
        when {
            loading -> PkgLoading()
            failed || me == null -> PkgError()
            else -> {
                val p = me!!
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                ) {
                    PkgCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PkgAvatar(url = null, name = p.displayName ?: p.username, size = 52.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        p.displayName ?: p.username ?: StringsA.Common.unknown,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.text,
                                        maxLines = 1,
                                    )
                                    if (p.verified) {
                                        Spacer(Modifier.width(4.dp))
                                        VerifiedBadge(tone = p.tone, size = 15.dp)
                                    }
                                }
                                p.username?.let {
                                    LtrLtrText("@" + it, style = MaterialTheme.typography.bodySmall, color = c.muted)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        PkgKeyValue(StringsA.ProfileExtras.link, p.linkUrl ?: StringsA.ProfileExtras.none, ltr = p.linkUrl != null)
                        PkgKeyValue(StringsA.ProfileExtras.work, p.work ?: StringsA.ProfileExtras.none)
                        PkgKeyValue(StringsA.ProfileExtras.education, p.education ?: StringsA.ProfileExtras.none)
                        PkgKeyValue(StringsA.ProfileExtras.city, p.city ?: StringsA.ProfileExtras.none)
                        PkgKeyValue(StringsA.ProfileExtras.social, p.socialStatus ?: StringsA.ProfileExtras.none)
                    }

                    Spacer(Modifier.height(12.dp))
                    PkgSectionTitle(StringsA.ProfileExtras.numbers)
                    val s = stats
                    if (s == null) {
                        Text(StringsA.Creator.loadFailed, style = MaterialTheme.typography.bodySmall, color = c.muted)
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.weight(1f)) { PkgStat(arNum(s.first), StringsA.ProfileExtras.posts) }
                            Box(Modifier.weight(1f)) { PkgStat(arNum(s.second), StringsA.ProfileExtras.followers) }
                            Box(Modifier.weight(1f)) { PkgStat(arNum(s.third), StringsA.ProfileExtras.following) }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    PkgSectionTitle(StringsA.ProfileExtras.badge)
                    PkgCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            VerifiedBadge(tone = p.tone, size = 26.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (p.verified) StringsA.ProfileExtras.verified else StringsA.ProfileExtras.notVerified,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.text,
                                )
                                Text(
                                    StringsA.ProfileExtras.tone + ": " + badgeLabel(p.tone),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.muted,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    PkgSectionTitle(StringsA.ProfileExtras.links)
                    listOf(
                        "/friends" to StringsA.Friends.title,
                        "/visitors" to StringsA.Visitors.title,
                        "/saved" to StringsA.Stories.savedTitle,
                        "/starred" to StringsA.Starred.title,
                        "/creator" to StringsA.Creator.title,
                        "/earnings" to StringsA.Earnings.title,
                        "/verification" to StringsA.Verification.title,
                        "/profile-settings" to StringsA.Settings.title,
                    ).forEach { (route, label) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .background(c.surface, RoundedCornerShape(14.dp))
                                .clickable { app.wanas.ui.Nav.to(route) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .semantics { contentDescription = label },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.text,
                                modifier = Modifier.weight(1f),
                            )
                            Text("‹", style = MaterialTheme.typography.titleMedium, color = c.goldText)
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

/**
 * /my-card — كارت ونس: صورتك واسمك وهاندلك ولينك ركنك اللي يتنسخ ويتشارك.
 * اللينك من Links.webLink (نفس بناء روابط RN: wanas.surge.sh/u/<username>).
 */
@Composable
fun MyCardScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val context = LocalContext.current
    var me by remember { mutableStateOf<Profile?>(null) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var avatarUrl by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        runCatching {
            val p = withContext(Dispatchers.IO) { client.profile() }
            me = p
            failed = p == null
            if (p != null) {
                val signed = signPaths(client, listOf(p.avatarUrl))
                avatarUrl = mediaUrl(p.avatarUrl, signed)
            }
        }.onFailure {
            android.util.Log.e("WanasPkgA", "my card ${it.message}")
            failed = true
        }
        loading = false
    }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(StringsA.MyCard.title, StringsA.MyCard.backDesc, onBack)
        when {
            loading -> PkgLoading()
            failed || me == null -> PkgError()
            else -> {
                val p = me!!
                val path = Links.profilePath(p.id, p.username)
                val link = Links.webLink(path, p.username)
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(28.dp))
                            .padding(20.dp)
                            .semantics { contentDescription = StringsA.MyCard.title },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            "ونس",
                            style = MaterialTheme.typography.displaySmall,
                            color = c.goldText,
                        )
                        Spacer(Modifier.height(12.dp))
                        PkgAvatar(url = avatarUrl, name = p.displayName ?: p.username, size = 84.dp)
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                p.displayName ?: p.username ?: StringsA.Common.unknown,
                                style = MaterialTheme.typography.titleLarge,
                                color = c.text,
                                maxLines = 1,
                            )
                            if (p.verified) {
                                Spacer(Modifier.width(4.dp))
                                VerifiedBadge(tone = p.tone, size = 17.dp)
                            }
                        }
                        p.username?.let {
                            LtrLtrText("@" + it, style = MaterialTheme.typography.bodyMedium, color = c.muted)
                        }
                        p.bio?.takeIf { it.isNotBlank() }?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.text,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.border))
                        Spacer(Modifier.height(12.dp))
                        LtrText(link, style = MaterialTheme.typography.bodySmall, color = c.goldText)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        StringsA.MyCard.hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                    Spacer(Modifier.height(12.dp))
                    PkgButton(
                        text = StringsA.MyCard.copy,
                        desc = StringsA.MyCard.copy,
                        onClick = {
                            val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                as android.content.ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("WANAS", link))
                            note = StringsA.MyCard.copied
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                    PkgOutlineButton(
                        text = StringsA.MyCard.share,
                        desc = StringsA.MyCard.share,
                        onClick = {
                            shareWanasLink(context, path, p.bio, p.username)
                            note = null
                        },
                    )
                    note?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall, color = c.goldText)
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}
