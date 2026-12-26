package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.CreatorStats
import app.wanas.data.EarningRow
import app.wanas.data.SupabaseClient
import app.wanas.data.WithdrawRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * بند ٢٨٤ — لوحة المنشئ والأرباح، نفس شاشتي creator.tsx و earnings.tsx:
 * كل رقم هنا مقروء من الداتا بيز (posts · story_views · follows · creator_earnings)
 * والرصيد من RPC `withdraw_available`، وطلب السحب من RPC `request_withdrawal`.
 * مفيش أي حساب فلوس على العميل.
 */
@Composable
fun CreatorScreen(client: SupabaseClient, onBack: () -> Unit, onOpenPost: (String) -> Unit = {}) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var stats by remember { mutableStateOf<CreatorStats?>(null) }
    var rows by remember { mutableStateOf<List<EarningRow>>(emptyList()) }
    var available by remember { mutableStateOf<Double?>(null) }
    var withdrawals by remember { mutableStateOf<List<WithdrawRow>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var method by remember { mutableStateOf("") }
    var note by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    suspend fun load() {
        val s = withContext(Dispatchers.IO) { client.creatorStats() }
        val r = withContext(Dispatchers.IO) { client.earningsRows() }
        val a = withContext(Dispatchers.IO) { client.withdrawAvailable() }
        val w = withContext(Dispatchers.IO) { client.withdrawals() }
        stats = s
        rows = r
        available = a
        withdrawals = w
        loading = false
    }

    LaunchedEffect(Unit) { load() }

    Column(Modifier.fillMaxSize().background(c.background)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "‹ رجوع",
                style = MaterialTheme.typography.bodyMedium,
                color = c.muted,
                modifier = Modifier.clickable { onBack() }.semantics { contentDescription = "رجوع" },
            )
            Spacer(Modifier.width(12.dp))
            Text("لوحة المنشئ", style = MaterialTheme.typography.titleMedium, color = c.text)
        }
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val s = stats
            if (loading) {
                Text("بنقرأ أرقامك من الداتا بيز…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            } else if (s == null) {
                Text("مقدرتش أقرأ الأرقام دلوقتي — جرّب تاني.", style = MaterialTheme.typography.bodySmall, color = c.muted)
            } else {
                val cards = listOf(
                    "منشورات" to s.posts.toString(),
                    "تفاعلات" to s.reactions.toString(),
                    "تعليقات" to s.comments.toString(),
                    "مشاهدات القصص" to s.storyViews.toString(),
                    "متابعين" to s.followers.toString(),
                    "أرباح (جنيه)" to String.format(java.util.Locale.US, "%.2f", s.earningsEgp),
                )
                cards.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (label, value) ->
                            Column(
                                Modifier
                                    .weight(1f)
                                    .background(c.surface, RoundedCornerShape(16.dp))
                                    .padding(12.dp)
                                    .semantics { contentDescription = "بطاقة " + label },
                            ) {
                                Text(value, style = MaterialTheme.typography.titleMedium, color = c.text, fontSize = 18.sp)
                                Text(label, style = MaterialTheme.typography.labelSmall, color = c.muted, fontSize = 11.sp)
                            }
                        }
                    }
                }

                Text("أحدث منشوراتك", style = MaterialTheme.typography.labelLarge, color = c.muted)
                if (s.latest.isEmpty()) {
                    Text(
                        "لسه مفيش منشورات — انشر أول حاجة وارجع هنا تشوف الأرقام.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                }
                s.latest.take(10).forEach { p ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(14.dp))
                            .clickable { onOpenPost(p.id) }
                            .padding(12.dp),
                    ) {
                        Text(
                            p.body.ifBlank { "منشور وسائط" },
                            style = MaterialTheme.typography.bodySmall,
                            color = c.text,
                            maxLines = 2,
                        )
                        Text(
                            p.likes.toString() + " تفاعل · " + p.comments + " تعليق",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.muted,
                            fontSize = 10.5.sp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text("نظام الربح ونقاط ونس", style = MaterialTheme.typography.labelLarge, color = c.muted)
            Column(
                Modifier.fillMaxWidth().background(c.surface, RoundedCornerShape(16.dp)).padding(14.dp),
            ) {
                Text(
                    "الرصيد المتاح للسحب: " + String.format(java.util.Locale.US, "%.2f", available ?: 0.0) + " جنيه",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.text,
                    modifier = Modifier.semantics { contentDescription = "الرصيد المتاح" },
                )
                if (rows.isEmpty()) {
                    Text("مفيش أرباح متسجلة لسه.", style = MaterialTheme.typography.bodySmall, color = c.muted)
                } else {
                    rows.take(10).forEach { r ->
                        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                r.source + (r.note?.let { " · " + it } ?: ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = c.muted,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                String.format(java.util.Locale.US, "%.2f", r.amount),
                                style = MaterialTheme.typography.labelSmall,
                                color = c.text,
                            )
                        }
                    }
                }
            }

            if (withdrawals.isNotEmpty()) {
                Text("طلبات السحب", style = MaterialTheme.typography.labelLarge, color = c.muted)
                withdrawals.forEach { w ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            when (w.status) {
                                "pending" -> "تحت المراجعة"
                                "paid" -> "اتحوّل"
                                "rejected" -> "مرفوض"
                                else -> w.status
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = c.muted,
                        )
                        Text(
                            String.format(java.util.Locale.US, "%.2f", w.amount),
                            style = MaterialTheme.typography.labelSmall,
                            color = c.text,
                        )
                    }
                }
            }

            Column(Modifier.fillMaxWidth().background(c.surface, RoundedCornerShape(16.dp)).padding(14.dp)) {
                Text("اطلب سحب", style = MaterialTheme.typography.bodyMedium, color = c.text)
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .background(c.surface2, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                ) {
                    if (method.isEmpty()) {
                        Text("وسيلة التحويل (محفظة/حساب) ورقمها", style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                    BasicTextField(
                        value = method,
                        onValueChange = { method = it },
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = c.text),
                        cursorBrush = SolidColor(c.gold),
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "وسيلة التحويل" },
                    )
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .background(if (busy) c.surface2 else c.gold, RoundedCornerShape(999.dp))
                        .clickable(enabled = !busy) {
                            if (method.trim().length < 5) {
                                note = "اكتب وسيلة التحويل (محفظة/حساب) ورقمها."
                                return@clickable
                            }
                            busy = true
                            note = null
                            scope.launch {
                                val err = withContext(Dispatchers.IO) { client.requestWithdrawal(method) }
                                if (err == null) {
                                    note = "اتبعت الطلب — هنراجع بياناتك ونحوّل الرصيد قريب."
                                    method = ""
                                    load()
                                } else {
                                    note = err
                                }
                                busy = false
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                        .semantics { contentDescription = "إرسال طلب السحب" },
                ) {
                    Text("إرسال الطلب", style = MaterialTheme.typography.labelLarge, color = androidx.compose.ui.graphics.Color(0xFF000000))
                }
                note?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = c.muted, textAlign = TextAlign.Start)
                }
            }
        }
    }
}
