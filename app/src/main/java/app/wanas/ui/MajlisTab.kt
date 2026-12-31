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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.MajlisRoom
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** تصنيفات المجالس — منقولة حرفيًا من app/(tabs)/councils.tsx. */
private val COUNCIL_CATEGORIES = listOf("حكايات", "نقاش", "قرآن وذكر", "تعلّم")

/** المجالس — الغرف الحقيقية من majlis_rooms. */
@Composable
fun MajlisTab(client: SupabaseClient) {
    val c = LocalWanasColors.current
    var rooms by remember { mutableStateOf<List<MajlisRoom>?>(null) }
    var query by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newTopic by remember { mutableStateOf("") }
    var newCategory by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    var interests by remember { mutableStateOf<List<String>>(emptyList()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(reload) {
        rooms = withContext(Dispatchers.IO) { client.rooms() }
        interests = withContext(Dispatchers.IO) { client.myInterests() }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabHeader(Lang.t("tab.councils")) {
            Text("بحث", style = MaterialTheme.typography.bodySmall, color = c.muted)
            Spacer(Modifier.width(12.dp))
            Text("افتح مجلس", style = MaterialTheme.typography.bodySmall, color = c.goldText)
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text("دوّر على مجلس بالاسم أو الموضوع", style = MaterialTheme.typography.bodySmall, color = c.muted) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .semantics { contentDescription = "بحث في المجالس" },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            (listOf("") + COUNCIL_CATEGORIES).forEach { cc ->
                val on = cat == cc
                Text(
                    if (cc.isEmpty()) "الكل" else cc,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (on) androidx.compose.ui.graphics.Color(0xFF000000) else c.muted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (on) c.gold else c.surface2)
                        .clickable { cat = cc }
                        .semantics { contentDescription = "تصنيف " + (if (cc.isEmpty()) "الكل" else cc) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }
        // «مواضيع ليك» — اهتمامات المستخدم + مواضيع/وسوم المجالس، بنفس ترتيب RN
        val topicList = run {
            val counts = LinkedHashMap<String, Int>()
            rooms?.forEach { r ->
                r.topic?.trim()?.takeIf { it.isNotEmpty() }?.let { counts[it] = (counts[it] ?: 0) + 1 }
                r.tags.forEach { tg -> if (tg.isNotEmpty()) counts[tg] = (counts[tg] ?: 0) + 1 }
            }
            val out = interests.toMutableList()
            counts.entries.sortedByDescending { it.value }.forEach { if (!out.contains(it.key)) out.add(it.key) }
            out.take(8)
        }
        if (topicList.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "مواضيع ليك",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    modifier = Modifier.semantics { contentDescription = "مواضيع ليك" },
                )
                topicList.forEach { t ->
                    val on = query.trim() == t
                    Text(
                        t,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (on) androidx.compose.ui.graphics.Color(0xFF000000) else c.goldText,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (on) c.gold else c.surface2)
                            .clickable { query = if (on) "" else t }
                            .semantics { contentDescription = "موضوع " + t }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
        val list = rooms
        val q = query.trim().lowercase()
        val shown = list?.filter { room ->
            val byCat = cat.isEmpty() || room.category == cat
            val byQuery = q.isEmpty() || listOfNotNull(room.title, room.topic, room.hostName, room.hostUsername, room.category)
                .any { it.lowercase().contains(q) }
            byCat && byQuery
        }
        when {
            list == null -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("بنجيب المجالس…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
            list.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    "مفيش مجالس مفتوحة دلوقتي. افتح مجلسك وأجمع الونس.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    textAlign = TextAlign.Center,
                )
            }
            shown.isNullOrEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    "مفيش مجلس بالاسم أو التصنيف ده.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    textAlign = TextAlign.Center,
                )
            }
            else -> {
                val hero = shown.firstOrNull { it.live || it.status == "live" }
                val rest = if (hero == null) shown else shown.filter { it.id != hero.id }
                LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = "قائمة المجالس" },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 4.dp, bottom = 24.dp),
            ) {
                // عنوان القسم بنص RN: «مجالس قادمة» لو فيه مجلس مجدول، وإلا «مجالس متاحة»
                item(key = "section") {
                    Text(
                        if (shown.any { it.status == "scheduled" }) "مجالس قادمة" else "مجالس متاحة",
                        style = MaterialTheme.typography.titleSmall,
                        color = c.text,
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .semantics { contentDescription = "قسم المجالس" },
                    )
                }
                if (hero != null) {
                    item(key = "hero") { MajlisHero(hero) }
                }
                items(rest, key = { it.id }) { room -> MajlisRow(room) }
                }
            }
        }

        // زر «ابدأ مجلس» بنص RN + شيت «مجلس جديد»
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text(
                "ابدأ مجلس",
                style = MaterialTheme.typography.bodyMedium,
                color = androidx.compose.ui.graphics.Color(0xFF000000),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .clip(RoundedCornerShape(999.dp))
                    .background(c.gold)
                    .clickable { creating = true }
                    .semantics { contentDescription = "ابدأ مجلس" }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }

        if (creating) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(androidx.compose.ui.graphics.Color(0x99000000))
                    .clickable { if (!saving) creating = false },
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .background(c.background)
                        .padding(18.dp),
                ) {
                    Text(
                        "مجلس جديد",
                        style = MaterialTheme.typography.titleMedium,
                        color = c.text,
                        modifier = Modifier.semantics { contentDescription = "مجلس جديد" },
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        singleLine = true,
                        placeholder = { Text("اسم المجلس", style = MaterialTheme.typography.bodySmall, color = c.muted) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = "عنوان المجلس" },
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newTopic,
                        onValueChange = { newTopic = it },
                        singleLine = true,
                        placeholder = { Text("الموضوع (اختياري)", style = MaterialTheme.typography.bodySmall, color = c.muted) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = "موضوع المجلس" },
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        COUNCIL_CATEGORIES.forEach { cc ->
                            val on = newCategory == cc
                            Text(
                                cc,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (on) androidx.compose.ui.graphics.Color(0xFF000000) else c.muted,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (on) c.gold else c.surface2)
                                    .clickable { newCategory = if (on) null else cc }
                                    .semantics { contentDescription = "تصنيف جديد " + cc }
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        if (saving) "بنجهّز المجلس…" else "افتح المجلس",
                        style = MaterialTheme.typography.bodyMedium,
                        color = androidx.compose.ui.graphics.Color(0xFF000000),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.gold)
                            .clickable(enabled = !saving && newTitle.trim().isNotEmpty()) {
                                if (saving || newTitle.trim().isEmpty()) return@clickable
                                saving = true
                                scope.launch {
                                    val id = withContext(Dispatchers.IO) {
                                        client.createCouncil(
                                            title = newTitle,
                                            topic = newTopic,
                                            category = newCategory,
                                        )
                                    }
                                    saving = false
                                    if (id != null) {
                                        newTitle = ""
                                        newTopic = ""
                                        newCategory = null
                                        creating = false
                                        reload++
                                        Nav.to("/council/" + id)
                                    }
                                }
                            }
                            .semantics { contentDescription = "افتح المجلس" }
                            .padding(vertical = 12.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun MajlisRow(room: MajlisRoom) {
    val c = LocalWanasColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(c.surface2)
            // بند ١٣٥: الصف كان بيتعرض من غير أي ضغطة — دلوقتي بيفتح غرفة المجلس
            .clickable { Nav.to("/council/" + room.id) }
            .semantics { contentDescription = "افتح مجلس " + room.title }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(44.dp).clip(CircleShape).background(c.background),
            contentAlignment = Alignment.Center,
        ) {
            Text("\uD83C\uDF99", fontSize = 20.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    room.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (room.live) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.gold)
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    ) {
                        Text(
                            "مباشر",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.background,
                            fontSize = 9.sp,
                        )
                    }
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = room.hostName + (room.topic?.let { " · " + it } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            // زرار الكارت بنص RN: «تذكير» للمجدول و«ادخل» للمتاح
            Text(
                if (room.status == "scheduled") "تذكير" else "ادخل",
                style = MaterialTheme.typography.bodySmall,
                color = c.goldText,
                modifier = Modifier.semantics { contentDescription = "زرار المجلس" },
            )
            Spacer(Modifier.height(3.dp))
            Text(
                "${room.listeners} مستمع",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                fontSize = 11.sp,
            )
        }
    }
}


/** كارت المجلس المباشر — نفس نصوص RN: «مباشر · N مستمع» · العنوان · «انضم». */
@Composable
private fun MajlisHero(room: MajlisRoom) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable { Nav.to("/council/" + room.id) }
            .semantics { contentDescription = "المجلس المباشر" }
            .padding(16.dp),
    ) {
        // RN councils.tsx: <GradientFill colors={["#7B47E0", "#4B2A8C", "#2A1763"]} angle={150} />
        GradientFill(
            colors = listOf(
                androidx.compose.ui.graphics.Color(0xFF7B47E0),
                androidx.compose.ui.graphics.Color(0xFF4B2A8C),
                androidx.compose.ui.graphics.Color(0xFF2A1763),
            ),
            angle = 150f,
            modifier = Modifier.matchParentSize(),
            testTagName = "hero-gradient",
        )
        Column {
            Text(
                "مباشر · " + room.listeners + " مستمع",
                style = MaterialTheme.typography.bodySmall,
                color = androidx.compose.ui.graphics.Color(0xFFFFD84D),
                modifier = Modifier.semantics { contentDescription = "حالة المجلس المباشر" },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                room.title,
                style = MaterialTheme.typography.titleMedium,
                color = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(androidx.compose.ui.graphics.Color(0x33FFFFFF))
                    .padding(horizontal = 18.dp, vertical = 8.dp)
                    .semantics { contentDescription = "انضم" },
            ) {
                Text("انضم", style = MaterialTheme.typography.bodySmall, color = androidx.compose.ui.graphics.Color(0xFFFFFFFF))
            }
        }
    }
}
