package app.wanas.ui.pkg_c

import app.wanas.ui.LtrText

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.wanas.data.PrayerTimesCalc
import app.wanas.data.SupabaseClient
import app.wanas.data.VideoQuality
import app.wanas.data.VideoQualityChoice
import app.wanas.data.WanasConfig
import app.wanas.ui.Lang
import app.wanas.ui.LangMode
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.arNum
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * شاشات الحزمة ج اللي مش محتاجة LiveKit: اللغة · إعدادات الوسائط · في مثل هذا اليوم ·
 * ونسة الصباح · الحساب · إعدادات المجالس · رمضان.
 *
 * كلها داتا حقيقية: prefs التطبيق · `/rest/v1/morning_questions` · `client.memories()` ·
 * `client.profile()` · `majlis_rooms` · `PrayerTimesCalc`.
 */

// ------------------------------------------------------------------ قراءة صغيرة من السيرفر

private class MorningApi(private val ctx: Context) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private fun token(): String? =
        ctx.getSharedPreferences("wanas.session", Context.MODE_PRIVATE).getString("access_token", null)

    private fun req(method: String, path: String, body: JSONObject? = null, prefer: String? = null): Pair<Int, String> {
        val t = token() ?: return 401 to "no_session"
        val b = Request.Builder()
            .url(WanasConfig.SUPABASE_URL + path)
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $t")
            .addHeader("Content-Type", "application/json")
        if (prefer != null) b.addHeader("Prefer", prefer)
        when (method) {
            "POST" -> b.post((body ?: JSONObject()).toString().toRequestBody(jsonType))
            "PATCH" -> b.patch((body ?: JSONObject()).toString().toRequestBody(jsonType))
            else -> b.get()
        }
        return try {
            http.newCall(b.build()).execute().use { r ->
                val text = r.body?.string().orEmpty()
                if (!r.isSuccessful) Log.w("WanasMore", "$method $path -> ${r.code} ${text.take(160)}")
                r.code to text
            }
        } catch (e: Exception) {
            Log.e("WanasMore", "$method $path threw ${e.message}")
            0 to ""
        }
    }

    fun me(): String? =
        ctx.getSharedPreferences("wanas.session", Context.MODE_PRIVATE).getString("user_id", null)

    /** اللهجة من `dialect_prefs` — (preferred_dialect, auto_translate). */
    fun dialect(): Pair<String, Boolean>? {
        val uid = me() ?: return null
        val (code, text) = req(
            "GET",
            "/rest/v1/dialect_prefs?select=user_id,preferred_dialect,auto_translate&user_id=eq.$uid&limit=1",
        )
        if (code != 200) return null
        val o = try { JSONArray(text).optJSONObject(0) } catch (e: Exception) { null } ?: return null
        val d = o.optString("preferred_dialect").ifEmpty { "masri" }
        return d to o.optBoolean("auto_translate", false)
    }

    /** حفظ اللهجة — PATCH لو الصف موجود، وإلا INSERT. */
    fun saveDialect(dialect: String, autoTranslate: Boolean): Pair<Boolean, String?> {
        val uid = me() ?: return false to StringsC.t("auth.sessionEnded")
        val payload = JSONObject().put("preferred_dialect", dialect).put("auto_translate", autoTranslate)
        val (gCode, gText) = req("GET", "/rest/v1/dialect_prefs?select=user_id&user_id=eq.$uid&limit=1")
        val exists = gCode == 200 && (try { JSONArray(gText).length() > 0 } catch (e: Exception) { false })
        val res = if (exists) {
            req("PATCH", "/rest/v1/dialect_prefs?user_id=eq.$uid", payload, "return=minimal")
        } else {
            val withUser = JSONObject(payload.toString()).put("user_id", uid)
            req("POST", "/rest/v1/dialect_prefs", withUser, "return=minimal")
        }
        if (res.first in 200..299) return true to null
        val msg = try { JSONObject(res.second).optString("message") } catch (e: Exception) { "" }
        return false to serverError(msg, StringsC.t("council.failed"))
    }

    /** سؤال الصباح النشط — `morning_questions` للقراءة العامة (سياسة SELECT true). */
    fun question(): Pair<String, String?>? {
        val t = token() ?: return null
        val request = Request.Builder()
            .url(
                WanasConfig.SUPABASE_URL + "/rest/v1/morning_questions" +
                    "?select=question,theme,active_on&order=active_on.desc&limit=1",
            )
            .addHeader("apikey", WanasConfig.SUPABASE_ANON)
            .addHeader("Authorization", "Bearer $t")
            .get()
            .build()
        return try {
            http.newCall(request).execute().use { r ->
                val body = r.body?.string().orEmpty()
                if (!r.isSuccessful) {
                    Log.w("WanasMorning", "http ${r.code} ${body.take(120)}")
                    return null
                }
                val o = JSONArray(body).optJSONObject(0) ?: return null
                val q = o.optString("question")
                if (q.isEmpty()) null else q to o.optString("theme").takeIf { it.isNotEmpty() && it != "null" }
            }
        } catch (e: Exception) {
            Log.e("WanasMorning", "threw ${e.message}")
            null
        }
    }
}

