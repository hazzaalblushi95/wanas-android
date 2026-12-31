package app.wanas.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * انفجار التفاعل — نسخة Compose من `rn/components/reaction-burst-reanimated.tsx`.
 *
 * كل تفاعل من التسعة له شكل وحركة وعدد وألوان ومسافة ومدة بنفس أرقام RN بالحرف.
 * أرقام [BurstConfig] هي نفس أرقام RN (نقاط/dp)، وبتتحول لبكسل بالكثافة جوه الرسم —
 * عشان الحجم والمسافة يطلعوا نفس اللي بيشوفه المستخدم في RN مش أصغر.
 *
 * الحركة كلها جوه Compose (بدون JS thread زي RN): كل جزيء بيبدأ بعد `stagger * رقمه`
 * وبيمشي `duration` كاملة بنفس المنحنيات (easeOutCubic / easeOutQuad) ونفس توقفات الشفافية.
 * ومع «تقليل الحركة» بتتحول لنقطة ناعمة واحدة بتختفي في ~٢٦٠ms — نفس بديل RN.
 */
enum class BurstShape { Heart, Star, Petal, Drop, Dot, Ray, Ring, Spark }

enum class BurstMotion { Burst, Rise, Fall, Bounce, Ripple, Swirl, Drift }

/** أرقام RN زي ما هي: المسافة والحجم بالنقاط (dp) والمدة والتأخير بالمللي ثانية. */
data class BurstConfig(
    val shape: BurstShape,
    val motion: BurstMotion,
    val colors: List<Color>,
    val count: Int,
    val distance: Float,
    val size: Float,
    val duration: Int,
    val stagger: Int,
)

object ReactionBursts {

    private fun c(hex: Long) = Color(hex)

    /** نفس جدول `BURSTS` في RN — نوع التفاعل ← الوصفة. */
    val ALL: Map<String, BurstConfig> = mapOf(
        "أحببته" to BurstConfig(
            BurstShape.Heart, BurstMotion.Rise,
            listOf(c(0xFFFF4D6D), c(0xFFFF758F), c(0xFFE5254B)),
            count = 7, distance = 100f, size = 15f, duration = 780, stagger = 55,
        ),
        "مبهر" to BurstConfig(
            BurstShape.Star, BurstMotion.Burst,
            listOf(c(0xFFFFD66B), c(0xFFB98CFF), c(0xFFFFF3C4)),
            count = 10, distance = 84f, size = 14f, duration = 640, stagger = 18,
        ),
        "ورود" to BurstConfig(
            BurstShape.Petal, BurstMotion.Fall,
            listOf(c(0xFFF2709C), c(0xFFFF9D6C), c(0xFFB58CF0)),
            count = 9, distance = 96f, size = 12f, duration = 920, stagger = 45,
        ),
        "أبكاني" to BurstConfig(
            BurstShape.Drop, BurstMotion.Fall,
            listOf(c(0xFF6FA8FF), c(0xFF3B63E0), c(0xFF9CC3FF)),
            count = 7, distance = 104f, size = 11f, duration = 1000, stagger = 60,
        ),
        "سخسخني" to BurstConfig(
            BurstShape.Dot, BurstMotion.Bounce,
            listOf(c(0xFFFFB02E), c(0xFFFFD84D), c(0xFFFF8A3D)),
            count = 8, distance = 80f, size = 10f, duration = 780, stagger = 30,
        ),
        "أدعمه" to BurstConfig(
            BurstShape.Ray, BurstMotion.Burst,
            listOf(c(0xFF2FB36D), c(0xFF7FE0A8), c(0xFF1F8A52)),
            count = 10, distance = 66f, size = 6f, duration = 560, stagger = 14,
        ),
        "أثر فيّ" to BurstConfig(
            BurstShape.Ring, BurstMotion.Ripple,
            listOf(c(0xFF5FD0D0), c(0xFF8FE5E5), c(0xFF3BB0B0)),
            count = 3, distance = 0f, size = 20f, duration = 760, stagger = 160,
        ),
        "ونسّتني" to BurstConfig(
            BurstShape.Spark, BurstMotion.Swirl,
            listOf(c(0xFFF2C85B), c(0xFFE9A93D), c(0xFFFFE08A)),
            count = 7, distance = 88f, size = 9f, duration = 880, stagger = 45,
        ),
        "لا أوافقك الرأي" to BurstConfig(
            BurstShape.Dot, BurstMotion.Drift,
            listOf(c(0xFF9A9AAE), c(0xFFC4C4D0), c(0xFF74748A)),
            count = 6, distance = 62f, size = 9f, duration = 620, stagger = 32,
        ),
    )

