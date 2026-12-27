package app.wanas.ui.pkg_b

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.ChatMessage
import app.wanas.data.Profile
import app.wanas.data.SupabaseClient
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.LtrText
import app.wanas.ui.pkg_a.arNum
import app.wanas.ui.VerifiedBadge
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * `/chat/info/[id]` — معلومات المحادثة: بروفايل الطرف التاني الحقيقي، إحصائيات
 * الرسايل والميديا والمميزة من `direct_messages`، إعداد «مين يقدر يبعتلك» من
 * الدوال `get_message_settings`/`set_message_settings`، وإبلاغ في `content_reports`.
 *
 * مفيش حظر ولا كتم من الشاشة دي: العميل ماعندوش دالة حظر، وزر بلا سيرفر = زر ميت.
 */
@Composable
fun ChatInfoIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    val peerId = bid(arg, "chat")

    var profile by remember(peerId) { mutableStateOf<Profile?>(null) }
    var messages by remember(peerId) { mutableStateOf<List<ChatMessage>?>(null) }
    var starredCount by remember(peerId) { mutableStateOf(0) }
    var who by remember { mutableStateOf<String?>(null) }
    var loaded by remember(peerId) { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var blocked by remember(peerId) { mutableStateOf(false) }

    LaunchedEffect(peerId) {
        if (peerId == null) {
            loaded = true
            return@LaunchedEffect
        }
        val p = withContext(Dispatchers.IO) { client.profileById(peerId) }
        val msgs = withContext(Dispatchers.IO) { client.thread(peerId) }
        val stars = withContext(Dispatchers.IO) { client.starredIds() }
        val setting = withContext(Dispatchers.IO) { client.messageSettings() }
        val blocks = withContext(Dispatchers.IO) { client.blockedUsers() }
        profile = p
        messages = msgs
        starredCount = msgs.count { it.id in stars }
        who = setting
        blocked = blocks.contains(peerId)
        loaded = true
        android.util.Log.i(
            "WanasChatB",
            "CHAT_INFO peer=" + peerId + " msgs=" + msgs.size + " who=" + setting,
        )
    }

    BScreen(
        title = StringsB.s("info.title"),
        backDesc = "رجوع من معلومات المحادثة",
        onBack = onBack,
    ) {
        when {
            !loaded -> BState(StringsB.s("info.loading"), "معلومات المحادثة بتتحمّل")
            peerId == null -> BState(StringsB.s("chat.notFound"), "المحادثة مش موجودة")
            else -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
                    .semantics { contentDescription = "شاشة معلومات المحادثة" },
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val p = profile
                val msgs = messages.orEmpty()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.surface)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier.size(72.dp).clip(CircleShape).background(c.surface2),
                        contentAlignment = Alignment.Center,
                    ) {
                        val avatar = p?.avatarUrl
                        if (avatar != null) {
                            AsyncImage(
                                model = avatar,
                                contentDescription = "صورة الطرف التاني",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(72.dp).clip(CircleShape),
                            )
                        } else {
                            Text(
                                text = (p?.displayName ?: "و").trim().take(1),
                                style = MaterialTheme.typography.titleLarge,
                                color = c.goldText,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = p?.displayName ?: "مستخدم ونس",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.text,
                        )
                        if (p?.verified == true) {
                            Spacer(Modifier.width(6.dp))
                            VerifiedBadge(tone = p?.tone ?: "yellow")
                        }
                    }
                    val uname = p?.username
                    if (!uname.isNullOrBlank()) {
                        LtrText(
                            text = "@" + uname,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                    }
                    val bio = p?.bio
                    Text(
                        text = bio?.takeIf { it.isNotBlank() } ?: StringsB.s("info.noBio"),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    val city = p?.city
                    if (!city.isNullOrBlank()) {
                        Text(
                            text = city,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatBox(StringsB.s("info.messages"), arNum(msgs.size), "عدد الرسايل")
                    StatBox(
                        StringsB.s("info.media"),
                        arNum(msgs.count { !it.mediaUrl.isNullOrBlank() }),
                        "عدد الميديا",
                    )
                    StatBox(StringsB.s("info.starred"), arNum(starredCount), "عدد المميزة")
                }

                val last = msgs.lastOrNull()
                if (last != null) {
                    Text(
                        text = StringsB.s("info.since") + bdate(last.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                        modifier = Modifier.semantics { contentDescription = "وقت آخر رسالة" },
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(c.surface)
                        .padding(14.dp),
                ) {
                    Text(
                        text = StringsB.s("info.whoCanMessage"),
                        style = MaterialTheme.typography.labelLarge,
                        color = c.muted,
                    )
                    Spacer(Modifier.width(8.dp))
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            "everyone" to StringsB.s("info.everyone"),
                            "friends" to StringsB.s("info.friends"),
                            "nobody" to StringsB.s("info.nobody"),
                        ).forEach { (key, label) ->
                            BChip(label, who == key, "مين يقدر يبعتلك " + label) {
                                val prev = who
                                who = key
                                note = null
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { client.setMessageSettings(key) }
                                    android.util.Log.i("WanasChatB", "CHAT_INFO who=" + key + " ok=" + ok)
                                    if (ok) {
                                        note = StringsB.s("info.saved")
                                    } else {
                                        who = prev
                                        note = StringsB.s("info.saveFailed")
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = if (blocked) "إلغاء حظر الشخص" else "حظر الشخص",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (blocked) c.goldText else c.red,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(c.surface)
                        .clickable {
                            val target = !blocked
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    if (target) client.blockUser(peerId) else client.unblockUser(peerId)
                                }
                                android.util.Log.i("WanasChatB", "CHAT_INFO block=" + target + " ok=" + ok)
                                if (ok) {
                                    blocked = target
                                    note = if (target) "الشخص اتحظر — مش هيقدر يبعتلك." else "الحظر اتشال."
                                } else {
                                    note = "الحظر ماحصلش — جرّب تاني."
                                }
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 13.dp)
                        .semantics { contentDescription = if (blocked) "إلغاء حظر الشخص" else "حظر الشخص" },
                )

                Text(
                    text = StringsB.s("info.report"),
                    style = MaterialTheme.typography.labelLarge,
                    color = c.red,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(c.surface)
                        .clickable {
                            scope.launch {
                                val err = withContext(Dispatchers.IO) {
                                    client.reportContent(
                                        reason = "إبلاغ عن شخص من معلومات المحادثة",
                                        kind = "user",
                                        reportedUserId = peerId,
                                    )
                                }
                                note = err ?: StringsB.s("info.reported")
                                android.util.Log.i("WanasChatB", "CHAT_INFO report err=" + err)
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 13.dp)
                        .semantics { contentDescription = "إبلاغ عن الشخص" },
                )

                val n = note
                if (n != null) {
                    Text(
                        text = n,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.goldText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface2, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .semantics { contentDescription = "حالة الحفظ" },
                    )
                }
            }
        }
    }
}

/** مربع رقم صغير — إحصائيات المحادثة. */
@Composable
private fun StatBox(label: String, value: String, desc: String) {
    val c = LocalWanasColors.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .semantics { contentDescription = desc },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = c.goldText)
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
            fontSize = 11.sp,
        )
    }
}
