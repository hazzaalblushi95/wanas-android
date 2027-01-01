package app.wanas.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.R
import kotlinx.coroutines.delay

/**
 * بند ٥٣ — مكوّن launch-splash: شاشة البداية المتحركة من دليل الهوية.
 * المكافئ لـ`components/launch-splash.tsx`: لوجو W + WANAS، فوقه «Built and programmed by»
 * وتحته اسم المبرمج. ١٫٨ ثانية على الأقل، وسقف ٣٫٥ ثانية لو الخط ما جاش،
 * وبعدها Fade ٢٨٠ مللي (أو اختفاء فوري لو المستخدم قافل الحركة). الدارك #000/#FFF واللايت #FFF/#000.
 */
const val SPLASH_MIN_MS = 1800L
const val SPLASH_CAP_MS = 3500L
const val SPLASH_FADE_MS = 280

fun splashBackground(dark: Boolean): Color = if (dark) Color(0xFF000000) else Color(0xFFFFFFFF)

fun splashForeground(dark: Boolean): Color = if (dark) Color(0xFFFFFFFF) else Color(0xFF000000)

/** قد إيه لسه نستنى قبل ما نبدأ الـFade — ١٫٨ ثانية من أول ظهور. */
fun splashWaitMs(elapsedMs: Long, minMs: Long = SPLASH_MIN_MS): Long = maxOf(0L, minMs - elapsedMs)

/** نشيل الشاشة دلوقتي؟ الخط جاهز → بعد ١٫٨ث · مش جاهز → عند السقف ٣٫٥ث · حركة مقفولة → على طول. */
fun splashShouldFade(
    elapsedMs: Long,
    fontsReady: Boolean,
    reducedMotion: Boolean,
    minMs: Long = SPLASH_MIN_MS,
    capMs: Long = SPLASH_CAP_MS,
): Boolean {
    if (reducedMotion) return true
    return if (fontsReady) elapsedMs >= minMs else elapsedMs >= capMs
}

@Composable
fun LaunchSplash(
    fontsReady: Boolean,
    dark: Boolean,
    reducedMotion: Boolean = false,
    onGone: () -> Unit = {},
    minMs: Long = SPLASH_MIN_MS,
    capMs: Long = SPLASH_CAP_MS,
    fadeMs: Int = SPLASH_FADE_MS,
    modifier: Modifier = Modifier,
) {
    var gone by remember { mutableStateOf(false) }
    val alpha = remember { Animatable(1f) }
    val startedAt = remember { System.currentTimeMillis() }

    LaunchedEffect(fontsReady, reducedMotion) {
        val elapsed = System.currentTimeMillis() - startedAt
        val wait = when {
            splashShouldFade(elapsed, fontsReady, reducedMotion, minMs, capMs) -> 0L
            fontsReady -> splashWaitMs(elapsed, minMs)
            else -> maxOf(0L, capMs - elapsed)
        }
        if (wait > 0) delay(wait)
        if (reducedMotion || fadeMs <= 0) {
            gone = true
        } else {
            alpha.animateTo(0f, animationSpec = tween(durationMillis = fadeMs))
            gone = true
        }
        onGone()
    }

    if (gone) return

    val fg = splashForeground(dark)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(splashBackground(dark))
            .alpha(alpha.value)
            .semantics { contentDescription = "شاشة البداية" }
            .testTag("launch-splash"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                LAUNCH_BUILT_BY,
                color = fg.copy(alpha = 0.7f),
                fontSize = 12.sp,
                modifier = Modifier.testTag("splash-built-by"),
            )
            Text(
                LAUNCH_AUTHOR,
                color = fg,
                fontSize = 13.sp,
                letterSpacing = 1.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("splash-author"),
            )
            Image(
                painter = painterResource(R.drawable.wanas_logo),
                contentDescription = "لوجو ونس",
                modifier = Modifier
                    .padding(vertical = 14.dp)
                    .size(120.dp)
                    .testTag("splash-logo"),
            )
            Text(
                LAUNCH_WORDMARK,
                color = fg,
                fontSize = 32.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.testTag("splash-wordmark"),
            )
        }
    }
}
