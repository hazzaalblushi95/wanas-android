package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import app.wanas.data.ChatVideo

/**
 * بند ٢٩: مشغّل فيديو فقاعات المحادثة — نفس `ChatVideo` في RN.
 *
 * عناصر تحكم النظام بس (من غير شريط تعديل)، `contain`، صندوق أسود باستدارة ١٤،
 * والعرض ٢٥٠ والارتفاع `round(width * 9/16) + 40`.
 */
@Composable
fun ChatVideoView(url: String, width: Float = ChatVideo.DEFAULT_WIDTH) {
    val context = LocalContext.current
    val config = remember { ChatVideo.playerConfig() }
    val player = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = if (config.loop) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
            setMediaItem(MediaItem.fromUri(url))
            prepare()
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    Box(
        modifier = Modifier
            .width(width.dp)
            .height(ChatVideo.heightFor(width).dp)
            .clip(RoundedCornerShape(ChatVideo.RADIUS.dp))
            .background(Color.Black)
            .testTag("chat-video")
            .semantics { contentDescription = "فيديو في المحادثة" },
    ) {
        AndroidView(
            modifier = Modifier.testTag("chat-video-player"),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = config.controller
                    resizeMode = if (config.fitContain) AspectRatioFrameLayout.RESIZE_MODE_FIT else AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    setBackgroundColor(android.graphics.Color.BLACK)
                }
            },
        )
    }
}
