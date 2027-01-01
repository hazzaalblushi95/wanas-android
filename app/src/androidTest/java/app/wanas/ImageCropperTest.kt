package app.wanas

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.ImageCrop
import app.wanas.ui.ImageCropperBody
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.cropperFrameWidth
import app.wanas.ui.cropperPreviewSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٤٨ — مكوّن image-cropper: قص وتموضع للصورة الشخصية والغلاف.
 * المكافئ لـ`components/image-cropper.tsx`: أصغر تكبير بيغطي الإطار، السحب محدود،
 * ± ١٥٪ و تدوير ٩٠° وإعادة ضبط، والمخرج ١٠٨٠ للدايرة و١٩٢٠ للغلاف من غير تكبير فوق الأصل.
 */
@RunWith(AndroidJUnit4::class)
class ImageCropperTest {

    private val tag = "WanasCropTest"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    /** صورة ٤٠٠×٣٠٠ بأربع مناطق ملوّنة عشان نعرف بنقص منين بالظبط. */
    private fun quadBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val p = android.graphics.Paint()
        p.color = Color.RED
        canvas.drawRect(0f, 0f, 200f, 150f, p)
        p.color = Color.GREEN
        canvas.drawRect(200f, 0f, 400f, 150f, p)
        p.color = Color.BLUE
        canvas.drawRect(0f, 150f, 200f, 300f, p)
        p.color = Color.YELLOW
        canvas.drawRect(200f, 150f, 400f, 300f, p)
        return bmp
    }

    @Test
    fun theFrameMathMatchesReactNative() {
        val frameW = cropperFrameWidth(400f, "circle")
        val frameH = frameW
        val min = ImageCrop.minScale(frameW, frameH, 400f, 300f)
        // الصورة أعرض من الإطار → أصغر تكبير = تغطية الارتفاع
        val expectedMin = maxOf(frameW / 400f, frameH / 300f)
        val clamped = ImageCrop.clamp(min * 2f, 5000f, -5000f, 400f, 300f, frameW, frameH)
        val maxX = (400f * min * 2f - frameW) / 2f
        val maxY = (300f * min * 2f - frameH) / 2f
        val ok = Math.abs(min - expectedMin) < 0.0001f &&
            Math.abs(clamped.x - maxX) < 0.0001f &&
            Math.abs(clamped.y + maxY) < 0.0001f &&
            ImageCrop.zoomPercent(min, min) == 100 &&
            ImageCrop.zoomPercent(min * 1.15f, min) == 115
        Log.i(tag, "CROP_MATH ok=$ok min=$min expected=$expectedMin maxX=$maxX clampedX=${clamped.x} zoom=${ImageCrop.zoomPercent(min * 1.15f, min)}")
        assertTrue("حساب الإطار مش زي RN", ok)
        assertEquals(320f, frameW, 0.001f)
        assertEquals(100, ImageCrop.zoomPercent(min, min))
    }

    @Test
    fun theCropRectAndOutputFollowTheReactNativeNumbers() {
        val frameW = 300f
        val frameH = 300f
        val min = ImageCrop.minScale(frameW, frameH, 400f, 300f) // = 1.0
        val rect = ImageCrop.cropRect(min, 0f, 0f, 400, 300, frameW, frameH)
        // في المنتصف: ٣٠٠×٣٠٠ من صورة ٤٠٠×٣٠٠ → x=50
        val outAvatar = ImageCrop.outputWidth(rect.w, ImageCrop.targetFor("circle"))
        val outCover = ImageCrop.outputWidth(2000, ImageCrop.targetFor("cover"))
        val ok = rect.x == 50 && rect.y == 0 && rect.w == 300 && rect.h == 300 &&
            outAvatar == 300 && outCover == 1920 && ImageCrop.targetFor("circle") == 1080
        Log.i(tag, "CROP_RECT ok=$ok rect=${rect.x},${rect.y},${rect.w},${rect.h} out_avatar=$outAvatar out_cover=$outCover")
        assertEquals(50, rect.x)
        assertEquals(300, rect.w)
        assertEquals(1920, outCover)
        assertEquals(1080, ImageCrop.targetFor("circle"))
    }

    @Test
    fun theCropCutsTheRightAreaAndRotateSwapsSides() {
        val src = quadBitmap()
        val cut = ImageCrop.crop(src, ImageCrop.Rect(200, 150, 200, 150), 200)
        val topLeft = cut.getPixel(5, 5)
        val rotated = ImageCrop.rotate90(src)
        val ok = cut.width == 200 && cut.height == 150 &&
            topLeft == Color.YELLOW &&
            rotated.width == 300 && rotated.height == 400
        Log.i(tag, "CROP_BITMAP ok=$ok cut=${cut.width}x${cut.height} px=${Integer.toHexString(topLeft)} rot=${rotated.width}x${rotated.height}")
        assertEquals(200, cut.width)
        assertEquals(Color.YELLOW, topLeft)
        assertEquals(300, rotated.width)
        assertEquals(400, rotated.height)
    }

    @Test
    fun theCropScalesDownOnlyWhenTheCropIsBiggerThanTheTarget() {
        val src = quadBitmap()
        val wide = ImageCrop.crop(src, ImageCrop.Rect(0, 0, 400, 300), 200)
        val untouched = ImageCrop.crop(src, ImageCrop.Rect(0, 0, 400, 300), 400)
        val ok = wide.width == 200 && wide.height == 150 && untouched.width == 400
        Log.i(tag, "CROP_SCALE ok=$ok down=${wide.width}x${wide.height} same=${untouched.width}x${untouched.height}")
        assertEquals(200, wide.width)
        assertEquals(400, untouched.width)
    }

    @Test
    fun thePreviewKeepsTheReactNativeShape() {
        val circle = cropperPreviewSize(320f, "circle")
        val cover = cropperPreviewSize(360f, "cover")
        val ok = Math.abs(circle.width - 72f) < 0.01f && Math.abs(circle.height - 72f) < 0.01f &&
            Math.abs(cover.width - 160f) < 0.01f && Math.abs(cover.height - (360f / 3f) * (160f / 360f)) < 0.01f
        Log.i(tag, "CROP_PREVIEW ok=$ok circle=${circle.width}x${circle.height} cover=${cover.width}x${cover.height}")
        assertTrue("معاينة الشكل النهائي مش زي RN", ok)
    }

    @Test
    fun theButtonsZoomRotateResetAndConfirm() {
        val src = quadBitmap()
        var done: Bitmap? = null
        var cancelled = false
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        ImageCropperBody(
                            bitmap = src,
                            shape = "circle",
                            onCancel = { cancelled = true },
                            onDone = { done = it },
                            frameWidthDp = 320f,
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        fun pct(expected: String): Boolean = runCatching {
            rule.onAllNodesWithTag("crop-zoom-pct")[0].assertTextEquals(expected)
            true
        }.getOrDefault(false)
        val start = pct("100%")
        rule.onAllNodesWithTag("crop-zoom-in")[0].performClick()
        rule.waitForIdle()
        val afterZoom = pct("115%")
        rule.onAllNodesWithTag("crop-rotate")[0].performClick()
        rule.waitForIdle()
        val afterRotate = pct("100%")
        rule.onAllNodesWithTag("crop-zoom-out")[0].performClick()
        rule.waitForIdle()
        val afterOut = pct("100%")
        rule.onAllNodesWithTag("crop-reset")[0].performClick()
        rule.waitForIdle()
        val afterReset = pct("100%")
        rule.onAllNodesWithTag("crop-done")[0].performClick()
        rule.waitForIdle()
        val ok = start && afterZoom && afterRotate && afterOut && afterReset &&
            done != null && done!!.width == 300 && done!!.height == 300 && !cancelled
        Log.i(tag, "CROP_BUTTONS ok=$ok start=$start zoom=$afterZoom rotate=$afterRotate out=$afterOut reset=$afterReset out_bitmap=${done?.width}x${done?.height}")
        assertTrue("شريط التكبير مابدأش على ١٠٠٪", start)
        assertTrue("زرار التكبير مش +١٥٪", afterZoom)
        assertTrue("التدوير مارجّعش المقياس", afterRotate)
        assertTrue("إعادة الضبط مش ١٠٠٪", afterReset)
        assertTrue("مخرج القص مش ٣٠٠×٣٠٠", done != null && done!!.width == 300 && done!!.height == 300)
    }

    @Test
    fun theCancelButtonClosesWithoutCrop() {
        var done: Bitmap? = null
        var cancelled = false
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        ImageCropperBody(
                            bitmap = quadBitmap(),
                            shape = "cover",
                            onCancel = { cancelled = true },
                            onDone = { done = it },
                            frameWidthDp = 360f,
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onAllNodesWithTag("crop-cancel")[0].performClick()
        rule.waitForIdle()
        Log.i(tag, "CROP_CANCEL ok=${cancelled && done == null} cancelled=$cancelled done=${done != null}")
        assertTrue("الإلغاء ماقفلش", cancelled)
        assertTrue("الإلغاء عمل قص", done == null)
    }
}
