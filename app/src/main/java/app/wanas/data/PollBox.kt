package app.wanas.data

/**
 * بند ٧٢ — استطلاع رأي تحت المنشور، منقول من `components/poll-box.tsx`:
 * خيارات + أصوات + اختياري، والنسبة بتظهر بعد ما المستخدم يصوّت، وسطر «N صوت».
 */
data class PostPoll(val options: List<String>, val counts: List<Int>, val mine: Int?)

object PollBoxRules {

    /** مفيش استطلاع = مفيش أي حاجة تتعرض. */
    fun visible(poll: PostPoll?): Boolean = poll != null && poll.options.isNotEmpty()

    /** مجموع الأصوات. */
    fun total(counts: List<Int>): Int = counts.sum()

    /** عدد أصوات خيار معيّن (و٠ لو مش موجود). */
    fun countAt(counts: List<Int>, index: Int): Int = counts.getOrElse(index) { 0 }

    /** النسبة المئوية — نفس Math.round في RN. */
    fun pct(count: Int, total: Int): Int =
        if (total <= 0) 0 else Math.round((count.toFloat() / total.toFloat()) * 100f)

    /** النسب بعد ما المستخدم يصوّت بس. */
    fun showPct(mine: Int?): Boolean = mine != null

    /** الخيار اللي اختاره المستخدم. */
    fun isMine(mine: Int?, index: Int): Boolean = mine != null && mine == index

    /** سطر العدد: «N صوت». */
    fun votesLine(total: Int): String = total.toString() + " صوت"

    /** نص النسبة للعرض: «42%». */
    fun pctLabel(pct: Int): String = pct.toString() + "%"

    /** اختيار المستخدم الجديد بعد الضغط (نفس السلوك: بيتحسب فورًا ثم بيتأكد من السيرفر). */
    fun afterVote(poll: PostPoll, index: Int): PostPoll = poll.copy(mine = index)
}
