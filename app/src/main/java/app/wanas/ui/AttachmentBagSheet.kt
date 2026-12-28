package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.wanas.data.AttachmentBag
import app.wanas.data.BagContact
import app.wanas.data.BagKind
import app.wanas.data.BagLocation
import app.wanas.data.BagPayload
import app.wanas.data.ContactsResult
import app.wanas.data.PickedMedia
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * «الحقيبة» — نسخة Compose من `rn/components/attachment-bag.tsx`.
 *
 * نفس الترتيب والسلوك: شبكة ٩ أنواع ← معاينة حسب النوع ← تعليق ← «1 · تفتح لمرة واحدة» بمدد
 * (١٠/١٥/٣٠/٦٠) ← «ابعت». الأنواع اللي محتاجة جهاز (معرض/كاميرا/ملفات/موقع/جهات اتصال/ترجمة)
 * بتتحقن من برّه عبر [pickMedia] و[locate] و[contacts] و[translate]، فالاختبار بيقيس الشيت
 * كامل من غير أي صلاحيات.
 *
 * مفيش Dialog هنا بقصد: الشيت بيفتح جوّه نافذة الشاشة نفسها، عشان يبان في شجرة السيمانتيكس
 * في التيستات (نافذة Dialog اللي بتتكوّن بعد التركيب مش بتظهر هناك).
 */
