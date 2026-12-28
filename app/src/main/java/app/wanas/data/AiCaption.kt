package app.wanas.data

/**
 * كاتب الكابشن — نسخة Kotlin من `rn/components/ai-caption.tsx`.
 *
 * نفس الـ٥ نبرات بالحرف، ونفس نص الـprompt اللي بيروح لدالة `ai-chat` على السيرفر،
 * ونفس تنضيف الرد: split على السطور، شيل الترقيم والرموز من الأول، شيل علامات التنصيص
 * من الطرفين، وبعدين أول ٣ سطور مش فاضية.
 */
data class CaptionTone(val key: String, val label: String, val ask: String)

object AiCaption {

    val TONES: List<CaptionTone> = listOf(
        CaptionTone("funny", "هزار", "خفيفة ومرحة وفيها هزار مصري"),
        CaptionTone("chill", "رايق", "هادية ورايقة"),
        CaptionTone("feels", "مشاعر", "عاطفية وصادقة"),
        CaptionTone("formal", "رسمي", "مهذبة ومحترمة"),
        CaptionTone("short", "قصير", "قصيرة جدًا (جملة واحدة)"),
    )

    /** النبرة الافتراضية في RN هي «رايق». */
    const val DEFAULT_TONE = "chill"

    fun tone(key: String): CaptionTone = TONES.firstOrNull { it.key == key } ?: TONES[1]

    /** نفس نص RN بالحرف — الاختبار بيقارنه بالكامل. */
    fun prompt(toneKey: String, about: String): String {
        val t = tone(toneKey)
        return "اكتب 3 كابشنز قصيرة لمنشور على تطبيق اجتماعي، بالعامية المصرية، نبرتها ${t.ask}. " +
            "كل كابشن في سطر لوحده، من غير ترقيم ولا شرح ولا علامات تنصيص، وبحد أقصى 140 حرف لكل واحد. " +
            "موضوع المنشور: " + about.take(500)
    }

    private val BULLET = Regex("^[\\s\\-*•\\d.)]+")

    private fun stripQuotes(s: String): String {
        var t = s
        if (t.startsWith("\"") || t.startsWith("«")) t = t.substring(1)
        if (t.endsWith("\"") || t.endsWith("»")) t = t.dropLast(1)
        return t.trim()
    }

    /** رد السيرفر ← لحد ٣ كابشنز نضيفين. */
    fun parse(reply: String): List<String> = reply.split("\n")
        .map { stripQuotes(it.replace(BULLET, "")) }
        .filter { it.isNotEmpty() }
        .take(3)
}
