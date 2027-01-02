package app.wanas.ui.pkg_b

import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.MemoryItem
import app.wanas.data.SupabaseClient
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.arNum
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * `/ideas` — أفكار منشورات من مساعد ونس نفسه (`aiChat`): الفكرة بتيجي من السيرفر،
 * مش نص ثابت في التطبيق. زرار «فكرة تانية» بينده تاني، والفشل بيقول سببه.
 */
@Composable
fun IdeasScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var ideas by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun generate() {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            val prompt = "اقترح ٣ أفكار منشورات قصيرة بالعربي المصري لمنصة ونس الاجتماعية، " +
                "كل فكرة في سطر واحد وبعدها سطر فاضي. من غير أي مقدمات ولا شرح."
            // مهلة صريحة: لو المساعد ما ردّش في ٢٠ ثانية، الشاشة بتقول السبب وبتدّي «جرّب تاني»
            val reply = withContext(Dispatchers.IO) {
                withTimeoutOrNull(20_000L) {
                    client.aiChat(
                        listOf(
                            "system" to "انت كاتب محتوى مصري بيكتب أفكار قصيرة وطبيعية، من غير مبالغة.",
                            "user" to prompt,
                        ),
                    )
                }
            }
            busy = false
            if (reply == null) {
                error = "مقدرتش أجيب أفكار دلوقتي — جرّب تاني."
            } else {
                ideas = reply
            }
            android.util.Log.i("WanasIdeasB", "IDEAS ok=" + (reply != null) + " len=" + (reply?.length ?: 0))
        }
    }

    LaunchedEffect(Unit) { generate() }

    BScreen(
        title = "أفكار للونسة",
        backDesc = "رجوع من الأفكار",
        onBack = onBack,
        actions = {
            Text(
                text = if (busy) "بيفكر…" else "فكرة تانية",
                style = MaterialTheme.typography.labelLarge,
                color = if (busy) c.muted else c.background,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (busy) c.surface2 else c.gold)
                    .clickable(enabled = !busy) { generate() }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .semantics { contentDescription = "هات فكرة تانية" },
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .semantics { contentDescription = "شاشة أفكار المنشورات" },
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "أفكار جاهزة تنشرها أو تفتح بيها ونسة — بتتولد من مساعد ونس كل مرة.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            val err = error
            val body = ideas
            when {
                busy && body == null -> BState("بنجهز أفكار…", "الأفكار بتتولد")
                err != null -> BError(err, "خطأ في الأفكار") { generate() }
                body != null -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(c.surface)
                        .padding(14.dp),
                ) {
                    Text(text = body, style = MaterialTheme.typography.bodyMedium, color = c.text)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

/**
 * `/on-this-day` — «في مثل هذا اليوم»: من `memories()` الحقيقية، بس اللي تاريخه
 * نفس يوم النهاردة (شهر + يوم)، مرتّب بالأقدم.
 */
@Composable
fun OnThisDayScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    var rows by remember { mutableStateOf<List<MemoryItem>?>(null) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val all = withContext(Dispatchers.IO) { client.memories() }
        failed = all.isEmpty()
        val today = LocalDate.now()
        val mm = today.monthValue.toString().padStart(2, '0')
        val dd = today.dayOfMonth.toString().padStart(2, '0')
        rows = all
            .filter { it.date.contains("-$mm-$dd") || it.date.endsWith("$mm-$dd") }
            .sortedByDescending { it.yearsAgo }
        android.util.Log.i(
            "WanasOnThisDayB",
            "ONTHISDAY all=" + all.size + " matched=" + (rows?.size ?: 0) + " day=" + mm + "-" + dd,
        )
    }

    BScreen(
        title = "في مثل هذا اليوم",
        backDesc = "رجوع من في مثل هذا اليوم",
        onBack = onBack,
    ) {
        val list = rows
        when {
            list == null -> BState(StringsB.s("common.loading"), "بنشوف منشوراتك القديمة")
            // بند ٨٠: الحالة الفاضية بأيقونة كبيرة ونص (EmptyState من premium-ui)
            list.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                app.wanas.ui.EmptyState(
                    icon = "time-outline",
                    text = if (failed) "مفيش ذكريات متاحة دلوقتي." else "مفيش حاجة نشرتها في اليوم ده من سنين فاتت.",
                )
            }
            else -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .semantics { contentDescription = "شاشة في مثل هذا اليوم" },
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // بند ٨٠: عنوان القسم بأيقونة في بلاطة
                app.wanas.ui.SectionTitle(icon = "time-outline", title = "في مثل هذا اليوم")
                Text(
                    text = "اللي نشرته في " + arNum(LocalDate.now().dayOfMonth) + " من سنين فاتت:",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                )
                list.forEach { m ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.surface)
                            .padding(14.dp)
                            .semantics { contentDescription = "ذكرى من " + arNum(m.yearsAgo) + " سنة" },
                    ) {
                        Text(
                            text = if (m.yearsAgo == 1) "من سنة" else "من " + arNum(m.yearsAgo) + " سنين",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.goldText,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(text = m.body, style = MaterialTheme.typography.bodyMedium, color = c.text)
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
