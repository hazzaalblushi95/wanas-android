package app.wanas

import android.graphics.Bitmap
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.ChatMessage
import app.wanas.data.ChatPrefsStore
import app.wanas.data.MediaSave
import app.wanas.data.autoSaveTargets
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

/**
 * بند ١٧٤: «حفظ الصور تلقائيًا».
 *
 * الحفظ نفسه بيتقاس على المعرض الحقيقي: بنولّد صورة صغيرة، بنحفظها، بنقراها تاني،
 * وبعدها بنمسحها ونتأكد إنها اختفت. واختيار الرسايل بيتقاس على رسايل مصنوعة.
 */
@RunWith(AndroidJUnit4::class)
class MediaAutoSaveTest {

    private val tag = "WanasMediaSave"
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private var saved: android.net.Uri? = null
    private val peer = "2b1f6d3a-1111-4c2b-9a77-0000000000a5"

    @get:Rule
    val rule = androidx.compose.ui.test.junit4.createComposeRule()

    @After
    fun removeSavedImage() {
        saved?.let { uri ->
            val gone = MediaSave.deleteImage(ctx, uri)
            val still = MediaSave.exists(ctx, uri)
            Log.i(tag, "MEDIA_SAVE_CLEAN ok=" + (gone && !still) + " still_exists=" + still)
        }
        saved = null
        ChatPrefsStore(ctx.applicationContext).setAutoSaveMedia(peer, false)
    }

    private fun pngBytes(): ByteArray {
        val bmp = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.rgb(79, 195, 199))
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }

    private fun msg(id: String, mine: Boolean, type: String?) = ChatMessage(
        id = id,
        body = "",
        mine = mine,
        createdAt = "2026-12-31T01:00:00Z",
        mediaType = type,
        mediaUrl = "dm-media/" + id + ".png",
    )

    /** الحفظ الحقيقي في المعرض: اتحفظ · اتقرا · اتمسح. */
    @Test
    fun theImageIsReallySavedToTheGalleryAndRemoved() {
        val uri = MediaSave.saveImage(ctx, pngBytes(), "wanas-test-" + System.currentTimeMillis() + ".png")
        Log.i(tag, "MEDIA_SAVE uri=" + uri)
        assertTrue("الصورة لازم تتحفظ في المعرض", uri != null)
        saved = uri
        assertTrue("الصورة لازم تتقرا بعد الحفظ", MediaSave.exists(ctx, uri!!))
        Log.i(tag, "MEDIA_SAVE ok=true saved=1 readable=1")
    }

    /** اختيار الرسايل: صور واردة بس، مش متحفظة قبل كده، والتفضيل مفتوح. */
    @Test
    fun onlyIncomingUnsavedImagesArePicked() {
        val msgs = listOf(
            msg("a", mine = false, type = "image/jpeg"),
            msg("b", mine = true, type = "image/jpeg"),
            msg("c", mine = false, type = "video/mp4"),
            msg("d", mine = false, type = "image/png"),
            msg("e", mine = false, type = "audio/m4a"),
        )
        val off = autoSaveTargets(msgs, emptySet(), false)
        val on = autoSaveTargets(msgs, setOf("a"), true).map { it.id }
        Log.i(tag, "MEDIA_AUTOSAVE off=" + off.size + " on=" + on.joinToString(","))
        assertEquals("التفضيل مقفول = مفيش حفظ", 0, off.size)
        assertEquals("الصور الواردة غير المحفوظة بس", listOf("d"), on)
        Log.i(tag, "MEDIA_AUTOSAVE ok=true off=0 on=1 skipped_mine=1 skipped_other=1")
    }
}
