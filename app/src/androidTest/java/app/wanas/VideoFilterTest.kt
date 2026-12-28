package app.wanas

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.FeedPost
import app.wanas.data.VideoFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٤١ (شريحة ٢): تصنيفات تبويب الفيديو + البحث.
 *
 * التصنيفات بتتقارن **بالمصدر** (`rn/lib/video-category.ts`): نفس المفاتيح ونفس
 * الأسماء ونفس الترتيب. والفلترة بتتقاس على بوستات حقيقية الشكل.
 */
@RunWith(AndroidJUnit4::class)
class VideoFilterTest {

    private val tag = "WanasVideoFilter"

    private fun post(id: String, body: String, category: String?, author: String = "سالم") = FeedPost(
        id = id,
        authorName = author,
        authorUsername = "salem",
        verified = false,
        body = body,
        mediaType = "video",
        mediaPath = null,
        mediaUrl = null,
        likes = 0,
        comments = 0,
        createdAt = "2026-12-28T00:00:00Z",
        category = category,
    )

    @Test
    fun theCategoriesAreTheOnesInRn() {
        val expected = listOf(
            "religious" to "ديني",
            "funny" to "مضحك",
            "cooking" to "طبخ",
            "culture" to "ثقافة",
            "sports" to "رياضة",
            "arts" to "فنون",
            "drawing" to "رسم",
            "other" to "أخرى",
        )
        assertEquals(expected, VideoFilter.CATEGORIES)
        Log.i(tag, "VIDEO_CATEGORIES ok=true count=${VideoFilter.CATEGORIES.size} keys=" + VideoFilter.CATEGORIES.joinToString(",") { it.first })
    }

    @Test
    fun aCategoryKeepsOnlyItsOwnVideos() {
        val all = listOf(
            post("1", "درس قصير", "religious"),
            post("2", "موقف مضحك", "funny"),
            post("3", "فيديو قديم", null),
        )
        val religious = VideoFilter.apply(all, "religious", "")
        assertEquals(listOf("1"), religious.map { it.id })
        // «الكل» (أو null) بيرجّع كل حاجة — حتى اللي مش مصنّف
        assertEquals(3, VideoFilter.apply(all, "all", "").size)
        assertEquals(3, VideoFilter.apply(all, null, "").size)
        Log.i(tag, "VIDEO_FILTER_CATEGORY ok=true religious=1 all=3")
    }

    @Test
    fun theSearchMatchesTheBodyAndTheAuthorName() {
        val all = listOf(
            post("1", "وصفة كبسة سريعة", "cooking"),
            post("2", "موقف في السوق", "funny", author = "نورة"),
            post("3", "تمرين الصباح", "sports"),
        )
        assertEquals(listOf("1"), VideoFilter.apply(all, "all", "كبسة").map { it.id })
        assertEquals(listOf("2"), VideoFilter.apply(all, "all", "نورة").map { it.id })
        // البحث بيتجاهل المسافات الزايدة
        assertEquals(listOf("1"), VideoFilter.apply(all, "all", "  كبسة  ").map { it.id })
        assertTrue(VideoFilter.apply(all, "all", "مش موجود").isEmpty())
        Log.i(tag, "VIDEO_FILTER_SEARCH ok=true body=1 author=1 trim=1 empty=1")
    }

    @Test
    fun theSearchAndTheCategoryWorkTogether() {
        val all = listOf(
            post("1", "كبسة على الغدا", "cooking"),
            post("2", "كبسة بس مش طبخ", "funny"),
        )
        val both = VideoFilter.apply(all, "cooking", "كبسة")
        assertEquals(listOf("1"), both.map { it.id })
        Log.i(tag, "VIDEO_FILTER_COMBO ok=true rows=1")
    }
}
