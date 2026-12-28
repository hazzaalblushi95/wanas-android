package app.wanas.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.wanas.data.SupabaseClient
import app.wanas.ui.pkg_a.CreatorScreen
import app.wanas.ui.pkg_a.EarningsScreen
import app.wanas.ui.pkg_a.FriendsScreen
import app.wanas.ui.pkg_a.MedalsScreen
import app.wanas.ui.pkg_a.MyCardScreen
import app.wanas.ui.pkg_a.PageIdScreen
import app.wanas.ui.pkg_a.PageNewScreen
import app.wanas.ui.pkg_a.PeopleListScreen
import app.wanas.ui.pkg_a.ProfileExtrasScreen
import app.wanas.ui.pkg_a.ProfileSettingsScreen
import app.wanas.ui.pkg_a.PublicStoriesScreen
import app.wanas.ui.pkg_a.PublicStoryNewScreen
import app.wanas.ui.pkg_a.SavedScreen
import app.wanas.ui.pkg_a.SquadScreen
import app.wanas.ui.pkg_a.SquadIdScreen
import app.wanas.ui.pkg_a.StarredScreen
import app.wanas.ui.pkg_a.StoriesScreen
import app.wanas.ui.pkg_a.StoryNewScreen
import app.wanas.ui.pkg_a.SubscriptionScreen
import app.wanas.ui.pkg_a.TaggedPostsScreen
import app.wanas.ui.pkg_a.ThankCardScreen
import app.wanas.ui.pkg_a.UUsernameScreen
import app.wanas.ui.pkg_a.UserIdScreen
import app.wanas.ui.pkg_a.VerificationScreen
import app.wanas.ui.pkg_a.VisitorsScreen
import app.wanas.ui.pkg_b.AiChatScreen
import app.wanas.ui.pkg_b.CapsuleScreen
import app.wanas.ui.pkg_b.ChatThemeScreen
import app.wanas.ui.pkg_b.ChatIdScreen
import app.wanas.ui.pkg_b.ChatInfoIdScreen
import app.wanas.ui.pkg_b.CommunityRulesScreen
import app.wanas.ui.pkg_b.ContentSettingsScreen
import app.wanas.ui.pkg_b.DiscoverScreen
import app.wanas.ui.pkg_b.EditPostScreen
import app.wanas.ui.pkg_b.GlossaryScreen
import app.wanas.ui.pkg_b.GuideScreen
import app.wanas.ui.pkg_b.HelpScreen
import app.wanas.ui.pkg_b.HighlightIdScreen
import app.wanas.ui.pkg_b.IdeasScreen
import app.wanas.ui.pkg_b.LegalScreen
import app.wanas.ui.pkg_b.MemoriesScreen
import app.wanas.ui.pkg_b.ModNoticeScreen
import app.wanas.ui.pkg_b.ModerationScreen
import app.wanas.ui.pkg_b.MutedWordsScreen
import app.wanas.ui.pkg_b.NamesScreen
import app.wanas.ui.pkg_b.NotificationsScreen
import app.wanas.ui.pkg_b.OnThisDayScreen
import app.wanas.ui.pkg_b.PostIdScreen
import app.wanas.ui.pkg_b.PostNewScreen
import app.wanas.ui.pkg_b.QuietModeScreen
import app.wanas.ui.pkg_b.SafetyScreen
import app.wanas.ui.pkg_b.SoundsScreen
import app.wanas.ui.pkg_b.StampsScreen
import app.wanas.ui.pkg_b.StickersScreen
import app.wanas.ui.pkg_b.SupportScreen
import app.wanas.ui.pkg_b.WellbeingScreen
import app.wanas.ui.pkg_b.WhatsnewScreen
import app.wanas.ui.pkg_c.AccountScreen
import app.wanas.ui.pkg_c.AdhkarScreen
import app.wanas.ui.pkg_c.AuthScreen
import app.wanas.ui.pkg_c.AuthCallbackScreen
import app.wanas.ui.pkg_c.CallSettingsScreen
import app.wanas.ui.pkg_c.CallIdScreen
import app.wanas.ui.pkg_c.CouncilIdScreen
import app.wanas.ui.pkg_c.DialectScreen
import app.wanas.ui.pkg_c.ForgotPasswordScreen
import app.wanas.ui.pkg_c.IsmScreen
import app.wanas.ui.pkg_c.LanguageScreen
import app.wanas.ui.pkg_c.LiveIdScreen
import app.wanas.ui.pkg_c.LiveNewScreen
import app.wanas.ui.pkg_c.LoginCodeScreen
import app.wanas.ui.pkg_c.MajlisSettingsScreen
import app.wanas.ui.pkg_c.MorningScreen
import app.wanas.ui.pkg_c.OauthCallbackScreen
import app.wanas.ui.pkg_c.PrayerScreen
import app.wanas.ui.pkg_c.PrivacyScreen
import app.wanas.ui.pkg_c.RamadanScreen
import app.wanas.ui.pkg_c.RemixScreen
import app.wanas.ui.pkg_c.RuqyaScreen
import app.wanas.ui.pkg_c.SettingsScreen
import app.wanas.ui.pkg_c.SettingsMediaScreen
import app.wanas.ui.pkg_c.TasbeehScreen
import app.wanas.ui.pkg_c.TwoFactorScreen
import app.wanas.ui.pkg_c.VerifyEmailScreen
import app.wanas.ui.pkg_c.VoiceCallScreen

