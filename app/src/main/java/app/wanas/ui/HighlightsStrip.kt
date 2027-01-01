package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.HighlightRow
import coil.compose.AsyncImage

/**
 * بند ٤٧ — مكوّن highlights-strip: «أبرز الونسات» دواير على الملف الشخصي.
 * المكافئ لـ`components/highlights-strip.tsx`: عنوان، شريط أفقي بمسافة ١٤،
 * دايرة ٦٢ بحدّ ذهبي (غلاف أو أول حرف من الاسم)، اسم سطر واحد، حد أقصى ٢٠،
 * ودايرة «جديد» بحدود متقطّعة لصاحب الحساب بس.
 */
const val HIGHLIGHT_RING = 62
const val HIGHLIGHT_ITEM_W = 70
const val HIGHLIGHT_LIMIT = 20
const val HIGHLIGHT_GAP = 14

data class HighlightCircle(val id: String, val title: String, val cover: String?)

/** الغلاف، وإلا أول عنصر لو كان صورة — نفس ترتيب RN بالحرف. */
fun highlightCover(row: HighlightRow): String? =
    row.coverUrl?.takeIf { it.isNotBlank() }
        ?: row.firstMedia?.takeIf { it.isNotBlank() && row.mediaType == "image" }

fun highlightCircles(rows: List<HighlightRow>, limit: Int = HIGHLIGHT_LIMIT): List<HighlightCircle> =
    rows.take(limit).map { HighlightCircle(it.id, it.title, highlightCover(it)) }

@Composable
fun HighlightsStrip(
    rows: List<HighlightRow>,
    mine: Boolean,
    onNew: () -> Unit = {},
    onOpen: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // زي RN: لو مش صاحب الحساب ومفيش عناصر، الشريط مبيظهرش خالص
    if (!mine && rows.isEmpty()) return
    val c = LocalWanasColors.current
    val gold = c.goldText
    val circles = highlightCircles(rows)
    Column(
        modifier = modifier.fillMaxWidth().padding(top = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            "أبرز الونسات",
            color = c.text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Right,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("hl-title"),
        )
        HStrip(gap = HIGHLIGHT_GAP.dp) {
            if (mine) {
                Column(
                    modifier = Modifier
                        .width(HIGHLIGHT_ITEM_W.dp)
                        .clickable { onNew() }
                        .testTag("hl-new")
                        .semantics { contentDescription = "أبرز ونسة جديدة" },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(HIGHLIGHT_RING.dp)
                            .drawBehind {
                                val stroke = Stroke(
                                    width = 2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                                )
                                drawCircle(
                                    color = gold,
                                    radius = size.minDimension / 2f - stroke.width / 2f,
                                    style = stroke,
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("+", color = gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("جديد", color = c.text, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            circles.forEach { h ->
                Column(
                    modifier = Modifier
                        .width(HIGHLIGHT_ITEM_W.dp)
                        .clickable { onOpen(h.id) }
                        .testTag("hl-item")
                        .semantics { contentDescription = "هايلايت " + h.title },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(HIGHLIGHT_RING.dp)
                            .clip(CircleShape)
                            .background(c.surface)
                            .border(2.dp, gold, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        val cover = h.cover
                        if (cover != null) {
                            AsyncImage(
                                model = cover,
                                contentDescription = h.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(58.dp).clip(CircleShape),
                            )
                        } else {
                            Text(
                                h.title.take(1),
                                color = gold,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Text(
                        h.title,
                        color = c.text,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
