package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.DownloadItem
import app.wanas.data.DownloadProgress
import app.wanas.ui.icons.IonIcon

private fun mb(n: Long): String =
    if (n >= 1048576L) String.format("%.1f م.ب", n / 1048576.0)
    else Math.max(1, Math.round(n / 1024.0)).toString() + " ك.ب"

/**
 * شريط التنزيل العائم — المكافئ لـ`components/download-bar.tsx`:
 * نسبة وحجم حقيقيين + إلغاء، وبعد الخلاص «تم الحفظ» + افتح.
 */
@Composable
fun DownloadBar() {
    val items = DownloadProgress.items
    if (items.isEmpty()) return
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .testTag("download-bar"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { it ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xF518181E))
                    .padding(12.dp)
                    .testTag("download-card-" + it.id),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        when (it.status) {
                            "done" -> {
                                IonIcon("checkmark-circle", size = 22.dp, tint = Color(0xFF4CD07D))
                                Text(
                                    "تم الحفظ",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFF2C14E))
                                        .clickable { DownloadProgress.open(context, it.id) }
                                        .padding(horizontal = 14.dp, vertical = 5.dp)
                                        .testTag("download-open-" + it.id),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("افتح", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clickable { DownloadProgress.dismiss(it.id) }
                                        .semantics { contentDescription = "إغلاق" }
                                        .testTag("download-close-" + it.id),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    IonIcon("close", size = 18.dp, tint = Color(0xFFB9B9C2))
                                }
                            }
                            "running" -> {
                                Text(
                                    it.label,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    it.pct?.let { p -> "$p%" } ?: mb(it.received),
                                    color = Color(0xFFF2C14E),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clickable { DownloadProgress.cancel(context, it.id) }
                                        .semantics { contentDescription = "إلغاء التنزيل" }
                                        .testTag("download-cancel-" + it.id),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    IonIcon("close-circle", size = 22.dp, tint = Color(0xFFED5565))
                                }
                            }
                            else -> {
                                Text(
                                    if (it.status == "canceled") "التنزيل اتلغى" else "التنزيل مش تم",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clickable { DownloadProgress.dismiss(it.id) }
                                        .semantics { contentDescription = "إغلاق" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    IonIcon("close", size = 18.dp, tint = Color(0xFFB9B9C2))
                                }
                            }
                        }
                    }
                    if (it.status == "running") {
                        // المسار + الحشو بالنسبة المئوية
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0x2EFFFFFF)),
                        ) {
                            val frac = (it.pct ?: 8).coerceIn(1, 100) / 100f
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color(0xFFF2C14E))
                                    .testTag("download-fill-" + it.id),
                            )
                        }
                        if (it.total > 0) {
                            Text(
                                mb(it.received) + " من " + mb(it.total),
                                color = Color(0xB3FFFFFF),
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}
