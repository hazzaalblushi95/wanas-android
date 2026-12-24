package app.wanas.ui

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

/**
 * تسجيل رسالة صوتية من الميكروفون.
 * بيسجّل AAC داخل MPEG_4 (.m4a) — نفس اللي التطبيق الحالي بيرفعه، وبيتقرا على أي مشغّل.
 */
class VoiceRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var file: File? = null
    var startedAt: Long = 0L
        private set

    val isRecording: Boolean get() = recorder != null

    fun start(): Boolean {
        if (recorder != null) return true
        val out = File(context.cacheDir, "voice-" + System.currentTimeMillis() + ".m4a")
        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        return try {
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setAudioEncodingBitRate(64_000)
            rec.setAudioSamplingRate(44_100)
            rec.setOutputFile(out.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            file = out
            startedAt = System.currentTimeMillis()
            android.util.Log.i("WanasVoice", "record start file=${out.name}")
            true
        } catch (e: Exception) {
            android.util.Log.e("WanasVoice", "record start failed ${e.message}")
            try { rec.release() } catch (_: Exception) {}
            recorder = null
            file = null
            false
        }
    }

    /** بيوقف التسجيل وبيرجّع الملف لو التسجيل طول كفاية، وغير كده null. */
    fun stop(minMillis: Long = 600L): File? {
        val rec = recorder ?: return null
        val out = file
        val took = System.currentTimeMillis() - startedAt
        recorder = null
        file = null
        return try {
            rec.stop()
            rec.release()
            android.util.Log.i("WanasVoice", "record stop took=${took}ms size=${out?.length()}")
            if (out == null || took < minMillis || out.length() < 512L) {
                out?.delete()
                android.util.Log.i("WanasVoice", "record too short, dropped")
                null
            } else out
        } catch (e: Exception) {
            android.util.Log.e("WanasVoice", "record stop failed ${e.message}")
            try { rec.release() } catch (_: Exception) {}
            out?.delete()
            null
        }
    }

    fun cancel() {
        val rec = recorder ?: return
        recorder = null
        try { rec.stop() } catch (_: Exception) {}
        try { rec.release() } catch (_: Exception) {}
        file?.delete()
        file = null
    }
}

/** فقاعة رسالة صوتية: تشغيل/إيقاف + المدة + زرار تفريغ. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VoiceBubble(
    url: String?,
    mine: Boolean,
    theme: ChatTheme,
    transcript: String?,
    transcribing: Boolean,
    onPlayed: () -> Unit,
    onTranscribe: () -> Unit,
    onLongPress: () -> Unit = {},
) {
    var playing by remember(url) { mutableStateOf(false) }
    var failed by remember(url) { mutableStateOf(false) }
    var player by remember(url) { mutableStateOf<android.media.MediaPlayer?>(null) }

    DisposableEffect(url) {
        onDispose {
            try { player?.stop() } catch (_: Exception) {}
            try { player?.release() } catch (_: Exception) {}
            player = null
        }
    }

    fun toggle() {
        if (url == null) { failed = true; return }
        val current = player
        if (current != null && playing) {
            current.pause()
            playing = false
            return
        }
        if (current != null) {
            current.start()
            playing = true
            return
        }
        try {
            val mp = android.media.MediaPlayer()
            mp.setDataSource(url)
            mp.setOnPreparedListener {
                it.start()
                playing = true
                android.util.Log.i("WanasVoice", "player started url=$url")
                onPlayed()
            }
            mp.setOnCompletionListener { playing = false }
            mp.setOnErrorListener { _, _, _ ->
                android.util.Log.e("WanasVoice", "player error url=$url")
                failed = true
                playing = false
                true
            }
            mp.prepareAsync()
            player = mp
        } catch (e: Exception) {
            android.util.Log.e("WanasVoice", "player threw ${e.message}")
            failed = true
        }
    }

    val tint = if (mine) theme.bubbleOutText else theme.bubbleInText
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 2.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .background(tint.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                .combinedClickable(onClick = { toggle() }, onLongClick = onLongPress)
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .semantics { contentDescription = "تشغيل الرسالة الصوتية" },
        ) {
            Text(if (playing) "⏸" else "▶", fontSize = 15.sp, color = tint)
            Spacer(Modifier.width(8.dp))
            Text(
                if (failed) "الصوت مش متاح" else "رسالة صوتية",
                style = MaterialTheme.typography.bodySmall,
                color = tint,
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            if (transcribing) "…" else "تفريغ",
            style = MaterialTheme.typography.bodySmall,
            color = tint.copy(alpha = 0.85f),
            fontSize = 11.sp,
            modifier = Modifier
                .clickable(enabled = !transcribing && !failed) { onTranscribe() }
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .semantics { contentDescription = "تفريغ الرسالة الصوتية" },
        )
    }
    if (!transcript.isNullOrBlank()) {
        // التفريغ ممكن يطلع عربي أو إنجليزي — اتجاه النص بيتحدد من حروفه،
        // وإلا النقطة في آخر جملة إنجليزية بتطلع في أولها جوه واجهة عربية
        val arabic = transcript.any { it in '\u0600'..'\u06FF' }
        Text(
            transcript,
            style = MaterialTheme.typography.bodySmall.copy(
                textDirection = if (arabic) TextDirection.ContentOrRtl else TextDirection.Ltr,
            ),
            color = tint.copy(alpha = 0.9f),
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
