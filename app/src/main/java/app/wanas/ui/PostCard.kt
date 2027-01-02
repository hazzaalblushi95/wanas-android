package app.wanas.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import app.wanas.data.QuickVoiceComment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import app.wanas.data.SupabaseClient
import app.wanas.ui.icons.IonIcon
import app.wanas.data.FeedPost

/** الـ٩ تفاعلات بترتيبها في constants/wanas.ts */
// نفس ترتيب rn/constants/wanas.ts بالحرف — الترتيب بيبان للمستخدم في شريط التفاعلات
private val REACTIONS = listOf(
    "ونسّتني", "ورود", "أثر فيّ", "مبهر", "أحببته", "أدعمه", "أبكاني", "سخسخني", "لا أوافقك الرأي",
)

/** إيموجي كل نوع تفاعل — نفس اللي في constants/wanas.ts */
internal fun reactionEmoji(type: String): String = when (type) {
    "ونسّتني" -> "\uD83E\uDEF6"
    "ورود" -> "\uD83D\uDC90"
    "أثر فيّ" -> "\uD83E\uDD79"
    "مبهر" -> "\uD83E\uDD29"
    "أحببته" -> "\u2764\uFE0F"
    "أدعمه" -> "\uD83E\uDEC2"
    "أبكاني" -> "\uD83D\uDE2D"
    "سخسخني" -> "\uD83E\uDD23"
    "لا أوافقك الرأي" -> "\uD83D\uDC4E"
    else -> "•"
}

/** اسم نوع المرفق بالعربي — الأسماء التقنية اللي مالهاش مقابل تفضل لاتيني. */
private fun mediaLabel(type: String?): String = when (type?.lowercase()) {
    "image" -> "مرفق صورة"
    "video" -> "مرفق فيديو"
    "audio" -> "مرفق صوتي"
    "file", "document", null, "" -> "مرفق ملف"
    "pdf" -> "مرفق PDF"
    else -> "مرفق"
}

