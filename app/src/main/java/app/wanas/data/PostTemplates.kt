package app.wanas.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface

/**
 * بند ٧٨ — استوديو «قوالب كتابة»، منقول من `components/post-templates.tsx`:
 * ١٠ خلفيات متدرّجة · ٦ أنماط · ٥ خطوط · ٣ محاذاة · حجم، ومعاينة حية،
 * والنشر كصورة PNG حقيقية ١٠٨٠×١٠٨٠.
 */
data class TemplateGradient(val key: String, val label: String, val from: String, val to: String, val fg: String)

data class TemplatePattern(val key: String, val label: String)

data class TemplateFont(val key: String, val label: String)

data class TemplateSpec(
    val grad: String = "gold",
    val pattern: String = "dots",
    val font: String = "black",
    val align: String = "center",
    val size: Float = 1f,
    val fg: String? = null,
)

object PostTemplates {

    val GRADIENTS = listOf(
        TemplateGradient("gold", "ذهبي", "#3A2C07", "#1A1405", "#F2C85B"),
        TemplateGradient("night", "ليلي", "#1F1B4D", "#0B0B1A", "#FFFFFF"),
        TemplateGradient("sunset", "غروب", "#7B2FF7", "#FF6B35", "#FFFFFF"),
        TemplateGradient("ocean", "محيط", "#0093E9", "#00D4AA", "#FFFFFF"),
        TemplateGradient("rose", "وردي", "#ED5565", "#FF8FB1", "#FFFFFF"),
        TemplateGradient("paper", "ورقي", "#FFF9EC", "#F5EEDC", "#3A2C07"),
        TemplateGradient("forest", "غابة", "#134E5E", "#71B280", "#FFFFFF"),
        TemplateGradient("dusk", "شفق", "#2C3E50", "#FD746C", "#FFFFFF"),
        TemplateGradient("mint", "نعناع", "#E0F7EF", "#B8F1D9", "#0B3D2E"),
        TemplateGradient("coal", "فحم", "#232526", "#414345", "#F2C85B"),
    )

    val PATTERNS = listOf(
        TemplatePattern("none", "سادة"),
        TemplatePattern("dots", "نقط"),
        TemplatePattern("stripes", "خطوط"),
        TemplatePattern("circles", "دوائر"),
        TemplatePattern("grid", "شبكة"),
        TemplatePattern("waves", "موجات"),
    )

    val FONTS = listOf(
        TemplateFont("reg", "عادي"),
        TemplateFont("bold", "عريض"),
        TemplateFont("black", "أسود"),
        TemplateFont("serif", "كلاسيك"),
        TemplateFont("mono", "آلة كاتبة"),
    )

    /** المحاذاة زي RN: يمين · وسط · شمال. */
    val ALIGNS = listOf("right", "center", "left")

    const val PLACEHOLDER = "اكتب هنا…"
    const val WATERMARK = "ونس"
    const val MAX_TEXT = 600
    const val EXPORT_PX = 1080

    val DEFAULT = TemplateSpec()

    fun gradient(key: String): TemplateGradient = GRADIENTS.firstOrNull { it.key == key } ?: GRADIENTS[0]

    fun pattern(key: String): TemplatePattern = PATTERNS.firstOrNull { it.key == key } ?: PATTERNS[0]

    fun font(key: String): TemplateFont = FONTS.firstOrNull { it.key == key } ?: FONTS[1]

    /** لون النص: اللي في المواصفات وإلا لون الخلفية. */
    fun fg(spec: TemplateSpec): String = spec.fg ?: gradient(spec.grad).fg

    /** النص اللي بيتعرض: النص المقصوص أو «اكتب هنا…». */
    fun cardText(text: String): String = text.trim().ifEmpty { PLACEHOLDER }

    /** حجم الخط التلقائي — نفس autoFontSize في RN. */
    fun autoFontSize(text: String): Int {
        val len = text.trim().length
        if (len <= 20) return 34
        if (len >= 400) return 14
        return maxOf(14, Math.round(34f - ((len - 20) / 380f) * 20f))
    }

    /** الحجم النهائي = التلقائي × التكبير × (العرض / ٣٢٠). */
    fun fontSize(text: String, spec: TemplateSpec, width: Int = 320): Int =
        Math.round(autoFontSize(cardText(text)) * spec.size * (width.toFloat() / 320f))

    /** مواصفات صالحة: أي مفتاح مش معروف بيرجع للافتراضي زي RN. */
    fun sanitize(spec: TemplateSpec): TemplateSpec = spec.copy(
        grad = gradient(spec.grad).key,
        pattern = pattern(spec.pattern).key,
        font = font(spec.font).key,
        align = if (spec.align in ALIGNS) spec.align else "center",
    )

    /** الخلفية المبدئية: اللي جاية من الشاشة لو موجودة، وإلا الذهبي. */
    fun initialGrad(from: String?): String =
        if (from != null && GRADIENTS.any { it.key == from }) from else DEFAULT.grad

