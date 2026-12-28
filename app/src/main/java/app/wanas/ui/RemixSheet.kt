package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * شيت الريميكس — نسخة Kotlin من `rn/components/remix-sheet.tsx`.
 *
 * ٤ خطوات زي RN: طلب الموافقة · اختيار الشكل (فوق وتحت / تضمين) · تصويرك بنفس الجودة · النشر بكريدت.
 * الحالة جاية من السيرفر (`remix_status`): self/none/pending/approved/declined/disabled/blocked/missing/anon
 * وكل حالة ليها تلميحها بالحرف زي RN (`STATUS_HINT`).
 */
object RemixHints {
    /** نفس `STATUS_HINT` في RN بالحرف. */
    val STATUS_HINT = mapOf(
        "self" to "ده فيديوك",
        "none" to "صاحب الفيديو لازم يوافق (أو موافقة تلقائية لو مفعّلها)",
        "pending" to "طلبك مستني موافقة صاحب الفيديو",
        "approved" to "اتوافق عليه، تقدر تكمّل",
        "declined" to "صاحب الفيديو رفض الطلب",
        "disabled" to "صاحب الفيديو قافل الريميكس",
        "blocked" to "مش متاح بينكم",
        "missing" to "الفيديو مش موجود",
        "anon" to "سجّل دخولك الأول",
    )

    /** نفس `SHAPES` في RN. */
    val SHAPES = listOf(
        Triple("stack", "فوق وتحت", "الأصل فوق وتصويرك تحت"),
        Triple("embed", "تضمين", "كليبك جنب الأصل مع كريدت"),
    )

    fun hint(status: String): String = STATUS_HINT[status] ?: STATUS_HINT.getValue("none")

    /** «مفيش أمل» — نفس شرط `stuck` في RN. */
    fun stuck(status: String): Boolean =
        status in setOf("declined", "disabled", "blocked", "missing", "anon", "self")

    /** نص الزر الكبير — نفس منطق RN بالحرف. */
    fun ctaLabel(status: String): String = when {
        status == "approved" -> "كمّل: اختار الشكل"
        status == "pending" -> "مستني الموافقة"
        stuck(status) -> "مش متاح"
        else -> "ابعت طلب الموافقة"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemixSheet(
    visible: Boolean,
    title: String?,
    authorName: String?,
    status: String,
    shape: String,
    busy: Boolean = false,
    onShape: (String) -> Unit,
    onCta: () -> Unit,
    onClose: () -> Unit,
) {
    if (!visible) return
    val c = LocalWanasColors.current
    val blocked = RemixHints.stuck(status) || status == "pending"

    ModalBottomSheet(onDismissRequest = onClose, containerColor = c.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .semantics { contentDescription = "شيت الريميكس" }
                .testTag("remix-sheet"),
        ) {
            Text("ريميكس", style = MaterialTheme.typography.titleMedium, color = c.text)
            Spacer(Modifier.height(10.dp))

            // الفيديو الأصلي
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface2, RoundedCornerShape(18.dp))
                    .padding(10.dp)
                    .testTag("remix-original"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(44.dp).background(c.goldSoft, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("▶", color = c.goldText, fontSize = 16.sp)
                }
                Spacer(Modifier.size(10.dp))
                Column {
                    Text(
                        text = if (title.isNullOrBlank()) "الفيديو الأصلي" else title,
                        style = MaterialTheme.typography.labelLarge,
                        color = c.text,
                        maxLines = 1,
                    )
                    Text(
                        text = "الأصل: " + (authorName?.takeIf { it.isNotBlank() } ?: "ونس"),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))

            StepRow(1, "طلب الموافقة", RemixHints.hint(status), c, "remix-step-1")
            StepRow(2, "اختار الشكل", null, c, "remix-step-2") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for ((key, label, sub) in RemixHints.SHAPES) {
                        val on = shape == key
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (on) c.goldSoft else c.surface2, RoundedCornerShape(18.dp))
                                .clickable { onShape(key) }
                                .padding(10.dp)
                                .testTag("remix-shape-$key")
                                .semantics { contentDescription = label },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(label, style = MaterialTheme.typography.labelLarge, color = c.text)
                            Text(
                                sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
            StepRow(3, "صوّر أو اختار فيديوك", "بنفس الجودة الأصلية بدون ضغط", c, "remix-step-3")
            StepRow(4, "انشر الريميكس", "بيظهر باسمك مع كريدت لصاحب الأصل", c, "remix-step-4")

            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .background(if (blocked) c.surface2 else c.gold, RoundedCornerShape(25.dp))
                    .clickable(enabled = !blocked && !busy) { onCta() }
                    .testTag("remix-cta")
                    .semantics { contentDescription = RemixHints.ctaLabel(status) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = RemixHints.ctaLabel(status),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (blocked) c.muted else androidx.compose.ui.graphics.Color(0xFF000000),
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun StepRow(
    n: Int,
    title: String,
    sub: String?,
    c: WanasColors,
    tag: String,
    content: @Composable (() -> Unit)? = null,
) {
    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).testTag(tag)) {
        Box(
            modifier = Modifier.size(30.dp).background(c.surface2, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text("$n", style = MaterialTheme.typography.labelMedium, color = c.muted)
        }
        Spacer(Modifier.size(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = c.text)
            if (sub != null) {
                Text(sub, style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
            content?.invoke()
        }
    }
}
