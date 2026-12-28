package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * أختام التنبيهات — القسمان ٢٦ و٢٧ من دليل الهوية. نسخة Compose من `rn/components/alert-seals.tsx`.
 *
 * ١٣ نوع تنبيه، كل واحد ليه إيموجي ولون وشكل وحجم خط من RN بالحرف (الجدول تحت اتولّد من الملف
 * نفسه، مش مكتوب بالإيد). الشكل بيتنفّذ بـ`RoundedCornerShape` بنفس أنصاف الأقطار في RN.
 *
 * `AlertRow` كمان موجودة زي RN، **ومفيش شاشة في RN بتستخدمها** (الاستخدام الوحيد لـ`AlertSeal`
 * في `app/whatsnew.tsx`)، فبنيناها بنفس الشكل ومش مربوطة بأي شاشة لحد ما الشاشة اللي هتستخدمها تتبني.
 */
enum class AlertKind(val key: String) {
    reaction("reaction"),
    reply_comment("reply_comment"),
    voice_comment("voice_comment"),
    text_comment("text_comment"),
    mention("mention"),
    message("message"),
    live_council("live_council"),
    council_invite("council_invite"),
    friend_request("friend_request"),
    new_version("new_version"),
    verified("verified"),
    clip_ready("clip_ready"),
    post_shared("post_shared"),
}

/** أنصاف أقطار الزوايا في RN — `RADIUS` في نفس الملف. */
enum class SealShape(val radius: Float) {
    circle(999f),
    squircle(10f),
    hexagon(4f),
    star(6f),
    diamond(6f),
    octagon(6f),
    pentagon(6f),
    shield(8f),
    drop(12f),
    square(5f),
}

data class SealSpec(val emoji: String, val color: Long, val shape: SealShape, val label: String)

object AlertSeals {
    /** `colors.ink` في RN ثابت #000000 مش بيتغير مع الثيم. */
    const val INK: Long = 0xFF000000
    const val DEFAULT_SIZE: Float = 22f
    const val HERO_SIZE: Float = 44f
    /** حجم الخط في RN: `size * 0.34` لـ«مجلس مباشر»، وغير كده `size * 0.5`. */
    const val FONT_LIVE: Float = 0.34f
    const val FONT_OTHER: Float = 0.5f

    val SPECS: Map<AlertKind, SealSpec> = mapOf(
        AlertKind.reaction to SealSpec("❤️", 0xFFED5565, SealShape.circle, "تفاعل"),
        AlertKind.reply_comment to SealSpec("↩", 0xFF4FC3C7, SealShape.pentagon, "رد على تعليقك"),
        AlertKind.voice_comment to SealSpec("🎙", 0xFF9B6DE8, SealShape.squircle, "تعليق صوتي"),
        AlertKind.text_comment to SealSpec("💬", 0xFF6FD593, SealShape.octagon, "تعليق نصي"),
        AlertKind.mention to SealSpec("@", 0xFFF0A152, SealShape.hexagon, "إشارة"),
        AlertKind.message to SealSpec("✉", 0xFFE8C96A, SealShape.squircle, "رسالة جديدة"),
        AlertKind.live_council to SealSpec("LIVE", 0xFFED5565, SealShape.circle, "مجلس مباشر الآن"),
        AlertKind.council_invite to SealSpec("🎧", 0xFF9B6DE8, SealShape.shield, "دعوة مجلس"),
        AlertKind.friend_request to SealSpec("👤", 0xFF5B8DEF, SealShape.shield, "طلب صداقة"),
        AlertKind.new_version to SealSpec("⬇", 0xFFE8C96A, SealShape.circle, "جديد ونس"),
        AlertKind.verified to SealSpec("✓", 0xFFE8C96A, SealShape.hexagon, "توثيق الحساب"),
        AlertKind.clip_ready to SealSpec("▶", 0xFFED5565, SealShape.square, "لقطة جاهزة"),
        AlertKind.post_shared to SealSpec("↗", 0xFFF07BA8, SealShape.squircle, "مشاركة منشور"),
    )

    fun of(kind: AlertKind): SealSpec = SPECS.getValue(kind)
}

/** ختم واحد: مربّع بلون النوع وزواياه بالشكل المطلوب، وجواه الإيموجي بحبر أسود. */
@Composable
fun AlertSeal(
    kind: AlertKind,
    size: Dp = AlertSeals.DEFAULT_SIZE.dp,
    modifier: Modifier = Modifier,
) {
    val spec = AlertSeals.of(kind)
    val font = size.value * if (kind == AlertKind.live_council) AlertSeals.FONT_LIVE else AlertSeals.FONT_OTHER
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(spec.shape.radius.dp))
            .background(Color(spec.color))
            .testTag("alert-seal-" + kind.key),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = spec.emoji,
            color = Color(AlertSeals.INK),
            fontSize = font.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * صف التنبيه: صورة صاحب الحدث وعليها الختم، الاسم، معاينة، والوقت.
 * الختم بيتعلّق على حرف الصورة من تحت (right:-2 · bottom:-2 في RN = برّه الصورة بـ٢).
 */
@Composable
fun AlertRow(
    kind: AlertKind,
    title: String,
    time: String,
    modifier: Modifier = Modifier,
    preview: String? = null,
    avatar: @Composable () -> Unit,
) {
    val c = LocalWanasColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.surface)
            .border(1.dp, c.border, RoundedCornerShape(18.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Box(Modifier.testTag("alert-avatar")) { avatar() }
            AlertSeal(
                kind = kind,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .absoluteOffset(x = 2.dp, y = 2.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth(),
            )
            if (!preview.isNullOrBlank()) {
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Text(text = time, style = MaterialTheme.typography.labelSmall, color = c.muted)
    }
}
