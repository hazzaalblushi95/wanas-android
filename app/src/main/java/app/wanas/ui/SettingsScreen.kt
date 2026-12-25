package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.PrivacySettings
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


@Composable
private fun SettingsRow(label: String, desc: String, value: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalWanasColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(c.surface, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = c.text,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = value,
            onCheckedChange = onChange,
            modifier = Modifier.semantics { contentDescription = desc },
        )
    }
}

/** الإعدادات — الخصوصية والأمان اللي بتتحفظ على السيرفر في profiles. */
@Composable
fun SettingsScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var s by remember { mutableStateOf(PrivacySettings()) }
    var loaded by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }

    fun save(next: PrivacySettings) {
        s = next
        scope.launch {
            val err = withContext(Dispatchers.IO) { client.savePrivacy(next) }
            note = err ?: "اتحفظ"
        }
    }

    LaunchedEffect(Unit) {
        val p = withContext(Dispatchers.IO) { client.privacy() }
        s = p
        loaded = true
        android.util.Log.i(
            "WanasSettings",
            "loaded followers=${p.hideFollowers} following=${p.hideFollowing} friends=${p.hideFriends} " +
                "locked=${p.locked} tags=${p.tagPolicy}",
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .semantics { contentDescription = "شاشة الإعدادات" },
    ) {
        Text(
            "رجوع",
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من الإعدادات" },
        )
        Spacer(Modifier.height(6.dp))
        Text("الإعدادات", style = MaterialTheme.typography.titleMedium, color = c.text)
        Text(
            "الخصوصية والأمان — بيتحفظوا على السيرفر",
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
        )
        Spacer(Modifier.height(12.dp))
        if (!loaded) {
            Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            return@Column
        }
        SettingsRow("اخفي متابعيني", "سويتش اخفاء المتابعين", s.hideFollowers) { save(s.copy(hideFollowers = it)) }
        SettingsRow("اخفي اللي بتتابعهم", "سويتش اخفاء المتابَعين", s.hideFollowing) { save(s.copy(hideFollowing = it)) }
        SettingsRow("اخفي أصدقائي", "سويتش اخفاء الأصدقاء", s.hideFriends) { save(s.copy(hideFriends = it)) }
        SettingsRow("اقفل حسابي", "سويتش قفل الحساب", s.locked) { save(s.copy(locked = it)) }
        Spacer(Modifier.height(10.dp))
        Text(
            "مين يقدر يعمل منشن لك",
            style = MaterialTheme.typography.labelLarge,
            color = c.muted,
        )
        Spacer(Modifier.height(6.dp))
        Row {
            listOf("everyone" to "الكل", "friends" to "الأصدقاء", "nobody" to "محدش").forEach { (key, label) ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (s.tagPolicy == key) c.goldText else c.muted,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .background(c.surface, RoundedCornerShape(20.dp))
                        .clickable { save(s.copy(tagPolicy = key)) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .semantics { contentDescription = "منشن $label" },
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("الثيم", style = MaterialTheme.typography.labelLarge, color = c.muted)
        Spacer(Modifier.height(6.dp))
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val themePrefs = remember { ctx.getSharedPreferences("wanas_theme", android.content.Context.MODE_PRIVATE) }
        val themeMode = ThemeMode.value
        Row {
            listOf("dark" to "داكن", "light" to "فاتح", "system" to "حسب النظام").forEach { (key, label) ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (themeMode == key) c.goldText else c.muted,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .background(c.surface, RoundedCornerShape(20.dp))
                        .clickable {
                            ThemeMode.value = key
                            themePrefs.edit().putString("mode", key).apply()
                            android.util.Log.i("WanasTheme", "chosen=$key")
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .semantics { contentDescription = "ثيم $label" },
                )
            }
        }
        if (note.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(note, style = MaterialTheme.typography.bodySmall, color = c.goldText)
        }
        Spacer(Modifier.height(20.dp))
    }
}
