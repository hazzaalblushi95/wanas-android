package app.wanas.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.ui.icons.IonIcon
import app.wanas.R
import app.wanas.data.FeedPost
import app.wanas.data.WanasPrefs
import app.wanas.data.Profile
import app.wanas.data.SupabaseClient
import app.wanas.data.UploadQueue
import app.wanas.data.Reactor
import app.wanas.sound.ReactionSounds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class TabItem(
    val label: String,
    /** نفس أسماء app/(tabs)/_layout.tsx: name (مطفي) و activeName (مفعّل). */
    val icon: String,
    val activeIcon: String,
)

/** نفس ترتيب ووسوم الشريط السفلي في app/(tabs)/_layout.tsx — من اليمين للشمال. */
private val TABS: List<TabItem>
    get() = listOf(
        TabItem(Lang.t("tab.home"), "home-outline", "home"),
        TabItem(Lang.t("tab.video"), "play-circle-outline", "play-circle"),
        TabItem(Lang.t("tab.councils"), "mic-outline", "mic"),
        TabItem(Lang.t("tab.chat"), "chatbubbles-outline", "chatbubbles"),
        TabItem(Lang.t("tab.profile"), "person-outline", "person"),
    )

@Composable
fun HomeShell(client: SupabaseClient, onSignOut: () -> Unit) {
    val c = LocalWanasColors.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var selected by remember { mutableIntStateOf(0) }
    var profile by remember { mutableStateOf<Profile?>(null) }
    var loadingProfile by remember { mutableStateOf(true) }
    var showNotifs by remember { mutableStateOf(false) }
    var showAssistant by remember { mutableStateOf(false) }
    var showCutout by remember { mutableStateOf(false) }
    var showSquads by remember { mutableStateOf(false) }
    var showPages by remember { mutableStateOf(false) }
    var showCreator by remember { mutableStateOf(false) }
    var showSubscription by remember { mutableStateOf(false) }
    var showMedals by remember { mutableStateOf(false) }
    var showModeration by remember { mutableStateOf(false) }
    var showMutedWords by remember { mutableStateOf(false) }
    var mutedWords by remember { mutableStateOf(emptyList<String>()) }
    // الكلمات محلية على الجهاز — بنقراها وقت الفتح وكل مرة شاشتها تتقفل
    LaunchedEffect(showMutedWords) {
        if (!showMutedWords) mutedWords = app.wanas.data.MutedWords.load(context)
    }
    var showAdhkar by remember { mutableStateOf(false) }
    var showHadith by remember { mutableStateOf(false) }
    var showTasbih by remember { mutableStateOf(false) }
    var showPrayer by remember { mutableStateOf(false) }
    var showRamadan by remember { mutableStateOf(false) }
    var showStarred by remember { mutableStateOf(false) }
    var showVisitors by remember { mutableStateOf(false) }
    var showMemories by remember { mutableStateOf(false) }
    var showAsma by remember { mutableStateOf(false) }
    var showQuranDuas by remember { mutableStateOf(false) }
    var showCapsule by remember { mutableStateOf(false) }
    var showThanks by remember { mutableStateOf(false) }
    var showRemix by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var deepTarget by remember { mutableStateOf(app.wanas.data.DebugRoutes.target.also { app.wanas.data.DebugRoutes.target = null }) }
    androidx.compose.runtime.SideEffect { Nav.open = { deepTarget = it } }
    // RN: `/(tabs)/councils` … بتتنقل بالتاب مش براوت — بنفس ترتيب TABS
    androidx.compose.runtime.SideEffect { Nav.tab = { i -> if (i in TABS.indices) selected = i } }
    var pendingUploads by remember { mutableIntStateOf(0) }
    var unread by remember { mutableIntStateOf(0) }
    var unreadChats by remember { mutableIntStateOf(0) }
    var badgeCouncils by remember { mutableIntStateOf(0) }
    var badgeVideo by remember { mutableIntStateOf(0) }

    // الرسائل المجدولة بتتبعت والتطبيق شغال — من أي شاشة، مش من المحادثة بس
    LaunchedEffect(Unit) {
        val scheduled = app.wanas.data.ScheduledStore(context.applicationContext)
        while (true) {
            scheduled.due().forEach { item ->
                val ok = withContext(Dispatchers.IO) { client.sendMessage(item.peerId, item.body) }
                android.util.Log.i("WanasScheduled", "send id=${item.id} peer=${item.peerId} ok=$ok")
                if (ok) scheduled.remove(item.id)
            }
            kotlinx.coroutines.delay(20_000)
        }
    }

    // روابط عميقة: الرابط بيتخزّن في DeepLinks (من MainActivity) والواجهة بتاخده أول ما تبقى جاهزة
    LaunchedEffect(Unit) {
        while (true) {
            val t = app.wanas.data.DeepLinks.take()
            if (t != null) {
                android.util.Log.i("WanasDeepLink", "target=$t")
                if (t.startsWith("post:") || t.startsWith("profile:") || t.startsWith("userid:")) {
                    deepTarget = t
                } else {
                    android.util.Log.i("WanasDeepLink", "DEEPLINK_UNHANDLED target=$t")
                }
            }
            kotlinx.coroutines.delay(700)
        }
    }

    // طابور الرفع: أي بوست اتحفظ وقت ما النت كان واقف بيطلع لوحده أول ما يرجع
    LaunchedEffect(Unit) {
        val appCtx = context.applicationContext
        while (true) {
            pendingUploads = withContext(Dispatchers.IO) { UploadQueue.size(appCtx) }
            if (pendingUploads > 0) {
                // شبكة مش مضمونة دلوقتي: الـworker بيكمّل لما ترجع ولو التطبيق اتقفل
                withContext(Dispatchers.IO) { app.wanas.data.UploadScheduler.schedule(appCtx) }
            }
            if (pendingUploads > 0 && withContext(Dispatchers.IO) { UploadQueue.isOnline(appCtx) }) {
                val done = withContext(Dispatchers.IO) { UploadQueue.drain(appCtx, client) }
                if (done > 0) {
                    android.util.Log.i("WanasUpload", "UPLOAD_DRAINED count=$done")
                }
                pendingUploads = withContext(Dispatchers.IO) { UploadQueue.size(appCtx) }
            }
            kotlinx.coroutines.delay(4_000)
        }
    }

    LaunchedEffect(Unit) {
        profile = withContext(Dispatchers.IO) { client.profile() }
        loadingProfile = false
        unread = withContext(Dispatchers.IO) { client.unreadNotifications() }
        unreadChats = withContext(Dispatchers.IO) { client.conversations().count { it.unread > 0 } }
        android.util.Log.i("WanasNotifs", "unread=$unread unreadChats=$unreadChats")
    }

    // شارات التابات (بند ٢٥٨) — نفس `useTabBadges` في RN: كل ٣٠ ثانية، وأول فتح بيبدأ من «دلوقتي».
    LaunchedEffect(Unit) {
        while (true) {
            val uid = client.myUserId()
            if (uid != null) {
                val now = java.time.Instant.now().toString()
                val cSeen = app.wanas.data.TabBadges.seenAt(context, uid, "councils", now)
                val vSeen = app.wanas.data.TabBadges.seenAt(context, uid, "video", now)
                val peers = withContext(Dispatchers.IO) { client.conversations().count { it.unread > 0 } }
                val rooms = withContext(Dispatchers.IO) { client.newCouncilsSince(cSeen) }
                val vids = withContext(Dispatchers.IO) { client.newVideosSince(vSeen, now) }
                unreadChats = peers
                badgeCouncils = rooms
                badgeVideo = vids
                android.util.Log.i("WanasBadges", "messages=$peers councils=$rooms video=$vids")
            }
            kotlinx.coroutines.delay(30_000)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        // قاعدة موحّدة: «هتونسنا النهارده؟» بتاعة الرئيسية بس. كل تبويب ليه هيدر بتاعه.
        if (pendingUploads > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.goldSoft)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .semantics { contentDescription = "طابور الرفع $pendingUploads" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "في الطابور: $pendingUploads — هيترفع لما النت يرجع",
                    style = MaterialTheme.typography.labelMedium,
                    color = c.text,
                )
            }
        }
        if (selected == 0) WanasHeader(unread = unread, onBell = { showNotifs = true }, onAssistant = { showAssistant = true })
        val target = deepTarget
        // المصدر الموحّد للتنقل: أي راوت مسجّل في Routes بيتفتح من هنا.
        if (target != null && Routes.isRoute(target)) {
            Routes.resolve(target, client) { deepTarget = null }
            return@Column
        }
        if (target != null && target.startsWith("post:")) {
            SinglePostScreen(client = client, postId = target.removePrefix("post:"), onBack = { deepTarget = null })
            return@Column
        }
        if (target != null && target.startsWith("profile:")) {
            PublicProfileScreenV2(
                client = client,
                username = target.removePrefix("profile:"),
                userId = null,
                onBack = { deepTarget = null },
            )
            return@Column
        }
        if (target != null && target.startsWith("userid:")) {
            PublicProfileScreenV2(
                client = client,
                username = null,
                userId = target.removePrefix("userid:"),
                onBack = { deepTarget = null },
            )
            return@Column
        }
        if (showNotifs) {
            NotificationsScreen(client = client, onBack = { showNotifs = false })
            return@Column
        }
        if (showAssistant) {
            AssistantScreen(client = client, onBack = { showAssistant = false })
            return@Column
        }
        if (showCutout) {
            CutoutScreen(onBack = { showCutout = false }, handle = profile?.username)
            return@Column
        }
        if (showSquads) {
            SquadsScreen(client = client, onBack = { showSquads = false })
            return@Column
        }
        if (showCreator) {
            CreatorScreen(client = client, onBack = { showCreator = false })
        }
        if (showSubscription) {
            SubscriptionScreen(client = client, onBack = { showSubscription = false })
        }
        if (showMedals) {
            MedalsScreen(client = client, onBack = { showMedals = false })
        }
        if (showModeration) {
            ModerationScreen(client = client, onBack = { showModeration = false })
        }
        if (showMutedWords) {
            MutedWordsScreen(onBack = { showMutedWords = false })
        }
        if (showPages) {
            PagesScreen(client = client, onBack = { showPages = false })
            return@Column
        }
        if (showAdhkar) {
            AdhkarScreen(onBack = { showAdhkar = false })
            return@Column
        }
        if (showHadith) {
            HadithScreen(onBack = { showHadith = false })
            return@Column
        }
        if (showTasbih) {
            TasbihScreen(onBack = { showTasbih = false })
            return@Column
        }
        if (showPrayer) {
            PrayerScreen(onBack = { showPrayer = false })
            return@Column
        }
        if (showStarred) {
            StarredScreen(client = client, onBack = { showStarred = false })
            return@Column
        }
        if (showVisitors) {
            VisitorsScreen(client = client, onBack = { showVisitors = false })
            return@Column
        }
        if (showMemories) {
            MemoriesScreen(client = client, onBack = { showMemories = false })
            return@Column
        }
        if (showAsma) {
            AsmaScreen(onBack = { showAsma = false })
            return@Column
        }
        if (showQuranDuas) {
            QuranDuasScreen(onBack = { showQuranDuas = false })
            return@Column
        }
        if (showCapsule) {
            CapsuleScreen(client = client, onBack = { showCapsule = false })
            return@Column
        }
        if (showThanks) {
            ThankCardsScreen(client = client, onBack = { showThanks = false })
            return@Column
        }
        if (showRemix) {
            RemixScreen(client = client, onBack = { showRemix = false })
            return@Column
        }
        if (showSearch) {
            SearchScreen(client = client, onBack = { showSearch = false })
            return@Column
        }
        if (showSettings) {
            SettingsScreen(client = client, onBack = { showSettings = false })
            return@Column
        }
        if (showRamadan) {
            RamadanScreen(
                onBack = { showRamadan = false },
                onOpenAdhkar = { showRamadan = false; showAdhkar = true },
                onOpenHadith = { showRamadan = false; showHadith = true },
            )
            return@Column
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (selected == 0) {
                HomeTab(client = client, profile = profile, loading = loadingProfile, mutedWords = mutedWords)
            } else if (selected == 1) {
                VideoTab(client = client)
            } else if (selected == 2) {
                MajlisTab(client = client)
            } else if (selected == 3) {
                // بند ٦١: قفل الونسة — تاب المحادثات بيتقفل لو «قفل الونسة» مفعّل
                val lockCtx = androidx.compose.ui.platform.LocalContext.current
                val lockApp = lockCtx.applicationContext
                val lockActivity = app.wanas.data.Biometrics.activityOf(lockCtx)
                val lockPrefs = androidx.compose.runtime.remember(lockApp) { app.wanas.data.GlobalChatSettings(lockApp) }
                val pinStore = androidx.compose.runtime.remember(lockApp) { app.wanas.data.PinStore(lockApp) }
                MessageLockHost(
                    enabled = lockPrefs.appLock(),
                    pin = pinStore,
                    bioAvailable = { lockActivity != null && app.wanas.data.Biometrics.canUse(lockApp) },
                    onBioRequest = { cb ->
                        val act = lockActivity
                        if (act == null) cb(false, true) else app.wanas.data.Biometrics.prompt(act, cb)
                    },
                ) {
                    ChatsTab(client = client)
                }
            } else if (selected == 4) {
                ProfileTab(client = client, profile = profile, onOpenCutout = { showCutout = true }, onOpenSquads = { showSquads = true }, onOpenPages = { showPages = true }, onOpenAdhkar = { showAdhkar = true }, onOpenHadith = { showHadith = true }, onOpenTasbih = { showTasbih = true }, onOpenPrayer = { showPrayer = true }, onOpenRamadan = { showRamadan = true }, onOpenStarred = { showStarred = true }, onOpenVisitors = { showVisitors = true }, onOpenMemories = { showMemories = true }, onOpenAsma = { showAsma = true }, onOpenQuranDuas = { showQuranDuas = true }, onOpenCapsule = { showCapsule = true }, onOpenThanks = { showThanks = true }, onOpenRemix = { showRemix = true }, onOpenCreator = { showCreator = true }, onOpenSubscription = { showSubscription = true }, onOpenMedals = { showMedals = true }, onOpenModeration = { showModeration = true }, onOpenMutedWords = { showMutedWords = true }, onOpenSearch = { showSearch = true }, onOpenSettings = { showSettings = true })
            } else {
                PlaceholderTab(TABS[selected].label)
            }
        }
        // شريط التنزيل العائم فوق شريط التابات (زي RN: bottom 96)
        DownloadBar()
        WanasBottomBar(
            selected = selected,
            onSelect = { i ->
                app.wanas.data.Perf.log("TAB", "select_" + i)
                // نفس RN: فتح تاب فيديو/المجالس بيصفّر شارته
                if (i == 1 || i == 2) {
                    val tab = if (i == 1) "video" else "councils"
                    client.myUserId()?.let { uid ->
                        app.wanas.data.TabBadges.markSeen(context, uid, tab, java.time.Instant.now().toString())
                    }
                    if (i == 1) badgeVideo = 0 else badgeCouncils = 0
                }
                selected = i
            },
            badges = mapOf(1 to badgeVideo, 2 to badgeCouncils, 3 to unreadChats),
        )
    }
}

