package app.wanas.ui.pkg_c

import androidx.compose.runtime.Composable
import app.wanas.data.SupabaseClient
import app.wanas.ui.PlaceholderScreen

/**
 * شاشات الحزمة ج — كل دالة هنا بتترسم من ui/Routes.kt.
 * القاعدة: العامل بيعدّل جسم الدالة بس، ومابيلمسش أي ملف تاني.
 */

@Composable
fun AccountScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    AccountContent(client = client, onBack = onBack, arg = arg)
}

@Composable
fun AdhkarScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    app.wanas.ui.AdhkarScreen(onBack = onBack)
}

@Composable
fun AuthScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    app.wanas.ui.LoginScreen(client = client, onSignedIn = onBack)
}

@Composable
fun AuthCallbackScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/auth-callback", onBack = onBack)
}

@Composable
fun CallSettingsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    CallSettingsContent(client = client, onBack = onBack, arg = arg)
}

@Composable
fun CallIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    CallIdContent(client = client, onBack = onBack, arg = arg)
}

@Composable
fun CouncilIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    // غرفة المجلس الحقيقية في CouncilRoom.kt — من غير معرّف بتعرض اختيار المجلس.
    CouncilRoomScreen(client = client, onBack = onBack, arg = arg)
}

@Composable
fun DialectScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    DialectContent(client = client, onBack = onBack, arg = arg)
}

@Composable
fun ForgotPasswordScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    ForgotPasswordContent(client = client, onBack = onBack, arg = arg)
}

@Composable
fun IsmScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    app.wanas.ui.AsmaScreen(onBack = onBack)
}

@Composable
fun LanguageScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    LanguageContent(client = client, onBack = onBack, arg = arg)
}

@Composable
fun LiveIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    LiveIdContent(client = client, onBack = onBack, arg = arg)
}

@Composable
fun LiveNewScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    LiveNewContent(client = client, onBack = onBack, arg = arg)
}

@Composable
fun LoginCodeScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    LoginCodeContent(client = client, onBack = onBack, arg = arg)
}

@Composable
fun MajlisSettingsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    MajlisSettingsContent(client = client, onBack = onBack, arg = arg)
}

@Composable
fun MorningScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    MorningContent(client = client, onBack = onBack, arg = arg)
}

@Composable
fun OauthCallbackScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/oauth/callback", onBack = onBack)
}

@Composable
fun PrayerScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    app.wanas.ui.PrayerScreen(onBack = onBack)
}

@Composable
fun PrivacyScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    app.wanas.ui.SettingsScreen(client = client, onBack = onBack)
}

@Composable
fun RamadanScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    RamadanContent(client = client, onBack = onBack, arg = arg)
}

@Composable
fun RemixScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    app.wanas.ui.RemixScreen(client = client, onBack = onBack)
}

@Composable
fun RuqyaScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    app.wanas.ui.AdhkarScreen(onBack = onBack)
}

@Composable
fun SettingsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    app.wanas.ui.SettingsScreen(client = client, onBack = onBack)
}

@Composable
fun SettingsMediaScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    SettingsMediaContent(client = client, onBack = onBack, arg = arg)
}

@Composable
fun TasbeehScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    app.wanas.ui.TasbihScreen(onBack = onBack)
}

@Composable
fun TwoFactorScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    TwoFactorContent(client = client, onBack = onBack, arg = arg)
}

@Composable
fun VerifyEmailScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    VerifyEmailContent(client = client, onBack = onBack, arg = arg)
}

@Composable
fun VoiceCallScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    VoiceCallContent(client = client, onBack = onBack, arg = arg)
}
