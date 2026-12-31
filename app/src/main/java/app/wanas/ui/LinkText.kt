package app.wanas.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import app.wanas.data.Links

/**
 * بند ٥٤ (مكوّن link-text) — نفس `rn/components/link-text.tsx`:
 * رابط في نص (تعليق/رسالة/منشور): http(s) و www و wanas://، بيتفتح بالضغطة.
 */
val URL_RE = Regex(
    """((?:https?://|wanas://|www\.)[^\s<>"'()،؛]+[^\s<>"'()،؛.,!?:;])""",
    RegexOption.IGNORE_CASE,
)

/** نتيجة فتح الرابط — مفصولة عن الفتح نفسه عشان الاختبار يقيسها من غير ما يفتح حاجة. */
sealed interface LinkTarget {
    data class Route(val path: String) : LinkTarget
    data class External(val url: String) : LinkTarget
}

/** نفس `openAnyLink` في RN: www تتحوّل https، وwanas:// وروابط ويب ونس بتروح راوت داخلي، والباقي برّه. */
fun resolveLink(raw: String): LinkTarget {
    var url = raw.trim()
    if (url.startsWith("www.", ignoreCase = true)) url = "https://$url"
    if (url.startsWith("wanas://", ignoreCase = true)) {
        return LinkTarget.Route("/" + url.substring("wanas://".length).trimStart('/'))
    }
    if (url.startsWith(Links.WEB_BASE)) {
        val p = try {
            Uri.parse(url).getQueryParameter("p")
        } catch (e: Exception) {
            null
        }
        if (!p.isNullOrBlank()) return LinkTarget.Route(if (p.startsWith("/")) p else "/$p")
    }
    return LinkTarget.External(url)
}

fun openAnyLink(context: Context, raw: String) {
    when (val t = resolveLink(raw)) {
        is LinkTarget.Route -> {
            val open = Nav.open
            if (open == null) {
                android.util.Log.w("WanasLinks", "no route handler for ${t.path}")
            } else {
                open(t.path)
            }
        }
        is LinkTarget.External -> try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(t.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (e: Exception) {
            android.util.Log.w("WanasLinks", "open failed: ${e.message}")
        }
    }
}

/** النص بأجزاء: الروابط ملوّنة ومسطّرة وبتتفتح بالضغطة، والباقي زي ما هو. */
@Composable
fun LinkifyText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color? = null,
    maxLines: Int = Int.MAX_VALUE,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
) {
    val c = LocalWanasColors.current
    val context = LocalContext.current
    val linkStyles = TextLinkStyles(
        style = SpanStyle(color = c.goldText, textDecoration = TextDecoration.Underline),
    )
    val annotated = remember(text, c.goldText) {
        buildAnnotatedString {
            var last = 0
            for (m in URL_RE.findAll(text)) {
                if (m.range.first > last) append(text.substring(last, m.range.first))
                val value = m.value
                withLink(
                    LinkAnnotation.Url(
                        url = value,
                        styles = linkStyles,
                        linkInteractionListener = LinkInteractionListener { openAnyLink(context, value) },
                    ),
                ) { append(value) }
                last = m.range.last + 1
            }
            if (last < text.length) append(text.substring(last))
        }
    }
    Text(
        text = annotated,
        modifier = modifier,
        style = style,
        color = color ?: c.text,
        maxLines = maxLines,
        onTextLayout = { r -> onTextLayout?.invoke(r) },
    )
}

/** نسخة نصية للاختبار: الأجزاء اللي هتتعرض كروابط. */
fun linkParts(text: String): List<String> = URL_RE.findAll(text).map { it.value }.toList()

/** النص كـAnnotatedString من غير كومبوزيشن (للاختبار). */
fun linkified(text: String, linkStyle: SpanStyle): AnnotatedString = buildAnnotatedString {
    var last = 0
    for (m in URL_RE.findAll(text)) {
        if (m.range.first > last) append(text.substring(last, m.range.first))
        withLink(LinkAnnotation.Url(m.value, TextLinkStyles(style = linkStyle))) { append(m.value) }
        last = m.range.last + 1
    }
    if (last < text.length) append(text.substring(last))
}