/** هيدر موحّد للتبويبات — عنوان التبويب + أدواته، مش هيدر الرئيسية. */
@Composable
fun TabHeader(title: String, actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {}) {
    val c = LocalWanasColors.current
    Column(modifier = Modifier.fillMaxWidth().background(c.background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = c.text)
            Spacer(Modifier.weight(1f))
            actions()
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.border))
    }
}

@Composable
private fun WanasHeader(unread: Int = 0, onBell: () -> Unit = {}, onAssistant: () -> Unit = {}, onQuietSettings: () -> Unit = {}) {
    val c = LocalWanasColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.wanas_icon),
            contentDescription = "WANAS",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            Lang.t("shell.greeting"),
            style = MaterialTheme.typography.labelLarge,
            color = c.muted,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
        Spacer(Modifier.weight(1f))
        HeaderIcon("sparkles-outline", onClick = onAssistant, label = Lang.t("shell.assistant"))
        // بند ٨٣: قمر الهدوء — ضغطة تقلّب الهدوء اليدوي، وضغطة طويلة تفتح الإعدادات.
        val quietCtx = androidx.compose.ui.platform.LocalContext.current
        var quietManual by remember { mutableStateOf(WanasPrefs.isManualQuiet(quietCtx)) }
        var quietHour by remember { mutableStateOf(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) }
        var quietHours by remember { mutableStateOf(WanasPrefs.quietHours(quietCtx)) }
        LaunchedEffect(Unit) {
            while (true) {
                kotlinx.coroutines.delay(60_000)
                quietHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                quietHours = WanasPrefs.quietHours(quietCtx)
            }
        }
        val quietReason = app.wanas.data.QuietMoon.reasonNow(quietManual, quietHours, quietHour, false)
        QuietMoonButton(
            on = quietReason != null,
            description = app.wanas.data.QuietMoon.description(quietReason),
            onToggle = {
                quietManual = !quietManual
                WanasPrefs.setManualQuiet(quietCtx, quietManual)
            },
            onLongPress = { onQuietSettings() },
        )
        Box {
            HeaderIcon("notifications-outline", onClick = onBell, label = Lang.t("shell.notifications"))
            if (unread > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(c.red),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (unread > 9) "9+" else unread.toString(),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.text,
                        fontSize = 8.sp,
                    )
                }
            }
        }
        HeaderIcon("search-outline")
        HeaderIcon("menu-outline")
    }
    Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.border))
}

