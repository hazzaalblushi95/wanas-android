package app.wanas.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * هيدر بارالاكس — نسخة Compose من `rn/components/parallax-scroll-view.tsx`.
 *
 * نفس أرقام RN: ارتفاع الهيدر ٢٥٠ + مساحة الأمان فوق، و`interpolate` على مسافة السكرول
 * [-h, 0, h]:
 *  · الترجمة الرأسية [-h/2, 0, 0.75h] — يعني الهيدر بيتحرك أبطأ من المحتوى
 *  · التكبير [2, 1, 1] — لما تسحب لتحت الهيدر بيكبر لضعفين
 */
const val PARALLAX_HEADER_DP = 250f

/** interpolate بنفس سلوك RN الافتراضي (extrapolate = extend: بره المدى بيكمّل بنفس الميل). */
internal fun rnInterpolate(x: Float, inMin: Float, inMax: Float, outMin: Float, outMax: Float): Float {
    if (inMax == inMin) return outMin
    val t = (x - inMin) / (inMax - inMin)
    return outMin + (outMax - outMin) * t
}

/** الترجمة الرأسية للهيدر عند مسافة سكرول [offset] (بالبكسل). */
fun parallaxTranslate(offset: Float, headerPx: Float): Float =
    if (offset <= 0f) {
        rnInterpolate(offset, -headerPx, 0f, -headerPx / 2f, 0f)
    } else {
        rnInterpolate(offset, 0f, headerPx, 0f, headerPx * 0.75f)
    }

/** تكبير الهيدر عند مسافة سكرول [offset]. */
fun parallaxScale(offset: Float, headerPx: Float): Float =
    if (offset <= 0f) rnInterpolate(offset, -headerPx, 0f, 2f, 1f) else 1f

/**
 * [offset] بيتقري جوه الرسم بس (مش في التركيب) عشان السكرول ما يعملش recomposition للهيدر.
 */
@Composable
fun ParallaxHeader(
    offset: () -> Float,
    modifier: Modifier = Modifier,
    headerHeight: Dp = PARALLAX_HEADER_DP.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val headerPx = with(LocalDensity.current) { headerHeight.toPx() }
    Box(
        modifier
            .fillMaxWidth()
            .height(headerHeight)
            .clipToBounds()
            .graphicsLayer {
                val o = offset()
                translationY = parallaxTranslate(o, headerPx)
                val s = parallaxScale(o, headerPx)
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0.5f, 0f)
            }
            .testTag("parallax-header"),
        content = content,
    )
}
