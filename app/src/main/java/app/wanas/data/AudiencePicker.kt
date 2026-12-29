package app.wanas.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * بند ٢٣: «مين يشوف» — `rn/components/audience-picker.tsx`.
 *
 * اختيار ناس بعينهم للمنشور/القصة، و(اختياري) المنشور يختفي بعد ٢٤ ساعة أو ٧ أيام.
 * كل النصوص والقيم منقولة من المكوّن بالحرف، والحسابات (ISO الاختفاء + صفوف الجدول) في دوال نقية
 * عشان تتقاس من غير واجهة.
 */
enum class Expiry(val key: String) {
    none("none"),
    h24("24h"),
    d7("7d"),
}

data class AudiencePerson(val id: String, val name: String)

object AudiencePicker {
    const val TITLE_DEFAULT = "ناس معيّنين بس"
    const val TITLE_CIRCLE = "الدائرة القريبة"
    const val EMPTY = "مفيش أصدقاء لسه تختار منهم."
    const val EXPIRY_LABEL = "يختفي المنشور تلقائيًا؟"
    const val EXPIRY_HINT = "بعد المدة محدش غيرك بيشوفه (بيفضل عندك)."
    /** لون «الدائرة القريبة» في RN. */
    const val CIRCLE_ACCENT: Long = 0xFFC19A6B

    /** شرائح الاختفاء بترتيب RN: لا · بعد 24 ساعة · بعد 7 أيام. */
    val EXPIRY_CHIPS: List<Pair<Expiry, String>> = listOf(
        Expiry.none to "لا",
        Expiry.h24 to "بعد 24 ساعة",
        Expiry.d7 to "بعد 7 أيام",
    )

    fun expiryLabel(e: Expiry): String = EXPIRY_CHIPS.first { it.first == e }.second

    /** زرار «تمام (N)». */
    fun doneLabel(count: Int): String = "تمام ($count)"

    /** نفس `expiryToIso`: لا → null، وإلا الوقت الحالي + المدة، بصيغة ISO بمللي ثانية وUTC. */
    fun expiryToIso(nowMs: Long, expiry: Expiry): String? {
        val hours = when (expiry) {
            Expiry.none -> return null
            Expiry.h24 -> 24L
            Expiry.d7 -> 24L * 7
        }
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date(nowMs + hours * 3600L * 1000L))
    }

    /** نفس `toggle`: موجود → بيتشال، مش موجود → بيتضاف في الآخر. */
    fun toggle(selected: List<String>, id: String): List<String> =
        if (selected.contains(id)) selected.filter { it != id } else selected + id

    /**
     * نفس `saveAudienceMembers`: صف لكل شخص مربوط بالمنشور. القايمة الفاضية = مفيش كتابة خالص.
     * الجدول والعمود بيتحددوا من برّه (`post_audience_members`/`post_id` أو `story_...`).
     */
    fun audienceRows(rowId: String, userIds: List<String>): List<Pair<String, String>> =
        userIds.map { rowId to it }

    /** اسم الجدول/العمود زي RN. */
    fun tableFor(isStory: Boolean): Pair<String, String> =
        if (isStory) "story_audience_members" to "story_id" else "post_audience_members" to "post_id"
}
