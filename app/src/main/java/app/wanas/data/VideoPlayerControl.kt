package app.wanas.data

import androidx.media3.common.Player

/**
 * خيارات المشغّل بتتطبّق على ExoPlayer نفسه — مش بتتحفظ في إعداد وتتنسى.
 *
 * ده اللي الاختبار بيقيسه: بعد كل تغيير، بنقرا القيمة من البلاير نفسه
 * (`player.volume` · `player.playbackParameters.speed` · `player.repeatMode`)
 * مش من الـstate بتاعة الواجهة.
 */
object VideoPlayerControl {

    /** كتم · سرعة · تكرار — كلهم على البلاير الحقيقي. */
    fun apply(player: Player, muted: Boolean, speed: Float, loop: Boolean) {
        player.volume = if (muted) 0f else 1f
        player.setPlaybackSpeed(speed)
        player.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    /**
     * موفّر البيانات بيجبر الأخف المتاح (480 → 720 → الأصل).
     * الأصل **مبيتضغطش أبدًا** — بنختار نسخة موجودة، ولو مفيش نسخ بنشغّل الأصل زي ما هو.
     */
    fun pickFor(
        dataSaver: Boolean,
        original: String?,
        renditions: VideoRenditions?,
        choice: VideoQualityChoice,
        cellular: Boolean,
    ): String? = if (dataSaver) {
        VideoQuality.pick(original, renditions, VideoQualityChoice.P480, cellular)
    } else {
        VideoQuality.pick(original, renditions, choice, cellular)
    }

    /**
     * «التالي تلقائي» — زي `setEndedHandler` في RN: لما الفيديو يخلص، بنروح للي بعده.
     * بيرجّع رقم الصفحة الجديدة، أو null لو «التالي» مقفول أو إحنا في آخر فيديو.
     */
    fun nextPage(current: Int, total: Int, autoNext: Boolean): Int? {
        if (!autoNext) return null
        if (total <= 0) return null
        if (current < 0 || current >= total - 1) return null
        return current + 1
    }

    /** مؤقّت النوم: الدقيقة اللي البلاير يقف عندها. صفر = مفيش مؤقّت. */
    fun sleepStopAtMillis(minutes: Int, nowMillis: Long): Long? =
        if (minutes <= 0) null else nowMillis + minutes * 60_000L

    /**
     * ±١٠ ثواني: الهدف محسوب ومحكوم بالمدى — مفيش رقم سالب ولا بعد نهاية الفيديو.
     * RN بيستخدم `skip(±10)` على نفس البلاير، فالحساب هنا لازم يطابق.
     */
    fun skipTarget(positionMs: Long, deltaMs: Long, durationMs: Long): Long {
        val raw = positionMs + deltaMs
        if (durationMs <= 0L) return raw.coerceAtLeast(0L)
        return raw.coerceIn(0L, durationMs)
    }

    /** ضغطة على شريط التقدم → موضع بالملي ثانية (زي `seekTo(x / barWidth)` في RN). */
    fun seekFromFraction(fraction: Float, durationMs: Long): Long {
        if (durationMs <= 0L) return 0L
        return (fraction.coerceIn(0f, 1f) * durationMs.toFloat()).toLong()
    }
}
