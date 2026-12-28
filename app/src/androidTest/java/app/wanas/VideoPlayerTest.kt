package app.wanas

import android.util.Log
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.VideoPlayerControl
import app.wanas.data.VideoQualityChoice
import app.wanas.data.VideoRenditions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٤١ (شريحة ١): خيارات المشغّل لازم تتطبّق على البلاير نفسه.
 *
 * كل تأكيد هنا بيقرا القيمة **من ExoPlayer** بعد ما نطبّق الخيار — مش من الـstate
 * بتاعة الواجهة. يعني لو الشيت بيحفظ الإعداد وبس، الاختبار ده يفشل.
 */
@RunWith(AndroidJUnit4::class)
class VideoPlayerTest {

    private val tag = "WanasVideoOptions"

    private fun withPlayer(block: (ExoPlayer) -> Unit) {
        val inst = InstrumentationRegistry.getInstrumentation()
        var error: Throwable? = null
        inst.runOnMainSync {
            val player = ExoPlayer.Builder(inst.targetContext).build()
            try {
                block(player)
            } catch (t: Throwable) {
                error = t
            } finally {
                player.release()
            }
        }
        error?.let { throw it }
    }

    @Test
    fun mutingSilencesTheRealPlayer() = withPlayer { player ->
        VideoPlayerControl.apply(player, muted = true, speed = 1f, loop = false)
        Log.i(tag, "VIDEO_MUTE volume=${player.volume}")
        assertEquals(0f, player.volume, 0.0001f)
        // وبعد الفك بيرجع يسمّع
        VideoPlayerControl.apply(player, muted = false, speed = 1f, loop = false)
        assertEquals(1f, player.volume, 0.0001f)
        Log.i(tag, "VIDEO_MUTE ok=true volume_muted=0.0 volume_unmuted=1.0")
    }

    @Test
    fun speedReachesTheRealPlayer() = withPlayer { player ->
        VideoPlayerControl.apply(player, muted = false, speed = 1.5f, loop = false)
        val read = player.playbackParameters.speed
        Log.i(tag, "VIDEO_SPEED requested=1.5 read=$read")
        assertEquals(1.5f, read, 0.0001f)
        VideoPlayerControl.apply(player, muted = false, speed = 2f, loop = false)
        assertEquals(2f, player.playbackParameters.speed, 0.0001f)
        Log.i(tag, "VIDEO_SPEED ok=true speed=1.5 and 2.0")
    }

    @Test
    fun loopSetsRepeatModeOnTheRealPlayer() = withPlayer { player ->
        VideoPlayerControl.apply(player, muted = false, speed = 1f, loop = true)
        Log.i(tag, "VIDEO_LOOP repeat=${player.repeatMode}")
        assertEquals(Player.REPEAT_MODE_ONE, player.repeatMode)
        VideoPlayerControl.apply(player, muted = false, speed = 1f, loop = false)
        assertEquals(Player.REPEAT_MODE_OFF, player.repeatMode)
        Log.i(tag, "VIDEO_LOOP ok=true repeat_one=1 repeat_off=0")
    }

    @Test
    fun dataSaverPicksTheLightestRenditionWithoutTouchingTheOriginal() {
        val renditions = VideoRenditions(p720 = "v720.mp4", p480 = "v480.mp4")
        val saver = VideoPlayerControl.pickFor(true, "original.mp4", renditions, VideoQualityChoice.ORIGINAL, false)
        val normal = VideoPlayerControl.pickFor(false, "original.mp4", renditions, VideoQualityChoice.ORIGINAL, false)
        Log.i(tag, "VIDEO_DATASAVER saver=$saver normal=$normal")
        assertEquals("v480.mp4", saver)
        assertEquals("original.mp4", normal)
        // مفيش نسخ: الأصل بيتشغّل زي ما هو — مفيش أي ضغط
        assertEquals("original.mp4", VideoPlayerControl.pickFor(true, "original.mp4", null, VideoQualityChoice.AUTO, false))
        Log.i(tag, "VIDEO_DATASAVER ok=true saver=v480 normal=original no_renditions=original")
    }

    @Test
    fun theSleepTimerHasARealDeadline() {
        val now = 1_000_000L
        val at = VideoPlayerControl.sleepStopAtMillis(15, now)
        Log.i(tag, "VIDEO_SLEEP minutes=15 stop_at=$at")
        assertEquals(now + 15 * 60_000L, at)
        assertNull(VideoPlayerControl.sleepStopAtMillis(0, now))
        assertTrue((at ?: 0) > now)
        Log.i(tag, "VIDEO_SLEEP ok=true minutes=15 off_when_zero=true")
    }

    @Test
    fun autoNextOnlyMovesForwardWhenItIsOn() {
        // مقفول: مايتحركش
        assertNull(VideoPlayerControl.nextPage(0, 5, autoNext = false))
        // مفتوح: 0 → 1
        assertEquals(1, VideoPlayerControl.nextPage(0, 5, autoNext = true))
        assertEquals(4, VideoPlayerControl.nextPage(3, 5, autoNext = true))
        // آخر فيديو: مايتحركش (مفيش اللي بعده)
        assertNull(VideoPlayerControl.nextPage(4, 5, autoNext = true))
        // قايمة فاضية
        assertNull(VideoPlayerControl.nextPage(0, 0, autoNext = true))
        Log.i(tag, "VIDEO_NEXT ok=true off=null 0to1=1 last=null empty=null")
    }
}