/**
 * المصدر الوحيد للتنقل.
 * - الراوت الثابت بيتطابق بالاسم.
 * - الراوت اللي فيه [id] أو [username] بيتمرّر الجزء المتغير في `arg`.
 * مفيش showX جديدة في HomeShell: أي شاشة بتتفتح بـ deepTarget = "/route/…".
 */
object Routes {
    val ALL: Set<String> = setOf(
        "/creator",
        "/earnings",
        "/friends",
        "/medals",
        "/my-card",
        "/page/[id]",
        "/page/new",
        "/people-list",
        "/profile-extras",
        "/profile-settings",
        "/public-stories",
        "/public-story/new",
        "/saved",
        "/squad",
        "/squad/[id]",
        "/starred",
        "/stories",
        "/story/new",
        "/subscription",
        "/tagged-posts",
        "/thank-card",
        "/u/[username]",
        "/user/[id]",
        "/verification",
        "/visitors",
        "/ai-chat",
        "/capsule",
        "/chat-theme",
        "/chat/[id]",
        "/chat/info/[id]",
        "/community-rules",
        "/content-settings",
        "/discover",
        "/edit-post",
        "/glossary",
        "/guide",
        "/help",
        "/highlight/[id]",
        "/ideas",
        "/legal",
        "/memories",
        "/mod-notice",
        "/moderation",
        "/muted-words",
        "/names",
        "/notifications",
        "/on-this-day",
        "/post/[id]",
        "/post/new",
        "/quiet-mode",
        "/safety",
        "/sounds",
        "/stamps",
        "/stickers",
        "/support",
        "/wellbeing",
        "/whatsnew",
        "/account",
        "/adhkar",
        "/auth",
        "/auth-callback",
        "/call-settings",
        "/call/[id]",
        "/council/[id]",
        "/dialect",
        "/forgot-password",
        "/ism",
        "/language",
        "/live/[id]",
        "/live/new",
        "/login-code",
        "/majlis-settings",
        "/morning",
        "/oauth/callback",
        "/prayer",
        "/privacy",
        "/ramadan",
        "/remix",
        "/ruqya",
        "/settings",
        "/settings-media",
        "/tasbeeh",
        "/two-factor",
        "/verify-email",
        "/voice-call"
    )

    fun isRoute(route: String): Boolean {
        if (route in ALL) return true
        return ALL.any { it.contains('[') && route.startsWith(it.substringBefore('[')) && route != it.substringBefore('[') }
    }

