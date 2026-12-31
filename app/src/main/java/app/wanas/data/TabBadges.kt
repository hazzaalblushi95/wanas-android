package app.wanas.data

import android.content.Context

/**
 * شارات التابات (بند ٢٥٨) — نفس `lib/tab-badges.ts` في RN:
 * آخر مرة اتفتح فيها تاب فيديو/المجالس محفوظة على الجهاز بمفتاح `wanas.tab-seen.<uid>.<tab>`،
 * وأول مرة بنسجّل «دلوقتي» عشان ما نطلعش رقم ضخم على حاجات قديمة.
 */
object TabBadges {
    private const val FILE = "wanas_tab_seen"
    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private fun key(uid: String, tab: String) = "wanas.tab-seen.$uid.$tab"

    /** وقت آخر فتح: المحفوظ، ولو مفيش بنحفظ `nowIso` ونرجّعه. */
    fun seenAt(ctx: Context, uid: String, tab: String, nowIso: String): String {
        val p = prefs(ctx)
        p.getString(key(uid, tab), null)?.let { return it }
        p.edit().putString(key(uid, tab), nowIso).apply()
        return nowIso
    }

    fun markSeen(ctx: Context, uid: String, tab: String, nowIso: String) {
        prefs(ctx).edit().putString(key(uid, tab), nowIso).apply()
    }

    fun clear(ctx: Context) {
        prefs(ctx).edit().clear().apply()
    }
}

/** استعلامات عدّادات التابات — نفس استعلامات `refreshTabBadges` في RN بالحرف. */
object BadgeQueries {
    fun councils(uid: String, seenIso: String): String =
        "/rest/v1/majlis_rooms?select=id&created_at=gt.$seenIso&ended_at=is.null&host_id=neq.$uid"

    fun videoPosts(uid: String, seenIso: String): String =
        "/rest/v1/posts?select=id&media_type=eq.video&created_at=gt.$seenIso&author_id=neq.$uid&deleted_at=is.null"

    fun videoStories(uid: String, seenIso: String, nowIso: String): String =
        "/rest/v1/stories?select=id&media_type=eq.video&created_at=gt.$seenIso&expires_at=gt.$nowIso&user_id=neq.$uid&deleted_at=is.null"
}
