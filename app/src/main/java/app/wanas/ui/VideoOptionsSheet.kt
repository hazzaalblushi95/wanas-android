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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.VideoQualityChoice

/**
 * شيت خيارات المشغّل — نسخة Kotlin من `rn/components/video-options.tsx`.
 *
 * كل خيار هنا بيوصل للبلاير فعلًا (كتم · سرعة · تكرار · موفّر بيانات · مؤقّت نوم · جودة)،
 * مش بيتحفظ في إعداد وخلاص — والاختبار بيقيس القيمة من البلاير نفسه بعد كل ضغطة.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoOptionsSheet(
    visible: Boolean,
    muted: Boolean,
    speed: Float,
    loop: Boolean,
    dataSaver: Boolean,
    sleepMin: Int,
    quality: VideoQualityChoice,
    onMuted: (Boolean) -> Unit,
    onSpeed: (Float) -> Unit,
    onLoop: (Boolean) -> Unit,
    onDataSaver: (Boolean) -> Unit,
    onSleep: (Int) -> Unit,
    onQuality: (VideoQualityChoice) -> Unit,
    remixLabel: String = "",
    onDownload: () -> Unit = {},
    onRemix: () -> Unit = {},
    /** «تشغيل التالي» — زي autoNext في RN. */
    autoNext: Boolean = false,
    /** «تشغيل تلقائي» — محفوظ في MediaPrefs. */
    autoplay: Boolean = true,
    /** «التشغيل التلقائي على داتا الموبايل» — عكس wifiOnly عند RN. */
    cellularAutoplay: Boolean = true,
    /** «عرض نضيف» — بيخفي طبقات المشغّل فعلًا. */
    purity: Boolean = false,
    onAutoNext: (Boolean) -> Unit = {},
    onAutoplay: (Boolean) -> Unit = {},
    onCellularAutoplay: (Boolean) -> Unit = {},
    onPurity: (Boolean) -> Unit = {},
    onShare: () -> Unit = {},
    onLanguage: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    if (!visible) return
    val c = LocalWanasColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = c.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .semantics { contentDescription = "خيارات الفيديو" }
                .testTag("video-options-sheet"),
        ) {
            Text("خيارات الفيديو", style = MaterialTheme.typography.titleMedium, color = c.text)
            Spacer(Modifier.height(12.dp))

            OptionRow("كتم الصوت", "مكتوم", muted, "video-opt-mute") { onMuted(!muted) }

            Text("السرعة", style = MaterialTheme.typography.bodySmall, color = c.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.5f, 1f, 1.25f, 1.5f, 2f).forEach { s ->
                    Pill(
                        label = if (s == 1f) "عادي" else "${s}×",
                        on = speed == s,
                        tag = "video-opt-speed-$s",
                    ) { onSpeed(s) }
                }
            }
            Spacer(Modifier.height(12.dp))

            OptionRow("تكرار الفيديو", "مكرر", loop, "video-opt-loop") { onLoop(!loop) }
            OptionRow("موفّر البيانات", "موفّر", dataSaver, "video-opt-datasaver") { onDataSaver(!dataSaver) }

            Text("مؤقّت النوم", style = MaterialTheme.typography.bodySmall, color = c.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 15, 30, 60).forEach { m ->
                    Pill(
                        label = if (m == 0) "مقفول" else "$m د",
                        on = sleepMin == m,
                        tag = "video-opt-sleep-$m",
                    ) { onSleep(m) }
                }
            }
            Spacer(Modifier.height(12.dp))

            Text("الجودة", style = MaterialTheme.typography.bodySmall, color = c.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VideoQualityChoice.values().forEach { q ->
                    Pill(label = q.label, on = quality == q, tag = "video-opt-quality-${q.key}") { onQuality(q) }
                }
            }
            Spacer(Modifier.height(12.dp))

            // صفوف RN اللي كانت ناقصة — بنفس نصوصها
            OptionRow("تشغيل التالي", onLabel = "شغّال", on = autoNext, tag = "video-opt-autonext") { onAutoNext(!autoNext) }
            OptionRow("تشغيل تلقائي", onLabel = "شغّال", on = autoplay, tag = "video-opt-autoplay") { onAutoplay(!autoplay) }
            OptionRow(
                "التشغيل التلقائي على داتا الموبايل",
                onLabel = "شغّال",
                on = cellularAutoplay,
                tag = "video-opt-cellular",
            ) { onCellularAutoplay(!cellularAutoplay) }
            OptionRow("عرض نضيف", onLabel = "شغّال", on = purity, tag = "video-opt-pure") { onPurity(!purity) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clickable { onLanguage() }
                    .testTag("video-opt-lang"),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text("الترجمة والصوت", style = MaterialTheme.typography.bodyMedium, color = c.text)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clickable { onShare() }
                    .testTag("video-opt-share"),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text("شارك", style = MaterialTheme.typography.bodyMedium, color = c.text)
            }
            Spacer(Modifier.height(12.dp))

            // تنزيل الأصل (مفيش ضغط) — وريميكس بحالته من السيرفر
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clickable { onDownload() }
                    .testTag("video-opt-download"),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text("تنزيل الفيديو (الأصلي)", style = MaterialTheme.typography.bodyMedium, color = c.text)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clickable { onRemix() }
                    .testTag("video-opt-remix"),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    if (remixLabel.isEmpty()) "ريميكس" else "ريميكس — $remixLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.text,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun OptionRow(label: String, onLabel: String, on: Boolean, tag: String, onClick: () -> Unit) {
    val c = LocalWanasColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clickable { onClick() }
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.text)
        Text(
            if (on) onLabel else "مقفول",
            style = MaterialTheme.typography.bodySmall,
            color = if (on) c.goldText else c.muted,
        )
    }
}

@Composable
private fun Pill(label: String, on: Boolean, tag: String, onClick: () -> Unit) {
    val c = LocalWanasColors.current
    Box(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (on) c.gold else c.surface2)
            .clickable { onClick() }
            .padding(horizontal = 14.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = if (on) c.background else c.text,
        )
    }
}
