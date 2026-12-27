package app.wanas.ui.pkg_b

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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.AppNotification
import app.wanas.data.SupabaseClient
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.pkg_a.arNum
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * `/notifications` — من جدول notifications (نفس اللي الجرس بيقرا منه).
 *
 * الفلترة على المجموعات الحقيقية (تفاعلات/تعليقات/متابعات/رسايل) من عمود kind،
 * وعلامة «جديد» من read_at. فتح الشاشة بيعلّم المقروء على السيرفر مرة واحدة.
 */
@Composable
fun NotificationsScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<AppNotification>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var unread by remember { mutableStateOf(0) }
    var filter by remember { mutableStateOf("all") }

    fun load(markRead: Boolean) {
        failed = false
        scope.launch {
            val list = withContext(Dispatchers.IO) { client.notifications(limit = 60) }
            // العدّاد بيتقري قبل التعليم كمقروء — وإلا بيفضل صفر والتوب بار بيقول رقم تاني
            val unreadBefore = withContext(Dispatchers.IO) { client.unreadNotifications() }
            rows = list
            unread = unreadBefore
            if (markRead) {
                withContext(Dispatchers.IO) { client.markNotificationsRead() }
            }
            android.util.Log.i(
                "WanasNotifsB",
                "NOTIF_LOAD rows=" + list.size + " unread=" + unread + " markRead=" + markRead,
            )
        }
    }

    LaunchedEffect(Unit) { load(markRead = true) }

    BScreen(
        title = StringsB.s("notif.title"),
        backDesc = "رجوع من الإشعارات",
        onBack = onBack,
        actions = {
            Text(
                text = StringsB.s("notif.refresh"),
                style = MaterialTheme.typography.labelLarge,
                color = c.goldText,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { load(markRead = false) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .semantics { contentDescription = "حدّث الإشعارات" },
            )
        },
    ) {
        Column(modifier = Modifier.fillMaxSize().semantics { contentDescription = "شاشة الإشعارات" }) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = StringsB.s("notif.unreadCount") + arNum(unread),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (unread > 0) c.goldText else c.muted,
                    modifier = Modifier.semantics { contentDescription = "عدد غير المقروء " + arNum(unread) },
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .semantics { contentDescription = "فلاتر الإشعارات" },
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BChip(StringsB.s("notif.all"), filter == "all", "فلتر الكل") { filter = "all" }
                BChip(StringsB.s("notif.unread"), filter == "unread", "فلتر الجديد") { filter = "unread" }
                BChip(StringsB.s("notif.reactions"), filter == "reactions", "فلتر التفاعلات") { filter = "reactions" }
                BChip(StringsB.s("notif.comments"), filter == "comments", "فلتر التعليقات") { filter = "comments" }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BChip(StringsB.s("notif.follows"), filter == "follows", "فلتر المتابعات") { filter = "follows" }
                BChip(StringsB.s("notif.messages"), filter == "messages", "فلتر الرسايل") { filter = "messages" }
                BChip(StringsB.s("notif.other"), filter == "other", "فلتر التاني") { filter = "other" }
            }
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.border))

            val all = rows
            val shown = all?.filter { n ->
                when (filter) {
                    "unread" -> !n.read
                    "reactions" -> n.kind.lowercase() in setOf("like", "reaction", "love", "gift", "remix")
                    "comments" -> n.kind.lowercase() in setOf("comment", "reply", "mention", "tag")
                    "follows" -> n.kind.lowercase() in setOf("follow", "friend", "request", "accept")
                    "messages" -> n.kind.lowercase() in setOf("message", "dm", "chat")
                    "other" -> n.kind.lowercase() !in setOf(
                        "like", "reaction", "love", "gift", "remix",
                        "comment", "reply", "mention", "tag",
                        "follow", "friend", "request", "accept",
                        "message", "dm", "chat",
                    )
                    else -> true
                }
            }
            when {
                all == null -> BState(StringsB.s("common.loading"), "الإشعارات بتتحمّل")
                failed -> BError(StringsB.s("common.error"), "خطأ في الإشعارات") { load(markRead = false) }
                shown.isNullOrEmpty() -> BState(
                    if (filter == "unread") StringsB.s("notif.emptyUnread") else StringsB.s("notif.empty"),
                    "مفيش إشعارات",
                )
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(shown, key = { it.id }) { n ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .semantics { contentDescription = "إشعار " + kindLabel(n.kind) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(36.dp).clip(CircleShape).background(
                                    if (n.read) c.surface else c.goldSoft,
                                ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(text = iconFor(n.kind), fontSize = 15.sp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = n.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (n.read) c.muted else c.text,
                                )
                                val actor = n.actorName
                                if (actor != null) {
                                    Text(
                                        text = actor,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.muted,
                                        fontSize = 11.sp,
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = bdate(n.createdAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun iconFor(kind: String): String = when (kind.lowercase()) {
    "like", "reaction", "love" -> "\u2764"
    "gift" -> "\uD83C\uDF81"
    "comment", "reply" -> "\uD83D\uDCAC"
    "mention", "tag" -> "@"
    "follow", "friend", "request", "accept" -> "\u2795"
    "message", "dm", "chat" -> "\u2709"
    "remix" -> "\uD83D\uDD01"
    else -> "\uD83D\uDD14"
}

/** وقت عربي نسبي: «الآن» / «من ٥ دقايق» / «من ٣ ساعات» / «أمس» / تاريخ قصير. */
private fun shortTime(iso: String): String {
    if (iso.isBlank()) return ""
    val then = try {
        java.time.Instant.parse(iso)
    } catch (e: Exception) {
        val t = iso.substringAfter('T', "")
        return if (t.length >= 5) t.take(5) else ""
    }
    val mins = java.time.Duration.between(then, java.time.Instant.now()).toMinutes()
    return when {
        mins < 1L -> "الآن"
        mins < 60L -> "من " + arUnits(mins, "دقيقة", "دقيقتين", "دقايق")
        mins < 1440L -> "من " + arUnits(mins / 60, "ساعة", "ساعتين", "ساعات")
        mins < 2880L -> "أمس"
        mins < 10080L -> "من " + arUnits(mins / 1440, "يوم", "يومين", "أيام")
        else -> {
            val d = java.time.LocalDate.ofInstant(then, java.time.ZoneId.systemDefault())
            arDigits(d.dayOfMonth) + " " + arMonth(d.monthValue)
        }
    }
}

/** ١ → «دقيقة» · ٢ → «دقيقتين» · ٣–١٠ → «٥ دقايق» · ١١+ → «١٥ دقيقة». */
private fun arUnits(n: Long, one: String, two: String, few: String): String = when {
    n == 1L -> one
    n == 2L -> two
    n in 3L..10L -> arDigits(n.toInt()) + " " + few
    else -> arDigits(n.toInt()) + " " + one
}

private val AR_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

private fun arDigits(n: Int): String = n.toString().map { c ->
    if (c in '0'..'9') AR_DIGITS[c - '0'] else c
}.joinToString("")

private fun arMonth(m: Int): String = listOf(
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
).getOrElse(m - 1) { "" }
