package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.wanas.data.AppUpdate
import app.wanas.data.DebugGates
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * بند ٢٨٩ — بوابة التحديث: لو النسخة اللي على الجهاز أقدم من `min_app_version` في `app_config`
 * بنعرض شاشة تحديث بدل التطبيق (نفس UpdateGate في RN). المحتوى بيظهر عادي لحد ما الفحص يخلص،
 * وفشل الشبكة مش بيقفل التطبيق.
 */
@Composable
fun UpdateGate(client: SupabaseClient, content: @Composable () -> Unit) {
    val context = LocalContext.current
    var blockUrl by remember { mutableStateOf<String?>(null) }
    var blocked by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (DebugGates.forceUpdate) {
            blocked = true
            android.util.Log.i("WanasUpdate", "UPDATE_GATE_FORCED debug=true")
            return@LaunchedEffect
        }
        val installed = AppUpdate.installedVersion()
        val config = withContext(Dispatchers.IO) { client.appConfig() }
        val latest = withContext(Dispatchers.IO) { client.latestRelease() }
        val minVersion = DebugGates.minVersionOverride ?: config.minAppVersion
        val mustBlock = AppUpdate.needsBlock(installed, minVersion)
        val newer = AppUpdate.isNewer(latest?.version, installed)
        android.util.Log.i(
            "WanasUpdate",
            "UPDATE_CHECK installed=$installed min=$minVersion block=$mustBlock " +
                "minSource=${if (DebugGates.minVersionOverride != null) "debug" else "app_config"} " +
                "latest=${latest?.version} newer=$newer url=${config.updateUrl.ifBlank { latest?.apkUrl.orEmpty() }}",
        )
        if (mustBlock) {
            blockUrl = config.updateUrl.ifBlank { latest?.apkUrl.orEmpty() }
            blocked = true
            android.util.Log.i("WanasUpdate", "UPDATE_GATE_BLOCKED url=$blockUrl")
        }
    }

    if (!blocked) {
        content()
        return
    }

    val c = LocalWanasColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .padding(24.dp)
            .semantics { contentDescription = "شاشة تحديث التطبيق" },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "لازم تحدّث ونس",
            style = MaterialTheme.typography.headlineSmall,
            color = c.text,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "الإصدار اللي معاك قديم ومش هيشتغل صح. حمّل آخر نسخة عشان تكمّل.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        val url = blockUrl.orEmpty()
        if (url.isNotBlank()) {
            Text(
                "تحديث الآن",
                style = MaterialTheme.typography.titleMedium,
                color = c.background,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(c.gold)
                    .clickable {
                        android.util.Log.i("WanasUpdate", "UPDATE_OPEN_URL url=$url")
                        runCatching {
                            context.startActivity(
                                android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)),
                            )
                        }
                    }
                    .padding(vertical = 16.dp)
                    .semantics { contentDescription = "تحديث الآن" },
            )
        }
    }
}