@Composable
private fun HeaderIcon(name: String, onClick: () -> Unit = {}, label: String? = null) {
    val c = LocalWanasColors.current
    Box(
        // بند ٧: مساحة اللمس ٤٤dp — الشكل الداخلي (٢٤dp) زي ما هو
        modifier = Modifier
            .sizeIn(minWidth = 44.dp, minHeight = 44.dp)
            .then(if (label != null) Modifier.clickable { onClick() }.semantics { contentDescription = label } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        IonIcon(name = name, tint = c.text, size = 24.dp)
    }
}

/** الفلترة نفسها — دالة نقية عشان تتختبر لوحدها (بند ٢٨٧). */
internal fun visiblePosts(posts: List<app.wanas.data.FeedPost>, muted: List<String>): List<app.wanas.data.FeedPost> =
    app.wanas.data.MutedWords.filter(posts, muted) { it.body }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTab(
    client: SupabaseClient,
    profile: Profile?,
    loading: Boolean,
    mutedWords: List<String> = emptyList(),
) {
    val c = LocalWanasColors.current
    var posts by remember { mutableStateOf<List<FeedPost>?>(app.wanas.data.TabCache.feed) }
    var reactions by remember { mutableStateOf<Map<String, Map<String, Int>>>(emptyMap()) }
    var reactorSheetFor by remember { mutableStateOf<String?>(null) }
    var composerOpen by remember { mutableStateOf(false) }
    var shareTarget by remember { mutableStateOf<app.wanas.data.FeedPost?>(null) }
    var reactorList by remember { mutableStateOf<List<Reactor>>(emptyList()) }
    var reactorLoading by remember { mutableStateOf(false) }
    var followingReactors by remember { mutableStateOf<Set<String>>(emptySet()) }
    var reactorTab by remember { mutableStateOf<String?>(null) }
    var mine by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val myId = remember { client.userId }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun reloadReactions(ids: List<String>) {
        scope.launch {
            val rows = withContext(Dispatchers.IO) { client.reactions(ids) }
            val counts = mutableMapOf<String, MutableMap<String, Int>>()
            val own = mutableMapOf<String, String>()
            rows.forEach { r ->
                counts.getOrPut(r.postId) { mutableMapOf() }.merge(r.reaction, 1, Int::plus)
                if (myId != null && r.userId == myId) own[r.postId] = r.reaction
            }
            reactions = counts
            mine = own
            // دليل قابل للقراءة من اللوج: الموجز طلب تفاعلات N بوست، ورجّع M صف على K بوست.
            // من غير السطر ده أي فحص للشرائح بيبقى تخمين.
            android.util.Log.i(
                "WanasReactors",
                "HOME_REACTIONS posts=" + ids.size + " rows=" + rows.size + " with_counts=" + counts.size,
            )
        }
    }

    LaunchedEffect(Unit) {
        // كاش التاب (بند السرعة): الكاش بيترسم فورًا، والجديد بيوصل في الخلفية ويستبدله
        if (posts == null) app.wanas.data.Perf.log("HOME", "cache_miss")
        else app.wanas.data.Perf.log("HOME", "cache_hit posts=" + posts!!.size)
        val t0 = app.wanas.data.Perf.mark()
        val loaded = withContext(Dispatchers.IO) { client.feed() }
        app.wanas.data.Perf.log("HOME", "feed_done", t0)
        posts = loaded
        app.wanas.data.TabCache.setFeed(loaded)
        reloadReactions(loaded.map { it.id })
    }

    fun toggleReaction(postId: String, next: String?) {
        val previous = mine[postId]
        mine = mine.toMutableMap().apply { if (next == null) remove(postId) else put(postId, next) }
        if (next != null) ReactionSounds.play(context, next)
        scope.launch {
            val ok = withContext(Dispatchers.IO) { client.setReaction(postId, next, previous) }
            if (!ok) {
                mine = mine.toMutableMap().apply { if (previous == null) remove(postId) else put(postId, previous) }
            }
            reloadReactions(posts?.map { it.id } ?: emptyList())
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp, end = 16.dp, top = 16.dp,
            // مساحة تحت القايمة = ارتفاع زر النشر (٥٦) + هامشه (١٨) + مسافة أمان (١٦)
            bottom = 172.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(c.surface)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(c.goldSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = (profile?.displayName ?: profile?.username ?: "و").trim().take(1),
                        style = MaterialTheme.typography.titleLarge,
                        color = c.goldText,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (loading) Lang.t("home.accountLoading") else "أهلًا " + (profile?.displayName ?: profile?.username ?: "بيك"),
                        style = MaterialTheme.typography.titleLarge,
                        color = c.text,
                    )
                    Text(
                        text = if (profile != null) Lang.t("home.accountConnected") else Lang.t("home.accountMissing"),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                }
            }
        }
        // بند ٦٤: شريط إشعار الإشراف — بيظهر بس لو فيه حظر أو محتوى اتخبّى
        item {
            val modStatus = remember { androidx.compose.runtime.mutableStateOf<app.wanas.data.ModStatus?>(null) }
            var modOpen by remember { mutableStateOf(false) }
            var modBusy by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                modStatus.value = withContext(Dispatchers.IO) { client.modMyStatus() }
            }
            Column {
                app.wanas.ui.ModNoticeBanner(st = modStatus.value, onOpen = { modOpen = !modOpen })
                if (modOpen) {
                    app.wanas.ui.ModNoticePanel(
                        st = modStatus.value,
                        busy = modBusy,
                        onAppeal = { caseId, text ->
                            modBusy = true
                            scope.launch {
                                val (ok, msg) = withContext(Dispatchers.IO) { client.modAppeal(caseId, text) }
                                modBusy = false
                                android.util.Log.i(
                                    "WanasModNotice",
                                    "MODNOTICE_APPEAL ok=" + ok + " msg=" + (msg ?: ""),
                                )
                                if (ok) modStatus.value = withContext(Dispatchers.IO) { client.modMyStatus() }
                            }
                        },
                    )
                }
            }
        }
        item { Text(Lang.t("home.feed"), style = MaterialTheme.typography.titleLarge, color = c.text) }
        when {
            // بند ١٠١: هياكل تحميل زي `FeedSkeleton` في RN بدل سطر «بيحمّل»
            posts == null -> item { FeedSkeleton() }
            posts!!.isEmpty() -> item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(c.surface)
                        .padding(16.dp),
                ) {
                    Text(Lang.t("home.empty"), style = MaterialTheme.typography.labelLarge, color = c.text)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        Lang.t("home.emptyHint"),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.muted,
                    )
                }
            }
            else -> items(
                // بند ٢٨٧: كلمات مكتومة محلية — بوستات فيها الكلمة بتتخفي عند المستخدم ده بس
                visiblePosts(posts!!, mutedWords),
                key = { it.id },
            ) { post ->
                PostCard(
                    post = post,
                    // بند ٧٤: قائمة ⋯ محتاجة العميل (حذف/إبلاغ/إلغاء متابعة)، وبعد الحذف نعيد تحميل الفيد
                    client = client,
                    onDeleted = { scope.launch { posts = withContext(Dispatchers.IO) { client.feed() } } },
                    counts = reactions[post.id] ?: emptyMap(),
                    mine = mine[post.id],
                    onToggleReaction = { next -> toggleReaction(post.id, next) },
                    onShare = {
                        shareTarget = post
                        composerOpen = true
                    },
                    onSendGift = { amount ->
                        scope.launch {
                            val err = withContext(Dispatchers.IO) {
                                client.sendGift(post.authorId, post.id, amount, "هدية ونس على منشور")
                            }
                            android.util.Log.i("WanasCreator", "GIFT_RESULT amount=$amount err=" + (err ?: "ok"))
                        }
                    },
                    onShowReactors = {
                        reactorSheetFor = post.id
                        reactorList = emptyList()
                        followingReactors = emptySet()
                        reactorLoading = true
                        scope.launch {
                            val rows = withContext(Dispatchers.IO) { client.reactors(listOf(post.id)) }
                            val follow = withContext(Dispatchers.IO) {
                                client.followingAmong(rows.map { it.userId })
                            }
                            reactorList = rows
                            followingReactors = follow
                            reactorLoading = false
                            android.util.Log.i(
                                "WanasReactors",
                                "SHEET_LOADED post=${post.id} rows=${rows.size} following=${follow.size}",
                            )
                        }
                    },
                )
            }
        }
    }

    // زر النشر — فوق التاب بار على جنب
    Box(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 18.dp, bottom = 18.dp)
            .size(56.dp)
            .clip(CircleShape)
            .background(c.gold)
            .clickable { composerOpen = true }
            .semantics { contentDescription = "اكتب بوست" },
        contentAlignment = Alignment.Center,
    ) {
        Text("+", style = MaterialTheme.typography.headlineSmall, color = c.background)
    }
    }

    // ريميكس: أي شاشة بتطلب فتح الكومبوزر بمرجع الأصل
    val remixReq = ComposerRequest.remixPost
    androidx.compose.runtime.LaunchedEffect(remixReq) {
        if (remixReq != null) composerOpen = true
    }

    if (composerOpen) {
        ComposerSheet(
            client = client,
            sharedPost = shareTarget,
            remixOf = remixReq?.first,
            remixHandle = remixReq?.second,
            onClose = { composerOpen = false; ComposerRequest.clear() },
            onPosted = {
                composerOpen = false
                shareTarget = null
                scope.launch {
                    val loaded = withContext(Dispatchers.IO) { client.feed() }
                    posts = loaded
                    reloadReactions(loaded.map { it.id })
                }
            },
        )
    }

    // شيت «مين تفاعل» — تبويبات بعدّادات، فعل التفاعل، متابعة، وفتح البروفايل
    ReactorsSheetHost(
        visible = reactorSheetFor != null,
        reactors = reactorList,
        meId = client.myUserId(),
        following = followingReactors,
        initialTab = reactorTab,
        loading = reactorLoading,
        onDismiss = { reactorSheetFor = null },
        onToggleFollow = { id ->
                    val wasFollowing = followingReactors.contains(id)
                    // تفاؤلي: الشكل يتغيّر فورًا، وبيرجع لو الشبكة قالت لأ
                    followingReactors = if (wasFollowing) followingReactors - id else followingReactors + id
                    scope.launch {
                        val res = withContext(Dispatchers.IO) { client.toggleFollowUser(id, !wasFollowing) }
                        android.util.Log.i("WanasReactors", "FOLLOW_CLICK id=$id was=$wasFollowing result=$res")
                        // "requested" يعني حساب مقفول: الطلب معلّق مش متابعة — منعرضهاش متابعة
                        if (res == "error" || res == "requested") {
                            followingReactors = if (wasFollowing) followingReactors + id else followingReactors - id
                        }
                    }
                },
        onOpenProfile = { id ->
            reactorSheetFor = null
            Nav.to("/user/$id")
        },
    )
}

