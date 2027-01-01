package app.wanas.ui.pkg_c

/**
 * بند ٥٥ — قواعد ضيوف اللايف، المكافئ لـ`components/live-guests.tsx`:
 * ضيف واحد على الهواء في كل مرة، والمشاهد بيطلب أو بيتدعى، والمضيف بيقبل/بيكتم/بينهي.
 * القواعد نفسها في قاعدة البيانات (live_guests + RPCs)، وهنا بس حساب الحالة والرسائل.
 */
data class GuestRow(val userId: String, val status: String, val mutedByHost: Boolean)

data class GuestFlags(val reactions: Boolean = true, val comments: Boolean = true, val guests: Boolean = true)

object LiveGuestsRules {
    const val VIEWER_WINDOW_MS = 45_000L
    const val POLL_MS = 5_000L

    /** مين أنا في الغرفة: none / requested / invited / live (المضيف دايمًا none). */
    fun mineState(rows: List<GuestRow>, me: String?, host: Boolean): String {
        if (host || me == null) return "none"
        return rows.firstOrNull { it.userId == me }?.status ?: "none"
    }

    /** الكتم بيتطبّق على الضيف اللي على الهواء بس. */
    fun muted(rows: List<GuestRow>, me: String?, host: Boolean): Boolean {
        if (host || me == null) return false
        val row = rows.firstOrNull { it.userId == me } ?: return false
        return row.mutedByHost && row.status == "live"
    }

    fun liveGuest(rows: List<GuestRow>): GuestRow? = rows.firstOrNull { it.status == "live" }

    fun requests(rows: List<GuestRow>): List<GuestRow> = rows.filter { it.status == "requested" }

    fun invited(rows: List<GuestRow>): List<GuestRow> = rows.filter { it.status == "invited" }

    /** المشاهدين اللي مش ضيوف ولا أنا — اللي نقدر ندعوهم. */
    fun invitable(viewers: List<String>, rows: List<GuestRow>, me: String?): List<String> =
        viewers.filter { u -> u != me && rows.none { it.userId == u } }

    /** آخر ظهور أحدث من ٤٥ ثانية = لسه موجود. */
    fun viewerAlive(lastSeen: String?, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (lastSeen.isNullOrBlank()) return false
        val at = runCatching { java.time.Instant.parse(lastSeen).toEpochMilli() }.getOrNull() ?: return false
        return nowMs - at <= VIEWER_WINDOW_MS
    }

    /** رسائل أخطاء RPC زي RN بالحرف. */
    fun guestError(raw: String?): String = when {
        raw == null -> "حصلت مشكلة، جرّب تاني"
        raw.contains("guest_busy") -> "فيه ضيف على الهواء دلوقتي"
        raw.contains("guests_off") -> "الضيوف مقفولة دلوقتي"
        else -> "حصلت مشكلة، جرّب تاني"
    }

    /** نصوص الأزرار — نفس كلام RN. */
    const val ASK = "اطلب تنضم"
    const val ASK_CANCEL = "الطلب اتبعت — إلغاء"
    const val END_MINE = "إنهاء مشاركتي"
    const val GUESTS = "الضيوف"
    const val MUTE = "اكتم الضيف"
    const val UNMUTE = "فك الكتم"
    const val END_GUEST = "إنهاء الضيف"
    const val INVITE_CARD = "المضيف عايزك تنضم للبث"
    const val ACCEPT = "اقبل"
    const val REJECT = "ارفض"
    const val GUESTS_ON = "الضيوف شغال"
    const val GUESTS_OFF = "الضيوف مقفول"
    const val TAG_REQUEST = "طلب ينضم"
    const val TAG_LIVE = "ضيف على الهواء"
    const val TAG_WAITING = "استنى رده"
    const val INVITE_VIEWER = "ادعُه"
    const val NO_VIEWERS = "مفيش مشاهدين دلوقتي"
}
