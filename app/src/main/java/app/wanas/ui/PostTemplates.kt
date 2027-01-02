package app.wanas.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.PostTemplates
import app.wanas.data.TemplateSpec

private fun c(hex: String): Color = Color(android.graphics.Color.parseColor(hex))

/**
 * بند ٧٨ — البطاقة نفسها (معاينة + تصدير): تدرّج + نمط + نص بخط ومحاذاة وحجم،
 * و«ونس» في الركن زي RN.
 */
@Composable
fun TemplateCard(
    text: String,
    spec: TemplateSpec,
    modifier: Modifier = Modifier,
) {
    val s = PostTemplates.sanitize(spec)
    val g = PostTemplates.gradient(s.grad)
    val fg = c(PostTemplates.fg(s))
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(18.dp))
            .testTag("template-card")
            .semantics { contentDescription = "معاينة القالب" },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.linearGradient(listOf(c(g.from), c(g.to)), start = Offset.Zero, end = Offset(size.width, size.height)))
            drawTemplatePattern(s.pattern, fg)
        }
        Text(
            PostTemplates.cardText(text),
            color = fg,
            fontSize = PostTemplates.fontSize(text, s).sp,
            fontWeight = when (s.font) {
                "bold", "black" -> FontWeight.Black
                else -> FontWeight.Normal
            },
            textAlign = when (s.align) {
                "right" -> TextAlign.Right
                "left" -> TextAlign.Left
                else -> TextAlign.Center
            },
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp)
                .testTag("template-text"),
        )
        Text(
            PostTemplates.WATERMARK,
            color = fg.copy(alpha = 0.5f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 12.dp, bottom = 8.dp)
                .testTag("template-mark"),
        )
    }
}

/** نفس أنماط RN مرسومة على Canvas. */
private fun DrawScope.drawTemplatePattern(kind: String, fg: Color) {
    if (kind == "none") return
    val u = size.width / 100f
    when (kind) {
        "dots" -> {
            var x = 6f
            while (x < 100f) {
                var y = 6f
                while (y < 100f) {
                    drawCircle(fg.copy(alpha = 0.22f), radius = 1.6f * u, center = Offset(x * u, y * u))
                    y += 12f
                }
                x += 12f
            }
        }
        "stripes" -> {
            var i = -100f
            while (i < 100f) {
                drawLine(
                    fg.copy(alpha = 0.12f),
                    start = Offset(i * u, 100f * u),
                    end = Offset((i + 100f) * u, 0f),
                    strokeWidth = 2.2f * u,
                )
                i += 10f
            }
        }
        "circles" -> listOf(
            Triple(10f, 12f, 22f), Triple(92f, 20f, 30f),
            Triple(78f, 90f, 26f), Triple(8f, 88f, 16f),
        ).forEach { (cx, cy, r) ->
            drawCircle(fg.copy(alpha = 0.2f), radius = r * u, center = Offset(cx * u, cy * u), style = Stroke(1.6f * u))
        }
        "grid" -> {
            var i = 10f
            while (i < 100f) {
                drawLine(fg.copy(alpha = 0.18f), Offset(i * u, 0f), Offset(i * u, size.height), strokeWidth = 0.5f * u)
                drawLine(fg.copy(alpha = 0.18f), Offset(0f, i * u), Offset(size.width, i * u), strokeWidth = 0.5f * u)
                i += 10f
            }
        }
        "waves" -> {
            var y = 12f
            while (y < 100f) {
                val p = Path()
                p.moveTo(0f, y * u)
                var x = 0f
                while (x < 100f) {
                    p.quadraticBezierTo((x + 12.5f) * u, (y - 8f) * u, (x + 25f) * u, y * u)
                    x += 25f
                }
                drawPath(p, fg.copy(alpha = 0.16f), style = Stroke(1.6f * u))
                y += 14f
            }
        }
    }
}

