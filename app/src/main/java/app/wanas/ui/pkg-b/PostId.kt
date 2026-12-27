package app.wanas.ui.pkg_b

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.FeedPost
import app.wanas.data.Links
import app.wanas.data.Reactor
import app.wanas.data.SupabaseClient
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.LtrText
import app.wanas.ui.PostCard
import app.wanas.ui.shareWanasLink
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * `/post/[id]` — منشور واحد كامل: نصه وميديته، التفاعل من نفس جدول post_reactions،
 * قايمة اللي تفاعلوا من profiles، مشاركة الرابط الحقيقي، وإبلاغ في content_reports.
 *
 * القراءة بس من غير أي تعديل على المنشور نفسه؛ التفاعل والإبلاغ هما الكتابتين الوحيدتين.
 */
@Composable
fun PostIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val c = LocalWanasColors.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val postId = bid(arg, "post")

    var post by remember { mutableStateOf<FeedPost?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var counts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var mine by remember { mutableStateOf<String?>(null) }
    var reactors by remember { mutableStateOf<List<Reactor>?>(null) }
    var reactorsOpen by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }

    fun load() {
        if (postId == null) {
            loaded = true
            failed = true
            return
        }
        loaded = false
        failed = false
        scope.launch {
            val p = withContext(Dispatchers.IO) { client.postById(postId) }
            if (p == null) {
                post = null
                loaded = true
                failed = true
                return@launch
            }
            val rows = withContext(Dispatchers.IO) { client.reactions(listOf(p.id)) }
            val uid = client.userId
            counts = rows.groupingBy { it.reaction }.eachCount()
            mine = rows.firstOrNull { it.userId == uid }?.reaction
            post = p
            loaded = true
            android.util.Log.i(
                "WanasPostB",
                "POST_OPEN id=" + p.id + " reactions=" + rows.size + " mine=" + mine,
            )
        }
    }

    LaunchedEffect(postId) { load() }

    BScreen(
        title = StringsB.s("post.title"),
        backDesc = "رجوع من المنشور",
        onBack = onBack,
    ) {
        when {
            !loaded -> BState(StringsB.s("common.loading"), "المنشور بيتحمّل")
            failed || post == null -> BState(StringsB.s("post.notFound"), "المنشور مش موجود")
            else -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
                    .semantics { contentDescription = "شاشة منشور" },
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val p = post!!
                PostCard(
                    post = p,
                    counts = counts,
                    mine = mine,
                    onToggleReaction = { next ->
                        val prev = mine
                        val before = counts
                        val optimistic = counts.toMutableMap()
                        if (prev != null) {
                            optimistic[prev] = ((optimistic[prev] ?: 1) - 1).coerceAtLeast(0)
                        }
                        if (next != null) optimistic[next] = (optimistic[next] ?: 0) + 1
                        counts = optimistic
                        mine = next
                        note = null
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { client.setReaction(p.id, next, prev) }
                            android.util.Log.i("WanasPostB", "POST_REACTION id=" + p.id + " to=" + next + " ok=" + ok)
                            if (!ok) {
                                counts = before
                                mine = prev
                                note = StringsB.s("post.reactionFailed")
                            }
                        }
                    },
                    onShowReactors = {
                        reactorsOpen = true
                        scope.launch {
                            val list = withContext(Dispatchers.IO) { client.reactors(listOf(p.id)) }
                            reactors = list
                            android.util.Log.i("WanasPostB", "POST_REACTORS id=" + p.id + " count=" + list.size)
                        }
                    },
                    onShare = {
                        shareWanasLink(ctx, Links.postPath(p.id), p.body.take(60), p.authorUsername)
                    },
                )

                if (note != null) {
                    Text(
                        text = note!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.red,
                        modifier = Modifier.semantics { contentDescription = "رسالة خطأ في المنشور" },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ActionPill(
                        label = StringsB.s("post.reactors") + " · " + counts.values.sum(),
                        desc = "اعرض اللي تفاعلوا",
                        gold = false,
                    ) {
                        reactorsOpen = true
                        scope.launch {
                            val list = withContext(Dispatchers.IO) { client.reactors(listOf(p.id)) }
                            reactors = list
                        }
                    }
                    ActionPill(
                        label = StringsB.s("post.share"),
                        desc = "شارك رابط المنشور",
                        gold = false,
                    ) {
                        shareWanasLink(ctx, Links.postPath(p.id), p.body.take(60), p.authorUsername)
                    }
                    ActionPill(
                        label = StringsB.s("post.report"),
                        desc = "أبلغ عن المنشور",
                        gold = false,
                    ) {
                        scope.launch {
                            val err = withContext(Dispatchers.IO) {
                                client.reportContent(
                                    reason = "إبلاغ عن منشور من شاشة المنشور",
                                    kind = "post",
                                    postId = p.id,
                                )
                            }
                            note = err ?: StringsB.s("post.reported")
                            android.util.Log.i("WanasPostB", "POST_REPORT id=" + p.id + " err=" + err)
                        }
                    }
                }

                if (reactorsOpen) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.surface)
                            .padding(12.dp)
                            .semantics { contentDescription = "قايمة اللي تفاعلوا" },
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = StringsB.s("post.reactors"),
                                style = MaterialTheme.typography.labelLarge,
                                color = c.goldText,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = StringsB.s("common.close"),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
                                modifier = Modifier
                                    .clickable { reactorsOpen = false }
                                    .padding(6.dp)
                                    .semantics { contentDescription = "اقفل قايمة اللي تفاعلوا" },
                            )
                        }
                        val list = reactors
                        when {
                            list == null -> Text(
                                text = StringsB.s("common.loading"),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
                            )
                            list.isEmpty() -> Text(
                                text = StringsB.s("post.noReactors"),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
                            )
                            else -> list.forEach { r ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier.size(30.dp).clip(CircleShape).background(c.surface2),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        val avatar = r.avatarUrl
                                        if (avatar != null) {
                                            AsyncImage(
                                                model = avatar,
                                                contentDescription = "صورة " + r.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(30.dp).clip(CircleShape),
                                            )
                                        } else {
                                            Text(
                                                text = r.name.trim().take(1),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.goldText,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = r.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = c.text,
                                        )
                                        if (r.username.isNotEmpty()) {
                                            LtrText(
                                                text = "@" + r.username,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = c.muted,
                                            )
                                        }
                                    }
                                    Text(text = r.reaction, fontSize = 12.sp, color = c.muted)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/** زرار صغير على شكل كبسولة — بيتستخدم في شريط أفعال المنشور. */
@Composable
private fun ActionPill(label: String, desc: String, gold: Boolean, onClick: () -> Unit) {
    val c = LocalWanasColors.current
    Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = if (gold) c.background else c.muted,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (gold) c.gold else c.surface)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .semantics { contentDescription = desc },
    )
}
