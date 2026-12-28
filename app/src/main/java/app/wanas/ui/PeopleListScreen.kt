package app.wanas.ui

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.Person
import app.wanas.data.SupabaseClient
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** المتابعون / اللي بتتابعهم — قايمة حقيقية من follows مع زر متابعة. */
@Composable
fun PeopleListScreen(client: SupabaseClient, kind: String, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var people by remember { mutableStateOf<List<Person>?>(null) }
    var avatars by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var busy by remember { mutableStateOf<String?>(null) }

    val title = when (kind) {
        "following" -> "بتتابع"
        "friends" -> "أصدقاء"
        else -> "متابعين"
    }

    LaunchedEffect(kind) {
        val list = withContext(Dispatchers.IO) { client.follows(kind) }
        people = list
        val paths = list.mapNotNull { it.avatarUrl }.filter { !it.startsWith("http") }
        if (paths.isNotEmpty()) {
            avatars = withContext(Dispatchers.IO) { client.signedMedia(paths) }
        }
    }

    Column(Modifier.fillMaxSize().semantics { contentDescription = "قايمة $title" }) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                Lang.t("common.back"),
                style = MaterialTheme.typography.bodySmall,
                color = c.goldText,
                modifier = Modifier
                    .background(c.surface2, RoundedCornerShape(999.dp))
                    .clickable { onBack() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .semantics { contentDescription = "رجوع من القايمة" },
            )
            Spacer(Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = c.text)
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.border))

        val list = people
        when {
            list == null -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("بنجيب القايمة…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
            list.isEmpty() -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("القايمة فاضية لسه.", style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(list, key = { it.id }) { p ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(c.surface2),
                            contentAlignment = Alignment.Center,
                        ) {
                            val url = avatars[p.avatarUrl] ?: p.avatarUrl?.takeIf { it.startsWith("http") }
                            if (url != null) {
                                AsyncImage(
                                    model = url,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Text(
                                    p.name?.trim()?.firstOrNull()?.toString() ?: "و",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.goldText,
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                p.name ?: p.username ?: "—",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.text,
                            )
                            p.username?.let {
                                LtrLtrText("@" + it, style = MaterialTheme.typography.bodySmall, color = c.muted)
                            }
                        }
                        val following = kind == "following"
                        Text(
                            if (following) "إلغاء المتابعة" else "متابعة",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (following) c.muted else c.background,
                            modifier = Modifier
                                .background(if (following) c.surface2 else c.gold, RoundedCornerShape(999.dp))
                                .clickable(enabled = busy != p.id) {
                                    busy = p.id
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { client.setFollow(p.id, !following) }
                                        android.util.Log.i("WanasProfile", "follow tap id=${p.id} ok=$ok")
                                        if (ok && following) {
                                            people = people?.filterNot { it.id == p.id }
                                        }
                                        busy = null
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .semantics { contentDescription = if (following) "إلغاء متابعة ${p.username ?: p.id}" else "متابعة ${p.username ?: p.id}" },
                        )
                    }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }
}
