package app.wanas.ui.pkg_b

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.HighlightRow
import app.wanas.data.SupabaseClient
import app.wanas.data.WanasPrefs
import app.wanas.ui.LocalWanasColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * الشاشات اللي كانت `NotReadyScreen` وبقت حقيقية بعد دوال فريق ب:
 * `/mod-notice` (modNotices) · `/highlight/[id]` (highlights) ·
 * `/quiet-mode` (quietHours) · `/content-settings` (contentPrefs).
 *
 * مفيش داتا وهمية: كل حاجة من السيرفر أو من تفضيلات الجهاز، والفشل بيقول سببه.
 */

// ---------------------------------------------------------------- إشعار إشراف

@Composable
fun ModNoticeScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<app.wanas.data.AppNotification>?>(null) }

    fun load() {
        rows = null
        scope.launch {
            val list = withContext(Dispatchers.IO) { client.modNotices(50) }
            rows = list
            android.util.Log.i("WanasModNoticeB", "MOD_NOTICES count=" + list.size)
        }
    }
    LaunchedEffect(Unit) { load() }

    BScreen(title = "إشعار إشراف", backDesc = "رجوع من إشعارات الإشراف", onBack = onBack) {
        val list = rows
        when {
            list == null -> BState("بنجيب إشعارات الإشراف…", "إشعارات الإشراف بتتحمّل")
            list.isEmpty() -> Column(
                modifier = Modifier.fillMaxSize().padding(top = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "مفيش إشعارات إشراف على حسابك.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                )
                Text(
                    "جرّب تحديث",
                    style = MaterialTheme.typography.labelLarge,
                    color = c.gold,
                    modifier = Modifier
                        .padding(16.dp)
                        .clickable { load() }
                        .semantics { contentDescription = "حدّث إشعارات الإشراف" },
                )
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(14.dp).semantics {
                    contentDescription = "قائمة إشعارات الإشراف"
                },
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(list, key = { it.id }) { n ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.surface)
                            .padding(14.dp)
                            .semantics { contentDescription = "إشعار إشراف" },
                    ) {
                        Text(
                            text = n.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.text,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (n.read) "اتقري" else "جديد",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (n.read) c.muted else c.goldText,
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- هايلايت

@Composable
fun HighlightIdScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val c = LocalWanasColors.current
    val scope = rememberCoroutineScope()
    var rows by remember { mutableStateOf<List<HighlightRow>?>(null) }

    fun load() {
        rows = null
        scope.launch {
            val me = client.myId()
            val list = if (me.isNullOrBlank()) emptyList() else {
                withContext(Dispatchers.IO) { client.highlights(me, 50) }
            }
            rows = list
            android.util.Log.i("WanasHighlightB", "HIGHLIGHTS count=" + list.size + " arg=" + (arg ?: "-"))
        }
    }
    LaunchedEffect(Unit) { load() }

    val only = arg?.takeIf { it.isNotBlank() }
    val shown = rows?.let { all -> if (only == null) all else all.filter { it.id == only } }

    BScreen(title = "هايلايت", backDesc = "رجوع من الهايلايت", onBack = onBack) {
        when {
            rows == null -> BState("بنجيب الهايلايتس…", "الهايلايتس بتتحمّل")
            shown.isNullOrEmpty() -> Column(
                modifier = Modifier.fillMaxSize().padding(top = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "مفيش هايلايتس لسه — القصص اللي تحفظها بتظهر هنا.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                )
                Text(
                    "جرّب تحديث",
                    style = MaterialTheme.typography.labelLarge,
                    color = c.gold,
                    modifier = Modifier
                        .padding(16.dp)
                        .clickable { load() }
                        .semantics { contentDescription = "حدّث الهايلايتس" },
                )
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(14.dp).semantics { contentDescription = "قائمة الهايلايتس" },
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(shown, key = { it.id }) { h ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.surface)
                            .padding(14.dp)
                            .semantics { contentDescription = "هايلايت " + h.title },
                    ) {
                        Text(h.title, style = MaterialTheme.typography.titleSmall, color = c.goldText)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "العناصر: " + app.wanas.ui.arNum(h.count),
                            style = MaterialTheme.typography.bodySmall,
                            color = c.muted,
                        )
                        val cap = h.caption
                        if (cap != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(cap, style = MaterialTheme.typography.bodySmall, color = c.text)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- الوضع الهادئ

@Composable
fun QuietModeScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val c = LocalWanasColors.current
    val ctx = LocalContext.current
    var q by remember { mutableStateOf(WanasPrefs.quietHours(ctx)) }
    var saved by remember { mutableStateOf<String?>(null) }

    BScreen(title = "الوضع الهادئ", backDesc = "رجوع من الوضع الهادئ", onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .semantics { contentDescription = "شاشة الوضع الهادئ" },
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "الوضع الهادئ بيكتم الإشعارات والأصوات في الفترة اللي تختارها. الإعداد محفوظ على جهازك.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            ToggleRow(
                label = if (q.enabled) "الوضع الهادئ شغال" else "الوضع الهادئ مقفول",
                desc = "شغّل أو اقفل الوضع الهادئ",
                on = q.enabled,
            ) {
                q = q.copy(enabled = !q.enabled)
                WanasPrefs.setQuietHours(ctx, q)
                saved = if (q.enabled) "الوضع الهادئ اتشغّل." else "الوضع الهادئ اتقفل."
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HourStepper("من", q.fromHour) {
                    q = q.copy(fromHour = it)
                    WanasPrefs.setQuietHours(ctx, q)
                }
                HourStepper("لحد", q.toHour) {
                    q = q.copy(toHour = it)
                    WanasPrefs.setQuietHours(ctx, q)
                }
            }
            Text(
                "من الساعة " + app.wanas.ui.arNum(q.fromHour) + " للساعة " + app.wanas.ui.arNum(q.toHour),
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            val s = saved
            if (s != null) {
                Text(s, style = MaterialTheme.typography.bodySmall, color = c.goldText)
            }
        }
    }
}

// ---------------------------------------------------------------- تفضيلات المحتوى

@Composable
fun ContentSettingsScreen(client: SupabaseClient, onBack: () -> Unit, arg: String? = null) {
    val c = LocalWanasColors.current
    val ctx = LocalContext.current
    var p by remember { mutableStateOf(WanasPrefs.contentPrefs(ctx)) }
    var saved by remember { mutableStateOf(false) }

    fun save(next: WanasPrefs.ContentPrefs) {
        p = next
        WanasPrefs.setContentPrefs(ctx, next)
        saved = true
    }

    BScreen(title = "إعدادات المحتوى", backDesc = "رجوع من إعدادات المحتوى", onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .semantics { contentDescription = "شاشة إعدادات المحتوى" },
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "اللي تختاره هنا بيحدد نوع المحتوى اللي يظهرلك في الموجز. محفوظ على جهازك.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            ToggleRow("صور", "إظهار الصور في الموجز", p.showImages) { save(p.copy(showImages = !p.showImages)) }
            ToggleRow("فيديو", "إظهار الفيديو في الموجز", p.showVideos) { save(p.copy(showVideos = !p.showVideos)) }
            ToggleRow("كتابة", "إظهار المنشورات المكتوبة", p.showText) { save(p.copy(showText = !p.showText)) }
            ToggleRow("اقتراحات من اللي بتتابعهم", "مصدر اقتراحات الموجز", p.suggestFromFollows) {
                save(p.copy(suggestFromFollows = !p.suggestFromFollows))
            }
            ToggleRow("اقتراحات من ناس", "مصدر اقتراحات الموجز", p.suggestFromPeople) {
                save(p.copy(suggestFromPeople = !p.suggestFromPeople))
            }
            if (saved) {
                Text("اتحفظ.", style = MaterialTheme.typography.bodySmall, color = c.goldText)
            }
        }
    }
}

// ---------------------------------------------------------------- عناصر مشتركة

@Composable
private fun ToggleRow(label: String, desc: String, on: Boolean, onClick: () -> Unit) {
    val c = LocalWanasColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics { contentDescription = desc },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.text, modifier = Modifier.weight(1f))
        Text(
            text = if (on) "شغال" else "مقفول",
            style = MaterialTheme.typography.labelLarge,
            color = if (on) c.background else c.text,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (on) c.gold else c.surface2)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun HourStepper(label: String, hour: Int, onChange: (Int) -> Unit) {
    val c = LocalWanasColors.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface)
            .padding(12.dp)
            .semantics { contentDescription = "الساعة " + label },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = c.muted)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "−",
                style = MaterialTheme.typography.titleMedium,
                color = c.gold,
                modifier = Modifier
                    .clickable { onChange((hour + 23) % 24) }
                    .padding(horizontal = 10.dp, vertical = 2.dp),
            )
            Text(
                app.wanas.ui.arNum(hour),
                style = MaterialTheme.typography.titleMedium,
                color = c.text,
            )
            Text(
                "+",
                style = MaterialTheme.typography.titleMedium,
                color = c.gold,
                modifier = Modifier
                    .clickable { onChange((hour + 1) % 24) }
                    .padding(horizontal = 10.dp, vertical = 2.dp),
            )
        }
    }
}
