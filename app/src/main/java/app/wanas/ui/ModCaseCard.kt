package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.ModCase
import app.wanas.data.ModCaseCardRules
import app.wanas.data.ModCaseMedia
import coil.compose.AsyncImage

/**
 * بند ٦٣ — كارت حالة الإشراف التلقائي، نفس `components/mod-case-card.tsx`:
 * العنوان (النوع · الاسم) + السطر الوصفي (الحالة · الفئة · الثقة) + نص المعاينة +
 * صورة مموّهة بلمسة تكشفها + سطر الاعتراض + أزرار القرار (رجّع · ثبّت · ارفع الحظر).
 */
@Composable
fun ModCaseCard(
    c: ModCase,
    name: String,
    preview: app.wanas.data.ModCasePreview?,
    busy: Boolean = false,
    onDecide: (String) -> Unit = {},
) {
    val col = LocalWanasColors.current
    var reveal by remember(c.id) { mutableStateOf(false) }
    val image = preview?.media?.firstOrNull { it.type == "image" }
    val videos = preview?.media?.count { it.type != "image" } ?: 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(col.surface)
            .border(1.dp, col.border, RoundedCornerShape(24.dp))
            .padding(14.dp)
            .testTag("modcase-card"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            ModCaseCardRules.title(c.kind, name),
            color = col.text,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Right,
            modifier = Modifier.fillMaxWidth().testTag("modcase-title"),
        )
        Text(
            ModCaseCardRules.meta(c.state, c.category, null),
            color = col.muted,
            fontSize = 11.sp,
            textAlign = TextAlign.Right,
            modifier = Modifier.fillMaxWidth().testTag("modcase-meta"),
        )
        if (!preview?.text.isNullOrBlank()) {
            Text(
                preview?.text ?: "",
                color = col.text,
                fontSize = 12.5.sp,
                textAlign = TextAlign.Right,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("modcase-body"),
            )
        }
        if (image != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { reveal = !reveal }
                    .testTag("modcase-image"),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = mediaUrl(image.url),
                    contentDescription = "معاينة المحتوى",
                    contentScale = ContentScale.Crop,
                    placeholder = ColorPainter(col.border),
                    error = ColorPainter(col.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .blur(ModCaseCardRules.blur(reveal).dp),
                )
                if (!reveal) {
                    Text(
                        "المحتوى مموّه. دوس عشان تكشفه",
                        color = col.background,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("modcase-hint"),
                    )
                }
            }
        } else if (videos > 0) {
            Text(
                "فيديو (" + videos + ")",
                color = col.muted,
                fontSize = 11.sp,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth().testTag("modcase-video"),
            )
        }
        ModCaseCardRules.appeal(c.appealState, c.appealText)?.let { line ->
            Text(
                line,
                color = col.goldText,
                fontSize = 12.sp,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth().testTag("modcase-appeal"),
            )
        }
        val actions = ModCaseCardRules.actions(c.state)
        if (actions.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().testTag("modcase-actions"),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                actions.forEach { action ->
                    Text(
                        ModCaseCardRules.actionLabel(action),
                        color = col.text,
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .border(1.dp, col.border, RoundedCornerShape(999.dp))
                            .clickable(enabled = !busy) { onDecide(action) }
                            .padding(horizontal = 12.dp, vertical = 13.dp)
                            .testTag("modcase-action-" + action)
                            .semantics { contentDescription = ModCaseCardRules.actionLabel(action) },
                    )
                }
            }
        }
    }
}

/** رابط عرض للصورة: لو أصلاً رابط نرجّعه، ولو مسار نبنيه من التخزين العام. */
private fun mediaUrl(path: String): String =
    if (path.startsWith("http")) path
    else app.wanas.data.WanasConfig.SUPABASE_URL + "/storage/v1/object/public/" + path.trimStart('/')

/** نسخة تتنده من الشاشة لما الميديا بتتجاب من السيرفر. */
@Composable
fun ModCaseCardWithMedia(
    c: ModCase,
    name: String,
    load: suspend () -> app.wanas.data.ModCasePreview?,
    busy: Boolean = false,
    onDecide: (String) -> Unit = {},
) {
    var preview by remember(c.id) { mutableStateOf<app.wanas.data.ModCasePreview?>(null) }
    androidx.compose.runtime.LaunchedEffect(c.id) {
        preview = runCatching { load() }.getOrNull()
    }
    ModCaseCard(c = c, name = name, preview = preview, busy = busy, onDecide = onDecide)
}

@Suppress("unused")
private fun unusedMedia(m: ModCaseMedia) = m.url
