package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.Haptics
import app.wanas.sound.UiSounds
import app.wanas.ui.FEED_SKELETON_COUNT
import app.wanas.ui.FeedSkeleton
import app.wanas.ui.SEARCH_FIELD_ICON
import app.wanas.ui.SEARCH_FIELD_MIN_HEIGHT
import app.wanas.ui.SEARCH_FIELD_RADIUS
import app.wanas.ui.SKELETON_ALPHA_MAX
import app.wanas.ui.SKELETON_ALPHA_MIN
import app.wanas.ui.SKELETON_CARD_RADIUS
import app.wanas.ui.SKELETON_MEDIA_HEIGHT
import app.wanas.ui.SKELETON_PULSE_MS
import app.wanas.ui.SearchField
import app.wanas.ui.WanasBottomBar
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٤٤ (haptic-tab) · بند ٩٥ (search-field) · بند ١٠١ (skeleton) —
 * الفيكستشر `rn_small_components.json` مولّد بـ`scripts/gen_small_components_fixture.py`
 * من `rn/components/haptic-tab.tsx` · `search-field.tsx` · `skeleton.tsx`.
 */
@RunWith(AndroidJUnit4::class)
class SmallComponentsTest {

    private val tag = "WanasSmall"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @After
    fun reset() {
        Haptics.injected = null
    }

    private fun rn(): JSONObject = JSONObject(
        InstrumentationRegistry.getInstrumentation().context.assets
            .open("rn_small_components.json").bufferedReader().use { it.readText() },
    )

    @Test
    fun hapticTabLikeRn() {
        val rn = rn().getJSONObject("haptic_tab")
        assertEquals("صوت RN اسمه nav", "nav", rn.getString("sound"))
        assertEquals("اهتزاز خفيف", "Light", rn.getString("haptic"))
        var impacts = 0
        Haptics.injected = object : Haptics.Api {
            override fun tap() = Unit
            override fun select() = Unit
            override fun impact() { impacts++ }
        }
        UiSounds.played.clear()
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    WanasBottomBar(selected = 0, onSelect = {}, badges = emptyMap())
                }
            }
        }
        rule.onNodeWithTag("tab-3").performClick()
        rule.waitForIdle()
        assertTrue("فيه اهتزاز عند اللمس (impacts=$impacts)", impacts >= 1)
        assertTrue("صوت nav اتنادى", UiSounds.played.contains(UiSounds.Name.Nav))
        assertEquals("بعد كده صوت التاب", UiSounds.Name.Tab, UiSounds.lastPlayed)
        Log.i(tag, "HAPTIC_TAB ok=true nav=1 haptic=$impacts tab=1")
    }

    @Test
    fun searchFieldLikeRn() {
        val rn = rn().getJSONObject("search_field")
        assertEquals("ارتفاع زي RN", rn.getInt("min_height"), SEARCH_FIELD_MIN_HEIGHT)
        assertEquals("استدارة زي RN", rn.getInt("radius"), SEARCH_FIELD_RADIUS)
        assertEquals("حجم الأيقونة زي RN", rn.getInt("icon_size"), SEARCH_FIELD_ICON)
        var last: String? = null
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Column {
                        SearchField(value = "ونس", onValueChange = { last = it }, placeholder = "دوّر")
                    }
                }
            }
        }
        rule.onNodeWithTag("search-field-box").assertHeightIsAtLeast(44.dp)
        rule.onNodeWithContentDescription(rn.getString("clear_label")).performClick()
        rule.waitForIdle()
        assertEquals("المسح بيرجّع فاضي", "", last)
        Log.i(tag, "SEARCH_FIELD ok=true min_height=46 radius=16 icon=18 clear=1")
    }

    @Test
    fun skeletonLikeRn() {
        val rn = rn().getJSONObject("skeleton")
        assertEquals("نهاية النبض الدنيا", rn.getDouble("alpha_min").toFloat(), SKELETON_ALPHA_MIN, 0.001f)
        assertEquals("نهاية النبض العليا", rn.getDouble("alpha_max").toFloat(), SKELETON_ALPHA_MAX, 0.001f)
        assertEquals("مدة النبض", rn.getInt("pulse_ms"), SKELETON_PULSE_MS)
        assertEquals("عدد كروت الفيد", rn.getInt("feed_count"), FEED_SKELETON_COUNT)
        assertEquals("استدارة الكارت", rn.getInt("card_radius"), SKELETON_CARD_RADIUS)
        assertEquals("ارتفاع الميديا", rn.getInt("media_height"), SKELETON_MEDIA_HEIGHT)
        // نبض لا نهائي: الساعة لازم تتحرك بإيدنا وإلا waitForIdle بيستنى للأبد
        rule.mainClock.autoAdvance = false
        rule.setContent {
            WanasTheme { WanasDirection { FeedSkeleton() } }
        }
        rule.mainClock.advanceTimeBy(16)
        val cards = rule.onAllNodesWithTag("skeleton-post").fetchSemanticsNodes().size
        assertEquals("٣ كروت هياكل زي RN", FEED_SKELETON_COUNT, cards)
        rule.mainClock.advanceTimeBy(700)
        Log.i(tag, "SKELETON ok=true count=$cards pulse=$SKELETON_PULSE_MS alpha=$SKELETON_ALPHA_MIN-$SKELETON_ALPHA_MAX")
    }
}
