package app.wanas

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.MutedWords
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٨٧ — الكلمات المكتومة: محلية على الجهاز، بتخفي بوستات الموجز،
 * مقارنة موحّدة الحالة، بدون تكرار، وبحد ٦٠ كلمة. مفيش أي كتابة على السيرفر.
 */
@RunWith(AndroidJUnit4::class)
class MutedWordsTest {

    private val ctx: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @After
    fun clean() {
        MutedWords.clear(ctx)
    }

    @Test
    fun wordsAreLocalNormalisedAndFilterTheFeed() {
        MutedWords.clear(ctx)
        assertEquals("بيبدأ فاضي", 0, MutedWords.load(ctx).size)

        var list = MutedWords.add(ctx, "  Spam  ")
        list = MutedWords.add(ctx, "SPAM")
        list = MutedWords.add(ctx, "إعلانات")
        println("MUTED_STORED=" + list)
        assertEquals("توحيد الحالة ومنع التكرار", listOf("spam", "إعلانات"), list)
        assertEquals("محفوظ على الجهاز", listOf("spam", "إعلانات"), MutedWords.load(ctx))

        // الفلترة: البوست اللي فيه كلمة مكتومة بيتخفي، وغيره بيفضل
        val posts = listOf("بوست عادي", "فيه SPAM جوه", "إعلانات جديدة", "حاجة تانية")
        val kept = MutedWords.filter(posts, MutedWords.load(ctx)) { it }
        println("MUTED_KEPT=" + kept)
        assertEquals(listOf("بوست عادي", "حاجة تانية"), kept)
        assertFalse("الكلمة الغلط مش بتفلتر", MutedWords.has("بوست عادي", list))
        assertTrue("المقارنة موحّدة الحالة", MutedWords.has("فيه spam جوه", list))

        // الحد ٦٠ كلمة
        MutedWords.clear(ctx)
        (1..70).forEach { MutedWords.add(ctx, "word" + it) }
        val capped = MutedWords.load(ctx)
        println("MUTED_CAP size=" + capped.size)
        assertEquals("الحد ٦٠ كلمة زي RN", 60, capped.size)

        // الإزالة
        val after = MutedWords.remove(ctx, "word1")
        assertFalse("الكلمة اتشالت", after.contains("word1"))
        println("MUTED_OK=1")
    }
}
