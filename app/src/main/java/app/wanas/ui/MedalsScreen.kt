package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.MEDAL_DESC
import app.wanas.data.MEDAL_EMOJI
import app.wanas.data.MEDAL_LABELS
import app.wanas.data.MedalAward
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * بند ٢٨٦ — أوسمة ونس الأسبوعية، نفس medals.tsx:
 * نجم الأسبوع · المجلس الذهبي · الونيس. بتعرض أوسمتك وكل نوع مين خده.
 * الأوسمة بتتحدد على السيرفر كل جمعة — مفيش أي حساب على العميل.
 */
@Composable
fun MedalsScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    var awards by remember { mutableStateOf<List<MedalAward>?>(null) }
    var mine by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    LaunchedEffect(Unit) {
        awards = withContext(Dispatchers.IO) { client.medalsOverview() }
        mine = withContext(Dispatchers.IO) { client.myMedalCounts() }
    }

    Column(Modifier.fillMaxSize().background(c.background)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "‹ رجوع",
                style = MaterialTheme.typography.bodyMedium,
                color = c.muted,
                modifier = Modifier.clickable { onBack() }.semantics { contentDescription = "رجوع" },
            )
            Spacer(Modifier.width(12.dp))
            Text("أوسمة ونس", style = MaterialTheme.typography.titleMedium, color = c.text)
        }
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val list = awards
            if (list == null) {
                Text("بنقرأ الأوسمة…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            } else {
                MEDAL_LABELS.forEach { (key, label) ->
                    val winners = list.filter { it.medal == key }.take(3)
                    val myCount = mine[key] ?: 0
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(24.dp))
                            .padding(14.dp)
                            .semantics { contentDescription = "وسام " + label },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(MEDAL_EMOJI[key] ?: "🏅", style = MaterialTheme.typography.titleMedium, color = c.text)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.bodyMedium, color = c.text)
                                Text(
                                    MEDAL_DESC[key] ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.muted,
                                )
                            }
                            if (myCount > 0) {
                                Text(
                                    "كسبته " + myCount + "×",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.goldText,
                                    modifier = Modifier.semantics { contentDescription = "عدد أوسمتي " + label },
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        if (winners.isEmpty()) {
                            Text(
                                "الوسام ده لسه ما اتحددش الأسبوع ده — التحديث كل جمعة.",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.muted,
                            )
                        } else {
                            winners.forEachIndexed { i, w ->
                                Text(
                                    (if (i == 0) "🥇" else if (i == 1) "🥈" else "🥉") + " " + w.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.text,
                                )
                            }
                        }
                    }
                }
                Text(
                    "الأوسمة بتتحدد تلقائيًا كل جمعة 12 بالليل من النشاط الحقيقي.",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.muted,
                )
            }
        }
    }
}
