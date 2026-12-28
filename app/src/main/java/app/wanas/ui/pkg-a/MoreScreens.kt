package app.wanas.ui.pkg_a

import app.wanas.ui.arDigits
import app.wanas.ui.arNum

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
import app.wanas.data.MEDAL_DESC
import app.wanas.data.MEDAL_EMOJI
import app.wanas.data.MEDAL_LABELS
import app.wanas.data.MedalAward
import app.wanas.data.Person
import app.wanas.data.SubscriptionRow
import app.wanas.data.SupabaseClient
import app.wanas.data.ThankCard
import app.wanas.ui.BADGE_TONES
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.LtrText
import app.wanas.ui.VerifiedBadge
import app.wanas.ui.badgeColor
import app.wanas.ui.badgeLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * /medals — أوسمة ونس الأسبوعية من جدول medals (بيتحدّث كل جمعة على السيرفر).
 * الأسماء في MedalAward جاهزة من الداتا بيز — مفيش أي حساب على العميل.
 */
@Composable
fun MedalsScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    var awards by remember { mutableStateOf<List<MedalAward>?>(null) }
    var mine by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching {
            awards = withContext(Dispatchers.IO) { client.medalsOverview() }
            mine = withContext(Dispatchers.IO) { client.myMedalCounts() }
        }.onFailure { failed = true }
    }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(StringsA.Medals.title, StringsA.Medals.backDesc, onBack)
        val list = awards
        when {
            failed -> PkgError()
            list == null -> PkgLoading()
            else -> Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MEDAL_LABELS.forEach { (key, label) ->
                    val winners = list.filter { it.medal == key }.take(3)
                    val myCount = mine[key] ?: 0
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(22.dp))
                            .padding(14.dp)
                            .semantics { contentDescription = "وسام " + label },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                MEDAL_EMOJI[key] ?: "🏅",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.text,
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.bodyMedium, color = c.text)
                                Text(
                                    MEDAL_DESC[key] ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.muted,
                                )
                            }
                            if (myCount > 0) {
                                Text(
                                    StringsA.Medals.mine + " " + arNum(myCount) + "×",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.goldText,
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        if (winners.isEmpty()) {
                            Text(StringsA.Medals.none, style = MaterialTheme.typography.labelSmall, color = c.muted)
                        } else {
                            winners.forEachIndexed { i, w ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                    Text(
                                        arNum(i + 1) + ".",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.goldText,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(w.name, style = MaterialTheme.typography.bodySmall, color = c.text)
                                }
                            }
                        }
                    }
                }
                Text(StringsA.Medals.note, style = MaterialTheme.typography.labelSmall, color = c.muted)
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/**
 * /subscription — اشتراك ونس: الطلب من subscriptions (requestSubscription)،
 * وطابور المالك لو المستخدم أدمن. مفيش دفع ولا بطاقة جوه التطبيق.
 */
