package app.wanas.ui

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import app.wanas.data.FeedPost
import app.wanas.data.Profile
import app.wanas.data.SupabaseClient
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext

/** الملف الشخصي — الغلاف والصورة والبيانات الحقيقية من profiles + منشوراتك. */
@Composable
fun ProfileTab(client: SupabaseClient, profile: Profile?, onOpenCutout: () -> Unit = {}, onOpenSquads: () -> Unit = {}, onOpenPages: () -> Unit = {}, onOpenAdhkar: () -> Unit = {}, onOpenHadith: () -> Unit = {}, onOpenTasbih: () -> Unit = {}, onOpenPrayer: () -> Unit = {}, onOpenRamadan: () -> Unit = {}, onOpenStarred: () -> Unit = {}, onOpenVisitors: () -> Unit = {}, onOpenMemories: () -> Unit = {}, onOpenAsma: () -> Unit = {}, onOpenQuranDuas: () -> Unit = {}, onOpenCapsule: () -> Unit = {}, onOpenThanks: () -> Unit = {}, onOpenRemix: () -> Unit = {}, onOpenCreator: () -> Unit = {}, onOpenSubscription: () -> Unit = {}, onOpenMedals: () -> Unit = {}, onOpenModeration: () -> Unit = {}, onOpenMutedWords: () -> Unit = {}, onOpenSearch: () -> Unit = {}, onOpenSettings: () -> Unit = {}) {
    val c = LocalWanasColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var me by remember { mutableStateOf(profile ?: app.wanas.data.TabCache.profile) }
    var posts by remember { mutableStateOf<List<FeedPost>?>(app.wanas.data.TabCache.profilePosts) }
    var stats by remember { mutableStateOf<Triple<Int, Int, Int>?>(app.wanas.data.TabCache.profileStats) }
    var avatarUrl by remember { mutableStateOf<String?>(null) }
    var coverUrl by remember { mutableStateOf<String?>(null) }
    var uploading by remember { mutableStateOf<String?>(null) }
    var editOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("all") }
    var peopleKind by remember { mutableStateOf<String?>(null) }
    var badgesOpen by remember { mutableStateOf(false) }
    // بند ٤٧: أبرز الونسات (دواير على الركن)
    var highlights by remember { mutableStateOf<List<app.wanas.data.HighlightRow>>(emptyList()) }

    /**
     * صور الركن: الغلاف والأفاتار في **نداء توقيع واحد** ومن الكاش بعد أول مرة
     * (كانوا نداءين ورا بعض = ٢١٤٤ مللي مقاسين، والكاش بيخلّي الرجوع ٠).
     */
    suspend fun signImages() {
        val paths = listOfNotNull(me?.avatarUrl, me?.coverUrl)
        val signed = withContext(Dispatchers.IO) { client.signCached(paths) }
        avatarUrl = me?.avatarUrl?.let { signed[it] }
        coverUrl = me?.coverUrl?.let { signed[it] }
    }

    LaunchedEffect(me?.id) {
        val id = me?.id ?: return@LaunchedEffect
        highlights = withContext(Dispatchers.IO) { client.highlights(id, app.wanas.ui.HIGHLIGHT_LIMIT) }
        android.util.Log.i("WanasHighlights", "HIGHLIGHTS_STRIP n=" + highlights.size + " mine=true")
    }

    suspend fun reload() {
        val fresh = withContext(Dispatchers.IO) { client.profile() }
        if (fresh != null) me = fresh
        signImages()
        android.util.Log.i(
            "WanasProfile",
            "me name=${me?.displayName} bio=${me?.bio?.length ?: 0} link=${me?.linkUrl} cover=${me?.coverUrl != null} avatar=${me?.avatarUrl != null}",
        )
    }

    LaunchedEffect(Unit) {
        // بند السرعة (قرار main ١/١): النداءات بالتوازي بدل التتالي، وأول صفحة ١٢ منشور
        // عشان أول رسم يبقى سريع، والباقي (لحد ٥٠) بيوصل بعده ويستبدل القايمة.
        val t0 = app.wanas.data.Perf.mark()
        app.wanas.data.Perf.log(
            "PROFILE",
            if (posts == null) "cache_miss" else "cache_hit posts=" + posts!!.size,
        )
        val first = withContext(Dispatchers.IO) {
            val a = async { client.myPosts(limit = 12) }
            val b = async { client.profileStats() }
            val c = async { client.profile() }
            Triple(a.await(), b.await(), c.await())
        }
        app.wanas.data.Perf.log("PROFILE", "parallel_done", t0)
        if (first.first.isNotEmpty()) {
            posts = first.first
            app.wanas.data.TabCache.setProfilePosts(first.first)
        }
        first.second?.let {
            stats = it
            app.wanas.data.TabCache.setProfileStats(it)
        }
        first.third?.let {
            me = it
            app.wanas.data.TabCache.setProfile(it)
        }
        signImages()
        app.wanas.data.Perf.log("PROFILE", "signed_done", t0)
        // الباقي في الخلفية — مش بيأخّر أول رسم
        val all = withContext(Dispatchers.IO) { client.myPosts(limit = 50) }
        if (all.isNotEmpty()) {
            posts = all
            app.wanas.data.TabCache.setProfilePosts(all)
        }
        app.wanas.data.Perf.log("PROFILE", "rest_done", t0)
    }

    // بند ٨١: بعد القص بتظهر نافذة «صورتك الشخصية الجديدة» (منشور اختياري) وبعدها الرفع + set_profile_image
    var pendingPhoto by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var asPost by remember { mutableStateOf(true) }
    var hideOnProfile by remember { mutableStateOf(false) }
    var photoCaption by remember { mutableStateOf("") }
    var savingPhoto by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }

    fun extFor(mime: String): String = when {
        mime.contains("png") -> "png"
        mime.contains("webp") -> "webp"
        else -> "jpg"
    }

    fun uploadPhoto(kind: String, croppedUri: String, originalUri: String, asPost: Boolean, caption: String, hide: Boolean) {
        scope.launch {
            uploading = kind
            savingPhoto = true
            photoError = null
            val cropped = android.net.Uri.parse(croppedUri)
            val path = withContext(Dispatchers.IO) {
                val bytes = context.contentResolver.openInputStream(cropped)?.use { it.readBytes() }
                if (bytes == null) {
                    null
                } else {
                    val mime = context.contentResolver.getType(cropped) ?: "image/jpeg"
                    client.uploadProfileImage(bytes, extFor(mime), mime)
                }
            }
            var media: String? = null
            if (path != null && asPost && originalUri != croppedUri) {
                media = withContext(Dispatchers.IO) {
                    val original = android.net.Uri.parse(originalUri)
                    val bytes = context.contentResolver.openInputStream(original)?.use { it.readBytes() }
                    if (bytes == null) {
                        null
                    } else {
                        val mime = context.contentResolver.getType(original) ?: "image/jpeg"
                        client.uploadProfileImage(bytes, extFor(mime), mime)
                    }
                }
            }
            val ok = if (path == null) {
                false
            } else {
                withContext(Dispatchers.IO) {
                    // النداء الواحد بتاع RN: الصورة + المنشور مع بعض
                    client.setProfileImage(kind, path, media, caption, asPost, hide) ||
                        (!asPost && client.updateProfile(mapOf((if (kind == "cover") "cover_url" else "avatar_url") to path)))
                }
            }
            android.util.Log.i("WanasProfile", "photo_actions kind=$kind as_post=$asPost media=${media != null} ok=$ok")
            if (ok) {
                pendingPhoto = null
                photoCaption = ""
                reload()
            } else {
                photoError = app.wanas.data.ProfilePhotoActions.errorTitle()
            }
            savingPhoto = false
            uploading = null
        }
    }

    // بند ٤٨: الصورة بتتقص الأول (محرّر القص) وبعدها بتترفع
    var cropping by remember { mutableStateOf<Pair<String, app.wanas.data.PickedMedia>?>(null) }
    val pickCover = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            cropping = "cover" to app.wanas.data.PickedMedia(
                uri = uri.toString(),
                name = "cover",
                mime = context.contentResolver.getType(uri) ?: "image/jpeg",
            )
        }
    }
    val pickAvatar = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            cropping = "avatar" to app.wanas.data.PickedMedia(
                uri = uri.toString(),
                name = "avatar",
                mime = context.contentResolver.getType(uri) ?: "image/jpeg",
            )
        }
    }

    val name = me?.displayName?.takeIf { it.isNotBlank() }
        ?: me?.username.orEmpty().ifEmpty { "ونس" }
    val handle = me?.username?.takeIf { it.isNotBlank() }

    if (badgesOpen) {
        BadgesScreen(current = me?.tone, onBack = { badgesOpen = false })
        return
    }

    peopleKind?.let { kind ->
        PeopleListScreen(client = client, kind = kind, onBack = { peopleKind = null })
        return
    }

    Column(modifier = Modifier.fillMaxSize().semantics { contentDescription = "الملف الشخصي" }) {
        TabHeader(Lang.t("tab.profile")) {
            Text(
                Lang.t("common.edit"),
                style = MaterialTheme.typography.bodySmall,
                color = c.goldText,
                modifier = Modifier
                    .clickable { editOpen = true }
                    .semantics { contentDescription = "افتح تعديل الركن" },
            )
        }
        val crop = cropping
        if (crop != null) {
            ImageCropper(
                source = crop.second,
                shape = if (crop.first == "cover") "cover" else "circle",
                onCancel = { cropping = null },
                onDone = { picked ->
                    cropping = null
                    android.util.Log.i("WanasCrop", "CROP_DONE kind=" + crop.first + " uri=" + picked.uri.takeLast(24))
                    asPost = true
                    hideOnProfile = false
                    photoCaption = ""
                    photoError = null
                    pendingPhoto = Triple(crop.first, picked.uri, crop.second.uri)
                },
            )
        }
        val pend = pendingPhoto
        if (pend != null) {
            ProfilePhotoDialog(
                kind = pend.first,
                saving = savingPhoto,
                asPost = asPost,
                hideOnProfile = hideOnProfile,
                caption = photoCaption,
                error = photoError,
                onAsPost = { asPost = it },
                onHide = { hideOnProfile = it },
                onCaption = { photoCaption = app.wanas.data.ProfilePhotoActions.clampCaption(it) },
                onConfirm = { uploadPhoto(pend.first, pend.second, pend.third, asPost, photoCaption, hideOnProfile) },
                onCancel = {
                    if (!savingPhoto) {
                        pendingPhoto = null
                        photoError = null
                    }
                },
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
        ) {
            // الغلاف
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clickable { pickCover.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                        .semantics { contentDescription = "غيّر الغلاف" },
                ) {
                    if (coverUrl != null) {
                        AsyncImage(
                            model = coverUrl,
                            contentDescription = "غلاف الركن",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.linearGradient(listOf(c.surface2, c.surface)),
                            ),
                        )
                    }
                    Text(
                        if (uploading == "cover") Lang.t("profile.uploadingCover") else Lang.t("profile.changeCover"),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.text,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                            .background(c.surface.copy(alpha = 0.85f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
            // الصورة والاسم
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .background(c.surface2)
                            .clickable { pickAvatar.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                            .semantics { contentDescription = "غيّر صورة الملف الشخصي" },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (avatarUrl != null) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = "صورة الركن",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(
                                name.trim().firstOrNull()?.toString() ?: "و",
                                style = MaterialTheme.typography.displaySmall,
                                color = c.goldText,
                            )
                        }
                    }
                    if (uploading == "avatar") {
                        Text(Lang.t("profile.uploadingPhoto"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(name, style = MaterialTheme.typography.titleLarge, color = c.text)
                        if (me?.verified == true) {
                            Spacer(Modifier.width(6.dp))
                            VerifiedBadge(tone = me?.tone, size = 18.dp, modifier = Modifier.semantics { contentDescription = "موثّق" })
                        }
                    }
                    handle?.let {
                        Spacer(Modifier.height(2.dp))
                        LtrText("@" + it, style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                    me?.bio?.takeIf { it.isNotBlank() }?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.text,
                            textAlign = TextAlign.Center,
                        )
                    }
                    me?.linkUrl?.takeIf { it.isNotBlank() }?.let {
                        Spacer(Modifier.height(4.dp))
                        LtrText("🔗 " + it, style = MaterialTheme.typography.bodySmall, color = c.goldText)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.surface2)
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                    ) {
                        StatCell(Lang.t("profile.posts"), stats?.first ?: posts?.size ?: 0, c, Modifier)
                        StatCell(Lang.t("profile.followers"), stats?.second ?: 0, c, Modifier.clickable { peopleKind = "followers" }.semantics { contentDescription = "افتح المتابعين" })
                        StatCell(Lang.t("profile.following"), stats?.third ?: 0, c, Modifier.clickable { peopleKind = "following" }.semantics { contentDescription = "افتح اللي بتتابعهم" })
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        Lang.t("profile.editCorner"),
                        style = MaterialTheme.typography.titleSmall,
                        color = c.background,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.gold, RoundedCornerShape(999.dp))
                            .clickable { editOpen = true }
                            .padding(vertical = 13.dp)
                            .semantics { contentDescription = "عدّل ركنك" },
                    )
                    Spacer(Modifier.height(18.dp))
                }
            }
            // أبرز الونسات (بند ٤٧) — زي RN: تحت الهيدر مباشرة
            item {
                HighlightsStrip(
                    rows = highlights,
                    mine = true,
                    onNew = { Nav.to("/highlight/new") },
                    onOpen = { id -> Nav.to("/highlight/" + id) },
                )
            }
            // أدوات
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\u2702  " + Lang.t("profile.action.cutout"),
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
                    Text(
                        "\u2B50  " + Lang.t("profile.action.starred"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenStarred() }
                            .padding(14.dp)
                            .semantics { contentDescription = "رسائل مميزة" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\uD83D\uDC41  " + Lang.t("profile.action.visitors"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenVisitors() }
                            .padding(14.dp)
                            .semantics { contentDescription = "زوار ركنك" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\uD83D\uDD70  " + Lang.t("profile.action.memories"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenMemories() }
                            .padding(14.dp)
                            .semantics { contentDescription = "ذكريات ونس" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\uD83D\uDC93  " + Lang.t("profile.action.asma"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenAsma() }
                            .padding(14.dp)
                            .semantics { contentDescription = "أسماء الله الحسنى" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\uD83D\uDCD6  " + Lang.t("profile.action.quranDuas"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenQuranDuas() }
                            .padding(14.dp)
                            .semantics { contentDescription = "أدعية القرآن" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\u23F3  " + Lang.t("profile.action.capsule"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenCapsule() }
                            .padding(14.dp)
                            .semantics { contentDescription = "كبسولة الزمن" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\uD83D\uDC9B  " + Lang.t("profile.action.thanks"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenThanks() }
                            .padding(14.dp)
                            .semantics { contentDescription = "بطاقات شكر" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\uD83D\uDCCA  لوحة المنشئ والأرباح",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenCreator() }
                            .padding(14.dp)
                            .semantics { contentDescription = "لوحة المنشئ" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\uD83D\uDD07  كلمات مكتومة",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenMutedWords() }
                            .padding(14.dp)
                            .semantics { contentDescription = "كلمات مكتومة" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\uD83D\uDEE1  الإشراف والبلاغات",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenModeration() }
                            .padding(14.dp)
                            .semantics { contentDescription = "الإشراف والبلاغات" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\uD83C\uDFC5  أوسمة ونس",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenMedals() }
                            .padding(14.dp)
                            .semantics { contentDescription = "أوسمة ونس" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\u2B50  اشتراك ونس",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenSubscription() }
                            .padding(14.dp)
                            .semantics { contentDescription = "اشتراك ونس" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\u267B  " + Lang.t("profile.action.remix"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenRemix() }
                            .padding(14.dp)
                            .semantics { contentDescription = "الريمكس" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\uD83D\uDD0E  " + Lang.t("profile.action.search"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenSearch() }
                            .padding(14.dp)
                            .semantics { contentDescription = "البحث" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\u2699  " + Lang.t("common.settings"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenSettings() }
                            .padding(14.dp)
                            .semantics { contentDescription = "الإعدادات" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\uD83C\uDF19  " + Lang.t("profile.action.ramadan"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenRamadan() }
                            .padding(14.dp)
                            .semantics { contentDescription = "رمضان" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\uD83D\uDD4E  " + Lang.t("profile.action.prayer"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenPrayer() }
                            .padding(14.dp)
                            .semantics { contentDescription = "مواقيت الصلاة" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\uD83D\uDCD6  " + Lang.t("profile.action.hadith"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenHadith() }
                            .padding(14.dp)
                            .semantics { contentDescription = "الحديث الشريف" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\uD83D\uDCFF  " + Lang.t("profile.action.tasbih"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenTasbih() }
                            .padding(14.dp)
                            .semantics { contentDescription = "السبحة" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\uD83D\uDD4C  " + Lang.t("profile.action.adhkar"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenAdhkar() }
                            .padding(14.dp)
                            .semantics { contentDescription = "الأذكار والرقية" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\uD83D\uDCC4  " + Lang.t("profile.action.pages"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenPages() }
                            .padding(14.dp)
                            .semantics { contentDescription = "الصفحات" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\uD83E\uDD1D  " + Lang.t("profile.action.squads"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { onOpenSquads() }
                            .padding(14.dp)
                            .semantics { contentDescription = "الشّلة" },
                    )
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Text(
                        "\u2714  " + Lang.t("profile.action.badges"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(16.dp))
                            .clickable { badgesOpen = true }
                            .padding(14.dp)
                            .semantics { contentDescription = "شارات التوثيق" },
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
            // منشوراتي
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp)) {
                    Text(Lang.t("profile.myPosts"), style = MaterialTheme.typography.titleSmall, color = c.text)
                    Spacer(Modifier.height(8.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                        cursorBrush = SolidColor(c.gold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.surface2, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                            .semantics { contentDescription = "دوّر في منشوراتك" },
                        decorationBox = { inner ->
                            if (query.isEmpty()) {
                                Text(Lang.t("profile.searchPosts"), style = MaterialTheme.typography.bodyMedium, color = c.muted)
                            }
                            inner()
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for ((key, label) in listOf(
                            "all" to Lang.t("profile.filter.all"),
                            "image" to Lang.t("profile.filter.images"),
                            "video" to Lang.t("profile.filter.video"),
                            "text" to Lang.t("profile.filter.text"),
                        )) {
                            Text(
                                label,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (tab == key) c.background else c.text,
                                modifier = Modifier
                                    .background(if (tab == key) c.gold else c.surface, RoundedCornerShape(999.dp))
                                    .clickable { tab = key }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .semantics { contentDescription = "فلتر منشوراتي $label" },
                            )
                        }
                    }
                }
            }
            val list = posts
            // نفس المنطق في data/PostFilters عشان يتقاس باختبار
            val filtered = list?.let { app.wanas.data.PostFilters.byKind(it, tab, query) }
            when {
                list == null -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(Lang.t("profile.loadingPosts"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                }
                filtered.isNullOrEmpty() -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (list.isEmpty()) Lang.t("profile.emptyPosts") else Lang.t("profile.emptyFilter"),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                    }
                }
                else -> items(filtered, key = { it.id }) { post ->
                    PostCard(post = post, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (editOpen) {
        EditProfileDialog(
            me = me,
            onDismiss = { editOpen = false },
            onSave = { fields ->
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { client.updateProfile(fields) }
                    android.util.Log.i("WanasProfile", "edit saved=$ok")
                    if (ok) {
                        editOpen = false
                        reload()
                    }
                }
            },
        )
    }
}

@Composable
private fun StatCell(label: String, value: Int, c: WanasColors, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value.toString(), style = MaterialTheme.typography.titleMedium, color = c.text)
        Text(label, style = MaterialTheme.typography.bodySmall, color = c.muted, fontSize = 11.sp)
    }
}

@Composable
private fun EditProfileDialog(
    me: Profile?,
    onDismiss: () -> Unit,
    onSave: (Map<String, String?>) -> Unit,
) {
    val c = LocalWanasColors.current
    var name by remember { mutableStateOf(me?.displayName.orEmpty()) }
    var bio by remember { mutableStateOf(me?.bio.orEmpty()) }
    var link by remember { mutableStateOf(me?.linkUrl.orEmpty()) }
    var city by remember { mutableStateOf(me?.city.orEmpty()) }
    var work by remember { mutableStateOf(me?.work.orEmpty()) }
    var education by remember { mutableStateOf(me?.education.orEmpty()) }
    var status by remember { mutableStateOf(me?.socialStatus.orEmpty()) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.background, RoundedCornerShape(20.dp))
                .padding(16.dp)
                .semantics { contentDescription = "تعديل الركن" },
        ) {
            Text(Lang.t("profile.editCorner"), style = MaterialTheme.typography.titleMedium, color = c.text)
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier.height(420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                EditField(Lang.t("profile.field.name"), name, { name = it }, c, "حقل الاسم الظاهر")
                EditField(Lang.t("profile.field.bio"), bio, { bio = it }, c, "حقل النبذة")
                EditField(Lang.t("profile.field.link"), link, { link = it }, c, "حقل الرابط الخارجي")
                EditField(Lang.t("profile.field.city"), city, { city = it }, c, "حقل المدينة")
                EditField(Lang.t("profile.field.work"), work, { work = it }, c, "حقل العمل")
                EditField(Lang.t("profile.field.education"), education, { education = it }, c, "حقل التعليم")
                EditField(Lang.t("profile.field.status"), status, { status = it }, c, "حقل الحالة الاجتماعية")
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    Lang.t("common.save"),
                    style = MaterialTheme.typography.titleSmall,
                    color = c.background,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .background(c.gold, RoundedCornerShape(999.dp))
                        .clickable {
                            onSave(
                                mapOf(
                                    "display_name" to name.trim().ifEmpty { null },
                                    "bio" to bio.trim().ifEmpty { null },
                                    "link_url" to link.trim().ifEmpty { null },
                                    "city" to city.trim().ifEmpty { null },
                                    "work" to work.trim().ifEmpty { null },
                                    "education" to education.trim().ifEmpty { null },
                                    "social_status" to status.trim().ifEmpty { null },
                                ),
                            )
                        }
                        .padding(vertical = 13.dp)
                        .semantics { contentDescription = "حفظ تعديل الركن" },
                )
                Text(
                    Lang.t("common.cancel"),
                    style = MaterialTheme.typography.titleSmall,
                    color = c.text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .background(c.surface2, RoundedCornerShape(999.dp))
                        .clickable { onDismiss() }
                        .padding(vertical = 13.dp)
                        .semantics { contentDescription = "إلغاء تعديل الركن" },
                )
            }
        }
    }
}

@Composable
private fun EditField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    c: WanasColors,
    desc: String,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = c.muted)
        Spacer(Modifier.height(4.dp))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
            cursorBrush = SolidColor(c.gold),
            modifier = Modifier
                .fillMaxWidth()
                .background(c.surface2, RoundedCornerShape(12.dp))
                .padding(12.dp)
                .semantics { contentDescription = desc },
        )
    }
}