/** بطاقة المنشور — بتتعامل مع الأربعة: نص · صورة · فيديو · منشور من غير أي محتوى. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PostCard(
    post: FeedPost,
    modifier: Modifier = Modifier,
    counts: Map<String, Int> = emptyMap(),
    mine: String? = null,
    onToggleReaction: (String?) -> Unit = {},
    onShowReactors: () -> Unit = {},
    onShare: () -> Unit = {},
    /** إرسال هدية ونس (١/٥/١٠/٢٥/٥٠/١٠٠ نقطة) — الرصيد بيتحقق على السيرفر. */
    onSendGift: (Int) -> Unit = {},
    /** عميل السيرفر — لازم لقائمة ⋯ (حذف/إبلاغ/إلغاء متابعة). لو null القايمة بتشتغل بالنسخ والمشاركة بس. */
    client: SupabaseClient? = null,
    /** بعد حذف المنشور — الشاشة الأب تعيد تحميل الفيد. */
    onDeleted: () -> Unit = {},
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var pickerOpen by remember { mutableStateOf(false) }
    /** انفجار التفاعل (بند ٨٨): النوع وإحداثياته بالبكسل جوّه الكارت — زي RN. */
    var burst by remember { mutableStateOf<Triple<String, Float, Float>?>(null) }
    /** بند ٨٢ — تعليق صوتي سريع من ضغطة طويلة على أيقونة التعليق. */
    var quickVoiceOpen by remember { mutableStateOf(false) }
    var quickVoiceRecording by remember { mutableStateOf(false) }
    var quickVoiceSeconds by remember { mutableStateOf(0) }
    var quickVoiceSending by remember { mutableStateOf(false) }
    val quickVoiceRecorder = remember { VoiceRecorder(ctx) }
    val askMicQuick = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        android.util.Log.i("WanasVoice", "quick_voice mic granted=" + granted)
        if (granted && quickVoiceRecorder.start()) {
            quickVoiceSeconds = 0
            quickVoiceRecording = true
        }
    }
    fun quickVoiceCancel() {
        quickVoiceRecorder.cancel()
        quickVoiceRecording = false
        quickVoiceSeconds = 0
        quickVoiceOpen = false
    }
    fun quickVoiceSend() {
        if (!quickVoiceRecording) return
        quickVoiceRecording = false
        val f = quickVoiceRecorder.stop()
        if (f == null || !QuickVoiceComment.canSend(quickVoiceSeconds)) {
            android.util.Log.i("WanasVoice", "quick_voice nothing sent seconds=" + quickVoiceSeconds)
            quickVoiceCancel()
            return
        }
        quickVoiceSending = true
        val target = client
        scope.launch {
            val ok = withContext(Dispatchers.IO) { target?.addVoiceComment(post.id, f) ?: false }
            android.util.Log.i("WanasVoice", "quick_voice sent=" + ok + " secs=" + quickVoiceSeconds)
            quickVoiceSending = false
            quickVoiceSeconds = 0
            quickVoiceOpen = false
        }
    }
    LaunchedEffect(quickVoiceRecording) {
        while (quickVoiceRecording) {
            delay(250)
            quickVoiceSeconds += 1
            if (QuickVoiceComment.shouldAutoStop(quickVoiceSeconds)) {
                quickVoiceSend()
                break
            }
        }
    }
    var cardOrigin by remember { mutableStateOf(Offset.Zero) }
    var capsuleOrigin by remember { mutableStateOf(Offset.Zero) }
    var capsuleW by remember { mutableStateOf(0f) }
    /** تقليل الحركة: من النظام، أو من اللي الشاشة الأب حاقناه (الاختبار). */
    val reduce = LocalReduceMotion.current ?: reduceMotion(ctx)
    var downloadOpen by remember { mutableStateOf(false) }
    var giftOpen by remember { mutableStateOf(false) }
    /** بند ٧٤: قائمة ⋯ للمنشور. */
    var actionsOpen by remember { mutableStateOf(false) }
    val c = LocalWanasColors.current
    if (downloadOpen) DownloadSheet(post = post, onClose = { downloadOpen = false })
    val clipboard = remember {
        ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
    }
    fun copyToClipboard(label: String, value: String) {
        clipboard?.setPrimaryClip(android.content.ClipData.newPlainText(label, value))
        android.util.Log.i("WanasPostActions", "copied=" + label)
    }
    PostActionsSheet(
        visible = actionsOpen,
        isMine = post.authorId.isNotBlank() && post.authorId == client?.myUserId(),
        postId = post.id,
        onClose = { actionsOpen = false },
        onCopyLink = { copyToClipboard("رابط المنشور", app.wanas.data.Links.webLink("/post/" + post.id)) },
        onCopyText = { copyToClipboard("نص المنشور", post.body) },
        onShare = { actionsOpen = false; onShare() },
        onRemix = { actionsOpen = false; ComposerRequest.openRemix(post.id, post.authorUsername) },
        onDownload = { actionsOpen = false; downloadOpen = true },
        onUnfollow = {
            actionsOpen = false
            val uid = post.authorId
            if (uid.isNotBlank()) scope.launch { withContext(kotlinx.coroutines.Dispatchers.IO) { client?.setFollow(uid, false) } }
        },
        onReport = { reason ->
            actionsOpen = false
            scope.launch {
                val err = withContext(kotlinx.coroutines.Dispatchers.IO) {
                    client?.reportContent(reason, kind = "post", postId = post.id, reportedUserId = post.authorId.ifBlank { null })
                }
                android.util.Log.i("WanasPostActions", "report err=" + (err ?: "none"))
            }
        },
        onDelete = {
            actionsOpen = false
            scope.launch {
                val ok = withContext(kotlinx.coroutines.Dispatchers.IO) { client?.deletePostRow(post.id) ?: false }
                android.util.Log.i("WanasPostActions", "delete ok=" + ok)
                if (ok) onDeleted()
            }
        },
    )
    Box(modifier.onGloballyPositioned { cardOrigin = it.boundsInRoot().topLeft }) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(c.surface)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(c.goldSoft),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = post.authorName.trim().take(1),
                    style = MaterialTheme.typography.labelMedium,
                    color = c.goldText,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = post.authorName,
                        style = MaterialTheme.typography.labelLarge,
                        color = c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (post.verified) {
                        Spacer(Modifier.width(4.dp))
                        VerifiedBadge(tone = post.tone, size = 15.dp, modifier = Modifier.semantics { contentDescription = "موثّق" })
                    }
                }
                post.authorUsername?.let {
                    LtrText(
                        text = "@" + it,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                }
            }
            // بند ٧٤: زر ⋯ بيفتح قائمة إجراءات المنشور
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { actionsOpen = true }
                    .semantics { contentDescription = "خيارات المنشور" }
                    .testTag("post-actions-open"),
                contentAlignment = Alignment.Center,
            ) {
                IonIcon(name = "ellipsis-horizontal", tint = c.muted, size = 20.dp, contentDescription = null)
            }
        }

        // بند ٤٦: محتوى اتخبّى بالإشراف -> إشعار «اتخبّى لحد المراجعة» مكان النص
        if (isHiddenBody(post.body)) {
            Spacer(Modifier.height(10.dp))
            HiddenNotice(onOpenRules = { Nav.to("/community-rules") })
        } else if (post.body.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            // بند ٥٤ + ٩٧: نص المنشور بروابط بتتفتح، وأول ٥ سطور + «عرض المزيد» زي RN
            SeeMoreText(
                text = post.body,
                style = MaterialTheme.typography.bodyLarge,
                color = c.text,
            )
        }

        // الموسيقى المختارة — نفس مكان MusicChip في RN (تحت النص)
        post.music?.let {
            Spacer(Modifier.height(8.dp))
            MusicChip(it)
        }

        // بند ٧٢: استطلاع الرأي تحت المنشور (بيظهر بس لو المنشور فيه استطلاع)
        app.wanas.ui.PollBoxHost(postId = post.id, client = client)

        when {
            post.media.size > 1 -> {
                Spacer(Modifier.height(10.dp))
                MediaCarousel(post)
            }
            post.mediaType == "image" && post.mediaUrl != null -> {
                Spacer(Modifier.height(10.dp))
                AsyncImage(
                    model = post.mediaUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surface2)
                        .testTag("post-media-image"),
                )
            }
            post.mediaType == "video" -> {
                Spacer(Modifier.height(10.dp))
                VideoPost(
                    url = post.mediaUrl,
                    modifier = Modifier.fillMaxWidth().testTag("post-media-video"),
                    renditions = post.renditionUrls,
                )
            }
            post.mediaType != null -> {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surface2)
                        .padding(12.dp)
                        .testTag("post-media-file"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IonIcon("image-outline", tint = c.muted, size = 18.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = mediaLabel(post.mediaType),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                }
            }
            post.body.isBlank() -> {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surface2)
                        .padding(14.dp),
                ) {
                    Text(
                        "منشور من غير نص أو ميديا",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                }
            }
        }

        // المشاركة: البوست الأصلي متضمّن جوه البوست الجديد
        post.shared?.let { shared ->
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.surface2)
                    .padding(12.dp)
                    .semantics { contentDescription = "البوست الأصلي" },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = shared.authorName,
                        style = MaterialTheme.typography.labelLarge,
                        color = c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    shared.authorUsername?.let {
                        Spacer(Modifier.width(6.dp))
                        LtrText(text = "@" + it, style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                }
                if (shared.body.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = shared.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (shared.mediaType == "image" && shared.mediaUrl != null) {
                    Spacer(Modifier.height(8.dp))
                    AsyncImage(
                        model = shared.mediaUrl,
                        contentDescription = "صورة البوست الأصلي",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.surface),
                    )
                }
            }
        }

        if (giftOpen) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { giftOpen = false },
                title = { Text("ابعت هدية ونس", color = c.text) },
                text = {
                    Column {
                        Text(
                            "الهدية بتتخصم من نقاطك وتتحسب للمنشئ. الرصيد بيتحقق على السيرفر.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            app.wanas.data.GIFT_AMOUNTS.take(3).forEach { amount ->
                                Text(
                                    arDigits(amount.toString()),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = c.text,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(c.surface2)
                                        .clickable { giftOpen = false; onSendGift(amount) }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                        .semantics { contentDescription = "هدية " + amount },
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            app.wanas.data.GIFT_AMOUNTS.drop(3).forEach { amount ->
                                Text(
                                    arDigits(amount.toString()),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = c.text,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(c.surface2)
                                        .clickable { giftOpen = false; onSendGift(amount) }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                        .semantics { contentDescription = "هدية " + amount },
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Text(
                        "إلغاء",
                        color = c.muted,
                        modifier = Modifier.clickable { giftOpen = false }.padding(8.dp),
                    )
                },
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                    .clickable { giftOpen = true }
                    .semantics { contentDescription = "هدية ونس" }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("\uD83C\uDF81", fontSize = 13.sp, color = c.muted)
                Spacer(Modifier.width(4.dp))
                Text("هدية", style = MaterialTheme.typography.bodySmall, color = c.muted, fontSize = 11.sp)
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                    .clickable {
                        app.wanas.sound.UiSounds.play(ctx, app.wanas.sound.UiSounds.Name.Share)
                        onShare()
                    }
                    .semantics { contentDescription = "مشاركة" }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("\u21AA", fontSize = 14.sp, color = c.muted)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = Lang.t("post.share"),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    fontSize = 11.sp,
                )
            }
            // رابط المنشور (بند ٢٨٨): شيت المشاركة بنص ونس الحقيقي
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                    .clickable {
                        shareWanasLink(
                            ctx,
                            app.wanas.data.Links.postPath(post.id),
                            post.body,
                            post.authorUsername,
                        )
                    }
                    .semantics { contentDescription = "مشاركة رابط المنشور" }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("\uD83D\uDD17", fontSize = 12.sp, color = c.muted)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "رابط",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    fontSize = 11.sp,
                )
            }
            if (post.mediaType == "image" || post.mediaType == "video") {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                        .clickable { downloadOpen = true }
                        .semantics { contentDescription = if (post.mediaType == "video") "تنزيل فيديو" else "تنزيل صورة" }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("\u2B07", fontSize = 14.sp, color = c.muted)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = Lang.t("post.download"),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                        fontSize = 11.sp,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                    .combinedClickable(
                        onClick = { onToggleReaction(if (mine == "أحببته") null else "أحببته") },
                        onLongClick = { pickerOpen = !pickerOpen },
                    )
                    .semantics { contentDescription = "زر التفاعل" }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (mine == "أحببته") "\u2764\uFE0F" else "\uD83E\uDD0D", fontSize = 14.sp)
                // زي RN بالظبط: العدّاد بيظهر بس لما يكون أكبر من صفر (post-card.tsx: total > 0)
                val likeCount = counts["أحببته"] ?: 0
                if (likeCount > 0) {
                    Spacer(Modifier.width(2.dp))
                    Text(
                        text = arDigits(likeCount.toString()),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (mine == "أحببته") c.goldText else c.muted,
                        fontSize = 12.sp,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                    // بند ٨٢: ضغطة طويلة على التعليق تفتح التعليق الصوتي السريع زي RN
                    .combinedClickable(onClick = {}, onLongClick = { quickVoiceOpen = true })
                    .semantics { contentDescription = "تعليقات" }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IonIcon("chatbubble-outline", tint = c.muted, size = 16.dp)
                // زي RN بالظبط: عدد التعليقات بيظهر بس لما يكون أكبر من صفر (post-card.tsx: comments_count > 0)
                if (post.comments > 0) {
                    Spacer(Modifier.width(2.dp))
                    Text(arDigits(post.comments.toString()), style = MaterialTheme.typography.bodySmall, color = c.muted, fontSize = 12.sp)
                }
            }
            // زي RN بالظبط (post-card.tsx): شرائح «مين تفاعل» بتظهر بس لما يكون فيه تفاعلات.
            // من غير الشرط ده كان فيه زر تفاعلات على بوست مفيهوش ولا تفاعل، ويفتح شيت فاضي.
            val chipEntries = counts.entries
                .filter { it.key != "أحببته" && it.value > 0 }
                .take(3)
            if (chipEntries.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                    .clickable { onShowReactors() }
                    .semantics { contentDescription = "مين تفاعل" }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
            chipEntries
                .forEach { entry ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(reactionEmoji(entry.key), fontSize = 12.sp)
                        Spacer(Modifier.width(2.dp))
                        Text(
                            arDigits(entry.value.toString()),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                            fontSize = 11.sp,
                        )
                    }
                }
            }
            }
        }
    }
        if (quickVoiceOpen) {
            QuickVoiceCommentSheet(
                recording = quickVoiceRecording,
                seconds = quickVoiceSeconds,
                sending = quickVoiceSending,
                onMic = { askMicQuick.launch(android.Manifest.permission.RECORD_AUDIO) },
                onSend = { quickVoiceSend() },
                onCancel = { quickVoiceCancel() },
            )
        }
        if (pickerOpen) {
            // الخلفية بتقفل الشريط، والكبسولة بتختار التفاعل اللي تحت الصباع
            Box(
                Modifier
                    .matchParentSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { pickerOpen = false },
            )
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 64.dp, start = 8.dp, end = 8.dp)
                    .onGloballyPositioned {
                        capsuleOrigin = it.boundsInRoot().topLeft
                        capsuleW = it.size.width.toFloat()
                    },
            ) {
                ReactionCapsule(
                    onSelect = { type ->
                        val idx = REACTION_PICKER_ORDER.indexOf(type)
                        app.wanas.data.Haptics.select(ctx)
                        onToggleReaction(if (mine == type) null else type)
                        // RN: تقليل الحركة أو نوع مش معروف = إغلاق على طول؛ غير كده انفجار ٨٠٠ms
                        if (reduce || idx < 0) {
                            pickerOpen = false
                        } else {
                            val pad = with(density) { PICKER_PAD_DP.dp.toPx() }
                            val itemW = (capsuleW - pad * 2f) / 9f
                            burst = Triple(
                                type,
                                capsuleOrigin.x - cardOrigin.x + pad + idx * itemW + itemW / 2f,
                                capsuleOrigin.y - cardOrigin.y + with(density) { (PICKER_HEIGHT_DP / 2f).dp.toPx() },
                            )
                            scope.launch {
                                delay(800)
                                burst = null
                                pickerOpen = false
                            }
                        }
                    },
                    current = mine,
                )
            }
        }
        burst?.let { b ->
            // طبقة الانفجار فوق الكارت كله (زي الـModal في RN) — من غير ما تاخد لمس
            Box(Modifier.matchParentSize()) {
                ReactionBurst(type = b.first, x = b.second, y = b.third, reducedMotion = reduce)
            }
        }
    }
}

