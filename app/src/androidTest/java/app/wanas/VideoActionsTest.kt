package app.wanas

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.VideoActions
import app.wanas.data.VideoRenditions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٤١ (شريحة ٣): ريميكس + تنزيل من المشغّل.
 *
 * التسميات بتتقارن بالمصدر (`REMIX_LABEL` في `rn/components/video-options.tsx`)،
 * والتنزيل بيتأكد إنه **الأصل** مش نسخة مضغوطة — قاعدة عبدالله.
 */
@RunWith(AndroidJUnit4::class)
class VideoActionsTest {

    private val tag = "WanasVideoActions"

    @Test
    fun theRemixLabelsAreTheOnesInRn() {
        val expected = mapOf(
            "self" to "ده فيديوك",
            "none" to "ابعت طلب لصاحب الفيديو",
            "pending" to "طلبك مستني موافقته",
            "approved" to "موافق — اعمل ريميكس دلوقتي",
            "declined" to "صاحب الفيديو رفض",
            "disabled" to "صاحب الفيديو قافل الريميكس",
            "blocked" to "مش متاح",
            "missing" to "الفيديو مش متاح",
            "anon" to "سجّل دخولك الأول",
        )
        assertEquals(expected, VideoActions.REMIX_LABELS)
        assertEquals(expected.size, VideoActions.REMIX_LABELS.size)
        Log.i(tag, "REMIX_LABELS ok=true count=${VideoActions.REMIX_LABELS.size}")
    }

    @Test
    fun aRequestIsOnlyPossibleWhenThereIsNone() {
        assertTrue(VideoActions.canRequestRemix("none"))
        assertTrue(VideoActions.canRequestRemix(null))
        for (s in listOf("self", "pending", "approved", "declined", "disabled", "blocked", "missing", "anon")) {
            assertFalse("مايصحّش نطلب ريميكس والحالة $s", VideoActions.canRequestRemix(s))
        }
        Log.i(tag, "REMIX_REQUEST ok=true only_none=true blocked_states=8")
    }

    @Test
    fun theDownloadIsTheOriginalNeverARendition() {
        val renditions = VideoRenditions(p720 = "v720.mp4", p480 = "v480.mp4")
        assertEquals("original.mp4", VideoActions.downloadUrl("original.mp4", renditions))
        // لو اللي وصلنا نسخة مضغوطة، بنرفض — مش بننزّلها ونسكت
        assertNull(VideoActions.downloadUrl("v480.mp4", renditions))
        assertNull(VideoActions.downloadUrl("v720.mp4", renditions))
        assertNull(VideoActions.downloadUrl(null, renditions))
        Log.i(tag, "DOWNLOAD_ORIGINAL ok=true original=original.mp4 rendition=null missing=null")
    }

    @Test
    fun theFileNameSaysItIsTheOriginal() {
        assertEquals("wanas-p1-original.mp4", VideoActions.fileName("p1", "video"))
        assertEquals("wanas-p2-original.jpg", VideoActions.fileName("p2", "image"))
        Log.i(tag, "DOWNLOAD_NAME ok=true video=wanas-p1-original.mp4 image=wanas-p2-original.jpg")
    }
}
