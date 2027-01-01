package app.wanas.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.StoryEffects
import java.io.File

/** صورة من ملف محلي جاهزة للمؤثّر — بترجع null لو الملف مش صورة. */
fun decodeForFilter(path: String?): Bitmap? = try {
    if (path.isNullOrBlank()) null else BitmapFactory.decodeFile(path)
} catch (e: Throwable) {
    null
}

/**
 * شريط فلاتر الميديا — المكافئ لـ`components/media-filters.tsx`:
 * مجموعات (الكل + ٩) + شرائح تأثيرات بلون كل تأثير، وقوة التأثير.
 * المعاينة نفسها بتترسم بـ[FxImage] (نفس `fx-canvas`).
 */
@Composable
fun MediaFilterStrip(
    bitmap: Bitmap?,
    selected: String,
    strength: Float,
    onSelect: (String) -> Unit,
    onStrength: (Float) -> Unit,
    /** الاختبار بيقفلها عشان الشيدر المتحرك بيسيب Compose مش فاضي (مشكلة قياس مش منتج). */
    animated: Boolean = true,
) {
    val c = LocalWanasColors.current
    var group by remember { mutableStateOf("all") }
    val list = remember(group) {
        StoryEffects.EFFECTS.filter { group == "all" || it.group == group }
    }
    Column(
        modifier = Modifier.fillMaxWidth().testTag("media-filters"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // معاينة حقيقية بالمؤثّر
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(c.surface2),
        ) {
            FxImage(
                bitmap = bitmap,
                filter = selected,
                strength = strength,
                animated = animated,
                modifier = Modifier.fillMaxWidth().height(180.dp),
            )
            // طبقات الجسيمات فوق الصورة — نفس ترتيب RN في media-filters
            FxOverlays(
                filter = selected,
                modifier = Modifier.fillMaxWidth().height(180.dp),
                animated = animated,
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(StoryEffects.GROUPS) { (key, label) ->
                val on = group == key
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (on) c.gold else c.surface2)
                        .clickable { group = key }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("fx-group-" + key),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, color = if (on) c.background else c.text, fontSize = 12.sp)
                }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list) { eff ->
                val on = selected == eff.key
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onSelect(eff.key) }
                        .padding(vertical = 4.dp)
                        .testTag("fx-effect-" + eff.key),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(runCatching { Color(android.graphics.Color.parseColor(eff.swatch)) }.getOrDefault(c.gold))
                            .then(if (on) Modifier.padding(2.dp) else Modifier),
                    )
                    Text(
                        eff.label,
                        color = if (on) c.goldText else c.muted,
                        fontSize = 10.sp,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("القوة", color = c.muted, fontSize = 11.sp)
            Slider(
                value = strength,
                onValueChange = onStrength,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(thumbColor = c.gold, activeTrackColor = c.gold),
                modifier = Modifier.weight(1f).testTag("fx-strength"),
            )
        }
    }
}
