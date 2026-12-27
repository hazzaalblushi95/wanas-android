package app.wanas.ui.pkg_b

import androidx.compose.runtime.Composable
import app.wanas.data.SupabaseClient
import app.wanas.ui.PlaceholderScreen

/**
 * شاشات الحزمة ب — بتترسم من ui/Routes.kt.
 * التوقيع: fun XScreen(client, onBack, arg: String? = null)
 * `arg` هو الجزء المتغير من الراوت: /page/<id> → arg = id، /u/<username> → arg = username.
 */

@Composable
fun AiChatScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/ai-chat", arg = arg, onBack = onBack)
}

@Composable
fun CapsuleScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/capsule", arg = arg, onBack = onBack)
}

@Composable
fun ChatThemeScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/chat-theme", arg = arg, onBack = onBack)
}

@Composable
fun ChatIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/chat/[id]", arg = arg, onBack = onBack)
}

@Composable
fun ChatInfoIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/chat/info/[id]", arg = arg, onBack = onBack)
}

@Composable
fun CommunityRulesScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/community-rules", arg = arg, onBack = onBack)
}

@Composable
fun ContentSettingsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/content-settings", arg = arg, onBack = onBack)
}

@Composable
fun DiscoverScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/discover", arg = arg, onBack = onBack)
}

@Composable
fun EditPostScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/edit-post", arg = arg, onBack = onBack)
}

@Composable
fun GlossaryScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/glossary", arg = arg, onBack = onBack)
}

@Composable
fun GuideScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/guide", arg = arg, onBack = onBack)
}

@Composable
fun HelpScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/help", arg = arg, onBack = onBack)
}

@Composable
fun HighlightIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/highlight/[id]", arg = arg, onBack = onBack)
}

@Composable
fun IdeasScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/ideas", arg = arg, onBack = onBack)
}

@Composable
fun LegalScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/legal", arg = arg, onBack = onBack)
}

@Composable
fun MemoriesScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/memories", arg = arg, onBack = onBack)
}

@Composable
fun ModNoticeScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/mod-notice", arg = arg, onBack = onBack)
}

@Composable
fun ModerationScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/moderation", arg = arg, onBack = onBack)
}

@Composable
fun MutedWordsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/muted-words", arg = arg, onBack = onBack)
}

@Composable
fun NamesScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/names", arg = arg, onBack = onBack)
}

@Composable
fun NotificationsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/notifications", arg = arg, onBack = onBack)
}

@Composable
fun OnThisDayScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/on-this-day", arg = arg, onBack = onBack)
}

@Composable
fun PostIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/post/[id]", arg = arg, onBack = onBack)
}

@Composable
fun PostNewScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/post/new", arg = arg, onBack = onBack)
}

@Composable
fun QuietModeScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/quiet-mode", arg = arg, onBack = onBack)
}

@Composable
fun SafetyScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/safety", arg = arg, onBack = onBack)
}

@Composable
fun SoundsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/sounds", arg = arg, onBack = onBack)
}

@Composable
fun StampsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/stamps", arg = arg, onBack = onBack)
}

@Composable
fun StickersScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/stickers", arg = arg, onBack = onBack)
}

@Composable
fun SupportScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/support", arg = arg, onBack = onBack)
}

@Composable
fun WellbeingScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/wellbeing", arg = arg, onBack = onBack)
}

@Composable
fun WhatsnewScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/whatsnew", arg = arg, onBack = onBack)
}
