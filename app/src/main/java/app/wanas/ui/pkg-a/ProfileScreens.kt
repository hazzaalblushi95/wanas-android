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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.Friends
import app.wanas.data.Person
import app.wanas.data.PrivacySettings
import app.wanas.data.Profile
import app.wanas.data.SupabaseClient
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.LtrText
import app.wanas.ui.VerifiedBadge
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * /profile-settings — تعديل ركنك الحقيقي: profiles (updateProfile) + الصور
 * (uploadProfileImage على chat-media) + الخصوصية (profiles عبر savePrivacy).
 */
@Composable
fun ProfileSettingsScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var uploading by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf<String?>(null) }

    var name by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var work by remember { mutableStateOf("") }
    var education by remember { mutableStateOf("") }
    var social by remember { mutableStateOf("") }

    var avatarPath by remember { mutableStateOf<String?>(null) }
    var coverPath by remember { mutableStateOf<String?>(null) }
    var avatarUrl by remember { mutableStateOf<String?>(null) }
    var coverUrl by remember { mutableStateOf<String?>(null) }

    var privacy by remember { mutableStateOf(PrivacySettings()) }
    var privacyBusy by remember { mutableStateOf(false) }

    suspend fun reload() {
        val fresh = withContext(Dispatchers.IO) { client.profile() }
        if (fresh == null) {
            failed = true
            loading = false
            return
        }
        failed = false
        name = fresh.displayName.orEmpty()
        username = fresh.username.orEmpty()
        bio = fresh.bio.orEmpty()
        link = fresh.linkUrl.orEmpty()
        city = fresh.city.orEmpty()
        work = fresh.work.orEmpty()
        education = fresh.education.orEmpty()
        social = fresh.socialStatus.orEmpty()
        avatarPath = fresh.avatarUrl
        coverPath = fresh.coverUrl
        val signed = signPaths(client, listOf(fresh.avatarUrl, fresh.coverUrl))
        avatarUrl = mediaUrl(fresh.avatarUrl, signed)
        coverUrl = mediaUrl(fresh.coverUrl, signed)
        privacy = withContext(Dispatchers.IO) { client.privacy() }
        loading = false
    }

    fun upload(kind: String, uri: android.net.Uri) {
        scope.launch {
            uploading = kind
            note = null
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            if (bytes == null) {
                uploading = null
                note = StringsA.Settings.saveFailed
                return@launch
            }
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            val ext = when {
                mime.contains("png") -> "png"
                mime.contains("webp") -> "webp"
                else -> "jpg"
            }
            val path = withContext(Dispatchers.IO) { client.uploadProfileImage(bytes, ext, mime) }
            if (path == null) {
                uploading = null
                note = StringsA.Settings.saveFailed
                return@launch
            }
            val field = if (kind == "cover") "cover_url" else "avatar_url"
            val ok = withContext(Dispatchers.IO) { client.updateProfile(mapOf(field to path)) }
            if (ok) {
                android.util.Log.i("WanasPkgA", "image kind=$kind saved path=$path")
                reload()
            } else {
                note = StringsA.Settings.saveFailed
            }
            uploading = null
        }
    }

    val pickAvatar = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) upload("avatar", uri)
    }
    val pickCover = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) upload("cover", uri)
    }

    LaunchedEffect(Unit) {
        runCatching { reload() }.onFailure {
            android.util.Log.e("WanasPkgA", "profile settings ${it.message}")
            failed = true
            loading = false
        }
    }

    fun saveBasics() {
        val cleanUser = username.trim().lowercase()
        if (cleanUser.isNotEmpty() && !Regex("^[a-z0-9_.]{3,20}$").matches(cleanUser)) {
            note = StringsA.Settings.usernameInvalid
            return
        }
        saving = true
        note = null
        scope.launch {
            val fields = mapOf(
                "display_name" to name.trim().ifEmpty { null },
                "username" to cleanUser.ifEmpty { null },
                "bio" to bio.trim().ifEmpty { null },
                "link_url" to link.trim().ifEmpty { null },
                "city" to city.trim().ifEmpty { null },
                "work" to work.trim().ifEmpty { null },
                "education" to education.trim().ifEmpty { null },
                "social_status" to social.trim().ifEmpty { null },
            )
            val ok = withContext(Dispatchers.IO) { client.updateProfile(fields) }
            note = if (ok) StringsA.Settings.saved else StringsA.Settings.saveFailed
            saving = false
            if (ok) reload()
        }
    }

    fun savePrivacy(next: PrivacySettings) {
        privacy = next
        privacyBusy = true
        scope.launch {
            val err = withContext(Dispatchers.IO) { client.savePrivacy(next) }
            note = if (err == null) StringsA.Settings.privacySaved else StringsA.Settings.privacyFailed
            privacyBusy = false
        }
    }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(
            title = StringsA.Settings.title,
            backDesc = StringsA.Settings.backDesc,
            onBack = onBack,
        )
        when {
            loading -> PkgLoading()
            failed -> PkgError(onRetry = { loading = true; scope.launch { reload() } })
            else -> Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                // ===== الصور =====
                PkgSectionTitle(StringsA.Settings.photos)
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(c.goldSoft)
                            .clickable {
                                pickAvatar.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            }
                            .semantics { contentDescription = StringsA.Settings.avatar },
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
                            Text(name.take(1).ifEmpty { "و" }, style = MaterialTheme.typography.titleMedium, color = c.goldText)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        PkgOutlineButton(
                            text = if (uploading == "avatar") StringsA.Settings.uploading else StringsA.Settings.avatar,
                            enabled = uploading == null,
                            desc = StringsA.Settings.avatar,
                            onClick = {
                                pickAvatar.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                        )
                        Spacer(Modifier.height(6.dp))
                        PkgOutlineButton(
                            text = if (uploading == "cover") StringsA.Settings.uploading else StringsA.Settings.cover,
                            enabled = uploading == null,
                            desc = StringsA.Settings.cover,
                            onClick = {
                                pickCover.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                        )
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(90.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surface2)
                        .clickable {
                            pickCover.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .semantics { contentDescription = StringsA.Settings.cover },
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

                Spacer(Modifier.height(14.dp))
                // ===== البيانات =====
                PkgSectionTitle(StringsA.Settings.basics)
                PkgField(StringsA.Settings.name, name, { name = it }, StringsA.Settings.name)
                PkgField(StringsA.Settings.username, username, { username = it.lowercase() }, StringsA.Settings.username)
                PkgField(StringsA.Settings.bio, bio, { bio = it }, StringsA.Settings.bio, singleLine = false)
                PkgField(StringsA.Settings.link, link, { link = it }, StringsA.Settings.link)
                PkgField(StringsA.Settings.city, city, { city = it }, StringsA.Settings.city)
                PkgField(StringsA.Settings.work, work, { work = it }, StringsA.Settings.work)
                PkgField(StringsA.Settings.education, education, { education = it }, StringsA.Settings.education)
                PkgField(StringsA.Settings.social, social, { social = it }, StringsA.Settings.social)
                PkgButton(
                    text = if (saving) StringsA.Common.saving else StringsA.Common.save,
                    enabled = !saving,
                    desc = StringsA.Common.save,
                    onClick = { saveBasics() },
                )

                Spacer(Modifier.height(16.dp))
                // ===== الخصوصية =====
                PkgSectionTitle(StringsA.Settings.privacy)
                PkgCard {
                    PkgToggleRow(
                        label = StringsA.Settings.hideFollowers,
                        on = privacy.hideFollowers,
                        desc = StringsA.Settings.hideFollowers,
                        onToggle = { if (!privacyBusy) savePrivacy(privacy.copy(hideFollowers = it)) },
                    )
                    PkgToggleRow(
                        label = StringsA.Settings.hideFollowing,
                        on = privacy.hideFollowing,
                        desc = StringsA.Settings.hideFollowing,
                        onToggle = { if (!privacyBusy) savePrivacy(privacy.copy(hideFollowing = it)) },
                    )
                    PkgToggleRow(
                        label = StringsA.Settings.hideFriends,
                        on = privacy.hideFriends,
                        desc = StringsA.Settings.hideFriends,
                        onToggle = { if (!privacyBusy) savePrivacy(privacy.copy(hideFriends = it)) },
                    )
                    PkgToggleRow(
                        label = StringsA.Settings.locked,
                        on = privacy.locked,
                        desc = StringsA.Settings.locked,
                        onToggle = { if (!privacyBusy) savePrivacy(privacy.copy(locked = it)) },
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(StringsA.Settings.tagPolicy, style = MaterialTheme.typography.bodySmall, color = c.muted)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "everyone" to StringsA.Settings.tagEveryone,
                            "friends" to StringsA.Settings.tagFriends,
                            "nobody" to StringsA.Settings.tagNobody,
                        ).forEach { (key, label) ->
                            PkgChip(
                                text = label,
                                selected = privacy.tagPolicy == key,
                                desc = StringsA.Settings.tagPolicy + " " + label,
                                onClick = { if (!privacyBusy) savePrivacy(privacy.copy(tagPolicy = key)) },
                            )
                        }
                    }
                }

                note?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = c.goldText)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/**
 * /people-list — متابعين · بتتابع · أصدقاء.
 * المتابعة من follows، والأصدقاء من friends (user_a/user_b) مع بياناتهم من profiles.
 */
@Composable
fun PeopleListScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf("followers") }
    var people by remember { mutableStateOf<List<Person>?>(null) }
    var avatars by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var busy by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }

    fun load(kind: String) {
        people = null
        failed = false
        note = null
        scope.launch {
            runCatching {
                val list = withContext(Dispatchers.IO) {
                    if (kind == "friends") {
                        val me = client.myUserId()
                        client.friendIds().take(30).mapNotNull { id ->
                            if (id == me) null else client.profileById(id)?.let {
                                Person(id = it.id, name = it.displayName, username = it.username, avatarUrl = it.avatarUrl)
                            }
                        }
                    } else {
                        client.follows(kind)
                    }
                }
                people = list
                avatars = signPaths(client, list.map { it.avatarUrl })
            }.onFailure {
                android.util.Log.e("WanasPkgA", "people list $kind ${it.message}")
                failed = true
            }
        }
    }

    LaunchedEffect(tab) { load(tab) }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(
            title = StringsA.People.title,
            backDesc = StringsA.People.backDesc,
            onBack = onBack,
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "followers" to StringsA.People.followers,
                "following" to StringsA.People.following,
                "friends" to StringsA.People.friends,
            ).forEach { (key, label) ->
                PkgChip(
                    text = label,
                    selected = tab == key,
                    desc = label,
                    onClick = { if (tab != key) tab = key },
                )
            }
        }
        val list = people
        when {
            list == null && !failed -> PkgLoading()
            failed -> PkgError(onRetry = { load(tab) })
            list == null -> PkgError(onRetry = { load(tab) })
            list.isEmpty() -> PkgEmpty(
                when (tab) {
                    "following" -> StringsA.People.emptyFollowing
                    "friends" -> StringsA.People.emptyFriends
                    else -> StringsA.People.emptyFollowers
                },
            )
            else -> LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                items(list, key = { it.id }) { p ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { app.wanas.ui.Nav.to("/user/" + p.id) }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PkgAvatar(url = mediaUrl(p.avatarUrl, avatars), name = p.name ?: p.username)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                p.name ?: p.username ?: StringsA.Common.unknown,
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.text,
                                maxLines = 1,
                            )
                            p.username?.let {
                                LtrLtrText("@" + it, style = MaterialTheme.typography.bodySmall, color = c.muted)
                            }
                        }
                        if (tab != "friends") {
                            val following = tab == "following"
                            Text(
                                if (following) StringsA.Common.unfollow else StringsA.Common.follow,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (following) c.muted else Color(0xFF000000),
                                modifier = Modifier
                                    .background(
                                        if (following) c.surface2 else c.gold,
                                        RoundedCornerShape(999.dp),
                                    )
                                    .clickable(enabled = busy != p.id) {
                                        busy = p.id
                                        note = null
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) {
                                                client.setFollow(p.id, !following)
                                            }
                                            if (!ok) note = StringsA.People.followFailed
                                            if (ok && following) {
                                                people = people?.filterNot { it.id == p.id }
                                            }
                                            busy = null
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                    .semantics { contentDescription = if (following) StringsA.Common.unfollow + " " + p.id else StringsA.Common.follow + " " + p.id },
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
        note?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = c.goldText,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
    }
}

