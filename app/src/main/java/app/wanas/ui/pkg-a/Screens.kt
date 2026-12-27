package app.wanas.ui.pkg_a

import androidx.compose.runtime.Composable
import app.wanas.data.SupabaseClient
import app.wanas.ui.PlaceholderScreen

/**
 * شاشات الحزمة أ — بتترسم من ui/Routes.kt.
 * التوقيع: fun XScreen(client, onBack, arg: String? = null)
 * `arg` هو الجزء المتغير من الراوت: /page/<id> → arg = id، /u/<username> → arg = username.
 */

@Composable
fun CreatorScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/creator", arg = arg, onBack = onBack)
}

@Composable
fun EarningsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/earnings", arg = arg, onBack = onBack)
}

@Composable
fun FriendsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/friends", arg = arg, onBack = onBack)
}

@Composable
fun MedalsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/medals", arg = arg, onBack = onBack)
}

@Composable
fun MyCardScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/my-card", arg = arg, onBack = onBack)
}

@Composable
fun PageIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/page/[id]", arg = arg, onBack = onBack)
}

@Composable
fun PageNewScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/page/new", arg = arg, onBack = onBack)
}

@Composable
fun PeopleListScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/people-list", arg = arg, onBack = onBack)
}

@Composable
fun ProfileExtrasScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/profile-extras", arg = arg, onBack = onBack)
}

@Composable
fun ProfileSettingsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/profile-settings", arg = arg, onBack = onBack)
}

@Composable
fun PublicStoriesScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/public-stories", arg = arg, onBack = onBack)
}

@Composable
fun PublicStoryNewScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/public-story/new", arg = arg, onBack = onBack)
}

@Composable
fun SavedScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/saved", arg = arg, onBack = onBack)
}

@Composable
fun SquadScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/squad", arg = arg, onBack = onBack)
}

@Composable
fun SquadIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/squad/[id]", arg = arg, onBack = onBack)
}

@Composable
fun StarredScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/starred", arg = arg, onBack = onBack)
}

@Composable
fun StoriesScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/stories", arg = arg, onBack = onBack)
}

@Composable
fun StoryNewScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/story/new", arg = arg, onBack = onBack)
}

@Composable
fun SubscriptionScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/subscription", arg = arg, onBack = onBack)
}

@Composable
fun TaggedPostsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/tagged-posts", arg = arg, onBack = onBack)
}

@Composable
fun ThankCardScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/thank-card", arg = arg, onBack = onBack)
}

@Composable
fun UUsernameScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/u/[username]", arg = arg, onBack = onBack)
}

@Composable
fun UserIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/user/[id]", arg = arg, onBack = onBack)
}

@Composable
fun VerificationScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/verification", arg = arg, onBack = onBack)
}

@Composable
fun VisitorsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/visitors", arg = arg, onBack = onBack)
}
