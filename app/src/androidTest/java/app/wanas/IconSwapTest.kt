package app.wanas

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalActivity
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.ui.icons.IonIcon
import app.wanas.ui.icons.WanasIcons
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٥٩٤ — إثبات إن أيقونات الشاشة اتغيّرت من Material لـIonicons، بالبكسل.
 *
 * كل زوج بيرسم القديم (Material) والجديد (Ionicons بنفس اسم RN) جنب بعض في نفس
 * التكوين، وبعدين:
 *  ١) كل أيقونة لازم يكون فيها حبر فعلاً (مش صورة فاضية) — عشان «فاضي ≠ مختلف».
 *  ٢) الصورتين لازم يختلفوا (متوسط فرق البكسل > ٢) — يعني الاستبدال حصل فعلاً.
 *  ٣) الصورة الجديدة لازم تكون أصل من الخريطة (WanasIcons.ion(name) != null).
 *
 * الماركر: ICON_SWAP ok=true pairs=9 changed=9
 *          ICON_SWAP_<slug> changed=1 mean=NN inkOld=NNN inkNew=NNN shot=NNN
 */
@RunWith(AndroidJUnit4::class)
class IconSwapTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasIconSwap"
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private data class Pair(val slug: String, val old: ImageVector, val name: String)

    /** نفس المواضع اللي اتغيّرت: ٥ تابات + ٤ أيقونات في الهيدر. */
    private val pairs = listOf(
        Pair("tab-home", Icons.Outlined.Home, "home-outline"),
        Pair("tab-video", Icons.Outlined.PlayCircle, "play-circle-outline"),
        Pair("tab-councils", Icons.Outlined.Mic, "mic-outline"),
        Pair("tab-chat", Icons.Outlined.Forum, "chatbubbles-outline"),
        Pair("tab-profile", Icons.Outlined.Person, "person-outline"),
        Pair("header-assistant", Icons.Outlined.LocalActivity, "sparkles-outline"),
        Pair("header-bell", Icons.Outlined.NotificationsNone, "notifications-outline"),
        Pair("header-search", Icons.Outlined.Search, "search-outline"),
        Pair("header-menu", Icons.Outlined.Menu, "menu-outline"),
    )

    private fun ink(bmp: Bitmap): Int {
        var n = 0
        for (y in 0 until bmp.height) {
            for (x in 0 until bmp.width) {
                val p = bmp.getPixel(x, y)
                val white = android.graphics.Color.red(p) > 245 &&
                    android.graphics.Color.green(p) > 245 &&
                    android.graphics.Color.blue(p) > 245
                // الخلفية بيضا: الحبر = بكسل معتم ومش أبيض. الفا لوحدها كانت بتعدّ الخلفية كلها.
                if (android.graphics.Color.alpha(p) > 40 && !white) n++
            }
        }
        return n
    }

    /** متوسط فرق البكسل بين صورتين بنفس المقاس. */
    private fun meanDiff(a: Bitmap, b: Bitmap): Double {
        val w = minOf(a.width, b.width)
        val h = minOf(a.height, b.height)
        var sum = 0L
        for (y in 0 until h) {
            for (x in 0 until w) {
                val pa = a.getPixel(x, y)
                val pb = b.getPixel(x, y)
                sum += Math.abs(android.graphics.Color.red(pa) - android.graphics.Color.red(pb))
                sum += Math.abs(android.graphics.Color.green(pa) - android.graphics.Color.green(pb))
                sum += Math.abs(android.graphics.Color.blue(pa) - android.graphics.Color.blue(pb))
            }
        }
        return sum.toDouble() / (w * h * 3)
    }

    /** صورة جنب بعض (قبل | بعد) في المعرض. */
    private fun save(name: String, left: Bitmap, right: Bitmap): Long {
        return try {
            val gap = 8
            val out = Bitmap.createBitmap(left.width + right.width + gap, maxOf(left.height, right.height), Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(out)
            canvas.drawColor(android.graphics.Color.WHITE)
            canvas.drawBitmap(left, 0f, 0f, null)
            canvas.drawBitmap(right, (left.width + gap).toFloat(), 0f, null)
            ctx.contentResolver.delete(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                MediaStore.Images.Media.DISPLAY_NAME + "=?",
                arrayOf(name),
            )
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/wanas")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return 0L
            ctx.contentResolver.openOutputStream(uri)?.use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            ctx.contentResolver.update(uri, values, null, null)
            ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().size.toLong() } ?: 0L
        } catch (t: Throwable) {
            Log.w(tag, "shot failed $name: ${t.message}")
            0L
        }
    }

    @Test
    fun everySwappedIconChangedOnScreen() {
        rule.setContent {
            Column(
                modifier = Modifier.background(Color.White).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                pairs.forEach { p ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = p.old,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(48.dp).testTag("old-${p.slug}"),
                        )
                        IonIcon(
                            name = p.name,
                            tint = Color.Black,
                            size = 48.dp,
                            modifier = Modifier.testTag("new-${p.slug}"),
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        // لقطة الشاشة بتحتاج إطار مرسوم فعلاً
        Thread.sleep(400)

        var changed = 0
        var pairsOk = 0
        for (p in pairs) {
            val resolved = WanasIcons.ion(p.name) != null
            val oldBmp = rule.onNodeWithTag("old-${p.slug}").captureToImage().asAndroidBitmap()
            val newBmp = rule.onNodeWithTag("new-${p.slug}").captureToImage().asAndroidBitmap()
            val inkOld = ink(oldBmp)
            val inkNew = ink(newBmp)
            val minInk = (oldBmp.width * oldBmp.height) / 50 // ٢٪ على الأقل
            val mean = meanDiff(oldBmp, newBmp)
            val shot = save("iconswap-${p.slug}.png", oldBmp, newBmp)
            val ok = resolved && inkOld >= minInk && inkNew >= minInk && mean > 2.0 && shot > 0
            if (mean > 2.0) changed++
            if (ok) pairsOk++
            Log.i(
                tag,
                "ICON_SWAP_${p.slug.replace('-', '_')} ok=$ok changed=${if (mean > 2.0) 1 else 0}" +
                    " resolved=$resolved mean=${"%.2f".format(mean)} inkOld=$inkOld inkNew=$inkNew" +
                    " minInk=$minInk shot=$shot",
            )
        }
        Log.i(tag, "ICON_SWAP ok=${pairsOk == pairs.size} pairs=${pairs.size} changed=$changed total=${pairs.size}")
        assertTrue("كل أيقونة اتغيّرت ولها أصل", pairsOk == pairs.size)
    }
}
