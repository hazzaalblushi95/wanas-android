package app.wanas.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wanas.data.PremiumUi
import app.wanas.ui.icons.WanasIcons

private val GOLD_SOFT = Color(0x14F2C85B)
private val GOLD_LINE = Color(0x40F2C85B)

/** أيقونة مرسومة بالاسم، أو لا حاجة (نستخدم أيقونة بديلة لو الاسم مش موجود). */
@Composable
fun DrawnIconArt(name: String, size: Int = 22, modifier: Modifier = Modifier) {
    val res = WanasIcons.art(name) ?: WanasIcons.art("sparkle") ?: return
    Image(
        painter = painterResource(res),
        contentDescription = "أيقونة " + name,
        modifier = modifier.size(size.dp).testTag("drawn-icon"),
    )
}

/** عنوان قسم بأيقونة مرسومة في بلاطة مدوّرة — نفس `SectionTitle`. */
@Composable
fun SectionTitle(icon: String, title: String, modifier: Modifier = Modifier) {
    val c = LocalWanasColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 2.dp)
            .testTag("section-title")
            .semantics { contentDescription = title },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(PremiumUi.TILE.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(c.surface2)
                .border(1.dp, c.border, RoundedCornerShape(12.dp))
                .testTag("section-tile"),
            contentAlignment = Alignment.Center,
        ) {
            DrawnIconArt(name = PremiumUi.artFor(icon) ?: icon, size = 22)
        }
        Text(
            title,
            color = c.text,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Right,
            modifier = Modifier.testTag("section-title-text"),
        )
    }
}

/** بلاطة أيقونة كبيرة بهالة ذهبية خفيفة — نفس `HeroTile`. */
@Composable
fun HeroTile(icon: String, size: Int = PremiumUi.HERO, modifier: Modifier = Modifier) {
    val side = PremiumUi.safeSize(PremiumUi.heroTileSize(size), PremiumUi.heroTileSize(PremiumUi.HERO))
    val radius = PremiumUi.heroRadius(PremiumUi.safeSize(size, PremiumUi.HERO))
    Box(
        modifier = modifier
            .size(side.dp)
            .clip(RoundedCornerShape(radius.dp))
            .background(GOLD_SOFT)
            .border(1.dp, GOLD_LINE, RoundedCornerShape(radius.dp))
            .testTag("hero-tile"),
        contentAlignment = Alignment.Center,
    ) {
        DrawnIconArt(name = PremiumUi.artFor(icon) ?: icon, size = PremiumUi.safeSize(size, PremiumUi.HERO))
    }
}

/** حالة فاضية: أيقونة مرسومة كبيرة + نص — نفس `EmptyState`. */
@Composable
fun EmptyState(icon: String, text: String, modifier: Modifier = Modifier) {
    val c = LocalWanasColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 28.dp)
            .testTag("empty-state")
            .semantics { contentDescription = text },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(PremiumUi.EMPTY_TILE.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(c.surface)
                .border(1.dp, c.border, RoundedCornerShape(28.dp))
                .testTag("empty-tile"),
            contentAlignment = Alignment.Center,
        ) {
            DrawnIconArt(name = icon, size = PremiumUi.EMPTY_ICON)
        }
        Text(
            text,
            color = c.muted,
            fontSize = 12.5.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
            modifier = Modifier.testTag("empty-text"),
        )
    }
}
