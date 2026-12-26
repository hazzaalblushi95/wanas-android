package app.wanas.data

import android.content.Context
import android.util.Log

/**
 * بند ٢٨٧ — كلمات مكتومة، محلية على الجهاز (نفس muted-words.ts في RN):
 * أي منشور في الرئيسية فيه الكلمة دي بيتخفي **عندك بس**. مفيش أي حاجة بتترفع للسيرفر.
 *
 * القواعد زي RN بالحرف: المقارنة موحّدة الحالة، بدون تكرار، وبحد أقصى ٦٠ كلمة.
 */
object MutedWords {
    private const val PREFS = "wanas_muted"
    private const val KEY = "words"
    private const val MAX = 60
    private const val SEP = "\n"

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(ctx: Context): List<String> =
        prefs(ctx).getString(KEY, null)
            ?.split(SEP)
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.take(MAX)
            ?: emptyList()

    /** بيضيف كلمة ويرجّع القائمة النهائية (منظّفة، بدون تكرار، بحد أقصى). */
    fun add(ctx: Context, word: String): List<String> {
        val next = normalize(load(ctx) + word)
        prefs(ctx).edit().putString(KEY, next.joinToString(SEP)).apply()
        Log.i("WanasMuted", "MUTED_WORDS count=" + next.size + " added=" + word.trim().lowercase())
        return next
    }

    fun remove(ctx: Context, word: String): List<String> {
        val target = word.trim().lowercase()
        val next = load(ctx).filter { it != target }
        prefs(ctx).edit().putString(KEY, next.joinToString(SEP)).apply()
        Log.i("WanasMuted", "MUTED_WORDS count=" + next.size + " removed=" + target)
        return next
    }

    fun clear(ctx: Context) {
        prefs(ctx).edit().remove(KEY).apply()
    }

    /** تنظيف وتوحيد — نفس `saveMutedWords` في RN. */
    fun normalize(words: List<String>): List<String> =
        words.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct().take(MAX)

    /** هل النص فيه أي كلمة مكتومة؟ (مقارنة موحّدة الحالة) */
    fun has(text: String?, words: List<String>): Boolean {
        if (text.isNullOrBlank() || words.isEmpty()) return false
        val t = text.lowercase()
        return words.any { it.isNotEmpty() && t.contains(it.lowercase()) }
    }

    /** الفلترة اللي بتتطبق على الموجز — دالة نقية عشان تتختبر لوحدها. */
    fun <T> filter(items: List<T>, words: List<String>, body: (T) -> String?): List<T> =
        if (words.isEmpty()) items else items.filterNot { has(body(it), words) }
}
