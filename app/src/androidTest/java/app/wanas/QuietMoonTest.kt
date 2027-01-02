package app.wanas

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import app.wanas.data.QuietMoon
import app.wanas.data.WanasPrefs
import app.wanas.ui.QuietMoonButton
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** بند ٨٣ — قمر الهدوء: سبب الصمت، الأيقونة المضيئة، والضغطتين. */
class QuietMoonTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasQuietMoon"

    @Test
    fun theSilenceReasonFollowsReactNativeOrder() {
        val off = WanasPrefs.QuietHours(false, 23, 7)
        val night = WanasPrefs.QuietHours(true, 23, 7)
        val manualWins = QuietMoon.reasonNow(true, night, 2, true)
        val nightReason = QuietMoon.reasonNow(false, night, 2, false)
        val outsideNight = QuietMoon.reasonNow(false, night, 12, false)
        val prayerReason = QuietMoon.reasonNow(false, off, 12, true)
        val nothing = QuietMoon.reasonNow(false, off, 12, false)
        val onIcon = QuietMoon.icon(true)
        val offIcon = QuietMoon.icon(false)
        val on = QuietMoon.isOn(false, night, 23, false)
        val offState = QuietMoon.isOn(false, off, 12, false)
        val ok = manualWins == "manual" && nightReason == "night" && outsideNight == null &&
            prayerReason == "prayer" && nothing == null && onIcon == "moon" && offIcon == "moon-outline" &&
            on && !offState && QuietMoon.description("manual").startsWith("الإشعارات صامتة") &&
            QuietMoon.description(null) == "الإشعارات مش صامتة"
        Log.i(
            tag,
            "QUIETMOON_RULES ok=$ok manual=$manualWins night=$nightReason outside=$outsideNight prayer=$prayerReason on_icon=$onIcon off_icon=$offIcon lit=$on",
        )
        assertEquals("manual", manualWins)
        assertEquals("night", nightReason)
        assertNull(outsideNight)
        assertEquals("prayer", prayerReason)
        assertNull(nothing)
        assertEquals("moon", onIcon)
        assertEquals("moon-outline", offIcon)
        assertTrue(ok)
    }

    @Test
    fun theMoonLightsUpAndCarriesTheDescription() {
        val on = mutableStateOf(false)
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        QuietMoonButton(
                            on = on.value,
                            description = QuietMoon.description(if (on.value) "manual" else null),
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val offCount = rule.onAllNodesWithTag("quiet-moon", useUnmergedTree = true).fetchSemanticsNodes().size
        val iconOff = rule.onAllNodesWithTag("quiet-moon-icon", useUnmergedTree = true).fetchSemanticsNodes().size
        rule.runOnUiThread { on.value = true }
        rule.waitForIdle()
        val onCount = rule.onAllNodesWithTag("quiet-moon", useUnmergedTree = true).fetchSemanticsNodes().size
        val iconOn = rule.onAllNodesWithTag("quiet-moon-icon", useUnmergedTree = true).fetchSemanticsNodes().size
        val ok = offCount == 1 && iconOff == 1 && onCount == 1 && iconOn == 1
        Log.i(tag, "QUIETMOON_BUTTON ok=$ok off=$offCount icon_off=$iconOff on=$onCount icon_on=$iconOn")
        assertEquals(1, offCount)
        assertEquals(1, iconOff)
        assertEquals(1, onCount)
        assertEquals(1, iconOn)
    }

    @Test
    fun theTapTogglesTheManualQuiet() {
        var toggles = 0
        var longPresses = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        QuietMoonButton(on = false, onToggle = { toggles += 1 }, onLongPress = { longPresses += 1 })
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onAllNodesWithTag("quiet-moon", useUnmergedTree = true)[0].performClick()
        rule.waitForIdle()
        val ok = toggles == 1 && longPresses == 0
        Log.i(tag, "QUIETMOON_TOGGLE ok=$ok toggles=$toggles long=$longPresses")
        assertEquals(1, toggles)
        assertEquals(0, longPresses)
    }
}
