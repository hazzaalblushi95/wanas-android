package app.wanas.ui.pkg_a

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.SupabaseClient
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.LtrText
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * مكوّنات الحزمة أ المشتركة — كلها من نفس هوية ونس (ذهبي/أسود، Cairo، RTL).
 * مفيش أي مكوّن هنا بيتعدّل من بره الحزمة.
 */

/** رأس موحّد: زر رجوع + عنوان + مساحة لأزرار على الشمال. */
@Composable
fun PkgHeader(
    title: String,
    backDesc: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val c = LocalWanasColors.current
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                StringsA.Common.back,
                style = MaterialTheme.typography.bodySmall,
                color = c.goldText,
                modifier = Modifier
                    .background(c.surface2, RoundedCornerShape(999.dp))
                    .clickable { onBack() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .semantics { contentDescription = backDesc },
            )
            Spacer(Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = c.text, maxLines = 1)
            Spacer(Modifier.weight(1f))
            actions()
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.border))
    }
}

@Composable
fun PkgLoading(text: String = StringsA.Common.loading) {
    val c = LocalWanasColors.current
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = c.muted)
    }
}

@Composable
fun PkgEmpty(text: String) {
    val c = LocalWanasColors.current
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = c.muted, textAlign = TextAlign.Center)
    }
}

@Composable
fun PkgError(text: String = StringsA.Common.error, onRetry: (() -> Unit)? = null) {
    val c = LocalWanasColors.current
    Column(
        Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = c.muted, textAlign = TextAlign.Center)
        if (onRetry != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                StringsA.Common.retry,
                style = MaterialTheme.typography.labelLarge,
                color = c.goldText,
                modifier = Modifier
                    .background(c.surface2, RoundedCornerShape(999.dp))
                    .clickable { onRetry() }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .semantics { contentDescription = StringsA.Common.retry },
            )
        }
    }
}

@Composable
fun PkgAvatar(url: String?, name: String?, size: Dp = 44.dp) {
    val c = LocalWanasColors.current
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(c.goldSoft),
        contentAlignment = Alignment.Center,
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                name?.trim()?.firstOrNull()?.toString() ?: "و",
                style = MaterialTheme.typography.titleMedium,
                color = c.goldText,
            )
        }
    }
}

@Composable
fun PkgCard(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val c = LocalWanasColors.current
    Column(
        modifier
            .fillMaxWidth()
            .background(c.surface, RoundedCornerShape(20.dp))
            .padding(14.dp),
        content = content,
    )
}

@Composable
fun PkgSectionTitle(text: String) {
    val c = LocalWanasColors.current
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = c.muted,
        modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
    )
}

/** حقل نصي بشكل ونس — التسمية فوق والمحتوى جوه صندوق. */
@Composable
fun PkgField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    desc: String,
    singleLine: Boolean = true,
) {
    val c = LocalWanasColors.current
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = c.muted)
        Spacer(Modifier.height(5.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .background(c.surface2, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            if (value.isEmpty()) {
                Text(label, style = MaterialTheme.typography.bodySmall, color = c.muted)
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = singleLine,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                cursorBrush = SolidColor(c.gold),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = desc },
            )
        }
    }
}

@Composable
fun PkgButton(
    text: String,
    enabled: Boolean = true,
    desc: String = text,
    onClick: () -> Unit,
) {
    val c = LocalWanasColors.current
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = if (enabled) Color(0xFF000000) else c.muted,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (enabled) c.gold else c.surface2, RoundedCornerShape(999.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 13.dp)
            .semantics { contentDescription = desc },
    )
}

@Composable
fun PkgOutlineButton(
    text: String,
    enabled: Boolean = true,
    desc: String = text,
    onClick: () -> Unit,
) {
    val c = LocalWanasColors.current
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = if (enabled) c.goldText else c.muted,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .background(c.surface2, RoundedCornerShape(999.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 12.dp)
            .semantics { contentDescription = desc },
    )
}