// ------------------------------------------------------------------ /language

@Composable
fun LanguageContent(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val ctx = LocalContext.current
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var current by remember { mutableStateOf(LangMode.code) }
    var note by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().background(c.background).semantics { contentDescription = "شاشة اللغة" }) {
        CBackHeader(StringsC.t("lang.title"), StringsC.t("lang.hint"), onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Lang.OPTIONS.forEach { opt ->
                val on = opt.code == current
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (on) c.goldSoft else c.surface2, RoundedCornerShape(18.dp))
                        .clickable {
                            current = opt.code
                            LangMode.code = opt.code
                            ctx.getSharedPreferences("wanas_lang", Context.MODE_PRIVATE)
                                .edit().putString("code", opt.code).apply()
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) { client.saveLang(opt.code) }
                                note = if (ok) StringsC.t("lang.saved") else StringsC.t("lang.serverFailed")
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                        .semantics { contentDescription = "لغة ${opt.native}" },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(opt.native, style = MaterialTheme.typography.titleSmall, color = c.text)
                        Text(opt.label, style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                    if (on) {
                        Text("✓", style = MaterialTheme.typography.titleMedium, color = c.goldText)
                    }
                }
            }
            note?.let { CNote(it) }
        }
    }
}

// ------------------------------------------------------------------ /dialect

@Composable
fun DialectContent(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val ctx = LocalContext.current
    val api = remember { MorningApi(ctx.applicationContext) }
    val scope = rememberCoroutineScope()
    val c = LocalWanasColors.current

    var dialect by remember { mutableStateOf("masri") }
    var auto by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val saved = withContext(Dispatchers.IO) { api.dialect() }
        if (saved != null) {
            dialect = saved.first
            auto = saved.second
        }
        loaded = true
    }

    fun save(nextDialect: String, nextAuto: Boolean) {
        if (busy) return
        dialect = nextDialect
        auto = nextAuto
        busy = true
        note = null
        error = null
        scope.launch {
            val (ok, msg) = withContext(Dispatchers.IO) { api.saveDialect(nextDialect, nextAuto) }
            busy = false
            if (ok) note = StringsC.t("dialect.saved") else error = msg
        }
    }

    val options = listOf("masri" to StringsC.t("dialect.masri"), "khaligi" to StringsC.t("dialect.khaligi"), "shami" to StringsC.t("dialect.shami"))

    Column(Modifier.fillMaxSize().background(c.background).semantics { contentDescription = "شاشة اللهجة" }) {
        CBackHeader(StringsC.t("dialect.title"), StringsC.t("dialect.hint"), onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!loaded) {
                Text(StringsC.t("auth.loading"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                return@Column
            }
            options.forEach { (key, label) ->
                val on = key == dialect
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (on) c.goldSoft else c.surface2, RoundedCornerShape(18.dp))
                        .clickable(enabled = !busy) { save(key, auto) }
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                        .semantics { contentDescription = "لهجة $label" },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, color = c.text, modifier = Modifier.weight(1f))
                    if (on) Text("✓", style = MaterialTheme.typography.titleSmall, color = c.goldText)
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface2, RoundedCornerShape(18.dp))
                    .clickable(enabled = !busy) { save(dialect, !auto) }
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .semantics { contentDescription = "الترجمة التلقائية" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(StringsC.t("dialect.auto"), style = MaterialTheme.typography.bodyMedium, color = c.text)
                    Text(StringsC.t("dialect.autoHint"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
                Text(
                    if (auto) "✓" else "—",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (auto) c.goldText else c.muted,
                )
            }
            note?.let { CNote(it) }
            error?.let { CNote(it, error = true) }
        }
    }
}

// ------------------------------------------------------------------ /settings-media