    @Composable
    fun resolve(route: String, client: SupabaseClient, onBack: () -> Unit) {
        when (route) {
        "/creator" -> CreatorScreen(client, onBack)
        "/earnings" -> EarningsScreen(client, onBack)
        "/friends" -> FriendsScreen(client, onBack)
        "/medals" -> MedalsScreen(client, onBack)
        "/my-card" -> MyCardScreen(client, onBack)
        "/page/new" -> PageNewScreen(client, onBack)
        "/people-list" -> PeopleListScreen(client, onBack)
        "/profile-extras" -> ProfileExtrasScreen(client, onBack)
        "/profile-settings" -> ProfileSettingsScreen(client, onBack)
        "/public-stories" -> PublicStoriesScreen(client, onBack)
        "/public-story/new" -> PublicStoryNewScreen(client, onBack)
        "/saved" -> SavedScreen(client, onBack)
        "/squad" -> SquadScreen(client, onBack)
        "/starred" -> StarredScreen(client, onBack)
        "/stories" -> StoriesScreen(client, onBack)
        "/story/new" -> StoryNewScreen(client, onBack)
        "/subscription" -> SubscriptionScreen(client, onBack)
        "/tagged-posts" -> TaggedPostsScreen(client, onBack)
        "/thank-card" -> ThankCardScreen(client, onBack)
        "/verification" -> VerificationScreen(client, onBack)
        "/visitors" -> VisitorsScreen(client, onBack)
        "/ai-chat" -> AiChatScreen(client, onBack)
        "/capsule" -> CapsuleScreen(client, onBack)
        "/chat-theme" -> ChatThemeScreen(client, onBack)
        "/community-rules" -> CommunityRulesScreen(client, onBack)
        "/content-settings" -> ContentSettingsScreen(client, onBack)
        "/discover" -> DiscoverScreen(client, onBack)
        "/edit-post" -> EditPostScreen(client, onBack)
        "/glossary" -> GlossaryScreen(client, onBack)
        "/guide" -> GuideScreen(client, onBack)
        "/help" -> HelpScreen(client, onBack)
        "/ideas" -> IdeasScreen(client, onBack)
        "/legal" -> LegalScreen(client, onBack)
        "/memories" -> MemoriesScreen(client, onBack)
        "/mod-notice" -> ModNoticeScreen(client, onBack)
        "/moderation" -> ModerationScreen(client, onBack)
        "/muted-words" -> MutedWordsScreen(client, onBack)
        "/names" -> NamesScreen(client, onBack)
        "/notifications" -> NotificationsScreen(client, onBack)
        "/on-this-day" -> OnThisDayScreen(client, onBack)
        "/post/new" -> PostNewScreen(client, onBack)
        "/quiet-mode" -> QuietModeScreen(client, onBack)
        "/safety" -> SafetyScreen(client, onBack)
        "/sounds" -> SoundsScreen(client, onBack)
        "/stamps" -> StampsScreen(client, onBack)
        "/stickers" -> StickersScreen(client, onBack)
        "/support" -> SupportScreen(client, onBack)
        "/wellbeing" -> WellbeingScreen(client, onBack)
        "/whatsnew" -> WhatsnewScreen(client, onBack)
        "/account" -> AccountScreen(client, onBack)
        "/adhkar" -> AdhkarScreen(client, onBack)
        "/auth" -> AuthScreen(client, onBack)
        "/auth-callback" -> AuthCallbackScreen(client, onBack)
        "/call-settings" -> CallSettingsScreen(client, onBack)
        "/dialect" -> DialectScreen(client, onBack)
        "/forgot-password" -> ForgotPasswordScreen(client, onBack)
        "/ism" -> IsmScreen(client, onBack)
        "/language" -> LanguageScreen(client, onBack)
        "/live/new" -> LiveNewScreen(client, onBack)
        "/login-code" -> LoginCodeScreen(client, onBack)
        "/majlis-settings" -> MajlisSettingsScreen(client, onBack)
        "/morning" -> MorningScreen(client, onBack)
        "/oauth/callback" -> OauthCallbackScreen(client, onBack)
        "/prayer" -> PrayerScreen(client, onBack)
        "/privacy" -> PrivacyScreen(client, onBack)
        "/ramadan" -> RamadanScreen(client, onBack)
        "/remix" -> RemixScreen(client, onBack)
        "/ruqya" -> RuqyaScreen(client, onBack)
        "/settings" -> SettingsScreen(client, onBack)
        "/settings-media" -> SettingsMediaScreen(client, onBack)
        "/tasbeeh" -> TasbeehScreen(client, onBack)
        "/two-factor" -> TwoFactorScreen(client, onBack)
        "/verify-email" -> VerifyEmailScreen(client, onBack)
        "/voice-call" -> VoiceCallScreen(client, onBack)
            else -> {
        if (route.startsWith("/edit-post/")) return EditPostScreen(client, onBack, route.removePrefix("/edit-post/").trim('/').ifEmpty { null })
        if (route.startsWith("/chat/info/")) return ChatInfoIdScreen(client, onBack, route.removePrefix("/chat/info/").trim('/').ifEmpty { null })
        if (route.startsWith("/highlight/")) return HighlightIdScreen(client, onBack, route.removePrefix("/highlight/").trim('/').ifEmpty { null })
        if (route.startsWith("/council/")) return CouncilIdScreen(client, onBack, route.removePrefix("/council/").trim('/').ifEmpty { null })
        if (route.startsWith("/squad/")) return SquadIdScreen(client, onBack, route.removePrefix("/squad/").trim('/').ifEmpty { null })
        if (route.startsWith("/page/")) return PageIdScreen(client, onBack, route.removePrefix("/page/").trim('/').ifEmpty { null })
        if (route.startsWith("/user/")) return UserIdScreen(client, onBack, route.removePrefix("/user/").trim('/').ifEmpty { null })
        if (route.startsWith("/chat/")) return ChatIdScreen(client, onBack, route.removePrefix("/chat/").trim('/').ifEmpty { null })
        if (route.startsWith("/post/")) return PostIdScreen(client, onBack, route.removePrefix("/post/").trim('/').ifEmpty { null })
        if (route.startsWith("/call/")) return CallIdScreen(client, onBack, route.removePrefix("/call/").trim('/').ifEmpty { null })
        // مكالمة صوت واردة: لازم الطرف التاني يفضل معروف في المسار
        if (route.startsWith("/voice-call/")) return VoiceCallScreen(client, onBack, route.removePrefix("/voice-call/").trim('/').ifEmpty { null })
        if (route.startsWith("/live/")) return LiveIdScreen(client, onBack, route.removePrefix("/live/").trim('/').ifEmpty { null })
        if (route.startsWith("/u/")) return UUsernameScreen(client, onBack, route.removePrefix("/u/").trim('/').ifEmpty { null })
                PlaceholderScreen(route = route, onBack = onBack)
            }
        }
    }
}

/** شاشة مؤقتة بتحافظ على البيلد أخضر لحد ما الشاشة الحقيقية تتكتب. */
@Composable
fun PlaceholderScreen(route: String, arg: String? = null, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = route, style = MaterialTheme.typography.titleMedium, color = c.text)
        if (arg != null) Text(text = arg, style = MaterialTheme.typography.bodySmall, color = c.muted)
        Text(text = "قيد التنفيذ", style = MaterialTheme.typography.bodySmall, color = c.muted)
        TextButton(onClick = onBack) { Text("رجوع") }
    }
}
