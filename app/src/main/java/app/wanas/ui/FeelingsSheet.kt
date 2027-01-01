package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.wanas.ui.icons.IonIcon
import org.json.JSONObject

data class Feeling(val label: String, val emoji: String)
data class FeelingGroup(val title: String, val items: List<Feeling>)

/** قائمة المشاعر الكاملة — نفس `FEELING_GROUPS` في RN بالحرف (٤٧ شعور في ٣ أقسام). */
val FEELING_GROUPS: List<FeelingGroup> = listOf(
    FeelingGroup(
        "إيجابية",
        listOf(
            Feeling("سعيد", "\uD83D\uDE04"), Feeling("مبسوط", "\uD83E\uDD29"), Feeling("مرتاح", "\uD83D\uDE0C"),
            Feeling("متحمس", "\uD83E\uDD17"), Feeling("ممتن", "\uD83D\uDE4F"), Feeling("يشعر بالفرح", "\uD83E\uDD73"),
            Feeling("يشعر بالحب", "\uD83E\uDD70"), Feeling("متفائل", "\uD83C\uDF08"), Feeling("فخور", "\uD83D\uDE0E"),
            Feeling("مسترخي", "\uD83E\uDDD8"), Feeling("محظوظ", "\uD83C\uDF40"), Feeling("مبسوط جدًا", "\uD83D\uDE01"),
            Feeling("مليان طاقة", "\u26A1"), Feeling("يشعر بالأمان", "\uD83D\uDEE1\uFE0F"), Feeling("يشعر بالإلهام", "\uD83D\uDCA1"),
            Feeling("راضي", "\uD83D\uDE0A"), Feeling("يشعر بالبركة", "\u2728"), Feeling("يشعر بالنشاط", "\uD83D\uDCAA"),
        ),
    ),
    FeelingGroup(
        "سلبية",
        listOf(
            Feeling("حزين", "\uD83D\uDE14"), Feeling("متوتر", "\uD83D\uDE30"), Feeling("قلقان", "\uD83D\uDE1F"),
            Feeling("يشعر بالضيق", "\uD83D\uDE23"), Feeling("غاضب", "\uD83D\uDE20"), Feeling("محبط", "\uD83D\uDE1E"),
            Feeling("مرهق", "\uD83D\uDE29"), Feeling("زعلان", "\uD83D\uDE22"), Feeling("يشعر بالتوتر", "\uD83D\uDE2C"),
            Feeling("يشعر بالمرض", "\uD83E\uDD12"), Feeling("وحيد", "\uD83E\uDD7A"), Feeling("خايف", "\uD83D\uDE28"),
            Feeling("مشتاق", "\uD83D\uDCAD"), Feeling("يشعر بالملل", "\uD83D\uDE11"), Feeling("يشعر بالذنب", "\uD83D\uDE13"),
            Feeling("محرج", "\uD83D\uDE33"), Feeling("مصدوم", "\uD83D\uDE31"), Feeling("مضغوط", "\uD83D\uDE24"),
            Feeling("يشعر بالحنين", "\uD83D\uDD70\uFE0F"),
        ),
    ),
    FeelingGroup(
        "حالات",
        listOf(
            Feeling("نعسان", "\uD83D\uDE34"), Feeling("جعان", "\uD83C\uDF7D\uFE0F"), Feeling("مفكر", "\uD83E\uDD14"),
            Feeling("مشوّش", "\uD83D\uDE35"), Feeling("مستغرب", "\uD83E\uDD28"), Feeling("مستعد", "\uD83D\uDE80"),
            Feeling("يشعر بالحيرة", "\uD83D\uDE15"), Feeling("يشعر بالتعب", "\uD83E\uDD71"), Feeling("في مزاج رايق", "\u2615"),
            Feeling("يشعر بالدهشة", "\uD83D\uDE32"),
        ),
    ),
)

const val FEELINGS_USAGE_KEY = "wanas.feelings.usage"

/** تطبيع عربي — نفس `norm` في RN (تشكيل + أ/إ/آ + ة + ى). */
fun normFeeling(s: String): String = s
    .replace(Regex("[\u064B-\u065F\u0670]"), "")
    .replace(Regex("[\u0623\u0625\u0622]"), "\u0627")
    .replace("\u0629", "\u0647")
    .replace("\u0649", "\u064A")
    .lowercase()

