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
import app.wanas.data.MemoryItem
import app.wanas.data.ProfileVisitor
import app.wanas.data.StarredMessage
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
private fun ScreenTop(title: String, desc: String, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    Text(
        Lang.t("common.back"),
        style = MaterialTheme.typography.labelLarge,
        color = c.goldText,
        modifier = Modifier
            .clickable { onBack() }
            .padding(vertical = 6.dp)
            .semantics { contentDescription = desc },
    )
    Spacer(Modifier.height(6.dp))
    Text(title, style = MaterialTheme.typography.titleMedium, color = c.text)
    Spacer(Modifier.height(10.dp))
}

/** الرسائل المميزة — من جدول starred_messages مع نص الرسالة وصاحبها. */
@Composable
fun StarredScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    var rows by remember { mutableStateOf<List<StarredMessage>?>(null) }
    LaunchedEffect(Unit) { rows = withContext(Dispatchers.IO) { client.starred() } }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .semantics { contentDescription = "شاشة الرسائل المميزة" },
    ) {
        ScreenTop("رسائل مميزة", "رجوع من المميزة", onBack)
        val list = rows
        when {
            list == null -> Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            list.isEmpty() -> Text(
                "لسه ما مميزتش أي رسالة. اضغط مطولًا على رسالة واختار «رسالة مميزة».",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(list, key = { it.id }) { m ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .background(c.surface, RoundedCornerShape(14.dp))
                            .padding(14.dp)
                            .semantics { contentDescription = "رسالة مميزة " + m.peerName },
                    ) {
                        Text(m.peerName, style = MaterialTheme.typography.labelLarge, color = c.goldText)
                        Spacer(Modifier.height(4.dp))
                        Text(m.body, style = MaterialTheme.typography.bodyMedium, color = c.text)
                    }
                }
            }
        }
    }
}

/** زوار ركنك — من جدول profile_visits. */
@Composable
fun VisitorsScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    var rows by remember { mutableStateOf<List<ProfileVisitor>?>(null) }
    LaunchedEffect(Unit) { rows = withContext(Dispatchers.IO) { client.visitors() } }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .semantics { contentDescription = "شاشة الزوار" },
    ) {
        ScreenTop("زوار ركنك", "رجوع من الزوار", onBack)
        val list = rows
        if (list == null) {
            Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            return@Column
        }
        Text(
            "${list.map { it.name }.distinct().size} زائر مختلف · ${list.size} زيارة",
            style = MaterialTheme.typography.bodyMedium,
            color = c.goldText,
        )
        Spacer(Modifier.height(8.dp))
        if (list.isEmpty()) {
            Text("لسه محدش زار ركنك.", style = MaterialTheme.typography.bodySmall, color = c.muted)
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(list) { v ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .background(c.surface, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                            .semantics { contentDescription = "زائر " + v.name },
                    ) {
                        Text(v.name, style = MaterialTheme.typography.bodyMedium, color = c.text)
                    }
                }
            }
        }
    }
}

/** ذكريات ونس — من دالة السيرفر wanas_memories. */
@Composable
fun MemoriesScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    var rows by remember { mutableStateOf<List<MemoryItem>?>(null) }
    LaunchedEffect(Unit) { rows = withContext(Dispatchers.IO) { client.memories() } }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .semantics { contentDescription = "شاشة الذكريات" },
    ) {
        ScreenTop("ذكريات ونس", "رجوع من الذكريات", onBack)
        val list = rows
        when {
            list == null -> Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            list.isEmpty() -> Text(
                "لسه مفيش ذكريات. كل سنة هتفتكر منشوراتك القديمة هنا.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(list, key = { it.id }) { m ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .background(c.surface, RoundedCornerShape(14.dp))
                            .padding(14.dp)
                            .semantics { contentDescription = "ذكرى من " + m.yearsAgo },
                    ) {
                        Text(
                            "من " + m.yearsAgo + if (m.yearsAgo == 1) " سنة" else " سنين",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.goldText,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(m.body, style = MaterialTheme.typography.bodyMedium, color = c.text)
                    }
                }
            }
        }
    }
}
