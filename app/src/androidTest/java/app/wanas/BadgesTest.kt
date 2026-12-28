package app.wanas

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as UiColor
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٥١٢–٥٢٦ (شريحة ١ من الجرد): شارات التوثيق ١٥ لون.
 *
 * الملفات منسوخة **بنفس بايتات RN** (اتأكدت بـsha256 قبل الدفع)، وهنا بنتأكد من تلات حاجات:
 * ١) كل ملف بيتفتح (decode) بمقاسه الأصلي ١٩٢×١٩٢ — بـinScaled=false عشان كثافة الشاشة
 *    متكبّرش الصورة (أول ران طلع ٥٠٤×٥٠٤ لأن الجهاز ٤٢٠dpi — ده كان غلط في القياس مش في الملف).
 * ٢) بيرسم فعلًا على Canvas ببكسلات مش شفافة.
 * ٣) بيظهر على الشاشة: بيتعرض في Compose، وبنصوّر البكسلات بتاعته من الشاشة نفسها
 *    وبنعدّ اللي مختلف عن الخلفية — «موجود في المجلد» مش دليل.
 */
@RunWith(AndroidJUnit4::class)
class BadgesTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val tag = "WanasBadges"

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private val badges = listOf(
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

    /** خلفية معروفة عشان نقيس عليها بكسلات الشارة اللي ظهرت على الشاشة. */
    private val sheetBg = UiColor(0xFF202020)

    private fun decodeRaw(res: Int): Bitmap? =
        BitmapFactory.decodeResource(
            ctx.resources,
            res,
            BitmapFactory.Options().apply { inScaled = false },
        )

    @Test
    fun everyBadgeOpensAndRenders() {
        var decoded = 0
        var rendered = 0
        val bad = ArrayList<String>()
        for ((name, res) in badges) {
            val bmp: Bitmap? = decodeRaw(res)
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

    @Composable
    private fun BadgesBoard() {
        WanasTheme {
            WanasDirection {
                Box(
                    modifier = Modifier.fillMaxSize().background(sheetBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (chunk in badges.chunked(5)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                for ((name, res) in chunk) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(4.dp),
                                    ) {
                                        Image(
                                            painter = painterResource(res),
                                            contentDescription = name,
                                            modifier = Modifier
                                                .size(56.dp)
                                                .testTag("badge-$name"),
                                        )
                                        Text(text = name, fontSize = 9.sp, color = UiColor.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /** بكسل مختلف عن خلفية اللوحة؟ */
    private fun differs(r: Int, g: Int, b: Int): Boolean =
        kotlin.math.abs(r - 0x20) > 16 || kotlin.math.abs(g - 0x20) > 16 || kotlin.math.abs(b - 0x20) > 16

    @Test
    fun theFifteenBadgesShowOnScreen() {
        rule.setContent { BadgesBoard() }
        rule.waitForIdle()

        var painted = 0
        val blank = ArrayList<String>()
        for ((name, _) in badges) {
            val node = rule.onNodeWithTag("badge-$name")
            node.assertIsDisplayed()
            val pm = node.captureToImage().toPixelMap()
            var ink = 0
            for (x in 0 until pm.width) {
                for (y in 0 until pm.height) {
                    val c = pm[x, y]
                    if (differs((c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt())) ink++
                }
            }
            if (ink < 50) {
                blank.add("$name:ink=$ink")
                continue
            }
            painted++
            Log.i(tag, "BADGES_SCREEN_ONE name=$name ink=$ink")
        }
        Log.i(tag, "BADGES_SCREEN count=" + badges.size + " painted=" + painted + " blank=" + blank)
        assertEquals("كل شارة لازم تبان على الشاشة", badges.size, painted)
        assertTrue("مفيش شارة فاضية على الشاشة: $blank", blank.isEmpty())

        // لقطة للشاشة كلها كدليل بصري — بتتسحب من الجوب وتتراجع
        val inst = InstrumentationRegistry.getInstrumentation()
        val dm = ctx.resources.displayMetrics
        val bmp = inst.uiAutomation.takeScreenshot()
        Log.i(tag, "BADGES_SHOT DEVICE w=${dm.widthPixels} h=${dm.heightPixels} density=${dm.density}")
        var written = 0L
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "item-512-compose.png")
            put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(
                android.provider.MediaStore.Images.Media.RELATIVE_PATH,
                android.os.Environment.DIRECTORY_PICTURES + "/wanas",
            )
        }
        val uri = ctx.contentResolver.insert(
            android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values,
        )
        assertNotNull("لقطة الشارات لازم تتسجّل في المعرض", uri)
        uri?.let { u ->
            ctx.contentResolver.openOutputStream(u)?.use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            written = ctx.contentResolver.openInputStream(u)?.use { it.readBytes().size.toLong() } ?: 0L
        }
        // مقاس اللقطة = مقاس الشاشة الكامل (بأشرطة النظام)؛ displayMetrics بيستثنيهم
        assertTrue(
            "اللقطة لازم تغطي الشاشة: ${bmp.width}x${bmp.height} vs ${dm.widthPixels}x${dm.heightPixels}",
            bmp.width >= dm.widthPixels && bmp.height >= dm.heightPixels,
        )
        assertTrue("لقطة الشارات لازم تتكتب", written > 0)
        Log.i(
            tag,
            "BADGES_SCREEN ok=true count=" + badges.size + " painted=" + painted +
                " w=${bmp.width} h=${bmp.height} shot=item-512-compose.png bytes=$written",
        )
    }
}