    fun of(type: String): BurstConfig = ALL[type] ?: ALL.getValue("أحببته")

    /**
     * نفس حساب RN: `max(i * stagger + duration) + 60` — آخر جزيء بيخلص بعده ٦٠ms
     * وبعدها بينادي onDone.
     */
    fun totalMs(config: BurstConfig): Int =
        (config.count - 1) * config.stagger + config.duration + TOTAL_OFFSET_MS

    /** مدة الهالة (وميض نقطة اللمس) في RN. */
    const val HALO_MS = 260

    /** مدة نسخة «تقليل الحركة» في RN. */
    const val REDUCED_MS = 260

    /** مدة النقطة الناعمة نفسها (`CalmBurst` في RN). */
    const val CALM_MS = 240

    /** آخر جزيء بيخلص وبعده ٦٠ms قبل `onDone` (زي `+ 60` في RN). */
    const val TOTAL_OFFSET_MS = 60

    // أرقام `Particle` في RN — مكشوفة عشان الاختبار يقارنها بالملف بدل ما تتكتب بالإيد.
    const val LANE_MUL_BOUNCE = 3.2f
    const val LANE_MUL_DRIFT = 2.0f
    const val LANE_MUL_DEFAULT = 1.75f
    const val SPIN_BASE = 90f
    const val SPIN_STEP = 70f
    const val LAUNCH_MIN = 0.14f
    const val LAUNCH_SPAN = 0.72f
}

private fun easeOutCubic(p: Float) = 1f - (1f - p) * (1f - p) * (1f - p)
private fun easeOutQuad(p: Float) = 1f - (1f - p) * (1f - p)

private fun lerpStop(p: Float, stops: FloatArray, values: FloatArray): Float {
    if (p <= stops.first()) return values.first()
    for (i in 1 until stops.size) {
        if (p <= stops[i]) {
            val span = stops[i] - stops[i - 1]
            val t = if (span <= 0f) 1f else (p - stops[i - 1]) / span
            return values[i - 1] + (values[i] - values[i - 1]) * t
        }
    }
    return values.last()
}

/** نقطة واحدة ناعمة لما «تقليل الحركة» مفتوح — نفس `CalmBurst` في RN. */
@Composable
fun ReactionBurstReduced(type: String, modifier: Modifier = Modifier) {
    val config = ReactionBursts.of(type)
    val t = remember(type) { Animatable(0f) }
    LaunchedEffect(type) {
        t.animateTo(1f, tween(durationMillis = ReactionBursts.CALM_MS, easing = LinearEasing))
    }
    Box(modifier.fillMaxSize().testTag("reaction-burst-reduced").semantics {
        contentDescription = "انفجار تفاعل مخفّف"
    }) {
        Canvas(Modifier.fillMaxSize()) {
            val p = t.value
            // RN: opacity interpolate(p, [0, 0.35, 1], [0, 0.85, 0]) · size * 1.4 · شكل نقطة
            val alpha = lerpStop(p, floatArrayOf(0f, 0.35f, 1f), floatArrayOf(0f, 0.85f, 0f))
            if (alpha > 0.01f) {
                drawShape(
                    BurstShape.Dot,
                    Offset(size.width / 2f, size.height / 2f),
                    config.size * 1.4f * density,
                    config.colors.first().copy(alpha = alpha),
                )
            }
        }
    }
}

