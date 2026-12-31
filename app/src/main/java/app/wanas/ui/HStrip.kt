package app.wanas.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * بند ٤٣ (مكوّن h-strip) — نفس `rn/components/h-strip.tsx`:
 * شريط أفقي بيبدأ من اليمين في العربي، بمسافة ١٠ وحشو ٤، ومن غير مؤشر سحب.
 */
const val HSTRIP_GAP = 10
const val HSTRIP_PADDING = 4

@Composable
fun HStrip(
    modifier: Modifier = Modifier,
    gap: Dp = HSTRIP_GAP.dp,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = HSTRIP_PADDING.dp)
            .testTag("h-strip"),
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
