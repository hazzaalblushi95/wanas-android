package app.wanas.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * تكبير ميديا المنشور — نسخة Compose من `ZoomPage` في `rn/components/post-carousel.tsx`.
 *
 * نفس أرقام RN بالحرف: التكبير بين ١ و٥ · الضغطة المزدوجة بتوصل لـ2.5 · لو التكبير رجع
 * لـ≤1.02 بترجع لمكانها · التحريك بالإصبع شغال بس وهي مكبّرة · وكل رجوع/تبديل بأنيميشن
 * ٣٠٠ms بمنحنى withTiming الافتراضي في RN.
 */
const val ZOOM_MIN = 1f
const val ZOOM_MAX = 5f
const val ZOOM_DOUBLE_TAP = 2.5f
const val ZOOM_SETTLE_AT = 1.02f
const val ZOOM_TOGGLE_AT = 1.05f

/** مدة withTiming الافتراضية في Reanimated ومنحناها (Easing.inOut(Easing.quad)). */
const val RN_TIMING_MS = 300
val RnTiming: androidx.compose.animation.core.TweenSpec<Float> =
    tween(RN_TIMING_MS, easing = CubicBezierEasing(0.455f, 0.03f, 0.515f, 0.955f))

/** حالة التكبير — بتتقرأ من الاختبار زي ما هي، ومفيش فيها أي منطق رسم. */
@Stable
class ZoomState {
    var scale by mutableStateOf(ZOOM_MIN)
        internal set
    var tx by mutableStateOf(0f)
        internal set
    var ty by mutableStateOf(0f)
        internal set

    /** التكبير المحفوظ عند بداية اللمس — زي `saved` في RN. */
    internal var saved = ZOOM_MIN

    internal fun animateScale(scope: CoroutineScope, target: Float) {
        scope.launch { animate(scale, target, animationSpec = RnTiming) { v, _ -> scale = v } }
    }

    internal fun animateTx(scope: CoroutineScope, target: Float) {
        scope.launch { animate(tx, target, animationSpec = RnTiming) { v, _ -> tx = v } }
    }

    internal fun animateTy(scope: CoroutineScope, target: Float) {
        scope.launch { animate(ty, target, animationSpec = RnTiming) { v, _ -> ty = v } }
    }

    /** `reset` في RN: رجوع للتكبير ١ ومكان ٠. */
    fun reset(scope: CoroutineScope) {
        saved = ZOOM_MIN
        animateScale(scope, ZOOM_MIN)
        animateTx(scope, 0f)
        animateTy(scope, 0f)
    }

    /** `toggle` في RN: ضغطة مزدوجة — 2.5 لو مش مكبّر، ورجوع لو مكبّر. */
    fun toggle(scope: CoroutineScope) {
        if (scale > ZOOM_TOGGLE_AT) {
            reset(scope)
        } else {
            saved = ZOOM_DOUBLE_TAP
            animateScale(scope, ZOOM_DOUBLE_TAP)
        }
    }
}

@Composable
fun rememberZoomState(): ZoomState = remember { ZoomState() }

/**
 * غلاف بيدّي [content] التكبير بالإصبعين والضغطة المزدوجة والتحريك.
 * الحاوية بتقص اللي يطلع برّاها (`clipToBounds`) زي `overflow: hidden`.
 */
@Composable
fun Zoomable(
    state: ZoomState,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()
    var settleJob by remember { mutableStateOf<Job?>(null) }
    Box(
        modifier
            .clipToBounds()
            .pointerInput(state) {
                // detectTransformGestures بيستقبل الـdown حتى لو معالج الضغطات كله،
                // فالإيماءة والضغطة المزدوجة بيشتغلوا على نفس الحاوية.
                detectTransformGestures { _, pan, zoom, _ ->
                    if (zoom != 1f) {
                        state.scale = (state.scale * zoom).coerceIn(ZOOM_MIN, ZOOM_MAX)
                    }
                    if (state.scale > ZOOM_SETTLE_AT) {
                        state.tx += pan.x
                        state.ty += pan.y
                    }
                    // RN بيرجّعها في نهاية اللمس؛ هنا بعد ما الإصبع يثبت ٨٠ms
                    settleJob?.cancel()
                    settleJob = scope.launch {
                        delay(80)
                        if (state.scale <= ZOOM_SETTLE_AT) state.reset(scope)
                    }
                }
            }
            .pointerInput(state) {
                detectTapGestures(onDoubleTap = { state.toggle(scope) })
            }
            .testTag("zoomable"),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = state.scale
                    scaleY = state.scale
                    translationX = state.tx
                    translationY = state.ty
                }
                .testTag("zoomable-content"),
            content = content,
        )
    }
}