/**
 * الانفجار الكامل. [x]/[y] نقطة اللمس بالبكسل في نفس إحداثيات الحاوية (زي ما RN بياخدها
 * من حدث اللمس).
 */
@Composable
fun ReactionBurst(
    type: String,
    x: Float,
    y: Float,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    onDone: () -> Unit = {},
) {
    if (reducedMotion) {
        ReactionBurstReduced(type, modifier)
        LaunchedEffect(type) {
            kotlinx.coroutines.delay(ReactionBursts.REDUCED_MS.toLong())
            onDone()
        }
        return
    }
    val config = ReactionBursts.of(type)
    val total = ReactionBursts.totalMs(config)
    val elapsed = remember(type) { Animatable(0f) }
    val halo = remember(type) { Animatable(0f) }
    LaunchedEffect(type) {
        halo.animateTo(1f, tween(durationMillis = ReactionBursts.HALO_MS, easing = LinearEasing))
    }
    LaunchedEffect(type) {
        elapsed.animateTo(total.toFloat(), tween(durationMillis = total, easing = LinearEasing))
        onDone()
    }
    val ms = elapsed.value
    val haloP = halo.value
    Box(modifier.fillMaxSize().testTag("reaction-burst").semantics {
        contentDescription = "انفجار تفاعل " + type
    }) {
        Canvas(Modifier.fillMaxSize()) {
            drawHalo(config, haloP, Offset(x, y))
            for (i in 0 until config.count) {
                drawParticle(config, i, ms, Offset(x, y))
            }
        }
    }
}

/** وميض ناعم عند نقطة اللمس — `Halo` في RN: دائرة 22dp بتبدأ 0.5 وبتكبر لـ2.1 وبتختفي. */
private fun DrawScope.drawHalo(config: BurstConfig, p: Float, origin: Offset) {
    val alpha = lerpStop(p, floatArrayOf(0f, 0.25f, 1f), floatArrayOf(0.35f, 0.22f, 0f))
    if (alpha <= 0.005f) return
    val scale = 0.5f + (2.1f - 0.5f) * p
    val r = 11f * density * scale
    drawCircle(config.colors.first().copy(alpha = alpha * 0.5f), radius = r, center = origin)
}

