package app.wanas.data

/**
 * بند ٦٩ — كارت «في مثل هذا اليوم»، منقول من `components/on-this-day-card.tsx`:
 * بيظهر بس لو فيه ذكريات النهاردة، وبيعدّها ويودّي على الشاشة الكاملة.
 *
 * RN بينده RPC `on_this_day(p_limit 20)`؛ النيتيف بيستعمل نفس `memories()` اللي
 * شاشة `/on-this-day` بتستعملها (مصدر واحد)، والقواعد دي هي المشتركة بين الاتنين.
 */
object OnThisDayCardRules {

    const val TITLE = "في مثل هذا اليوم"
    const val LABEL = "في مثل هذا اليوم"
    const val ONE = "ذكرى"
    const val MANY = "ذكريات"
    const val TAIL = "من السنين اللي فاتت"
    const val LIMIT = 20

    /** الكارت مش بيظهر من غير ذكريات. */
    fun visible(n: Int): Boolean = n > 0

    /** سطر العدد: «عندك ١ ذكرى من السنين اللي فاتت» / «عندك ٣ ذكريات …» */
    fun countLine(n: Int): String = "عندك " + n + " " + (if (n == 1) ONE else MANY) + " " + TAIL

    /** الذكرى بتاعة النهاردة: نفس الشهر واليوم (بأي سنة). */
    fun isToday(isoDate: String, month: Int, day: Int): Boolean {
        val mm = if (month < 10) "0" + month else month.toString()
        val dd = if (day < 10) "0" + day else day.toString()
        return isoDate.contains("-" + mm + "-" + dd) || isoDate.endsWith(mm + "-" + dd)
    }

    /** عدد ذكريات اليوم من قائمة الذكريات. */
    fun countToday(dates: List<String>, month: Int, day: Int): Int = dates.count { isToday(it, month, day) }

    /** الحد اللي بيتعرض في الكارت — نفس p_limit في RN. */
    fun capped(n: Int): Int = if (n > LIMIT) LIMIT else n
}
