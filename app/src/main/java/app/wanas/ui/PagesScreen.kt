package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.wanas.data.PageRow
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val PAGE_CATEGORIES = listOf("عام", "أعمال", "فن", "رياضة", "تعليم", "تقنية")

/** صفحات ونس — بيانات حقيقية من جدول pages، وإنشاء صفحة بهاندل. */
@Composable
fun PagesScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var pages by remember { mutableStateOf<List<PageRow>?>(null) }
    var mode by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(PAGE_CATEGORIES[0]) }
    var about by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var openPage by remember { mutableStateOf<String?>(null) }

    fun reload() {
        scope.launch {
            val list = withContext(Dispatchers.IO) { client.myPages() }
            pages = list
            android.util.Log.i("WanasPage", "screen pages=${list.size}")
        }
    }

    LaunchedEffect(Unit) { reload() }

    val current = openPage
    if (current != null) {
        PageDetail(client = client, pageId = current, onBack = { openPage = null; reload() })
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .semantics { contentDescription = "شاشة الصفحات" },
    ) {
        Text(
            "رجوع",
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من الصفحات" },
        )
        Spacer(Modifier.height(8.dp))
        Text("الصفحات", style = MaterialTheme.typography.titleMedium, color = c.text)
        Spacer(Modifier.height(4.dp))
        Text(
            "صفحة باسم وهاندل — للأعمال والفن والمحتوى.",
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
        )
        Spacer(Modifier.height(14.dp))
        Text(
            if (mode) "إلغاء" else "اعمل صفحة",
            style = MaterialTheme.typography.titleSmall,
            color = if (mode) c.text else c.background,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .background(if (mode) c.surface2 else c.gold, RoundedCornerShape(999.dp))
                .clickable { mode = !mode }
                .padding(vertical = 13.dp)
                .semantics { contentDescription = if (mode) "إلغاء الصفحة" else "اعمل صفحة" },
        )

        if (mode) {
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface, RoundedCornerShape(16.dp))
                    .padding(12.dp)
                    .semantics { contentDescription = "استمارة الصفحة" },
            ) {
                Text("اسم الصفحة", style = MaterialTheme.typography.bodySmall, color = c.muted)
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                    cursorBrush = SolidColor(c.gold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface2, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                        .semantics { contentDescription = "اسم الصفحة" },
                )
                Spacer(Modifier.height(10.dp))
                Text("الهاندل (إنجليزي/أرقام)", style = MaterialTheme.typography.bodySmall, color = c.muted)
                BasicTextField(
                    value = handle,
                    onValueChange = { handle = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                    cursorBrush = SolidColor(c.gold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface2, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                        .semantics { contentDescription = "هاندل الصفحة" },
                )
                Spacer(Modifier.height(10.dp))
                Text("التصنيف", style = MaterialTheme.typography.bodySmall, color = c.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PAGE_CATEGORIES.take(3).forEach { cat ->
                        Text(
                            cat,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (category == cat) c.background else c.text,
                            modifier = Modifier
                                .background(if (category == cat) c.gold else c.surface2, RoundedCornerShape(999.dp))
                                .clickable { category = cat }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .semantics { contentDescription = "تصنيف $cat" },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("نبذة", style = MaterialTheme.typography.bodySmall, color = c.muted)
                BasicTextField(
                    value = about,
                    onValueChange = { about = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                    cursorBrush = SolidColor(c.gold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface2, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                        .semantics { contentDescription = "نبذة الصفحة" },
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    if (busy) "…" else "أنشئ الصفحة",
                    style = MaterialTheme.typography.titleSmall,
                    color = c.background,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.gold, RoundedCornerShape(999.dp))
                        .clickable(enabled = !busy) {
                            if (name.isBlank() || handle.isBlank()) {
                                note = "اكتب اسم الصفحة والهاندل الأول"
                                return@clickable
                            }
                            busy = true
                            note = null
                            scope.launch {
                                val (ok, msg) = withContext(Dispatchers.IO) {
                                    client.createPage(name, handle, category, about)
                                }
                                note = msg
                                if (ok) {
                                    name = ""
                                    handle = ""
                                    about = ""
                                    mode = false
                                }
                                busy = false
                                reload()
                            }
                        }
                        .padding(vertical = 13.dp)
                        .semantics { contentDescription = "أنشئ الصفحة" },
                )
            }
        }

        note?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = c.goldText)
        }

        Spacer(Modifier.height(16.dp))
        Text("صفحاتي", style = MaterialTheme.typography.titleSmall, color = c.text)
        Spacer(Modifier.height(8.dp))
        val list = pages
        when {
            list == null -> Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            list.isEmpty() -> Text(
                "لسه مفيش صفحة.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            else -> list.forEach { pg ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(c.surface, RoundedCornerShape(16.dp))
                        .clickable { openPage = pg.id }
                        .padding(14.dp)
                        .semantics { contentDescription = "صف الصفحة ${pg.name}" },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(pg.name, style = MaterialTheme.typography.bodyMedium, color = c.text)
                        Text(
                            "@" + pg.handle + (pg.category?.let { " · " + it } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PageDetail(client: SupabaseClient, pageId: String, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    var page by remember { mutableStateOf<PageRow?>(null) }

    LaunchedEffect(pageId) {
        val pg = withContext(Dispatchers.IO) { client.page(pageId) }
        page = pg
        android.util.Log.i("WanasPage", "detail id=$pageId name=${pg?.name} handle=${pg?.handle}")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .semantics { contentDescription = "تفاصيل الصفحة" },
    ) {
        Text(
            "رجوع",
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من تفاصيل الصفحة" },
        )
        Spacer(Modifier.height(8.dp))
        val pg = page
        if (pg == null) {
            Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(pg.name, style = MaterialTheme.typography.titleMedium, color = c.text)
                if (pg.verified) {
                    Spacer(Modifier.padding(horizontal = 3.dp))
                    VerifiedBadge(tone = "yellow", size = 15.dp)
                }
            }
            Spacer(Modifier.height(4.dp))
            LtrText(
                text = "@" + pg.handle,
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            pg.category?.let {
                Spacer(Modifier.height(2.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
            pg.about?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium, color = c.text)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