private fun DrawScope.drawParticle(config: BurstConfig, index: Int, elapsedMs: Float, origin: Offset) {
    // RN: withDelay(i * stagger, withTiming(1, duration)) — كل جزيء بيمشي مدته كاملة.
    val p = ((elapsedMs - index * config.stagger) / config.duration.toFloat()).coerceIn(0f, 1f)
    if (p <= 0f) return

    val motion = config.motion
    val distance = config.distance.dp.toPx()
    val size = config.size.dp.toPx()
    val angle = (Math.PI * 2.0 * index / config.count).toFloat() + (index % 3) * 0.21f
    val laneMul = when (motion) {
        BurstMotion.Bounce -> ReactionBursts.LANE_MUL_BOUNCE
        BurstMotion.Drift -> ReactionBursts.LANE_MUL_DRIFT
        else -> ReactionBursts.LANE_MUL_DEFAULT
    }
    val lane = (index - (config.count - 1) / 2f) * size * laneMul
    val spin = (if (index % 2 == 1) 1 else -1) * (ReactionBursts.SPIN_BASE + (index % 3) * ReactionBursts.SPIN_STEP)
    val launch = Math.PI * (ReactionBursts.LAUNCH_MIN + ReactionBursts.LAUNCH_SPAN * (index / max(1, config.count - 1).toFloat()))

    var tx = 0f
    var ty = 0f
    var scale = 1f
    var scaleX = 1f
    var scaleY = 1f
    var rotateDeg = 0f
    var opacity = 1f

    when (motion) {
        BurstMotion.Burst -> {
            tx = cos(angle) * distance * easeOutCubic(p)
            ty = sin(angle) * distance * easeOutCubic(p)
            scale = 0.35f + 0.78f * easeOutCubic(p)
            rotateDeg = angle * 180f / Math.PI.toFloat() + 90f + spin * easeOutCubic(p)
            opacity = lerpStop(p, floatArrayOf(0f, 0.08f, 0.72f, 1f), floatArrayOf(0f, 1f, 0.85f, 0f))
        }
        BurstMotion.Rise -> {
            ty = -distance * easeOutQuad(p) - (index % 3) * 12f * density
            tx = lane * 0.7f + sin(p * Math.PI.toFloat() * 1.15f + index * 0.8f) * (6f + (index % 4) * 2.5f) * density
            scale = (0.55f + 0.5f * easeOutCubic(p)) * (1f - 0.18f * p)
            rotateDeg = (if (index % 2 == 1) 1 else -1) * 16f * p
            opacity = lerpStop(p, floatArrayOf(0f, 0.12f, 0.78f, 1f), floatArrayOf(0f, 1f, 0.9f, 0f))
        }
        BurstMotion.Fall -> {
            tx = cos(launch.toFloat()) * distance * 0.52f * easeOutCubic(p) + lane * 0.22f * p
            ty = -sin(launch.toFloat()) * distance * 0.5f * easeOutCubic(p) + distance * 0.95f * p * p
            scale = 0.55f + 0.45f * easeOutQuad(p)
            rotateDeg = spin * 1.6f * p
            opacity = lerpStop(p, floatArrayOf(0f, 0.1f, 0.82f, 1f), floatArrayOf(0f, 1f, 0.9f, 0f))
        }
        BurstMotion.Bounce -> {
            val hop = abs(sin(p * Math.PI.toFloat() * 2f))
            val height = max(24f * density, distance * 0.5f) * (0.65f + 0.35f * ((index % 3) / 2f))
            ty = -height * hop * (1f - 0.3f * p)
            tx = lane * 0.9f * p
            scaleY = 0.84f + 0.34f * hop
            scaleX = 1.06f - 0.16f * hop
            opacity = lerpStop(p, floatArrayOf(0f, 0.06f, 0.84f, 1f), floatArrayOf(0f, 1f, 1f, 0f))
        }
        BurstMotion.Ripple -> {
            scale = 0.3f + 1.35f * easeOutQuad(p)
            opacity = (1f - p) * if (index == 0) 0.85f else if (index == 1) 0.36f else 0.24f
        }
        BurstMotion.Swirl -> {
            val spinAngle = angle + p * 2.3f
            val r = distance * (0.3f + 0.7f * easeOutQuad(p))
            tx = cos(spinAngle) * r
            ty = sin(spinAngle) * r * 0.72f - 12f * density * p
            scale = 0.45f + 0.65f * easeOutQuad(p)
            rotateDeg = spin * 2f * p
            opacity = lerpStop(p, floatArrayOf(0f, 0.12f, 0.78f, 1f), floatArrayOf(0f, 1f, 0.85f, 0f))
        }
        BurstMotion.Drift -> {
            tx = lane * 0.9f + (if (index % 2 == 1) 1 else -1) * 10f * density * easeOutCubic(p)
            ty = (index % 3 - 1) * 7f * density + 8f * density * p -
                5f * density * sin(Math.PI.toFloat() * p)
            scale = 0.95f - 0.3f * p
            opacity = lerpStop(p, floatArrayOf(0f, 0.1f, 0.72f, 1f), floatArrayOf(0f, 1f, 0.8f, 0f))
        }
    }

    val color = config.colors[index % config.colors.size].copy(alpha = opacity.coerceIn(0f, 1f))
    val at = Offset(origin.x + tx, origin.y + ty)
    rotate(rotateDeg, pivot = at) {
        scale(scale * scaleX, scale * scaleY, pivot = at) {
            drawShape(config.shape, at, size, color)
        }
    }
}

