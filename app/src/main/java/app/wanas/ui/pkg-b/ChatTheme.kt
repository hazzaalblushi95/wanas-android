package app.wanas.ui.pkg_b

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.SupabaseClient
import app.wanas.ui.ChatThemePicker
import app.wanas.ui.ChatThemeStore
import app.wanas.ui.LocalWanasColors

/**
 * `/chat-theme` — ثيم الونسة: الخمسة اللي في `ui/ChatThemes.kt` بنفس أسمائها وألوانها،
 * والاختيار بيتحفظ على الجهاز في نفس المتجر اللي شاشة المحادثة بتقرا منه
 * (`ChatThemeStore`)، فالثيم بيتغيّر في المحادثة فورًا بعد الحفظ.
 */
@Composable
fun ChatThemeScreen(client: SupabaseClient, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val ctx = LocalContext.current
    var current by remember { mutableStateOf(ChatThemeStore.load(ctx)) }
    var saved by remember { mutableStateOf<String?>(null) }

    BScreen(
        title = "ثيم الونسة",
        backDesc = "رجوع من ثيم الونسة",
        onBack = onBack,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
                .semantics { contentDescription = "شاشة ثيم الونسة" },
        ) {
            Text(
                text = "اختار ثيم المحادثة — بيتطبق على كل المحادثات وبيتحفظ على جهازك.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            ChatThemePicker(
                current = current,
                onPick = { picked ->
                    current = picked
                    ChatThemeStore.save(ctx, picked)
                    saved = picked.name
                    android.util.Log.i("WanasChatB", "CHAT_THEME saved id=" + picked.id)
                },
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            )
            val s = saved
            if (s != null) {
                Text(
                    text = "الثيم الحالي: " + s,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.goldText,
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .semantics { contentDescription = "الثيم المحفوظ " + s },
                )
            }
        }
    }
}