@Composable
fun SettingsMediaContent(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val ctx = LocalContext.current
    val c = LocalWanasColors.current
    var choice by remember { mutableStateOf(VideoQuality.choice(ctx)) }
    val cellular = remember { VideoQuality.isCellular(ctx) }

    Column(Modifier.fillMaxSize().background(c.background).semantics { contentDescription = "شاشة إعدادات الوسائط" }) {
        CBackHeader(StringsC.t("media.title"), null, onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(StringsC.t("media.videoQuality"), style = MaterialTheme.typography.titleSmall, color = c.text)
            VideoQualityChoice.values().forEach { q ->
                val on = q == choice
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (on) c.goldSoft else c.surface2, RoundedCornerShape(16.dp))
                        .clickable {
                            choice = q
                            VideoQuality.setChoice(ctx, q)
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .semantics { contentDescription = "جودة ${q.label}" },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        when (q) {
                            VideoQualityChoice.AUTO -> StringsC.t("media.auto")
                            VideoQualityChoice.ORIGINAL -> StringsC.t("media.original")
                            VideoQualityChoice.P720 -> "720p"
                            VideoQualityChoice.P480 -> "480p"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text,
                        modifier = Modifier.weight(1f),
                    )
                    if (on) Text("✓", style = MaterialTheme.typography.titleSmall, color = c.goldText)
                }
            }
            CNote(StringsC.t("media.note"))
            CNote(
                (if (cellular) StringsC.t("media.cellular") else StringsC.t("media.wifi")) +
                    " · " + StringsC.t("media.networkNow"),
            )
        }
    }
}

// ------------------------------------------------------------------ /morning

@Composable
fun MorningContent(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val ctx = LocalContext.current
    val api = remember { MorningApi(ctx.applicationContext) }
    val scope = rememberCoroutineScope()
    val c = LocalWanasColors.current

    var question by remember { mutableStateOf<String?>(null) }
    var theme by remember { mutableStateOf<String?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var answer by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val q = withContext(Dispatchers.IO) { api.question() }
        question = q?.first
        theme = q?.second
        loaded = true
    }

    Column(Modifier.fillMaxSize().background(c.background).semantics { contentDescription = "شاشة ونسة الصباح" }) {
        CBackHeader(StringsC.t("morning.title"), StringsC.t("morning.hint"), onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!loaded) {
                Text(StringsC.t("auth.loading"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                return@Column
            }
            val q = question
            if (q == null) {
                CNote(StringsC.t("morning.noQuestion"))
                return@Column
            }
            CCard {
                theme?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = c.goldText)
                }
                Text(q, style = MaterialTheme.typography.titleMedium, color = c.text)
            }
            Text(StringsC.t("morning.answerHint"), style = MaterialTheme.typography.bodySmall, color = c.muted)
            CField(
                value = answer,
                onValueChange = { answer = it; error = null; note = null },
                label = StringsC.t("morning.yourAnswer"),
                ltr = false,
            )
            CButton(
                label = if (busy) StringsC.t("morning.posting") else StringsC.t("morning.post"),
                enabled = answer.trim().isNotEmpty() && !busy,
                desc = "انشر إجابتك في ونسة الصباح",
            ) {
                if (busy) return@CButton
                busy = true
                error = null
                note = null
                val body = answer.trim()
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { client.createPost(body) }
                    busy = false
                    if (ok) {
                        answer = ""
                        note = StringsC.t("morning.posted")
                    } else {
                        error = StringsC.t("council.failed")
                    }
                }
            }
            note?.let { CNote(it) }
            error?.let { CNote(it, error = true) }
        }
    }
}

// ------------------------------------------------------------------ /account

