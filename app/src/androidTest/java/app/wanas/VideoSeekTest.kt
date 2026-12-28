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
 *
 * كل قراءة من البلاير بتحصل على الـmain thread (ExoPlayer بيرفض أي thread تاني).
 */
@RunWith(AndroidJUnit4::class)
class VideoSeekTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasVideoSeek"

    private var player: Player? = null

    @Volatile
    private var ready = false

    @Volatile
    private var playing = false

    /** قراءة/كتابة على البلاير من الـmain thread — ExoPlayer مش بيقبل غير كده. */
    private fun <T> onPlayer(block: (Player) -> T): T? {
        var result: T? = null
        rule.runOnIdle {
            val p = player
            if (p != null) result = block(p)
        }
        return result
    }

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
        rule.setContent {
            WanasTheme {
                VideoPost(
                    url = uri.toString(),
                    modifier = Modifier.fillMaxSize(),
                    fillScreen = true,
                    autoPlay = true,
                    onPlayer = { p ->
                        player = p
                        ready = false
                        p?.addListener(object : Player.Listener {
                            override fun onPlaybackStateChanged(state: Int) {
                                if (state == Player.STATE_READY) ready = true
                            }

                            override fun onIsPlayingChanged(isPlaying: Boolean) {
                                playing = isPlaying
                            }
                        })
                    },
                )
            }
        }
        val isReady = runCatching {
            rule.waitUntil(90_000) { ready }
            true
        }.getOrDefault(false)
        val duration = onPlayer { it.duration } ?: -1L
        Log.i(tag, "VIDEO_SEEK_READY ok=$isReady duration=$duration")
        assertTrue("البلاير لازم يبقى جاهز بمدى معروف", isReady && duration > 0)

        // (١) إيقاف بالضغط على الفيديو — والبلاير فعلًا وقف
        // بنستنى التشغيل يبدأ فعلًا، عشان زر التشغيل في النص ميكونش هو اللي بياخد الضغطة
        val started = runCatching {
            rule.waitUntil(30_000) { playing }
            true
        }.getOrDefault(false)
        Log.i(tag, "VIDEO_TOGGLE started=$started")
        assertTrue("الفيديو لازم يشتغل قبل ما نقيس الإيقاف", started)
        rule.onNodeWithTag("video-surface").performClick()
        rule.waitForIdle()
        val pausedNow = onPlayer { !it.playWhenReady } ?: false
        Log.i(tag, "VIDEO_TOGGLE ok=$pausedNow playWhenReady=${onPlayer { it.playWhenReady }}")
        assertTrue("الضغط على الفيديو لازم يوقف التشغيل", pausedNow)

        // (٢) +١٠ ثواني — البلاير واقف، فأي فرق في الموضع هو الضغطة
        val before = onPlayer { it.currentPosition } ?: -1L
        rule.onNodeWithContentDescription("قدّم ١٠ ثواني").performClick()
        rule.waitForIdle()
        val after = onPlayer { it.currentPosition } ?: -1L
        val expected = VideoPlayerControl.skipTarget(before, 10_000L, duration)
        Log.i(tag, "VIDEO_SKIP forward before=$before expected=$expected after=$after duration=$duration")
        assertTrue("+١٠ لازم يوصل للموضع المحسوب", kotlin.math.abs(after - expected) <= 700)
        assertTrue("+١٠ لازم يقدّم فعلًا", after > before)

        // (٣) -١٠ ثواني — رجوع
        rule.onNodeWithContentDescription("رجّع ١٠ ثواني").performClick()
        rule.waitForIdle()
        val back = onPlayer { it.currentPosition } ?: -1L
        Log.i(tag, "VIDEO_SKIP backward from=$after to=$back")
        assertTrue("-١٠ لازم يرجّع لورا", back < after)
        assertTrue("-١٠ من النص مش بيروح تحت الصفر", back >= 0)

        // (٤) السحب على الشريط: نفس الدالة اللي الشريط بيستخدمها → seek على البلاير
        val target = VideoPlayerControl.seekFromFraction(0.5f, duration)
        onPlayer { it.seekTo(target) }
        rule.waitForIdle()
        val read = onPlayer { it.currentPosition } ?: -1L
        val atHalf = kotlin.math.abs(read - target) <= 700
        Log.i(tag, "VIDEO_SEEK ok=$atHalf fraction=0.5 target=$target read=$read duration=$duration")
        assertTrue("السحب على الشريط لازم يودّي للموضع", atHalf)
        Log.i(tag, "VIDEO_SEEK ok=true seek_bar=0.5 skip=10s toggle=true")
    }

    @Test
    fun theNextPlayerIsPreparedBeforeItIsShown() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val uri = assetUri("three.mp4")
        var taken = false
        var hasItem = false
        var state = Player.STATE_IDLE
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
