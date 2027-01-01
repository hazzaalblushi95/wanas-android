package app.wanas.ui

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.wanas.data.MusicMeta
import app.wanas.ui.icons.IonIcon
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder

/** واجهة المشغّل — عشان الاختبار يشوف التشغيل من غير صوت حقيقي. */
interface MusicPreviewPlayer {
    fun play()
    fun pause()
    fun release()
    fun isPlaying(): Boolean
}

/**
 * مشغّل المعاينة. الاختبار بيحقن بديل (`MusicPlayback.factory`) فيقيس الحالة
 * من غير ما يحتاج صوت على الإيموليتور.
 */
object MusicPlayback {
    @Volatile
    var factory: ((String) -> MusicPreviewPlayer)? = null

    fun create(url: String): MusicPreviewPlayer = factory?.invoke(url) ?: MediaPlayerAdapter(url)
}

private class MediaPlayerAdapter(private val url: String) : MusicPreviewPlayer {
    private var mp: MediaPlayer? = null
    private var playing = false

    override fun play() {
        try {
            val p = mp ?: MediaPlayer().also { m ->
                m.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build(),
                )
                m.setDataSource(url)
                m.setOnPreparedListener { it.start(); playing = true }
                m.setOnCompletionListener { playing = false }
                m.prepareAsync()
                mp = m
            }
            p.start()
            playing = true
        } catch (e: Exception) {
            playing = false
            Log.i("WanasMusic", "play_failed url_len=${url.length} err=${e.message}")
        }
    }

    override fun pause() {
        try {
            mp?.pause()
        } catch (e: Exception) {
            // المشغّل اتقفل في النص — مش مشكلة
        }
        playing = false
    }

    override fun release() {
        try {
            mp?.release()
        } catch (e: Exception) {
            // تجاهل
        }
        mp = null
        playing = false
    }

    override fun isPlaying(): Boolean = playing
}

/**
 * شريط الموسيقى المختارة — نفس `MusicChip` في RN: شريط ذهبي، تشغيل/إيقاف بالضغط،
 * عنوان + فنان (الفنان بيختفي في الوضع المضغوط)، وأيقونة نوتة.
 */
