package app.wanas.ui.pkg_b

import androidx.compose.runtime.Composable
import app.wanas.data.SupabaseClient
import app.wanas.ui.PlaceholderScreen

/**
 * شاشات الحزمة ب — كل دالة هنا بتترسم من ui/Routes.kt.
 * القاعدة: العامل بيعدّل جسم الدالة بس، ومابيلمسش أي ملف تاني.
 */

@Composable
fun AiChatScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/ai-chat", onBack = onBack)
}

@Composable
fun CapsuleScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/capsule", onBack = onBack)
}

@Composable
fun ChatThemeScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/chat-theme", onBack = onBack)
}

@Composable
fun ChatIdScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/chat/[id]", onBack = onBack)
}

@Composable
fun ChatInfoIdScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/chat/info/[id]", onBack = onBack)
}

@Composable
fun CommunityRulesScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/community-rules", onBack = onBack)
}

@Composable
fun ContentSettingsScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/content-settings", onBack = onBack)
}

@Composable
fun DiscoverScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/discover", onBack = onBack)
}

@Composable
fun EditPostScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/edit-post", onBack = onBack)
}

@Composable
fun GlossaryScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/glossary", onBack = onBack)
}

@Composable
fun GuideScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/guide", onBack = onBack)
}

@Composable
fun HelpScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/help", onBack = onBack)
}

@Composable
fun HighlightIdScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/highlight/[id]", onBack = onBack)
}

@Composable
fun IdeasScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/ideas", onBack = onBack)
}

@Composable
fun LegalScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/legal", onBack = onBack)
}

@Composable
fun MemoriesScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/memories", onBack = onBack)
}

@Composable
fun ModNoticeScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/mod-notice", onBack = onBack)
}

@Composable
fun ModerationScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/moderation", onBack = onBack)
}

@Composable
fun MutedWordsScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/muted-words", onBack = onBack)
}

@Composable
fun NamesScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/names", onBack = onBack)
}

@Composable
fun NotificationsScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/notifications", onBack = onBack)
}

@Composable
fun OnThisDayScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/on-this-day", onBack = onBack)
}

@Composable
fun PostIdScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/post/[id]", onBack = onBack)
}

@Composable
fun PostNewScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/post/new", onBack = onBack)
}

@Composable
fun QuietModeScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/quiet-mode", onBack = onBack)
}

@Composable
fun SafetyScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/safety", onBack = onBack)
}

@Composable
fun SoundsScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/sounds", onBack = onBack)
}

@Composable
fun StampsScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/stamps", onBack = onBack)
}

@Composable
fun StickersScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/stickers", onBack = onBack)
}

@Composable
fun SupportScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/support", onBack = onBack)
}

@Composable
fun WellbeingScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/wellbeing", onBack = onBack)
}

@Composable
fun WhatsnewScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/whatsnew", onBack = onBack)
}
