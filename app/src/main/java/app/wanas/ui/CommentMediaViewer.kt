package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.CommentMedia

/**
 * بند ٣١: ميديا التعليقات — `rn/components/comment-media.tsx`.
 *
 * المصغّرة (صورة أو فيديو بزر تشغيل)، والعارض بملء الشاشة (خلفية ٠٫٩٦ معتمة،
 * إغلاق وتنزيل فوق، والمحتوى في النص). التنزيل بيتنادى على [onDownload] بالرابط والامتداد.
 */
@Composable
fun CommentMediaThumb(
    url: String,
    kind: CommentMedia.Kind,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (kind == CommentMedia.Kind.Video) {
        Box(
            modifier = modifier
                .background(Color.Black)
                .clickable { onOpen() }
                .testTag("comment-video-thumb")
                .semantics { contentDescription = "فيديو التعليق" },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(CommentMedia.DISC_SIZE.dp)
                    .background(Color.White.copy(alpha = CommentMedia.DISC_ALPHA), CircleShape)
                    .testTag("comment-play-disc"),
                contentAlignment = Alignment.Center,
            ) { Text("▶", color = Color.White, fontSize = 22.sp) }
        }
    } else {
        Box(
            modifier = modifier
                .clickable { onOpen() }
                .testTag("comment-image-thumb")
                .semantics { contentDescription = "صورة التعليق" },
        ) {
            CommentMediaFull(url = url, kind = kind, modifier = Modifier.fillMaxSize())
        }
    }
}

/** العارض بملء الشاشة — إغلاق + تنزيل فوق، والمحتوى في النص. */
@Composable
fun CommentMediaViewer(
    url: String,
    kind: CommentMedia.Kind,
    onClose: () -> Unit,
    onDownload: (String, String) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = CommentMedia.BACKDROP_ALPHA))
            .testTag("comment-media-viewer"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = CommentMedia.BAR_PADDING_X.dp,
                    end = CommentMedia.BAR_PADDING_X.dp,
                    top = CommentMedia.BAR_PADDING_TOP.dp,
                    bottom = CommentMedia.BAR_PADDING_BOTTOM.dp,
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "×",
                color = Color.White,
                fontSize = CommentMedia.CLOSE_ICON.sp,
                modifier = Modifier
                    .testTag("comment-media-close")
                    .clickable { onClose() }
                    .semantics { contentDescription = "إغلاق" },
            )
            Text(
                "⤓",
                color = Color.White,
                fontSize = CommentMedia.DOWNLOAD_ICON.sp,
                modifier = Modifier
                    .testTag("comment-media-download")
                    .clickable { onDownload(url, CommentMedia.ext(kind)) }
                    .semantics { contentDescription = "تنزيل" },
            )
        }
        Box(
            modifier = Modifier.fillMaxSize().padding(top = 80.dp, bottom = 24.dp).testTag("comment-media-body"),
            contentAlignment = Alignment.Center,
        ) {
            CommentMediaFull(url = url, kind = kind, modifier = Modifier.fillMaxSize())
        }
    }
}

/** المحتوى نفسه: صورة بـcontain أو فيديو بعناصر تحكم النظام. */
@Composable
fun CommentMediaFull(url: String, kind: CommentMedia.Kind, modifier: Modifier = Modifier) {
    if (kind == CommentMedia.Kind.Video) {
        ChatVideoView(url = url)
    } else {
        CommentRemoteImage(url = url, modifier = modifier)
    }
}

/** صورة من الشبكة — Coil زي باقي الشاشات (بدل fast-image في RN). */
@Composable
fun CommentRemoteImage(url: String, modifier: Modifier = Modifier) {
    coil.compose.AsyncImage(
        model = url,
        contentDescription = "صورة التعليق",
        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
        modifier = modifier.fillMaxSize().testTag("comment-media-image"),
    )
}
