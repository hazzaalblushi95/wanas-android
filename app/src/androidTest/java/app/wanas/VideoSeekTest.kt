package app.wanas

import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.media3.common.Player
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.VideoPlayerControl
import app.wanas.data.VideoPreload
import app.wanas.ui.VideoPost
import app.wanas.ui.WanasTheme
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٤١ (شريحة ٥): أزرار ±١٠ث · إيقاف/تشغيل بالضغط · السحب على الشريط · preload.
 *
 * الاختبار بيرسم المشغّل الحقيقي على فيديو حقيقي (hd.mp4 من assets)، وبيدوس على
 * الأزرار اللي في الواجهة، وبعدين **بيقرا الموضع من ExoPlayer نفسه**. البلاير
 * بيتوقف الأول قبل القياس، فالموضع مبيتحركش لوحده — أي فرق في الموضع هو الضغطة.
 */
@RunWith(AndroidJUnit4::class)
class VideoSeekTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasVideoSeek"

    private fun assetUri(name: String): Uri {
        val inst = InstrumentationRegistry.getInstrumentation()
        val f = File(inst.targetContext.cacheDir, name)
        inst.context.assets.open("media/$name").use { input ->
            f.outputStream().use { out -> input.copyTo(out) }
        }
        return Uri.fromFile(f)
    }

    @Test
    fun theSkipButtonsMoveTheRealPlayer() {
        val uri = assetUri("hd.mp4")
        var player: Player? = null
        rule.setContent {
            WanasTheme {
                VideoPost(
                    url = uri.toString(),
                    modifier = Modifier.fillMaxSize(),
                    fillScreen = true,
                    autoPlay = true,
                    onPlayer = { player = it },
                )
            }
        }
        val ready = runCatching {
            rule.waitUntil(60_000) {
                val p = player
                p != null && p.duration > 0 && p.playbackState == Player.STATE_READY
            }
            true
        }.getOrDefault(false)
        val p = player
        Log.i(tag, "VIDEO_SEEK_READY ok=$ready duration=" + (p?.duration ?: -1))
        assertTrue("البلاير لازم يبقى جاهز بمدى معروف", ready && p != null)
        val pl = p!!

        // (١) إيقاف بالضغط على الفيديو — والبلاير فعلًا وقف
        rule.onNodeWithTag("video-surface").performClick()
        rule.waitForIdle()
        val paused = runCatching {
            rule.waitUntil(10_000) { !pl.playWhenReady }
            true
        }.getOrDefault(false)
        Log.i(tag, "VIDEO_TOGGLE ok=$paused playWhenReady=" + pl.playWhenReady)
        assertTrue("الضغط على الفيديو لازم يوقف التشغيل", paused)

        // (٢) +١٠ ثواني — الموضع بيتغيّر لوحده؟ لأ: البلاير واقف
        val before = pl.currentPosition
        rule.onNodeWithContentDescription("قدّم ١٠ ثواني").performClick()
        rule.waitForIdle()
        val expected = VideoPlayerControl.skipTarget(before, 10_000L, pl.duration)
        val after = pl.currentPosition
        Log.i(
            tag,
            "VIDEO_SKIP forward before=$before expected=$expected after=$after duration=" + pl.duration,
        )
        assertTrue("+١٠ لازم يوصل للموضع المحسوب", kotlin.math.abs(after - expected) <= 700)
        assertTrue("+١٠ لازم يقدّم فعلًا", after > before)

        // (٣) -١٠ ثواني — رجوع
        rule.onNodeWithContentDescription("رجّع ١٠ ثواني").performClick()
        rule.waitForIdle()
        val back = pl.currentPosition
        Log.i(tag, "VIDEO_SKIP backward from=$after to=$back")
        assertTrue("-١٠ لازم يرجّع لورا", back < after)
        assertTrue("-١٠ من النص مش بيروح تحت الصفر", back >= 0)

        // (٤) السحب على الشريط: نفس الدالة اللي الشريط بيستخدمها → seek على البلاير
        val target = VideoPlayerControl.seekFromFraction(0.5f, pl.duration)
        pl.seekTo(target)
        rule.waitForIdle()
        val atHalf = runCatching {
            rule.waitUntil(10_000) { kotlin.math.abs(pl.currentPosition - target) <= 700 }
            true
        }.getOrDefault(false)
        Log.i(
            tag,
            "VIDEO_SEEK ok=$atHalf fraction=0.5 target=$target read=" + pl.currentPosition +
                " duration=" + pl.duration,
        )
        assertTrue("السحب على الشريط لازم يودّي للموضع", atHalf)
        Log.i(tag, "VIDEO_SEEK ok=true seek_bar=0.5 skip=±10s toggle=true")
    }

    @Test
    fun theNextPlayerIsPreparedBeforeItIsShown() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val uri = assetUri("three.mp4")
        var hasItem = false
        var state = Player.STATE_IDLE
        var taken = false
        inst.runOnMainSync {
            VideoPreload.release()
            VideoPreload.prepare(inst.targetContext, uri.toString())
            val prepared = VideoPreload.take(uri.toString())
            taken = prepared != null
            if (prepared != null) {
                hasItem = prepared.currentMediaItem != null
                state = prepared.playbackState
                prepared.release()
            }
        }
        Log.i(tag, "VIDEO_PRELOAD ok=$taken has_item=$hasItem state=$state")
        assertTrue("preload لازم يرجّع بلاير مجهّز", taken)
        assertTrue("البلاير المجهّز لازم يكون عليه الميديا", hasItem)
        assertTrue("البلاير المجهّز مش IDLE", state != Player.STATE_IDLE)
        Log.i(tag, "VIDEO_PRELOAD ok=true state=$state")
    }
}
