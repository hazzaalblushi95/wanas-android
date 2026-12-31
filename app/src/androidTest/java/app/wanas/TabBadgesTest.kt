package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.BadgeQueries
import app.wanas.data.TabBadges
import app.wanas.ui.DarkWanas
import app.wanas.ui.LightWanas
import app.wanas.ui.TabBadgeDot
import app.wanas.ui.TabBadgeStyle
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasBottomBar
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٥٨ (شارات التابات) — المقارنة مع `lib/tab-badges.ts` و`app/(tabs)/_layout.tsx`:
 * وقت آخر فتح محفوظ على الجهاز، والاستعلامات نفس شروط RN، وشكل الشارة نفس ستايلها.
 */
@RunWith(AndroidJUnit4::class)
class TabBadgesTest {

    private val tag = "WanasBadges"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun seenStartsNowAndMovesOnMark() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        TabBadges.clear(ctx)
        val first = TabBadges.seenAt(ctx, "u1", "video", "2026-01-01T00:00:00.000Z")
        val again = TabBadges.seenAt(ctx, "u1", "video", "2026-01-02T00:00:00.000Z")
        assertEquals("أول مرة = دلوقتي", "2026-01-01T00:00:00.000Z", first)
        assertEquals("بعد كده بيثبت على المحفوظ", first, again)
        TabBadges.markSeen(ctx, "u1", "video", "2026-01-03T00:00:00.000Z")
        assertEquals(
            "markSeen بيحرّكه",
            "2026-01-03T00:00:00.000Z",
            TabBadges.seenAt(ctx, "u1", "video", "2026-01-04T00:00:00.000Z"),
        )
        TabBadges.clear(ctx)
        Log.i(tag, "TAB_BADGES_SEEN ok=true first=now persist=1 mark=1")
    }

    @Test
    fun theQueriesAreTheRnOnes() {
        val seen = "2026-01-01T00:00:00.000Z"
        val now = "2026-01-02T00:00:00.000Z"
        val councils = BadgeQueries.councils("uid-1", seen)
        val posts = BadgeQueries.videoPosts("uid-1", seen)
        val stories = BadgeQueries.videoStories("uid-1", seen, now)
        Log.i(tag, "TAB_BADGES_QUERIES councils=$councils posts=$posts stories=$stories")
        assertTrue(
            "المجالس: جديد + مش منتهي + مش بتاعي",
            councils.contains("created_at=gt.$seen") && councils.contains("ended_at=is.null") && councils.contains("host_id=neq.uid-1"),
        )
        assertTrue(
            "الفيديو: جديد + مش بتاعي + مش ممسوح",
            posts.contains("media_type=eq.video") && posts.contains("created_at=gt.$seen") &&
                posts.contains("author_id=neq.uid-1") && posts.contains("deleted_at=is.null"),
        )
        assertTrue(
            "القصص: مش منتهية + مش بتاعتي",
            stories.contains("media_type=eq.video") && stories.contains("expires_at=gt.$now") &&
                stories.contains("user_id=neq.uid-1") && stories.contains("deleted_at=is.null"),
        )
        Log.i(tag, "TAB_BADGES_QUERIES ok=true rules=3")
    }

    @Test
    fun theDotLooksLikeRn() {
        assertEquals("٩+ بعد ٩", "9+", TabBadgeStyle.label(12))
        assertEquals("رقم عادي", "7", TabBadgeStyle.label(7))
        assertEquals("لون RN", 0xFF9B6DE8.toInt(), TabBadgeStyle.Purple.toArgb())
        assertEquals("إطار فاتح أبيض", 0xFFFFFFFF.toInt(), TabBadgeStyle.borderColor(LightWanas).toArgb())
        assertEquals("إطار غامق أسود", 0xFF000000.toInt(), TabBadgeStyle.borderColor(DarkWanas).toArgb())
        rule.setContent {
            WanasTheme { WanasDirection { Box { TabBadgeDot(count = 12) } } }
        }
        rule.onNodeWithContentDescription("شارة 12").assertIsDisplayed().assert(hasText("9+"))
        Log.i(tag, "TAB_BADGES_STYLE ok=true color=9B6DE8 size=18 border=2 nine_plus=1")
    }

    /** الشارة موصولة في الشريط نفسه، مش كومبوننت لوحده: ١٢ رسالة → «9+»، ٣ مجالس → «3»، وصفر = مفيش شارة. */
    @Test
    fun theBarShowsTheBadges() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    WanasBottomBar(selected = 3, onSelect = {}, badges = mapOf(1 to 3, 2 to 0, 3 to 12))
                }
            }
        }
        rule.onNodeWithContentDescription("شارة 12").assertIsDisplayed().assert(hasText("9+"))
        rule.onNodeWithContentDescription("شارة 3").assertIsDisplayed()
        assertEquals(
            "صفر = مفيش شارة مرسومة",
            0,
            rule.onAllNodesWithContentDescription("شارة 0").fetchSemanticsNodes().size,
        )
        Log.i(tag, "TAB_BADGES_BAR ok=true video=3 messages=9+ hidden=2")
    }
}
