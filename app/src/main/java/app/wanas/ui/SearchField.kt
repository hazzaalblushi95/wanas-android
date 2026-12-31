package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.ui.icons.IonIcon

/**
 * بند ٩٥ (مكوّن search-field) — نفس `rn/components/search-field.tsx`:
 * أيقونة بحث + حقل + زرار مسح لما يكون فيه نص، ارتفاع ٤٦ ونص ١٤.
 */
const val SEARCH_FIELD_MIN_HEIGHT = 46
const val SEARCH_FIELD_RADIUS = 16
const val SEARCH_FIELD_ICON = 18

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    val c = LocalWanasColors.current
    val shape = RoundedCornerShape(SEARCH_FIELD_RADIUS.dp)
    val text = label ?: placeholder
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = SEARCH_FIELD_MIN_HEIGHT.dp)
            .clip(shape)
            .background(c.surface2)
            .border(1.dp, c.border, shape)
            .padding(horizontal = 14.dp)
            .testTag("search-field-box"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IonIcon(name = "search-outline", tint = c.muted, size = SEARCH_FIELD_ICON.dp, contentDescription = null)
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(placeholder, style = MaterialTheme.typography.bodySmall, color = c.muted, fontSize = 14.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text, fontSize = 14.sp),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = text }
                    .testTag("search-field"),
            )
        }
        if (value.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .semantics { contentDescription = "امسح البحث" }
                    .testTag("search-field-clear")
                    .clickable { onValueChange("") }
                    .padding(2.dp),
            ) {
                IonIcon(name = "close-circle", tint = c.muted, size = SEARCH_FIELD_ICON.dp, contentDescription = null)
            }
        }
    }
}