@Composable
fun AttachmentBagSheet(
    visible: Boolean,
    onClose: () -> Unit,
    onSend: suspend (BagPayload) -> Unit,
    modifier: Modifier = Modifier,
    sending: Boolean = false,
    initialKind: BagKind? = null,
    /** ملف جاهز يتفتح عليه الشيت (بيستخدمه الاختبار بدل ما يشغّل منتقي النظام). */
    initialPicked: PickedMedia? = null,
    pickMedia: suspend (BagKind) -> PickedMedia? = { null },
    locate: suspend () -> BagLocation? = { null },
    contacts: suspend () -> ContactsResult = { ContactsResult(false, emptyList()) },
    translate: suspend (String) -> String? = { null },
) {
    if (!visible) return
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()

    var kind by remember { mutableStateOf<BagKind?>(if (initialPicked != null) initialKind else null) }
    var picked by remember { mutableStateOf<PickedMedia?>(initialPicked) }
    var caption by remember { mutableStateOf("") }
    var onceView by remember { mutableStateOf(false) }
    var onceSeconds by remember { mutableStateOf(AttachmentBag.DEFAULT_ONCE_SECONDS) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var location by remember { mutableStateOf<BagLocation?>(null) }
    var contact by remember { mutableStateOf<BagContact?>(null) }
    var contactList by remember { mutableStateOf<List<BagContact>?>(null) }
    var contactQ by remember { mutableStateOf("") }
    var scheduledAt by remember { mutableStateOf<String?>(null) }
    var disappearAfter by remember { mutableStateOf(AttachmentBag.DEFAULT_DISAPPEAR) }
    var translation by remember { mutableStateOf("") }
    var translating by remember { mutableStateOf(false) }

    fun reset() {
        kind = null
        picked = null
        caption = ""
        onceView = false
        error = null
        location = null
        contact = null
        contactList = null
        contactQ = ""
        scheduledAt = null
        disappearAfter = AttachmentBag.DEFAULT_DISAPPEAR
        translation = ""
        translating = false
    }

    // الضغطة بتسجّل الطلب بس، والشغل اللي بيستنى (منتقي/موقع/جهات اتصال) بيتنفّذ في LaunchedEffect
    // عشان يبقى قابل للقياس في التيست وبيتنفّذ مع كل فريم.
    var sendRequest by remember { mutableStateOf<BagPayload?>(null) }
    var sendSeq by remember { mutableStateOf(0) }
    var request by remember { mutableStateOf<Pair<BagKind, Int>?>(null) }
    var requestSeq by remember { mutableStateOf(0) }

    fun choose(k: BagKind) {
        error = null
        kind = k
        requestSeq += 1
        request = k to requestSeq
    }

    LaunchedEffect(request) {
        val req = request ?: return@LaunchedEffect
        val k = req.first
        run {
            try {
                busy = true
                when (k) {
                    BagKind.image, BagKind.camera, BagKind.video, BagKind.file, BagKind.audio -> {
                        val m = pickMedia(k)
                        if (m != null) {
                            if (k == BagKind.audio && !m.mime.startsWith("audio")) {
                                error = AttachmentBag.ERR_AUDIO_ONLY
                                kind = null
                            } else {
                                val problem = AttachmentBag.validateMedia(m)
                                if (problem != null) {
                                    error = problem
                                    kind = null
                                } else {
                                    picked = m
                                }
                            }
                        } else {
                            kind = null
                        }
                    }
                    BagKind.scheduled -> scheduledAt = isoNowPlusMinutes(AttachmentBag.DEFAULT_SCHEDULE_MINUTES)
                    BagKind.location -> {
                        val l = locate()
                        if (l == null) {
                            error = AttachmentBag.ERR_LOCATION_PERM
                            kind = null
                        } else {
                            location = l
                        }
                    }
                    BagKind.contact -> {
                        val res = contacts()
                        if (res.denied) {
                            // رفض الإذن ليه رسالته زي RN — مش «مفيش جهات اتصال»
                            error = AttachmentBag.ERR_CONTACTS_PERM
                            kind = null
                        } else if (res.list.isEmpty()) {
                            error = AttachmentBag.ERR_NO_CONTACTS
                            kind = null
                        } else {
                            contactList = res.list
                        }
                    }
                    else -> Unit
                }
            } catch (t: Throwable) {
                error = t.message ?: AttachmentBag.ERR_GENERIC
                kind = null
            } finally {
                busy = false
            }
        }
    }

    LaunchedEffect(visible, initialKind, initialPicked) {
        if (visible && initialKind != null && initialPicked == null) choose(initialKind)
    }

    val canSubmit = AttachmentBag.canSubmit(
        kind = kind,
        hasMedia = picked != null,
        hasLocation = location != null,
        hasContact = contact != null,
        caption = caption,
        hasTranslation = translation.isNotBlank(),
        hasScheduledAt = scheduledAt != null,
    )

    fun submit() {
        val k = kind ?: return
        if (!canSubmit || sending) return
        if (k == BagKind.scheduled && (caption.isBlank() || scheduledAt == null)) {
            error = AttachmentBag.ERR_SCHEDULED
            return
        }
        if (k == BagKind.temporary && caption.isBlank()) {
            error = AttachmentBag.ERR_TEMPORARY
            return
        }
        if (k == BagKind.translate && translation.isBlank()) {
            error = AttachmentBag.ERR_TRANSLATE
            return
        }
        val payload = when (k) {
            BagKind.scheduled -> BagPayload(kind = k, body = caption.trim(), scheduledAt = scheduledAt)
            BagKind.temporary -> BagPayload(kind = k, body = caption.trim(), disappearAfter = disappearAfter)
            BagKind.translate -> BagPayload(kind = k, body = translation, translateBeforeSend = true)
            else -> BagPayload(
                kind = k,
                body = caption,
                media = picked,
                location = location,
                contact = contact,
                onceView = onceView,
                onceSeconds = onceSeconds,
            )
        }
        sendRequest = payload
        sendSeq += 1
    }

    LaunchedEffect(sendRequest, sendSeq) {
        val payload = sendRequest ?: return@LaunchedEffect
        try {
            onSend(payload)
            sendRequest = null
            reset()
            onClose()
        } catch (t: Throwable) {
            error = t.message ?: AttachmentBag.ERR_GENERIC
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xBF000000))
            .clickable { reset(); onClose() }
            .testTag("bag-backdrop"),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(c.surface)
                .border(1.dp, Color(0x33F2C85B), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .padding(22.dp)
                .testTag("bag")
                .semantics { contentDescription = AttachmentBag.TITLE },
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 14.dp)
                    .size(width = 44.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(c.border),
            )
            if (kind == null) {
                Text(AttachmentBag.TITLE, style = MaterialTheme.typography.titleMedium, color = c.text)
                Text(
                    AttachmentBag.HINT,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                )
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    AttachmentBag.OPTIONS.chunked(3).forEach { row ->
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            row.forEach { o ->
                                val a = AttachmentBag.accent(o.kind)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(c.surface2)
                                        .border(1.dp, Color(a.color).copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                                        .clickable(enabled = !busy) { choose(o.kind) }
                                        .padding(vertical = 16.dp)
                                        .testTag("bag-option-" + o.kind.key),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        Modifier
                                            .size(54.dp)
                                            .clip(CircleShape)
                                            .background(Color(a.color).copy(alpha = 0.13f))
                                            .border(2.dp, Color(a.color), CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(o.emoji, style = MaterialTheme.typography.titleMedium)
                                    }
                                    Text(o.label, style = MaterialTheme.typography.bodySmall, color = c.text)
                                }
                            }
                            repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                        }
                    }
                }
                if (busy) {
                    CircularProgressIndicator(color = c.goldText, modifier = Modifier.size(22.dp))
                }
                // الخطأ بيظهر في الشبكة كمان — زي RN — لأن الرفض بيرجّع المستخدم للشبكة
                error?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.red,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp).testTag("bag-error"),
                    )
                }
            } else {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(AttachmentBag.PREVIEW_TITLE, style = MaterialTheme.typography.titleMedium, color = c.text)
                        Box(Modifier.weight(1f))
                        Text(
                            AttachmentBag.CHANGE,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.goldText,
                            modifier = Modifier
                                .clickable { picked = null; kind = null }
                                .testTag("bag-change"),
                        )
                    }
                    Box(Modifier.padding(top = 12.dp)) {
                        PreviewCard(
                            kind = kind!!,
                            picked = picked,
                            location = location,
                            contact = contact,
                            contactList = contactList,
                            contactQ = contactQ,
                            onContactQuery = { contactQ = it },
                            onContactPick = { contact = it },
                            onContactChange = { contact = null },
                        )
                    }
                    if (kind == BagKind.scheduled) {
                        Text(
                            AttachmentBag.SCHEDULED_HINT,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                        Row(
                            Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AttachmentBag.SCHEDULED_MINUTES.forEach { m ->
                                Text(
                                    AttachmentBag.scheduledLabel(m),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.text,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(if (scheduledAt != null) c.surface2 else c.surface2)
                                        .clickable { scheduledAt = isoNowPlusMinutes(m) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("bag-sched-$m"),
                                )
                            }
                        }
                    }
                    if (kind == BagKind.temporary) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AttachmentBag.TEMPORARY.forEach { t ->
                                Text(
                                    t.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (disappearAfter == t.value) c.background else c.goldText,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (disappearAfter == t.value) c.gold else Color.Transparent)
                                        .border(1.dp, c.goldText, RoundedCornerShape(14.dp))
                                        .clickable { disappearAfter = t.value }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("bag-temp-" + t.value.replace(":", "")),
                                )
                            }
                        }
                    }
                    if (kind == BagKind.translate) {
                        Text(
                            if (translating) "بنترجم…" else "ترجم قبل الإرسال",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.goldText,
                            modifier = Modifier
                                .padding(top = 10.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, c.goldText, RoundedCornerShape(14.dp))
                                .clickable(enabled = !translating && caption.isNotBlank()) {
                                    scope.launch {
                                        translating = true
                                        error = null
                                        try {
                                            val r = translate(caption.trim())
                                            if (r == null) error = AttachmentBag.ERR_TRANSLATE_NOW else translation = r
                                        } catch (t: Throwable) {
                                            error = t.message ?: AttachmentBag.ERR_TRANSLATE_NOW
                                        } finally {
                                            translating = false
                                        }
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("bag-translate"),
                        )
                        if (translation.isNotBlank()) {
                            Text(
                                "المعاينة: $translation",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
                                modifier = Modifier.padding(top = 6.dp).testTag("bag-translation"),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        placeholder = { Text(captionPlaceholder(kind!!), style = MaterialTheme.typography.bodySmall) },
                        textStyle = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .testTag("bag-caption")
                            .semantics { contentDescription = "تعليق المرفق" },
                    )
                    if (kind != BagKind.scheduled && kind != BagKind.temporary && kind != BagKind.translate) {
                        Text(
                            AttachmentBag.ONCE_LABEL,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (onceView) c.background else c.goldText,
                            modifier = Modifier
                                .padding(top = 12.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (onceView) c.gold else Color.Transparent)
                                .border(1.dp, c.goldText, RoundedCornerShape(14.dp))
                                .clickable { onceView = !onceView }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("bag-once"),
                        )
                        if (onceView) {
                            Row(
                                Modifier.fillMaxWidth().padding(top = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(AttachmentBag.ONCE_SECONDS_LABEL, style = MaterialTheme.typography.bodySmall, color = c.goldText)
                                AttachmentBag.ONCE_SECONDS.forEach { n ->
                                    Text(
                                        AttachmentBag.onceLabel(n),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (onceSeconds == n) c.background else c.goldText,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (onceSeconds == n) c.gold else Color.Transparent)
                                            .border(1.dp, c.goldText, RoundedCornerShape(14.dp))
                                            .clickable { onceSeconds = n }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                            .testTag("bag-once-$n"),
                                    )
                                }
                            }
                        }
                    }
                    error?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = c.red,
                            textAlign = TextAlign.Right,
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp).testTag("bag-error"),
                        )
                    }
                    Text(
                        AttachmentBag.SEND,
                        style = MaterialTheme.typography.titleMedium,
                        color = c.background,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(c.gold.copy(alpha = if (!canSubmit || sending) 0.5f else 1f))
                            .clickable(enabled = canSubmit && !sending) { submit() }
                            .padding(vertical = 14.dp)
                            .testTag("bag-send"),
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewCard(
    kind: BagKind,
    picked: PickedMedia?,
    location: BagLocation?,
    contact: BagContact?,
    contactList: List<BagContact>?,
    contactQ: String,
    onContactQuery: (String) -> Unit,
    onContactPick: (BagContact) -> Unit,
    onContactChange: () -> Unit,
) {
    val c = LocalWanasColors.current
    val card = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(c.surface2)
        .padding(16.dp)
    when {
        kind == BagKind.contact && contact == null && contactList != null -> {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = contactQ,
                    onValueChange = onContactQuery,
                    placeholder = { Text(AttachmentBag.CONTACT_SEARCH, style = MaterialTheme.typography.bodySmall) },
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth().testTag("bag-contact-q"),
                )
                val shown = contactList
                    .filter { contactQ.isBlank() || (it.name + " " + (it.phone ?: "")).lowercase().contains(contactQ.trim().lowercase()) }
                    .take(200)
                Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
                    shown.forEachIndexed { i, ct ->
                        Text(
                            ct.name + (ct.phone?.let { " · $it" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.text,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onContactPick(ct) }
                                .padding(vertical = 10.dp)
                                .testTag("bag-contact-$i"),
                        )
                    }
                }
            }
        }
        kind == BagKind.contact && contact != null -> {
            Row(card, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("👤", style = MaterialTheme.typography.titleMedium)
                Text(
                    contact.name + (contact.phone?.let { " · $it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.text,
                    modifier = Modifier.weight(1f).testTag("bag-contact-picked"),
                )
                Text(
                    "غيّر",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.goldText,
                    modifier = Modifier.clickable { onContactChange() },
                )
            }
        }
        location != null -> {
            Row(card, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("📍", style = MaterialTheme.typography.titleMedium)
                Text(
                    String.format(Locale.US, "%.4f, %.4f", location.latitude, location.longitude),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.text,
                    modifier = Modifier.testTag("bag-location"),
                )
            }
        }
        picked != null -> {
            Row(card, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    when {
                        picked.mime.startsWith("video") -> "🎬"
                        picked.mime.startsWith("audio") -> "🎙"
                        else -> "📄"
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    picked.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.text,
                    modifier = Modifier.weight(1f).testTag("bag-file-name"),
                )
            }
        }
    }
}

private fun captionPlaceholder(kind: BagKind): String = when (kind) {
    BagKind.scheduled -> "اكتب الرسالة اللي هتتبعت بعدين…"
    BagKind.temporary -> "محتوى الرسالة المؤقتة…"
    BagKind.translate -> "اكتب الرسالة الأصلية…"
    else -> "أضف تعليق…"
}

private fun isoNowPlusMinutes(minutes: Int): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
    fmt.timeZone = java.util.TimeZone.getTimeZone("UTC")
    return fmt.format(Date(System.currentTimeMillis() + minutes * 60_000L))
}
