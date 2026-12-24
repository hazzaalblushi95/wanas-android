package app.wanas.ui

import android.content.Context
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private fun tasbihPrefs(ctx: Context) = ctx.getSharedPreferences("wanas_tasbih", Context.MODE_PRIVATE)

/** السبحة — عدّاد بيحفظ عدده، وكل ما يوصل للهدف بتتحسب دورة. */
@Composable
fun TasbihScreen(onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val ctx = LocalContext.current
    val prefs = remember { tasbihPrefs(ctx) }
    var count by remember { mutableStateOf(prefs.getInt("count", 0)) }
    var rounds by remember { mutableStateOf(prefs.getInt("rounds", 0)) }
    var target by remember { mutableStateOf(prefs.getInt("target", 33)) }

    fun save() {
        prefs.edit().putInt("count", count).putInt("rounds", rounds).putInt("target", target).apply()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .semantics { contentDescription = "شاشة السبحة" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "رجوع",
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من السبحة" },
        )
        Spacer(Modifier.height(8.dp))
        Text("السبحة", style = MaterialTheme.typography.titleMedium, color = c.text)
        Spacer(Modifier.height(4.dp))
        Text("اضغط الدايرة تعدّ، وكل ما توصل للهدف بتتحسب دورة.", style = MaterialTheme.typography.bodySmall, color = c.muted)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(33, 99, 100).forEach { n ->
                Text(
                    "$n",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (target == n) c.background else c.text,
                    modifier = Modifier
                        .background(if (target == n) c.gold else c.surface2, RoundedCornerShape(999.dp))
                        .clickable {
                            target = n
                            save()
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .semantics { contentDescription = "هدف $n" },
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Box(
            modifier = Modifier
                .size(190.dp)
                .background(c.surface, CircleShape)
                .clickable {
                    android.util.Log.i("WanasTasbih", "tap-in count=$count target=$target")
                    count += 1
                    if (count >= target) {
                        count = 0
                        rounds += 1
                        android.util.Log.i("WanasTasbih", "round done rounds=$rounds target=$target")
                    }
                    save()
                    android.util.Log.i("WanasTasbih", "tap count=$count rounds=$rounds target=$target")
                }
                .semantics { contentDescription = "عدّ" },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$count", style = MaterialTheme.typography.titleLarge, color = c.goldText)
                Text("/ $target", style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("دورات: $rounds", style = MaterialTheme.typography.bodyMedium, color = c.text)
        Spacer(Modifier.height(14.dp))
        Text(
            "تصفير",
            style = MaterialTheme.typography.titleSmall,
            color = c.text,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .background(c.surface2, RoundedCornerShape(999.dp))
                .clickable {
                    count = 0
                    rounds = 0
                    save()
                    android.util.Log.i("WanasTasbih", "reset")
                }
                .padding(vertical = 13.dp)
                .semantics { contentDescription = "تصفير السبحة" },
        )
    }
}
