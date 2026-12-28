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
 * بند ٥١٢–٥٢٦ (شريحة ١ من الجرد): شارات التوثيق ١٥ لون.
 *
 * الملفات منسوخة **بنفس بايتات RN** (اتأكدت بـsha256 قبل الدفع)، وهنا بنتأكد إن كل واحد:
 * بيتفتح (decode) · مقاسه ١٩٢×١٩٢ زي الأصل · وبيترسم فعلًا على Canvas ببكسلات مش فاضية.
 * «موجود في المجلد» مش دليل — الدليل إنه بيتفتح ويترسم.
 */
@RunWith(AndroidJUnit4::class)
class BadgesTest {

    private val tag = "WanasBadges"

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private val badges = mapOf(
        "black" to app.wanas.R.drawable.badge_black,
        "blue" to app.wanas.R.drawable.badge_blue,
        "green" to app.wanas.R.drawable.badge_green,
        "mint" to app.wanas.R.drawable.badge_mint,
        "olive" to app.wanas.R.drawable.badge_olive,
        "orange" to app.wanas.R.drawable.badge_orange,
        "pink" to app.wanas.R.drawable.badge_pink,
        "purple" to app.wanas.R.drawable.badge_purple,
        "red" to app.wanas.R.drawable.badge_red,
        "rose" to app.wanas.R.drawable.badge_rose,
        "sky" to app.wanas.R.drawable.badge_sky,
        "tan" to app.wanas.R.drawable.badge_tan,
        "teal" to app.wanas.R.drawable.badge_teal,
        "white" to app.wanas.R.drawable.badge_white,
        "yellow" to app.wanas.R.drawable.badge_yellow,
    )

    @Test
    fun everyBadgeOpensAndRenders() {
        var decoded = 0
        var rendered = 0
        val bad = ArrayList<String>()
        for ((name, res) in badges) {
            val bmp: Bitmap? = BitmapFactory.decodeResource(ctx.resources, res)
            if (bmp == null) {
                bad.add("$name:decode")
                continue
            }
            decoded++
            if (bmp.width != 192 || bmp.height != 192) {
                bad.add("$name:size=${bmp.width}x${bmp.height}")
                continue
            }
            // نرسمه على Canvas ونشوف فيه بكسلات مش شفافة — يعني بيرندر مش بس بيتفتح
            val out = Bitmap.createBitmap(bmp.width, bmp.height, Bitmap.Config.ARGB_8888)
            Canvas(out).drawBitmap(bmp, 0f, 0f, null)
            var opaque = 0
            for (x in 0 until out.width step 8) {
                for (y in 0 until out.height step 8) {
                    if (Color.alpha(out.getPixel(x, y)) > 0) opaque++
                }
            }
            if (opaque < 10) {
                bad.add("$name:blank")
                continue
            }
            rendered++
        }
        Log.i(
            tag,
            "BADGES count=" + badges.size + " decoded=" + decoded + " rendered=" + rendered + " bad=" + bad,
        )
        assertEquals("كل شارة لازم تتفك", badges.size, decoded)
        assertEquals("كل شارة لازم ترسم بكسلات", badges.size, rendered)
        assertTrue("مفيش شارة تالفة: $bad", bad.isEmpty())
        Log.i(tag, "BADGES ok=true count=" + badges.size + " decoded=" + decoded + " rendered=" + rendered + " size=192x192")
    }
}