@Composable
fun MusicChip(music: MusicMeta?, compact: Boolean = false) {
    val c = LocalWanasColors.current
    if (music == null || music.preview.isBlank()) return
    var on by remember(music.preview) { mutableStateOf(false) }
    var player by remember(music.preview) { mutableStateOf<MusicPreviewPlayer?>(null) }
    DisposableEffect(music.preview) {
        onDispose {
            player?.release()
            player = null
        }
    }
    // مساحة اللمس ٤٤ديب لكن الشكل نفسه بارتفاع الشريط زي RN
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .testTag("music-chip")
            .clickable {
                if (on) {
                    player?.pause()
                    on = false
                } else {
                    val p = player ?: MusicPlayback.create(music.preview).also { player = it }
                    p.play()
                    on = true
                }
                Log.i("WanasMusic", "CHIP toggle on=$on title_len=${music.title.length}")
            }
            .semantics {
                contentDescription = if (on) "إيقاف الموسيقى" else "تشغيل الموسيقى"
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(c.gold)
                .padding(
                    horizontal = if (compact) 8.dp else 10.dp,
                    vertical = if (compact) 4.dp else 6.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IonIcon(
                name = if (on) "pause-circle" else "play-circle",
                size = if (compact) 15.dp else 17.dp,
                tint = c.background,
            )
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    music.title,
                    color = c.background,
                    fontSize = if (compact) 10.5.sp else 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!compact && !music.artist.isNullOrBlank()) {
                    Text(
                        music.artist,
                        color = c.background.copy(alpha = 0.75f),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IonIcon(name = "musical-notes", size = 13.dp, tint = c.background)
        }
    }
}

/** تصنيفات المنتقي — نفس قائمة RN بالحرف. */
val MUSIC_CATEGORIES = listOf(
    "arabic" to "عربي",
    "oud" to "عود",
    "piano" to "بيانو",
    "lofi" to "لو-فاي",
    "chill" to "هادي",
    "party" to "حفلة",
    "guitar" to "جيتار",
    "violin" to "كمان",
)

/**
 * مكتبة الموسيقى — Deezer + Audius (مكتبتين مفتوحتين، مفيش مفاتيح ولا تسجيل).
 * نفس ترتيب RN: نتايج الاتنين متداخلين، ولو واحدة وقعت التانية تكمّل.
 */
object MusicLibrary {
    private val http = OkHttpClient()

    /** حقن للاختبار — لو مش null بيستخدمه بدل الشبكة. */
    @Volatile
    var injectedSearch: ((String, Int) -> List<MusicMeta>)? = null

    fun search(query: String, limit: Int = 20): List<MusicMeta> {
        injectedSearch?.let { return it(query, limit) }
        val deezer = runCatching { deezer(query, limit) }.getOrDefault(emptyList())
        val audius = runCatching { audius(query, limit) }.getOrDefault(emptyList())
        if (deezer.isEmpty() && audius.isEmpty()) {
            throw IllegalStateException("مكتبة الموسيقى مش متاحة دلوقتي")
        }
        val out = mutableListOf<MusicMeta>()
        for (i in 0 until maxOf(deezer.size, audius.size)) {
            deezer.getOrNull(i)?.let { out.add(it) }
            audius.getOrNull(i)?.let { out.add(it) }
        }
        Log.i("WanasMusic", "search q_len=${query.length} deezer=${deezer.size} audius=${audius.size}")
        return out.take(limit)
    }

    private fun deezer(query: String, limit: Int): List<MusicMeta> {
        val url = "https://api.deezer.com/search?q=" + URLEncoder.encode(query, "UTF-8") + "&limit=$limit"
        val body = get(url) ?: return emptyList()
        val data = JSONObject(body).optJSONArray("data") ?: return emptyList()
        return (0 until data.length()).mapNotNull { i ->
            val o = data.optJSONObject(i) ?: return@mapNotNull null
            val preview = o.optString("preview")
            if (preview.isEmpty()) return@mapNotNull null
            MusicMeta(
                id = o.optString("id").ifEmpty { null },
                title = o.optString("title").ifEmpty { "—" },
                artist = o.optJSONObject("artist")?.optString("name")?.ifEmpty { null },
                preview = preview,
                artwork = o.optJSONObject("album")?.optString("cover_medium")?.ifEmpty { null },
            )
        }
    }

    private fun audius(query: String, limit: Int): List<MusicMeta> {
        val url = "https://api.audius.co/v1/tracks/search?query=" +
            URLEncoder.encode(query, "UTF-8") + "&app_name=WANAS&limit=${(limit + 1) / 2}"
        val body = get(url) ?: return emptyList()
        val data = JSONObject(body).optJSONArray("data") ?: return emptyList()
        return (0 until data.length()).mapNotNull { i ->
            val o = data.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id")
            if (id.isEmpty()) return@mapNotNull null
            val art = o.optJSONObject("artwork")
            MusicMeta(
                id = "au:" + id,
                title = o.optString("title").ifEmpty { "—" },
                artist = o.optJSONObject("user")?.optString("name")?.ifEmpty { null },
                preview = "https://api.audius.co/v1/tracks/$id/stream?app_name=WANAS",
                artwork = art?.optString("150x150")?.ifEmpty { null } ?: art?.optString("480x480")?.ifEmpty { null },
            )
        }
    }

    private fun get(url: String): String? = try {
        val req = Request.Builder().url(url).get().build()
        http.newCall(req).execute().use { r ->
            if (!r.isSuccessful) null else r.body?.string()
        }
    } catch (e: Exception) {
        Log.i("WanasMusic", "http_failed ${e.message}")
        null
    }
}

/**
 * منتقي الموسيقى — نفس `MusicPicker` في RN: بحث + ٨ تصنيفات + معاينة + «استخدم».
 */
@Composable
fun MusicPicker(visible: Boolean, onClose: () -> Unit, onPick: (MusicMeta) -> Unit) {
    if (!visible) return
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        MusicPickerSheet(onClose = onClose, onPick = onPick)
    }
}

