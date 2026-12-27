package app.wanas.ui.pkg_b

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.wanas.data.SupabaseClient
import app.wanas.ui.ChatScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * `/chat/[id]` — محادثة واحدة بالمعرّف.
 *
 * الاسم الحقيقي للطرف التاني بيتجاب من `conversations` (آخر رسالة) وبعده من `profiles`،
 * وبعدها بنسلّم لشاشة الونسة الكاملة اللي في `ui/ChatScreen.kt` — هي اللي فيها الثيمات
 * والتثبيت والتمييز والبحث والرسالة الصوتية والتفريغ وقفل المحادثة، وكلها متجرّبة على
 * جهاز حقيقي. إعادة كتابتها هنا كانت هتكرّر ٩٠٠ سطر وتضيّع حاجات شغالة.
 */
@Composable
fun ChatIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val peerId = bid(arg, "chat")
    var name by remember(peerId) { mutableStateOf<String?>(null) }
    var loaded by remember(peerId) { mutableStateOf(false) }

    LaunchedEffect(peerId) {
        if (peerId == null) {
            loaded = true
            return@LaunchedEffect
        }
        val resolved = withContext(Dispatchers.IO) {
            val conv = client.conversations().firstOrNull { it.peerId == peerId }
            conv?.name?.takeIf { it.isNotBlank() }
                ?: client.profileById(peerId)?.displayName
        }
        name = resolved
        loaded = true
        android.util.Log.i("WanasChatB", "CHAT_OPEN peer=" + peerId + " name=" + resolved)
    }

    when {
        !loaded -> BScreen(StringsB.s("notif.messages"), "رجوع من المحادثة", onBack) {
            BState(StringsB.s("chat.loading"), "المحادثة بتتحمّل")
        }
        peerId == null -> BScreen(StringsB.s("notif.messages"), "رجوع من المحادثة", onBack) {
            BState(StringsB.s("chat.notFound"), "المحادثة مش موجودة")
        }
        else -> ChatScreen(
            client = client,
            peerId = peerId,
            peerName = name ?: "ونس",
            onBack = onBack,
        )
    }
}
