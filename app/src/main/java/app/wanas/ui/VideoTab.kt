package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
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
    var openPostId by remember { mutableStateOf<String?>(null) }
    // بند ٣٠: اللقطة بملء الشاشة (مشغّل اللقطات) — فهرس الفيديو المفتوح
    var clipIndex by remember { mutableStateOf<Int?>(null) }
    var quality by remember { mutableStateOf(app.wanas.data.VideoQuality.choice(context)) }
    var hidden by remember { mutableStateOf<Set<String>>(emptySet()) }
    // ريميكس: الحالة اللي جاية من السيرفر لكل فيديو (زي remix_status في RN)
    var remixStates by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    // «التالي تلقائي» — زي autoNext في media-prefs عند RN (مقفول افتراضيًا)
    var autoNext by remember { mutableStateOf(false) }
    // تفضيلات محفوظة (rn/lib/media-prefs.ts) + «عرض نضيف» (حالة جلسة زي RN)
    var autoplay by remember { mutableStateOf(app.wanas.data.MediaPrefs.autoplay(context)) }
    var cellularAutoplay by remember { mutableStateOf(app.wanas.data.MediaPrefs.cellularAutoplay(context)) }
    var purity by remember { mutableStateOf(false) }
    // شيت الريميكس (بند ٩١): الفيديو اللي الشيت مفتوح عليه + حالته من السيرفر + الشكل
    var remixSheetPost by remember { mutableStateOf<String?>(null) }
    var remixSheetStatus by remember { mutableStateOf("none") }
    var remixShape by remember { mutableStateOf("stack") }
    val onCellular = remember { app.wanas.data.VideoQuality.isCellular(context) }
    // سحب للتحديث
    var refreshing by remember { mutableStateOf(false) }
    // تصنيف + بحث — نفس تبويب الفيديو في RN (VIDEO_CATEGORIES + SearchField)
    var category by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    // قصص تبويب الفيديو (RN: app/(tabs)/video.tsx — «قصتك» + القصص العامة)
    var stories by remember { mutableStateOf<List<app.wanas.data.PublicStoryItem>>(emptyList()) }
    LaunchedEffect(Unit) {
        stories = withContext(Dispatchers.IO) { runCatching { client.publicStories() }.getOrDefault(emptyList()) }
    }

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
        val t0 = app.wanas.data.Perf.mark()
        app.wanas.data.Perf.log("VIDEO", "effect_start")
        val loaded = withContext(Dispatchers.IO) { client.videos() }
        app.wanas.data.Perf.log("VIDEO", "videos_done", t0)
        videos = loaded
        loadReactions(loaded.map { it.id })
    }

    // تغيير التصنيف = استعلام جديد على السيرفر (زي RN)، مش فلترة في الذاكرة
    LaunchedEffect(category) {
        if (category == null) return@LaunchedEffect
        // مبنفضّيش القايمة القديمة: الهيدر بيفضل مكانه زي RN، والنتيجة الجديدة بتحل محلها
        val loaded = withContext(Dispatchers.IO) { client.videos(category = category) }
        videos = loaded
        loadReactions(loaded.map { it.id })
        android.util.Log.i("WanasVideoTab", "VIDEO_CATEGORY applied=" + category + " count=" + loaded.size)
    }

    // «مش مهتم» + نص البحث — الاتنين بيتطبّقوا على القايمة المعروضة
    val list = videos?.let { v -> app.wanas.data.VideoFilter.apply(v.filter { it.id !in hidden }, "all", query) }
    when {
        list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("بنجيب الفيديوهات…", style = MaterialTheme.typography.bodySmall, color = c.muted)
        }
        list.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "مفيش فيديوهات لسه، ارفع أول فيديو وخلّي الناس تتفرج.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                textAlign = TextAlign.Center,
            )
        }
        else -> {
            val pager = rememberPagerState(pageCount = { list.size })
            // سحب للتحديث على مستوى التبويب (زي RefreshControl في RN) — الحركة الحقيقية،
            // والزر اللي فوق بيفضل موجود كطريق تاني.
            VideoPullRefresh(
                refreshing = refreshing,
                onRefresh = {
                    refreshing = true
                    scope.launch {
                        val loaded = withContext(Dispatchers.IO) { client.videos(category = category) }
                        videos = loaded
                        loadReactions(loaded.map { it.id })
                        refreshing = false
                        android.util.Log.i("WanasVideoTab", "VIDEO_PULL_REFRESH ok=true count=" + loaded.size)
                    }
                },
            ) {
            Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .zIndex(2f)
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .padding(top = 6.dp, bottom = 6.dp),
            ) {
                // القصص: «قصتك» + القصص العامة — نفس ترتيب RN فوق البحث
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VideoStoryChip("قصتك", "قصة") { Nav.to("/public-story/new") }
                    stories.take(20).forEach { st ->
                        VideoStoryChip(st.caption?.takeIf { it.isNotBlank() } ?: "ونس", "قصة") { Nav.to("/public-stories") }
                    }
                }
                Spacer(Modifier.height(6.dp))
                // البحث
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .height(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            "دوّر في المقاطع",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                    androidx.compose.foundation.text.BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .semantics { contentDescription = "بحث الفيديو" }
                            .testTag("video-search"),
                    )
                }
                Spacer(Modifier.height(6.dp))
                // تصنيفات الفيديو — بند ٤٣: شريط أفقي مشترك (HStrip) بدل سكرول مكتوب هنا
                HStrip(gap = 8.dp) {
                    CategoryChip("الكل", category == null, "video-cat-all") { category = null }
                    app.wanas.data.VideoFilter.CATEGORIES.forEach { (key, label) ->
                        CategoryChip(label, category == key, "video-cat-" + key) { category = key }
                    }
                    // سحب للتحديث: زر واضح في نفس الشريط (الحركة نفسها على الـpager تحت)
                    CategoryChip("تحديث", refreshing, "video-refresh") {
                        refreshing = true
                        scope.launch {
                            val loaded = withContext(Dispatchers.IO) { client.videos(category = category) }
                            videos = loaded
                            loadReactions(loaded.map { it.id })
                            refreshing = false
                            android.util.Log.i("WanasVideoTab", "VIDEO_REFRESH ok=true count=" + loaded.size)
                        }
                    }
                }
            }
            // زرار «ارفع فيديو» — زي FAB في RN (بيروح /post/new)
            Box(
                modifier = Modifier
                    .zIndex(3f)
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = 96.dp)
                    .size(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(c.gold)
                    .clickable { Nav.to("/post/new") }
                    .semantics { contentDescription = "ارفع فيديو" },
                contentAlignment = Alignment.Center,
            ) { Text("\uD83C\uDFA5", fontSize = 20.sp) }
            VerticalPager(
                state = pager,
                modifier = Modifier.fillMaxSize().semantics { contentDescription = "تبويب الفيديو" },
            ) { page ->
                val post = list[page]
                var progress by remember(post.id) { mutableStateOf(0f) }
                var playerRef by remember(post.id) { mutableStateOf<androidx.media3.common.Player?>(null) }
                // preload: البلاير بتاع اللي بعده يتجهّز قبل ما توصل له الصفحة
                LaunchedEffect(page, list.size) {
                    val next = list.getOrNull(page + 1)
                    app.wanas.data.VideoPreload.prepare(context, next?.mediaUrl)
                }
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    VideoPost(
                        url = post.mediaUrl,
                        modifier = Modifier.fillMaxSize(),
                        fillScreen = true,
                        autoPlay = pager.currentPage == page &&
                            app.wanas.data.MediaPrefs.shouldAutoPlay(context, onCellular),
                        purity = purity,
                        onProgress = { progress = it },
                        muted = muted,
                        speed = speed,
                        loop = loop,
                        dataSaver = dataSaver,
                        onEnded = {
                            val next = app.wanas.data.VideoPlayerControl.nextPage(pager.currentPage, list.size, autoNext)
                            android.util.Log.i("WanasVideoTab", "VIDEO_AUTONEXT ok=" + (next != null) + " from=" + pager.currentPage + " to=" + (next ?: -1))
                            if (next != null) scope.launch { pager.animateScrollToPage(next) }
                        },
                        onPlayer = { playerRef = it },
                    )
                    // بند ٣٠: فتح اللقطة في مشغّل اللقطات (نفس مسار `open(p)` في RN)
                    Text(
                        "⛶",
                        color = Color.White,
                        fontSize = 20.sp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                            .testTag("video-open-clip")
                            .clickable { clipIndex = page }
                            .padding(6.dp)
                            .semantics { contentDescription = "فتح اللقطة" },
                    )
                    // شريط تقدم بيتحرك مع التشغيل — والضغط عليه بيسحب للفيديو نفسه
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .height(20.dp)
                            .testTag("video-progress")
                            .semantics { contentDescription = "شريط تقدم الفيديو" }
                            .pointerInput(playerRef) {
                                detectTapGestures { offset ->
                                    val p = playerRef ?: return@detectTapGestures
                                    val width = size.width.toFloat()
                                    if (width <= 0f) return@detectTapGestures
                                    val to = app.wanas.data.VideoPlayerControl.seekFromFraction(
                                        offset.x / width,
                                        p.duration,
                                    )
                                    p.seekTo(to)
                                    android.util.Log.i(
                                        "WanasVideoTab",
                                        "VIDEO_SEEK ok=true fraction=" + (offset.x / width) +
                                            " to=" + to + " duration=" + p.duration,
                                    )
                                }
                            },
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxWidth()
                                .height(5.dp)
                                .background(Color.White.copy(alpha = 0.22f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                                    .height(5.dp)
                                    .background(c.gold),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.45f))
                            .graphicsLayer { alpha = if (purity) 0f else 1f }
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
                                .clickable { openPostId = post.id; optionsOpen = true }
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
        }
    }

    // بند ٣٠: مشغّل اللقطات بملء الشاشة — التالي/السابق من نفس القائمة زي RN
    val clipAt = clipIndex
    val clipList = list ?: emptyList()
    if (clipAt != null && clipList.isNotEmpty() && clipAt in clipList.indices) {
        val clip = clipList[clipAt]
        val clipUrl = clip.mediaUrl
        if (clipUrl != null) ClipPlayerScreen(
            uri = clipUrl,
            title = clip.body,
            authorName = clip.authorName,
            onClose = { clipIndex = null },
            onNext = if (clipList.size > 1) {
                { clipIndex = (clipAt + 1) % clipList.size }
            } else null,
            onPrev = if (clipList.size > 1) {
                { clipIndex = (clipAt - 1 + clipList.size) % clipList.size }
            } else null,
        )
    }

    // البوست اللي الشيت اتفتح عليه
    val openPost = list?.firstOrNull { it.id == openPostId }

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
        autoNext = autoNext,
        autoplay = autoplay,
        cellularAutoplay = cellularAutoplay,
        purity = purity,
        onAutoNext = {
            autoNext = it
            android.util.Log.i("WanasVideoTab", "VIDEO_OPT_AUTONEXT on=" + it)
        },
        onAutoplay = {
            autoplay = it
            app.wanas.data.MediaPrefs.setAutoplay(context, it)
            android.util.Log.i("WanasVideoTab", "VIDEO_OPT_AUTOPLAY on=" + it)
        },
        onCellularAutoplay = {
            cellularAutoplay = it
            app.wanas.data.MediaPrefs.setCellularAutoplay(context, it)
            android.util.Log.i(
                "WanasVideoTab",
                "VIDEO_OPT_CELLULAR on=" + it + " autoPlayNow=" +
                    app.wanas.data.MediaPrefs.shouldAutoPlay(context, true),
            )
        },
        onPurity = {
            purity = it
            android.util.Log.i("WanasVideoTab", "VIDEO_PURITY on=" + it)
        },
        onShare = {
            val p = openPost
            if (p != null) {
                val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_TEXT, p.mediaUrl ?: "")
                }
                context.startActivity(android.content.Intent.createChooser(send, "شارك"))
                android.util.Log.i("WanasVideoTab", "VIDEO_SHARE ok=true post=" + p.id)
            }
        },
        onLanguage = {
            android.util.Log.i("WanasVideoTab", "VIDEO_OPT_LANG open=/settings-media")
            app.wanas.ui.Nav.to("/settings-media")
        },
        remixLabel = app.wanas.data.VideoActions.remixLabel(openPostId?.let { remixStates[it] }),
        onDownload = {
            val p = openPost ?: return@VideoOptionsSheet
            val id = app.wanas.data.MediaDownloader.enqueue(
                context = context,
                originalUrl = p.mediaUrl,
                renditions = p.renditionUrls,
                postId = p.id,
                mediaType = p.mediaType,
            )
            android.util.Log.i("WanasVideoTab", "VIDEO_DOWNLOAD ok=" + (id > 0) + " id=" + id + " original=true")
            // الشريط العائم بيمسك التنزيل ده ويعرض نسبته الحقيقية (زي RN)
            if (id > 0) {
                app.wanas.data.DownloadProgress.track(
                    context,
                    id,
                    app.wanas.data.VideoActions.fileName(p.id, p.mediaType),
                )
            }
        },
        onRemix = {
            val p = openPost ?: return@VideoOptionsSheet
            optionsOpen = false
            scope.launch {
                val st = withContext(Dispatchers.IO) { client.remixStatus(p.id) }
                remixStates = remixStates + (p.id to st)
                remixSheetStatus = st
                remixSheetPost = p.id
                android.util.Log.i("WanasVideoTab", "VIDEO_REMIX_OPEN status=" + st + " post=" + p.id)
            }
        },
        onDismiss = { optionsOpen = false },
    )

    // شيت الريميكس — ٤ خطوات زي RN (بند ٩١)
    val remixPost = list?.firstOrNull { it.id == remixSheetPost }
    RemixSheet(
        visible = remixSheetPost != null,
        title = remixPost?.body,
        authorName = remixPost?.authorName,
        status = remixSheetStatus,
        shape = remixShape,
        onShape = { remixShape = it },
        onCta = {
            val pid = remixSheetPost
            if (pid != null) {
                if (remixSheetStatus == "approved") {
                    if (remixShape == "embed") {
                        // «تضمين»: ربط بالأصل + كريدت — من غير تركيب
                        app.wanas.ui.ComposerRequest.openRemix(
                            pid,
                            remixPost?.authorUsername ?: remixPost?.authorName,
                        )
                        remixSheetPost = null
                        android.util.Log.i("WanasVideoTab", "REMIX_EMBED open=composer post=" + pid)
                    } else {
                        // «فوق وتحت»: محتاج تركيب على الجهاز — الجزء التاني من صف ٦٠٤
                        android.util.Log.i("WanasVideoTab", "REMIX_STACK pending=compose post=" + pid)
                    }
                } else {
                    scope.launch {
                        val st = withContext(Dispatchers.IO) { client.requestRemix(pid) }
                        remixSheetStatus = st
                        remixStates = remixStates + (pid to st)
                        android.util.Log.i("WanasVideoTab", "VIDEO_REMIX_REQUEST status=" + st)
                    }
                }
            }
        },
        onClose = { remixSheetPost = null },
    )
}

/** شريحة تصنيف في تبويب الفيديو — نفس VIDEO_CATEGORIES في RN. */
@Composable
private fun CategoryChip(label: String, on: Boolean, tag: String, onClick: () -> Unit) {
    val c = LocalWanasColors.current
    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(if (on) c.gold else Color.White.copy(alpha = 0.16f))
            .clickable { onClick() }
            .semantics { selected = on }
            .padding(horizontal = 13.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = if (on) c.background else Color.White,
        )
    }
}

/**
 * مضيف «السحب للتحديث» — نفس اللي التطبيق بيستخدمه حوالين الـpager.
 * الاختبار بيرسمه هو نفسه ويسحب بإصبعه، فاللي بيتقاس هو المسار الحقيقي مش وجود composable.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun VideoPullRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize().testTag("video-pull"),
        content = content,
    )
}

/** شريحة قصة في تبويب الفيديو — «قصتك» أو قصة عامة. */
@Composable
private fun VideoStoryChip(name: String, kind: String, onClick: () -> Unit) {
    val c = LocalWanasColors.current
    Column(
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .semantics { contentDescription = kind + " " + name }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(c.gold.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center,
        ) { Text("+", color = Color.White, fontSize = 20.sp) }
        Text(
            name,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}
