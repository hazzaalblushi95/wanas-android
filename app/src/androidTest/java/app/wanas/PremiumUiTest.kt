package app.wanas

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import app.wanas.data.PremiumUi
import app.wanas.ui.EmptyState
import app.wanas.ui.HeroTile
import app.wanas.ui.SectionTitle
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** بند ٨٠ — لغة التصميم: عنوان قسم، بلاطة هيرو، أيقونة مرسومة، وحالة فاضية. */
class PremiumUiTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasPremium"

    @Test
    fun theIconMapAndTheSizesMatchReactNative() {
        val camera = PremiumUi.artFor("image-outline")
        val lock = PremiumUi.artFor("lock-closed-outline")
        val none = PremiumUi.artFor("something-random")
        val nullKey = PremiumUi.artFor(null)
        val drawn = PremiumUi.drawnSize(22)
        val hero = PremiumUi.heroTileSize(64)
        val radius = PremiumUi.heroRadius(64)
        val safe = PremiumUi.safeSize(0, 64)
        val entries = PremiumUi.ION_TO_ART.size
        val ok = camera == "camera" && lock == "lock" && none == null && nullKey == null &&
            drawn == 28 && hero == 78 && radius == 32.5f && safe == 64 && entries >= 45
        Log.i(tag, "PREMIUM_RULES ok=$ok camera=$camera lock=$lock drawn=$drawn hero=$hero radius=$radius entries=$entries")
        assertEquals("camera", camera)
        assertEquals("lock", lock)
        assertNull(none)
        assertEquals(28, drawn)
        assertEquals(78, hero)
        assertEquals(32.5f, radius)
    }

    @Test
    fun theSectionTitleDrawsTheTileAndTheTitle() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        SectionTitle(icon = "image-outline", title = "الصور")
                    }
                }
            }
        }
        rule.waitForIdle()
        val row = rule.onAllNodesWithTag("section-title").fetchSemanticsNodes().size
        val tile = rule.onAllNodesWithTag("section-tile", useUnmergedTree = true).fetchSemanticsNodes().size
        val icon = rule.onAllNodesWithTag("drawn-icon", useUnmergedTree = true).fetchSemanticsNodes().size
        val text = rule.onAllNodesWithTag("section-title-text", useUnmergedTree = true).fetchSemanticsNodes().size
        val ok = row == 1 && tile == 1 && icon == 1 && text == 1
        Log.i(tag, "PREMIUM_TITLE ok=$ok row=$row tile=$tile icon=$icon text=$text")
        assertEquals(1, row)
        assertEquals(1, tile)
        assertEquals(1, icon)
    }

    @Test
    fun theHeroTileCarriesTheGoldHalo() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        HeroTile(icon = "sparkles-outline", size = 64)
                    }
                }
            }
        }
        rule.waitForIdle()
        val tile = rule.onAllNodesWithTag("hero-tile").fetchSemanticsNodes().size
        val icon = rule.onAllNodesWithTag("drawn-icon", useUnmergedTree = true).fetchSemanticsNodes().size
        val ok = tile == 1 && icon == 1
        Log.i(tag, "PREMIUM_HERO ok=$ok tile=$tile icon=$icon")
        assertEquals(1, tile)
        assertEquals(1, icon)
    }

    @Test
    fun theEmptyStateShowsTheIconAndTheText() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        EmptyState(icon = "time-outline", text = "مفيش حاجة هنا")
                    }
                }
            }
        }
        rule.waitForIdle()
        val state = rule.onAllNodesWithTag("empty-state").fetchSemanticsNodes().size
        val tile = rule.onAllNodesWithTag("empty-tile", useUnmergedTree = true).fetchSemanticsNodes().size
        val text = rule.onAllNodesWithTag("empty-text", useUnmergedTree = true).fetchSemanticsNodes().size
        val ok = state == 1 && tile == 1 && text == 1
        Log.i(tag, "PREMIUM_EMPTY ok=$ok state=$state tile=$tile text=$text")
        assertEquals(1, state)
        assertEquals(1, text)
        assertTrue(ok)
    }
}
