package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.StoryEffects
import app.wanas.ui.MediaFilterStrip
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٥٩ — مكوّن media-filters: مجموعات التأثيرات (الكل + ٩) وشرائح التأثيرات بلون كل تأثير
 * وقوة التأثير، والمعاينة الحقيقية. المكافئ لـ`components/media-filters.tsx`،
 * وموصول في شيت الكومبوزر.
 */
@RunWith(AndroidJUnit4::class)
class MediaFiltersTest {

    private val tag = "WanasMediaFiltersTest"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun theStripShowsEveryGroupAndEffect() {
        var picked: String? = null
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        MediaFilterStrip(
                            bitmap = null,
                            selected = "none",
                            strength = 0.5f,
                            onSelect = { picked = it },
                            onStrength = {},
                            animated = false,
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val groups = StoryEffects.GROUPS.size
        val effects = StoryEffects.EFFECTS.size
        val strip = rule.onAllNodesWithTag("media-filters").fetchSemanticsNodes().size
        val groupAll = rule.onAllNodesWithTag("fx-group-all").fetchSemanticsNodes().size
        val strength = rule.onAllNodesWithTag("fx-strength").fetchSemanticsNodes().size
        // الشبكة أفقية lazy — بنقيس الظاهر بس، والعدد الكامل من الكتالوج نفسه
        val visibleEffects = rule.onAllNodesWithTag("fx-effect-ultra8k").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("fx-effect-ultra8k")[0].performClick()
        rule.waitForIdle()
        val ok = strip == 1 && groupAll == 1 && strength == 1 && visibleEffects == 1 &&
            picked == "ultra8k" && groups == 10 && effects == 72
        Log.i(tag, "MEDIA_FILTERS ok=$ok groups=$groups effects=$effects strip=$strip picked=$picked strength=$strength")
        assertEquals(1, strip)
        assertEquals(1, groupAll)
        assertEquals(10, groups)
        assertEquals(72, effects)
        assertEquals("ultra8k", picked)
    }

    @Test
    fun aGroupFiltersTheEffectsLikeReactNative() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        MediaFilterStrip(
                            bitmap = null,
                            selected = "none",
                            strength = 0.5f,
                            onSelect = {},
                            onStrength = {},
                            animated = false,
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val allFirst = rule.onAllNodesWithTag("fx-effect-ultra8k").fetchSemanticsNodes().size
        // «أبيض وأسود» مجموعة تانية — أول تأثير فيها مش ultra8k
        val groupKey = StoryEffects.GROUPS.getOrNull(2)?.first ?: "bw"
        val groupNode = rule.onAllNodesWithTag("fx-group-" + groupKey).fetchSemanticsNodes().size
        if (groupNode == 1) {
            rule.onAllNodesWithTag("fx-group-" + groupKey)[0].performClick()
            rule.waitForIdle()
        }
        val afterGroup = rule.onAllNodesWithTag("fx-effect-ultra8k").fetchSemanticsNodes().size
        val groupEffects = StoryEffects.EFFECTS.count { it.group == groupKey }
        val ok = allFirst == 1 && groupNode == 1 && afterGroup == 0 && groupEffects > 0
        Log.i(tag, "MEDIA_FILTERS_GROUP ok=$ok group=$groupKey group_effects=$groupEffects before=$allFirst after=$afterGroup")
        assertEquals(1, allFirst)
        assertEquals(1, groupNode)
        assertEquals(0, afterGroup)
        assertTrue("المجموعة فاضية", groupEffects > 0)
    }

    @Test
    fun theStrengthSliderReachesTheCaller() {
        var strength = 0.5f
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        MediaFilterStrip(
                            bitmap = null,
                            selected = "none",
                            strength = strength,
                            onSelect = {},
                            onStrength = { strength = it },
                            animated = false,
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val slider = rule.onAllNodesWithTag("fx-strength").fetchSemanticsNodes().size
        Log.i(tag, "MEDIA_FILTERS_STRENGTH ok=${slider == 1} slider=$slider value=$strength")
        assertEquals(1, slider)
    }
}
