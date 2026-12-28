package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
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
import androidx.compose.foundation.clickable
import android.util.Log
import app.wanas.data.VideoQuality
import app.wanas.data.VideoQualityChoice
import app.wanas.data.VideoRenditions
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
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
    /** نسخ 720/480 (posts.music.rd بعد التوقيع) — الأصل بيفضل زي ما هو. */
    renditions: VideoRenditions? = null,
    /** كتم الصوت — بيتطبّق على البلاير نفسه. */
    muted: Boolean = false,
    /** سرعة التشغيل (0.5× … 2×) — بتتطبّق على البلاير نفسه. */
    speed: Float = 1f,
    /** تكرار الفيديو — repeatMode على البلاير نفسه. */
    loop: Boolean = false,
    /** موفّر البيانات: بيجبر الأخف المتاح من غير أي ضغط للأصل. */
    dataSaver: Boolean = false,
    /** «عرض نضيف» — بيخفي طبقات المشغّل (الجودة · ±١٠ث · زر التشغيل) فعلًا. */
    purity: Boolean = false,
    /** لما الفيديو يخلص — التبويب بيستخدمه في «التالي تلقائي». */
    onEnded: (() -> Unit)? = null,
    /** البلاير نفسه بره — التبويب بيستخدمه في السحب على شريط التقدم. */
    onPlayer: ((Player?) -> Unit)? = null,
) {
    val c = LocalWanasColors.current
    val context = LocalContext.current
    // الجودة: اختيار المستخدم، أو تلقائي حسب الشبكة — نفس منطق RN
    var choice by remember { mutableStateOf(VideoQuality.choice(context)) }
    val cellular = remember(url) { VideoQuality.isCellular(context) }
    val playback = remember(url, renditions, choice, cellular, dataSaver) {
        app.wanas.data.VideoPlayerControl.pickFor(dataSaver, url, renditions, choice, cellular)
    }
    val qualityLabel = remember(playback, url, renditions) { VideoQuality.label(playback, url, renditions) }
    LaunchedEffect(playback, choice) {
        Log.i(
            "WanasVideo",
            "VIDEO_QUALITY_PICK choice=" + choice.key + " label=" + qualityLabel +
                " has_renditions=" + (renditions?.isEmpty == false) + " cellular=" + cellular,
        )
    }
    var isPlaying by remember(url) { mutableStateOf(false) }
    var ready by remember(url) { mutableStateOf(false) }
    // المقاس من الفيديو نفسه — مش 16:9 ثابت. الافتراضي 16:9 لحد ما الميتاداتا توصل.
    // 0 = الميتاداتا لسه ما وصلتش — بنحجز إطار رأسي لحد ما توصل بدل ١٦:٩ غلط
    var ratio by remember(url) { mutableStateOf(0f) }
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val maxHeight = if (fillScreen) screenHeight else screenHeight * 0.65f

    if (playback == null) {
        VideoPlaceholder("بنجهّز الفيديو…", modifier)
        return
    }

    val player = remember(playback) {
        // لو البلاير ده اتجهّز قبل العرض (preload) بناخده زي ما هو بدل ما نعمله من جديد
        val prepared = app.wanas.data.VideoPreload.take(playback)
        val p = prepared ?: ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(playback))
            prepare()
        }
        p.apply {
            playWhenReady = autoPlay
            repeatMode = Player.REPEAT_MODE_OFF
        }
        Log.i(
            "WanasVideo",
            "VIDEO_PLAYER ready url=" + playback.takeLast(48) + " preloaded=" + (prepared != null),
        )
        p
    }

    DisposableEffect(player) {
        onPlayer?.invoke(player)
        onDispose { onPlayer?.invoke(null) }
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

    // كل خيار في الشيت بيوصل للبلاير هنا — واللوج بيقول القيمة المقروءة من البلاير نفسه
    LaunchedEffect(muted, speed, loop) {
        app.wanas.data.VideoPlayerControl.apply(player, muted, speed, loop)
        Log.i(
            "WanasVideo",
            "VIDEO_APPLY muted=" + muted + " speed=" + player.playbackParameters.speed +
                " volume=" + player.volume + " repeat=" + player.repeatMode,
        )
    }

    DisposableEffect(playback) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                ready = state == Player.STATE_READY
                if (state == Player.STATE_ENDED) {
                    Log.i("WanasVideo", "VIDEO_ENDED url=" + playback)
                    onEnded?.invoke()
                }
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
        val known = ratio > 0f
        val natural = if (fillScreen) maxHeight else if (known) frameWidth / ratio else maxHeight
        val capped = natural > maxHeight
        val frameHeight = if (capped) maxHeight else natural
        // لما الطول يتحدد بالسقف، العرض بيتحسب من الطول — وإلا الفيديو الرأسي بيتحط في إطار أعرض منه ويطلع شرايط سودا
        val frameWidthDp = when {
            fillScreen -> frameWidth
            !known -> (frameHeight * 9f / 16f).coerceAtMost(frameWidth)
            capped -> (frameHeight * ratio).coerceAtMost(frameWidth)
            else -> frameWidth
        }
        Box(
            modifier = Modifier
                .align(Alignment.Center)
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
        // ضغطة على الفيديو = إيقاف/تشغيل (زي centerPlay في RN) — والتحكم بياخد الأولوية فوقها
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("video-surface")
                .clickable {
                    val to = if (player.isPlaying || player.playWhenReady) {
                        player.pause(); false
                    } else {
                        if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
                        player.play(); true
                    }
                    Log.i(
                        "WanasVideo",
                        "VIDEO_TOGGLE ok=true playWhenReady=" + player.playWhenReady +
                            " wanted=" + to + " position=" + player.currentPosition,
                    )
                },
        )
        // شريحة الجودة: بتوريك اللي شغال فعلًا، والضغط بيلفّ بين تلقائي/الأصلي/720/480
        // «عرض نضيف» بيخفيها — مش بيتخزن الإعداد وخلاص
        if (!purity) Text(
            text = qualityLabel,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.Black.copy(alpha = 0.55f))
                .sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                .clickable {
                    choice = VideoQuality.next(context)
                }
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .semantics { contentDescription = "جودة الفيديو " + qualityLabel },
        )
        // ±١٠ ثواني — نفس أزرار RN بالظبط (skip(-10) / skip(10))
        if (!purity) androidx.compose.foundation.layout.Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 8.dp, bottom = 8.dp),
        ) {
            for ((label, delta) in listOf("رجّع ١٠ ثواني" to -10_000L, "قدّم ١٠ ثواني" to 10_000L)) {
                Text(
                    text = if (delta < 0) "−١٠" else "+١٠",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                        .clickable {
                            val target = app.wanas.data.VideoPlayerControl.skipTarget(
                                player.currentPosition,
                                delta,
                                player.duration,
                            )
                            player.seekTo(target)
                            Log.i(
                                "WanasVideo",
                                "VIDEO_SKIP ok=true delta=" + delta + " to=" + target +
                                    " duration=" + player.duration,
                            )
                        }
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                        .semantics { contentDescription = label },
                )
            }
        }
        if (!isPlaying && !purity) {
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
