package app.wanas.data

/**
 * بند ٣٠: هندسة مشغّل اللقطات — `rn/components/clip-geometry.ts` بالحرف.
 *
 * الدوال صافية عشان تتقاس: صندوق الريل، قرار السحب، ومدة إكمال الحركة.
 */
object ClipGeometry {

    const val TAG = "WanasClipPlayer"

    /** أقصى ارتفاع للميديا = ٧٨٪ من الشاشة، وعمره ما يعدّي نسبة ٩:١٦. */
    const val REEL_MAX_HEIGHT_RATIO = 0.78

    data class Box(val width: Double, val height: Double)

    fun reelBox(screenW: Double, screenH: Double, portrait: Boolean): Box {
        val width = if (portrait) screenW else minOf(screenW, (screenH * 16) / 9)
        val height = if (portrait) minOf(screenH * REEL_MAX_HEIGHT_RATIO, (width * 16) / 9) else (width * 9) / 16
        return Box(width, height)
    }

    enum class Swipe { Next, Prev, Stay }

    /** قرار السحب: مسافة أكبر من ١٨٪ من الارتفاع (حد أدنى ٥٥) أو سرعة كفاية (٠٫٥٥). */
    fun swipeDecision(dy: Double, vy: Double, h: Double): Swipe {
        val dist = maxOf(55.0, h * 0.18)
        if (dy < -dist || vy < -0.55) return Swipe.Next
        if (dy > dist || vy > 0.55) return Swipe.Prev
        return Swipe.Stay
    }

    /** مدة إكمال الحركة: على قد المسافة المتبقية وسرعة الصباع، بين ١٤٠ و٣٢٠ مللي. */
    fun releaseDuration(h: Double, dy: Double, vy: Double): Int {
        val remaining = maxOf(0.0, h - kotlin.math.abs(dy))
        val speed = maxOf(kotlin.math.abs(vy), 0.9)
        val ms = remaining / speed
        return Math.round(minOf(320.0, maxOf(140.0, ms))).toInt()
    }
}