@Composable
fun SubscriptionScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var plan by remember { mutableStateOf("monthly") }
    var all by remember { mutableStateOf<List<SubscriptionRow>>(emptyList()) }
    var mine by remember { mutableStateOf<List<SubscriptionRow>>(emptyList()) }
    var owner by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }

    suspend fun load() {
        failed = false
        val me = withContext(Dispatchers.IO) { client.myUserId() }
        val list = withContext(Dispatchers.IO) { client.subscriptions() }
        all = list
        mine = list.filter { it.userId == me }
        owner = withContext(Dispatchers.IO) { client.isOwnerAdmin() }
        loading = false
    }

    LaunchedEffect(Unit) { runCatching { load() }.onFailure { failed = true; loading = false } }

    val pending = mine.any { it.status == "pending" }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(StringsA.Subscription.title, StringsA.Subscription.backDesc, onBack)
        when {
            loading -> PkgLoading()
            failed -> PkgError(onRetry = { scope.launch { runCatching { load() } } })
            else -> Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(StringsA.Subscription.intro, style = MaterialTheme.typography.bodySmall, color = c.muted)
                listOf(
                    "monthly" to (StringsA.Subscription.monthly to StringsA.Subscription.monthlyDesc),
                    "yearly" to (StringsA.Subscription.yearly to StringsA.Subscription.yearlyDesc),
                ).forEach { (key, pair) ->
                    val selected = plan == key
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(
                                if (selected) c.goldSoft else c.surface,
                                RoundedCornerShape(18.dp),
                            )
                            .clickable { plan = key }
                            .padding(14.dp)
                            .semantics { contentDescription = pair.first },
                    ) {
                        Text(pair.first, style = MaterialTheme.typography.bodyMedium, color = c.text)
                        Text(pair.second, style = MaterialTheme.typography.labelSmall, color = c.muted)
                        if (selected) {
                            Text(
                                StringsA.Subscription.selected,
                                style = MaterialTheme.typography.labelSmall,
                                color = c.goldText,
                            )
                        }
                    }
                }
                Text(StringsA.Subscription.manual, style = MaterialTheme.typography.bodySmall, color = c.muted)
                PkgButton(
                    text = if (pending) StringsA.Subscription.pending else StringsA.Subscription.send,
                    enabled = !busy && !pending,
                    desc = StringsA.Subscription.send,
                    onClick = {
                        busy = true
                        msg = null
                        scope.launch {
                            val err = withContext(Dispatchers.IO) { client.requestSubscription(plan) }
                            msg = err ?: StringsA.Subscription.sent
                            busy = false
                            runCatching { load() }
                        }
                    },
                )
                msg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = c.goldText) }

                if (mine.isNotEmpty()) {
                    PkgSectionTitle(StringsA.Subscription.mine)
                    mine.forEach { m ->
                        Text(
                            (if (m.plan == "yearly") StringsA.Subscription.yearly else StringsA.Subscription.monthly) +
                                " · " + statusLabel(m.status),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.text,
                        )
                    }
                }

                if (owner) {
                    val queue = all.filter { it.status == "pending" }
                    if (queue.isNotEmpty()) {
                        PkgSectionTitle(StringsA.Subscription.queue)
                        queue.forEach { q ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        if (q.plan == "yearly") StringsA.Subscription.yearly else StringsA.Subscription.monthly,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.text,
                                    )
                                    LtrText(q.userId.take(8), style = MaterialTheme.typography.labelSmall, color = c.muted)
                                }
                                Text(
                                    StringsA.Subscription.approve,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF000000),
                                    modifier = Modifier
                                        .background(c.gold, RoundedCornerShape(999.dp))
                                        .clickable {
                                            scope.launch {
                                                withContext(Dispatchers.IO) { client.decideSubscription(q.id, true) }
                                                runCatching { load() }
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    StringsA.Subscription.reject,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = c.muted,
                                    modifier = Modifier
                                        .background(c.surface2, RoundedCornerShape(999.dp))
                                        .clickable {
                                            scope.launch {
                                                withContext(Dispatchers.IO) { client.decideSubscription(q.id, false) }
                                                runCatching { load() }
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

private fun statusLabel(s: String): String = when (s) {
    "pending" -> StringsA.Subscription.pending
    "active" -> StringsA.Subscription.active
    "rejected" -> StringsA.Subscription.rejected
    "expired" -> StringsA.Subscription.expired
    else -> StringsA.Subscription.pending
}

/**
 * /thank-card — بطاقات الشكر المجهولة: الواردة من thank_cards،
 * والإرسال من sendThank (بيتسجل من غير اسم المرسل).
 */
@Composable
fun ThankCardScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var cards by remember { mutableStateOf<List<ThankCard>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Person>?>(null) }
    var target by remember { mutableStateOf<Person?>(null) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }

    suspend fun load() {
        failed = false
        cards = withContext(Dispatchers.IO) { client.thankCards() }
    }

    LaunchedEffect(Unit) { runCatching { load() }.onFailure { failed = true } }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(StringsA.Thank.title, StringsA.Thank.backDesc, onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            PkgSectionTitle(StringsA.Thank.received)
            val list = cards
            when {
                failed -> PkgError(onRetry = { scope.launch { runCatching { load() } } })
                list == null -> PkgLoading()
                list.isEmpty() -> Text(StringsA.Thank.empty, style = MaterialTheme.typography.bodySmall, color = c.muted)
                else -> list.forEach { card ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .background(c.goldSoft, RoundedCornerShape(18.dp))
                            .padding(14.dp)
                            .semantics { contentDescription = "بطاقة شكر" },
                    ) {
                        Text(card.message, style = MaterialTheme.typography.bodyMedium, color = c.text)
                        Spacer(Modifier.height(4.dp))
                        Row {
                            Text(
                                StringsA.Thank.anonymous,
                                style = MaterialTheme.typography.labelSmall,
                                color = c.muted,
                                modifier = Modifier.weight(1f),
                            )
                            arDate(card.at)?.let {
                                Text(it, style = MaterialTheme.typography.labelSmall, color = c.muted)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            PkgSectionTitle(StringsA.Thank.sendTitle)
            PkgField(
                label = StringsA.Thank.searchPlaceholder,
                value = query,
                onChange = { query = it },
                desc = StringsA.Thank.searchPlaceholder,
            )
            PkgOutlineButton(
                text = StringsA.Common.search,
                enabled = !busy,
                desc = StringsA.Common.search,
                onClick = {
                    if (query.trim().length < 2) return@PkgOutlineButton
                    busy = true
                    note = null
                    scope.launch {
                        results = withContext(Dispatchers.IO) { client.findPeople(query) }
                        busy = false
                    }
                },
            )
            results?.forEach { p ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(
                            if (target?.id == p.id) c.goldSoft else c.surface,
                            RoundedCornerShape(14.dp),
                        )
                        .clickable { target = p }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PkgAvatar(url = null, name = p.name ?: p.username, size = 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            p.name ?: p.username ?: StringsA.Common.unknown,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.text,
                            maxLines = 1,
                        )
                        p.username?.let {
                            LtrLtrText("@" + it, style = MaterialTheme.typography.labelSmall, color = c.muted)
                        }
                    }
                    if (target?.id == p.id) {
                        Text("✓", style = MaterialTheme.typography.labelLarge, color = c.goldText)
                    }
                }
            }
            target?.let { t ->
                Spacer(Modifier.height(8.dp))
                PkgField(
                    label = StringsA.Thank.messagePlaceholder,
                    value = message,
                    onChange = { message = it },
                    desc = StringsA.Thank.messagePlaceholder,
                    singleLine = false,
                )
                PkgButton(
                    text = if (busy) StringsA.Common.saving else StringsA.Thank.send,
                    enabled = !busy,
                    desc = StringsA.Thank.send,
                    onClick = {
                        if (message.trim().length < 2) {
                            note = StringsA.Thank.messageShort
                            return@PkgButton
                        }
                        busy = true
                        note = null
                        scope.launch {
                            val err = withContext(Dispatchers.IO) {
                                client.sendThank(t.id, message.trim())
                            }
                            note = err ?: StringsA.Thank.sent
                            if (err == null) {
                                message = ""
                                target = null
                                results = null
                                query = ""
                            }
                            busy = false
                            runCatching { load() }
                        }
                    },
                )
            }
            note?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = c.goldText)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * /verification — حالة التوثيق وشرطه وألوان الشارة.
 * البيانات: profiles (is_verified · verification_tone) + verification_requests (طلبي لو موجود).
 */
@Composable
fun VerificationScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var verified by remember { mutableStateOf(false) }
    var tone by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }

    suspend fun load() {
        val p = withContext(Dispatchers.IO) { client.profile() }
        if (p == null) {
            failed = true
            loading = false
            return
        }
        failed = false
        verified = p.verified
        tone = p.tone
        status = withContext(Dispatchers.IO) { client.myVerificationRequest() }
        loading = false
    }

    LaunchedEffect(Unit) { runCatching { load() }.onFailure { failed = true; loading = false } }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(StringsA.Verification.title, StringsA.Verification.backDesc, onBack)
        when {
            loading -> PkgLoading()
            failed -> PkgError(onRetry = { scope.launch { runCatching { load() } } })
            else -> Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            ) {
                PkgCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VerifiedBadge(tone = tone, size = 34.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                when {
                                    verified -> StringsA.Verification.verified
                                    status == "pending" -> StringsA.Verification.pending
                                    status == "rejected" -> StringsA.Verification.rejected
                                    else -> StringsA.Verification.notVerified
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.text,
                            )
                            Text(
                                StringsA.ProfileExtras.tone + ": " + badgeLabel(tone),
                                style = MaterialTheme.typography.labelSmall,
                                color = c.muted,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                PkgSectionTitle(StringsA.Verification.rules)
                PkgCard {
                    listOf(
                        StringsA.Verification.rule1,
                        StringsA.Verification.rule2,
                        StringsA.Verification.rule3,
                    ).forEach { rule ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text("•", style = MaterialTheme.typography.bodyMedium, color = c.goldText)
                            Spacer(Modifier.width(8.dp))
                            Text(rule, style = MaterialTheme.typography.bodySmall, color = c.text)
                        }
                    }
                }

                if (!verified && status != "pending") {
                    Spacer(Modifier.height(12.dp))
                    PkgSectionTitle(StringsA.Verification.request)
                    PkgField(
                        label = StringsA.Verification.reason,
                        value = reason,
                        onChange = { reason = it },
                        desc = StringsA.Verification.reason,
                        singleLine = false,
                    )
                    PkgField(
                        label = StringsA.Verification.link,
                        value = link,
                        onChange = { link = it },
                        desc = StringsA.Verification.link,
                    )
                    PkgButton(
                        text = if (busy) StringsA.Common.saving else StringsA.Verification.send,
                        enabled = !busy,
                        desc = StringsA.Verification.send,
                        onClick = {
                            if (reason.trim().length < 10) {
                                note = StringsA.Verification.reasonShort
                                return@PkgButton
                            }
                            busy = true
                            note = null
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    client.requestVerification(reason.trim(), link.trim().ifEmpty { null })
                                }
                                note = if (ok) StringsA.Verification.sent else StringsA.Verification.sendFailed
                                if (ok) {
                                    reason = ""
                                    link = ""
                                    runCatching { load() }
                                }
                                busy = false
                            }
                        },
                    )
                }
                note?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = c.goldText)
                }

                Spacer(Modifier.height(12.dp))
                PkgSectionTitle(StringsA.Verification.tones)
                Text(StringsA.Verification.toneHint, style = MaterialTheme.typography.labelSmall, color = c.muted)
                Spacer(Modifier.height(8.dp))
                BADGE_TONES.chunked(5).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { (key, label) ->
                            Row(
                                Modifier
                                    .background(
                                        if (key == tone) c.surface2 else c.surface,
                                        RoundedCornerShape(999.dp),
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .semantics { contentDescription = "لون " + label },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .width(10.dp)
                                        .height(10.dp)
                                        .background(badgeColor(key), RoundedCornerShape(999.dp)),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(label, style = MaterialTheme.typography.labelSmall, color = c.text)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
