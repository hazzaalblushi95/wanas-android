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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.Person
import app.wanas.data.RemixRequest
import app.wanas.data.SupabaseClient
import app.wanas.data.ThankCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** بطاقات شكر مجهولة — توصلك من غير ما تعرف مين بعتها. */
@Composable
fun ThankCardsScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<ThankCard>?>(null) }
    var query by remember { mutableStateOf("") }
    var found by remember { mutableStateOf<List<Person>>(emptyList()) }
    var picked by remember { mutableStateOf<Person?>(null) }
    var message by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }

    fun reload() {
        scope.launch { rows = withContext(Dispatchers.IO) { client.thankCards() } }
    }
    LaunchedEffect(Unit) { reload() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .semantics { contentDescription = "شاشة بطاقات الشكر" },
    ) {
        Text(
            Lang.t("common.back"),
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من الشكر" },
        )
        Spacer(Modifier.height(6.dp))
        Text("بطاقات شكر", style = MaterialTheme.typography.titleMedium, color = c.text)
        Text(
            "بتوصل من غير اسم — الشكر بيوصل، والمرسل بيفضل مجهول",
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { q ->
                query = q
                if (q.trim().length >= 2) {
                    scope.launch { found = withContext(Dispatchers.IO) { client.findPeople(q) } }
                } else {
                    found = emptyList()
                }
            },
            label = { Text("ابعت شكر لمين؟ (اسم أو يوزر)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "بحث عن شخص" },
        )
        picked?.let { p ->
            Text(
                "هتبعت لـ ${p.name ?: "مستخدم"}",
                style = MaterialTheme.typography.bodySmall,
                color = c.goldText,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        if (found.isNotEmpty() && picked == null) {
            found.take(5).forEach { p ->
                Text(
                    p.name ?: "مستخدم",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.text,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .background(c.surface, RoundedCornerShape(12.dp))
                        .clickable { picked = p }
                        .padding(10.dp)
                        .semantics { contentDescription = "شخص " + (p.name ?: "مستخدم") },
                )
            }
        }
        if (picked != null) {
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("كلمة شكر") },
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "نص الشكر" },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "ابعت البطاقة",
                style = MaterialTheme.typography.labelLarge,
                color = c.text,
                modifier = Modifier
                    .background(c.surface, RoundedCornerShape(14.dp))
                    .clickable {
                        val p = picked ?: return@clickable
                        msg = "…"
                        scope.launch {
                            val err = withContext(Dispatchers.IO) { client.sendThank(p.id, message) }
                            msg = err ?: "اتبعتت — وهتوصل من غير اسمك"
                            if (err == null) {
                                message = ""
                                picked = null
                                query = ""
                                found = emptyList()
                            }
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .semantics { contentDescription = "ابعت البطاقة" },
            )
        }
        if (msg.isNotEmpty()) {
            Text(msg, style = MaterialTheme.typography.bodySmall, color = c.goldText)
        }
        Spacer(Modifier.height(10.dp))
        val list = rows
        when {
            list == null -> Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            list.isEmpty() -> Text(
                "لسه مفيش بطاقات وصلتك.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(list, key = { it.id }) { t ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .background(c.surface, RoundedCornerShape(14.dp))
                            .padding(14.dp)
                            .semantics { contentDescription = "بطاقة شكر" },
                    ) {
                        Text(
                            if (t.message.isBlank()) "حد بعتلك شكر 💛" else t.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.text,
                        )
                        Text("بطاقة شكر من شخص", style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                }
            }
        }
    }
}

/** الريمكس — تسمح/تمنع إعادة استخدام منشوراتك، وتوافق على الطلبات. */
@Composable
fun RemixScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var allow by remember { mutableStateOf(true) }
    var auto by remember { mutableStateOf(false) }
    var rows by remember { mutableStateOf<List<RemixRequest>?>(null) }
    var msg by remember { mutableStateOf("") }

    fun reload() {
        scope.launch {
            val s = withContext(Dispatchers.IO) { client.remixSettings() }
            allow = s.first
            auto = s.second
            rows = withContext(Dispatchers.IO) { client.remixRequests() }
        }
    }
    LaunchedEffect(Unit) { reload() }

    fun save(a: Boolean, au: Boolean) {
        allow = a
        auto = au
        scope.launch {
            val err = withContext(Dispatchers.IO) { client.setRemixSettings(a, au) }
            msg = err ?: "اتحفظ"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .semantics { contentDescription = "شاشة الريمكس" },
    ) {
        Text(
            Lang.t("common.back"),
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من الريمكس" },
        )
        Spacer(Modifier.height(6.dp))
        Text("الريمكس", style = MaterialTheme.typography.titleMedium, color = c.text)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "اسمح بإعادة استخدام منشوراتي",
                style = MaterialTheme.typography.bodyMedium,
                color = c.text,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = allow,
                onCheckedChange = { save(it, auto) },
                modifier = Modifier.semantics { contentDescription = "سويتش الريمكس" },
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "موافقة تلقائية",
                style = MaterialTheme.typography.bodyMedium,
                color = c.text,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = auto,
                onCheckedChange = { save(allow, it) },
                modifier = Modifier.semantics { contentDescription = "سويتش الموافقة التلقائية" },
            )
        }
        if (msg.isNotEmpty()) {
            Text(msg, style = MaterialTheme.typography.bodySmall, color = c.goldText)
        }
        Spacer(Modifier.height(10.dp))
        val list = rows
        when {
            list == null -> Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            list.isEmpty() -> Text(
                "مفيش طلبات ريمكس.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(list, key = { it.id }) { r ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .background(c.surface, RoundedCornerShape(14.dp))
                            .padding(14.dp)
                            .semantics { contentDescription = "طلب ريمكس " + r.status },
                    ) {
                        Text(
                            (if (r.incoming) "طلب داخل على منشورك" else "طلبك") + " · " + r.status,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.text,
                        )
                        if (r.incoming && r.status == "pending") {
                            Row {
                                listOf("أوافق" to true, "أرفض" to false).forEach { (label, ok) ->
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = c.goldText,
                                        modifier = Modifier
                                            .padding(top = 6.dp, end = 12.dp)
                                            .clickable {
                                                scope.launch {
                                                    val err = withContext(Dispatchers.IO) {
                                                        client.respondRemix(r.id, ok)
                                                    }
                                                    msg = err ?: if (ok) "اتوافق" else "اترفض"
                                                    reload()
                                                }
                                            }
                                            .semantics { contentDescription = label },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
