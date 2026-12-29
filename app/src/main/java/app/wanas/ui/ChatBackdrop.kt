package app.wanas.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import app.wanas.data.ChatBackdrop

/**
 * بند ٢٧: خلفية المحادثة — `rn/components/chat-backdrop.tsx`.
 *
 * بترسم نفس الأنماط: موجات ذهبية · نقط · زخرفة زمردية · ومسطّحة.
 * طبقة تزيين فقط: مفيش أي `clickable` هنا، واللمس بيعدي للرسائل تحتها.
 */
@Composable
fun ChatBackdropLayer(theme: ChatTheme, modifier: Modifier = Modifier) {
    val pattern = theme.pattern
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("chat-backdrop-" + ChatBackdrop.label(pattern)),
    ) {
        drawRect(theme.bg)
        if (!ChatBackdrop.draws(pattern)) return@Canvas
        val ink = ChatBackdrop.ink(theme)
        when (pattern) {
            ChatPattern.Waves -> drawWaves(ink)
            ChatPattern.Dots -> drawDots(ink)
            ChatPattern.Arabesque -> drawArabesque(ink)
            ChatPattern.None -> Unit
        }
    }
}

/** مساحة RN ثابتة ٣٦٠×٦٤٠ — بنسقطها على المساحة الفعلية بنسبة زي `slice`. */
private fun DrawScope.scaled(): Float = maxOf(size.width / ChatBackdrop.VIEW_W, size.height / ChatBackdrop.VIEW_H)

private fun DrawScope.drawWaves(ink: Color) {
    val k = scaled()
    val o = ChatBackdrop.opacity(ChatPattern.Waves)
    val strokes = listOf(
        Triple(120f, ChatBackdrop.WAVE_STROKE, o),
        Triple(168f, ChatBackdrop.WAVE_STROKE_THIN, o * ChatBackdrop.WAVE_FADE_A),
        Triple(470f, ChatBackdrop.WAVE_STROKE, o),
        Triple(516f, ChatBackdrop.WAVE_STROKE_THIN, o * ChatBackdrop.WAVE_FADE_B),
    )
    strokes.forEach { (y, w, alpha) ->
        val path = Path().apply {
            moveTo(-40f * k, y * k)
            cubicTo(80f * k, (y - 80f) * k, 200f * k, (y + 80f) * k, 400f * k, (y - 30f) * k)
        }
        drawPath(path, ink.copy(alpha = alpha), style = Stroke(width = w * k))
    }
}

private fun DrawScope.drawDots(ink: Color) {
    val k = scaled()
    val o = ChatBackdrop.opacity(ChatPattern.Dots)
    val tile = ChatBackdrop.DOTS_TILE * k
    val r = ChatBackdrop.DOTS_RADIUS * k
    var y = 0f
    while (y < size.height + tile) {
        var x = 0f
        while (x < size.width + tile) {
            drawCircle(ink.copy(alpha = o), radius = r, center = Offset(x + 2f * k, y + 2f * k))
            x += tile
        }
        y += tile
    }
}

private fun DrawScope.drawArabesque(ink: Color) {
    val k = scaled()
    val o = ChatBackdrop.opacity(ChatPattern.Arabesque)
    val tile = ChatBackdrop.ARAB_TILE * k
    val half = tile / 2f
    val d = ChatBackdrop.ARAB_DIAMOND * k / 2f
    var y = 0f
    while (y < size.height + tile) {
        var x = 0f
        while (x < size.width + tile) {
            val cx = x + half
            val cy = y + half
            val path = Path().apply {
                moveTo(cx, cy - d)
                lineTo(cx + d, cy)
                lineTo(cx, cy + d)
                lineTo(cx - d, cy)
                close()
            }
            drawPath(path, ink.copy(alpha = o), style = Stroke(width = 1f * k))
            drawCircle(ink.copy(alpha = o), radius = ChatBackdrop.ARAB_DOT_RADIUS * k, center = Offset(cx, cy))
            x += tile
        }
        y += tile
    }
}

/** مستطيل مساعد للاختبار: مساحة الرسم في RN. */
internal fun rnViewBox(): Size = Size(ChatBackdrop.VIEW_W, ChatBackdrop.VIEW_H)

/** إفيكت مش مستخدم — بس عشان `PathEffect` تفضل مستوردة لو احتجناها بعدين. */
internal val noDash: PathEffect? = null
