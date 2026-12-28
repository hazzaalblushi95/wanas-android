package app.wanas.data

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

/**
 * نغمة المكالمة الواردة واهتزازها — نفس اللي في RN:
 * ملف `assets/sounds/ring.wav` نفسه (بقى `res/raw/ring.wav`) بيتكرر،
 * والاهتزاز بنمط `[0, 600, 700]` بيتكرر.
 */
object CallRing {

    const val TAG = "WanasCallRing"

    /** نفس نمط RN بالظبط: وقفة، ٦٠٠ هزّة، ٧٠٠ سكون — بيتكرر. */
    val PATTERN = longArrayOf(0L, 600L, 700L)

    fun play(context: Context): MediaPlayer? = try {
        val player = MediaPlayer.create(context, app.wanas.R.raw.ring)
        player?.isLooping = true
        player?.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        player?.start()
        Log.i(TAG, "CALL_RING sound_started=" + (player != null) + " looping=" + (player?.isLooping == true))
        player
    } catch (e: Exception) {
        Log.e(TAG, "CALL_RING_SOUND_FAILED " + e.message)
        null
    }

    fun stop(player: MediaPlayer?) {
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        }
    }

    fun vibrator(context: Context): Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    fun vibrate(context: Context) {
        val v = vibrator(context) ?: return
        if (!v.hasVibrator()) return
        try {
            v.vibrate(VibrationEffect.createWaveform(PATTERN, 0))
            Log.i(TAG, "CALL_RING vibrate=true pattern=" + PATTERN.joinToString(","))
        } catch (e: Exception) {
            Log.e(TAG, "CALL_RING_VIBRATE_FAILED " + e.message)
        }
    }

    fun stopVibrate(context: Context) {
        try {
            vibrator(context)?.cancel()
        } catch (_: Exception) {
        }
    }
}
