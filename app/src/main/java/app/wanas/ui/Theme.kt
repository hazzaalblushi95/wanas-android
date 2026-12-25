package app.wanas.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.R

data class WanasColors(
    val background: Color,
    val surface: Color,
    val surface2: Color,
    val border: Color,
    val text: Color,
    val muted: Color,
    val gold: Color,
    val goldText: Color,
    val goldSoft: Color,
    val red: Color,
    val turquoise: Color,
    val pink: Color,
    val blue: Color,
    val green: Color,
    val orange: Color,
    val purple: Color,
)

val DarkWanas = WanasColors(
    background = Color(0xFF000000),
    surface = Color(0xFF121218),
    surface2 = Color(0xFF1C1C24),
    border = Color(0xFF2B2B35),
    text = Color(0xFFFFFFFF),
    muted = Color(0xFF9B9BA8),
    gold = Color(0xFFF2C85B),
    goldText = Color(0xFFF2C85B),
    goldSoft = Color(0xFF2B2616),
    red = Color(0xFFED5565),
    turquoise = Color(0xFF4FC3C7),
    pink = Color(0xFFF07BA8),
    blue = Color(0xFF5B8DEF),
    green = Color(0xFF6FD593),
    orange = Color(0xFFF0A152),
    purple = Color(0xFF9B6DE8),
)

val LightWanas = WanasColors(
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFF4F4F7),
    surface2 = Color(0xFFEAEAF0),
    border = Color(0xFFDCDCE4),
    text = Color(0xFF000000),
    muted = Color(0xFF4A4A55),
    gold = Color(0xFFF2C85B),
    goldText = Color(0xFF7A5700),
    goldSoft = Color(0xFFFBF1CC),
    red = Color(0xFFED5565),
    turquoise = Color(0xFF4FC3C7),
    pink = Color(0xFFF07BA8),
    blue = Color(0xFF5B8DEF),
    green = Color(0xFF6FD593),
    orange = Color(0xFFF0A152),
    purple = Color(0xFF9B6DE8),
)

val Cairo = FontFamily(
    Font(R.font.cairo_regular, FontWeight.W400),
    Font(R.font.cairo_medium, FontWeight.W500),
    Font(R.font.cairo_semibold, FontWeight.W600),
    Font(R.font.cairo_bold, FontWeight.W700),
    Font(R.font.cairo_extrabold, FontWeight.W800),
    Font(R.font.cairo_black, FontWeight.W900),
)

/** خط النصوص الدينية: تشكيل أوضح وحركات ملتصقة بحروفها. */
val Amiri = FontFamily(
    Font(R.font.amiri_regular, FontWeight.W400),
    Font(R.font.amiri_bold, FontWeight.W700),
)

/** وضع الثيم المشترك: بيتغيّر من الإعدادات وبيأثر على الشل كله فورًا. */
object ThemeMode {
    private val state = androidx.compose.runtime.mutableStateOf("system")
    var value: String
        get() = state.value
        set(v) {
            state.value = v
        }
}

val WanasTypography = Typography(
    displaySmall = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.W900, fontSize = 26.sp),
    titleLarge = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.W700, fontSize = 22.sp),
    bodyLarge = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.W400, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.W400, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.W400, fontSize = 12.sp),
    labelLarge = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.W600, fontSize = 13.sp),
    labelMedium = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.W700, fontSize = 15.sp),
    labelSmall = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.W400, fontSize = 10.sp),
)

val WanasShapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

val LocalWanasColors = staticCompositionLocalOf { DarkWanas }

@Composable
fun WanasTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val c = if (darkTheme) DarkWanas else LightWanas
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = c.gold, onPrimary = Color(0xFF000000),
            background = c.background, onBackground = c.text,
            surface = c.surface, onSurface = c.text,
            surfaceVariant = c.surface2, onSurfaceVariant = c.muted,
            error = c.red, outline = c.border,
        )
    } else {
        lightColorScheme(
            primary = c.gold, onPrimary = Color(0xFF000000),
            background = c.background, onBackground = c.text,
            surface = c.surface, onSurface = c.text,
            surfaceVariant = c.surface2, onSurfaceVariant = c.muted,
            error = c.red, outline = c.border,
        )
    }
    CompositionLocalProvider(LocalWanasColors provides c) {
        MaterialTheme(colorScheme = scheme, typography = WanasTypography, shapes = WanasShapes, content = content)
    }
}
