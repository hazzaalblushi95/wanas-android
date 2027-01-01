package app.wanas.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.LiveReactions
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * بند ٥٧ — طبقة تفاعلات اللايف: فقاعات قلب/نار/نجمة/برق بتطلع لفوق وتتلاشى،
 * زي ما الشاشة في RN بترسمها. بتستقبل الدفعات من `LiveReactionBus`.
 */
const val LIVE_REACTION_LIFE_MS = 1600

/** ناقل بسيط بين شريط الأدوات (بند ٥٦) والغرفة: أي ضغطة تفاعل بتوصل هنا. */
object LiveReactionBus {
    private val counter = androidx.compose.runtime.mutableStateOf(0)
    val tick: Int get() = counter.value

    fun push() {
        counter.value = counter.value + 1
    }

    /** للاختبارات: يرجّع العدّاد لصفر عشان الضغطات متتسرّبش بين الاختبارات. */
    fun reset() {
        counter.value = 0
    }
}

private data class Bubble(val id: Int, val glyph: String, val x: Int, val drift: Int)

@Composable
fun LiveReactionLayer(
    sessionId: String,
    host: Boolean = false,
    modifier: Modifier = Modifier,
    animated: Boolean = true,
) {
    var bubbles by remember(sessionId) { mutableStateOf<List<Bubble>>(emptyList()) }
    var seq by remember(sessionId) { mutableStateOf(0) }
    val tick = LiveReactionBus.tick
    // عدّاد قديم من غرفة فاتت ميعملش فقاعة أول ما الغرفة تفتح
    var seen by remember(sessionId) { mutableStateOf(tick) }

    LaunchedEffect(tick) {
        if (tick == seen) return@LaunchedEffect
        seen = tick
        if (tick == 0) return@LaunchedEffect
        seq += 1
        val kind = LiveReactions.KINDS[(tick - 1) % LiveReactions.KINDS.size]
        val b = Bubble(seq, LiveReactions.glyph(kind), Random.nextInt(8, 84), Random.nextInt(-24, 24))
        bubbles = bubbles + b
        if (animated) {
            delay(LIVE_REACTION_LIFE_MS.toLong())
            bubbles = bubbles.filterNot { it.id == b.id }
        }
    }

    Box(modifier = modifier.fillMaxSize().testTag("live-reactions")) {
        bubbles.forEach { b ->
            val rise = remember(b.id) { Animatable(0f) }
            val fade = remember(b.id) { Animatable(1f) }
            LaunchedEffect(b.id) {
                if (!animated) return@LaunchedEffect
                rise.animateTo(1f, tween(LIVE_REACTION_LIFE_MS, easing = LinearEasing))
                fade.animateTo(0f, tween(240))
            }
            Text(
                b.glyph,
                fontSize = 26.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = b.x.dp + (b.drift * rise.value).dp, y = (-260f * rise.value).dp)
                    .testTag("live-reaction"),
            )
        }
    }
}
