package app.wanas.data

/**
 * تأثيرات القصص والمنشورات — نسخة Kotlin من `rn/lib/story-effects.ts`.
 *
 * نفس المصفوفات ونفس المعادلات بالحرف: ٤×٥ صف صف (R,G,B,A) · satM/chM/conM/briM/hueM/sepiaM/toneM ·
 * mul/chain بترتيب RN نفسه (mul(m, acc)) · blendM للمزج بقوة t. المفاتيح والأسماء والتقييمات
 * والمجموعات كلها منقولة زي ما هي، والاختبار بيقارن الـ٧٢ مصفوفة بأرقام RN من تنفيذ الملف الأصلي.
 */
object StoryEffects {

    /** ٤ صفوف × ٥ أعمدة — نفس تمثيل RN. */
    val ID = floatArrayOf(1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)

    private fun matOf(vararg v: Float) = v

    fun satM(s: Float): FloatArray {
        val r = 0.2126f; val g = 0.7152f; val b = 0.0722f
        return floatArrayOf(
            r * (1 - s) + s, g * (1 - s), b * (1 - s), 0f, 0f,
            r * (1 - s), g * (1 - s) + s, b * (1 - s), 0f, 0f,
            r * (1 - s), g * (1 - s), b * (1 - s) + s, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    fun chM(r: Float, g: Float, b: Float, off: Float = 0f): FloatArray =
        floatArrayOf(r, 0f, 0f, 0f, off, 0f, g, 0f, 0f, off, 0f, 0f, b, 0f, off, 0f, 0f, 0f, 1f, 0f)

    fun conM(c: Float): FloatArray {
        val o = 0.5f * (1 - c)
        return floatArrayOf(c, 0f, 0f, 0f, o, 0f, c, 0f, 0f, o, 0f, 0f, c, 0f, o, 0f, 0f, 0f, 1f, 0f)
    }

    fun briM(o: Float): FloatArray = chM(1f, 1f, 1f, o)

    fun hueM(deg: Float): FloatArray {
        val a = (deg * Math.PI / 180.0).toFloat()
        val c = kotlin.math.cos(a)
        val s = kotlin.math.sin(a)
        return floatArrayOf(
            0.213f + c * 0.787f - s * 0.213f, 0.715f - c * 0.715f - s * 0.715f, 0.072f - c * 0.072f + s * 0.928f, 0f, 0f,
            0.213f - c * 0.213f + s * 0.143f, 0.715f + c * 0.285f + s * 0.140f, 0.072f - c * 0.072f - s * 0.283f, 0f, 0f,
            0.213f - c * 0.213f - s * 0.787f, 0.715f - c * 0.715f + s * 0.715f, 0.072f + c * 0.928f + s * 0.072f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    val sepiaM = floatArrayOf(
        0.393f, 0.769f, 0.189f, 0f, 0f, 0.349f, 0.686f, 0.168f, 0f, 0f,
        0.272f, 0.534f, 0.131f, 0f, 0f, 0f, 0f, 0f, 1f, 0f,
    )

    /** ظلال تتجه لـ[lo] وإضاءات لـ[hi]. */
    fun toneM(lo: FloatArray, hi: FloatArray, amt: Float = 1f): FloatArray {
        val l = 0.2126f; val g = 0.7152f; val b = 0.0722f
        fun row(i: Int) = floatArrayOf(
            l * (hi[i] - lo[i]) * amt + (1 - amt) * (if (i == 0) 1f else 0f),
            g * (hi[i] - lo[i]) * amt + (1 - amt) * (if (i == 1) 1f else 0f),
            b * (hi[i] - lo[i]) * amt + (1 - amt) * (if (i == 2) 1f else 0f),
            0f, lo[i] * amt,
        )
        return row(0) + row(1) + row(2) + floatArrayOf(0f, 0f, 0f, 1f, 0f)
    }

    fun mul(a: FloatArray, b: FloatArray): FloatArray {
        val out = FloatArray(20)
        for (r in 0 until 4) {
            for (c in 0 until 5) {
                var v = 0f
                for (k in 0 until 4) v += a[r * 5 + k] * b[k * 5 + c]
                if (c == 4) v += a[r * 5 + 4]
                out[r * 5 + c] = v
            }
        }
        return out
    }

    fun chain(vararg ms: FloatArray): FloatArray {
        var acc = ID
        for (m in ms) acc = mul(m, acc)
        return acc
    }

    fun blendM(m: FloatArray, t: Float): FloatArray = FloatArray(m.size) { i -> ID[i] + (m[i] - ID[i]) * t }

    data class Effect(
        val key: String,
        val label: String,
        val group: String,
        val swatch: String,
        val m: FloatArray?,
        val fx: List<String>,
    ) {
        override fun equals(other: Any?) = other is Effect && other.key == key
        override fun hashCode() = key.hashCode()
    }

    /** مجموعات التأثيرات زي `EFFECT_GROUPS` في RN (الكل + ٩). */
    val GROUPS: List<Pair<String, String>> = listOf(
        "all" to "الكل",
        "hot" to "مميز",
        "bw" to "أبيض وأسود",
        "color" to "ألوان",
        "cine" to "سينما",
        "retro" to "فنتج",
        "night" to "ليلي",
        "winter" to "شتوي",
        "wanas" to "ونس",
        "fun" to "مرح",
    )

    /** الـ٧٢ تأثير بنفس الترتيب والمفاتيح والأسماء في RN. */
    val EFFECTS: List<Effect> = listOf(
        Effect("ultra8k", "8K فائق", "hot", "#F2C85B", chain(conM(1.18f), satM(1.25f), chM(1.03f, 1.02f, 1.0f)), listOf("sharp", "grain")),
        Effect("glitch", "جلتش حقيقي", "hot", "#00F5D4", chain(conM(1.15f), satM(1.3f)), listOf("glitch", "scan")),
        Effect("ripple", "تموّج", "hot", "#4DA3FF", chain(chM(0.95f, 1.02f, 1.1f), satM(1.2f)), listOf("ripple")),
        Effect("snowy", "ثلجي", "hot", "#CFE8FF", chain(chM(0.92f, 1.0f, 1.12f), conM(1.05f), satM(0.9f)), listOf("snow")),
        Effect("goldenhour", "ساعة ذهبية", "hot", "#FFB347", chain(chM(1.14f, 1.03f, 0.8f), satM(1.25f)), listOf("leak", "dust")),
        Effect("dreamy", "حلمي", "hot", "#FF8FB1", chain(conM(0.88f), chM(1.06f, 0.98f, 1.1f, 0.04f), satM(1.1f)), listOf("bokeh", "sparkle")),
        Effect("neonnight", "نيون ليلي", "hot", "#F72585", chain(conM(1.2f), satM(1.9f), hueM(-12f)), listOf("scan", "bokeh")),
        Effect("cleanglow", "نضارة", "hot", "#FFE0C2", chain(briM(0.04f), conM(0.96f), chM(1.05f, 1.02f, 1.0f), satM(1.08f)), listOf("sparkle")),
        Effect("bwsoft", "رمادي ناعم", "bw", "#B0B0B0", chain(satM(0f), conM(0.9f), briM(0.03f)), emptyList()),
        Effect("bwhard", "أسود قوي", "bw", "#222222", chain(satM(0f), conM(1.6f), briM(-0.04f)), listOf("vignette")),
        Effect("bwfade", "رمادي باهت", "bw", "#C8C8C8", chain(satM(0f), conM(0.75f), briM(0.08f)), emptyList()),
        Effect("bwcool", "رمادي بارد", "bw", "#8FA3B8", chain(satM(0f), conM(1.1f), chM(0.92f, 1.0f, 1.1f)), emptyList()),
        Effect("bwwarm", "رمادي دافي", "bw", "#B8A590", chain(satM(0f), conM(1.1f), chM(1.1f, 1.0f, 0.88f)), emptyList()),
        Effect("bwgrain", "أبيض وأسود حبيبات", "bw", "#777777", chain(satM(0f), conM(1.25f)), listOf("grain", "vignette")),
        Effect("bwdark", "أسود داكن", "bw", "#0A0A0A", chain(satM(0f), conM(1.35f), briM(-0.12f)), listOf("vignette")),
        Effect("warm", "دافي", "color", "#FF9F43", chain(chM(1.1f, 1.0f, 0.88f), satM(1.1f)), emptyList()),
        Effect("cool", "بارد", "color", "#5AA9FF", chain(chM(0.9f, 1.0f, 1.12f), satM(1.05f)), emptyList()),
        Effect("mono", "أبيض وأسود", "bw", "#9E9E9E", satM(0f), emptyList()),
        Effect("gold", "ذهبي", "color", "#F2C85B", chain(chM(1.12f, 1.02f, 0.78f), satM(1.2f)), emptyList()),
        Effect("rose", "وردي", "color", "#ED5565", chain(chM(1.1f, 0.94f, 1.0f), satM(1.15f)), emptyList()),
        Effect("sunset", "غروب", "color", "#FF6B35", chain(chM(1.15f, 0.97f, 0.85f), satM(1.3f)), emptyList()),
        Effect("ocean", "محيط", "color", "#0093E9", chain(chM(0.85f, 1.0f, 1.15f), satM(1.2f)), emptyList()),
        Effect("forest", "غابة", "color", "#2E8B57", chain(chM(0.93f, 1.08f, 0.88f), satM(1.15f)), emptyList()),
        Effect("mint", "نعناع", "color", "#7FFFD4", chain(chM(0.94f, 1.05f, 1.03f), satM(1.1f)), emptyList()),
        Effect("vivid", "حيوي", "color", "#FF2E63", chain(conM(1.1f), satM(1.6f)), emptyList()),
        Effect("dream", "حلم", "color", "#B388FF", chain(conM(0.9f), chM(1.05f, 0.98f, 1.1f, 0.03f), satM(1.1f)), emptyList()),
        Effect("lavender", "لافندر", "color", "#B388FF", chain(chM(1.02f, 0.95f, 1.12f), satM(1.1f), briM(0.02f)), emptyList()),
        Effect("peach", "خوخ", "color", "#FFB199", chain(chM(1.08f, 1.0f, 0.94f), satM(1.05f), briM(0.03f)), emptyList()),
        Effect("emerald", "زمرد", "color", "#10B981", chain(chM(0.9f, 1.1f, 0.95f), satM(1.3f)), emptyList()),
        Effect("berry", "توت", "color", "#B5179E", chain(chM(1.05f, 0.9f, 1.08f), satM(1.35f)), emptyList()),
        Effect("hue1", "قوس قزح", "color", "#8E7CFF", chain(hueM(40f), satM(1.3f)), emptyList()),
        Effect("hue2", "طيف مقلوب", "color", "#00C2A8", chain(hueM(-50f), satM(1.25f)), emptyList()),
        Effect("cinema", "سينما", "cine", "#1F6F8B", chain(chM(1.05f, 1.0f, 0.94f), conM(1.2f), satM(0.9f)), emptyList()),
        Effect("tealorange", "تيل وبرتقالي", "cine", "#2A9D8F", toneM(floatArrayOf(0.0f, 0.1f, 0.14f), floatArrayOf(1.0f, 0.85f, 0.7f), 0.5f), listOf("vignette")),
        Effect("noirfilm", "نوار فيلم", "bw", "#111111", chain(conM(1.45f), satM(0f)), listOf("vignette", "grain")),
        Effect("bleach", "بليتش", "cine", "#9AA3A8", chain(conM(1.3f), satM(0.45f)), listOf("grain")),
        Effect("matte", "مات", "cine", "#8B8F95", chain(conM(0.84f), satM(0.88f), briM(0.05f)), listOf("vignette")),
        Effect("epic", "ملحمي", "cine", "#C9A227", chain(conM(1.25f), chM(1.08f, 1.0f, 0.9f), satM(1.15f)), listOf("vignette", "flare")),
        Effect("moody", "كئيب هادئ", "cine", "#3C4A5C", chain(chM(0.9f, 0.97f, 1.05f), conM(1.1f), satM(0.8f), briM(-0.03f)), listOf("vignette")),
        Effect("blockbuster", "بلوك باستر", "cine", "#0E7C86", toneM(floatArrayOf(0.0f, 0.08f, 0.12f), floatArrayOf(1.0f, 0.82f, 0.64f), 0.65f), listOf("vignette", "flare")),
        Effect("fade", "باهت", "cine", "#CFCFCF", chain(chM(1f, 1f, 1f, 0.06f), conM(0.82f), satM(0.85f)), emptyList()),
        Effect("noir", "نوار", "bw", "#111111", chain(conM(1.4f), satM(0f)), emptyList()),
        Effect("vintage", "قديم", "retro", "#B08D57", chain(conM(0.92f), sepiaM), emptyList()),
        Effect("polaroid", "بولارويد", "retro", "#D9C7A1", chain(conM(0.9f), chM(1.08f, 1.02f, 0.9f, 0.02f), satM(0.85f)), listOf("vignette", "grain")),
        Effect("film90", "فيلم التسعينات", "retro", "#C98F5A", chain(chM(1.1f, 1.0f, 0.85f), conM(1.05f), satM(1.1f)), listOf("grain", "dust")),
        Effect("vhs", "VHS", "retro", "#6C63FF", chain(conM(1.1f), satM(1.2f), chM(1.02f, 0.96f, 1.08f)), listOf("glitch", "scan", "grain")),
        Effect("sepia", "سيبيا", "retro", "#8B6B3E", sepiaM, listOf("vignette")),
        Effect("kodak", "كوداك", "retro", "#E8A33D", chain(chM(1.12f, 1.0f, 0.82f), conM(1.1f), satM(1.15f)), listOf("grain")),
        Effect("lomo", "لومو", "retro", "#7B2FF7", chain(conM(1.3f), satM(1.4f), chM(1.0f, 1.05f, 0.95f)), listOf("vignette")),
        Effect("faded70", "سبعينات", "retro", "#C28B49", chain(conM(0.86f), chM(1.1f, 1.0f, 0.82f), satM(0.9f)), listOf("grain", "leak")),
        Effect("night", "ليلي", "night", "#1A1A2E", chain(chM(0.85f, 0.9f, 1.12f, -0.03f), conM(1.1f)), emptyList()),
        Effect("midnight", "منتصف الليل", "night", "#0B1B3A", chain(chM(0.78f, 0.9f, 1.2f, -0.04f), conM(1.15f), satM(0.9f)), listOf("stars")),
        Effect("neon", "نيون", "night", "#00F5D4", chain(conM(1.15f), satM(1.8f)), listOf("scan")),
        Effect("cyber", "سايبر", "night", "#F72585", toneM(floatArrayOf(0.08f, 0.0f, 0.22f), floatArrayOf(0.2f, 1.0f, 0.95f), 0.55f), listOf("glitch", "scan")),
        Effect("citylights", "أضواء المدينة", "night", "#FFB347", chain(conM(1.2f), chM(1.08f, 1.0f, 1.05f), satM(1.2f)), listOf("bokeh")),
        Effect("starry", "نجوم", "night", "#7AB8FF", chain(chM(0.85f, 0.92f, 1.15f), conM(1.1f)), listOf("stars", "sparkle")),
        Effect("frost", "صقيع", "winter", "#BFE3FF", chain(chM(0.88f, 1.0f, 1.15f), satM(0.8f), briM(0.03f)), listOf("snow", "vignette")),
        Effect("blizzard", "عاصفة ثلجية", "winter", "#E6F2FF", chain(chM(0.92f, 1.0f, 1.1f), conM(0.95f), briM(0.05f)), listOf("snow", "snow")),
        Effect("rainy", "مطر", "winter", "#5C7A99", chain(chM(0.9f, 0.97f, 1.05f), satM(0.7f), conM(1.05f)), listOf("rain")),
        Effect("cozy", "دافي شتوي", "winter", "#E08E5B", chain(chM(1.1f, 1.0f, 0.85f), satM(1.1f), briM(0.02f)), listOf("bokeh")),
        Effect("ramadan", "رمضان", "wanas", "#F2C85B", chain(chM(1.1f, 1.02f, 0.82f), satM(1.15f)), listOf("stars", "bokeh")),
        Effect("wanasgold", "ذهب ونس", "wanas", "#D4A017", toneM(floatArrayOf(0.08f, 0.05f, 0.02f), floatArrayOf(1.0f, 0.88f, 0.6f), 0.55f), listOf("sparkle", "vignette")),
        Effect("nile", "نيل", "wanas", "#2AA5A1", chain(chM(0.9f, 1.04f, 1.06f), satM(1.2f)), listOf("leak")),
        Effect("desert", "صحرا", "wanas", "#D9A066", chain(chM(1.12f, 1.02f, 0.82f), satM(1.1f), conM(1.05f)), listOf("dust", "leak")),
        Effect("cairo", "ليالي القاهرة", "wanas", "#F5A623", chain(conM(1.15f), chM(1.08f, 1.0f, 0.94f), satM(1.2f)), listOf("bokeh", "vignette")),
        Effect("eid", "عيد", "wanas", "#FF5E9C", chain(satM(1.4f), conM(1.05f)), listOf("sparkle", "hearts")),
        Effect("popart", "بوب آرت", "fun", "#FF2E63", chain(conM(1.5f), satM(2.0f)), listOf()),
        Effect("candy", "حلوى", "fun", "#FF8FD0", chain(chM(1.06f, 0.98f, 1.08f), satM(1.5f), briM(0.04f)), listOf("sparkle")),
        Effect("lovely", "حب", "fun", "#FF5C8A", chain(chM(1.1f, 0.94f, 1.0f), satM(1.3f)), listOf("hearts")),
        Effect("party", "حفلة", "fun", "#B388FF", chain(satM(1.6f), conM(1.1f)), listOf("sparkle", "bokeh")),
        Effect("invert", "نيجاتيف", "fun", "#444444", matOf(-1f,0f,0f,0f,1f, 0f,-1f,0f,0f,1f, 0f,0f,-1f,0f,1f, 0f,0f,0f,1f,0f), emptyList()),
        Effect("dusk", "شفق", "fun", "#7B2FF7", toneM(floatArrayOf(0.12f, 0.0f, 0.28f), floatArrayOf(1.0f, 0.6f, 0.4f), 0.5f), listOf("leak")),
    )

    private val MAP: Map<String, Effect> by lazy { EFFECTS.associateBy { it.key } }

    fun byKey(key: String): Effect? = MAP[key]

    fun matrix(key: String): FloatArray? = MAP[key]?.m

    fun fx(key: String?): List<String> = if (key == null) emptyList() else MAP[key]?.fx ?: emptyList()
}
