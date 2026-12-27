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
fun ContentSettingsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    NotReadyScreen(
        title = "إعدادات المحتوى",
        reason = "الشاشة دي بتحدد نوع المحتوى اللي يظهرلك في الموجز (صور/فيديو/كتابة) ومصادر الاقتراحات. الفلترة نفسها لازم تتطبق في الموجز المشترك، وده لسه مش موصول.",
        onBack = onBack,
        links = listOf("الكلمات المكتومة" to "/muted-words", "الأمان" to "/safety"),
    )
}

@Composable
fun HighlightIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    NotReadyScreen(
        title = "هايلايت",
        reason = "الهايلايت بيجمع قصص حد في مجموعة واحدة. جدول الهايلايتس ودالة قراءته لسه مش موجودين في العميل، فمفيش داتا حقيقية تتعرض.",
        onBack = onBack,
        links = listOf("القصص" to "/stories"),
    )
}

@Composable
fun MemoriesScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    app.wanas.ui.MemoriesScreen(client, onBack)
}

@Composable
fun ModNoticeScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    NotReadyScreen(
        title = "إشعار إشراف",
        reason = "ده إشعار بيوصل لما محتوى ليك يتشال أو حسابك ياخد إجراء. جدول إشعارات الإشراف للمستخدم لسه مش موجود، ومفيش دالة تجيبه.",
        onBack = onBack,
        links = listOf("قواعد المجتمع" to "/community-rules", "الدعم" to "/support"),
    )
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

@Composable
fun QuietModeScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    NotReadyScreen(
        title = "الوضع الهادئ",
        reason = "الوضع الهادئ بيكتم الإشعارات والأصوات في وقت تحدده. تشغيله لازم يتقرا في إشعارات التطبيق وفي الأصوات، ودول ملفات مشتركة لسه مش بتقرا الإعداد.",
        onBack = onBack,
        links = listOf("الأصوات" to "/sounds", "راحتك" to "/wellbeing"),
    )
}

