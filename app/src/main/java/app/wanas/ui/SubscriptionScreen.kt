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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.SubscriptionRow
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * بند ٢٨٤ — اشتراك ونس (نفس subscription.tsx):
 * طلب شهري/سنوي بحالة pending، وطلباتي، وطابور المالك لو هو أدمن.
 * مفيش أي دفع داخل التطبيق ولا بيانات بطاقة — التحويل يدوي والمالك بيأكّده.
 */
@Composable
fun SubscriptionScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var plan by remember { mutableStateOf("monthly") }
    var all by remember { mutableStateOf<List<SubscriptionRow>>(emptyList()) }
    var mine by remember { mutableStateOf<List<SubscriptionRow>>(emptyList()) }
    var owner by remember { mutableStateOf(false) }
    var uid by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }

    suspend fun load() {
        val me = withContext(Dispatchers.IO) { client.myUserId() }
        uid = me
        val list = withContext(Dispatchers.IO) { client.subscriptions() }
        all = list
        mine = list.filter { it.userId == me }
        owner = withContext(Dispatchers.IO) { client.isOwnerAdmin() }
    }

    LaunchedEffect(Unit) { load() }

    val pending = mine.any { it.status == "pending" }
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
            Text("اشتراك ونس", style = MaterialTheme.typography.titleMedium, color = c.text)
        }
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "الاشتراك بيفتح الألوان الأساسية الستة للشارة. باقي الألوان متاحة للجميع.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            listOf("monthly" to "اشتراك شهري", "yearly" to "اشتراك سنوي").forEach { (key, name) ->
                val selected = plan == key
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(c.surface, RoundedCornerShape(16.dp))
                        .clickable { plan = key }
                        .padding(14.dp)
                        .semantics { contentDescription = "خطة " + name },
                ) {
                    Text(name, style = MaterialTheme.typography.bodyMedium, color = c.text)
                    Text(
                        if (key == "monthly") "30 يوم · الألوان الأساسية الستة" else "365 يوم · الألوان الأساسية الستة",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.muted,
                    )
                    if (selected) {
                        Text("مختار", style = MaterialTheme.typography.labelSmall, color = c.goldText)
                    }
                }
            }
            Text(
                "تحويل يدوي: ابعت الطلب وصاحب ونس هيتواصل معاك بتفاصيل التحويل ويأكّده. مفيش بيانات بطاقة بتتدخل في التطبيق.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            Box(
                Modifier
                    .background(if (busy || pending) c.surface2 else c.gold, RoundedCornerShape(999.dp))
                    .clickable(enabled = !busy && !pending) {
                        busy = true
                        msg = null
                        scope.launch {
                            val err = withContext(Dispatchers.IO) { client.requestSubscription(plan) }
                            msg = err ?: "طلبك اتبعت. صاحب ونس هيأكّد التحويل ويفعّل الألوان."
                            load()
                            busy = false
                        }
                    }
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .semantics { contentDescription = "ابعت طلب الاشتراك" },
            ) {
                Text(
                    if (pending) "طلبك تحت المراجعة" else "ابعت طلب الاشتراك",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (pending) c.muted else Color(0xFF000000),
                )
            }
            msg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = c.muted) }

            if (mine.isNotEmpty()) {
                Text("طلباتي", style = MaterialTheme.typography.labelLarge, color = c.muted)
                mine.forEach { m ->
                    Text(
                        (if (m.plan == "yearly") "سنوي" else "شهري") + " · " + statusLabel(m.status),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.text,
                    )
                }
            }
            if (owner) {
                val queue = all.filter { it.status == "pending" }
                if (queue.isNotEmpty()) {
                    Text("طلبات الاشتراك (للمالك)", style = MaterialTheme.typography.labelLarge, color = c.muted)
                    queue.forEach { q ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                (if (q.plan == "yearly") "سنوي" else "شهري") + " · " + q.userId.take(8),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.text,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "وافق",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.goldText,
                                modifier = Modifier.clickable {
                                    scope.launch {
                                        withContext(Dispatchers.IO) { client.decideSubscription(q.id, true) }
                                        load()
                                    }
                                },
                            )
                            Text(
                                "ارفض",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.muted,
                                modifier = Modifier.clickable {
                                    scope.launch {
                                        withContext(Dispatchers.IO) { client.decideSubscription(q.id, false) }
                                        load()
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun statusLabel(s: String): String = when (s) {
    "pending" -> "تحت المراجعة"
    "active" -> "شغّال"
    "rejected" -> "اترفض"
    "expired" -> "خلص"
    else -> s
}
