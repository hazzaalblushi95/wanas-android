package app.wanas.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.TextureOverlay
import com.google.common.collect.ImmutableList
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import app.wanas.R
import java.io.File
import kotlin.math.max

/**
 * الختم (واترمارك ونس): لوجو ونس + @حساب صاحب المنشور + سطر نص اختياري، في الركن، بحجم «A».
 * نفس الرسمة بتتحط على الصورة وعلى إطارات الفيديو، فالشكل واحد في الاتنين.
 */
object Watermark {

    private const val TAG = "WanasWatermark"

    /** أقصى عرض للختم كنسبة من عرض الصورة — الباقي هامش. */
    private const val MAX_BOX_RATIO = 0.88f

    private fun logo(ctx: Context): Bitmap? = try {
        BitmapFactory.decodeResource(ctx.resources, R.drawable.wanas_logo)
    } catch (t: Throwable) {
        null
    }

    private fun textPaint(size: Float, bold: Boolean): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = size
        typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
        setShadowLayer(size * 0.10f, 0f, size * 0.03f, Color.argb(140, 0, 0, 0))
    }

    /**
     * يرسم الختم جوه كانفس بمقاس w×h — نفس الدالة للصورة والفيديو.
     * النص مايتقصّش أبدًا: بنصغّر الخط لحد ما الصندوق كله يدخل في المساحة،
     * وعلى الصور الصغيرة الصندوق بيكبر نسبيًا بدل ما النص يتقص أو يتصغّر لدرجة مش تتقرا.
     */
    fun draw(ctx: Context, canvas: Canvas, w: Int, h: Int, handle: String?, custom: String?) {
        if (w <= 0 || h <= 0) return
        val name = if (handle.isNullOrBlank()) "ونس" else "@" + handle
        val sub = custom?.trim().orEmpty()
        val maxBoxW = w * MAX_BOX_RATIO

        var nameSize = w * 0.05f
        var subSize = nameSize * 0.82f
        var pad = nameSize * 0.75f
        var gap = nameSize * 0.35f
        var logoSize = nameSize * 1.7f
        var textW = 0f
        var need = 0f
        var pass = 0
        while (pass < 10) {
            textW = max(
                textPaint(nameSize, true).measureText(name),
                if (sub.isEmpty()) 0f else textPaint(subSize, false).measureText(sub),
            )
            need = pad * 2f + logoSize + gap + textW
            if (need <= maxBoxW) break
            // الخط بيصغّر بنسبة الزيادة بالظبط — النص بيدخل كامل، مفيش «…»
            val k = maxBoxW / need * 0.995f
            nameSize *= k
            subSize = nameSize * 0.82f
            pad = nameSize * 0.75f
            gap = nameSize * 0.35f
            logoSize = nameSize * 1.7f
            pass++
        }
        val boxW = kotlin.math.min(need, maxBoxW)
        val blockH = nameSize * 1.18f + if (sub.isEmpty()) 0f else gap + subSize * 1.18f
        val contentH = max(logoSize, blockH)
        val boxH = contentH + pad * 1.7f
        val margin = w * 0.045f
        val left = margin
        val bottom = h - margin
        val top = bottom - boxH

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(120, 0, 0, 0) }
        canvas.drawRoundRect(RectF(left, top, left + boxW, bottom), boxH * 0.24f, boxH * 0.24f, bg)

        logo(ctx)?.let { bmp ->
            val logoTop = top + (boxH - logoSize) / 2f
            val dst = RectF(left + pad, logoTop, left + pad + logoSize, logoTop + logoSize)
            canvas.save()
            canvas.clipRect(dst)
            canvas.drawBitmap(bmp, null, dst, Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 240 })
            canvas.restore()
        }

        val textLeft = left + pad + logoSize + gap
        val baseName = top + (boxH - blockH) / 2f + nameSize * 0.96f
        canvas.drawText(name, textLeft, baseName, textPaint(nameSize, true))
        if (sub.isNotEmpty()) {
            canvas.drawText(sub, textLeft, baseName + gap + subSize * 0.96f, textPaint(subSize, false))
        }
        Log.i(
            TAG,
            "layout size=${w}x$h name=$name sub=$sub nameSize=${"%.1f".format(nameSize)} " +
                "textW=${"%.0f".format(textW)} box=${"%.0f".format(boxW)} max=${"%.0f".format(maxBoxW)}",
        )
    }

    /** يحط الختم على صورة ويرجّع نسخة جديدة. */
    fun onImage(ctx: Context, src: Bitmap, handle: String?, custom: String?): Bitmap {
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        draw(ctx, Canvas(out), out.width, out.height, handle, custom)
        Log.i(TAG, "img ok=true size=${out.width}x${out.height}")
        return out
    }

    fun videoSize(file: File): Pair<Int, Int> {
        return try {
            val r = MediaMetadataRetriever()
            r.setDataSource(file.absolutePath)
            val w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            r.release()
            if (rot == 90 || rot == 270) h to w else w to h
        } catch (t: Throwable) {
            Log.w(TAG, "size fail ${t.javaClass.simpleName}: ${t.message}")
            0 to 0
        }
    }

    /**
     * فيديو: الختم بيترسم على إطار شفاف بنفس مقاس الفيديو، فبيقع بالظبط في مكانه
     * وبيمشي على كل الإطارات — والملف بيخرج بـmedia3 Transformer (على الجهاز).
     */
    fun watermarkVideo(
        ctx: Context,
        input: File,
        output: File,
        handle: String?,
        custom: String?,
        onDone: (Boolean, String?) -> Unit,
    ) {
        try {
            val (w, h) = videoSize(input)
            if (w <= 0 || h <= 0) {
                Log.w(TAG, "vid ok=false reason=no_size")
                onDone(false, "مقدرتش أقرا مقاس الفيديو")
                return
            }
            val frame = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            draw(ctx, Canvas(frame), w, h, handle, custom)
            val overlay = BitmapOverlay.createStaticBitmapOverlay(frame)
            val effect = OverlayEffect(ImmutableList.of<TextureOverlay>(overlay))
            val transformer = Transformer.Builder(ctx.applicationContext)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        Log.i(TAG, "vid ok=true size=${w}x$h bytes=${output.length()} path=${output.absolutePath}")
                        onDone(true, null)
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException,
                    ) {
                        Log.w(TAG, "vid ok=false ${exportException.javaClass.simpleName}: ${exportException.message}")
                        onDone(false, exportException.message)
                    }
                })
                .build()
            if (output.exists()) output.delete()
            // media3 1.6: التأثيرات بقت على الـEditedMediaItem (setVideoEffects اتشال من الـTransformer)
            val item = EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(input)))
                .setEffects(Effects(emptyList(), listOf<Effect>(effect)))
                .build()
            transformer.start(item, output.absolutePath)
        } catch (t: Throwable) {
            Log.w(TAG, "vid ok=false ${t.javaClass.simpleName}: ${t.message}")
            onDone(false, t.message)
        }
    }
}
