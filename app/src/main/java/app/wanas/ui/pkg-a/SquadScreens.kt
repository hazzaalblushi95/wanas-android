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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.Squad
import app.wanas.data.SquadInvite
import app.wanas.data.SquadMember
import app.wanas.data.SupabaseClient
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.LtrText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * /squad — الأحزاب (squads): أحزابك من mySquads، الدعوات من squad_invites،
 * الإنشاء بـcreateSquad، والدخول بكود عبر joinSquad.
 */
@Composable
fun SquadScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var squads by remember { mutableStateOf<List<Squad>?>(null) }
    var invites by remember { mutableStateOf<List<SquadInvite>>(emptyList()) }
    var failed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("🌙") }
    var maxMembers by remember { mutableStateOf("12") }
    var code by remember { mutableStateOf("") }

    suspend fun load() {
        failed = false
        squads = withContext(Dispatchers.IO) { client.mySquads() }
        invites = withContext(Dispatchers.IO) { client.squadInvites() }
    }

    LaunchedEffect(Unit) { runCatching { load() }.onFailure { failed = true } }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(StringsA.Squad.title, StringsA.Squad.backDesc, onBack)
        when {
            failed -> PkgError(onRetry = { scope.launch { runCatching { load() } } })
            squads == null -> PkgLoading()
            else -> Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            ) {
                if (invites.isNotEmpty()) {
                    PkgSectionTitle(StringsA.Squad.invites)
                    invites.forEach { inv ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .background(c.surface, RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(inv.emoji, style = MaterialTheme.typography.titleMedium, color = c.text)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                inv.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.text,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                StringsA.Friends.accept,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF000000),
                                modifier = Modifier
                                    .background(c.gold, RoundedCornerShape(999.dp))
                                    .clickable(enabled = !busy) {
                                        busy = true
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) { client.respondInvite(inv, true) }
                                            if (!ok) note = StringsA.Squad.joinFailed
                                            busy = false
                                            runCatching { load() }
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                    .semantics { contentDescription = StringsA.Friends.accept + " " + inv.name },
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                StringsA.Friends.decline,
                                style = MaterialTheme.typography.labelLarge,
                                color = c.muted,
                                modifier = Modifier
                                    .background(c.surface2, RoundedCornerShape(999.dp))
                                    .clickable(enabled = !busy) {
                                        busy = true
                                        scope.launch {
                                            withContext(Dispatchers.IO) { client.respondInvite(inv, false) }
                                            busy = false
                                            runCatching { load() }
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                    .semantics { contentDescription = StringsA.Friends.decline + " " + inv.name },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                PkgSectionTitle(StringsA.Squad.mine)
                val list = squads.orEmpty()
                if (list.isEmpty()) {
                    Text(StringsA.Squad.empty, style = MaterialTheme.typography.bodySmall, color = c.muted)
                } else {
                    list.forEach { sq ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .background(c.surface, RoundedCornerShape(18.dp))
                                .clickable { app.wanas.ui.Nav.to("/squad/" + sq.id) }
                                .padding(14.dp)
                                .semantics { contentDescription = "حزب " + sq.name },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(42.dp)
                                    .background(c.goldSoft, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(sq.emoji, style = MaterialTheme.typography.titleMedium, color = c.text)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(sq.name, style = MaterialTheme.typography.bodyMedium, color = c.text, maxLines = 1)
                                Text(
                                    arNum(sq.maxMembers) + " " + StringsA.Squad.members +
                                        (sq.myRole?.let { " · " + roleLabel(it) } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.muted,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                PkgSectionTitle(if (showCreate) StringsA.Squad.create else StringsA.Squad.create)
                if (!showCreate) {
                    PkgOutlineButton(
                        text = StringsA.Squad.create,
                        desc = StringsA.Squad.create,
                        onClick = { showCreate = true },
                    )
                } else {
                    PkgField(StringsA.Squad.name, name, { name = it }, StringsA.Squad.name)
                    PkgField(StringsA.Squad.emoji, emoji, { emoji = it }, StringsA.Squad.emoji)
                    PkgField(StringsA.Squad.max, maxMembers, { maxMembers = it.filter { ch -> ch.isDigit() } }, StringsA.Squad.max)
                    PkgButton(
                        text = if (busy) StringsA.Common.saving else StringsA.Squad.createBtn,
                        enabled = !busy,
                        desc = StringsA.Squad.createBtn,
                        onClick = {
                            if (name.trim().isEmpty()) {
                                note = StringsA.Squad.name
                                return@PkgButton
                            }
                            busy = true
                            note = null
                            scope.launch {
                                val limit = maxMembers.toIntOrNull()?.coerceIn(2, 100) ?: 12
                                val id = withContext(Dispatchers.IO) {
                                    client.createSquad(name.trim(), emoji.trim().ifEmpty { "🌙" }, "gold", limit)
                                }
                                note = if (id == null) StringsA.Squad.createFailed else StringsA.Squad.created
                                if (id != null) {
                                    name = ""
                                    showCreate = false
                                }
                                busy = false
                                runCatching { load() }
                            }
                        },
                    )
                }

                Spacer(Modifier.height(14.dp))
                PkgSectionTitle(StringsA.Squad.join)
                PkgField(StringsA.Squad.code, code, { code = it }, StringsA.Squad.code)
                PkgOutlineButton(
                    text = StringsA.Squad.joinBtn,
                    enabled = !busy && code.trim().isNotEmpty(),
                    desc = StringsA.Squad.joinBtn,
                    onClick = {
                        busy = true
                        note = null
                        scope.launch {
                            val (ok, msg) = withContext(Dispatchers.IO) { client.joinSquad(code.trim()) }
                            note = if (ok) StringsA.Squad.joined else msg.ifBlank { StringsA.Squad.joinFailed }
                            if (ok) code = ""
                            busy = false
                            runCatching { load() }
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

private fun roleLabel(role: String?): String = when (role) {
    "owner" -> StringsA.Squad.roleOwner
    "admin" -> StringsA.Squad.roleAdmin
    else -> StringsA.Squad.roleMember
}

/**
 * /squad/[id] — حزب واحد: بياناته من squad، أعضاؤه من squad_members،
 * كود الدعوة، والخروج بـleaveSquad. من غير معرّف بيعرض أحزابك تختار منها.
 */
@Composable
fun SquadIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val c = LocalWanasColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var openId by remember { mutableStateOf(arg) }
    var squads by remember { mutableStateOf<List<Squad>?>(null) }
    var squad by remember { mutableStateOf<Squad?>(null) }
    var members by remember { mutableStateOf<List<SquadMember>?>(null) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    suspend fun loadPicker() {
        squads = withContext(Dispatchers.IO) { client.mySquads() }
        loading = false
    }

    suspend fun loadDetail(id: String) {
        loading = true
        failed = false
        val sq = withContext(Dispatchers.IO) { client.squad(id) }
        squad = sq
        if (sq == null) {
            failed = true
            loading = false
            return
        }
        members = withContext(Dispatchers.IO) { client.squadMembers(id) }
        loading = false
    }

    LaunchedEffect(openId) {
        runCatching {
            if (openId == null) loadPicker() else loadDetail(openId!!)
        }.onFailure {
            android.util.Log.e("WanasPkgA", "squad load ${it.message}")
            failed = true
            loading = false
        }
    }

    Column(Modifier.fillMaxSize().background(c.background)) {
        PkgHeader(
            title = if (openId == null) StringsA.Squad.pickTitle else (squad?.name ?: StringsA.Squad.title),
            backDesc = StringsA.Squad.backDesc,
            onBack = {
                if (openId != null && arg == null) {
                    openId = null
                    loading = true
                } else {
                    onBack()
                }
            },
        )
        when {
            loading -> PkgLoading()
            failed -> PkgError(StringsA.Squad.notFound, onRetry = { scope.launch { runCatching { if (openId == null) loadPicker() else loadDetail(openId!!) } } })
            openId == null -> {
                val list = squads.orEmpty()
                if (list.isEmpty()) {
                    PkgEmpty(StringsA.Squad.empty)
                } else {
                    LazyColumn(Modifier.fillMaxSize()) {
                        item { Text(StringsA.Squad.noIdHint, style = MaterialTheme.typography.bodySmall, color = c.muted, modifier = Modifier.padding(16.dp)) }
                        items(list, key = { it.id }) { sq ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .background(c.surface, RoundedCornerShape(16.dp))
                                    .clickable { openId = sq.id }
                                    .padding(14.dp)
                                    .semantics { contentDescription = "حزب " + sq.name },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(sq.emoji, style = MaterialTheme.typography.titleMedium, color = c.text)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(sq.name, style = MaterialTheme.typography.bodyMedium, color = c.text)
                                    Text(
                                        arNum(sq.maxMembers) + " " + StringsA.Squad.members,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.muted,
                                    )
                                }
                            }
                        }
                        item { Spacer(Modifier.height(24.dp)) }
                    }
                }
            }
            else -> {
                val sq = squad
                if (sq == null) {
                    PkgError(StringsA.Squad.notFound)
                } else {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    ) {
                        PkgCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(sq.emoji, style = MaterialTheme.typography.displaySmall, color = c.text)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(sq.name, style = MaterialTheme.typography.titleMedium, color = c.text)
                                    Text(
                                        arNum(sq.maxMembers) + " " + StringsA.Squad.members +
                                            (sq.myRole?.let { " · " + roleLabel(it) } ?: ""),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.muted,
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(StringsA.Squad.inviteCode, style = MaterialTheme.typography.bodySmall, color = c.muted)
                            Spacer(Modifier.height(4.dp))
                            LtrText(sq.inviteCode, style = MaterialTheme.typography.titleMedium, color = c.goldText)
                            Spacer(Modifier.height(8.dp))
                            PkgOutlineButton(
                                text = StringsA.Squad.copy,
                                desc = StringsA.Squad.copy,
                                onClick = {
                                    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                        as android.content.ClipboardManager
                                    cm.setPrimaryClip(android.content.ClipData.newPlainText("WANAS", sq.inviteCode))
                                    note = StringsA.Squad.copied
                                },
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        PkgSectionTitle(StringsA.Squad.members)
                        val m = members.orEmpty()
                        if (m.isEmpty()) {
                            Text(StringsA.Squad.empty, style = MaterialTheme.typography.bodySmall, color = c.muted)
                        } else {
                            m.forEach { mem ->
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    PkgAvatar(url = null, name = mem.name ?: mem.username, size = 38.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            mem.name ?: mem.username ?: StringsA.Common.unknown,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = c.text,
                                            maxLines = 1,
                                        )
                                        mem.username?.let {
                                            LtrLtrText("@" + it, style = MaterialTheme.typography.labelSmall, color = c.muted)
                                        }
                                    }
                                    Text(
                                        roleLabel(mem.role),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.goldText,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        PkgOutlineButton(
                            text = StringsA.Squad.leave,
                            enabled = !busy,
                            desc = StringsA.Squad.leave,
                            onClick = {
                                busy = true
                                note = null
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { client.leaveSquad(sq.id) }
                                    note = if (ok) StringsA.Squad.left else StringsA.Squad.leaveFailed
                                    busy = false
                                    if (ok && arg == null) {
                                        openId = null
                                        loading = true
                                    }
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
    }
}
