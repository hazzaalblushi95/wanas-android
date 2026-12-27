package app.wanas.ui.pkg_c

import androidx.compose.runtime.Composable
import app.wanas.data.SupabaseClient
import app.wanas.ui.PlaceholderScreen

/**
 * شاشات الحزمة ج — بتترسم من ui/Routes.kt.
 * التوقيع: fun XScreen(client, onBack, arg: String? = null)
 * `arg` هو الجزء المتغير من الراوت: /page/<id> → arg = id، /u/<username> → arg = username.
 */

@Composable
fun AccountScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/account", arg = arg, onBack = onBack)
}

@Composable
fun AdhkarScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/adhkar", arg = arg, onBack = onBack)
}

@Composable
fun AuthScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/auth", arg = arg, onBack = onBack)
}

@Composable
fun AuthCallbackScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/auth-callback", arg = arg, onBack = onBack)
}

@Composable
fun CallSettingsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/call-settings", arg = arg, onBack = onBack)
}

@Composable
fun CallIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/call/[id]", arg = arg, onBack = onBack)
}

@Composable
fun CouncilIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/council/[id]", arg = arg, onBack = onBack)
}

@Composable
fun DialectScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/dialect", arg = arg, onBack = onBack)
}

@Composable
fun ForgotPasswordScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/forgot-password", arg = arg, onBack = onBack)
}

@Composable
fun IsmScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/ism", arg = arg, onBack = onBack)
}

@Composable
fun LanguageScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/language", arg = arg, onBack = onBack)
}

@Composable
fun LiveIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/live/[id]", arg = arg, onBack = onBack)
}

@Composable
fun LiveNewScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/live/new", arg = arg, onBack = onBack)
}

@Composable
fun LoginCodeScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/login-code", arg = arg, onBack = onBack)
}

@Composable
fun MajlisSettingsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/majlis-settings", arg = arg, onBack = onBack)
}

@Composable
fun MorningScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/morning", arg = arg, onBack = onBack)
}

@Composable
fun OauthCallbackScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/oauth/callback", arg = arg, onBack = onBack)
}

@Composable
fun PrayerScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/prayer", arg = arg, onBack = onBack)
}

@Composable
fun PrivacyScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/privacy", arg = arg, onBack = onBack)
}

@Composable
fun RamadanScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/ramadan", arg = arg, onBack = onBack)
}

@Composable
fun RemixScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/remix", arg = arg, onBack = onBack)
}

@Composable
fun RuqyaScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/ruqya", arg = arg, onBack = onBack)
}

@Composable
fun SettingsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/settings", arg = arg, onBack = onBack)
}

@Composable
fun SettingsMediaScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/settings-media", arg = arg, onBack = onBack)
}

@Composable
fun TasbeehScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/tasbeeh", arg = arg, onBack = onBack)
}

@Composable
fun TwoFactorScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/two-factor", arg = arg, onBack = onBack)
}

@Composable
fun VerifyEmailScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/verify-email", arg = arg, onBack = onBack)
}

@Composable
fun VoiceCallScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/voice-call", arg = arg, onBack = onBack)
}
