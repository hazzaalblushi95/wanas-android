package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.ModBan
import app.wanas.data.ModCaseNotice
import app.wanas.data.ModNoticeRules
import app.wanas.data.ModStatus

/**
 * بند ٦٤ — شريط إشعار الإشراف في الرئيسية: بيظهر بس لو فيه حظر شغّال أو محتوى اتخبّى.
 */
@Composable
fun ModNoticeBanner(st: ModStatus?, onOpen: () -> Unit = {}) {
    if (st == null) return
    if (!ModNoticeRules.bannerVisible(st.ban, st.cases.size)) return
    val c = LocalWanasColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface)
            .border(1.dp, c.red, RoundedCornerShape(16.dp))
            .clickable { onOpen() }
            .padding(12.dp)
            .testTag("modnotice-banner")
            .semantics { contentDescription = "إشعار إشراف على حسابك" },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                ModNoticeRules.bannerTitle(st.ban),
                color = c.text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth().testTag("modnotice-banner-title"),
            )
            Text(
                ModNoticeRules.bannerSub(st.ban),
                color = c.muted,
                fontSize = 12.sp,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth().testTag("modnotice-banner-sub"),
            )
        }
    }
}

/**
 * الشاشة الكاملة: الحظر + المحتوى المخفي + زرار الاعتراض وخانته.
 */
@Composable
fun ModNoticePanel(
    st: ModStatus?,
    busy: Boolean = false,
    onAppeal: (caseId: String, text: String) -> Unit = { _, _ -> },
) {
    val c = LocalWanasColors.current
    var openId by remember { mutableStateOf<String?>(null) }
    var text by remember { mutableStateOf("") }

    if (st == null || (!ModNoticeRules.bannerVisible(st.ban, st.cases.size))) {
        Text(
            ModNoticeRules.EMPTY,
            color = c.muted,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 30.dp).testTag("modnotice-empty"),
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        st.ban?.let { ban ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(c.surface)
                    .border(1.dp, c.border, RoundedCornerShape(20.dp))
                    .padding(14.dp)
                    .testTag("modnotice-ban"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    ModNoticeRules.BANNER_TITLE_BAN,
                    color = c.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    ModNoticeRules.banLine(ban),
                    color = c.text,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth().testTag("modnotice-ban-line"),
                )
                Text(
                    ModNoticeRules.BAN_META,
                    color = c.muted,
                    fontSize = 11.5.sp,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        st.cases.forEach { kase ->
            ModCaseNoticeCard(
                kase = kase,
                busy = busy,
                open = openId == kase.id,
                text = text,
                onText = { text = ModNoticeRules.appealText(it) },
                onOpen = { openId = kase.id; text = "" },
                onCancel = { openId = null },
                onSend = { onAppeal(kase.id, text) },
            )
        }
    }
}

@Composable
private fun ModCaseNoticeCard(
    kase: ModCaseNotice,
    busy: Boolean,
    open: Boolean,
    text: String,
    onText: (String) -> Unit,
    onOpen: () -> Unit,
    onCancel: () -> Unit,
    onSend: () -> Unit,
) {
    val c = LocalWanasColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(20.dp))
            .padding(14.dp)
            .testTag("modnotice-case"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            ModNoticeRules.caseTitle(kase.kind),
            color = c.text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Right,
            modifier = Modifier.fillMaxWidth().testTag("modnotice-case-title"),
        )
        Text(
            ModNoticeRules.caseBody(kase.state),
            color = c.text,
            fontSize = 13.sp,
            textAlign = TextAlign.Right,
            modifier = Modifier.fillMaxWidth().testTag("modnotice-case-body"),
        )
        val appeal = ModNoticeRules.appealLine(kase.appeal)
        when {
            appeal != null -> Text(
                appeal,
                color = c.muted,
                fontSize = 11.5.sp,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth().testTag("modnotice-appeal-line"),
            )
            open -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BasicTextField(
                    value = text,
                    onValueChange = onText,
                    textStyle = androidx.compose.ui.text.TextStyle(color = c.text, fontSize = 13.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 70.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, c.border, RoundedCornerShape(14.dp))
                        .padding(10.dp)
                        .testTag("modnotice-input")
                        .semantics { contentDescription = ModNoticeRules.APPEAL_HINT },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (busy) "بيتبعت..." else ModNoticeRules.APPEAL_SEND,
                        color = c.background,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.gold)
                            .clickable(enabled = !busy) { onSend() }
                            .padding(horizontal = 18.dp, vertical = 13.dp)
                            .testTag("modnotice-send"),
                    )
                    Text(
                        "إلغاء",
                        color = c.text,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .border(1.dp, c.border, RoundedCornerShape(999.dp))
                            .clickable { onCancel() }
                            .padding(horizontal = 18.dp, vertical = 13.dp)
                            .testTag("modnotice-cancel"),
                    )
                }
            }
            else -> Text(
                ModNoticeRules.APPEAL_BTN,
                color = c.background,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(c.gold)
                    .clickable { onOpen() }
                    .padding(horizontal = 18.dp, vertical = 13.dp)
                    .testTag("modnotice-appeal-btn"),
            )
        }
    }
}

/** كارت الحظر لوحده — للاختبار وللاستخدام في أي شاشة. */
@Composable
fun ModBanCard(ban: ModBan) {
    val c = LocalWanasColors.current
    Text(
        ModNoticeRules.banLine(ban),
        color = c.text,
        fontSize = 13.sp,
        textAlign = TextAlign.Right,
        modifier = Modifier.fillMaxWidth().testTag("modnotice-ban-line"),
    )
}
