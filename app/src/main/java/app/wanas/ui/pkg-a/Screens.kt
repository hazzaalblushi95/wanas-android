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
fun PublicStoriesScreen(client: SupabaseClient, onBack: (, arg: String? = null) -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/public-stories", arg = arg, onBack = onBack)
}
@Composable
fun PublicStoryNewScreen(client: SupabaseClient, onBack: (, arg: String? = null) -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/public-story/new", arg = arg, onBack = onBack)
}
@Composable
fun SavedScreen(client: SupabaseClient, onBack: (, arg: String? = null) -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/saved", arg = arg, onBack = onBack)
}
@Composable
fun StoriesScreen(client: SupabaseClient, onBack: (, arg: String? = null) -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/stories", arg = arg, onBack = onBack)
}
@Composable
fun StoryNewScreen(client: SupabaseClient, onBack: (, arg: String? = null) -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/story/new", arg = arg, onBack = onBack)
}
@Composable
fun TaggedPostsScreen(client: SupabaseClient, onBack: (, arg: String? = null) -> Unit, arg: String? = null) {
    PlaceholderScreen(route = "/tagged-posts", arg = arg, onBack = onBack)
}
