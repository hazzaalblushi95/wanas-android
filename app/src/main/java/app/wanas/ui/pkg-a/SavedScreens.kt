package app.wanas.ui.pkg_a

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.FeedPost
import app.wanas.data.SupabaseClient
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.PostCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * /saved — المحفوظات: منشورات محفوظة من saved_posts، وكل منشور بيتشال من القايمة
 * لما تتضغط «شيل من المحفوظات». (متجهّز لحد ما savedPosts/setSaved تتضاف في Supabase.kt)
 */
@Composable
fun SavedScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var posts by remember { mutableStateOf<List<FeedPost>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf<String?>(null) }

    suspend fun load() {
        failed = false
        posts = withContext(Dispatchers.IO) { client.savedPosts() }
    }

    var refreshing by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableStateOf(0) }

    LaunchedEffect(reloadKey) { runCatching { load() }.onFailure { failed = true } 
        refreshing = false
    }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(StringsA.Stories.savedTitle, StringsA.Stories.savedTitle, onBack)
        val list = posts
        when {
            failed -> PkgError(onRetry = { scope.launch { runCatching { load() } } })
            list == null -> PkgLoading()
            list.isEmpty() -> PkgEmpty(StringsA.Stories.savedEmpty)
            else -> PkgRefresh(
                refreshing = refreshing,
                onRefresh = {
                    refreshing = true
                    reloadKey += 1
                },
            ) {
                LazyColumn(Modifier.fillMaxSize()) {
                                items(list, key = { it.id }) { p ->
                                    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp)) {
                                        PostCard(post = p)
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(top = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                StringsA.Stories.unsave,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.muted,
                                                modifier = Modifier
                                                    .background(c.surface2, RoundedCornerShape(999.dp))
                                                    .clickable(enabled = busy != p.id) {
                                                        busy = p.id
                                                        note = null
                                                        scope.launch {
                                                            val ok = withContext(Dispatchers.IO) { client.setSaved(p.id, false) }
                                                            if (ok) {
                                                                posts = posts?.filterNot { it.id == p.id }
                                                            } else {
                                                                note = StringsA.Stories.unsaveFailed
                                                            }
                                                            busy = null
                                                        }
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                                    .semantics { contentDescription = StringsA.Stories.unsave },
                                            )
                                        }
                                    }
                                }
                                item {
                                    note?.let {
                                        Text(
                                            it,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.goldText,
                                            modifier = Modifier.padding(16.dp),
                                        )
                                    }
                                    Spacer(Modifier.height(24.dp))
                                }
                            }
            }
        }
    }
}

/** /tagged-posts — المنشورات اللي أنا موسوم فيها (post_tags → posts). */
@Composable
fun TaggedPostsScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var posts by remember { mutableStateOf<List<FeedPost>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var confirmId by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf<String?>(null) }

    var refreshing by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableStateOf(0) }

    LaunchedEffect(reloadKey) {
        runCatching {
            val handle = withContext(Dispatchers.IO) { client.profile() }?.username
            posts = if (handle.isNullOrBlank()) emptyList() else withContext(Dispatchers.IO) { client.taggedPosts(handle) }
        }.onFailure {
            android.util.Log.e("WanasPkgA", "tagged ${it.message}")
            failed = true
        }
    
        refreshing = false
    }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(StringsA.Stories.taggedTitle, StringsA.Stories.taggedTitle, onBack)
        val list = posts
        when {
            failed -> PkgError()
            list == null -> PkgLoading()
            list.isEmpty() -> PkgEmpty(StringsA.Stories.taggedEmpty)
            else -> PkgRefresh(
                refreshing = refreshing,
                onRefresh = {
                    refreshing = true
                    reloadKey += 1
                },
            ) {
                LazyColumn(Modifier.fillMaxSize()) {
                                items(list, key = { it.id }) { p ->
                                    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp)) {
                                        PostCard(post = p)
                                        Spacer(Modifier.height(4.dp))
                                        if (confirmId == p.id) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    StringsA.Stories.removeTagConfirm,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = c.text,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Text(
                                                    if (busy == p.id) StringsA.Common.saving else StringsA.Stories.remove,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = Color(0xFF000000),
                                                    modifier = Modifier
                                                        .background(c.gold, RoundedCornerShape(999.dp))
                                                        .clickable(enabled = busy != p.id) {
                                                            busy = p.id
                                                            note = null
                                                            scope.launch {
                                                                val ok = withContext(Dispatchers.IO) { client.removeMyTag(p.id) }
                                                                if (ok) {
                                                                    posts = posts?.filterNot { it.id == p.id }
                                                                    note = StringsA.Stories.removed
                                                                } else {
                                                                    note = StringsA.Stories.removeFailed
                                                                }
                                                                confirmId = null
                                                                busy = null
                                                            }
                                                        }
                                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                                        .semantics { contentDescription = StringsA.Stories.remove },
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    StringsA.Common.cancel,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = c.muted,
                                                    modifier = Modifier
                                                        .background(c.surface2, RoundedCornerShape(999.dp))
                                                        .clickable(enabled = busy != p.id) { confirmId = null }
                                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                                )
                                            }
                                        } else {
                                            Text(
                                                StringsA.Stories.removeTag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.muted,
                                                modifier = Modifier
                                                    .background(c.surface2, RoundedCornerShape(999.dp))
                                                    .clickable { confirmId = p.id; note = null }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                                    .semantics { contentDescription = StringsA.Stories.removeTag },
                                            )
                                        }
                                        note?.let {
                                            Spacer(Modifier.height(4.dp))
                                            Text(it, style = MaterialTheme.typography.labelSmall, color = c.goldText)
                                        }
                                    }
                                }
                                item { Spacer(Modifier.height(24.dp)) }
                            }
            }
        }
    }
}
