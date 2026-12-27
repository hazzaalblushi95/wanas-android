package app.wanas.ui.pkg_c

import androidx.compose.runtime.Composable
import app.wanas.data.SupabaseClient
import app.wanas.ui.PlaceholderScreen

/**
 * شاشات الحزمة ج — كل دالة هنا بتترسم من ui/Routes.kt.
 * القاعدة: العامل بيعدّل جسم الدالة بس، ومابيلمسش أي ملف تاني.
 */

@Composable
fun AccountScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/account", onBack = onBack)
}

@Composable
fun AdhkarScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/adhkar", onBack = onBack)
}

@Composable
fun AuthScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/auth", onBack = onBack)
}

@Composable
fun AuthCallbackScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/auth-callback", onBack = onBack)
}

@Composable
fun CallSettingsScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/call-settings", onBack = onBack)
}

@Composable
fun CallIdScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/call/[id]", onBack = onBack)
}

@Composable
fun CouncilIdScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/council/[id]", onBack = onBack)
}

@Composable
fun DialectScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/dialect", onBack = onBack)
}

@Composable
fun ForgotPasswordScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/forgot-password", onBack = onBack)
}

@Composable
fun IsmScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/ism", onBack = onBack)
}

@Composable
fun LanguageScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/language", onBack = onBack)
}

@Composable
fun LiveIdScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/live/[id]", onBack = onBack)
}

@Composable
fun LiveNewScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/live/new", onBack = onBack)
}

@Composable
fun LoginCodeScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/login-code", onBack = onBack)
}

@Composable
fun MajlisSettingsScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/majlis-settings", onBack = onBack)
}

@Composable
fun MorningScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/morning", onBack = onBack)
}

@Composable
fun OauthCallbackScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/oauth/callback", onBack = onBack)
}

@Composable
fun PrayerScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/prayer", onBack = onBack)
}

@Composable
fun PrivacyScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/privacy", onBack = onBack)
}

@Composable
fun RamadanScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/ramadan", onBack = onBack)
}

@Composable
fun RemixScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/remix", onBack = onBack)
}

@Composable
fun RuqyaScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/ruqya", onBack = onBack)
}

@Composable
fun SettingsScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/settings", onBack = onBack)
}

@Composable
fun SettingsMediaScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/settings-media", onBack = onBack)
}

@Composable
fun TasbeehScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/tasbeeh", onBack = onBack)
}

@Composable
fun TwoFactorScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/two-factor", onBack = onBack)
}

@Composable
fun VerifyEmailScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/verify-email", onBack = onBack)
}

@Composable
fun VoiceCallScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/voice-call", onBack = onBack)
}
