package app.wanas.data

import android.graphics.Bitmap
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * تفريغ الصورة من خلفيتها من غير نت ومن غير أي خدمة مدفوعة — نفس خوارزمية التطبيق الحالي
 * (lib/native-cutout.ts): بتاخد أكتر ألوان على الحواف كخلفية، وتمسح كل اللي متصل بالحواف
 * وقريب منها في اللون، وبتنعّم الحافة عشان ما يبقاش فيه إطار متقطّع.
 */
object Cutout {

    private const val T1 = 26f   // أقرب من كده = خلفية صريحة
    private const val T2 = 60f   // أبعد من كده = محتوى
    private const val STEP = 9f  // أقصى فرق بين بيكسل واللي جنبه عشان الانتشار يكمّل

    /** بيرجّع صورة جديدة بقناة شفافية معدّلة، ونسبة البيكسلات اللي اتشالت. */
    fun removeBackground(src: Bitmap): Pair<Bitmap, Float> {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)

        // توزيع ألوان الحواف (٤ بت لكل قناة كفاية للتجميع)
        val counts = HashMap<Int, IntArray>() // key -> [n, r, g, b]
        fun sample(x: Int, y: Int) {
            val p = px[y * w + x]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            val key = ((r shr 4) shl 8) or ((g shr 4) shl 4) or (b shr 4)
            val e = counts[key] ?: intArrayOf(0, 0, 0, 0)
            e[0]++; e[1] += r; e[2] += g; e[3] += b
            counts[key] = e
        }
        for (x in 0 until w) { sample(x, 0); sample(x, h - 1) }
        for (y in 0 until h) { sample(0, y); sample(w - 1, y) }

        val total = 2 * (w + h)
        val pal = counts.values
            .filter { it[0].toFloat() / total > 0.06f }
            .sortedByDescending { it[0] }
            .take(5)
            .map { floatArrayOf(it[1].toFloat() / it[0], it[2].toFloat() / it[0], it[3].toFloat() / it[0]) }
            .ifEmpty {
                counts.values.maxByOrNull { it[0] }?.let {
                    listOf(floatArrayOf(it[1].toFloat() / it[0], it[2].toFloat() / it[0], it[3].toFloat() / it[0]))
                } ?: emptyList()
            }

        fun dist(p: Int): Float {
            val r = ((px[p] shr 16) and 0xFF).toFloat()
            val g = ((px[p] shr 8) and 0xFF).toFloat()
            val b = (px[p] and 0xFF).toFloat()
            var best = Float.MAX_VALUE
            for (c in pal) {
                val d = hypot(hypot(r - c[0], g - c[1]), b - c[2])
                if (d < best) best = d
            }
            return best
        }

        val seen = BooleanArray(w * h)
        val stack = IntArray(w * h)
        var sp = 0
        fun push(x: Int, y: Int, from: Int) {
            if (x < 0 || y < 0 || x >= w || y >= h) return
            val p = y * w + x
            if (seen[p] || dist(p) > T2) return
            if (from >= 0) {
                val dr = ((px[p] shr 16) and 0xFF) - ((px[from] shr 16) and 0xFF)
                val dg = ((px[p] shr 8) and 0xFF) - ((px[from] shr 8) and 0xFF)
                val db = (px[p] and 0xFF) - (px[from] and 0xFF)
                if (hypot(hypot(dr.toFloat(), dg.toFloat()), db.toFloat()) > STEP) return
            }
            seen[p] = true
            if (sp < stack.size) stack[sp++] = p
        }
        for (x in 0 until w) { push(x, 0, -1); push(x, h - 1, -1) }
        for (y in 0 until h) { push(0, y, -1); push(w - 1, y, -1) }
        while (sp > 0) {
            val p = stack[--sp]
            val x = p % w
            val y = p / w
            push(x + 1, y, p); push(x - 1, y, p); push(x, y + 1, p); push(x, y - 1, p)
        }

        var removed = 0
        val out = IntArray(w * h)
        for (p in 0 until w * h) {
            val a0 = (px[p] ushr 24) and 0xFF
            if (!seen[p]) { out[p] = px[p]; continue }
            val d = dist(p)
            val a = if (d <= T1) 0 else (255f * (d - T1) / (T2 - T1)).roundToInt().coerceIn(0, 255)
            if (a < 128) removed++
            out[p] = (a shl 24) or (px[p] and 0x00FFFFFF)
        }

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.setPixels(out, 0, w, 0, 0, w, h)
        val ratio = removed.toFloat() / (w * h)
        android.util.Log.i(
            "WanasCutout",
            "path=pixel removed=" + String.format(java.util.Locale.US, "%.2f", ratio) + " size=${w}x$h palette=${pal.size}",
        )
        return bmp to ratio
    }

    /** بيطبّق قناع شفافية (0..255) على الصورة — للنتيجة اللي جاية من الموديل. */
    fun applyMask(src: Bitmap, mask: ByteArray): Pair<Bitmap, Float> {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        var removed = 0
        val out = IntArray(w * h)
        for (p in 0 until w * h) {
            val a = if (p < mask.size) mask[p].toInt() and 0xFF else 255
            if (a < 128) removed++
            out[p] = (a shl 24) or (px[p] and 0x00FFFFFF)
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.setPixels(out, 0, w, 0, 0, w, h)
        val ratio = removed.toFloat() / (w * h)
        android.util.Log.i(
            "WanasCutout",
            "path=model removed=" + String.format(java.util.Locale.US, "%.2f", ratio) + " size=${w}x$h",
        )
        return bmp to ratio
    }
}
