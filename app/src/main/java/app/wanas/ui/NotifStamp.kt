package app.wanas.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.wanas.ui.icons.IonIcon
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** شكل الختم: لون + عدد الأضلاع (0 = دايرة، -1 = مستطيل بحواف مدوّرة، n = مضلّع) + أيقونة. */
data class NotifShape(val color: Color, val sides: Int, val rot: Float, val icon: String)

/**
 * أختام التنبيهات — المكافئ الحرفي لـ`components/notif-stamp.tsx`:
 * لكل نوع شكل ولون وأيقونة ثابتة، والأيقونة بيضا في النص.
 */
val NOTIF_STAMPS: Map<String, NotifShape> = mapOf(
    "reaction" to NotifShape(Color(0xFFED5565), 0, 0f, "heart"),
    "comment" to NotifShape(Color(0xFF6FD593), -1, 0f, "chatbubble"),
    "voice_comment" to NotifShape(Color(0xFF9B6DE8), -1, 0f, "mic"),
    "reply" to NotifShape(Color(0xFF4FC3C7), -1, 0f, "return-down-back"),
    "mention" to NotifShape(Color(0xFFF0A152), 0, 0f, "at"),
    "friend_request" to NotifShape(Color(0xFF5B8DEF), 0, 0f, "person"),
    "friend_accept" to NotifShape(Color(0xFF5B8DEF), 0, 0f, "checkmark"),
    "follow" to NotifShape(Color(0xFF5B8DEF), 0, 0f, "person-add"),
    "message" to NotifShape(Color(0xFFF0C95A), 6, 0f, "mail"),
    "council" to NotifShape(Color(0xFF9B6DE8), 0, 0f, "headset"),
    "live" to NotifShape(Color(0xFFED5565), -1, 0f, "radio"),
    "share" to NotifShape(Color(0xFFF07BA8), 6, 0f, "arrow-redo"),
    "story" to NotifShape(Color(0xFFF07BA8), 0, 0f, "eye"),
    "clip_ready" to NotifShape(Color(0xFFED5565), -1, 0f, "play"),
    "founding_verify" to NotifShape(Color(0xFFF0C95A), 12, 0f, "checkmark"),
    "thank" to NotifShape(Color(0xFFF07BA8), 8, 0f, "gift"),
    "system" to NotifShape(Color(0xFFF0C95A), 0, 0f, "arrow-down"),
)

/** مضلّع بعدد أضلاع — نفس `poly` في RN. */
private fun polygonPath(sides: Int, r: Float, c: Float, rot: Float): Path {
    val p = Path()
    for (i in 0 until sides) {
        val a = (2 * PI / sides) * i - PI / 2 + rot
        val x = c + r * cos(a).toFloat()
        val y = c + r * sin(a).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    return p
}

private fun DrawScope.drawShape(shape: NotifShape) {
    val c = size.minDimension / 2f
    when {
        shape.sides == 0 -> drawCircle(shape.color, radius = c - 0.5f, center = Offset(c, c))
        shape.sides == -1 -> drawRoundRect(
            color = shape.color,
            topLeft = Offset(0.5f, 0.5f),
            size = Size(size.width - 1f, size.height - 1f),
            cornerRadius = CornerRadius(size.minDimension * 0.3f),
        )
        else -> drawPath(polygonPath(shape.sides, c - 0.5f, c, shape.rot), shape.color)
    }
}

@Composable
fun NotifStamp(kind: String, size: Dp = 22.dp) {
    val shape = NOTIF_STAMPS[kind] ?: NOTIF_STAMPS.getValue("system")
    Box(modifier = Modifier.size(size).testTag("notif-stamp")) {
        Canvas(modifier = Modifier.fillMaxSize()) { drawShape(shape) }
        IonIcon(
            name = shape.icon,
            size = size * 0.55f,
            tint = Color.White,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}
