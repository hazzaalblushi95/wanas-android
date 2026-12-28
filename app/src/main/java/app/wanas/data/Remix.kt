package app.wanas.data

/**
 * الريميكس — نص الكريدت ونفس عقد RN (`lib/remix.ts` + `app/post/new.tsx`).
 *
 * RN مابتخزّنش عمود جديد: بتحط المرجع جوه `posts.music`:
 * `{ remix_of: <post_id>, remix_credit: <handle> }`، والكابشن الافتراضي هو نص الكريدت.
 */
object Remix {

    /** نفس `remixCredit` في RN بالحرف. */
    fun credit(handle: String?): String =
        if (handle.isNullOrBlank()) "ريميكس على ونس" else "ريميكس مع @" + handle

    /** نفس اللي RN بتحطه في `posts.music` — من غير ما نلمس الأصل. */
    fun music(postId: String, handle: String?): org.json.JSONObject =
        org.json.JSONObject()
            .put("remix_of", postId)
            .put("remix_credit", handle ?: "")
}
