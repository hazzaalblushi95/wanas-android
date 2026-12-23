package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import app.wanas.data.FeedPost

/** اسم نوع المرفق بالعربي — الأسماء التقنية اللي مالهاش مقابل تفضل لاتيني. */
private fun mediaLabel(type: String?): String = when (type?.lowercase()) {
    "image" -> "مرفق صورة"
    "video" -> "مرفق فيديو"
    "audio" -> "مرفق صوتي"
    "file", "document", null, "" -> "مرفق ملف"
    "pdf" -> "مرفق PDF"
    else -> "مرفق"
}

/** بطاقة المنشور — بتتعامل مع الأربعة: نص · صورة · فيديو · منشور من غير أي محتوى. */
@Composable
fun PostCard(post: FeedPost, modifier: Modifier = Modifier) {
    val c = LocalWanasColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(c.surface)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(c.goldSoft),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = post.authorName.trim().take(1),
                    style = MaterialTheme.typography.labelMedium,
                    color = c.goldText,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = post.authorName,
                        style = MaterialTheme.typography.labelLarge,
                        color = c.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (post.verified) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Outlined.Verified,
                            contentDescription = "موثّق",
                            tint = c.gold,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                post.authorUsername?.let {
                    LtrText(
                        text = "@" + it,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                }
            }
        }

        if (post.body.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = post.body,
                style = MaterialTheme.typography.bodyLarge,
                color = c.text,
            )
        }

        when {
            post.mediaType == "image" && post.mediaUrl != null -> {
                Spacer(Modifier.height(10.dp))
                AsyncImage(
                    model = post.mediaUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surface2),
                )
            }
            post.mediaType == "video" -> {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surface2),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "فيديو",
                            tint = c.gold,
                            modifier = Modifier.size(40.dp),
                        )
                        Text("فيديو", style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                }
            }
            post.mediaType != null -> {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surface2)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, tint = c.muted, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = mediaLabel(post.mediaType),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                }
            }
            post.body.isBlank() -> {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.surface2)
                        .padding(14.dp),
                ) {
                    Text(
                        "منشور من غير نص أو ميديا",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.FavoriteBorder, contentDescription = "تفاعل", tint = c.muted, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(post.likes.toString(), style = MaterialTheme.typography.bodySmall, color = c.muted, fontSize = 11.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "تعليقات", tint = c.muted, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(post.comments.toString(), style = MaterialTheme.typography.bodySmall, color = c.muted, fontSize = 11.sp)
            }
        }
    }
}
