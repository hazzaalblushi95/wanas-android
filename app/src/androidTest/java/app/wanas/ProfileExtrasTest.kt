package app.wanas

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.FeedPost
import app.wanas.data.PostFilters
import app.wanas.data.SupabaseClient
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٦١ (صف ٢٦٢): اللي كان ناقص في الركن — رفع الغلاف من المنتقي، وفلاتر منشوراتي.
 *
 * (١) الغلاف: نفس دالة الرفع والتحديث اللي زر «غيّر الغلاف» بينده عليها، بصورة PNG حقيقية،
 *     وقراءة رجوع من `profiles` — وبعدها بنرجّع الغلاف القديم زي ما كان.
 * (٢) الفلاتر: نفس دالة `PostFilters.byKind` اللي الشاشة بقت بتستخدمها، على منشورات
 *     فيها صور وفيديو وكتابة، مع البحث في النص.
 */
@RunWith(AndroidJUnit4::class)
class ProfileExtrasTest {

    private val tag = "WanasProfileExtras"

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    private fun realPng(): ByteArray {
        val bmp = Bitmap.createBitmap(40, 40, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.rgb(30, 90, 140))
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }

    @Test
    fun theCoverIsUploadedFromThePickerAndSaved() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val before = client.profile()?.coverUrl
        Log.i(tag, "PROFILE_COVER before=" + (before != null))

        val png = realPng()
        val path = client.uploadProfileImage(png, "png", "image/png")
        Log.i(tag, "PROFILE_COVER upload path=$path bytes=${png.size}")
        assertTrue("الغلاف لازم يترفع", path != null && path!!.isNotEmpty())

        val saved = client.updateProfile(mapOf("cover_url" to path))
        Log.i(tag, "PROFILE_COVER saved=$saved")
        assertTrue("cover_url لازم يتحفظ", saved)

        val after = client.profile()?.coverUrl
        Log.i(tag, "PROFILE_COVER readback=$after")
        assertEquals("الداتابيز لازم ترجّع نفس المسار", path, after)

        // نرجّع الغلاف القديم — الاختبار ميسيبش أثر
        val restored = client.updateProfile(mapOf("cover_url" to before))
        Log.i(tag, "PROFILE_COVER restored=$restored")
        assertTrue("الرجوع للحالة القديمة لازم ينجح", restored)
        Log.i(tag, "PROFILE_COVER ok=true uploaded=1 saved=1 readback=1 restored=1")
    }

    private fun post(id: String, mediaType: String?, body: String) = FeedPost(
        id = id,
        authorName = "QA",
        authorUsername = "qa",
        verified = false,
        body = body,
        mediaType = mediaType,
        mediaPath = null,
        mediaUrl = null,
        likes = 0,
        comments = 0,
        createdAt = null,
    )

    @Test
    fun theFiltersSplitImagesVideoAndText() {
        val posts = listOf(
            post("1", "image", "صورة البحر"),
            post("2", "image", "صورة الجبل"),
            post("3", "video", "فيديو المجلس"),
            post("4", null, "كلام عن الشغل"),
            post("5", null, "كلام عن البحر"),
        )
        val all = PostFilters.byKind(posts, "all", "")
        val images = PostFilters.byKind(posts, "image", "")
        val video = PostFilters.byKind(posts, "video", "")
        val text = PostFilters.byKind(posts, "text", "")
        val search = PostFilters.byKind(posts, "all", "البحر")
        val searchInText = PostFilters.byKind(posts, "text", "البحر")
        Log.i(
            tag,
            "PROFILE_FILTERS all=${all.size} image=${images.size} video=${video.size} text=${text.size}" +
                " search=${search.size} text_search=${searchInText.size}",
        )
        assertEquals("الكل", 5, all.size)
        assertEquals("صور", 2, images.size)
        assertEquals("فيديو", 1, video.size)
        assertEquals("كتابة", 2, text.size)
        assertEquals("بحث في الكل", 2, search.size)
        assertEquals("بحث جوه الكتابة", 1, searchInText.size)
        Log.i(tag, "PROFILE_FILTERS ok=true kinds=4 search=2")
    }
}
