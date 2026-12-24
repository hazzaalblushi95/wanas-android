package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.FeedPost
import app.wanas.data.Profile
import app.wanas.data.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** الملف الشخصي — بيانات الحساب الحقيقية + منشوراته. */
@Composable
fun ProfileTab(client: SupabaseClient, profile: Profile?, onOpenCutout: () -> Unit = {}) {
    val c = LocalWanasColors.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var posts by remember { mutableStateOf<List<FeedPost>?>(null) }

    LaunchedEffect(Unit) {
        posts = withContext(Dispatchers.IO) { client.myPosts() }
    }

    val name = profile?.displayName?.takeIf { it.isNotBlank() }
        ?: profile?.username.orEmpty().ifEmpty { "ونس" }
    val handle = profile?.username?.takeIf { it.isNotBlank() }

    Column(modifier = Modifier.fillMaxSize().semantics { contentDescription = "الملف الشخصي" }) {
        TabHeader("الملف الشخصي") {
            Text("إعدادات", style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\u2702  تفريغ صورة (إزالة الخلفية)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenCutout() }
                            .padding(14.dp)
                            .semantics { contentDescription = "تفريغ صورة" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    PinSettingsCard(pin = app.wanas.data.PinStore(context.applicationContext))
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    MessageSettingsCard(client)
                }
            }
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier.size(84.dp).clip(CircleShape).background(c.surface2),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            name.trim().firstOrNull()?.toString() ?: "و",
                            style = MaterialTheme.typography.displaySmall,
                            color = c.goldText,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(name, style = MaterialTheme.typography.titleLarge, color = c.text)
                    handle?.let {
                        Spacer(Modifier.height(2.dp))
                        LtrText("@" + it, style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.surface2)
                            .padding(horizontal = 22.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(26.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                (posts?.size ?: 0).toString(),
                                style = MaterialTheme.typography.titleMedium,
                                color = c.text,
                            )
                            Text(
                                "منشور",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.muted,
                                fontSize = 11.sp,
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        "منشوراتي",
                        style = MaterialTheme.typography.titleSmall,
                        color = c.text,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            val list = posts
            when {
                list == null -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("بنجيب منشوراتك…", style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                }
                list.isEmpty() -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("لسه مفيش منشورات.", style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                }
                else -> items(list, key = { it.id }) { post ->
                    PostCard(post = post, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
