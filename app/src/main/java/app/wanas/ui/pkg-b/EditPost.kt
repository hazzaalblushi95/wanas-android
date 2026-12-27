package app.wanas.ui.pkg_b

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.FeedPost
import app.wanas.data.PostMedia
import app.wanas.data.SupabaseClient
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.pkg_a.arNum
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * `/edit-post` — تعديل نص منشورك من `posts` عبر `updatePost` (PATCH على نفس الصف).
 *
 * الراوت مالوش معرّف في `Routes`، فبنجيب آخر منشور ليك من `myPosts` (لو `arg` وصل
 * بمعرّف بنفتحه هو). التعديل على النص بس هنا؛ تعديل الميديا بيتم عبر
 * `replacePostMedia` ومحتاج واجهة اختيار/رفع كاملة — هتتبني في جولة لوحدها.
 */
@Composable
fun EditPostScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current.applicationContext
    val wanted = bid(arg, "post")

    var post by remember { mutableStateOf<FeedPost?>(null) }
    var text by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var savedOk by remember { mutableStateOf(false) }

    LaunchedEffect(wanted) {
        val p = withContext(Dispatchers.IO) {
            if (wanted != null) client.postById(wanted) else client.myPosts(limit = 1).firstOrNull()
        }
        post = p
        text = p?.body.orEmpty()
        loaded = true
        android.util.Log.i("WanasPostB", "EDIT_OPEN id=" + (p?.id ?: "none") + " chars=" + text.length)
    }

    BScreen(
        title = "تعديل المنشور",
        backDesc = "رجوع من تعديل المنشور",
        onBack = onBack,
        actions = {
            Text(
                text = if (busy) "بنحفظ…" else "احفظ",
                style = MaterialTheme.typography.labelLarge,
                color = if (busy || post == null) c.muted else c.background,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (busy || post == null) c.surface2 else c.gold)
                    .clickable(enabled = !busy && post != null) {
                        val p = post ?: return@clickable
                        val body = text.trim()
                        if (body.isEmpty()) {
                            note = "النص ماينفعش يفضل فاضي."
                            return@clickable
                        }
                        busy = true
                        note = null
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { client.updatePost(p.id, body) }
                            busy = false
                            savedOk = ok
                            note = if (ok) "المنشور اتعدّل." else "التعديل ماحصلش — جرّب تاني."
                            android.util.Log.i(
                                "WanasPostB",
                                "EDIT_SAVE id=" + p.id + " ok=" + ok + " len=" + body.length,
                            )
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics { contentDescription = "احفظ تعديل المنشور" },
            )
        },
    ) {
        when {
            !loaded -> BState(StringsB.s("common.loading"), "المنشور بيتحمّل للتعديل")
            post == null -> BState("مفيش منشور تعدّله — انشر حاجة الأول.", "مفيش منشور")
            else -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
                    .semantics { contentDescription = "شاشة تعديل المنشور" },
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val p = post!!
                Text(
                    text = "بتعدّل منشورك المنشور — التغيير بيظهر لكل الناس فورًا.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    shape = RoundedCornerShape(18.dp),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    minLines = 4,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = c.surface2,
                        unfocusedContainerColor = c.surface2,
                        focusedTextColor = c.text,
                        unfocusedTextColor = c.text,
                        focusedIndicatorColor = c.gold,
                        unfocusedIndicatorColor = c.border,
                        cursorColor = c.gold,
                    ),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "نص المنشور المعدّل" },
                )
                if (p.media.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "المنشور فيه " + arNum(p.media.size) + " ميديا — بتفضل زي ما هي.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = arNum(PostMedia.MAX) + " كحد أقصى",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                val n = note
                if (n != null) {
                    Text(
                        text = n,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (savedOk) c.green else c.red,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .semantics { contentDescription = "حالة حفظ التعديل" },
                    )
                }
            }
        }
    }
}
