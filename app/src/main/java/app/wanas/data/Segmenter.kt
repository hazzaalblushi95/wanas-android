package app.wanas.data

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * فصل الشخص عن الخلفية بموديل مجاني على الجهاز (MediaPipe Selfie Segmentation، رخصة Apache 2.0).
 * الموديل جوّه الـAPK، فمفيش نت ولا مفتاح ولا حساب. لو الموديل مش اتحمّل أو وقع، بترجع null
 * واللي بينادي عليها بيستخدم خوارزمية البكسل ([Cutout]) كخط تاني.
 */
object Segmenter {

    // النسخة الصغيرة (selfie_segmenter) فيها op مخصص (Convolution2DTransposeBias) مش موجود في TFLite العادي،
    // فبنستخدم نسخة الـmulticlass: نفس الرخصة، ops قياسية، وبتفصل الشعر والجسم أدق.
    private const val MODEL = "selfie_multiclass_256x256.tflite"

    @Volatile private var interp: Interpreter? = null
    @Volatile private var broken = false

    private fun interpreter(ctx: Context): Interpreter? {
        interp?.let { return it }
        if (broken) return null
        return try {
            val bytes = ctx.assets.open(MODEL).use { it.readBytes() }
            val buf = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder())
            buf.put(bytes)
            buf.rewind()
            val it0 = Interpreter(buf, Interpreter.Options().setNumThreads(2))
            interp = it0
            val i = it0.getInputTensor(0)
            val o = it0.getOutputTensor(0)
            android.util.Log.i(
                "WanasSegment",
                "model loaded in=${i.shape().joinToString("x")} ${i.dataType()} out=${o.shape().joinToString("x")} ${o.dataType()}",
            )
            it0
        } catch (t: Throwable) {
            android.util.Log.w("WanasSegment", "model load failed: ${t.javaClass.simpleName}: ${t.message}")
            broken = true
            null
        }
    }

    /** قناع الشفافية 0..255 بحجم الصورة الأصلية، أو null لو الموديل مش متاح. */
    fun foregroundMask(ctx: Context, src: Bitmap): ByteArray? {
        val it0 = interpreter(ctx) ?: return null
        return try {
            val inT = it0.getInputTensor(0)
            val outT = it0.getOutputTensor(0)
            val inShape = inT.shape()          // [1, h, w, 3]
            val outShape = outT.shape()        // [1, oh, ow, 1] أو [1, oh, ow, 6]
            val ih = inShape[1]
            val iw = inShape[2]
            val ic = if (inShape.size > 3) inShape[3] else 1

            val small = Bitmap.createScaledBitmap(src, iw, ih, true)
            val px = IntArray(iw * ih)
            small.getPixels(px, 0, iw, 0, 0, iw, ih)

            val isFloat = inT.dataType() == org.tensorflow.lite.DataType.FLOAT32
            val inBuf = ByteBuffer.allocateDirect(4 * iw * ih * ic).order(ByteOrder.nativeOrder())
            for (p in px) {
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                for (k in 0 until ic) {
                    val v = when (k % 3) { 0 -> r; 1 -> g; else -> b }
                    if (isFloat) inBuf.putFloat(v / 255f) else inBuf.put(v.toByte())
                }
            }
            inBuf.rewind()

            val oh = outShape[1]
            val ow = outShape[2]
            val oc = if (outShape.size > 3) outShape[3] else 1
            val outBuf = ByteBuffer.allocateDirect(4 * oh * ow * oc).order(ByteOrder.nativeOrder())
            it0.run(inBuf, outBuf)
            outBuf.rewind()

            // قناة 0 في موديل الـmulticlass هي الخلفية، والباقي أجزاء الشخص — بناخد أعلى احتمال للشخص
            val small8 = ByteArray(oh * ow)
            for (i in 0 until oh * ow) {
                var best = 0f
                for (c in 0 until oc) {
                    val v = outBuf.getFloat()
                    if (oc == 1) { best = v } else if (c > 0 && v > best) { best = v }
                }
                small8[i] = (best.coerceIn(0f, 1f) * 255f).toInt().toByte()
            }

            // نكبّر القناع لحجم الصورة بالتنعيم
            val maskBmp = Bitmap.createBitmap(ow, oh, Bitmap.Config.ALPHA_8)
            val raw = ByteArray(ow * oh)
            for (i in 0 until ow * oh) raw[i] = small8[i]
            maskBmp.copyPixelsFromBuffer(ByteBuffer.wrap(raw))
            val full = Bitmap.createScaledBitmap(maskBmp, src.width, src.height, true)
            val out = ByteArray(src.width * src.height)
            full.copyPixelsToBuffer(ByteBuffer.wrap(out))

            android.util.Log.i("WanasSegment", "mask ok size=${src.width}x${src.height} model=${ow}x$oh ch=$oc")
            blur3(out, src.width, src.height)
            out
        } catch (t: Throwable) {
            android.util.Log.w("WanasSegment", "inference failed: ${t.javaClass.simpleName}: ${t.message}")
            null
        }
    }

    /** تنعيم 3×3 بسيط على الحافة عشان ما يبقاش فيه تدرّج متقطّع. */
    private fun blur3(a: ByteArray, w: Int, h: Int) {
        val copy = a.copyOf()
        for (y in 0 until h) {
            for (x in 0 until w) {
                var sum = 0
                var n = 0
                for (dy in -1..1) for (dx in -1..1) {
                    val yy = y + dy
                    val xx = x + dx
                    if (yy in 0 until h && xx in 0 until w) {
                        sum += copy[yy * w + xx].toInt() and 0xFF
                        n++
                    }
                }
                a[y * w + x] = (sum / n).toByte()
            }
        }
    }
}
