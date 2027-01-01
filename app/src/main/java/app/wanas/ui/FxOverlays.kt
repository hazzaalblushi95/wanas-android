package app.wanas.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import app.wanas.data.StoryEffects
import kotlin.math.sin

/** نفس `rnd` بتاع RN — توزيع ثابت لكل بذرة. */
private fun rnd(seed: Int): Float {
    val x = sin(seed * 9301.0 + 49297.0) * 233280.0
    return (x - kotlin.math.floor(x)).toFloat()
}

private val WARM_FILTERS = listOf(
    "goldenhour", "film90", "faded70", "desert", "cairo", "citylights", "cozy", "ramadan", "dusk",
)

/** عدد الجسيمات لكل نوع — نفس أرقام RN. */
internal fun fxParticleCount(kind: String): Int = when (kind) {
    "snow" -> 32
    "rain" -> 46
    "dust" -> 16
    "stars" -> 18
    "sparkle" -> 14
    "hearts" -> 10
    "bokeh" -> 14
    "leak" -> 2
    "flare" -> 2
    else -> 0
}

/**
 * طبقات الجسيمات المولّدة بالكود — المكافئ لـ`components/fx-overlays.tsx`:
 * تسرّب ضوء · فلير · بوكيه · ثلج · مطر · غبار · نجوم · لمعان · قلوب.
 * كلها بترسم بالكود (مفيش ملفات ولا تراخيص) وبتتحرك بحركة لا نهائية.
 */
@Composable
fun FxOverlays(
    filter: String?,
    extra: List<String> = emptyList(),
    modifier: Modifier = Modifier,
    /** الاختبار بيقفلها عشان الحركة اللانهائية بتسيب Compose مش فاضي. */
    animated: Boolean = true,
) {
    val fx = (StoryEffects.fx(filter) + extra).distinct()
    if (fx.isEmpty()) return
    val warm = filter != null && WARM_FILTERS.contains(filter)
    val kinds = fx.filter { fxParticleCount(it) > 0 }
    if (kinds.isEmpty()) return
    val total = kinds.sumOf { fxParticleCount(it) }

    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animated, filter) {
        if (!animated) {
            t = 0f
            return@LaunchedEffect
        }
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now -> t = (now - start) / 1_000_000_000f }
        }
    }

    Canvas(modifier = modifier.fillMaxSize().testTag("fx-overlays")) {
        var seed = 3
        kinds.forEach { kind ->
            when (kind) {
                "leak" -> drawLeak(warm, t)
                "flare" -> drawFlare(t)
                "bokeh" -> drawBokeh(warm, t, seed)
                "rain" -> drawRain(t, seed)
                "snow" -> drawFalling(t, seed, 32, Color(0xDDFFFFFF), 7000f, 50f, 3f, 8f, null)
                "dust" -> drawFalling(t, seed, 16, Color(0xAAFFF3D6), 9000f, 30f, 1.5f, 3.5f, null)
                "hearts" -> drawFalling(t, seed, 10, Color(0xE6FF5C8A), 7500f, 40f, 12f, 22f, "\u2665")
                "stars" -> drawTwinkle(t, seed, 18, Color(0xEEFFFFFF), 8f, 16f)
                "sparkle" -> drawTwinkle(t, seed, 14, Color(0xFFFFE9B8), 10f, 20f)
            }
            seed += 11
        }
    }
    // ماركر التشخيص — عدد الجسيمات اللي اترسمت للنوع
    LaunchedEffect(kinds, total) {
        android.util.Log.i("WanasFx", "FX_OVERLAYS kinds=" + kinds.joinToString("+") + " particles=$total")
    }
}

private fun DrawScope.drawLeak(warm: Boolean, t: Float) {
    val c = if (warm) Color(0xFFFF8A3D) else Color(0xFF5AA9FF)
    val a = 0.25f + 0.3f * (0.5f + 0.5f * sin(t * 0.7f))
    drawCircle(c.copy(alpha = a * 0.55f), radius = 130f, center = Offset(size.width + 20f, -20f))
    drawCircle(c.copy(alpha = a * 0.65f), radius = 75f, center = Offset(size.width - 10f, 10f))
}

