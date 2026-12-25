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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import app.wanas.data.Squad
import app.wanas.data.SquadInvite
import app.wanas.data.SquadMember
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val SQUAD_EMOJIS = listOf("\uD83E\uDD1D", "\u2615", "\uD83C\uDFB5", "\uD83D\uDCDA", "\uD83C\uDF3F", "\uD83D\uDE80")
private val SQUAD_THEMES = listOf("masri" to "مصري", "khaligi" to "خليجي", "shami" to "شامي")
private val SQUAD_LIMITS = listOf(5, 10, 15)

/**
 * الشّلة — دايرتك الصغيرة. نفس جداول السيرفر (squads · squad_members · squad_invites)
 * ونفس دوال الإنشاء والانضمام بالكود.
 */
@Composable
fun SquadsScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var squads by remember { mutableStateOf<List<Squad>?>(null) }
    var invites by remember { mutableStateOf<List<SquadInvite>>(emptyList()) }
    var mode by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf(SQUAD_EMOJIS[0]) }
    var theme by remember { mutableStateOf("masri") }
    var limit by remember { mutableStateOf(15) }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var openSquad by remember { mutableStateOf<String?>(null) }

    fun reload() {
        scope.launch {
            val (s, i) = withContext(Dispatchers.IO) { client.mySquads() to client.squadInvites() }
            squads = s
            invites = i
            android.util.Log.i("WanasSquad", "screen squads=${s.size} invites=${i.size}")
        }
    }

    LaunchedEffect(Unit) { reload() }

    val current = openSquad
    if (current != null) {
        SquadDetail(client = client, squadId = current, onBack = { openSquad = null; reload() })
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .semantics { contentDescription = "شاشة الشلّة" },
    ) {
        Text(
            Lang.t("common.back"),
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من الشلّة" },
        )
        Spacer(Modifier.height(8.dp))
        Text("الشّلة — دايرتك الصغيرة", style = MaterialTheme.typography.titleMedium, color = c.text)
        Spacer(Modifier.height(4.dp))
        Text(
            "شلّة لحد ١٥ شخص، بدعوة بكود، وليها مجلس صوتي.",
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
        )

        if (invites.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.goldSoft, RoundedCornerShape(16.dp))
                    .padding(12.dp),
            ) {
                Text("عندك ${invites.size} دعوة شلّة", style = MaterialTheme.typography.titleSmall, color = c.text)
                invites.forEach { inv ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${inv.emoji} ${inv.name}", style = MaterialTheme.typography.bodyMedium, color = c.text)
                        Spacer(Modifier.weight(1f))
                        Text(
                            "انضم",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.background,
                            modifier = Modifier
                                .background(c.gold, RoundedCornerShape(999.dp))
                                .clickable(enabled = !busy) {
                                    busy = true
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { client.respondInvite(inv, true) }
                                        note = if (ok) "اتضفت لشلّة ${inv.name}" else "الانضمام فشل"
                                        busy = false
                                        reload()
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .semantics { contentDescription = "انضم للشلّة ${inv.name}" },
                        )
                        Spacer(Modifier.height(0.dp))
                        Text(
                            "بعدين",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.muted,
                            modifier = Modifier
                                .clickable(enabled = !busy) {
                                    scope.launch {
                                        withContext(Dispatchers.IO) { client.respondInvite(inv, false) }
                                        reload()
                                    }
                                }
                                .padding(start = 12.dp)
                                .semantics { contentDescription = "بعدين للشلّة ${inv.name}" },
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "أنشئ شلّة",
                style = MaterialTheme.typography.titleSmall,
                color = c.background,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .background(c.gold, RoundedCornerShape(999.dp))
                    .clickable { mode = if (mode == "create") null else "create" }
                    .padding(vertical = 13.dp)
                    .semantics { contentDescription = "أنشئ شلّة" },
            )
            Text(
                "انضم بكود",
                style = MaterialTheme.typography.titleSmall,
                color = c.text,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .background(c.surface2, RoundedCornerShape(999.dp))
                    .clickable { mode = if (mode == "join") null else "join" }
                    .padding(vertical = 13.dp)
                    .semantics { contentDescription = "انضم بكود" },
            )
        }

        if (mode == "create") {
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface, RoundedCornerShape(16.dp))
                    .padding(12.dp)
                    .semantics { contentDescription = "استمارة الشلّة" },
            ) {
                Text("اسم الشلّة", style = MaterialTheme.typography.bodySmall, color = c.muted)
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                    cursorBrush = SolidColor(c.gold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface2, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                        .semantics { contentDescription = "اسم الشلّة" },
                )
                Spacer(Modifier.height(10.dp))
                Text("الأيقونة", style = MaterialTheme.typography.bodySmall, color = c.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SQUAD_EMOJIS.forEach { e ->
                        Text(
                            e,
                            modifier = Modifier
                                .background(if (emoji == e) c.goldSoft else c.surface2, RoundedCornerShape(12.dp))
                                .clickable { emoji = e }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .semantics { contentDescription = "أيقونة $e" },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("الثيم", style = MaterialTheme.typography.bodySmall, color = c.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SQUAD_THEMES.forEach { (key, label) ->
                        Text(
                            label,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (theme == key) c.background else c.text,
                            modifier = Modifier
                                .background(if (theme == key) c.gold else c.surface2, RoundedCornerShape(999.dp))
                                .clickable { theme = key }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .semantics { contentDescription = "ثيم $label" },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("أقصى عدد ($limit)", style = MaterialTheme.typography.bodySmall, color = c.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SQUAD_LIMITS.forEach { n ->
                        Text(
                            n.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (limit == n) c.background else c.text,
                            modifier = Modifier
                                .background(if (limit == n) c.gold else c.surface2, RoundedCornerShape(999.dp))
                                .clickable { limit = n }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .semantics { contentDescription = "حد $n" },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    if (busy) "…" else "اعمل الشلّة",
                    style = MaterialTheme.typography.titleSmall,
                    color = c.background,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.gold, RoundedCornerShape(999.dp))
                        .clickable(enabled = !busy) {
                            if (name.isBlank()) {
                                note = "اكتب اسم الشلّة الأول"
                                return@clickable
                            }
                            busy = true
                            note = null
                            scope.launch {
                                val id = withContext(Dispatchers.IO) { client.createSquad(name.trim(), emoji, theme, limit) }
                                note = if (id != null) "الشلّة اتكونت" else "الإنشاء فشل"
                                if (id != null) {
                                    name = ""
                                    mode = null
                                }
                                busy = false
                                reload()
                            }
                        }
                        .padding(vertical = 13.dp)
                        .semantics { contentDescription = "اعمل الشلّة" },
                )
            }
        }

        if (mode == "join") {
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface, RoundedCornerShape(16.dp))
                    .padding(12.dp)
                    .semantics { contentDescription = "استمارة الانضمام" },
            ) {
                Text(Lang.t("squads.inviteCode"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                BasicTextField(
                    value = code,
                    onValueChange = { code = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                    cursorBrush = SolidColor(c.gold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface2, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                        .semantics { contentDescription = "كود الدعوة" },
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    if (busy) "…" else "انضم",
                    style = MaterialTheme.typography.titleSmall,
                    color = c.background,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.gold, RoundedCornerShape(999.dp))
                        .clickable(enabled = !busy) {
                            if (code.isBlank()) {
                                note = "اكتب كود الدعوة الأول"
                                return@clickable
                            }
                            busy = true
                            note = null
                            scope.launch {
                                val (ok, msg) = withContext(Dispatchers.IO) { client.joinSquad(code.trim()) }
                                note = msg
                                if (ok) {
                                    code = ""
                                    mode = null
                                }
                                busy = false
                                reload()
                            }
                        }
                        .padding(vertical = 13.dp)
                        .semantics { contentDescription = "انضم بالكود" },
                )
            }
        }

        note?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = c.goldText)
        }

        Spacer(Modifier.height(16.dp))
        Text("شللي", style = MaterialTheme.typography.titleSmall, color = c.text)
        Spacer(Modifier.height(8.dp))
        val list = squads
        when {
            list == null -> Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            list.isEmpty() -> Text(
                "لسه مفيش شلّة. اعمل واحدة أو انضم بكود.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            else -> list.forEach { sq ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(c.surface, RoundedCornerShape(16.dp))
                        .clickable { openSquad = sq.id }
                        .padding(14.dp)
                        .semantics { contentDescription = "صف الشلّة ${sq.name}" },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(sq.emoji, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Column(Modifier.weight(1f)) {
                        Text(sq.name, style = MaterialTheme.typography.bodyMedium, color = c.text)
                        Text(
                            (SQUAD_THEMES.firstOrNull { it.first == sq.theme }?.second ?: sq.theme) +
                                " · لحد ${sq.maxMembers} شخص",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** تفاصيل الشلّة: الأعضاء، كود الدعوة، والخروج. */
@Composable
private fun SquadDetail(client: SupabaseClient, squadId: String, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var squad by remember { mutableStateOf<Squad?>(null) }
    var members by remember { mutableStateOf<List<SquadMember>>(emptyList()) }
    var note by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(squadId) {
        val (s, m) = withContext(Dispatchers.IO) { client.squad(squadId) to client.squadMembers(squadId) }
        squad = s
        members = m
        android.util.Log.i("WanasSquad", "detail id=$squadId name=${s?.name} members=${m.size}")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .semantics { contentDescription = "تفاصيل الشلّة" },
    ) {
        Text(
            Lang.t("common.back"),
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من تفاصيل الشلّة" },
        )
        Spacer(Modifier.height(8.dp))
        val s = squad
        if (s == null) {
            Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
        } else {
            Text("${s.emoji} ${s.name}", style = MaterialTheme.typography.titleMedium, color = c.text)
            Spacer(Modifier.height(4.dp))
            Text(
                (SQUAD_THEMES.firstOrNull { it.first == s.theme }?.second ?: s.theme) +
                    " · " + Lang.t("squads.limitSuffix") + " ${s.maxMembers} " + Lang.t("squads.personSuffix"),
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface, RoundedCornerShape(16.dp))
                    .padding(12.dp),
            ) {
                Text(Lang.t("squads.inviteCode"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                Spacer(Modifier.height(4.dp))
                Text(s.inviteCode, style = MaterialTheme.typography.titleMedium, color = c.goldText)
                Spacer(Modifier.height(8.dp))
                Text(
                    Lang.t("squads.copyCode"),
                    style = MaterialTheme.typography.labelLarge,
                    color = c.text,
                    modifier = Modifier
                        .background(c.surface2, RoundedCornerShape(999.dp))
                        .clickable {
                            val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            cm.setPrimaryClip(android.content.ClipData.newPlainText("كود الشلّة", s.inviteCode))
                            note = Lang.t("squads.copied")
                            android.util.Log.i("WanasSquad", "copy code=${s.inviteCode}")
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .semantics { contentDescription = "انسخ كود الشلّة" },
                )
            }
            Spacer(Modifier.height(14.dp))
            Text("الأعضاء (${members.size})", style = MaterialTheme.typography.titleSmall, color = c.text)
            Spacer(Modifier.height(6.dp))
            if (members.isEmpty()) {
                Text(
                    Lang.t("squads.membersEmpty"),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                )
            }
            members.forEach { m ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .background(c.surface, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.goldSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            (m.name ?: m.username ?: "ع").trim().take(1),
                            style = MaterialTheme.typography.labelMedium,
                            color = c.goldText,
                        )
                    }
                    Spacer(Modifier.padding(horizontal = 5.dp))
                    Text(
                        m.name ?: m.username ?: "عضو",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        when (m.role) {
                            "owner" -> Lang.t("squads.roleOwner")
                            "admin" -> Lang.t("squads.roleAdmin")
                            else -> Lang.t("squads.roleMember")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                }
            }
            note?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = c.goldText)
            }
            Spacer(Modifier.height(18.dp))
            Text(
                Lang.t("squads.leave"),
                style = MaterialTheme.typography.titleSmall,
                color = c.text,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface2, RoundedCornerShape(999.dp))
                    .clickable {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { client.leaveSquad(squadId) }
                            note = if (ok) Lang.t("squads.left") else Lang.t("squads.leaveFailed")
                            if (ok) onBack()
                        }
                    }
                    .padding(vertical = 13.dp)
                    .semantics { contentDescription = "اسيب الشلّة" },
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}
