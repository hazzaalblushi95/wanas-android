package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.Person
import app.wanas.data.SearchHit
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** البحث — ناس ومنشورات ومجالس، مع آخر البحثات. */
@Composable
fun SearchScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("people") }
    var people by remember { mutableStateOf<List<Person>>(emptyList()) }
    var posts by remember { mutableStateOf<List<SearchHit>>(emptyList()) }
    var rooms by remember { mutableStateOf<List<SearchHit>>(emptyList()) }
    var history by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(Unit) {
        history = withContext(Dispatchers.IO) { client.searchHistory() }
    }

    fun doSearch(q: String) {
        if (q.trim().length < 2) return
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                Triple(
                    client.findPeople(q),
                    client.searchPosts(q),
                    client.searchRooms(q),
                )
            }
            people = res.first
            posts = res.second
            rooms = res.third
            android.util.Log.i(
                "WanasSearch",
                "term=$q people=${people.size} posts=${posts.size} rooms=${rooms.size}",
            )
            withContext(Dispatchers.IO) { client.addSearchTerm(q, tab) }
        }
    }

    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length < 2) {
            people = emptyList()
            posts = emptyList()
            rooms = emptyList()
            return@LaunchedEffect
        }
        kotlinx.coroutines.delay(400)
        doSearch(q)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .semantics { contentDescription = "شاشة البحث" },
    ) {
        Text(
            Lang.t("common.back"),
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من البحث" },
        )
        Spacer(Modifier.height(6.dp))
        Text("البحث", style = MaterialTheme.typography.titleMedium, color = c.text)
        Spacer(Modifier.height(10.dp))
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
            cursorBrush = SolidColor(c.gold),
            modifier = Modifier
                .fillMaxWidth()
                .background(c.surface2, RoundedCornerShape(12.dp))
                .padding(12.dp)
                .semantics { contentDescription = "خانة البحث" },
            decorationBox = { inner ->
                if (query.isEmpty()) {
                    Text("ابحث عن حد أو منشور أو مجلس", style = MaterialTheme.typography.bodyMedium, color = c.muted)
                }
                inner()
            },
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "دوّر",
            style = MaterialTheme.typography.labelLarge,
            color = c.text,
            modifier = Modifier
                .background(c.surface, RoundedCornerShape(14.dp))
                .clickable { doSearch(query) }
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .semantics { contentDescription = "زر البحث" },
        )
        Spacer(Modifier.height(10.dp))
        Row {
            listOf("people" to "ناس", "posts" to "منشورات", "rooms" to "مجالس").forEach { (key, label) ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (tab == key) c.goldText else c.muted,
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .background(c.surface, RoundedCornerShape(20.dp))
                        .clickable { tab = key }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .semantics { contentDescription = "تبويب $label" },
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        val hasResults = people.isNotEmpty() || posts.isNotEmpty() || rooms.isNotEmpty()
        if (!hasResults) {
            if (history.isNotEmpty()) {
                Text("آخر البحثات", style = MaterialTheme.typography.labelLarge, color = c.muted)
                history.forEach { h ->
                    Text(
                        h,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .background(c.surface, RoundedCornerShape(12.dp))
                            .clickable {
                                query = h
                                doSearch(h)
                            }
                            .padding(12.dp)
                            .semantics { contentDescription = "بحث سابق $h" },
                    )
                }
            } else if (query.isBlank()) {
                Text(
                    "اكتب حرفين على الأقل وابدأ البحث.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                )
            } else if (query.trim().length >= 2) {
                Text(
                    "بندوّر…",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                )
            }
            return@Column
        }
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            if (tab == "people") {
                items(people, key = { it.id }) { p ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .background(c.surface, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                            .semantics { contentDescription = "نتيجة شخص " + (p.name ?: "مستخدم") },
                    ) {
                        Text(p.name ?: "مستخدم", style = MaterialTheme.typography.bodyMedium, color = c.text)
                    }
                }
            } else if (tab == "posts") {
                items(posts, key = { it.id }) { p ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .background(c.surface, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                            .semantics { contentDescription = "نتيجة منشور" },
                    ) {
                        Text(p.title, style = MaterialTheme.typography.bodyMedium, color = c.text)
                    }
                }
            } else {
                items(rooms, key = { it.id }) { r ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .background(c.surface, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                            .semantics { contentDescription = "نتيجة مجلس " + r.title },
                    ) {
                        Text(r.title, style = MaterialTheme.typography.bodyMedium, color = c.text)
                    }
                }
            }
        }
    }
}
