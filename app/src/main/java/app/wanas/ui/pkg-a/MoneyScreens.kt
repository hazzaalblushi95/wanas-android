package app.wanas.ui.pkg_a

import app.wanas.ui.arDigits
import app.wanas.ui.arNum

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
import app.wanas.data.CreatorStats
import app.wanas.data.EarningRow
import app.wanas.data.SupabaseClient
import app.wanas.data.WithdrawRow
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.LtrText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private fun money(v: Double): String = arNum(v)

/** مصدر الربح من السيرفر (إنجليزي) -> جملة عربية. أي مصدر مش معروف بيبقى «أرباح». */
private fun sourceLabel(s: String): String = when (s.lowercase().trim()) {
    "gift", "gifts" -> "هدية"
    "subscription", "subscriptions" -> "اشتراك"
    "tip", "tips" -> "بقشيش"
    "ad", "ads" -> "إعلان"
    "bonus" -> "مكافأة"
    "post", "posts" -> "منشور"
    else -> "أرباح"
}

/**
 * /creator — لوحة المنشئ: كل رقم مقروء من السيرفر (creatorStats: posts · post_reactions
 * · comments · story_views · follows · creator_earnings) والرصيد من RPC withdraw_available.
 */
@Composable
fun CreatorScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var stats by remember { mutableStateOf<CreatorStats?>(null) }
    var available by remember { mutableStateOf<Double?>(null) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }

    suspend fun load() {
        loading = true
        failed = false
        val s = withContext(Dispatchers.IO) { client.creatorStats() }
        val a = withContext(Dispatchers.IO) { client.withdrawAvailable() }
        stats = s
        available = a
        failed = s == null
        loading = false
    }

    LaunchedEffect(Unit) { runCatching { load() }.onFailure { failed = true; loading = false } }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(StringsA.Creator.title, StringsA.Creator.backDesc, onBack)
        when {
            loading -> PkgLoading()
            failed || stats == null -> PkgError(StringsA.Creator.loadFailed, onRetry = { scope.launch { runCatching { load() } } })
            else -> {
                val s = stats!!
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PkgStat(arNum(s.posts), StringsA.Creator.posts)
                        Spacer(Modifier.width(8.dp))
                        PkgStat(arNum(s.reactions), StringsA.Creator.reactions)
                        Spacer(Modifier.width(8.dp))
                        PkgStat(arNum(s.comments), StringsA.Creator.comments)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PkgStat(arNum(s.storyViews), StringsA.Creator.storyViews)
                        Spacer(Modifier.width(8.dp))
                        PkgStat(arNum(s.followers), StringsA.Creator.followers)
                        Spacer(Modifier.width(8.dp))
                        PkgStat(money(s.earningsEgp), StringsA.Creator.earnings)
                    }

                    Spacer(Modifier.height(14.dp))
                    PkgCard {
                        Text(
                            StringsA.Creator.available,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                money(available ?: 0.0),
                                style = MaterialTheme.typography.displaySmall,
                                color = c.goldText,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                StringsA.Earnings.egp,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            StringsA.Creator.rate,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.muted,
                        )
                        Spacer(Modifier.height(8.dp))
                        PkgOutlineButton(
                            text = StringsA.Earnings.title,
                            desc = StringsA.Earnings.title,
                            onClick = { app.wanas.ui.Nav.to("/earnings") },
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    PkgSectionTitle(StringsA.Creator.latest)
                    if (s.latest.isEmpty()) {
                        PkgEmpty(StringsA.Creator.noPosts)
                    } else {
                        s.latest.take(10).forEach { p ->
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .background(c.surface, RoundedCornerShape(16.dp))
                                    .padding(12.dp)
                                    .semantics { contentDescription = "منشور في لوحة المنشئ" },
                            ) {
                                Text(
                                    p.body.ifBlank { StringsA.Creator.mediaPost },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.text,
                                    maxLines = 2,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    arNum(p.likes) + " تفاعل · " + arNum(p.comments) + " تعليق",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.muted,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

/**
 * /earnings — الأرباح والسحب: creator_earnings + withdraw_requests،
 * والرصيد من RPC withdraw_available، والطلب من RPC request_withdrawal.
 */
@Composable
fun EarningsScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var available by remember { mutableStateOf<Double?>(null) }
    var rows by remember { mutableStateOf<List<EarningRow>?>(null) }
    var withdrawals by remember { mutableStateOf<List<WithdrawRow>?>(null) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var method by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }

    suspend fun load() {
        loading = true
        failed = false
        val a = withContext(Dispatchers.IO) { client.withdrawAvailable() }
        val r = withContext(Dispatchers.IO) { client.earningsRows() }
        val w = withContext(Dispatchers.IO) { client.withdrawals() }
        available = a
        rows = r
        withdrawals = w
        failed = a == null && r.isEmpty()
        loading = false
    }

    LaunchedEffect(Unit) { runCatching { load() }.onFailure { failed = true; loading = false } }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(StringsA.Earnings.title, StringsA.Earnings.backDesc, onBack)
        when {
            loading -> PkgLoading()
            failed -> PkgError(onRetry = { scope.launch { runCatching { load() } } })
            else -> Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            ) {
                PkgCard {
                    Text(StringsA.Earnings.available, style = MaterialTheme.typography.bodySmall, color = c.muted)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            money(available ?: 0.0),
                            style = MaterialTheme.typography.displaySmall,
                            color = c.goldText,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(StringsA.Earnings.egp, style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                }

                Spacer(Modifier.height(12.dp))
                PkgSectionTitle(StringsA.Earnings.rows)
                val list = rows.orEmpty()
                if (list.isEmpty()) {
                    Text(StringsA.Earnings.noRows, style = MaterialTheme.typography.bodySmall, color = c.muted)
                } else {
                    list.take(20).forEach { r ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .background(c.surface, RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    sourceLabel(r.source) + (r.note?.takeIf { n -> n.isNotBlank() }?.let { " · " + it } ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.text,
                                    maxLines = 2,
                                )
                                arDate(r.createdAt)?.let {
                                    Text(it, style = MaterialTheme.typography.labelSmall, color = c.muted)
                                }
                            }
                            Text(
                                money(r.amount) + " " + StringsA.Earnings.egp,
                                style = MaterialTheme.typography.labelLarge,
                                color = c.goldText,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                PkgSectionTitle(StringsA.Earnings.withdrawals)
                val ws = withdrawals.orEmpty()
                if (ws.isEmpty()) {
                    Text(StringsA.Earnings.noWithdrawals, style = MaterialTheme.typography.bodySmall, color = c.muted)
                } else {
                    ws.forEach { w ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                when (w.status) {
                                    "pending" -> StringsA.Earnings.pending
                                    "paid" -> StringsA.Earnings.paid
                                    "rejected" -> StringsA.Earnings.rejected
                                    else -> StringsA.Earnings.pending
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
                            )
                            Text(
                                money(w.amount) + " " + StringsA.Earnings.egp,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.text,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                PkgSectionTitle(StringsA.Earnings.request)
                PkgField(
                    label = StringsA.Earnings.method,
                    value = method,
                    onChange = { method = it },
                    desc = StringsA.Earnings.method,
                )
                PkgButton(
                    text = if (busy) StringsA.Common.saving else StringsA.Earnings.send,
                    enabled = !busy,
                    desc = StringsA.Earnings.send,
                    onClick = {
                        if (method.trim().length < 5) {
                            note = StringsA.Earnings.methodShort
                            return@PkgButton
                        }
                        busy = true
                        note = null
                        scope.launch {
                            val err = withContext(Dispatchers.IO) { client.requestWithdrawal(method.trim()) }
                            note = err ?: StringsA.Earnings.sent
                            if (err == null) {
                                method = ""
                                load()
                            }
                            busy = false
                        }
                    },
                )
                note?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = c.goldText)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
