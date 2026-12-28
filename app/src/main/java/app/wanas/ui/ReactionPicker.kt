package app.wanas.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * شريط التفاعلات العائم — نسخة Compose من `rn/components/ReactionPicker.tsx`.
 *
 * كبسولة فيها الـ٩ تفاعلات في صف واحد بترتيب RN بالحرف، بتظهر بحركة spring (0.7→1 مع
 * نزول 14)، والتفاعل اللي تحت الإصبع بيكبر واسمه يظهر فوقه، والصباع لما يتشال بيتختار.
 * ولو [current] مش فاضي بتظهر تحته نقطة (زي RN).
 */
val REACTION_PICKER_ORDER: List<String> = listOf(
    "لا أوافقك الرأي", "سخسخني", "أبكاني", "أدعمه", "أحببته", "مبهر", "أثر فيّ", "ورود", "ونسّتني",
)

const val PICKER_PAD_DP = 14f
const val PICKER_ITEM_MIN_DP = 44f
const val PICKER_HEIGHT_DP = 60f

/** نقطة الارتكاز (زر التفاعل) بالبكسل — زي `anchor` في RN. */
data class PickerAnchor(val x: Float, val y: Float, val width: Float)

/**
 * التفاعل اللي عند الإحداثي [x] بالنسبة لبداية الشريط — نفس `typeAt` في RN:
 * الفهرس من **يسار** الشريط، وبرّه الشريط بـ0.3 عنصر بيرجّع null.
 */
fun pickerTypeAt(x: Float, itemW: Float, pad: Float): String? {
    if (itemW <= 0f) return null
    val fromLeft = (x - pad) / itemW
    if (fromLeft < -0.3f) return null
    val idx = floor(fromLeft).toInt()
    if (idx < 0 || idx >= REACTION_PICKER_ORDER.size) return null
    return REACTION_PICKER_ORDER[idx]
}

@Composable
fun ReactionPicker(
    visible: Boolean,
    onSelect: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    anchor: PickerAnchor? = null,
    current: String? = null,
    reducedMotion: Boolean = false,
) {
    if (!visible) return
    val density = LocalDensity.current
    val config = LocalConfiguration.current
    val screenW = with(density) { config.screenWidthDp.dp.toPx() }
    val screenH = with(density) { config.screenHeightDp.dp.toPx() }
    val pad = with(density) { PICKER_PAD_DP.dp.toPx() }
    val itemMin = with(density) { PICKER_ITEM_MIN_DP.dp.toPx() }
    val edge = with(density) { 14.dp.toPx() }
    val gap = with(density) { 16.dp.toPx() }
    val topLimit = with(density) { 70.dp.toPx() }
    val barHeight = with(density) { PICKER_HEIGHT_DP.dp.toPx() }

    val barWidth = min(screenW - edge * 2, 9 * itemMin + pad * 2)
    val itemW = (barWidth - pad * 2) / 9f
    val left = if (anchor != null) {
        max(edge, min(screenW - barWidth - edge, anchor.x + anchor.width / 2f - barWidth / 2f))
    } else {
        (screenW - barWidth) / 2f
    }
    val top = if (anchor != null) max(topLimit, anchor.y - barHeight - gap) else screenH / 2f - barHeight / 2f

    Box(
        modifier
            .fillMaxSize()
            .background(Color(0x33000000))
            .testTag("reaction-picker-backdrop")
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    val up = awaitPointerEvent()
                    if (up.changes.none { it.pressed }) onClose()
                }
            },
    ) {
        ReactionCapsule(
            onSelect = onSelect,
            current = current,
            reducedMotion = reducedMotion,
            modifier = Modifier
                .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
                .width(with(density) { barWidth.toDp() }),
        )
    }
}

/**
 * الكبسولة نفسها (بدون خلفية) — بتاخد عرضها من [modifier] أو من الشاشة، بنفس حساب RN:
 * العرض = min(المتاح، ٩×٤٤ + ٢×١٤) والارتفاع ٦٠.
 */
@Composable
fun ReactionCapsule(
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    current: String? = null,
    reducedMotion: Boolean = false,
) {
    val density = LocalDensity.current
    var hover by remember { mutableStateOf<String?>(null) }
    val pop = remember { Animatable(if (reducedMotion) 1f else 0.7f) }
    LaunchedEffect(Unit) {
        if (!reducedMotion) pop.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 900f))
    }
    BoxWithConstraints(modifier) {
        val pad = with(density) { PICKER_PAD_DP.dp.toPx() }
        val itemMin = with(density) { PICKER_ITEM_MIN_DP.dp.toPx() }
        val maxW = with(density) { maxWidth.toPx() }
        val barWidth = min(maxW, 9 * itemMin + pad * 2)
        val itemW = (barWidth - pad * 2) / 9f
        Box {
            hover?.let { name ->
                val idx = REACTION_PICKER_ORDER.indexOf(name)
                if (idx >= 0) {
                    Box(
                        Modifier
                            .offset {
                                IntOffset(
                                    (pad + idx * itemW + itemW / 2f - with(density) { 60.dp.toPx() }).roundToInt(),
                                    (-with(density) { 34.dp.toPx() }).roundToInt(),
                                )
                            }
                            .width(120.dp)
                            .testTag("picker-tip"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(name, fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                }
            }
            Box(
                Modifier
                    .width(with(density) { barWidth.toDp() })
                    .height(PICKER_HEIGHT_DP.dp)
                    .graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                        translationY = (1f - pop.value) / 0.3f * with(density) { 14.dp.toPx() }
                    }
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Color(0xF21A1A22))
                    .testTag("reaction-picker")
                    .pointerInput(itemW, pad) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            hover = pickerTypeAt(down.position.x, itemW, pad)
                            var last = down
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull() ?: break
                                last = ch
                                if (!ch.pressed) break
                                hover = pickerTypeAt(ch.position.x, itemW, pad)
                            }
                            val picked = hover
                            hover = null
                            if (picked != null && last.position.x >= 0f && last.position.x <= size.width.toFloat()) {
                                onSelect(picked)
                            }
                        }
                    },
            ) {
                REACTION_PICKER_ORDER.forEachIndexed { i, type ->
                    val on = hover == type
                    Box(
                        Modifier
                            .offset { IntOffset((pad + i * itemW).roundToInt(), 0) }
                            .width(with(density) { itemW.toDp() })
                            .height(PICKER_HEIGHT_DP.dp)
                            .testTag("picker-item-$i"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            reactionEmoji(type),
                            fontSize = if (on) 22.sp else 16.sp,
                            modifier = Modifier.testTag("picker-emoji-$i"),
                        )
                        if (current == type) {
                            Box(
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .size(4.dp)
                                    .background(Color.White)
                                    .testTag("picker-dot"),
                            )
                        }
                    }
                }
            }
        }
    }
}
