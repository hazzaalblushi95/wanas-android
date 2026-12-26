package app.wanas.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.wanas.R
import app.wanas.data.DebugGates
import app.wanas.data.Maintenance
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * بند ٢٩٠ — بوابة الصيانة: لو `maintenance_mode` مفتوح في `app_config` بنعرض شاشة صيانة
 * بدل المحتوى. الشبكة واقعة أو المفاتيح مش موجودة = مفيش صيانة (التطبيق بيفتح عادي).
 * الشاشة فيها دايمًا زرار «حاول تاني»، ووقت الرجوع لما `maintenance_until` يكون موجود.
 */
@Composable
fun MaintenanceGate(client: SupabaseClient, content: @Composable () -> Unit) {
    val c = LocalWanasColors.current
    var state by remember { mutableStateOf(Maintenance.State.OFF) }
    var attempt by remember { mutableStateOf(0) }

    LaunchedEffect(attempt) {
        if (DebugGates.forceMaintenance) {
            state = Maintenance.State(
                active = true,
                message = DebugGates.maintenanceMessage ?: Maintenance.DEFAULT_MESSAGE,
                until = DebugGates.maintenanceUntil,
            )
            android.util.Log.i("WanasMaintenance", "MAINTENANCE_FORCED debug=true")
            android.util.Log.i("WanasMaintenance", "MAINTENANCE_ACTION_PRESENT=true")
            return@LaunchedEffect
        }
        val parsed = withContext(Dispatchers.IO) { Maintenance.fromRows(client.appConfigRows()) }
        state = parsed
        android.util.Log.i(
            "WanasMaintenance",
            "MAINTENANCE_CHECK active=${parsed.active} until=${parsed.until}",
        )
        if (parsed.active) android.util.Log.i("WanasMaintenance", "MAINTENANCE_ACTION_PRESENT=true")
    }

    if (!state.active) {
        content()
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .padding(26.dp)
            .semantics { contentDescription = "شاشة صيانة" },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.drawable.wanas_logo),
            contentDescription = "WANAS",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(88.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "ونس في الصيانة",
            style = MaterialTheme.typography.headlineSmall,
            color = c.text,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            state.message,
            style = MaterialTheme.typography.bodyMedium,
            color = c.muted,
            textAlign = TextAlign.Center,
        )
        val until = state.until
        if (!until.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
                "بنرجع: " + ltr(until),
                style = MaterialTheme.typography.bodySmall,
                color = c.goldText,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            "حاول تاني",
            style = MaterialTheme.typography.titleMedium,
            color = c.background,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(c.gold)
                .clickable {
                    android.util.Log.i("WanasMaintenance", "MAINTENANCE_RETRY attempt=${attempt + 1}")
                    state = Maintenance.State.OFF
                    attempt += 1
                }
                .padding(vertical = 16.dp)
                .semantics { contentDescription = "حاول تاني" },
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "حسابك ومنشوراتك في مكانهم — مفيش حاجة بتتمسح وقت الصيانة.",
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
            textAlign = TextAlign.Center,
        )
    }
}
