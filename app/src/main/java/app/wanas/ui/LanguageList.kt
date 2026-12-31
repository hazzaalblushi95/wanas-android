package app.wanas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.LanguageOrder
import app.wanas.ui.icons.IonIcon
import java.util.Locale

/**
 * بند ٥١ (مكوّن language-list) — نفس `rn/components/language-list.tsx`:
 * بحث فوق، صف لكل لغة (الاسم الأصلي + اسم صغير بلغة الواجهة)، وعلامة ✓ على المختارة.
 */
data class LangItem(val code: String, val label: String, val native: String)

/** الاسم بلغة الواجهة زي `nameIn` في RN، ولو مش متاح بنرجع للاسم العربي. */
fun nameIn(code: String, uiLang: String, fallback: String): String {
    return try {
        val n = Locale.forLanguageTag(code).getDisplayLanguage(Locale.forLanguageTag(uiLang))
        if (n.isNotBlank() && n != code) n else fallback
    } catch (e: Exception) {
        fallback
    }
}

fun sortBySpeakers(items: List<LangItem>): List<LangItem> = items.sortedBy { LanguageOrder.rank(it.code) }

@Composable
fun LanguageList(
    items: List<LangItem>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    uiLang: String = LangMode.code,
    extraTop: List<LangItem> = emptyList(),
    partial: (String) -> Boolean = { false },
) {
    val c = LocalWanasColors.current
    var q by remember { mutableStateOf("") }
    val rows = remember(items, extraTop, q) {
        val all = extraTop + sortBySpeakers(items)
        val n = q.trim().lowercase()
        if (n.isEmpty()) all else all.filter {
            it.native.lowercase().contains(n) || it.label.contains(n) ||
                it.code.lowercase() == n || nameIn(it.code, "en", "").lowercase().contains(n)
        }
    }
    Column(modifier.fillMaxWidth()) {
        BasicTextField(
            value = q,
            onValueChange = { q = it },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text, fontSize = 15.sp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(c.surface)
                .border(1.dp, c.border, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .semantics { contentDescription = "دوّر على لغة…" }
                .testTag("language-search"),
            decorationBox = { inner ->
                Box {
                    if (q.isEmpty()) Text("دوّر على لغة…", color = c.muted, fontSize = 15.sp)
                    inner()
                }
            },
        )
        if (rows.isEmpty()) {
            Text(
                "مفيش لغة بالاسم ده.",
                color = c.muted,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp).testTag("language-empty"),
            )
        } else {
            // قايمة عادية مش Lazy: الشاشة الأب بتسكرول، والقايمة ٦٣ لغة بالكتير
            Column(Modifier.fillMaxWidth().testTag("language-list")) {
                rows.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(item.code) }
                            .padding(horizontal = 18.dp, vertical = 13.dp)
                            .semantics { contentDescription = "لغة " + item.native }
                            .testTag("language-" + item.code),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(Modifier.width(24.dp)) {
                            if (selected == item.code) {
                                IonIcon(
                                    name = "checkmark-circle",
                                    tint = c.goldText,
                                    size = 22.dp,
                                    contentDescription = null,
                                    modifier = Modifier.testTag("language-check-" + item.code),
                                )
                            }
                        }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text(item.native, color = c.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                nameIn(item.code, uiLang, item.label) + if (partial(item.code)) " · ترجمة جزئية" else "",
                                color = c.muted,
                                fontSize = 12.sp,
                            )
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
                }
            }
        }
    }
}
