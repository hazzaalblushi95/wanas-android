package app.wanas.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/**
 * خلفية متدرّجة — نسخة Compose من `rn/components/gradient-box.tsx` (`GradientFill`).
 *
 * RN بيحسب اتجاه التدرّج من زاوية: `x2 = 0.5 + sin(a)/2` و`y2 = 0.5 - cos(a)/2` و`x1 = 1-x2`
 * و`y1 = 1-y2`، والتوقفات متساوية على الألوان. الافتراضي ١٣٥°.
 *
 * الحساب هنا دالة نقية ([gradientEndpoints]) عشان يتقاس بالزاوية، والرسم بيستخدمه بالبكسل
 * اللي متاح من غير ما نفترض مقاس.
 */
data class GradientEndpoints(val x1: Float, val y1: Float, val x2: Float, val y2: Float)

/** نفس معادلات RN بالحرف — الزاوية بالدرجات، والناتج في مدى 0..1. */
fun gradientEndpoints(angleDeg: Float): GradientEndpoints {
    val r = Math.toRadians(angleDeg.toDouble())
    val x2 = (0.5 + Math.sin(r) / 2.0).toFloat()
    val y2 = (0.5 - Math.cos(r) / 2.0).toFloat()
    return GradientEndpoints(x1 = 1f - x2, y1 = 1f - y2, x2 = x2, y2 = y2)
}

/** توقفات RN: `i / max(1, colors-1)` لكل لون. */
fun gradientStops(count: Int): List<Float> =
    (0 until count).map { it / Math.max(1, count - 1).toFloat() }

/**
 * يحط التدرّج كخلفية لأي عنصر. لازم يتحط **جوه** العنصر (زي RN: أول ابن في View بـ
 * overflow hidden و borderRadius).
 */
@Composable
fun GradientFill(
    colors: List<Color>,
    angle: Float = 135f,
    modifier: Modifier = Modifier,
    testTagName: String? = null,
) {
    val e = gradientEndpoints(angle)
    val stops = gradientStops(colors.size)
    var m = modifier
    if (testTagName != null) m = m.testTag(testTagName)
    m = m.semantics { contentDescription = "تدرّج " + angle.toInt() + "°" }
    Box(
        m.drawBehind {
            val brush = Brush.linearGradient(
                colorStops = colors.mapIndexed { i, c -> stops[i] to c }.toTypedArray(),
                start = Offset(e.x1 * size.width, e.y1 * size.height),
                end = Offset(e.x2 * size.width, e.y2 * size.height),
            )
            drawRect(brush)
        },
    )
}
