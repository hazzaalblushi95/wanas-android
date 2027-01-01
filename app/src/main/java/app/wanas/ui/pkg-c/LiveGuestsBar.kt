package app.wanas.ui.pkg_c

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * بند ٥٥ — شريط ضيوف اللايف فوق البث، المكافئ لـ`components/live-guests.tsx`:
 * المضيف: «الضيوف» بعدد الطلبات + «اكتم/فك الكتم» + «إنهاء الضيف»، وبانل فيه الطلبات
 * والضيف اللي على الهواء والمستني ردهم والمشاهدين اللي ينفع يتدعوا.
 * المشاهد: «اطلب تنضم» أو «الطلب اتبعت — إلغاء» أو «إنهاء مشاركتي»، وكارت قبول/رفض لو اتدعى.
 */
@Composable
fun LiveGuestsBar(
    rows: List<GuestRow>,
    names: Map<String, String>,
    viewers: List<String> = emptyList(),
    me: String? = null,
    host: Boolean = false,
    flags: GuestFlags = GuestFlags(),
    onRequest: () -> Unit = {},
    onCancelMine: () -> Unit = {},
    onInvite: (String) -> Unit = {},
    onEndGuest: (String) -> Unit = {},
    onMuteGuest: (String, Boolean) -> Unit = { _, _ -> },
    onRespond: (Boolean) -> Unit = {},
    onToggleGuests: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var panel by remember { mutableStateOf(false) }
    val mine = LiveGuestsRules.mineState(rows, me, host)
    val muted = LiveGuestsRules.muted(rows, me, host)
    val liveG = LiveGuestsRules.liveGuest(rows)
    val reqs = LiveGuestsRules.requests(rows)
    val invited = LiveGuestsRules.invited(rows)
    val nm = { u: String -> names[u] ?: "ونس" }

    Column(modifier = modifier.fillMaxWidth().testTag("lg-bar")) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (host) {
                Pill(
                    text = LiveGuestsRules.GUESTS + if (reqs.isNotEmpty()) "  " + reqs.size else "",
                    tag = "lg-panel-toggle",
                    desc = "الضيوف",
                ) {
                    panel = !panel
                }
                if (liveG != null) {
                    Pill(
                        text = if (liveG.mutedByHost) LiveGuestsRules.UNMUTE else LiveGuestsRules.MUTE,
                        tag = "lg-mute",
                        off = liveG.mutedByHost,
                        desc = "اكتم الضيف",
                    ) { onMuteGuest(liveG.userId, !liveG.mutedByHost) }
                    Pill(
                        text = LiveGuestsRules.END_GUEST,
                        tag = "lg-end-guest",
                        danger = true,
                        desc = "إنهاء الضيف",
                    ) { onEndGuest(liveG.userId) }
                }
            } else {
                when (mine) {
                    "none" -> if (flags.guests) {
                        Pill(text = LiveGuestsRules.ASK, tag = "lg-ask", desc = "اطلب تنضم") { onRequest() }
                    }
                    "requested" -> Pill(
                        text = LiveGuestsRules.ASK_CANCEL,
                        tag = "lg-cancel",
                        desc = "الطلب اتبعت — إلغاء",
                    ) { onCancelMine() }
                    "live" -> Pill(
                        text = LiveGuestsRules.END_MINE,
                        tag = "lg-end-mine",
                        danger = true,
                        desc = "إنهاء مشاركتي",
                    ) { onCancelMine() }
                }
            }
        }

        if (!host && mine == "invited") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 10.dp)
                    .background(Color(0xF0141418), RoundedCornerShape(16.dp))
                    .padding(14.dp)
                    .testTag("lg-invite-card"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    LiveGuestsRules.INVITE_CARD,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Btn(LiveGuestsRules.ACCEPT, "lg-accept", green = true) { onRespond(true) }
                    Btn(LiveGuestsRules.REJECT, "lg-reject") { onRespond(false) }
                }
            }
        }

        if (host && panel) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .background(Color(0xF0141418), RoundedCornerShape(16.dp))
                    .padding(12.dp)
                    .testTag("lg-panel"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        LiveGuestsRules.GUESTS,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.End,
                    )
                    Pill(
                        text = if (flags.guests) LiveGuestsRules.GUESTS_ON else LiveGuestsRules.GUESTS_OFF,
                        tag = "lg-toggle-guests",
                        off = !flags.guests,
                        desc = "تشغيل أو قفل الضيوف",
                    ) { onToggleGuests() }
                    Text(
                        "\u2715",
                        color = Color.White,
                        fontSize = 16.sp,
                        modifier = Modifier
                            .size(44.dp)
                            .clickable { panel = false }
                            .testTag("lg-close")
                            .semantics { contentDescription = "إغلاق" },
                        textAlign = TextAlign.Center,
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    reqs.forEach { r ->
                        ItemRow(nm(r.userId), LiveGuestsRules.TAG_REQUEST, "lg-request-" + r.userId) {
                            Btn(LiveGuestsRules.ACCEPT, "lg-accept-" + r.userId, green = true) { onInvite(r.userId) }
                        }
                    }
                    if (liveG != null) {
                        ItemRow(nm(liveG.userId), LiveGuestsRules.TAG_LIVE, "lg-live-item", null)
                    }
                    invited.forEach { r ->
                        ItemRow(nm(r.userId), LiveGuestsRules.TAG_WAITING, "lg-waiting-" + r.userId, null)
                    }
                    LiveGuestsRules.invitable(viewers, rows, me).forEach { u ->
                        ItemRow(nm(u), null, "lg-viewer-" + u) {
                            Btn(LiveGuestsRules.INVITE_VIEWER, "lg-invite-" + u) { onInvite(u) }
                        }
                    }
                    if (viewers.isEmpty() && rows.isEmpty()) {
                        Text(
                            LiveGuestsRules.NO_VIEWERS,
                            color = Color(0xB3FFFFFF),
                            fontSize = 12.5.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp).testTag("lg-empty"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Pill(
    text: String,
    tag: String,
    desc: String,
    off: Boolean = false,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val bg = when {
        danger -> Color(0xD9C0392B)
        off -> Color(0xCC3A1212)
        else -> Color(0x80000000)
    }
    Text(
        text,
        color = if (off) Color(0xFFFF8A8A) else Color.White,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .heightIn(min = 44.dp)
            .background(bg, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 12.dp)
            .testTag(tag)
            .semantics { contentDescription = desc },
    )
}

@Composable
private fun Btn(text: String, tag: String, green: Boolean = false, onClick: () -> Unit) {
    Text(
        text,
        color = Color.White,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .heightIn(min = 44.dp)
            .background(if (green) Color(0xFF2E9D5B) else Color(0x24FFFFFF), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(tag)
            .semantics { contentDescription = text },
    )
}

@Composable
private fun ItemRow(name: String, tagText: String?, tag: String, action: (@Composable () -> Unit)?) {
    Row(
        modifier = Modifier.fillMaxWidth().testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            name,
            color = Color.White,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
        )
        if (tagText != null) {
            Text(tagText, color = Color(0xFFFFD166), fontSize = 11.5.sp)
        }
        action?.invoke()
    }
}
