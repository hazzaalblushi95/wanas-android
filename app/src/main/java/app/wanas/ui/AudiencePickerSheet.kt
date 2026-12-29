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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import app.wanas.data.AudiencePerson
import app.wanas.data.AudiencePicker
import app.wanas.data.Expiry

/**
 * «مين يشوف» — نسخة Compose من `rn/components/audience-picker.tsx`.
 *
 * قايمة الأصدقاء بعلامة اختيار، وشرائح «يختفي المنشور تلقائيًا؟» لما onExpiry موجود، وزرار
 * «تمام (N)». القايمة بتتحقن من برّه (loadPeople) فالاختبار بيقيس الشيت من غير شبكة.
 *
 * فرق واحد معروف: علامة الاختيار مرسومة بمربّع Compose مش أيقونة Ionicons، لحد ما بند الأيقونات
 * (صف ٥٩٥) يتقفل.
 */
@Composable
fun AudiencePickerSheet(
    visible: Boolean,
    onClose: () -> Unit,
    selected: List<String>,
    onChange: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    title: String = AudiencePicker.TITLE_DEFAULT,
    accent: Long? = null,
    expiry: Expiry = Expiry.none,
    onExpiry: ((Expiry) -> Unit)? = null,
    loadPeople: suspend () -> List<AudiencePerson> = { emptyList() },
    /** قايمة جاهزة تتفتح عليها الشيت (بيستخدمها الاختبار بدل الشبكة). */
    initialPeople: List<AudiencePerson>? = null,
) {
    if (!visible) return
    val c = LocalWanasColors.current
    val accentColor = accent?.let { Color(it) }
    var people by remember { mutableStateOf<List<AudiencePerson>?>(initialPeople) }

    LaunchedEffect(visible) {
        if (visible) {
            if (people == null) people = loadPeople()
        } else {
            people = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x8C000000))
            .clickable { onClose() }
            .testTag("audience-backdrop"),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(c.surface2)
                .padding(16.dp)
                .testTag("audience")
                .semantics { contentDescription = title },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = c.text,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth(),
            )
            val list = people
            if (list == null) {
                CircularProgressIndicator(color = c.goldText, modifier = Modifier.size(22.dp))
            } else if (list.isEmpty()) {
                Text(
                    text = AudiencePicker.EMPTY,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth().testTag("audience-empty"),
                )
            } else {
                Column(Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    list.forEach { p ->
                        val on = selected.contains(p.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (on) (accentColor ?: c.gold) else c.surface)
                                .clickable { onChange(AudiencePicker.toggle(selected, p.id)) }
                                .padding(12.dp)
                                .testTag("audience-person-" + p.id),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(20.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (on) c.background else Color.Transparent)
                                    .border(2.dp, if (on) c.background else c.text, RoundedCornerShape(5.dp))
                                    .testTag(if (on) "audience-check-on" else "audience-check-off"),
                            )
                            Text(
                                text = p.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (on) c.background else c.text,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            if (onExpiry != null) {
                Text(
                    text = AudiencePicker.EXPIRY_LABEL,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AudiencePicker.EXPIRY_CHIPS.forEach { (e, label) ->
                        val on = expiry == e
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (on) c.background else c.text,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (on) c.gold else c.surface)
                                .clickable { onExpiry.invoke(e) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("audience-expiry-" + e.key),
                        )
                    }
                }
                Text(
                    text = AudiencePicker.EXPIRY_HINT,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                )
            }
            Text(
                text = AudiencePicker.doneLabel(selected.size),
                style = MaterialTheme.typography.titleSmall,
                color = c.background,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor ?: c.gold)
                    .clickable { onClose() }
                    .padding(vertical = 13.dp)
                    .testTag("audience-done"),
            )
        }
    }
}
