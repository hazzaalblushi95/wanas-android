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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.CouncilReport
import app.wanas.data.ContentReport
import app.wanas.data.MOD_ACTION_LABEL
import app.wanas.data.MOD_REASON_LABEL
import app.wanas.data.MOD_TARGET_LABEL
import app.wanas.data.ModCase
import app.wanas.data.ModerationAction
import app.wanas.data.SupabaseClient
import app.wanas.data.VerificationRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * بند ٢٨٦ — لوحة الإشراف والبلاغات، نفس moderation.tsx:
 * بوّابة الأدمن من جدول `admins`، وطوابير: بلاغات المحتوى · بلاغات المجالس ·
 * الإشراف التلقائي (mod_cases + الاعتراضات) · طلبات التوثيق · سجل التدقيق.
 * الإجراءات بتتسجل في moderation_actions، والقراءة كلها محكومة بـRLS على السيرفر.
 */
@Composable
fun ModerationScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var admin by remember { mutableStateOf<Boolean?>(null) }
    var tab by remember { mutableStateOf("reports") }
    var reports by remember { mutableStateOf<List<ContentReport>>(emptyList()) }
    var councils by remember { mutableStateOf<List<CouncilReport>>(emptyList()) }
    var auto by remember { mutableStateOf<List<ModCase>>(emptyList()) }
    var verify by remember { mutableStateOf<List<VerificationRequest>>(emptyList()) }
    var audit by remember { mutableStateOf<List<ModerationAction>>(emptyList()) }
    var note by remember { mutableStateOf<String?>(null) }

    suspend fun load() {
        val isAdmin = withContext(Dispatchers.IO) { client.isModerator() }
        admin = isAdmin
        if (!isAdmin) return
        reports = withContext(Dispatchers.IO) { client.contentReports() }
        councils = withContext(Dispatchers.IO) { client.councilReports() }
        auto = withContext(Dispatchers.IO) { client.modCases() }
        verify = withContext(Dispatchers.IO) { client.verificationRequests() }
        audit = withContext(Dispatchers.IO) { client.moderationActions() }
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
            Text("لوحة الإشراف", style = MaterialTheme.typography.titleMedium, color = c.text)
        }

        when (admin) {
            null -> Text(
                "بنتأكد من صلاحيتك…",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                modifier = Modifier.padding(16.dp),
            )
            false -> Column(Modifier.padding(16.dp).semantics { contentDescription = "مش أدمن" }) {
                Text("الشاشة دي للإدارة بس.", style = MaterialTheme.typography.bodyMedium, color = c.text)
                Spacer(Modifier.height(6.dp))
                Text(
                    "الطوابير وسجل التدقيق محميين على السيرفر (RLS) — مش بيتقروا من حساب عادي.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                )
            }
            true -> {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "reports" to "بلاغات",
                        "councils" to "مجالس",
                        "auto" to "تلقائي",
                        "verify" to "توثيق",
                        "audit" to "سجل",
                    ).forEach { (key, label) ->
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (tab == key) c.goldText else c.muted,
                            modifier = Modifier
                                .clickable { tab = key }
                                .padding(vertical = 8.dp, horizontal = 6.dp)
                                .semantics { contentDescription = "تبويب " + label },
                        )
                    }
                }
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    note?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = c.goldText)
                    }
                    when (tab) {
                        "reports" -> {
                            if (reports.isEmpty()) {
                                Text("مفيش بلاغات مفتوحة.", style = MaterialTheme.typography.bodySmall, color = c.muted)
                            }
                            reports.forEach { r ->
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .background(c.surface, RoundedCornerShape(16.dp))
                                        .padding(12.dp)
                                        .semantics { contentDescription = "بلاغ " + r.id },
                                ) {
                                    Text(
                                        (MOD_REASON_LABEL[r.reason] ?: (r.reason ?: "بلاغ")) +
                                            " · " + (r.kind ?: "محتوى"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = c.text,
                                    )
                                    Text(
                                        "الحالة: " + (r.status ?: "—") + " · " + (r.createdAt ?: ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.muted,
                                    )
                                    if (r.status != "resolved") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Text(
                                                "اتحلّ",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = c.goldText,
                                                modifier = Modifier.clickable {
                                                    scope.launch {
                                                        val err = withContext(Dispatchers.IO) {
                                                            client.setReportStatus(r.id, "resolved")
                                                        }
                                                        note = err ?: "البلاغ اتقفل."
                                                        load()
                                                    }
                                                },
                                            )
                                            Text(
                                                "تجاهل",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = c.muted,
                                                modifier = Modifier.clickable {
                                                    scope.launch {
                                                        val err = withContext(Dispatchers.IO) {
                                                            client.setReportStatus(r.id, "dismissed")
                                                        }
                                                        note = err ?: "البلاغ اتأجّل."
                                                        load()
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        "councils" -> {
                            if (councils.isEmpty()) {
                                Text("مفيش بلاغات مجالس.", style = MaterialTheme.typography.bodySmall, color = c.muted)
                            }
                            councils.forEach { r ->
                                Text(
                                    (MOD_REASON_LABEL[r.reason] ?: "بلاغ مجلس") + " · " + (r.createdAt ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.text,
                                )
                            }
                        }
                        "auto" -> {
                            if (auto.isEmpty()) {
                                Text("مفيش حالات إشراف تلقائي مفتوحة.", style = MaterialTheme.typography.bodySmall, color = c.muted)
                            }
                            // بند ٦٣: كارت الحالة الكامل (معاينة مموّهة + قرار) بدل السطر المختصر
                            var busyCase by remember { mutableStateOf<String?>(null) }
                            auto.forEach { m ->
                                ModCaseCardWithMedia(
                                    c = m,
                                    name = (m.authorId ?: "—").take(8),
                                    load = { withContext(Dispatchers.IO) { client.modCasePreview(m.id) } },
                                    busy = busyCase == m.id,
                                    onDecide = { action ->
                                        busyCase = m.id
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) { client.modDecide(m.id, action) }
                                            busyCase = null
                                            note = if (ok) "تم القرار: " + action else "مش تم، جرّب تاني."
                                            if (ok) load()
                                        }
                                    },
                                )
                            }
                        }
                        "verify" -> {
                            if (verify.isEmpty()) {
                                Text("مفيش طلبات توثيق.", style = MaterialTheme.typography.bodySmall, color = c.muted)
                            }
                            verify.forEach { v ->
                                Text(
                                    (v.reason ?: "طلب توثيق") + " · " + (v.linkUrl ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.text,
                                )
                            }
                        }
                        "audit" -> {
                            if (audit.isEmpty()) {
                                Text("السجل فاضي.", style = MaterialTheme.typography.bodySmall, color = c.muted)
                            }
                            audit.forEach { a ->
                                Text(
                                    (MOD_ACTION_LABEL[a.action] ?: a.action) + " · " +
                                        (MOD_TARGET_LABEL[a.targetType] ?: a.targetType) + " · " + (a.createdAt ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.muted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
