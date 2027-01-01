package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.OnThisDayCardRules

/**
 * بند ٦٩ — كارت «في مثل هذا اليوم» في الإشعارات: بيظهر بس لو فيه ذكريات النهاردة.
 */
@Composable
fun OnThisDayCard(count: Int, onOpen: () -> Unit = {}) {
    if (!OnThisDayCardRules.visible(count)) return
    val c = LocalWanasColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface)
            .border(1.dp, c.gold, RoundedCornerShape(16.dp))
            .clickable { onOpen() }
            .padding(14.dp)
            .testTag("onthisday-card")
            .semantics { contentDescription = OnThisDayCardRules.LABEL },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                OnThisDayCardRules.TITLE,
                color = c.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth().testTag("onthisday-title"),
            )
            Text(
                OnThisDayCardRules.countLine(OnThisDayCardRules.capped(count)),
                color = c.muted,
                fontSize = 12.sp,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth().testTag("onthisday-count"),
            )
        }
    }
}
