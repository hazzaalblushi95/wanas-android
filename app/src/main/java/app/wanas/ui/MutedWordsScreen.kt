package app.wanas.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.MutedWords

/**
 * بند ٢٨٧ — كلمات مكتومة، نفس muted-words.tsx:
 * بتتخزن على الجهاز بس، وأي منشور فيها بيتخفي من الرئيسية عندك لوحدك.
 */
@Composable
fun MutedWordsScreen(onBack: () -> Unit) {
    val c = LocalWanasColors.current
    val ctx = LocalContext.current
    var words by remember { mutableStateOf(MutedWords.load(ctx)) }
    var draft by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().background(c.background)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "‹ رجوع",
                style = MaterialTheme.typography.bodyMedium,
                color = c.muted,
                modifier = Modifier.clickable { onBack() }.semantics { contentDescription = "رجوع" },
            )
            Spacer(Modifier.width(12.dp))
            Text("كلمات مكتومة", style = MaterialTheme.typography.titleMedium, color = c.text)
        }
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "أي منشور فيه الكلمات دي بيتخفي من الرئيسية عندك بس. الكلمات محفوظة على جهازك ومش بتترفع للسيرفر.",
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .weight(1f)
                        .background(c.surface, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    if (draft.isEmpty()) {
                        Text("اكتب كلمة تكتمها", style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { if (it.length <= 40) draft = it },
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = c.text),
                        cursorBrush = SolidColor(c.gold),
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "كلمة مكتومة" },
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .background(c.gold, RoundedCornerShape(999.dp))
                        .clickable {
                            if (draft.trim().isNotEmpty()) {
                                words = MutedWords.add(ctx, draft)
                                draft = ""
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .semantics { contentDescription = "أضف كلمة" },
                ) {
                    Text("أضف", style = MaterialTheme.typography.labelLarge, color = Color(0xFF000000))
                }
            }
            if (words.isEmpty()) {
                Text("مفيش كلمات مكتومة.", style = MaterialTheme.typography.bodySmall, color = c.muted)
            } else {
                Text(
                    "المكتوم (" + words.size + " من " + 60 + ")",
                    style = MaterialTheme.typography.labelLarge,
                    color = c.muted,
                )
                words.forEach { w ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(c.surface, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(w, style = MaterialTheme.typography.bodyMedium, color = c.text, modifier = Modifier.weight(1f))
                        Text(
                            "شيل",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.muted,
                            modifier = Modifier
                                .clickable { words = MutedWords.remove(ctx, w) }
                                .semantics { contentDescription = "شيل " + w },
                        )
                    }
                }
            }
        }
    }
}
