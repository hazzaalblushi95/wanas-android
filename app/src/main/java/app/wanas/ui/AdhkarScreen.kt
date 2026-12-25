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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private data class Dhikr(val text: String, val count: Int, val ref: String)
private data class DhikrChapter(val id: Int, val title: String, val items: List<Dhikr>)

/** بيقرا الأذكار من assets/adhkar.json — نفس نصوص ومراجع التطبيق الشيبّد (حصن المسلم). */
private fun loadAdhkar(ctx: android.content.Context): List<DhikrChapter> {
    return try {
        val raw = ctx.assets.open("adhkar.json").bufferedReader().use { it.readText() }
        val arr: JSONArray = JSONObject(raw).getJSONArray("chapters")
        val out = ArrayList<DhikrChapter>(arr.length())
        for (i in 0 until arr.length()) {
            val ch = arr.getJSONObject(i)
            val itemsArr = ch.optJSONArray("items") ?: JSONArray()
            val items = ArrayList<Dhikr>(itemsArr.length())
            for (j in 0 until itemsArr.length()) {
                val it2 = itemsArr.getJSONObject(j)
                items += Dhikr(
                    text = it2.optString("text"),
                    count = it2.optInt("count", 1),
                    ref = it2.optString("ref"),
                )
            }
            out += DhikrChapter(ch.optInt("id"), ch.optString("title"), items)
        }
        android.util.Log.i("WanasAdhkar", "chapters=${out.size} items=" + out.sumOf { it.items.size })
        out
    } catch (t: Throwable) {
        android.util.Log.e("WanasAdhkar", "load failed ${t.javaClass.simpleName}: ${t.message}")
        emptyList()
    }
}

/** الأذكار والرقية — فهرس + بحث + عدّاد لكل ذكر. */
@Composable
fun AdhkarScreen(onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val ctx = LocalContext.current
    var chapters by remember { mutableStateOf<List<DhikrChapter>?>(null) }
    var query by remember { mutableStateOf("") }
    var open by remember { mutableStateOf<DhikrChapter?>(null) }

    LaunchedEffect(Unit) {
        chapters = withContext(Dispatchers.IO) { loadAdhkar(ctx) }
    }

    val current = open
    if (current != null) {
        ChapterView(chapter = current, onBack = { open = null })
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .semantics { contentDescription = "شاشة الأذكار" },
    ) {
        Text(
            Lang.t("common.back"),
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من الأذكار" },
        )
        Spacer(Modifier.height(8.dp))
        Text("الأذكار والرقية", style = MaterialTheme.typography.titleMedium, color = c.text)
        Spacer(Modifier.height(4.dp))
        Text(
            "حصن المسلم — النص والمرجع زي ما هم.",
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
        )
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
                .semantics { contentDescription = "دوّر في الأذكار" },
            decorationBox = { inner ->
                if (query.isEmpty()) {
                    Text("ابحث في الأذكار", style = MaterialTheme.typography.bodyMedium, color = c.muted)
                }
                inner()
            },
        )
        Spacer(Modifier.height(10.dp))
        val list = chapters
        if (list == null) {
            Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            return@Column
        }
        val q = query.trim()
        val shown = if (q.isEmpty()) list else list.filter { ch ->
            ch.title.contains(q) || ch.items.any { it.text.contains(q) }
        }
        android.util.Log.i("WanasAdhkar", "query=$q shown=${shown.size}")
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(shown, key = { it.id }) { ch ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(c.surface, RoundedCornerShape(14.dp))
                        .clickable { open = ch }
                        .padding(14.dp)
                        .semantics { contentDescription = "باب ${ch.title}" },
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(ch.title, style = MaterialTheme.typography.bodyMedium, color = c.text)
                        Text(
                            "${ch.items.size} ذكر",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChapterView(chapter: DhikrChapter, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val counts = remember { HashMap<Int, Int>() }
    var tick by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .semantics { contentDescription = "باب الأذكار" },
    ) {
        Text(
            Lang.t("common.back"),
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من الباب" },
        )
        Spacer(Modifier.height(6.dp))
        Text(chapter.title, style = MaterialTheme.typography.titleMedium, color = c.text)
        Spacer(Modifier.height(10.dp))
        chapter.items.forEachIndexed { index, item ->
            val done = counts[index] ?: 0
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .background(c.surface, RoundedCornerShape(16.dp))
                    .clickable {
                        counts[index] = done + 1
                        tick++
                        android.util.Log.i("WanasAdhkar", "count chapter=${chapter.id} item=$index value=${done + 1}/${item.count}")
                    }
                    .padding(14.dp)
                    .semantics { contentDescription = "ذكر ${index + 1}" },
            ) {
                Text(
                    item.text,
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = Amiri, lineHeight = 32.sp),
                    color = c.text,
                    textAlign = TextAlign.End,
                )
                Spacer(Modifier.height(6.dp))
                Row {
                    Text(
                        "$done / ${item.count}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (done >= item.count) c.goldText else c.muted,
                    )
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Text(
                        item.ref,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = Amiri),
                        color = c.muted,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