    /**
     * بيرسم البطاقة على Bitmap ١٠٨٠×١٠٨٠ (نفس captureRef في RN بعرض/طول ١٠٨٠).
     * ده اللي بيتنشر كصورة حقيقية، مش لقطة شاشة.
     */
    fun renderCard(text: String, spec: TemplateSpec, px: Int = EXPORT_PX): Bitmap {
        val s = sanitize(spec)
        val g = gradient(s.grad)
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG)
        bg.shader = LinearGradient(
            0f, 0f, px.toFloat(), px.toFloat(),
            Color.parseColor(g.from), Color.parseColor(g.to), Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, px.toFloat(), px.toFloat(), bg)
        drawPattern(canvas, s.pattern, Color.parseColor(fg(s)), px)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(fg(s))
            textSize = fontSize(text, s, px).toFloat()
            typeface = typefaceFor(s.font)
            textAlign = when (s.align) {
                "right" -> Paint.Align.RIGHT
                "left" -> Paint.Align.LEFT
                else -> Paint.Align.CENTER
            }
        }
        val pad = px * 24f / 320f
        val x = when (s.align) {
            "right" -> px - pad
            "left" -> pad
            else -> px / 2f
        }
        val lines = wrap(cardText(text), textPaint, px - pad * 2)
        val lineH = textPaint.textSize * 1.5f
        var y = px / 2f - (lines.size - 1) * lineH / 2f
        lines.forEach { line ->
            canvas.drawText(line, x, y, textPaint)
            y += lineH
        }
        val mark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(fg(s))
            alpha = 128
            textSize = px * 10f / 320f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText(WATERMARK, px * 12f / 320f, px - px * 8f / 320f, mark)
        return bmp
    }

    /** بيرسم البطاقة ويحفظها PNG في الكاش — ده اللي الكومپوزر بيضيفه كميديا. */
    fun saveCard(context: android.content.Context, text: String, spec: TemplateSpec, px: Int = EXPORT_PX): java.io.File? {
        return runCatching {
            val bmp = renderCard(text, spec, px)
            val f = java.io.File(context.cacheDir, "wanas-card-" + System.currentTimeMillis() + ".png")
            java.io.FileOutputStream(f).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bmp.recycle()
            f
        }.getOrNull()
    }

    private fun typefaceFor(key: String): Typeface = when (key) {
        "bold" -> Typeface.DEFAULT_BOLD
        "black" -> Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        "serif" -> Typeface.SERIF
        "mono" -> Typeface.MONOSPACE
        else -> Typeface.DEFAULT
    }

    private fun drawPattern(canvas: Canvas, kind: String, color: Int, px: Int) {
        if (kind == "none") return
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        val u = px / 100f
        when (kind) {
            "dots" -> {
                p.alpha = 56
                var x = 6f
                while (x < 100f) {
                    var y = 6f
                    while (y < 100f) {
                        canvas.drawCircle(x * u, y * u, 1.6f * u, p)
                        y += 12f
                    }
                    x += 12f
                }
            }
            "stripes" -> {
                p.alpha = 31
                p.strokeWidth = 2.2f * u
                var i = -100f
                while (i < 100f) {
                    canvas.drawLine(i * u, 100f * u, (i + 100f) * u, 0f, p)
                    i += 10f
                }
            }
            "circles" -> {
                p.alpha = 51
                p.style = Paint.Style.STROKE
                p.strokeWidth = 1.6f * u
                listOf(
                    Triple(10f, 12f, 22f), Triple(92f, 20f, 30f),
                    Triple(78f, 90f, 26f), Triple(8f, 88f, 16f),
                ).forEach { (cx, cy, r) -> canvas.drawCircle(cx * u, cy * u, r * u, p) }
            }
            "grid" -> {
                p.alpha = 46
                p.strokeWidth = 0.5f * u
                var i = 10f
                while (i < 100f) {
                    canvas.drawLine(i * u, 0f, i * u, 100f * u, p)
                    canvas.drawLine(0f, i * u, 100f * u, i * u, p)
                    i += 10f
                }
            }
            "waves" -> {
                p.alpha = 41
                p.strokeWidth = 1.6f * u
                p.style = Paint.Style.STROKE
                var y = 12f
                while (y < 100f) {
                    val path = android.graphics.Path()
                    path.moveTo(0f, y * u)
                    var x = 0f
                    while (x < 100f) {
                        path.quadTo((x + 12.5f) * u, (y - 8f) * u, (x + 25f) * u, y * u)
                        x += 25f
                    }
                    canvas.drawPath(path, p)
                    y += 14f
                }
            }
        }
    }

    /** تقسيم النص لسطور تناسب العرض — بحدود الكلمات. */
    fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        val out = ArrayList<String>()
        text.split("\n").forEach { para ->
            var line = StringBuilder()
            para.split(" ").forEach { word ->
                val candidate = if (line.isEmpty()) word else line.toString() + " " + word
                if (paint.measureText(candidate) <= maxWidth || line.isEmpty()) {
                    line = StringBuilder(candidate)
                } else {
                    out += line.toString()
                    line = StringBuilder(word)
                }
            }
            out += line.toString()
        }
        return out.filter { it.isNotEmpty() }
    }
}
