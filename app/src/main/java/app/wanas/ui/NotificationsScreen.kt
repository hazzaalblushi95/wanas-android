package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.AppNotification
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** شاشة الإشعارات — نفس جدول notifications اللي التطبيق الحالي بيقرا منه. */
@Composable
fun NotificationsScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val context = LocalContext.current
    var list by remember { mutableStateOf<List<AppNotification>?>(null) }
    // بند ٦٩: عدّاد «في مثل هذا اليوم» — بيظهر بس لو فيه ذكريات النهاردة
    var memoriesToday by remember { mutableStateOf(0) }
    var onThisDayOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        list = withContext(Dispatchers.IO) { client.notifications() }
        withContext(Dispatchers.IO) { client.markNotificationsRead() }
        val dates = withContext(Dispatchers.IO) { client.memories() }.map { it.date }
        val today = java.time.LocalDate.now()
        memoriesToday = app.wanas.data.OnThisDayCardRules.countToday(
            dates,
            today.monthValue,
            today.dayOfMonth,
        )
        android.util.Log.i(
            "WanasOnThisDayCard",
            "ONTHISDAY_CARD memories=" + dates.size + " today=" + memoriesToday,
        )
    }

    Column(modifier = Modifier.fillMaxSize().semantics { contentDescription = "الإشعارات" }) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                Lang.t("common.back"),
                style = MaterialTheme.typography.bodySmall,
                color = c.goldText,
                modifier = Modifier
                    .clickable { onBack() }
                    .padding(6.dp)
                    .semantics { contentDescription = "رجوع" },
            )
            Spacer(Modifier.size(8.dp))
            Text("الإشعارات", style = MaterialTheme.typography.titleMedium, color = c.text)
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.border))
        val rows = list
        when {
            rows == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("بنجيب الإشعارات…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
            rows.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("مفيش إشعارات دلوقتي", style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                item {
                    app.wanas.ui.OnThisDayCard(
                        count = memoriesToday,
                        onOpen = { onThisDayOpen = true },
                    )
                }
                items(rows, key = { it.id }) { n ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // ختم التنبيه على صورة صاحب الحدث (أسفل اليمين) — زي RN
                        Box(
                            modifier = Modifier.size(34.dp).clip(CircleShape).background(c.surface2),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(labelFor(n.kind), fontSize = 15.sp)
                            Box(
                                modifier = Modifier.align(Alignment.BottomEnd).padding(1.dp),
                            ) {
                                NotifStamp(kind = n.kind, size = 18.dp)
                            }
                        }
                        Spacer(Modifier.size(10.dp))
                        Column(Modifier.fillMaxWidth()) {
                            Text(
                                n.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (n.read) c.muted else c.text,
                            )
                            Text(
                                n.createdAt.substringAfter('T').take(5),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun labelFor(kind: String): String = when (kind) {
    "like", "reaction" -> "\u2764"
    "comment" -> "\uD83D\uDCAC"
    "follow" -> "\u2795"
    "mention" -> "\u0040"
    "message" -> "\u2709"
    else -> "\uD83D\uDD14"
}
