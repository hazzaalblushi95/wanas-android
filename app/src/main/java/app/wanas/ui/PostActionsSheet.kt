package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.ui.icons.IonIcon

/**
 * بند ٧٤ (مكوّن post-actions) — قائمة ⋯ للمنشور، بنفس نصوص وأيقونات `rn/components/post-actions.tsx`.
 *
 * المرحلة الأولى دي فيها الإجراءات اللي ليها دعم حقيقي في الكود والسيرفر:
 * انسخ الرابط · انسخ النص · مشاركة على صفحتي · ريميكس · تنزيل · إلغاء المتابعة · بلّغ عن المنشور،
 * وحذف المنشور لصاحبه بس. الإجراءات اللي محتاجة دالة سيرفر جديدة (حفظ · كارت · أرشفة · تعديل ·
 * تثبيت · إخفاء · كتم · حظر · إشعارات · مهتم) مش موجودة هنا عن قصد — مفيش زرار بيعمل حاجة فاضية.
 */
data class PostActionItem(
    val key: String,
    val label: String,
    val icon: String,
    val danger: Boolean = false,
    val onClick: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostActionsSheet(
    visible: Boolean,
    isMine: Boolean,
    /** المنشور اللي بنظبط خصوصية تنزيله — بيستخدمها سِت «خصوصية التنزيل». */
    postId: String = "",
    onClose: () -> Unit,
    onCopyLink: () -> Unit,
    onCopyText: () -> Unit,
    onShare: () -> Unit,
    onRemix: () -> Unit,
    onDownload: () -> Unit,
    onDownloadPrivacy: () -> Unit = {},
    onUnfollow: () -> Unit,
    onReport: (String) -> Unit,
    onDelete: () -> Unit,
) {
    if (!visible) return
    var privacy by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onClose) {
        PostActionsContent(
            isMine = isMine,
            onDownloadPrivacy = { privacy = true },
            onCopyLink = onCopyLink,
            onCopyText = onCopyText,
            onShare = onShare,
            onRemix = onRemix,
            onDownload = onDownload,
            onUnfollow = onUnfollow,
            onReport = onReport,
            onDelete = onDelete,
        )
        // سِت خصوصية التنزيل — نفس DownloadPrivacySheet في RN
        if (postId.isNotBlank()) {
            DownloadPrivacySheet(
                visible = privacy,
                postId = postId,
                onClose = { privacy = false },
            )
        }
    }
}

/** المحتوى نفسه مفصول عن الشيت عشان الاختبار يرسمه ويقيسه من غير modal. */
@Composable
fun PostActionsContent(
    isMine: Boolean,
    onCopyLink: () -> Unit,
    onCopyText: () -> Unit,
    onShare: () -> Unit,
    onRemix: () -> Unit,
    onDownload: () -> Unit,
    onDownloadPrivacy: () -> Unit = {},
    onUnfollow: () -> Unit,
    onReport: (String) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalWanasColors.current
    var reporting by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf("") }

    val quick = listOf(
        PostActionItem("copy", "انسخ الرابط", "link-outline") { onCopyLink() },
        PostActionItem("copytext", "انسخ النص", "copy-outline") { onCopyText() },
        PostActionItem("share", "مشاركة على صفحتي", "send-outline") { onShare() },
        PostActionItem("remix", "ريميكس", "git-compare-outline") { onRemix() },
    )
    val actions = listOf(
        PostActionItem("dl", "تنزيل", "download-outline") { onDownload() },
        PostActionItem("dlpriv", "خصوصية التنزيل", "lock-closed-outline") { onDownloadPrivacy() },
    )
    val manage = if (isMine) listOf(PostActionItem("delete", "حذف المنشور", "trash-outline", danger = true) { onDelete() }) else emptyList()
    val safety = listOf(
        PostActionItem("unfollow", "إلغاء المتابعة", "person-outline") { onUnfollow() },
        PostActionItem("report", "بلّغ عن المنشور", "ellipsis-horizontal", danger = true) { reporting = true },
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 20.dp)
            .testTag("post-actions"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SectionTitle("إجراءات سريعة", c)
        quick.forEach { ActionRow(it, c) }
        SectionTitle("إجراءات", c)
        actions.forEach { ActionRow(it, c) }
        if (manage.isNotEmpty()) {
            SectionTitle("إدارة المنشور", c)
            manage.forEach { ActionRow(it, c) }
        }
        SectionTitle("الأمان والمتابعة", c)
        safety.forEach { ActionRow(it, c) }
        if (reporting) {
            Spacer(Modifier.height(8.dp))
            Text("اكتب سبب الإبلاغ", color = c.muted, fontSize = 12.sp)
            BasicTextField(
                value = reason,
                onValueChange = { reason = it },
                singleLine = false,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.surface2)
                    .padding(12.dp)
                    .semantics { contentDescription = "سبب الإبلاغ" }
                    .testTag("report-reason"),
                decorationBox = { inner -> Box { if (reason.isEmpty()) Text("مثال: إساءة أو سبام", color = c.muted, fontSize = 13.sp); inner() } },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "ابعت الإبلاغ",
                color = c.goldText,
                fontFamily = Cairo,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.goldSoft)
                    .clickable { if (reason.isNotBlank()) onReport(reason.trim()) }
                    .padding(horizontal = 14.dp, vertical = 9.dp)
                    .semantics { contentDescription = "ابعت الإبلاغ" }
                    .testTag("report-send"),
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String, c: WanasColors) {
    Text(
        title,
        color = c.muted,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
    )
}

@Composable
private fun ActionRow(item: PostActionItem, c: WanasColors) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { item.onClick() }
            .padding(horizontal = 10.dp, vertical = 11.dp)
            .semantics { contentDescription = "إجراء " + item.label }
            .testTag("post-action-" + item.key),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IonIcon(
            name = item.icon,
            tint = if (item.danger) c.red else c.goldText,
            size = 20.dp,
            contentDescription = null,
        )
        Text(
            item.label,
            color = if (item.danger) c.red else c.text,
            fontSize = 15.sp,
        )
    }
}