@Composable
fun PkgStat(value: String, label: String) {
    val c = LocalWanasColors.current
    Column(
        Modifier
            .background(c.surface, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 12.dp)
            .semantics { contentDescription = "بطاقة $label" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = c.text, fontSize = 18.sp)
        Text(label, style = MaterialTheme.typography.labelSmall, color = c.muted, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
fun PkgChip(text: String, selected: Boolean, desc: String = text, onClick: () -> Unit) {
    val c = LocalWanasColors.current
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = if (selected) Color(0xFF000000) else c.text,
        modifier = Modifier
            .background(if (selected) c.gold else c.surface2, RoundedCornerShape(999.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .semantics { contentDescription = desc },
    )
}

/** صف مفتاح/قيمة — القيمة اللاتينية بتتلف في LtrText. */
@Composable
fun PkgKeyValue(key: String, value: String, ltr: Boolean = false) {
    val c = LocalWanasColors.current
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(key, style = MaterialTheme.typography.bodySmall, color = c.muted, modifier = Modifier.weight(1f))
        if (ltr) {
            LtrText(value, style = MaterialTheme.typography.bodyMedium, color = c.text, maxLines = 2)
        } else {
            Text(value, style = MaterialTheme.typography.bodyMedium, color = c.text, maxLines = 2)
        }
    }
}

/** صف بتبديل: بيوريك الحالة الحالية وبيقلبها لما تتضغط. */
@Composable
fun PkgToggleRow(label: String, on: Boolean, desc: String, onToggle: (Boolean) -> Unit) {
    val c = LocalWanasColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .semantics { contentDescription = desc },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.text, modifier = Modifier.weight(1f))
        Text(
            if (on) StringsA.Settings.on else StringsA.Settings.off,
            style = MaterialTheme.typography.labelSmall,
            color = if (on) Color(0xFF000000) else c.muted,
            modifier = Modifier
                .background(if (on) c.gold else c.surface2, RoundedCornerShape(999.dp))
                .clickable { onToggle(!on) }
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

/** يوقّع مسارات التخزين اللي مش روابط — مرة واحدة لكل قايمة. */
suspend fun signPaths(client: SupabaseClient, paths: List<String?>): Map<String, String> {
    val need = paths.filterNotNull().filter { it.isNotBlank() && !it.startsWith("http") }.distinct()
    if (need.isEmpty()) return emptyMap()
    return withContext(Dispatchers.IO) { client.signedMedia(need) }
}

/** رابط جاهز للعرض: لو أصلاً http نرجّعه، ولو مسار نرجّع نسخته الموقّعة. */
fun mediaUrl(path: String?, signed: Map<String, String>): String? {
    if (path.isNullOrBlank()) return null
    if (path.startsWith("http")) return path
    return signed[path]
}

private val AR_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

/** أي رقم بيتعرض للمستخدم بيبقى بأرقام عربية — عشان مايبانش غريب جوه جملة عربية. */
fun arDigits(text: String): String {
    val sb = StringBuilder(text.length)
    for (ch in text) {
        sb.append(if (ch in '0'..'9') AR_DIGITS[ch - '0'] else ch)
    }
    return sb.toString()
}

fun arNum(n: Int): String = arDigits(n.toString())

fun arNum(v: Double, decimals: Int = 2): String =
    arDigits(String.format(java.util.Locale.US, "%." + decimals + "f", v))

/** صيغة العدد العربية: ١ متابع · متابعان · ٥ متابعين · ١١ متابع. */
fun arCount(n: Int, one: String, two: String, few: String): String = when {
    n == 1 -> one
    n == 2 -> two
    n in 3..10 -> few
    else -> one
}

/** «٥ متابعين» جاهزة للعرض. */
fun arCounted(n: Int, one: String, two: String, few: String): String =
    arNum(n) + " " + arCount(n, one, two, few)

private val AR_MONTHS = listOf(
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
)

/** تاريخ ISO من السيرفر → «٢٧ ديسمبر ٢٠٢٦» بالأرقام اللاتينية (بيتلف في LtrText عند العرض). */
fun arDate(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    return try {
        val clean = iso.take(19).replace("T", " ")
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
        fmt.timeZone = java.util.TimeZone.getTimeZone("UTC")
        val d = fmt.parse(clean) ?: return null
        val cal = java.util.Calendar.getInstance()
        cal.time = d
        val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
        val month = AR_MONTHS.getOrNull(cal.get(java.util.Calendar.MONTH)) ?: ""
        val year = cal.get(java.util.Calendar.YEAR)
        arDigits("$day $month $year")
    } catch (e: Exception) {
        null
    }
}

/** سحب لتحت للتحديث — نفس سلوك باقي التطبيق. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PkgRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
        content = content,
    )
}

/** قصة لسه في الـ٢٤ ساعة؟ (السيرفر بيعتبر القصة منتهية بعد ٢٤ ساعة) */
fun isFreshStory(iso: String?): Boolean {
    if (iso.isNullOrBlank()) return true
    return try {
        val clean = iso.take(19).replace("T", " ")
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
        fmt.timeZone = java.util.TimeZone.getTimeZone("UTC")
        val d = fmt.parse(clean) ?: return true
        System.currentTimeMillis() - d.time < 24L * 60 * 60 * 1000
    } catch (e: Exception) {
        true
    }
}

/** صندوق حالة موحّد: تحميل / خطأ / فاضي / محتوى. */
@Composable
fun PkgStateBox(
    loading: Boolean,
    error: Boolean,
    empty: Boolean,
    emptyText: String,
    onRetry: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    when {
        loading -> PkgLoading()
        error -> PkgError(onRetry = onRetry)
        empty -> PkgEmpty(emptyText)
        else -> content()
    }
}