/**
 * ورقة المشاعر — المكافئ لـ`components/feelings-sheet.tsx`:
 * «إيه شعورك؟» + بحث + «الأكثر استخدامًا» + ٣ أقسام، والاختيار بيرجع «الاسم + الإيموجي»
 * وبيتسجل في عدّاد الاستخدام (نفس مفتاح RN).
 */
@Composable
fun FeelingsSheet(
    visible: Boolean,
    onClose: () -> Unit,
    onSelect: (String) -> Unit,
    usageOverride: Map<String, Int>? = null,
) {
    if (!visible) return
    val c = LocalWanasColors.current
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("wanas_feelings", android.content.Context.MODE_PRIVATE) }
    var q by remember { mutableStateOf("") }
    var usage by remember { mutableStateOf<Map<String, Int>>(usageOverride ?: emptyMap()) }

    LaunchedEffect(visible) {
        q = ""
        if (usageOverride == null) {
            usage = runCatching {
                val raw = prefs.getString(FEELINGS_USAGE_KEY, null) ?: return@runCatching emptyMap()
                val o = JSONObject(raw)
                o.keys().asSequence().associateWith { o.optInt(it) }
            }.getOrDefault(emptyMap())
        }
    }

    val all = FEELING_GROUPS.flatMap { it.items }
    val needle = normFeeling(q.trim())
    val top = all.filter { (usage[it.label] ?: 0) > 0 }
        .sortedByDescending { usage[it.label] ?: 0 }
        .take(6)
    val groups = FEELING_GROUPS.map { g -> g.copy(items = g.items.filter { needle.isEmpty() || normFeeling(it.label).contains(needle) }) }
        .filter { it.items.isNotEmpty() }

    fun pick(f: Feeling) {
        val next = usage + (f.label to ((usage[f.label] ?: 0) + 1))
        usage = next
        val o = JSONObject()
        next.forEach { (k, v) -> o.put(k, v) }
        prefs.edit().putString(FEELINGS_USAGE_KEY, o.toString()).apply()
        android.util.Log.i("WanasFeelings", "FEELING_PICK label_len=" + f.label.length + " total=" + next.values.sum())
        onSelect(f.label + " " + f.emoji)
        onClose()
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(androidx.compose.ui.graphics.Color(0x8C000000))
                .clickable { onClose() }
                .testTag("feelings-sheet"),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxSize(0.85f)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(c.background)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(c.muted)
                        .align(Alignment.CenterHorizontally),
                )
                Text("إيه شعورك؟", color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.surface2)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IonIcon(name = "search", size = 18.dp, tint = c.goldText)
                    BasicTextField(
                        value = q,
                        onValueChange = { q = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                        modifier = Modifier.weight(1f).testTag("feelings-search"),
                        decorationBox = { inner ->
                            if (q.isEmpty()) Text("ابحث عن شعور", color = c.muted, fontSize = 13.sp)
                            inner()
                        },
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (needle.isEmpty() && top.isNotEmpty()) {
                        Text("الأكثر استخدامًا", color = c.muted, fontSize = 12.sp)
                        FeelingGrid(top, c) { pick(it) }
                    }
                    groups.forEach { g ->
                        Text(g.title, color = c.muted, fontSize = 12.sp)
                        FeelingGrid(g.items, c) { pick(it) }
                    }
                    if (groups.isEmpty()) {
                        Text("مفيش شعور بالاسم ده", color = c.muted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun FeelingGrid(items: List<Feeling>, c: WanasColors, onPick: (Feeling) -> Unit) {
    // صفوف من ٣ — شبكة بسيطة من غير lazy عشان تفضل جوه الـscroll
    items.chunked(3).forEach { row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            row.forEach { f ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.surface2)
                        .clickable { onPick(f) }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("feeling-" + f.label),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(f.label, color = c.text, fontSize = 12.sp)
                }
            }
            repeat(3 - row.size) { Box(Modifier.weight(1f)) }
        }
    }
}
