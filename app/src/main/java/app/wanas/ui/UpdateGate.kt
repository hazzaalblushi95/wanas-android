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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.wanas.R
import app.wanas.data.AppUpdate
import app.wanas.data.DebugGates
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * بند ٢٨٩ — بوابة التحديث: لو النسخة اللي على الجهاز أقدم من `min_app_version` في `app_config`
 * بنعرض شاشة تحديث بدل التطبيق (نفس UpdateGate في RN). المحتوى بيظهر عادي لحد ما الفحص يخلص،
 * وفشل الشبكة مش بيقفل التطبيق.
 *
 * الشاشة دي آخر حاجة المستخدم بيشوفها، فممنوع تبقى نص من غير زرار: زرار «تحديث الآن» ظاهر دايمًا
 * (ولو update_url فاضي بيروح صفحة التحميل الرسمية)، ومعاه «حاول تاني» بيعيد الفحص.
 */
@Composable
fun UpdateGate(client: SupabaseClient, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val c = LocalWanasColors.current
    var blocked by remember { mutableStateOf(false) }
    var actionUrl by remember { mutableStateOf(AppUpdate.FALLBACK_DOWNLOAD_URL) }
    var attempt by remember { mutableStateOf(0) }

    LaunchedEffect(attempt) {
        if (DebugGates.forceUpdate) {
            blocked = true
            actionUrl = AppUpdate.actionUrl(null, null)
            android.util.Log.i("WanasUpdate", "UPDATE_GATE_FORCED debug=true")
            android.util.Log.i("WanasUpdate", "UPDATE_ACTION_PRESENT=true url=$actionUrl source=fallback")
            return@LaunchedEffect
        }
        val installed = AppUpdate.installedVersion()
        val config = withContext(Dispatchers.IO) { client.appConfig() }
        val latest = withContext(Dispatchers.IO) { client.latestRelease() }
        val minVersion = DebugGates.minVersionOverride ?: config.minAppVersion
        val mustBlock = AppUpdate.needsBlock(installed, minVersion)
        val newer = AppUpdate.isNewer(latest?.version, installed)
        val url = AppUpdate.actionUrl(config.updateUrl, latest?.apkUrl)
        val source = when {
            config.updateUrl.isNotBlank() -> "app_config"
            !latest?.apkUrl.isNullOrBlank() -> "app_releases"
            else -> "fallback"
        }
        android.util.Log.i(
            "WanasUpdate",
            "UPDATE_CHECK installed=$installed min=$minVersion block=$mustBlock " +
                "minSource=${if (DebugGates.minVersionOverride != null) "debug" else "app_config"} " +
                "latest=${latest?.version} newer=$newer url=$url",
        )
        if (mustBlock) {
            actionUrl = url
            blocked = true
            android.util.Log.i("WanasUpdate", "UPDATE_GATE_BLOCKED url=$url")
            // الزرار لازم يكون موجود دايمًا — الماركر ده بيتأكد منه جوب اللقطات
            android.util.Log.i("WanasUpdate", "UPDATE_ACTION_PRESENT=true url=$url source=$source")
        } else {
            blocked = false
        }
    }

    if (!blocked) {
        content()
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .padding(24.dp)
            .semantics { contentDescription = "شاشة تحديث التطبيق" },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.drawable.wanas_logo),
            contentDescription = "WANAS",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(96.dp),
        )
        Spacer(Modifier.height(18.dp))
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
        Spacer(Modifier.height(8.dp))
        Text(
            "التحديث مجاني ومش بيمسح حاجة من حسابك أو منشوراتك.",
            style = MaterialTheme.typography.bodySmall,
            color = c.goldText,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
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
                    android.util.Log.i("WanasUpdate", "UPDATE_OPEN_URL url=$actionUrl")
                    runCatching {
                        context.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(actionUrl),
                            ),
                        )
                    }
                }
                .padding(vertical = 16.dp)
                .semantics { contentDescription = "تحديث الآن" },
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "حاول تاني",
            style = MaterialTheme.typography.titleSmall,
            color = c.text,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(c.surface2)
                .clickable {
                    android.util.Log.i("WanasUpdate", "UPDATE_RETRY attempt=${attempt + 1}")
                    blocked = false
                    attempt += 1
                }
                .padding(vertical = 14.dp)
                .semantics { contentDescription = "حاول تاني" },
        )
    }
}
