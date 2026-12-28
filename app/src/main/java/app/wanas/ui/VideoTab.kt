package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.FeedPost
import app.wanas.data.SupabaseClient
import app.wanas.sound.ReactionSounds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * تبويب الفيديو — سكرول رأسي، فيديو ورا فيديو زي التطبيق الحالي.
 * كل صفحة: الفيديو مالي الشاشة، وتحته اسم صاحبه ونصّه وزر التفاعل.
 */
@Composable
fun VideoTab(client: SupabaseClient) {
    val c = LocalWanasColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var videos by remember { mutableStateOf<List<FeedPost>?>(null) }
    var counts by remember { mutableStateOf<Map<String, Map<String, Int>>>(emptyMap()) }
    var mine by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val myId = remember { client.userId }
    // خيارات المشغّل — بتتطبّق على البلاير نفسه (مش إعداد محفوظ وخلاص)
    var muted by remember { mutableStateOf(false) }
    var speed by remember { mutableStateOf(1f) }
    var loop by remember { mutableStateOf(false) }
    var dataSaver by remember { mutableStateOf(false) }
    var sleepMin by remember { mutableStateOf(0) }
    var optionsOpen by remember { mutableStateOf(false) }
    var quality by remember { mutableStateOf(app.wanas.data.VideoQuality.choice(context)) }
    var hidden by remember { mutableStateOf<Set<String>>(emptySet()) }

    fun loadReactions(ids: List<String>) {
        scope.launch {
            val rows = withContext(Dispatchers.IO) { client.reactions(ids) }
            val agg = mutableMapOf<String, MutableMap<String, Int>>()
            val own = mutableMapOf<String, String>()
            rows.forEach { r ->
                agg.getOrPut(r.postId) { mutableMapOf() }.merge(r.reaction, 1, Int::plus)
                if (myId != null && r.userId == myId) own[r.postId] = r.reaction
            }
            counts = agg
            mine = own
        }
    }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) { client.videos() }
        videos = loaded
        loadReactions(loaded.map { it.id })
    }

    // «مش مهتم»: الفيديو بيتشال من القائمة في الجلسة دي
    val list = videos?.filter { it.id !in hidden }
    when {
        list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("بنجيب الفيديوهات…", style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
        list.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "مفيش فيديوهات لسه.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                textAlign = TextAlign.Center,
            )
        }
        else -> {
            val pager = rememberPagerState(pageCount = { list.size })
            VerticalPager(
                state = pager,
                modifier = Modifier.fillMaxSize().semantics { contentDescription = "تبويب الفيديو" },
            ) { page ->
                val post = list[page]
                var progress by remember(post.id) { mutableStateOf(0f) }
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    VideoPost(
                        url = post.mediaUrl,
                        modifier = Modifier.fillMaxSize(),
                        fillScreen = true,
                        autoPlay = pager.currentPage == page,
                        onProgress = { progress = it },
                        muted = muted,
                        speed = speed,
                        loop = loop,
                        dataSaver = dataSaver,
                    )
                    // شريط تقدم بيتحرك مع التشغيل — بيوري إن الفيديو شغال فعلًا
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .height(5.dp)
                            .background(Color.White.copy(alpha = 0.22f))
                            .semantics { contentDescription = "شريط تقدم الفيديو" },
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0f, 1f))
                                .height(5.dp)
                                .background(c.gold),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(post.authorName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Spacer(Modifier.width(8.dp))
                            post.authorUsername?.let { handle ->
                                LtrText(
                                    "@" + handle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.7f),
                                )
                            }
                        }
                        if (post.body.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(post.body, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        }
                        Spacer(Modifier.height(6.dp))
                        // عدّاد المشاهدات — زي RN (views_count)
                        Text(
                            arDigits(post.views.toString()) + " مشاهدة",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.75f),
                            modifier = Modifier
                                .semantics { contentDescription = "مشاهدات الفيديو" }
                                .testTag("video-views"),
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    val next = if (mine[post.id] == "أحببته") null else "أحببته"
                                    if (next != null) ReactionSounds.play(context, next)
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            client.setReaction(post.id, next, mine[post.id])
                                        }
                                        loadReactions(list.map { it.id })
                                    }
                                }
                                .semantics { contentDescription = "تفاعل الفيديو" }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(if (mine[post.id] == "أحببته") "\u2764\uFE0F" else "\uD83E\uDD0D", fontSize = 16.sp)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                (counts[post.id]?.get("أحببته") ?: 0).toString(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                fontSize = 12.sp,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        // «مش مهتم» — بيشيل الفيديو من التبويب زي RN
                        Box(
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { hidden = hidden + post.id }
                                .padding(horizontal = 12.dp)
                                .semantics { contentDescription = "مش مهتم" }
                                .testTag("video-not-interested"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("مش مهتم", style = MaterialTheme.typography.bodySmall, color = Color.White)
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { optionsOpen = true }
                                .padding(horizontal = 12.dp)
                                .semantics { contentDescription = "خيارات الفيديو" }
                                .testTag("video-options-button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("خيارات", style = MaterialTheme.typography.bodySmall, color = Color.White)
                        }
                        }
                    }
                }
            }
        }
    }

    // شيت خيارات المشغّل — كل تغيير هنا بيروح للبلاير في نفس الجلسة
    VideoOptionsSheet(
        visible = optionsOpen,
        muted = muted,
        speed = speed,
        loop = loop,
        dataSaver = dataSaver,
        sleepMin = sleepMin,
        quality = quality,
        onMuted = { muted = it },
        onSpeed = { speed = it },
        onLoop = { loop = it },
        onDataSaver = { dataSaver = it },
        onSleep = { sleepMin = it },
        onQuality = {
            quality = it
            app.wanas.data.VideoQuality.setChoice(context, it)
        },
        onDismiss = { optionsOpen = false },
    )
}
