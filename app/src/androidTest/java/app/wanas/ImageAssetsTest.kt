package app.wanas

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * شرائح الأصول — صور ٥٢٧–٥٤١ (١٥ ملف) منسوخة **بنفس بايتات RN** (sha256 اتطابق لكل ملف).
 *
 * كل صورة: بتتفك بمقاسها الأصلي (inScaled=false عشان كثافة الشاشة متكبّرش القياس)،
 * المقاس لازم يطابق الأصل بالظبط، وبتترسم على Canvas وبينعدّ البكسلات اللي مش شفافة —
 * «الملف موجود» مش دليل.
 *
 * صف ٥٤٢ (wanas-mark-white.png) **مش موجود في RN نفسه** — متساب «مستني» ومتقال في البلاغ.
 */
@RunWith(AndroidJUnit4::class)
class ImageAssetsTest {

    private val tag = "WanasImageAssets"

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    /** صف الشيت → اسم الملف في res/drawable → المقاس الأصلي في RN. */
    private val files = listOf(
        Triple(527, "img_android_icon_background", 1024 to 1024),
        Triple(528, "img_android_icon_foreground", 1024 to 1024),
        Triple(529, "img_android_icon_monochrome", 1024 to 1024),
        Triple(530, "img_favicon", 196 to 196),
        Triple(531, "img_icon", 1024 to 1024),
        Triple(532, "img_notification_icon", 96 to 96),
        Triple(533, "img_og_image", 1200 to 630),
        Triple(534, "img_partial_react_logo", 518 to 316),
        Triple(535, "img_react_logo", 100 to 100),
        Triple(536, "img_react_logo_2x", 200 to 200),
        Triple(537, "img_react_logo_3x", 300 to 300),
        Triple(538, "img_splash_icon_match", 1156 to 1156),
        Triple(539, "img_splash_icon", 1024 to 1024),
        Triple(540, "img_wanas_logo_1024", 1024 to 1024),
        Triple(541, "img_wanas_logo_512", 512 to 512),
    )

    @Test
    fun everyImageOpensAtItsRnSizeAndRenders() {
        var decoded = 0
        var sized = 0
        var rendered = 0
        val bad = ArrayList<String>()
        for ((row, name, size) in files) {
            val res = ctx.resources.getIdentifier(name, "drawable", ctx.packageName)
            if (res == 0) {
                bad.add("$row:$name:missing")
                continue
            }
            val bmp: Bitmap? = BitmapFactory.decodeResource(
                ctx.resources,
                res,
                BitmapFactory.Options().apply { inScaled = false },
            )
            if (bmp == null) {
                bad.add("$row:$name:decode")
                continue
            }
            decoded++
            if (bmp.width != size.first || bmp.height != size.second) {
                bad.add("$row:$name:size=${bmp.width}x${bmp.height}!=${size.first}x${size.second}")
                continue
            }
            sized++
            val out = Bitmap.createBitmap(bmp.width, bmp.height, Bitmap.Config.ARGB_8888)
            Canvas(out).drawBitmap(bmp, 0f, 0f, null)
            var ink = 0
            val stepX = maxOf(1, out.width / 48)
            val stepY = maxOf(1, out.height / 48)
            for (x in 0 until out.width step stepX) {
                for (y in 0 until out.height step stepY) {
                    if (Color.alpha(out.getPixel(x, y)) > 0) ink++
                }
            }
            if (ink < 10) {
                bad.add("$row:$name:blank")
                continue
            }
            rendered++
        }
        Log.i(tag, "IMAGE_ASSETS rows=" + files.size + " decoded=$decoded sized=$sized rendered=$rendered bad=" + bad)
        assertEquals("عدد الصور", 15, files.size)
        assertEquals("كل صورة تتفك", files.size, decoded)
        assertEquals("كل صورة بمقاسها الأصلي", files.size, sized)
        assertEquals("كل صورة بترسم بكسلات", files.size, rendered)
        assertTrue("مفيش صورة تالفة: $bad", bad.isEmpty())
        Log.i(tag, "IMAGE_ASSETS ok=true rows=15 decoded=15 sized=15 rendered=15")
    }
}