@Composable
private fun PlaceholderTab(title: String) {
    val c = LocalWanasColors.current
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = c.text)
            Spacer(Modifier.height(6.dp))
            Text(
                Lang.t("common.placeholder"),
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun WanasBottomBar(selected: Int, onSelect: (Int) -> Unit, badges: Map<Int, Int> = emptyMap()) {
    val c = LocalWanasColors.current
    Column(modifier = Modifier.fillMaxWidth().background(c.background)) {
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.border))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(68.dp)
                .padding(top = 8.dp, start = 3.dp, end = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TABS.forEachIndexed { index, item ->
                BottomTab(
                    item = item,
                    selected = selected == index,
                    modifier = Modifier.weight(1f).testTag("tab-" + index),
                    badge = badges[index] ?: 0,
                    onClick = { onSelect(index) },
                )
            }
        }
    }
}

@Composable
private fun BottomTab(item: TabItem, selected: Boolean, modifier: Modifier, badge: Int = 0, onClick: () -> Unit) {
    val c = LocalWanasColors.current
    val context = androidx.compose.ui.platform.LocalContext.current
    // تبديل التبويب بيتحرك في ٢٠٠ms بدل ما يقلب فجأة
    val tabBg by androidx.compose.animation.animateColorAsState(
        targetValue = if (selected) c.goldSoft else c.background,
        animationSpec = wanasTween(WanasMotion.Base),
        label = "tabBg",
    )
    val tabTint by androidx.compose.animation.animateColorAsState(
        targetValue = if (selected) c.gold else c.muted,
        animationSpec = wanasTween(WanasMotion.Base),
        label = "tabTint",
    )
    // بند ٤٤ (haptic-tab): نفس RN — صوت «nav» واهتزاز خفيف عند لمس التاب، وصوت «tab» عند الفتح
    val pressSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    LaunchedEffect(pressSource) {
        pressSource.interactions.collect { i ->
            if (i is androidx.compose.foundation.interaction.PressInteraction.Press) {
                app.wanas.sound.UiSounds.play(context, app.wanas.sound.UiSounds.Name.Nav)
                app.wanas.data.Haptics.impact(context)
            }
        }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(tabBg)
            .clickable(interactionSource = pressSource, indication = null) {
                app.wanas.sound.UiSounds.play(context, app.wanas.sound.UiSounds.Name.Tab)
                onClick()
            }
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box {
                IonIcon(
                    name = if (selected) item.activeIcon else item.icon,
                    tint = tabTint,
                    size = 26.dp,
                    contentDescription = item.label,
                )
                if (badge > 0) {
                    TabBadgeDot(
                        count = badge,
                        modifier = Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-4).dp),
                    )
                }
            }
            Text(
                text = item.label,
                color = if (selected) c.goldText else c.muted,
                fontSize = 9.5.sp,
                fontFamily = Cairo,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * شكل شارة التاب — نفس ستايل `badge` في `app/(tabs)/_layout.tsx`:
 * بنفسجي #9B6DE8، ١٨dp، إطار ٢dp أبيض في الفاتح وأسود في الغامق، و«9+» بعد ٩.
 */
object TabBadgeStyle {
    val Purple = Color(0xFF9B6DE8)
    val SizeDp = 18
    val RadiusDp = 9
    val BorderDp = 2

    fun label(n: Int): String = if (n > 9) "9+" else n.toString()

    fun borderColor(c: WanasColors): Color =
        if (c.background.luminance() < 0.5f) Color(0xFF000000) else Color(0xFFFFFFFF)
}

@Composable
fun TabBadgeDot(count: Int, modifier: Modifier = Modifier) {
    val c = LocalWanasColors.current
    val shape = RoundedCornerShape(TabBadgeStyle.RadiusDp.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = TabBadgeStyle.SizeDp.dp)
            .height(TabBadgeStyle.SizeDp.dp)
            .clip(shape)
            .background(TabBadgeStyle.Purple)
            .border(TabBadgeStyle.BorderDp.dp, TabBadgeStyle.borderColor(c), shape)
            .padding(horizontal = 3.dp)
            .semantics(mergeDescendants = true) { contentDescription = "شارة $count" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = TabBadgeStyle.label(count),
            color = Color.White,
            fontSize = 10.sp,
            fontFamily = Cairo,
            fontWeight = FontWeight.Bold,
        )
    }
}
