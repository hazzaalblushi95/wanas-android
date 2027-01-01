package app.wanas.data

import android.graphics.Bitmap
import android.graphics.Matrix

/**
 * حساب القص بتاع محرّر الصورة (بند ٤٨) — نفس معادلات `components/image-cropper.tsx` بالحرف،
 * بس مفصولة عن الواجهة عشان تتقاس بالأرقام من غير شاشة.
 */
object ImageCrop {
    /** مقاس المخرج النهائي زي RN: دايرة ١٠٨٠، غلاف ١٩٢٠. */
    const val AVATAR_TARGET = 1080
    const val COVER_TARGET = 1920

    /** أصغر تكبير بيغطي الإطار بالكامل. */
    fun minScale(frameW: Float, frameH: Float, imgW: Float, imgH: Float): Float =
        maxOf(frameW / imgW, frameH / imgH)

    data class Offset(val x: Float, val y: Float)

    /** حدود السحب: الصورة مبتسيبش فراغ جوه الإطار. */
    fun clamp(
        scale: Float,
        x: Float,
        y: Float,
        imgW: Float,
        imgH: Float,
        frameW: Float,
        frameH: Float,
    ): Offset {
        val maxX = maxOf(0f, (imgW * scale - frameW) / 2f)
        val maxY = maxOf(0f, (imgH * scale - frameH) / 2f)
        return Offset(x.coerceIn(-maxX, maxX), y.coerceIn(-maxY, maxY))
    }

    /** نسبة التكبير المعروضة (١٠٠٪ = أصغر تكبير). */
    fun zoomPercent(scale: Float, min: Float): Int {
        val m = if (min <= 0f) 1f else min
        return Math.round(scale / m * 100f).toInt()
    }

    /** أقصى تكبير = ٨× الأصغر، زي `min * 8` في RN. */
    fun maxScale(min: Float): Float = min * 8f

    data class Rect(val x: Int, val y: Int, val w: Int, val h: Int)

    /** مستطيل القص في إحداثيات الصورة الأصلية. */
    fun cropRect(
        scale: Float,
        x: Float,
        y: Float,
        imgW: Int,
        imgH: Int,
        frameW: Float,
        frameH: Float,
    ): Rect {
        val cw = frameW / scale
        val ch = frameH / scale
        val ox = maxOf(0f, minOf(imgW - cw, imgW / 2f - cw / 2f - x / scale))
        val oy = maxOf(0f, minOf(imgH - ch, imgH / 2f - ch / 2f - y / scale))
        return Rect(Math.round(ox), Math.round(oy), Math.round(cw), Math.round(ch))
    }

    /** عرض المخرج: مبنكبّرش فوق دقة الأصل. */
    fun outputWidth(cropW: Int, target: Int): Int = minOf(cropW, target)

    fun targetFor(shape: String): Int = if (shape == "circle") AVATAR_TARGET else COVER_TARGET

    /** دوران ٩٠° زي زرار التدوير في RN. */
    fun rotate90(src: Bitmap): Bitmap {
        val m = Matrix().apply { postRotate(90f) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
    }

    /** القص + التصغير لعرض المخرج. */
    fun crop(src: Bitmap, rect: Rect, outWidth: Int): Bitmap {
        val x = rect.x.coerceIn(0, maxOf(0, src.width - 1))
        val y = rect.y.coerceIn(0, maxOf(0, src.height - 1))
        val w = rect.w.coerceIn(1, maxOf(1, src.width - x))
        val h = rect.h.coerceIn(1, maxOf(1, src.height - y))
        val cut = Bitmap.createBitmap(src, x, y, w, h)
        if (outWidth >= cut.width) return cut
        val scale = outWidth.toFloat() / cut.width.toFloat()
        return Bitmap.createScaledBitmap(cut, outWidth, maxOf(1, Math.round(cut.height * scale).toInt()), true)
    }
}
