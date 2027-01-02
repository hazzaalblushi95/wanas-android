package app.wanas.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wanas.data.PrayerIcons
import app.wanas.ui.icons.WanasIcons

/**
 * بند ٧٩ — أيقونة وقت الصلاة بالرسمة المميزة، نفس `PrayerIcon` في RN:
 * `name` هو `prayer-fajr` … `prayer-isha`، والحجم ٢٠ افتراضيًا.
 */
@Composable
fun PrayerIcon(
    name: String?,
    size: Int = PrayerIcons.DEFAULT_SIZE,
    modifier: Modifier = Modifier,
) {
    val art = PrayerIcons.artName(name)
    val res = WanasIcons.art(art)
    if (res == null) return
    Image(
        painter = painterResource(res),
        contentDescription = PrayerIcons.description(name),
        modifier = modifier
            .size(PrayerIcons.size(size).dp)
            .testTag("prayer-icon")
            .semantics { contentDescription = PrayerIcons.description(name) },
    )
}
