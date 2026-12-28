package app.wanas

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.Remix
import app.wanas.data.UploadQueue
import org.json.JSONArray
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * بند ٦٠٤ — الجزء الأول: النشر بالكريدت من غير تركيب («تضمين»).
 *
 * في RN المرجع بيتحط جوه `posts.music`: `{ remix_of, remix_credit }`، والكابشن الافتراضي
 * هو نص الكريدت. هنا بنتأكد إن نفس العقد بيتكتب فعلًا في الطابور اللي بينشر:
 * بنحط بوست ريميكس في الطابور (من غير شبكة)، ونقرا الملف اللي هيتنشر منه.
 */
@RunWith(AndroidJUnit4::class)
class RemixComposerTest {

    private val tag = "WanasRemixEmbed"

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private val queueFile: File get() = File(ctx.applicationContext.filesDir, "upload_queue.json")

    private var backup: String? = null

    @After
    fun restoreQueue() {
        val b = backup
        if (b == null) queueFile.delete() else queueFile.writeText(b)
    }

    @Test
    fun theCreditTextIsTheRnOne() {
        assertEquals("ريميكس مع @khaled", Remix.credit("khaled"))
        assertEquals("ريميكس على ونس", Remix.credit(null))
        assertEquals("ريميكس على ونس", Remix.credit(""))
        val m = Remix.music("post-1", "khaled")
        assertEquals("post-1", m.optString("remix_of"))
        assertEquals("khaled", m.optString("remix_credit"))
        Log.i(tag, "REMIX_CREDIT ok=true handle=1 blank=2 music=1")
    }

    @Test
    fun theQueueCarriesTheRemixReference() {
        backup = if (queueFile.exists()) queueFile.readText() else null
        val id = "up-remix-test-" + System.currentTimeMillis()
        UploadQueue.enqueue(
            ctx,
            Remix.credit("khaled"),
            null,
            emptyList(),
            id,
            remix = Remix.music("post-1", "khaled"),
        )
        assertTrue("الملف لازم يتكتب", queueFile.exists())
        val arr = JSONArray(queueFile.readText())
        var found = false
        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            if (item.optString("id") != id) continue
            found = true
            val remix = item.optJSONObject("remix")
            assertTrue("العنصر لازم يحمل مرجع ريميكس", remix != null)
            assertEquals("post-1", remix!!.optString("remix_of"))
            assertEquals("khaled", remix.optString("remix_credit"))
            assertEquals("الكابشن الافتراضي هو الكريدت", "ريميكس مع @khaled", item.optString("body"))
            Log.i(
                tag,
                "REMIX_QUEUE ok=true id=$id remix_of=" + remix.optString("remix_of") +
                    " credit=" + remix.optString("remix_credit"),
            )
        }
        assertTrue("العنصر اتحط في الطابور", found)
        Log.i(tag, "REMIX_EMBED ok=true credit=1 music=1 queued=1")
    }
}
