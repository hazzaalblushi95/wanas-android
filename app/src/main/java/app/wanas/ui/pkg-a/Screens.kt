package app.wanas.ui.pkg_a

import androidx.compose.runtime.Composable
import app.wanas.data.SupabaseClient
import app.wanas.ui.PlaceholderScreen

/**
 * شاشات الحزمة أ — كل دالة هنا بتترسم من ui/Routes.kt.
 * القاعدة: العامل بيعدّل جسم الدالة بس، ومابيلمسش أي ملف تاني.
 */

@Composable
fun CreatorScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/creator", onBack = onBack)
}

@Composable
fun EarningsScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/earnings", onBack = onBack)
}

@Composable
fun FriendsScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/friends", onBack = onBack)
}

@Composable
fun MedalsScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/medals", onBack = onBack)
}

@Composable
fun MyCardScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/my-card", onBack = onBack)
}

@Composable
fun PageIdScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/page/[id]", onBack = onBack)
}

@Composable
fun PageNewScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/page/new", onBack = onBack)
}

@Composable
fun PeopleListScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/people-list", onBack = onBack)
}

@Composable
fun ProfileExtrasScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/profile-extras", onBack = onBack)
}

@Composable
fun ProfileSettingsScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/profile-settings", onBack = onBack)
}

@Composable
fun PublicStoriesScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/public-stories", onBack = onBack)
}

@Composable
fun PublicStoryNewScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/public-story/new", onBack = onBack)
}

@Composable
fun SavedScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/saved", onBack = onBack)
}

@Composable
fun SquadScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/squad", onBack = onBack)
}

@Composable
fun SquadIdScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/squad/[id]", onBack = onBack)
}

@Composable
fun StarredScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/starred", onBack = onBack)
}

@Composable
fun StoriesScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/stories", onBack = onBack)
}

@Composable
fun StoryNewScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/story/new", onBack = onBack)
}

@Composable
fun SubscriptionScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/subscription", onBack = onBack)
}

@Composable
fun TaggedPostsScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/tagged-posts", onBack = onBack)
}

@Composable
fun ThankCardScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/thank-card", onBack = onBack)
}

@Composable
fun UUsernameScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/u/[username]", onBack = onBack)
}

@Composable
fun UserIdScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/user/[id]", onBack = onBack)
}

@Composable
fun VerificationScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/verification", onBack = onBack)
}

@Composable
fun VisitorsScreen(client: SupabaseClient, onBack: () -> Unit) {
    PlaceholderScreen(route = "/visitors", onBack = onBack)
}
