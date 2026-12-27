package app.wanas.ui.pkg_b

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.wanas.ui.LangMode
import app.wanas.ui.pkg_a.arNum
import app.wanas.ui.LocalWanasColors

/**
 * قطع الواجهة المشتركة بين شاشات الحزمة ب — كلها على هوية ونس
 * (خط Cairo، أسطح مستديرة ٢٤، ذهبي للعناصر الأساسية) وبنفس أسلوب باقي التطبيق.
 */

/** هيكل الشاشة: هيدر فيه رجوع + عنوان + مساحة لأزرار، وبعده المحتوى. */
@Composable
fun BScreen(
    title: String,
    backDesc: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalWanasColors.current
    Column(modifier = Modifier.fillMaxSize().background(c.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = StringsB.s("common.back"),
                style = MaterialTheme.typography.labelLarge,
                color = c.goldText,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onBack() }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .semantics { contentDescription = backDesc },
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = c.text,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.weight(1f))
            actions()
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(c.border))
        content()
    }
}

/** حالة تحميل/فاضي في نص واحد وسط الشاشة. */
@Composable
fun BState(text: String, desc: String) {
    val c = LocalWanasColors.current
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp).semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
            textAlign = TextAlign.Center,
        )
    }
}

/** خطأ حقيقي + زرار إعادة المحاولة (مفيش فشل صامت). */
@Composable
fun BError(text: String, desc: String, onRetry: () -> Unit) {
    val c = LocalWanasColors.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp).semantics { contentDescription = desc },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = c.red,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = StringsB.s("common.retry"),
            style = MaterialTheme.typography.labelLarge,
            color = c.background,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(c.gold)
                .clickable { onRetry() }
                .padding(horizontal = 18.dp, vertical = 9.dp)
                .semantics { contentDescription = desc + " — إعادة" },
        )
    }
}

/** شريحة اختيار (فلاتر/تبويبات) — المختارة بلون ونس الذهبي. */
@Composable
fun BChip(label: String, selected: Boolean, desc: String, onClick: () -> Unit) {
    val c = LocalWanasColors.current
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) Color(0xFF000000) else c.muted,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) c.gold else c.surface)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp)
            .semantics { contentDescription = desc },
    )
}

/** بطاقة صف قابلة للضغط — الشكل اللي بيتكرر في كل قوائم الحزمة. */
@Composable
fun BCard(desc: String, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalWanasColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.surface)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics { contentDescription = desc },
        content = content,
    )
}

/**
 * المعرّف اللي بيوصل للشاشة من الراوت.
 *
 * `ui/Routes.kt` (ملف مشترك) بينده الشاشة بمعرّف اختياري، وممكن يوصّل الصيغة
 * الخام `/post/<id>` أو `post:<id>` أو المعرّف لوحده — بنقبل التلاتة.
 */
fun bid(arg: String?, kind: String): String? {
    val raw = arg?.trim().orEmpty()
    if (raw.isEmpty()) return null
    var v = raw
    if (v.startsWith("$kind:")) v = v.removePrefix("$kind:")
    v = v.removePrefix("/$kind/")
    v = v.removePrefix("$kind/")
    v = v.trim('/')
    return v.ifEmpty { null }
}

/**
 * أي قيمة جاية من السيرفر (kind/status/type) بتتحوّل لجملة مفهومة.
 * أي قيمة مش معروفة بتطلع جملة عامة — ممنوع المفتاح الإنجليزي يظهر للمستخدم.
 */
fun kindLabel(kind: String): String = when (kind.lowercase()) {
    "like", "reaction", "love" -> "تفاعل"
    "gift" -> "هدية"
    "comment", "reply" -> "تعليق"
    "mention", "tag" -> "إشارة"
    "follow" -> "متابعة"
    "friend", "friend_accepted", "friend_request" -> "صداقة"
    "request" -> "طلب"
    "accept" -> "قبول"
    "message", "dm", "chat" -> "رسالة"
    "remix" -> "ريمكس"
    "story" -> "قصة"
    "morning" -> "ونسة الصباح"
    "post" -> "منشور"
    "room" -> "مجلس"
    "page" -> "صفحة"
    "person", "user" -> "شخص"
    "verification" -> "توثيق"
    "system" -> "إشعار من ونس"
    else -> "إشعار من ونس"
}

/**
 * تاريخ مقروء بالعربي: «٢٧ ديسمبر ٢٠٢٦ · ٠٥:٠١».
 * بترجع `Text` عادي (مش LtrText) عشان ترتيب العربي مايتقلبش، والأرقام عربية
 * من `arNum` اللي في `ui/pkg-a/Shared.kt` (الدالة المعتمدة في المشروع).
 */
fun bdate(iso: String): String {
    val day = iso.substringBefore('T', "")
    val time = iso.substringAfter('T', "").take(5)
    if (day.length < 10) return if (time.isEmpty()) "" else arNum(time.substringBefore(':').toIntOrNull() ?: 0) + ":" + arNum(time.substringAfter(':').take(2).toIntOrNull() ?: 0)
    val y = day.substring(0, 4).toIntOrNull() ?: 0
    val m = day.substring(5, 7).toIntOrNull() ?: 0
    val d = day.substring(8, 10).toIntOrNull() ?: 0
    val months = listOf("يناير","فبراير","مارس","أبريل","مايو","يونيو","يوليو","أغسطس","سبتمبر","أكتوبر","نوفمبر","ديسمبر")
    val datePart = arNum(d) + " " + months.getOrElse(m - 1) { "" } + " " + arNum(y)
    val timePart = if (time.length == 5) {
        " · " + arNum(time.substringBefore(':').toIntOrNull() ?: 0) + ":" + arNum(time.substringAfter(':').toIntOrNull() ?: 0)
    } else ""
    return datePart + timePart
}
