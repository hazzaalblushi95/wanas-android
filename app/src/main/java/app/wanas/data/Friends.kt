package app.wanas.data

/**
 * بند ٢٩٣ — الأصدقاء، نفس `lib/social.ts` و`app/friends.tsx` في RN:
 * - `friends` صف واحد لكل صداقة: user_a / user_b (مش اتجاهية).
 * - `friend_requests`: from_user / to_user / status.
 * - الكتابة عن طريق RPC: send_friend_request / respond_friend_request.
 */
object Friends {

    data class Friend(val id: String, val name: String?, val username: String?, val avatarUrl: String?)

    data class Request(val id: String, val fromUser: String, val name: String?, val username: String?)

    /** ترتيب الزوجين — الصداقة مش اتجاهية، فبنعتبر (a,b) و(b,a) نفس الحاجة. */
    fun pair(a: String, b: String): Pair<String, String> =
        if (a <= b) a to b else b to a

    /** استخراج الطرف التاني من صف `friends` بالنسبة للمستخدم. */
    fun otherUser(userA: String, userB: String, me: String): String? = when (me) {
        userA -> userB
        userB -> userA
        else -> null
    }

    /** تنظيف القائمة: مفيش تكرار، ومفيش نفسي، ومفيش فراغات. */
    fun cleanIds(ids: List<String?>, me: String): List<String> =
        ids.mapNotNull { it?.trim()?.takeIf { s -> s.isNotEmpty() && s != me } }.distinct()

    fun areFriends(rows: List<Pair<String, String>>, me: String, other: String): Boolean {
        val target = pair(me, other)
        return rows.any { pair(it.first, it.second) == target }
    }
}
