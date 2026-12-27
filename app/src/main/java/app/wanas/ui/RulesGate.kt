package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * بند ٢٢٩: بوابة قواعد المجتمع أول دخول — نفس سلوك RN في `app/community-rules.tsx?first=1`
 * و`components/auth-gate.tsx`: بتظهر مرة واحدة، والقبول بيتحفظ على الجهاز وعلى الحساب.
 */
private val FIRST_RUN_RULES = listOf(
    "احترام الناس" to "ممنوع الشتيمة والتنمر والتهديد والتحرش. اختلف براحتك لكن بأدب.",
    "الأمان" to "ممنوع المحتوى اللي بيشجّع على العنف أو إيذاء النفس أو الاحتيال أو النصب.",
    "الخصوصية" to "ماتنشرش بيانات حد أو صوره أو رسائله من غير إذنه.",
    "حقوق الغير" to "انشر اللي بتملكه أو اللي ليك حق فيه، وانسب الحاجة لصاحبها.",
    "المحتوى العام" to "المنشورات والتعليقات والقصص والفيديوهات والمجالس بتتفحص تلقائيًا.",
)

@Composable
fun FirstRunRulesGate(client: SupabaseClient, onAccepted: () -> Unit) {
    val c = LocalWanasColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("قواعد المجتمع", style = MaterialTheme.typography.headlineSmall, color = c.text)
        Text(
            "قبل ما تبدأ، دي القواعد اللي بتتطبق على ونس.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.muted,
        )
        FIRST_RUN_RULES.forEach { (title, body) ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface2, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = c.text)
                Text(body, style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
        }
        Spacer(Modifier.height(4.dp))
        Button(
            onClick = {
                if (busy) return@Button
                busy = true
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { client.acceptRules() }
                    context.getSharedPreferences("wanas_rules", android.content.Context.MODE_PRIVATE)
                        .edit().putBoolean("accepted", true).apply()
                    android.util.Log.i("WanasRules", "RULES_ACCEPTED local=true server=$ok")
                    onAccepted()
                }
            },
            enabled = !busy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .semantics { contentDescription = "أوافق على القواعد" },
            colors = ButtonDefaults.buttonColors(containerColor = c.gold),
        ) {
            Text(if (busy) "…" else "أوافق على القواعد", color = c.background)
        }
    }
}