/**
 * جسم المنتقي (من غير نافذة) — عشان الاختبار يقدر يضغط عليه؛ النافذة بتحيطه في `MusicPicker`.
 */
@Composable
fun MusicPickerSheet(onClose: () -> Unit, onPick: (MusicMeta) -> Unit) {
    val c = LocalWanasColors.current
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("arabic") }
    var tracks by remember { mutableStateOf<List<MusicMeta>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var playing by remember { mutableStateOf<MusicMeta?>(null) }
    var player by remember { mutableStateOf<MusicPreviewPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            player?.release()
            player = null
        }
    }

    // بحث متأخر ٣٥٠ مللي — نفس RN
    LaunchedEffect(query, category) {
        kotlinx.coroutines.delay(350)
        loading = true
        error = null
        val q = query.trim().ifEmpty {
            MUSIC_CATEGORIES.firstOrNull { it.first == category }?.first ?: "music"
        }
        try {
            tracks = withContext(Dispatchers.IO) { MusicLibrary.search(q) }
            Log.i("WanasMusic", "PICKER loaded q_len=${q.length} n=${tracks.size}")
        } catch (e: Exception) {
            tracks = emptyList()
            error = e.message ?: "مكتبة الموسيقى مش متاحة"
            Log.i("WanasMusic", "PICKER error=${e.message}")
        } finally {
            loading = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background.copy(alpha = 0.55f))
            .testTag("music-picker"),
        contentAlignment = Alignment.BottomCenter,
    ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .background(c.background)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("موسيقى", color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Black)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clickable { onClose() }
                            .semantics { contentDescription = "إغلاق" },
                        contentAlignment = Alignment.Center,
                    ) {
                        IonIcon("close", size = 22.dp, tint = c.text)
                    }
                }
                androidx.compose.foundation.text.BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.surface2)
                        .padding(horizontal = 12.dp, vertical = 11.dp)
                        .testTag("music-search"),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text(
                                "دوّر على أغنية أو فنان…",
                                color = c.muted,
                                fontSize = 13.sp,
                            )
                        }
                        inner()
                    },
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MUSIC_CATEGORIES) { (key, label) ->
                        val on = category == key
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (on) c.gold else c.surface2)
                                .clickable { category = key }
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                                .testTag("music-cat-" + key),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                color = if (on) c.background else c.text,
                                fontSize = 11.5.sp,
                            )
                        }
                    }
                }
                if (loading) {
                    Text("بندوّر…", color = c.muted, fontSize = 12.sp)
                }
                error?.let {
                    Text(it, color = c.red, fontSize = 11.5.sp)
                }
                LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                    items(tracks, key = { it.id ?: it.preview }) { t ->
                        val isPlaying = playing?.id == t.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(c.gold)
                                    .clickable {
                                        if (isPlaying) {
                                            player?.pause()
                                            playing = null
                                        } else {
                                            player?.release()
                                            player = MusicPlayback.create(t.preview).also { it.play() }
                                            playing = t
                                        }
                                    }
                                    .testTag("music-play-" + (t.id ?: "")),
                                contentAlignment = Alignment.Center,
                            ) {
                                IonIcon(
                                    if (isPlaying) "pause" else "play",
                                    size = 16.dp,
                                    tint = c.background,
                                )
                            }
                            t.artwork?.let { art ->
                                AsyncImage(
                                    model = art,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    t.title,
                                    color = c.text,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    t.artist ?: "—",
                                    color = c.muted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        player?.release()
                                        player = null
                                        playing = null
                                        onPick(t)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                    .testTag("music-use-" + (t.id ?: "")),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "استخدم",
                                    color = c.goldText,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                }
                Text(
                    "المعاينات من مكتبة Deezer المفتوحة — ٣٠ ثانية لكل مقطع.",
                    color = c.muted,
                    fontSize = 10.sp,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(2.dp))
            }
    }
}