/** الشكل في مربع 24×24 زي `Shape` في RN. */
private fun DrawScope.drawShape(shape: BurstShape, at: Offset, size: Float, color: Color) {
    val half = size / 2f
    when (shape) {
        BurstShape.Dot -> drawCircle(color, radius = half * 0.7833f, center = at)
        BurstShape.Ring -> drawCircle(color, radius = half * 0.8f, center = at, style = Stroke(width = size * 0.1083f))
        BurstShape.Ray -> drawRoundRect(
            color = color,
            topLeft = Offset(at.x - size * 0.0667f, at.y - size * 0.45f),
            size = Size(size * 0.1333f, size * 0.9f),
            cornerRadius = CornerRadius(size * 0.0667f),
        )
        BurstShape.Petal -> drawOval(
            color = color,
            topLeft = Offset(at.x - size * 0.225f, at.y - size * 0.4417f),
            size = Size(size * 0.45f, size * 0.8833f),
        )
        BurstShape.Heart -> drawPath(heartPath(at, size), color)
        BurstShape.Star -> drawPath(starPath(at, size), color)
        BurstShape.Drop -> drawPath(dropPath(at, size), color)
        BurstShape.Spark -> drawPath(diamondPath(at, size), color)
    }
}

private fun heartPath(at: Offset, size: Float): Path {
    val s = size / 24f
    fun px(x: Float) = at.x + (x - 12f) * s
    fun py(y: Float) = at.y + (y - 12f) * s
    return Path().apply {
        moveTo(px(12f), py(21.35f))
        lineTo(px(10.55f), py(20.03f))
        cubicTo(px(5.4f), py(15.36f), px(2f), py(12.28f), px(2f), py(8.5f))
        cubicTo(px(2f), py(5.42f), px(4.42f), py(3f), px(7.5f), py(3f))
        cubicTo(px(9.24f), py(3f), px(10.91f), py(3.81f), px(12f), py(5.09f))
        cubicTo(px(13.09f), py(3.81f), px(14.76f), py(3f), px(16.5f), py(3f))
        cubicTo(px(19.58f), py(3f), px(22f), py(5.42f), px(22f), py(8.5f))
        cubicTo(px(22f), py(12.28f), px(18.6f), py(15.36f), px(13.45f), py(20.03f))
        close()
    }
}

private fun starPath(at: Offset, size: Float): Path {
    val s = size / 24f
    fun px(x: Float) = at.x + (x - 12f) * s
    fun py(y: Float) = at.y + (y - 12f) * s
    return Path().apply {
        moveTo(px(12f), py(1.6f))
        lineTo(px(14.35f), py(9.65f))
        lineTo(px(22.4f), py(12f))
        lineTo(px(14.35f), py(14.35f))
        lineTo(px(12f), py(22.4f))
        lineTo(px(9.65f), py(14.35f))
        lineTo(px(1.6f), py(12f))
        lineTo(px(9.65f), py(9.65f))
        close()
    }
}

private fun dropPath(at: Offset, size: Float): Path {
    val s = size / 24f
    fun px(x: Float) = at.x + (x - 12f) * s
    fun py(y: Float) = at.y + (y - 12f) * s
    return Path().apply {
        moveTo(px(12f), py(1.8f))
        cubicTo(px(15.6f), py(7f), px(18.2f), py(10.4f), px(18.2f), py(13.6f))
        cubicTo(px(18.2f), py(17f), px(15.4f), py(19.8f), px(12f), py(19.8f))
        cubicTo(px(8.6f), py(19.8f), px(5.8f), py(17f), px(5.8f), py(13.6f))
        cubicTo(px(5.8f), py(10.4f), px(8.4f), py(7f), px(12f), py(1.8f))
        close()
    }
}

private fun diamondPath(at: Offset, size: Float): Path {
    // RN: M12 2.2 l9.8 9.8 -9.8 9.8 -9.8 -9.8z — المعيّن 19.6 من 24 مش المربع كله
    val s = size / 24f
    fun px(x: Float) = at.x + (x - 12f) * s
    fun py(y: Float) = at.y + (y - 12f) * s
    return Path().apply {
        moveTo(px(12f), py(2.2f))
        lineTo(px(21.8f), py(12f))
        lineTo(px(12f), py(21.8f))
        lineTo(px(2.2f), py(12f))
        close()
    }
}
