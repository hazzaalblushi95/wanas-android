package app.wanas.data

import java.util.Calendar

/**
 * بند ٦٤ — إشعار الإشراف للمستخدم، منقول من `components/mod-notice.tsx`:
 * شريط في الرئيسية بيظهر بس لو فيه حظر شغّال أو محتوى اتخبّى، وشاشة كاملة
 * فيها سبب كل حالة + تقديم اعتراض (RPC mod_my_status / mod_appeal).
 */
data class ModBan(val until: String?, val permanent: Boolean)

data class ModCaseNotice(
    val id: String,
    val kind: String?,
    val state: String?,
    val level: String?,
    val category: String?,
    val appeal: String?,
    val at: String?,
)

data class ModStatus(val ban: ModBan?, val cases: List<ModCaseNotice>)

object ModNoticeRules {

    val KIND = mapOf("post" to "منشورك", "story" to "لقطتك", "public_story" to "الكليب بتاعك")

    const val BANNER_TITLE_BAN = "حسابك متوقف مؤقتًا"
    const val BANNER_TITLE_HIDDEN = "فيه محتوى اتخبّى"
    const val BANNER_SUB_HIDDEN = "دوس تشوف السبب وتقدّم اعتراض."
    const val BAN_PERMANENT = "حسابك واقف لحد ما فريق الإشراف يراجعه."
    const val BAN_UNTIL = "مش هتقدر تنشر أو تعلّق لحد "
    const val BAN_META = "تقدر تتصفح عادي. الحظر بيمنع النشر والتعليق والرسايل بس."
    const val EMPTY = "مفيش حاجة عليك. حسابك تمام."
    const val APPEAL_PENDING = "الاعتراض اتبعت. بنراجعه."
    const val APPEAL_REJECTED = "راجعنا اعتراضك والقرار فضل زي ما هو."
    const val APPEAL_BTN = "قدّم اعتراض"
    const val APPEAL_SEND = "ابعت الاعتراض"
    const val APPEAL_HINT = "قولنا ليه شايفها غلطة (اختياري)"
    const val APPEAL_ALREADY = "الاعتراض اتبعت قبل كده."
    const val APPEAL_FAILED = "جرّب تاني بعد شوية."
    const val APPEAL_SENT = "هنراجع اعتراضك ونبلّغك."
    const val MAX_APPEAL = 500

    /** الشريط بيظهر بس لو فيه حظر أو حالات. */
    fun bannerVisible(ban: ModBan?, caseCount: Int): Boolean = ban != null || caseCount > 0

    fun bannerTitle(ban: ModBan?): String = if (ban != null) BANNER_TITLE_BAN else BANNER_TITLE_HIDDEN

    fun bannerSub(ban: ModBan?, now: Long = System.currentTimeMillis()): String =
        if (ban != null) banLine(ban, now) else BANNER_SUB_HIDDEN

    /** سطر الحظر: دايم أو بتاريخ عربي (يوم شهر، ساعة:دقيقة) زي RN. */
    fun banLine(ban: ModBan, now: Long = System.currentTimeMillis()): String {
        val until = ban.until
        if (ban.permanent || until.isNullOrBlank()) return BAN_PERMANENT
        val ms = parseIso(until)
        if (ms == null) return BAN_PERMANENT
        return BAN_UNTIL + formatArDate(ms)
    }

    /** عنوان كارت الحالة. */
    fun caseTitle(kind: String?): String = (KIND[kind] ?: "المحتوى") + " اتخبّى"

    /** شرح الحالة — نفس تفريعات RN. */
    fun caseBody(state: String?): String = when (state) {
        "hidden" -> "اتخبّى لحد المراجعة، ومن غير حظر."
        "banned" -> "اتخبّى ووقفنا الحساب مؤقتًا."
        else -> "اتخبّى وحسابك واقف لحد المراجعة."
    }

    /** سطر الاعتراض لو موجود، وإلا null. */
    fun appealLine(appeal: String?): String? = when (appeal) {
        "pending" -> APPEAL_PENDING
        "rejected" -> APPEAL_REJECTED
        else -> null
    }

    /** هل يظهر زرار «قدّم اعتراض»؟ (مفيش اعتراض سابق ولا مرفوض) */
    fun canAppeal(appeal: String?): Boolean = appeal != "pending" && appeal != "rejected"

    /** نص الاعتراض: مقصوص على ٥٠٠ حرف. */
    fun appealText(raw: String): String = raw.take(MAX_APPEAL)

    /** تاريخ عربي مختصر: «٥ يناير، ١٤:٣٠» — بأرقام لاتينية زي ar-EG-u-nu-latn في RN. */
    fun formatArDate(ms: Long): String {
        val months = listOf(
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
        )
        val cal = Calendar.getInstance()
        cal.timeInMillis = ms
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = months[cal.get(Calendar.MONTH)]
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        return day.toString() + " " + month + "، " + two(h) + ":" + two(m)
    }

    private fun two(n: Int): String = if (n < 10) "0" + n else n.toString()

    /** ISO → ميلي ثانية، أو null لو مش صالح. */
    fun parseIso(iso: String): Long? = runCatching {
        java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }.parse(iso.substring(0, 19))?.time
    }.getOrNull()

    /** رسالة خطأ الاعتراض: «already» معناها اتبعت قبل كده. */
    fun appealError(message: String?): String =
        if (message?.contains("already") == true) APPEAL_ALREADY else APPEAL_FAILED
}
