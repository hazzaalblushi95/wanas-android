package app.wanas.data

/**
 * بند ٣٠: حالة واجهة مشغّل اللقطات — نفس قواعد `rn/components/clip-player.tsx`:
 * ضغطة = تشغيل/إيقاف · ضغطة مطوّلة = وضع الصفاء · ملء الشاشة بيخفّي الأزرار وبيرجّعها بلمسة ·
 * السرعة بتلف ١ → ١٫٥ → ٢ → ٠٫٥ · شريط التقدم والـ±١٠ ثواني.
 */
object ClipChrome {

    data class State(
        val playing: Boolean = true,
        val muted: Boolean = false,
        val speed: Float = 1f,
        val portrait: Boolean = true,
        val immersive: Boolean = false,
        val purity: Boolean = false,
        val chromePeek: Boolean = false,
        val ccOn: Boolean = false,
        val posMs: Long = 0L,
        val durMs: Long = 0L,
    )

    /** `showChrome = purity ? false : !immersive || chromePeek` */
    fun showChrome(s: State): Boolean = !s.purity && (!s.immersive || s.chromePeek)

    /** `cycleSpeed`: 1 → 1.5 → 2 → 0.5 → 1 */
    fun cycleSpeed(speed: Float): Float = when (speed) {
        1f -> 1.5f
        1.5f -> 2f
        2f -> 0.5f
        else -> 1f
    }

    fun toggleImmersive(s: State): State = s.copy(immersive = !s.immersive, chromePeek = false)

    /** ضغطة على الفيديو: صفاء → اخرج · ملء شاشة → أظهر/اخفي الأزرار · غير كده → تشغيل/إيقاف */
    fun tap(s: State): State = when {
        s.purity -> s.copy(purity = false)
        s.immersive && !s.chromePeek -> s.copy(chromePeek = true)
        s.immersive && s.chromePeek -> s.copy(chromePeek = false)
        else -> s.copy(playing = !s.playing)
    }

    fun startPurity(s: State): State = s.copy(purity = true)

    /** ±١٠ ثواني محصورة بين الصفر والمدة */
    fun skip(posMs: Long, durMs: Long, deltaMs: Long): Long {
        val upper = if (durMs > 0) durMs else Long.MAX_VALUE
        return (posMs + deltaMs).coerceIn(0L, upper)
    }

    /** نسبة التقدم للشريط */
    fun seekRatio(posMs: Long, durMs: Long): Float =
        if (durMs <= 0) 0f else (posMs.toFloat() / durMs).coerceIn(0f, 1f)

    /** موضع اللمس على الشريط → زمن */
    fun seekTo(durMs: Long, ratio: Float): Long =
        if (durMs <= 0) 0L else (durMs * ratio.coerceIn(0f, 1f)).toLong()

    /** `00:00` زي `fmt` في RN */
    fun fmt(seconds: Double): String {
        val total = maxOf(0.0, Math.floor(if (seconds.isNaN()) 0.0 else seconds)).toInt()
        val m = total / 60
        val s = total % 60
        return m.toString().padStart(2, '0') + ":" + s.toString().padStart(2, '0')
    }
}
