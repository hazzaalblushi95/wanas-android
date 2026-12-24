package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

/**
 * مشغل الفيديو — Media3 ExoPlayer على نفس الرابط الموقّع اللي بترجّعه media-sign.
 * البلاير بيتعمل وقت ما البطاقة تترسم وبيتحرر أول ما تخرج من الشاشة.
 */
@Composable
fun VideoPost(
    url: String?,
    modifier: Modifier = Modifier,
    fillScreen: Boolean = false,
    autoPlay: Boolean = false,
    onProgress: ((Float) -> Unit)? = null,
) {
    val c = LocalWanasColors.current
    val context = LocalContext.current
    var isPlaying by remember(url) { mutableStateOf(false) }
    var ready by remember(url) { mutableStateOf(false) }
    var stateName by remember(url) { mutableStateOf("IDLE") }
    // المقاس من الفيديو نفسه — مش 16:9 ثابت. الافتراضي 16:9 لحد ما الميتاداتا توصل.
    var ratio by remember(url) { mutableStateOf(16f / 9f) }
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val maxHeight = if (fillScreen) screenHeight else screenHeight * 0.65f

    if (url == null) {
        VideoPlaceholder("بنجهّز الفيديو…", modifier)
        return
    }

    val player = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            prepare()
            playWhenReady = autoPlay
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            val total = player.duration
            if (total > 0) onProgress?.invoke(player.currentPosition.toFloat() / total.toFloat())
            kotlinx.coroutines.delay(250)
        }
    }

    LaunchedEffect(autoPlay) {
        if (autoPlay) player.play() else player.pause()
    }

    DisposableEffect(url) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                ready = state == Player.STATE_READY
                stateName = when (state) {
                    Player.STATE_IDLE -> "IDLE"
                    Player.STATE_BUFFERING -> "BUFFERING"
                    Player.STATE_READY -> "READY"
                    Player.STATE_ENDED -> "ENDED"
                    else -> "?"
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                stateName = "ERROR:" + error.errorCodeName
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.height > 0 && videoSize.width > 0) {
                    val r = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
                    if (r.isFinite() && r > 0f) ratio = r
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // ارتفاع محسوب بالإيد: عرض البطاقة × النسبة، ومحكوم بسقف ٦٥٪ من الشاشة.
    // aspectRatio لوحده بيتخطى السقف لأنه بيحسب الطول من العرض بعد القيود.
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val frameWidth = maxWidth
        val natural = if (fillScreen) maxHeight else if (ratio > 0f) frameWidth / ratio else frameWidth * 9f / 16f
        val capped = natural > maxHeight
        val frameHeight = if (capped) maxHeight else natural
        // لما الطول يتحدد بالسقف، العرض بيتحسب من الطول — وإلا الفيديو الرأسي بيتحط في إطار أعرض منه ويطلع شرايط سودا
        val frameWidthDp = if (capped) frameHeight * ratio else frameWidth
        Box(
            modifier = Modifier
                .width(frameWidthDp)
                .height(frameHeight)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black),
        ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        if (!isPlaying) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(
                    onClick = {
                        if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
                        player.playWhenReady = true
                        player.play()
                    },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(c.gold),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "تشغيل الفيديو",
                        tint = Color(0xFF000000),
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        }
        if (app.wanas.BuildConfig.DEBUG && !fillScreen) Text(
            text = stateName + (if (isPlaying) " · بيتشغل" else " · واقف"),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White,
            fontSize = 9.sp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .background(Color.Black.copy(alpha = 0.6f))
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .semantics { contentDescription = "حالة الفيديو" },
        )
        if (!ready) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                Text(
                    "بنجهّز الفيديو…",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.5f)),
                )
            }
        }
        }
    }
}

@Composable
private fun VideoPlaceholder(label: String, modifier: Modifier = Modifier) {
    val c = LocalWanasColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface2),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = c.muted)
    }
}