private fun DrawScope.drawFlare(t: Float) {
    val a = 0.35f + 0.55f * (0.5f + 0.5f * sin(t * 1.1f))
    drawRect(
        color = Color(0x55FFE9B8).copy(alpha = a * 0.5f),
        topLeft = Offset(-10f, 40f),
        size = Size(size.width * 1.2f, 3f),
    )
    drawCircle(Color(0xAAFFF3D6).copy(alpha = a), radius = 8f, center = Offset(24f, 42f))
}

private fun DrawScope.drawBokeh(warm: Boolean, t: Float, seed: Int) {
    val cols = if (warm) {
        listOf(0xFFFFD27A.toInt(), 0xFFFFB347.toInt(), 0xFFFFE9B8.toInt())
    } else {
        listOf(0xFFFFFFFF.toInt(), 0xFFCFE8FF.toInt(), 0xFFFFD6F0.toInt())
    }
    for (i in 0 until 14) {
        val x = rnd(seed + i) * size.width
        val y = rnd(seed + i * 3) * size.height
        val r = 9f + rnd(seed + i * 7) * 23f
        val ph = rnd(seed + i * 5) * 2.5f
        val a = 0.04f + 0.28f * (0.5f + 0.5f * sin(t * 0.9f + ph))
        drawCircle(Color(cols[i % cols.size]).copy(alpha = a), radius = r, center = Offset(x, y))
    }
}

private fun DrawScope.drawRain(t: Float, seed: Int) {
    for (i in 0 until 46) {
        val x = rnd(seed + i) * size.width
        val d = rnd(seed + i * 7)
        val dur = 0.65f + rnd(seed + i * 5) * 0.5f
        val p = ((t / dur) + d) % 1f
        val y = -40f + p * (size.height + 80f)
        drawRect(
            color = Color(0x99DCEBFF),
            topLeft = Offset(x, y),
            size = Size(1.5f, 26f),
        )
    }
}

private fun DrawScope.drawFalling(
    t: Float,
    seed: Int,
    n: Int,
    color: Color,
    speed: Float,
    drift: Float,
    sMin: Float,
    sMax: Float,
    glyph: String?,
) {
    for (i in 0 until n) {
        val x = rnd(seed + i) * size.width
        val s = sMin + rnd(seed + i * 3) * (sMax - sMin)
        val d = rnd(seed + i * 7)
        val dur = (speed * (0.7f + rnd(seed + i * 5) * 0.8f)) / 1000f
        val dr = (rnd(seed + i * 11) - 0.5f) * drift
        val p = ((t / dur) + d) % 1f
        val y = -30f + p * (size.height + 60f)
        val alpha = when {
            p < 0.08f -> p / 0.08f
            p > 0.9f -> (1f - p) / 0.1f
            else -> 1f
        }
        drawCircle(color.copy(alpha = color.alpha * alpha), radius = s / 2f, center = Offset(x + dr * p, y))
    }
}

private fun DrawScope.drawTwinkle(t: Float, seed: Int, n: Int, color: Color, sMin: Float, sMax: Float) {
    for (i in 0 until n) {
        val x = rnd(seed + i) * size.width * 0.94f
        val y = rnd(seed + i * 3) * size.height * 0.88f
        val s = sMin + rnd(seed + i * 9) * (sMax - sMin)
        val d = rnd(seed + i * 5) * 2f
        val dur = 0.9f + rnd(seed + i * 13) * 1.4f
        val ph = ((t / dur) + d) % 2f
        val a = if (ph < 1f) ph else 2f - ph
        drawCircle(color.copy(alpha = color.alpha * a.coerceIn(0f, 1f)), radius = s / 3f, center = Offset(x, y))
    }
}