/**
 * كاروسيل ميديا المنشور: كل عناصر `posts.media` بالترتيب، وعدّاد «٢/٣».
 * الفيديو بيتشغّل في صفحته، والصور بعرضها الأصلي من غير أي تصغير.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaCarousel(post: FeedPost) {
    val c = LocalWanasColors.current
    val items = post.media
    val pager = rememberPagerState(pageCount = { items.size })
    // بند ٧٧: كارت الحساب اللي بيفتح من شيب الوسم
    var tagPerson by remember { mutableStateOf<app.wanas.data.TaggedPerson?>(null) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface2)
            .semantics { contentDescription = "كاروسيل ميديا " + items.size },
    ) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            val item = items[page]
            val url = post.mediaUrls.getOrNull(page)
            if (item.type == "video") {
                VideoPost(url = url, modifier = Modifier.fillMaxSize(), renditions = post.renditionUrls)
            } else {
                AsyncImage(
                    model = url,
                    contentDescription = "ميديا " + (page + 1) + " من " + items.size,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        // بند ٧٧: شيب الوسم فوق الميديا — أول وسم + «+N» لما فيه ناس زيادة
        val tags = items.getOrNull(pager.currentPage)?.tags.orEmpty()
        if (app.wanas.data.PostTagsRules.chipVisible(tags)) {
            app.wanas.ui.TagChip(
                person = tags.first(),
                extra = tags.size - 1,
                onPress = { tagPerson = tags.first() },
            )
        }
        Text(
            arDigits((pager.currentPage + 1).toString() + "/" + items.size),
            style = MaterialTheme.typography.bodySmall,
            color = c.text,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .background(c.surface2, RoundedCornerShape(999.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
    app.wanas.ui.AccountCard(
        person = tagPerson,
        onClose = { tagPerson = null },
        onOpenProfile = { id -> tagPerson = null; Nav.to("/user/" + id) },
    )
}