@Composable
fun AccountContent(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val ctx = LocalContext.current
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf<String?>(null) }
    var username by remember { mutableStateOf<String?>(null) }
    var stats by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmOut by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val (p, s) = withContext(Dispatchers.IO) { client.profile() to client.profileStats() }
        name = p?.displayName ?: p?.username
        username = p?.username
        stats = s
        loaded = true
    }

    Column(Modifier.fillMaxSize().background(c.background).semantics { contentDescription = "شاشة الحساب" }) {
        CBackHeader(StringsC.t("account.title"), null, onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!loaded) {
                Text(StringsC.t("auth.loading"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                return@Column
            }
            CCard {
                Text(name ?: StringsC.t("account.noProfile"), style = MaterialTheme.typography.titleMedium, color = c.text)
                username?.let {
                    LtrText("@" + it, style = MaterialTheme.typography.bodySmall, color = c.muted)
                }
                stats?.let { s ->
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Stat(StringsC.t("account.posts"), s.first)
                        Stat(StringsC.t("account.followers"), s.second)
                        Stat(StringsC.t("account.following"), s.third)
                    }
                }
            }

            CButton(label = StringsC.t("account.openSettings"), desc = "افتح الإعدادات") {
                app.wanas.ui.Nav.to("/settings")
            }
            Text(StringsC.t("account.export"), style = MaterialTheme.typography.titleSmall, color = c.text)
            CButton(
                label = StringsC.t("account.exportAction"),
                desc = "نزّل نسخة من بياناتي",
            ) {
                scope.launch {
                    val json = withContext(Dispatchers.IO) { buildExport(client) }
                    if (json == null) {
                        error = StringsC.t("council.failed")
                    } else {
                        val shared = withContext(Dispatchers.IO) { shareJson(ctx, json) }
                        if (shared) note = StringsC.t("account.exportDone") else error = StringsC.t("council.failed")
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(StringsC.t("account.signOut"), style = MaterialTheme.typography.titleSmall, color = c.red)
            CButton(
                label = if (confirmOut) StringsC.t("account.signOutConfirm") else StringsC.t("account.signOut"),
                desc = "تسجيل الخروج",
            ) {
                if (!confirmOut) {
                    confirmOut = true
                    return@CButton
                }
                client.signOut()
                onBack()
            }
            note?.let { CNote(it) }
            error?.let { CNote(it, error = true) }
        }
    }
}

@Composable
private fun Stat(label: String, value: Int) {
    val c = LocalWanasColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(arNum(value), style = MaterialTheme.typography.titleSmall, color = c.text)
        Text(label, style = MaterialTheme.typography.bodySmall, color = c.muted)
    }
}

private fun buildExport(client: SupabaseClient): String? {
    return try {
        val p = client.profile()
        val stats = client.profileStats()
        val root = JSONObject()
        root.put("exported_at", System.currentTimeMillis())
        root.put("app", "WANAS")
        val profile = JSONObject()
        profile.put("id", client.myUserId())
        profile.put("display_name", p?.displayName)
        profile.put("username", p?.username)
        profile.put("bio", p?.bio)
        profile.put("city", p?.city)
        profile.put("work", p?.work)
        profile.put("education", p?.education)
        root.put("profile", profile)
        stats?.let {
            root.put("stats", JSONObject().put("posts", it.first).put("followers", it.second).put("following", it.third))
        }
        val posts = JSONArray()
        client.myPosts(100).forEach { post ->
            posts.put(JSONObject().put("id", post.id).put("body", post.body))
        }
        root.put("posts", posts)
        root.toString(2)
    } catch (e: Exception) {
        Log.e("WanasAccount", "export ${e.message}")
        null
    }
}

private fun shareJson(ctx: Context, json: String): Boolean {
    return try {
        val dir = File(ctx.cacheDir, "share")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "wanas-my-data.json")
        file.writeText(json)
        val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "WANAS — my data")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(send, "WANAS"))
        true
    } catch (e: Exception) {
        Log.e("WanasAccount", "share ${e.message}")
        false
    }
}

// ------------------------------------------------------------------ /majlis-settings

