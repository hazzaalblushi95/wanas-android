package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.Image
import app.wanas.data.FeedPost
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** منشور واحد مفتوح من رابط (wanas://post/<id> أو https://wanas.app/p/<id>) — بند ٢٨٨. */
@Composable
fun SinglePostScreen(client: SupabaseClient, postId: String, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    var post by remember { mutableStateOf<FeedPost?>(null) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(postId) {
        val found = withContext(Dispatchers.IO) { client.postById(postId) }
        post = found
        loaded = true
        android.util.Log.i("WanasDeepLink", "DEEPLINK_POST id=$postId shown=${found != null}")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .semantics { contentDescription = "شاشة رابط المنشور" },
    ) {
        Text(
            Lang.t("common.back"),
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من رابط المنشور" },
        )
        Spacer(Modifier.height(6.dp))
        Text("منشور من رابط", style = MaterialTheme.typography.titleMedium, color = c.text)
        Spacer(Modifier.height(10.dp))
        val p = post
        when {
            !loaded -> Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            p == null -> Text(
                "المنشور مش موجود — يمكن اتشال أو الرابط غلط",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            else -> PostCard(post = p)
        }
        Spacer(Modifier.height(20.dp))
    }
}

/** مشاركة رابط بالشيت بتاع أندرويد (بند ٢٨٨) — نفس نص RN بالحرف. */
fun shareWanasLink(context: android.content.Context, path: String, snippet: String? = null, username: String? = null) {
    val text = app.wanas.data.Links.shareText(path, snippet, username)
    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(android.content.Intent.EXTRA_TEXT, text)
    }
    android.util.Log.i("WanasDeepLink", "SHARE_SHEET path=$path len=${text.length}")
    context.startActivity(android.content.Intent.createChooser(send, "مشاركة الرابط"))
}

/** بروفايل حد من رابط (wanas://u/<username> أو https://wanas.surge.sh/u/<username>) — بند ٢٨٨. */
@Composable
fun PublicProfileScreen(
    client: SupabaseClient,
    username: String?,
    userId: String?,
    onBack: () -> Unit,
) {
    val c = LocalWanasColors.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var profile by remember { mutableStateOf<app.wanas.data.Profile?>(null) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(username, userId) {
        val found = withContext(Dispatchers.IO) {
            if (!username.isNullOrBlank()) client.profileByUsername(username) else client.profileById(userId)
        }
        profile = found
        loaded = true
        android.util.Log.i(
            "WanasDeepLink",
            "DEEPLINK_PROFILE username=$username userId=$userId found=${found != null} name=${found?.username}",
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .semantics { contentDescription = "شاشة بروفايل من رابط" },
    ) {
        Text(
            Lang.t("common.back"),
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من رابط البروفايل" },
        )
        Spacer(Modifier.height(8.dp))
        val p = profile
        when {
            !loaded -> Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            p == null -> Text(
                "الحساب مش موجود — يمكن غيّر اسمه أو الرابط غلط",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            else -> {
                Text(
                    p.displayName ?: p.username.orEmpty(),
                    style = MaterialTheme.typography.titleLarge,
                    color = c.text,
                )
                if (!p.username.isNullOrBlank()) {
                    LtrText("@" + p.username, style = MaterialTheme.typography.bodySmall, color = c.goldText)
                }
                if (!p.bio.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(p.bio, style = MaterialTheme.typography.bodyMedium, color = c.text)
                }
                val meta = listOfNotNull(p.city, p.work, p.education).filter { it.isNotBlank() }
                if (meta.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(meta.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "مشاركة الرابط",
                    style = MaterialTheme.typography.labelLarge,
                    color = c.goldText,
                    modifier = Modifier
                        .clickable {
                            shareWanasLink(
                                context,
                                app.wanas.data.Links.profilePath(p.id, p.username),
                                p.bio,
                                p.username,
                            )
                        }
                        .padding(vertical = 8.dp)
                        .semantics { contentDescription = "مشاركة رابط البروفايل" },
                )
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

/** بروفايل حد من رابط — نسخة كاملة (بند ٢٨٨): غلاف + صورة + بايو + منشورات + متابعة. */
@Composable
fun PublicProfileScreenV2(
    client: SupabaseClient,
    username: String?,
    userId: String?,
    onBack: () -> Unit,
) {
    val c = LocalWanasColors.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var profile by remember { mutableStateOf<app.wanas.data.Profile?>(null) }
    var posts by remember { mutableStateOf<List<FeedPost>>(emptyList()) }
    var following by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(username, userId) {
        val found = withContext(Dispatchers.IO) {
            if (!username.isNullOrBlank()) client.profileByUsername(username) else client.profileById(userId)
        }
        profile = found
        if (found != null) {
            posts = withContext(Dispatchers.IO) { client.postsByAuthor(found.id) }
            following = withContext(Dispatchers.IO) {
                client.follows("following", 200).any { it.id == found.id }
            }
        }
        loaded = true
        android.util.Log.i(
            "WanasDeepLink",
            "DEEPLINK_PROFILE username=$username found=${found != null} name=${found?.username} " +
                "posts=${posts.size} following=$following avatar=${found?.avatarUrl != null} bio=${found?.bio != null}",
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .semantics { contentDescription = "شاشة بروفايل من رابط" },
    ) {
        Text(
            Lang.t("common.back"),
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من رابط البروفايل" },
        )
        Spacer(Modifier.height(6.dp))
        val p = profile
        when {
            !loaded -> Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            p == null -> Text(
                "الحساب مش موجود — يمكن غيّر اسمه أو الرابط غلط",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            else -> {
                // الغلاف: هوية ونس (تدرّج ذهبي/أسود) بدل مستطيل رمادي فاضي، والصورة فوقه لو موجودة
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(c.goldSoft, c.surface2, c.background),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = androidx.compose.ui.res.painterResource(app.wanas.R.drawable.wanas_logo),
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                        alpha = 0.22f,
                        modifier = Modifier.size(64.dp),
                    )
                    if (!p.coverUrl.isNullOrBlank()) {
                        coil.compose.AsyncImage(
                            model = p.coverUrl,
                            contentDescription = "غلاف البروفايل",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(c.goldSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        // الحرف دايمًا تحت — لو الصورة مش موجودة أو فشلت تحميلها يفضل ظاهر
                        Text(
                            (p.displayName ?: p.username ?: "و").trim().take(1),
                            style = MaterialTheme.typography.headlineSmall,
                            color = c.goldText,
                        )
                        if (!p.avatarUrl.isNullOrBlank()) {
                            coil.compose.AsyncImage(
                                model = p.avatarUrl,
                                contentDescription = "صورة البروفايل",
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            p.displayName ?: p.username.orEmpty(),
                            style = MaterialTheme.typography.titleLarge,
                            color = c.text,
                        )
                        if (!p.username.isNullOrBlank()) {
                            LtrText(
                                text = "@" + p.username,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.goldText,
                            )
                        }
                    }
                }
                if (!p.bio.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(p.bio, style = MaterialTheme.typography.bodyMedium, color = c.text)
                }
                val meta = listOfNotNull(p.city, p.work, p.education).filter { it.isNotBlank() }
                if (meta.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(meta.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
                if (!p.linkUrl.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    LtrText(text = p.linkUrl, style = MaterialTheme.typography.bodySmall, color = c.blue)
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (following) "متابَع" else "متابعة",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (following) c.text else c.background,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .width(130.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (following) c.surface2 else c.gold)
                            .clickable(enabled = !busy) {
                                busy = true
                                val target = !following
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { client.setFollow(p.id, target) }
                                    if (ok) following = target
                                    busy = false
                                    android.util.Log.i(
                                        "WanasDeepLink",
                                        "DEEPLINK_PROFILE_FOLLOW target=$target ok=$ok now=$following",
                                    )
                                }
                            }
                            .padding(vertical = 10.dp)
                            .semantics { contentDescription = if (following) "إلغاء متابعة" else "متابعة" },
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "مشاركة الرابط",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.goldText,
                        modifier = Modifier
                            .clickable {
                                shareWanasLink(
                                    context,
                                    app.wanas.data.Links.profilePath(p.id, p.username),
                                    p.bio,
                                    p.username,
                                )
                            }
                            .padding(vertical = 8.dp)
                            .semantics { contentDescription = "مشاركة رابط البروفايل" },
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text("منشورات", style = MaterialTheme.typography.titleMedium, color = c.text)
                Spacer(Modifier.height(8.dp))
                if (posts.isEmpty()) {
                    Text(
                        "لسه مفيش منشورات على الحساب ده",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                } else {
                    posts.forEach { post ->
                        PostCard(post = post)
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}
