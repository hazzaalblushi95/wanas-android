package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.FeedPost
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** منشور واحد مفتوح من رابط (wanas://post/<id> أو https://wanas.app/p/<id>) — بند ٢٨٨. */
@Composable
fun SinglePostScreen(client: SupabaseClient, postId: String, onBack: () -> Unit) {
    val c = LocalWanasColors.current
    var post by remember { mutableStateOf<FeedPost?>(null) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(postId) {
        val found = withContext(Dispatchers.IO) { client.postById(postId) }
        post = found
        loaded = true
        android.util.Log.i("WanasDeepLink", "DEEPLINK_POST id=$postId shown=${found != null}")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .semantics { contentDescription = "شاشة رابط المنشور" },
    ) {
        Text(
            Lang.t("common.back"),
            style = MaterialTheme.typography.labelLarge,
            color = c.goldText,
            modifier = Modifier
                .clickable { onBack() }
                .padding(vertical = 6.dp)
                .semantics { contentDescription = "رجوع من رابط المنشور" },
        )
        Spacer(Modifier.height(6.dp))
        Text("منشور من رابط", style = MaterialTheme.typography.titleMedium, color = c.text)
        Spacer(Modifier.height(10.dp))
        val p = post
        when {
            !loaded -> Text("…", style = MaterialTheme.typography.bodySmall, color = c.muted)
            p == null -> Text(
                "المنشور مش موجود — يمكن اتشال أو الرابط غلط",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            else -> PostCard(post = p)
        }
        Spacer(Modifier.height(20.dp))
    }
}
