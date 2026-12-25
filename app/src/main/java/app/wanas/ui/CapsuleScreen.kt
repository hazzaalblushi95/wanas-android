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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.Capsule
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

private fun parseUtc(s: String): Long? = try {
    val fmt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US)
    fmt.timeZone = java.util.TimeZone.getTimeZone("UTC")
    fmt.parse(s.take(19))?.time
} catch (e: Exception) {
    null
}

private fun countdown(openAt: String): String {
    val t = parseUtc(openAt) ?: return "—"
    val diff = t - System.currentTimeMillis()
    if (diff <= 0) return "فاتحة"
    val days = diff / 86_400_000L
    return when {
        days >= 365 -> "بعد ${Math.round(days / 365.0)} سنة"
        days >= 30 -> "بعد ${Math.round(days / 30.0)} شهر"
        days >= 1 -> "بعد $days يوم"
        else -> "بعد ${maxOf(1L, diff / 3_600_000L)} ساعة"
    }
}

private fun isDue(openAt: String): Boolean {
    val t = parseUtc(openAt) ?: return false
    return t <= System.currentTimeMillis()
}

/** كبسولة الزمن — تكتب رسالة لنفسك تفتح بعد شهور. */
@Composable
fun CapsuleScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<Capsule>?>(null) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var months by remember { mutableStateOf(12) }
    var msg by remember { mutableStateOf("") }

    fun reload() {
        scope.launch { rows = withContext(Dispatchers.IO) { client.capsules() } }
    }
    LaunchedEffect(Unit) { reload() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .semantics { contentDescription = "شاشة كبسولة الزمن" },
    ) {
        Text(
            Lang.t("common.back"),
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من الكبسولة" },
        )
        Spacer(Modifier.height(6.dp))
        Text("كبسولة الزمن", style = MaterialTheme.typography.titleMedium, color = c.text)
        Text(
            "اكتب رسالة لنفسك تفتح بعد شهور",
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("عنوان الكبسولة") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "عنوان الكبسولة" },
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text("الرسالة") },
            minLines = 2,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "نص الكبسولة" },
        )
        Spacer(Modifier.height(8.dp))
        Row {
            listOf(1 to "شهر", 3 to "٣ شهور", 6 to "٦ شهور", 12 to "سنة").forEach { (m, label) ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (months == m) c.goldText else c.muted,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .background(c.surface, RoundedCornerShape(20.dp))
                        .clickable { months = m }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .semantics { contentDescription = "مدة $label" },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "اقفل الكبسولة",
            style = MaterialTheme.typography.labelLarge,
            color = c.text,
            modifier = Modifier
                .background(c.surface, RoundedCornerShape(14.dp))
                .clickable {
                    msg = "…"
                    scope.launch {
                        val err = withContext(Dispatchers.IO) { client.createCapsule(title, body, months) }
                        msg = err ?: ("اتقفلت — هتفتح بعد " + months + " شهر")
                        if (err == null) {
                            title = ""
                            body = ""
                            reload()
                        }
                    }
                }
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .semantics { contentDescription = "اقفل الكبسولة" },
        )
        if (msg.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(msg, style = MaterialTheme.typography.bodySmall, color = c.goldText)
        }
        Spacer(Modifier.height(12.dp))
        val list = rows
        when {
            list == null -> Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            list.isEmpty() -> Text(
                "لسه مفيش كبسولات. أول واحدة هتفتح في الميعاد اللي تختاره.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(list, key = { it.id }) { cap ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .background(c.surface, RoundedCornerShape(14.dp))
                            .padding(14.dp)
                            .semantics { contentDescription = "كبسولة " + cap.title },
                    ) {
                        Text(cap.title, style = MaterialTheme.typography.labelLarge, color = c.goldText)
                        Text(countdown(cap.openAt), style = MaterialTheme.typography.bodySmall, color = c.muted)
                        if (isDue(cap.openAt) && cap.openedAt.isEmpty()) {
                            Text(
                                "افتحها",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.text,
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .clickable {
                                        scope.launch {
                                            val err = withContext(Dispatchers.IO) { client.openCapsule(cap.id) }
                                            msg = err ?: "اتفتحت"
                                            reload()
                                        }
                                    }
                                    .semantics { contentDescription = "افتح الكبسولة" },
                            )
                        } else if (cap.body.isNotEmpty()) {
                            Text(cap.body, style = MaterialTheme.typography.bodyMedium, color = c.text)
                        }
                    }
                }
            }
        }
    }
}
