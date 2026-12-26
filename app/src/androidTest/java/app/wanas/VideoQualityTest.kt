package app.wanas

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.VideoQuality
import app.wanas.data.VideoQualityChoice
import app.wanas.data.VideoRenditions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٨٣ — اختيار الجودة في المشغّل، نفس `pickRendition` في RN بالحرف.
 * ده اختبار منطق خالص (مفيش شبكة): كل اختيار لازم يرجّع الملف الصح،
 * ولو النسخة مش موجودة يرجّع الأصل بدل ما يفشل، والأصل عمره ما بيتغيّر.
 */
@RunWith(AndroidJUnit4::class)
class VideoQualityTest {

    private val orig = "https://cdn/original.mp4"
    private val r720 = "https://cdn/r-720.mp4"
    private val r480 = "https://cdn/r-480.mp4"
    private val both = VideoRenditions(p720 = r720, p480 = r480)

    @Test
    fun picksTheRightFileForEveryChoice() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext

        // اختيار صريح
        assertEquals(r720, VideoQuality.pick(orig, both, VideoQualityChoice.P720, cellular = true))
        assertEquals(r480, VideoQuality.pick(orig, both, VideoQualityChoice.P480, cellular = false))
        assertEquals(orig, VideoQuality.pick(orig, both, VideoQualityChoice.ORIGINAL, cellular = true))

        // تلقائي: بيانات موبايل = الأخف، واي فاي = 720
        assertEquals(r480, VideoQuality.pick(orig, both, VideoQualityChoice.AUTO, cellular = true))
        assertEquals(r720, VideoQuality.pick(orig, both, VideoQualityChoice.AUTO, cellular = false))

        // النسخ ناقصة: كل اختيار بيرجع للي موجود، ومفيش تكبير/إعادة ترميز
        val only720 = VideoRenditions(p720 = r720)
        assertEquals(r720, VideoQuality.pick(orig, only720, VideoQualityChoice.P480, cellular = true))
        assertEquals(r720, VideoQuality.pick(orig, only720, VideoQualityChoice.AUTO, cellular = false))
        assertEquals(orig, VideoQuality.pick(orig, only720, VideoQualityChoice.ORIGINAL, cellular = false))

        // مفيش نسخ خالص (فيديوهات قديمة): الأصل هو اللي بيشتغل
        assertEquals(orig, VideoQuality.pick(orig, null, VideoQualityChoice.AUTO, cellular = true))
        assertEquals(orig, VideoQuality.pick(orig, null, VideoQualityChoice.P720, cellular = false))
        assertNull(VideoQuality.pick(null, null, VideoQualityChoice.AUTO, cellular = false))

        // التسمية اللي بتتعرض للمستخدم
        assertEquals("720p", VideoQuality.label(r720, orig, both))
        assertEquals("480p", VideoQuality.label(r480, orig, both))
        assertEquals("الأصلي", VideoQuality.label(orig, orig, both))

        // الاختيار بيتحفظ ويلفّ تلقائي ← الأصلي ← 720 ← 480 ← تلقائي
        VideoQuality.setChoice(ctx, VideoQualityChoice.AUTO)
        assertEquals(VideoQualityChoice.ORIGINAL, VideoQuality.next(ctx))
        assertEquals(VideoQualityChoice.P720, VideoQuality.next(ctx))
        assertEquals(VideoQualityChoice.P480, VideoQuality.next(ctx))
        assertEquals(VideoQualityChoice.AUTO, VideoQuality.next(ctx))
        assertEquals(VideoQualityChoice.AUTO, VideoQuality.choice(ctx))

        Log.i("WanasVideo", "VIDEO_QUALITY_PICK_LOGIC_OK")
    }

    /** عقد posts.music اللي RN بيكتبه — لازم يتقرأ بنفس الشكل. */
    @Test
    fun parsesTheRnMusicContract() {
        val music = org.json.JSONObject()
            .put("rd", org.json.JSONObject().put("720", "u/1/rendition-720.mp4").put("480", "u/1/rendition-480.mp4"))
            .put("vc", "u/1/cover.jpg")
        val rd = VideoRenditions.fromMusic(music)
        assertEquals("u/1/rendition-720.mp4", rd?.p720)
        assertEquals("u/1/rendition-480.mp4", rd?.p480)
        assertEquals("u/1/cover.jpg", VideoRenditions.coverFromMusic(music))

        // من غير نسخ: مفيش حاجة تتوهّم
        assertNull(VideoRenditions.fromMusic(org.json.JSONObject()))
        assertNull(VideoRenditions.fromMusic(org.json.JSONObject().put("rd", org.json.JSONObject())))
        assertNull(VideoRenditions.coverFromMusic(org.json.JSONObject().put("vc", "null")))
        Log.i("WanasVideo", "VIDEO_QUALITY_MUSIC_CONTRACT_OK")
    }
}
