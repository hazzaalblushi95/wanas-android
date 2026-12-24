package app.wanas.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/** الـ١٥ لون بتوع شارات التوثيق — نفس ألوان التطبيق الحالي بالظبط. */
val BADGE_TONES: List<Pair<String, String>> = listOf(
    "red" to "الأحمر",
    "orange" to "البرتقالي",
    "green" to "الأخضر",
    "blue" to "الأزرق الداكن",
    "yellow" to "الأصفر",
    "purple" to "البنفسجي",
    "mint" to "السكروز",
    "sky" to "اللبني",
    "pink" to "البينك",
    "black" to "الأسود",
    "white" to "الأبيض",
    "rose" to "الوردي",
    "olive" to "الزيتوني",
    "teal" to "البترولي",
    "tan" to "الجملي",
)

private val BADGE_HEX: Map<String, Long> = mapOf(
    "red" to 0xFFE5484D, "orange" to 0xFFE8A25A, "green" to 0xFF5BC98A, "blue" to 0xFF4F7DF0,
    "yellow" to 0xFFE8C96A, "purple" to 0xFF8B5CF6, "mint" to 0xFF7FBFA5, "sky" to 0xFF7CC4EC,
    "pink" to 0xFFE85C9D, "black" to 0xFF2B2B31, "white" to 0xFFF4F4F4, "rose" to 0xFFE88FB4,
    "olive" to 0xFF9AA02E, "teal" to 0xFF13A59A, "tan" to 0xFFD49A62,
)

private val ALIASES = mapOf(
    "lightblue" to "sky", "darkblue" to "blue", "gold" to "yellow",
    "brown" to "tan", "gray" to "black", "grey" to "black",
)

fun badgeTone(tone: String?): String {
    val t = (tone ?: "yellow").lowercase()
    return if (BADGE_HEX.containsKey(t)) t else ALIASES[t] ?: "yellow"
}

fun badgeColor(tone: String?): Color = Color(BADGE_HEX[badgeTone(tone)] ?: 0xFFE8C96A)

fun badgeLabel(tone: String?): String =
    BADGE_TONES.firstOrNull { it.first == badgeTone(tone) }?.second ?: "الأصفر"

/** شارة التوثيق: نجمة مضلّعة بحدّ غامق وعلامة صح بيضاها — نفس شكل التطبيق الحالي. */
@Composable
fun VerifiedBadge(tone: String? = "yellow", size: Dp = 16.dp, modifier: Modifier = Modifier) {
    val fill = badgeColor(tone)
    val ink = Color(0xFF17171B)
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val outer = this.size.minDimension / 2f
        val inner = outer * 0.82f
        val points = 12
        val path = Path()
        for (i in 0 until points * 2) {
            val r = if (i % 2 == 0) outer else inner
            val a = Math.PI * i / points - Math.PI / 2
            val x = cx + (r * cos(a)).toFloat()
            val y = cy + (r * sin(a)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color = fill)
        drawPath(path, color = ink, style = Stroke(width = outer * 0.16f))
        // علامة الصح
        val w = this.size.width
        val h = this.size.height
        val check = Path().apply {
            moveTo(w * 0.28f, h * 0.52f)
            lineTo(w * 0.44f, h * 0.68f)
            lineTo(w * 0.74f, h * 0.34f)
        }
        drawPath(check, color = if (badgeTone(tone) == "white") ink else Color.White, style = Stroke(width = w * 0.13f))
        drawCircle(color = Color.Transparent, radius = 0f, center = Offset(cx, cy))
    }
}
