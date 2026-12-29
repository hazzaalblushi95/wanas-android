package app.wanas.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import app.wanas.data.ClipChrome
import app.wanas.data.ClipGeometry
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * بند ٣٠: مشغّل اللقطات — `rn/components/clip-player.tsx`.
 *
 * مقاسين (٩:١٦ / ١٦:٩) · ضغطة تشغيل/إيقاف · ضغطة مطوّلة وضع الصفاء · ملء شاشة بيخفّي الأزرار ·
 * سرعة بتلف · شريط تقدم بالزمن · ±١٠ ثواني · سحب رأسي للتالي/السابق بقرار وهندسة `ClipGeometry`.
 */
@Composable
fun ClipPlayerScreen(
    uri: String,
    title: String?,
    authorName: String?,
    onClose: () -> Unit,
    onNext: (() -> Unit)? = null,
    onPrev: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val cfg = LocalConfiguration.current
    val context = LocalContext.current
    var state by remember(uri) { mutableStateOf(ClipChrome.State()) }
    val box = remember(cfg.screenWidthDp, cfg.screenHeightDp, state.portrait) {
        ClipGeometry.reelBox(cfg.screenWidthDp.toDouble(), cfg.screenHeightDp.toDouble(), state.portrait)
    }
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_OFF
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    LaunchedEffect(state.playing) { player.playWhenReady = state.playing }
    LaunchedEffect(state.muted) { player.volume = if (state.muted) 0f else 1f }
    LaunchedEffect(state.speed) { player.setPlaybackSpeed(state.speed) }
    LaunchedEffect(player) {
        while (true) {
            state = state.copy(posMs = player.currentPosition, durMs = player.duration.coerceAtLeast(0L))
            delay(500)
        }
    }

    val ty = remember(uri) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val h = box.height.toFloat()
    val settle = { scope.launch { ty.animateTo(0f, spring()) }; Unit }

    Box(
        modifier = modifier.fillMaxSize().background(Color.Black).testTag("clip-backdrop"),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(box.width.dp)
                .height(box.height.dp)
                .offset { IntOffset(0, ty.value.roundToInt()) }
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black)
                .testTag("clip-box")
                .pointerInput(h, onNext, onPrev) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, dy ->
                            change.consume()
                            scope.launch { ty.snapTo(ty.value + dy) }
                        },
                        onDragEnd = {
                            val dy = ty.value.toDouble()
                            when (ClipGeometry.swipeDecision(dy, 0.0, box.height)) {
                                ClipGeometry.Swipe.Next -> if (onNext != null) {
                                    scope.launch {
                                        ty.animateTo(-h, tween(ClipGeometry.releaseDuration(box.height, dy, 0.0)))
                                        ty.snapTo(0f)
                                        onNext.invoke()
                                    }
                                } else settle()
                                ClipGeometry.Swipe.Prev -> if (onPrev != null) {
                                    scope.launch {
                                        ty.animateTo(h, tween(ClipGeometry.releaseDuration(box.height, dy, 0.0)))
                                        ty.snapTo(0f)
                                        onPrev.invoke()
                                    }
                                } else settle()
                                ClipGeometry.Swipe.Stay -> settle()
                            }
                        },
                        onDragCancel = { settle() },
                    )
                },
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize().testTag("clip-video"),
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        this.player = player
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        setBackgroundColor(android.graphics.Color.BLACK)
                    }
                },
            )
            // طبقة اللمس تحت الأزرار عشان الأزرار تستجيب
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("clip-tap")
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { state = ClipChrome.tap(state) },
                            onLongPress = { state = ClipChrome.startPurity(state) },
                        )
                    },
            )
            if (!state.playing) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(62.dp)
                        .background(Color.Black.copy(alpha = 0.38f), RoundedCornerShape(31.dp))
                        .testTag("clip-play")
                        .clickable { state = ClipChrome.tap(state) },
                    contentAlignment = Alignment.Center,
                ) { Text("▶", color = Color.White, fontSize = 24.sp) }
            }
            if (ClipChrome.showChrome(state)) {
                Box(Modifier.fillMaxSize().testTag("clip-chrome")) {
                    // الشريط العلوي
                    Row(
                        modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "×",
                            color = Color.White,
                            fontSize = 26.sp,
                            modifier = Modifier
                                .testTag("clip-close")
                                .clickable { onClose() }
                                .semantics { contentDescription = "إغلاق اللقطة" },
                        )
                        Spacer(Modifier.weight(1f))
                        ClipIconButton(if (state.portrait) "9:16" else "16:9", "clip-aspect") {
                            state = state.copy(portrait = !state.portrait)
                        }
                        ClipIconButton("⛶", "clip-immersive") { state = ClipChrome.toggleImmersive(state) }
                        ClipIconButton("CC", "clip-cc") { state = state.copy(ccOn = !state.ccOn) }
                        ClipIconButton(if (state.muted) "🔇" else "🔊", "clip-mute") { state = state.copy(muted = !state.muted) }
                        ClipIconButton(state.speed.toString() + "×", "clip-speed") { state = state.copy(speed = ClipChrome.cycleSpeed(state.speed)) }
                        ClipIconButton("⋯", "clip-options") { }
                    }
                    // شريط التفاعل
                    Column(
                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        ClipIconButton("♡", "clip-like") { }
                        ClipIconButton("💬", "clip-comments") { }
                        ClipIconButton("⇄", "clip-remix") { }
                        ClipIconButton("⌶", "clip-save") { }
                        ClipIconButton("⋯", "clip-more") { }
                    }
                    // تحت: الكاتب والنص والتقدم
                    Column(
                        modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(14.dp),
                    ) {
                        if (!authorName.isNullOrBlank()) {
                            Text(
                                authorName,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("clip-author"),
                            )
                        }
                        if (!title.isNullOrBlank()) {
                            Text(
                                title,
                                color = Color.White,
                                fontSize = 14.sp,
                                maxLines = 2,
                                modifier = Modifier.testTag("clip-caption"),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                ClipChrome.fmt(state.posMs / 1000.0),
                                color = Color.White,
                                fontSize = 11.sp,
                                modifier = Modifier.width(40.dp).testTag("clip-pos"),
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(22.dp)
                                    .testTag("clip-bar")
                                    .semantics { contentDescription = "شريط تقدم اللقطة" }
                                    .pointerInput(state.durMs) {
                                        detectTapGestures { off ->
                                            if (size.width > 0) {
                                                val ratio = off.x / size.width.toFloat()
                                                val to = ClipChrome.seekTo(state.durMs, ratio)
                                                player.seekTo(to)
                                                state = state.copy(posMs = to)
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Box(Modifier.fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = 0.35f)))
                                Box(
                                    Modifier
                                        .fillMaxWidth(ClipChrome.seekRatio(state.posMs, state.durMs))
                                        .height(3.dp)
                                        .background(Color(0xFFE8C36A)),
                                )
                            }
                            Text(
                                ClipChrome.fmt(state.durMs / 1000.0),
                                color = Color.White,
                                fontSize = 11.sp,
                                modifier = Modifier.width(40.dp).testTag("clip-dur"),
                            )
                            ClipIconButton("⏪", "clip-back10") {
                                val to = ClipChrome.skip(state.posMs, state.durMs, -10_000L)
                                player.seekTo(to)
                                state = state.copy(posMs = to)
                            }
                            ClipIconButton("⏩", "clip-fwd10") {
                                val to = ClipChrome.skip(state.posMs, state.durMs, 10_000L)
                                player.seekTo(to)
                                state = state.copy(posMs = to)
                            }
                        }
                    }
                }
            }
            if (state.purity) {
                Text(
                    "اضغط في أي مكان لإظهار الأزرار",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 70.dp).testTag("clip-purity-hint"),
                )
            }
        }
    }
}

@Composable
private fun ClipIconButton(label: String, tag: String, onClick: () -> Unit) {
    Text(
        label,
        color = Color.White,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .testTag(tag)
            .clickable { onClick() }
            .padding(6.dp)
            .semantics { contentDescription = tag },
    )
}
