package app.wanas.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * بند ١٠١ (مكوّن skeleton) — نفس `rn/components/skeleton.tsx`:
 * مستطيل رمادي بينبض (٠٫٤٥ ↔ ٠٫٩ كل ٧٠٠ مللي)، وكارت منشور كامل، وقايمة هياكل للفيد.
 */
const val SKELETON_ALPHA_MIN = 0.45f
const val SKELETON_ALPHA_MAX = 0.9f
const val SKELETON_PULSE_MS = 700
const val SKELETON_CARD_RADIUS = 18
const val SKELETON_CARD_PADDING = 14
const val SKELETON_AVATAR = 40
const val SKELETON_MEDIA_HEIGHT = 190
const val FEED_SKELETON_COUNT = 3

@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    width: Dp? = null,
    height: Dp = 14.dp,
    radius: Dp = 8.dp,
) {
    val c = LocalWanasColors.current
    val pulse by rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = SKELETON_ALPHA_MIN,
        targetValue = SKELETON_ALPHA_MAX,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = SKELETON_PULSE_MS),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeletonAlpha",
    )
    Box(
        modifier = modifier
            .then(if (width != null) Modifier.width(width) else Modifier.fillMaxWidth())
            .height(height)
            .clip(RoundedCornerShape(radius))
            .alpha(pulse)
            .background(c.surface2),
    )
}

/** كارت منشور وهمي — نفس ترتيب `PostSkeleton` في RN. */
@Composable
fun PostSkeleton(modifier: Modifier = Modifier) {
    val c = LocalWanasColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SKELETON_CARD_RADIUS.dp))
            .background(c.surface)
            .padding(SKELETON_CARD_PADDING.dp)
            .testTag("skeleton-post"),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SkeletonBox(width = SKELETON_AVATAR.dp, height = SKELETON_AVATAR.dp, radius = (SKELETON_AVATAR / 2).dp)
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                SkeletonBox(width = 120.dp, height = 12.dp)
                SkeletonBox(width = 76.dp, height = 10.dp)
            }
        }
        Box(Modifier.height(12.dp))
        SkeletonBox(height = 12.dp)
        Box(Modifier.height(8.dp))
        SkeletonBox(width = 200.dp, height = 12.dp)
        Box(Modifier.height(12.dp))
        SkeletonBox(height = SKELETON_MEDIA_HEIGHT.dp, radius = 14.dp)
    }
}

@Composable
fun FeedSkeleton(count: Int = FEED_SKELETON_COUNT, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().testTag("feed-skeleton"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(count) { PostSkeleton() }
    }
}
