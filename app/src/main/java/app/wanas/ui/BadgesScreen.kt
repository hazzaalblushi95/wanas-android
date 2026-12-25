package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** شارات التوثيق — الـ١٥ لون بأسمائها. */
@Composable
fun BadgesScreen(current: String?, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    Column(Modifier.fillMaxSize().semantics { contentDescription = "شارات التوثيق" }) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                Lang.t("common.back"),
                style = MaterialTheme.typography.bodySmall,
                color = c.goldText,
                modifier = Modifier
                    .background(c.surface2, RoundedCornerShape(999.dp))
                    .clickable { onBack() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .semantics { contentDescription = "رجوع من الشارات" },
            )
            Spacer(Modifier.width(10.dp))
            Text("شارات التوثيق", style = MaterialTheme.typography.titleMedium, color = c.text)
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.border))
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Text(
                    "١٥ لون معتمد للشارة، واللون بيتحدد من السيرفر (verification_tone).",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
            items(BADGE_TONES, key = { it.first }) { (key, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                        .semantics { contentDescription = "شارة $label" },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VerifiedBadge(tone = key, size = 26.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(label, style = MaterialTheme.typography.bodyMedium, color = c.text)
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (badgeTone(current) == key) "شارتك" else key,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (badgeTone(current) == key) c.goldText else c.muted,
                    )
                }
            }
            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}
