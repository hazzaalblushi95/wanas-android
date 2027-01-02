package app.wanas.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.QuietMoon
import app.wanas.ui.icons.IonIcon

/**
 * بند ٨٣ — زرار القمر الهادئ: ٣٤dp شكل زي RN ومساحة لمس ٤٤dp (بند ٧).
 * الضغطة بتقلّب الهدوء اليدوي، والضغطة الطويلة بتفتح الإعدادات.
 */
@Composable
fun QuietMoonButton(
    on: Boolean,
    description: String = QuietMoon.description(null),
    onToggle: () -> Unit = {},
    onLongPress: () -> Unit = {},
) {
    val c = LocalWanasColors.current
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 44.dp, minHeight = 44.dp)
            .combinedClickable(onClick = onToggle, onLongClick = onLongPress)
            .testTag("quiet-moon")
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        IonIcon(
            name = QuietMoon.icon(on),
            tint = if (on) c.goldText else c.text,
            size = 24.dp,
            modifier = Modifier.testTag("quiet-moon-icon"),
        )
    }
}