/**
 * /friends — طلبات الصداقة الواردة + قايمة الأصدقاء + البحث وإرسال طلب.
 * كل الكتابة عن طريق RPC: send_friend_request · respond_friend_request.
 */
@Composable
fun FriendsScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var requests by remember { mutableStateOf<List<Friends.Request>>(emptyList()) }
    var requestNames by remember { mutableStateOf<Map<String, Profile>>(emptyMap()) }
    var friends by remember { mutableStateOf<List<Profile>>(emptyList()) }
    var friendAvatars by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Person>?>(null) }
    var searching by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf<String?>(null) }

    suspend fun reload() {
        loading = true
        failed = false
        val req = withContext(Dispatchers.IO) { client.friendRequests() }
        val ids = withContext(Dispatchers.IO) { client.friendIds() }
        val me = withContext(Dispatchers.IO) { client.myUserId() }
        // كل البروفايلات بالتوازي — بدل نداء ورا نداء (قايمة ٤٠ صديق كانت بتاخد دقيقة).
        val wanted = (req.map { it.fromUser } + ids.filter { it != me }.take(40)).distinct()
        val fetched = coroutineScope {
            wanted.map { id -> async(Dispatchers.IO) { id to client.profileById(id) } }.awaitAll()
        }.toMap()
        requests = req
        requestNames = fetched.filterValues { it != null }.mapValues { it.value!! }
        val list = ids.filter { it != me }.take(40).mapNotNull { fetched[it] }
        friends = list
        friendAvatars = signPaths(client, list.map { it.avatarUrl })
        loading = false
    }

    LaunchedEffect(Unit) {
        runCatching { reload() }.onFailure {
            android.util.Log.e("WanasPkgA", "friends ${it.message}")
            failed = true
            loading = false
        }
    }

    fun respond(r: Friends.Request, accept: Boolean) {
        busy = r.id
        note = null
        scope.launch {
            val ok = withContext(Dispatchers.IO) { client.respondFriendRequest(r.id, accept) }
            note = if (ok) StringsA.Friends.responded else StringsA.Friends.respondFailed
            busy = null
            reload()
        }
    }

    fun search() {
        if (query.trim().length < 2) {
            results = emptyList()
            return
        }
        searching = true
        note = null
        scope.launch {
            results = withContext(Dispatchers.IO) { client.findPeople(query) }
            searching = false
        }
    }

    fun add(id: String) {
        busy = id
        note = null
        scope.launch {
            val ok = withContext(Dispatchers.IO) { client.sendFriendRequest(id) }
            note = if (ok) StringsA.Friends.added else StringsA.Friends.addFailed
            busy = null
        }
    }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(
            title = StringsA.Friends.title,
            backDesc = StringsA.Friends.backDesc,
            onBack = onBack,
        )
        when {
            loading -> PkgLoading()
            failed -> PkgError(onRetry = { scope.launch { reload() } })
            else -> Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                // ===== الطلبات =====
                PkgSectionTitle(StringsA.Friends.requests)
                if (requests.isEmpty()) {
                    Text(StringsA.Friends.noRequests, style = MaterialTheme.typography.bodySmall, color = c.muted)
                } else {
                    requests.forEach { r ->
                        val p = requestNames[r.fromUser]
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .background(c.surface, RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PkgAvatar(url = null, name = p?.displayName ?: p?.username)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    p?.displayName ?: p?.username ?: StringsA.Common.unknown,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.text,
                                    maxLines = 1,
                                )
                                p?.username?.let {
                                    LtrLtrText("@" + it, style = MaterialTheme.typography.bodySmall, color = c.muted)
                                }
                            }
                            Text(
                                StringsA.Friends.accept,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF000000),
                                modifier = Modifier
                                    .background(c.gold, RoundedCornerShape(999.dp))
                                    .clickable(enabled = busy != r.id) { respond(r, true) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                    .semantics { contentDescription = StringsA.Friends.accept + " " + r.id },
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                StringsA.Friends.decline,
                                style = MaterialTheme.typography.labelLarge,
                                color = c.muted,
                                modifier = Modifier
                                    .background(c.surface2, RoundedCornerShape(999.dp))
                                    .clickable(enabled = busy != r.id) { respond(r, false) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                    .semantics { contentDescription = StringsA.Friends.decline + " " + r.id },
                            )
                        }
                    }
                }

                // ===== الأصدقاء =====
                Spacer(Modifier.height(10.dp))
                PkgSectionTitle(StringsA.Friends.list + " · " + arNum(friends.size))
                if (friends.isEmpty()) {
                    Text(StringsA.Friends.empty, style = MaterialTheme.typography.bodySmall, color = c.muted)
                } else {
                    friends.forEach { p ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { app.wanas.ui.Nav.to("/user/" + p.id) }
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PkgAvatar(url = mediaUrl(p.avatarUrl, friendAvatars), name = p.displayName ?: p.username)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        p.displayName ?: p.username ?: StringsA.Common.unknown,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = c.text,
                                        maxLines = 1,
                                    )
                                    if (p.verified) {
                                        Spacer(Modifier.width(4.dp))
                                        VerifiedBadge(tone = p.tone, size = 14.dp)
                                    }
                                }
                                p.username?.let {
                                    LtrLtrText("@" + it, style = MaterialTheme.typography.bodySmall, color = c.muted)
                                }
                            }
                        }
                    }
                }

                // ===== ضيف صديق =====
                Spacer(Modifier.height(14.dp))
                PkgSectionTitle(StringsA.Friends.addTitle)
                PkgField(
                    label = StringsA.Friends.searchPlaceholder,
                    value = query,
                    onChange = { query = it },
                    desc = StringsA.Friends.searchPlaceholder,
                )
                PkgOutlineButton(
                    text = if (searching) StringsA.Common.loading else StringsA.Common.search,
                    enabled = !searching,
                    desc = StringsA.Common.search,
                    onClick = { search() },
                )
                val found = results
                when {
                    found == null -> Unit
                    found.isEmpty() -> PkgEmpty(StringsA.Friends.searchPlaceholder)
                    else -> found.forEach { p ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PkgAvatar(url = null, name = p.name ?: p.username, size = 38.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    p.name ?: p.username ?: StringsA.Common.unknown,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.text,
                                    maxLines = 1,
                                )
                                p.username?.let {
                                    LtrLtrText("@" + it, style = MaterialTheme.typography.bodySmall, color = c.muted)
                                }
                            }
                            Text(
                                StringsA.Friends.add,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF000000),
                                modifier = Modifier
                                    .background(c.gold, RoundedCornerShape(999.dp))
                                    .clickable(enabled = busy != p.id) { add(p.id) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                    .semantics { contentDescription = StringsA.Friends.add + " " + p.id },
                            )
                        }
                    }
                }
                note?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = c.goldText)
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}
