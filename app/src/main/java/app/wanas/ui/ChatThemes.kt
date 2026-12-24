package app.wanas.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * ثيمات الونسة — نفس الخمسة اللي في التطبيق الحالي (lib/chat-themes.ts).
 * القاعدة: مفيش تغيير في ترتيب التبويبات ولا في الهيدر — الألوان والأسطح بس.
 */
enum class ChatPattern { Waves, Dots, Arabesque, None }

data class ChatTheme(
    val id: String,
    val name: String,
    val hint: String,
    val dark: Boolean,
    val bg: Color,
    val bgGradient: List<Color>? = null,
    val surface: Color,
    val surface2: Color,
    val border: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val accentText: Color,
    val accentSoft: Color,
    val bubbleIn: Color,
    val bubbleInText: Color,
    val bubbleOut: Color,
    val bubbleOutGradient: List<Color>? = null,
    val bubbleOutText: Color,
    val inputBg: Color,
    val pattern: ChatPattern,
    val radius: Int,
    val outline: Float,
) {
    /**
     * لون علامة «مقروءة» — لازم يبان على فقاعة الصادر.
     * لو لون الثيم الأساسي تباينه أقل من 3:1 مع الفقاعة، بنستخدم لون نص الفقاعة.
     */
    val tickRead: Color
        get() = if (contrastRatio(accent, bubbleOut) >= 3.0) accent else bubbleOutText

    /** لون علامة «مرسلة» و«مسلّمة» — نص الفقاعة نفسه بدرجة أهدى */
    val tickMuted: Color
        get() = bubbleOutText.copy(alpha = 0.75f)
}

