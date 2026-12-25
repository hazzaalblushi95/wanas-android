package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject

data class AsmaName(val n: Int, val name: String, val tr: String)
data class QuranDua(val ref: String, val surah: Int, val text: String)

@Composable
private fun loadJson(file: String): JSONObject? {
    val ctx = LocalContext.current
    return remember(file) {
        try {
            JSONObject(ctx.assets.open(file).bufferedReader().use { it.readText() })
        } catch (e: Exception) {
            null
        }
    }
}

/** أسماء الله الحسنى — ٩٩ اسم من assets/asma.json. */
@Composable
fun AsmaScreen(onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val json = loadJson("asma.json")
    val names = remember(json) {
        val list = ArrayList<AsmaName>()
        try {
            val arr = json?.optJSONArray("items") ?: return@remember list
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list += AsmaName(o.optInt("n"), o.optString("name"), o.optString("tr"))
            }
        } catch (e: Exception) {
            android.util.Log.e("WanasAsma", "parse ${e.message}")
        }
        android.util.Log.i("WanasAsma", "count=" + list.size)
        list
    }
    var picked by remember { mutableStateOf<AsmaName?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .semantics { contentDescription = "شاشة أسماء الله الحسنى" },
    ) {
        Text(
            Lang.t("common.back"),
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من الأسماء" },
        )
        Spacer(Modifier.height(6.dp))
        Text("أسماء الله الحسنى", style = MaterialTheme.typography.titleMedium, color = c.text)
        Text(
            "٩٩ اسم · اضغط على الاسم تشوف النطق",
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
        )
        Spacer(Modifier.height(10.dp))
        picked?.let { p ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(c.surface, RoundedCornerShape(16.dp))
                    .padding(14.dp)
                    .semantics { contentDescription = "الاسم المختار" },
            ) {
                Column {
                    Text(
                        p.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = Amiri),
                        color = c.goldText,
                    )
                    Text("${p.n} · ${p.tr}", style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(names, key = { it.n }) { a ->
                Box(
                    modifier = Modifier
                        .padding(3.dp)
                        .fillMaxWidth()
                        .background(c.surface, RoundedCornerShape(12.dp))
                        .clickable { picked = a }
                        .padding(vertical = 12.dp, horizontal = 8.dp)
                        .semantics { contentDescription = "اسم " + a.n },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        a.name,
                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = Amiri),
                        color = c.text,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** أدعية القرآن — ٤٦ دعاء من نص القرآن كما هو في assets/quran_duas.json. */
@Composable
fun QuranDuasScreen(onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val json = loadJson("quran_duas.json")
    val duas = remember(json) {
        val list = ArrayList<QuranDua>()
        try {
            val arr = json?.optJSONArray("items") ?: return@remember list
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list += QuranDua(o.optString("ref"), o.optInt("surah"), o.optString("text"))
            }
        } catch (e: Exception) {
            android.util.Log.e("WanasQuranDuas", "parse ${e.message}")
        }
        android.util.Log.i("WanasQuranDuas", "count=" + list.size)
        list
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .semantics { contentDescription = "شاشة أدعية القرآن" },
    ) {
        Text(
            Lang.t("common.back"),
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من الأدعية" },
        )
        Spacer(Modifier.height(6.dp))
        Text("أدعية القرآن", style = MaterialTheme.typography.titleMedium, color = c.text)
        Text(
            "${duas.size} دعاء · النص كما هو في المصحف",
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
        )
        Spacer(Modifier.height(10.dp))
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(duas, key = { it.ref }) { d ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(c.surface, RoundedCornerShape(14.dp))
                        .padding(14.dp)
                        .semantics { contentDescription = "دعاء " + d.ref },
                ) {
                    Text("سورة ${d.surah} · ${d.ref}", style = MaterialTheme.typography.labelLarge, color = c.goldText)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        d.text,
                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = Amiri, lineHeight = 32.sp),
                        color = c.text,
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
    }
}
