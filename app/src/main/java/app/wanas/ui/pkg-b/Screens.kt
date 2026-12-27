package app.wanas.ui.pkg_b

import androidx.compose.runtime.Composable
import app.wanas.data.SupabaseClient

/**
 * شاشات الحزمة ب — بتترسم من ui/Routes.kt.
 * التوقيع: fun XScreen(client, onBack, arg: String? = null)
 * `arg` هو الجزء المتغير من الراوت: /page/<id> → arg = id، /u/<username> → arg = username.
 */

@Composable
fun AiChatScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    app.wanas.ui.AssistantScreen(client, onBack)
}

@Composable
fun CapsuleScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    app.wanas.ui.CapsuleScreen(client, onBack)
}

@Composable
fun MemoriesScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    app.wanas.ui.MemoriesScreen(client, onBack)
}

@Composable
fun ModerationScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    app.wanas.ui.ModerationScreen(client, onBack)
}

@Composable
fun MutedWordsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    app.wanas.ui.MutedWordsScreen(onBack)
}

@Composable
fun NamesScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    NotReadyScreen(
        title = "الأسماء",
        reason = "الشاشة دي للأسماء البديلة اللي تظهر بها في ونس. جدول الأسماء ودالة حفظها لسه مش موجودين في العميل.",
        onBack = onBack,
        links = listOf("ملفك" to "/profile-settings"),
    )
}