/** سطوع نسبي حسب WCAG */
private fun relLum(c: Color): Double {
    fun ch(v: Float): Double {
        val d = v.toDouble()
        return if (d <= 0.03928) d / 12.92 else Math.pow((d + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * ch(c.red) + 0.7152 * ch(c.green) + 0.0722 * ch(c.blue)
}

/** نسبة التباين بين لونين (1:1 إلى 21:1) */
fun contrastRatio(a: Color, b: Color): Double {
    val la = relLum(a)
    val lb = relLum(b)
    val hi = if (la > lb) la else lb
    val lo = if (la > lb) lb else la
    return (hi + 0.05) / (lo + 0.05)
}

private fun hex(v: String): Color = Color(android.graphics.Color.parseColor(v))

private fun rgba(r: Int, g: Int, b: Int, a: Float): Color =
    Color(red = r / 255f, green = g / 255f, blue = b / 255f, alpha = a)

val ChatThemeGold = ChatTheme(
    id = "gold",
    name = "ونس الذهبي",
    hint = "الافتراضي — أسود وذهبي",
    dark = true,
    bg = hex("#000000"),
    surface = hex("#121218"),
    surface2 = hex("#1B1B22"),
    border = hex("#2B2B35"),
    text = hex("#FFFFFF"),
    muted = hex("#9B9BA8"),
    accent = hex("#F2C85B"),
    accentText = hex("#141414"),
    accentSoft = hex("#2B2616"),
    bubbleIn = hex("#17171D"),
    bubbleInText = hex("#F2F2F5"),
    bubbleOut = hex("#F2C85B"),
    bubbleOutGradient = listOf(hex("#F7DA84"), hex("#E9B93F")),
    bubbleOutText = hex("#141414"),
    inputBg = hex("#1B1B22"),
    pattern = ChatPattern.Waves,
    radius = 20,
    outline = 0f,
)

val ChatThemePaper = ChatTheme(
    id = "paper",
    name = "ورقي فاتح",
    hint = "هدوء وطابع مجلات",
    dark = false,
    bg = hex("#F1EDE3"),
    surface = hex("#FFFDF7"),
    surface2 = hex("#E6DFD0"),
    border = hex("#D9D1C0"),
    text = hex("#2A2620"),
    muted = hex("#8A8378"),
    accent = hex("#2F5D4B"),
    accentText = hex("#F4F7F4"),
    accentSoft = hex("#EFE9DC"),
    bubbleIn = hex("#FFFDF7"),
    bubbleInText = hex("#2A2620"),
    bubbleOut = hex("#2F5D4B"),
    bubbleOutText = hex("#F4F7F4"),
    inputBg = hex("#FFFDF7"),
    pattern = ChatPattern.None,
    radius = 18,
    outline = 0f,
)

val ChatThemeAurora = ChatTheme(
    id = "aurora",
    name = "أورورا زجاجي",
    hint = "ألوان متدرجة وطبقات شفافة",
    dark = true,
    bg = hex("#2A1A4F"),
    bgGradient = listOf(hex("#3A1F6B"), hex("#5B2A6B"), hex("#1D3F5C")),
    surface = rgba(255, 255, 255, 0.10f),
    surface2 = rgba(255, 255, 255, 0.16f),
    border = rgba(255, 255, 255, 0.18f),
    text = hex("#FFFFFF"),
    muted = rgba(255, 255, 255, 0.72f),
    accent = hex("#FFFFFF"),
    accentText = hex("#2B1B4D"),
    accentSoft = rgba(255, 255, 255, 0.16f),
    bubbleIn = rgba(255, 255, 255, 0.16f),
    bubbleInText = hex("#FFFFFF"),
    bubbleOut = hex("#6D5CE0"),
    bubbleOutGradient = listOf(hex("#C86AD0"), hex("#6D5CE0")),
    bubbleOutText = hex("#FFFFFF"),
    inputBg = rgba(255, 255, 255, 0.16f),
    pattern = ChatPattern.Dots,
    radius = 20,
    outline = 0f,
)

val ChatThemeBold = ChatTheme(
    id = "bold",
    name = "جريء ومرح",
    hint = "حدود سميكة وألوان صريحة",
    dark = false,
    bg = hex("#F7F1DC"),
    surface = hex("#FFFFFF"),
    surface2 = hex("#FDF3D8"),
    border = hex("#17140F"),
    text = hex("#17140F"),
    muted = hex("#6B6555"),
    accent = hex("#F0C24A"),
    accentText = hex("#17140F"),
    accentSoft = hex("#FDF3D8"),
    bubbleIn = hex("#FFFFFF"),
    bubbleInText = hex("#17140F"),
    bubbleOut = hex("#EF8FC0"),
    bubbleOutText = hex("#17140F"),
    inputBg = hex("#FFFFFF"),
    pattern = ChatPattern.None,
    radius = 18,
    outline = 2.5f,
)

val ChatThemeEmerald = ChatTheme(
    id = "emerald",
    name = "زخرفة زمردية",
    hint = "أخضر ونحاسي بهوية عربية",
    dark = true,
    bg = hex("#0B2B24"),
    surface = hex("#123A30"),
    surface2 = hex("#164236"),
    border = rgba(217, 163, 74, 0.35f),
    text = hex("#F1E7CF"),
    muted = hex("#9FB3A8"),
    accent = hex("#D9A34A"),
    accentText = hex("#0B2B24"),
    accentSoft = hex("#164236"),
    bubbleIn = hex("#123A30"),
    bubbleInText = hex("#F1E7CF"),
    bubbleOut = hex("#F1E7CF"),
    bubbleOutText = hex("#0B2B24"),
    inputBg = hex("#123A30"),
    pattern = ChatPattern.Arabesque,
    radius = 16,
    outline = 0f,
)

val ChatThemeOrder = listOf(ChatThemeGold, ChatThemePaper, ChatThemeAurora, ChatThemeBold, ChatThemeEmerald)
val DefaultChatTheme = ChatThemeGold

fun chatThemeById(id: String?): ChatTheme = ChatThemeOrder.firstOrNull { it.id == id } ?: DefaultChatTheme

val LocalChatTheme = staticCompositionLocalOf { DefaultChatTheme }

/** تخزين محلي لاختيار الثيم — يفضل محفوظ بعد قفل التطبيق. */
object ChatThemeStore {
    private const val PREFS = "wanas_chat_theme"
    private const val KEY = "id"

    fun load(context: Context): ChatTheme {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        return chatThemeById(raw)
    }

    fun save(context: Context, theme: ChatTheme) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, theme.id).apply()
    }
}

/** نقش خلفية المحادثة (موج / نقط / أرابيسك) */
@Composable
fun ChatPatternBackground(theme: ChatTheme, modifier: Modifier = Modifier) {
    if (theme.pattern == ChatPattern.None) return
    val line = theme.accent.copy(alpha = if (theme.dark) 0.10f else 0.14f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (theme.pattern) {
            ChatPattern.Waves -> {
                val step = 46f
                var y = 0f
                while (y < h) {
                    val path = androidx.compose.ui.graphics.Path()
                    path.moveTo(0f, y)
                    var x = 0f
                    val amp = 7f
                    val seg = 40f
                    while (x < w) {
                        path.quadraticTo(x + seg / 2, y - amp, x + seg, y)
                        x += seg
                    }
                    drawPath(path, line, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f))
                    y += step
                }
            }
            ChatPattern.Dots -> {
                val step = 34f
                var y = step / 2
                var row = 0
                while (y < h) {
                    var x = if (row % 2 == 0) step / 2 else step
                    while (x < w) {
                        drawCircle(line, radius = 3.2f, center = Offset(x, y))
                        x += step
                    }
                    y += step
                    row++
                }
            }
            ChatPattern.Arabesque -> {
                val step = 56f
                var y = step / 2
                while (y < h) {
                    var x = step / 2
                    while (x < w) {
                        drawCircle(line, radius = 15f, center = Offset(x, y), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6f))
                        drawCircle(line, radius = 4f, center = Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }
            ChatPattern.None -> Unit
        }
    }
}

/** خلفية الثيم: تدرّج لو موجود، وإلا لون واحد + النقش */
@Composable
fun ChatThemeSurface(theme: ChatTheme, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val grad = theme.bgGradient
    Box(modifier = modifier.background(if (grad != null) Brush.linearGradient(grad) else Brush.linearGradient(listOf(theme.bg, theme.bg)))) {
        ChatPatternBackground(theme, Modifier.fillMaxSize())
        content()
    }
}

/** منتقي الثيمات — خمس كروت، كل واحد بمعاينة ألوانه */
@Composable
fun ChatThemePicker(current: ChatTheme, onPick: (ChatTheme) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics { contentDescription = "منتقي ثيمات الونسة" },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("ثيم الونسة", style = MaterialTheme.typography.titleMedium, color = LocalWanasColors.current.text)
        Text(
            "الألوان والأسطح بس — التبويبات والهيدر زي ما هما.",
            style = MaterialTheme.typography.bodySmall,
            color = LocalWanasColors.current.muted,
        )
        ChatThemeOrder.forEach { t ->
            val picked = t.id == current.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(t.bg)
                    .border(
                        width = if (picked) 2.dp else 1.dp,
                        color = if (picked) t.accent else t.border,
                        shape = RoundedCornerShape(16.dp),
                    )
                    .clickable { onPick(t) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .semantics { contentDescription = "ثيم " + t.name },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(18.dp).clip(CircleShape).background(t.bubbleOut))
                    Box(Modifier.size(18.dp).clip(CircleShape).background(t.bubbleIn).border(1.dp, t.border, CircleShape))
                    Box(Modifier.size(18.dp).clip(CircleShape).background(t.accent))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        t.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = t.text,
                        fontWeight = if (picked) FontWeight.Bold else FontWeight.Normal,
                    )
                    Text(t.hint, style = MaterialTheme.typography.bodySmall, color = t.muted, fontSize = 11.sp)
                }
                if (picked) {
                    Text("\u2713", color = t.accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}