/**
 * استوديو القوالب: معاينة حية + خانة النص + صفوف (الخلفية · النمط · الخط · المحاذاة · الحجم)
 * + «استخدم» اللي بيرجّع النص والمواصفات للشاشة اللي فتحته.
 */
@Composable
fun TemplateStudio(
    visible: Boolean,
    initialText: String,
    initialGrad: String? = null,
    onClose: () -> Unit = {},
    onUse: (text: String, spec: TemplateSpec) -> Unit = { _, _ -> },
) {
    if (!visible) return
    val col = LocalWanasColors.current
    var text by remember(visible) { mutableStateOf(initialText.take(PostTemplates.MAX_TEXT)) }
    var spec by remember(visible) { mutableStateOf(TemplateSpec(grad = PostTemplates.initialGrad(initialGrad))) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(col.background)
            .testTag("template-studio"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "رجوع",
                color = col.goldText,
                fontSize = 13.sp,
                modifier = Modifier.heightIn(min = 44.dp).clickable { onClose() }.padding(12.dp).testTag("template-close"),
            )
            Text("قوالب كتابة", color = col.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(
                "استخدم",
                color = if (text.isBlank()) col.muted else col.goldText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clickable(enabled = text.isNotBlank()) { onUse(text.trim(), PostTemplates.sanitize(spec)) }
                    .padding(12.dp)
                    .testTag("template-use"),
            )
        }
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TemplateCard(text = text, spec = spec)
            BasicTextField(
                value = text,
                onValueChange = { text = it.take(PostTemplates.MAX_TEXT) },
                textStyle = androidx.compose.ui.text.TextStyle(color = col.text, fontSize = 14.sp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 80.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, col.border, RoundedCornerShape(14.dp))
                    .padding(12.dp)
                    .testTag("template-input")
                    .semantics { contentDescription = "اكتب النص اللي هيظهر على الصورة" },
            )
            Section("الخلفية") {
                PostTemplates.GRADIENTS.forEach { g ->
                    Chip(
                        label = g.label,
                        on = spec.grad == g.key,
                        tag = "template-grad-" + g.key,
                    ) { spec = spec.copy(grad = g.key) }
                }
            }
            Section("النمط") {
                PostTemplates.PATTERNS.forEach { p ->
                    Chip(
                        label = p.label,
                        on = spec.pattern == p.key,
                        tag = "template-pattern-" + p.key,
                    ) { spec = spec.copy(pattern = p.key) }
                }
            }
            Section("الخط") {
                PostTemplates.FONTS.forEach { f ->
                    Chip(
                        label = f.label,
                        on = spec.font == f.key,
                        tag = "template-font-" + f.key,
                    ) { spec = spec.copy(font = f.key) }
                }
            }
            Section("المحاذاة") {
                PostTemplates.ALIGNS.forEach { a ->
                    val label = when (a) {
                        "right" -> "يمين"
                        "left" -> "شمال"
                        else -> "وسط"
                    }
                    Chip(label = label, on = spec.align == a, tag = "template-align-" + a) {
                        spec = spec.copy(align = a)
                    }
                }
            }
            Section("الحجم") {
                listOf(0.8f, 1f, 1.25f, 1.5f).forEach { s ->
                    val label = when (s) {
                        0.8f -> "صغير"
                        1f -> "عادي"
                        1.25f -> "كبير"
                        else -> "أكبر"
                    }
                    Chip(label = label, on = spec.size == s, tag = "template-size-" + s) {
                        spec = spec.copy(size = s)
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    val col = LocalWanasColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = col.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
            content()
        }
    }
}

@Composable
private fun Chip(label: String, on: Boolean, tag: String, onClick: () -> Unit) {
    val col = LocalWanasColors.current
    Text(
        label,
        color = if (on) col.background else col.text,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (on) col.gold else col.surface)
            .border(1.dp, if (on) col.gold else col.border, RoundedCornerShape(999.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 13.dp)
            .testTag(tag),
    )
}
