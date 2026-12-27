package app.wanas.ui.pkg_b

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.PageRow
import app.wanas.data.Person
import app.wanas.data.SearchHit
import app.wanas.data.SupabaseClient
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.LtrText
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * `/discover` — بحث حقيقي على السيرفر: ناس من `profiles` (`findPeople`)،
 * منشورات من `posts` (`searchPosts`)، ومجالس من `majlis_rooms` (`searchRooms`)،
 * وآخر البحثات من نفس مخزن `search_recent` اللي التطبيق بيستخدمه.
 *
 * قبل ما يكتب: آخر بحثاته + مجالس مفتوحة + صفحات ونس. كل صف بيفتح راوته عبر `onOpen`.
 */
@Composable
fun DiscoverScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("people") }
    var loading by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    var people by remember { mutableStateOf<List<Person>>(emptyList()) }
    var posts by remember { mutableStateOf<List<SearchHit>>(emptyList()) }
    var rooms by remember { mutableStateOf<List<SearchHit>>(emptyList()) }
    var recent by remember { mutableStateOf<List<String>>(emptyList()) }
    var openRooms by remember { mutableStateOf<List<SearchHit>>(emptyList()) }
    var pages by remember { mutableStateOf<List<PageRow>>(emptyList()) }

    fun runSearch(term: String) {
        val t = term.trim()
        if (t.length < 2) return
        loading = true
        searched = true
        scope.launch {
            val p = withContext(Dispatchers.IO) { client.findPeople(t) }
            val po = withContext(Dispatchers.IO) { client.searchPosts(t) }
            val ro = withContext(Dispatchers.IO) { client.searchRooms(t) }
            withContext(Dispatchers.IO) { client.addSearchTerm(t, "discover") }
            people = p
            posts = po
            rooms = ro
            recent = withContext(Dispatchers.IO) { client.searchHistory() }
            loading = false
            android.util.Log.i(
                "WanasDiscoverB",
                "DISCOVER q=" + t + " people=" + p.size + " posts=" + po.size + " rooms=" + ro.size,
            )
        }
    }

    LaunchedEffect(Unit) {
        recent = withContext(Dispatchers.IO) { client.searchHistory() }
        val r = withContext(Dispatchers.IO) { client.rooms(10) }
        openRooms = r.map { SearchHit(it.id, it.title, "room") }
        pages = withContext(Dispatchers.IO) { client.otherPages() }
    }

    BScreen(
        title = StringsB.s("discover.title"),
        backDesc = "رجوع من اكتشف",
        onBack = onBack,
    ) {
        Column(modifier = Modifier.fillMaxSize().semantics { contentDescription = "شاشة اكتشف" }) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surface)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    if (q.isEmpty()) {
                        Text(
                            text = StringsB.s("discover.hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                    }
                    BasicTextField(
                        value = q,
                        onValueChange = { if (it.length <= 60) q = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = c.text),
                        cursorBrush = SolidColor(c.gold),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { runSearch(q) }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = "خانة بحث اكتشف" },
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "دوّر",
                    style = MaterialTheme.typography.labelLarge,
                    color = c.background,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(c.gold)
                        .clickable { runSearch(q) }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .semantics { contentDescription = "ابدأ البحث" },
                )
            }

            if (searched) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BChip(StringsB.s("discover.people") + " " + people.size, tab == "people", "نتايج الناس") { tab = "people" }
                    BChip(StringsB.s("discover.posts") + " " + posts.size, tab == "posts", "نتايج المنشورات") { tab = "posts" }
                    BChip(StringsB.s("discover.rooms") + " " + rooms.size, tab == "rooms", "نتايج المجالس") { tab = "rooms" }
                }
            }

            when {
                loading -> BState(StringsB.s("common.loading"), "البحث شغال")
                searched && (people.isEmpty() && posts.isEmpty() && rooms.isEmpty()) ->
                    BState(StringsB.s("discover.noResults"), "مفيش نتايج")
                searched && tab == "people" -> LazyColumn(Modifier.fillMaxSize()) {
                    items(people, key = { it.id }) { p ->
                        PersonRow(p) { app.wanas.ui.Nav.to("/user/" + p.id) }
                    }
                }
                searched && tab == "posts" -> LazyColumn(Modifier.fillMaxSize()) {
                    items(posts, key = { it.id }) { h ->
                        HitRow(h) { app.wanas.ui.Nav.to("/post/" + h.id) }
                    }
                }
                searched && tab == "rooms" -> LazyColumn(Modifier.fillMaxSize()) {
                    items(rooms, key = { it.id }) { h ->
                        HitRow(h) { app.wanas.ui.Nav.to("/council/" + h.id) }
                    }
                }
                else -> LazyColumn(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
                    if (recent.isNotEmpty()) {
                        item {
                            Text(
                                text = StringsB.s("discover.recent"),
                                style = MaterialTheme.typography.labelLarge,
                                color = c.muted,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(recent) { term ->
                                    BChip(term, false, "بحث سابق " + term) {
                                        q = term
                                        runSearch(term)
                                    }
                                }
                            }
                        }
                    }
                    if (openRooms.isNotEmpty()) {
                        item {
                            Text(
                                text = StringsB.s("discover.rooms"),
                                style = MaterialTheme.typography.labelLarge,
                                color = c.muted,
                                modifier = Modifier.padding(top = 14.dp, bottom = 8.dp),
                            )
                        }
                        items(openRooms, key = { "room-" + it.id }) { h ->
                            HitRow(h) { app.wanas.ui.Nav.to("/council/" + h.id) }
                        }
                    }
                    if (pages.isNotEmpty()) {
                        item {
                            Text(
                                text = StringsB.s("discover.pages"),
                                style = MaterialTheme.typography.labelLarge,
                                color = c.muted,
                                modifier = Modifier.padding(top = 14.dp, bottom = 8.dp),
                            )
                        }
                        items(pages, key = { "page-" + it.id }) { p ->
                            HitRow(SearchHit(p.id, p.name, "page")) { app.wanas.ui.Nav.to("/page/" + p.id) }
                        }
                    }
                    item {
                        Text(
                            text = StringsB.s("discover.typeMore"),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonRow(p: Person, onClick: () -> Unit) {
    val c = LocalWanasColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp)
            .semantics { contentDescription = "افتح " + (p.name ?: "مستخدم") },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(CircleShape).background(c.surface2),
            contentAlignment = Alignment.Center,
        ) {
            val avatar = p.avatarUrl
            if (avatar != null) {
                AsyncImage(
                    model = avatar,
                    contentDescription = "صورة " + (p.name ?: ""),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(38.dp).clip(CircleShape),
                )
            } else {
                Text(
                    text = (p.name ?: "و").trim().take(1),
                    style = MaterialTheme.typography.labelMedium,
                    color = c.goldText,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(text = p.name ?: "مستخدم", style = MaterialTheme.typography.bodyMedium, color = c.text)
            val u = p.username
            if (!u.isNullOrBlank()) {
                LtrText(text = "@" + u, style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
        }
    }
}

@Composable
private fun HitRow(h: SearchHit, onClick: () -> Unit) {
    val c = LocalWanasColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics { contentDescription = "افتح " + h.title.take(30) },
    ) {
        Text(
            text = h.title,
            style = MaterialTheme.typography.bodyMedium,
            color = c.text,
            maxLines = 3,
        )
        Text(
            text = kindLabel(h.kind),
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
            fontSize = 10.sp,
        )
    }
}

/** مفتاح النوع بيتحوّل لعربي — ممنوع يظهر للمستخدم مفتاح خام زي room/page. */
private fun kindLabel(kind: String): String = when (kind.lowercase()) {
    "room", "majlis", "council" -> "مجلس"
    "page" -> "صفحة"
    "post" -> "منشور"
    "user", "profile", "people" -> "حساب"
    "squad" -> "شلة"
    "live" -> "بث"
    else -> "نتيجة"
}
