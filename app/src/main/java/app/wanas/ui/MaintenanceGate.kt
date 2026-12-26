package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.wanas.data.DebugGates
import app.wanas.data.Maintenance
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * بند ٢٩٠ — بوابة الصيانة: لو `maintenance_mode` مفتوح في `app_config` بنعرض شاشة صيانة
 * بدل المحتوى. الشبكة واقعة أو المفاتيح مش موجودة = مفيش صيانة (التطبيق بيفتح عادي).
 */
@Composable
fun MaintenanceGate(client: SupabaseClient, content: @Composable () -> Unit) {
    val c = LocalWanasColors.current
    var state by remember { mutableStateOf(Maintenance.State.OFF) }

    LaunchedEffect(Unit) {
        if (DebugGates.forceMaintenance) {
            state = Maintenance.State(
                active = true,
                message = DebugGates.maintenanceMessage ?: Maintenance.DEFAULT_MESSAGE,
                until = null,
            )
            android.util.Log.i("WanasMaintenance", "MAINTENANCE_FORCED debug=true")
            return@LaunchedEffect
        }
        val parsed = withContext(Dispatchers.IO) { Maintenance.fromRows(client.appConfigRows()) }
        state = parsed
        android.util.Log.i(
            "WanasMaintenance",
            "MAINTENANCE_CHECK active=${parsed.active} until=${parsed.until}",
        )
    }

    if (!state.active) {
        content()
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .padding(28.dp)
            .semantics { contentDescription = "شاشة صيانة" },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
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
        if (!state.until.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
                "بنرجع: " + state.until,
                style = MaterialTheme.typography.bodySmall,
                color = c.goldText,
                textAlign = TextAlign.Center,
            )
        }
    }
}
