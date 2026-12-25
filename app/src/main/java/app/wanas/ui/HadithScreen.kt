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

private data class HadithItem(val text: String, val ref: String)
private data class HadithBook(val title: String, val items: List<HadithItem>)

private fun loadHadith(ctx: android.content.Context): List<HadithBook> {
    return try {
        val raw = ctx.assets.open("hadith.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val out = ArrayList<HadithBook>()
        val books = root.optJSONArray("books") ?: JSONArray()
        for (i in 0 until books.length()) {
            val b = books.getJSONObject(i)
            val itemsArr = b.optJSONArray("items") ?: JSONArray()
            val items = ArrayList<HadithItem>(itemsArr.length())
            for (j in 0 until itemsArr.length()) {
                val h = itemsArr.getJSONObject(j)
                items += HadithItem(h.optString("text"), h.optString("ref"))
            }
            out += HadithBook(b.optString("title"), items)
        }
        val topical = root.optJSONArray("items") ?: JSONArray()
        if (topical.length() > 0) {
            val items = ArrayList<HadithItem>(topical.length())
            for (j in 0 until topical.length()) {
                val h = topical.getJSONObject(j)
                val ref = listOf(h.optString("src"), h.optString("num"), h.optString("grade"))
                    .filter { it.isNotBlank() && it != "null" }
                    .joinToString(" — ")
                items += HadithItem(h.optString("text"), ref)
            }
            out += HadithBook("أحاديث في أبواب مختارة", items)
        }
        android.util.Log.i("WanasHadith", "books=${out.size} items=" + out.sumOf { it.items.size })
        out
    } catch (t: Throwable) {
        android.util.Log.e("WanasHadith", "load failed ${t.javaClass.simpleName}: ${t.message}")
        emptyList()
    }
}

@Composable
fun HadithScreen(onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val ctx = LocalContext.current
    var books by remember { mutableStateOf<List<HadithBook>?>(null) }
    var open by remember { mutableStateOf<HadithBook?>(null) }

    LaunchedEffect(Unit) {
        books = withContext(Dispatchers.IO) { loadHadith(ctx) }
    }

    val current = open
    if (current != null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .semantics { contentDescription = "باب الحديث" },
        ) {
            Text(
                Lang.t("common.back"),
                style = MaterialTheme.typography.labelLarge,
                color = c.goldText,
                modifier = Modifier
                    .clickable { open = null }
                    .padding(vertical = 6.dp)
                    .semantics { contentDescription = "رجوع من باب الحديث" },
            )
            Spacer(Modifier.height(6.dp))
            Text(current.title, style = MaterialTheme.typography.titleMedium, color = c.text)
            Spacer(Modifier.height(10.dp))
            current.items.forEachIndexed { index, h ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .background(c.surface, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                        .semantics { contentDescription = "حديث ${index + 1}" },
                ) {
                    Text(
                        h.text,
                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = Amiri, lineHeight = 32.sp),
                        color = c.text,
                        textAlign = TextAlign.End,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(h.ref, style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .semantics { contentDescription = "شاشة الحديث" },
    ) {
        Text(
            Lang.t("common.back"),
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من الحديث" },
        )
        Spacer(Modifier.height(8.dp))
        Text("الحديث الشريف", style = MaterialTheme.typography.titleMedium, color = c.text)
        Spacer(Modifier.height(4.dp))
        Text(
            "أبواب بأحاديث الصحيحين وغيرها، بنصها ومرجعها.",
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
        )
        Spacer(Modifier.height(10.dp))
        val list = books
        if (list == null) {
            Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            return@Column
        }
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(list, key = { it.title }) { b ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(c.surface, RoundedCornerShape(14.dp))
                        .clickable { open = b }
                        .padding(14.dp)
                        .semantics { contentDescription = "باب حديث ${b.title}" },
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(b.title, style = MaterialTheme.typography.bodyMedium, color = c.text)
                        Text(
                            "${b.items.size} حديث",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                    }
                }
            }
        }
    }
}