@Composable
fun MajlisSettingsContent(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val ctx = LocalContext.current
    val api = remember { CouncilApi(ctx.applicationContext) }
    val scope = rememberCoroutineScope()
    val c = LocalWanasColors.current

    var rooms by remember { mutableStateOf<List<CouncilInfo>?>(null) }
    var open by remember { mutableStateOf<CouncilInfo?>(null) }
    var title by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf("public") }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun reload() {
        scope.launch { rooms = withContext(Dispatchers.IO) { api.hostedRooms() } }
    }
    LaunchedEffect(Unit) { reload() }

    Column(Modifier.fillMaxSize().background(c.background).semantics { contentDescription = "شاشة إعدادات المجالس" }) {
        CBackHeader(StringsC.t("majlis.title"), StringsC.t("majlis.hint"), onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val current = open
            if (current == null) {
                val list = rooms
                when {
                    list == null -> Text(StringsC.t("auth.loading"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                    list.isEmpty() -> CNote(StringsC.t("majlis.noRooms"))
                    else -> list.forEach { room ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(c.surface2, RoundedCornerShape(18.dp))
                                .clickable {
                                    open = room
                                    title = room.title
                                    topic = room.topic.orEmpty()
                                    visibility = room.visibility
                                    note = null
                                    error = null
                                }
                                .padding(14.dp)
                                .semantics { contentDescription = "إعدادات مجلس ${room.title}" },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(room.title, style = MaterialTheme.typography.titleSmall, color = c.text)
                                Text(
                                    (if (room.live) StringsC.t("council.live") else StringsC.t("council.ended")) +
                                        " · " + room.listeners + " " + StringsC.t("council.listeners"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.muted,
                                )
                            }
                            Text("›", style = MaterialTheme.typography.titleMedium, color = c.muted)
                        }
                    }
                }
            } else {
                CField(value = title, onValueChange = { title = it }, label = StringsC.t("majlis.roomTitle"), ltr = false)
                CField(value = topic, onValueChange = { topic = it }, label = StringsC.t("majlis.roomTopic"), ltr = false)
                Text(StringsC.t("majlis.visibility"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CInlineButton(
                        label = StringsC.t("majlis.public"),
                        gold = visibility == "public",
                        desc = "خلي المجلس عام",
                    ) { visibility = "public" }
                    CInlineButton(
                        label = StringsC.t("majlis.private"),
                        gold = visibility == "private",
                        desc = "خلي المجلس خاص",
                    ) { visibility = "private" }
                }
                CButton(
                    label = if (busy) StringsC.t("auth.loading") else StringsC.t("majlis.save"),
                    enabled = title.trim().isNotEmpty() && !busy,
                    desc = "احفظ إعدادات المجلس",
                ) {
                    if (busy) return@CButton
                    busy = true
                    error = null
                    note = null
                    scope.launch {
                        val r = withContext(Dispatchers.IO) {
                            api.updateRoom(current.id, title.trim(), topic.trim().ifEmpty { null }, visibility)
                        }
                        busy = false
                        if (r.ok) {
                            note = StringsC.t("majlis.saved")
                            open = null
                            reload()
                        } else {
                            error = r.message
                        }
                    }
                }
                CInlineButton(label = StringsC.t("majlis.end"), enabled = !busy, desc = "اقفل المجلس") {
                    if (busy) return@CInlineButton
                    busy = true
                    error = null
                    scope.launch {
                        val r = withContext(Dispatchers.IO) { api.endRoom(current.id) }
                        busy = false
                        if (r.ok) {
                            note = StringsC.t("majlis.ended")
                            open = null
                            reload()
                        } else {
                            error = r.message
                        }
                    }
                }
                CInlineButton(label = StringsC.t("auth.cancel"), desc = "رجوع لقايمة المجالس") {
                    open = null
                    note = null
                    error = null
                }
            }
            note?.let { CNote(it) }
            error?.let { CNote(it, error = true) }
        }
    }
}

// ------------------------------------------------------------------ /ramadan

@Composable
fun RamadanContent(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val ctx = LocalContext.current
    val c = LocalWanasColors.current
    val prefs = remember {
        ctx.getSharedPreferences("wanas_prayer", Context.MODE_PRIVATE)
    }
    val city = PrayerTimesCalc.CITIES[prefs.getInt("city", 0).coerceIn(0, PrayerTimesCalc.CITIES.size - 1)]
    val method = PrayerTimesCalc.METHODS[prefs.getInt("method", 0).coerceIn(0, PrayerTimesCalc.METHODS.size - 1)]
    val cal = remember { Calendar.getInstance() }
    val times = remember {
        PrayerTimesCalc.times(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
            city,
            method,
        )
    }
    val hijri = remember {
        PrayerTimesCalc.hijri(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
    }
    val fajr = times["fajr"] ?: 0.0
    val maghrib = times["maghrib"] ?: 0.0
    val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    val remaining = when {
        nowMinutes < fajr * 60 -> StringsC.t("ramadan.untilSuhoor")
        nowMinutes < maghrib * 60 -> StringsC.t("ramadan.untilIftar")
        else -> StringsC.t("ramadan.afterIftar")
    }

    Column(Modifier.fillMaxSize().background(c.background).semantics { contentDescription = "شاشة رمضان" }) {
        CBackHeader(StringsC.t("ramadan.title"), hijri.third, onBack)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CCard {
                Text(StringsC.t("ramadan.today"), style = MaterialTheme.typography.bodySmall, color = c.goldText)
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Column {
                        Text(StringsC.t("ramadan.suhoor"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                        Text(PrayerTimesCalc.format(fajr), style = MaterialTheme.typography.titleMedium, color = c.text)
                    }
                    Column {
                        Text(StringsC.t("ramadan.iftar"), style = MaterialTheme.typography.bodySmall, color = c.muted)
                        Text(PrayerTimesCalc.format(maghrib), style = MaterialTheme.typography.titleMedium, color = c.text)
                    }
                }
                Text(remaining, style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
            CNote(city.name + " · " + method.label)
            Text(StringsC.t("ramadan.library"), style = MaterialTheme.typography.titleSmall, color = c.text)
            CNote(StringsC.t("ramadan.libraryHint"))
            CButton(label = StringsC.t("ramadan.openLibrary"), desc = "افتح مكتبة الأذكار") {
                app.wanas.ui.Nav.to("/adhkar")
            }
        }
    }
}
