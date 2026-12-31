package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.ui.HIDDEN_SUB
import app.wanas.ui.HIDDEN_TEXT
import app.wanas.ui.HSTRIP_GAP
import app.wanas.ui.HSTRIP_PADDING
import app.wanas.ui.HStrip
import app.wanas.ui.HiddenNotice
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.isHiddenBody
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٤٦ (hidden-notice) + بند ٤٣ (h-strip) — الفيكستشر `rn_misc_components.json`
 * مولّد بـ`scripts/gen_misc_components_fixture.py` من `rn/components/hidden-notice.tsx` و`h-strip.tsx`.
 */
@RunWith(AndroidJUnit4::class)
class MiscComponentsTest {

    private val tag = "WanasMisc"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun rn(): JSONObject = JSONObject(
        InstrumentationRegistry.getInstrumentation().context.assets
            .open("rn_misc_components.json").bufferedReader().use { it.readText() },
    )

    @Test
    fun hiddenNoticeLikeRn() {
        val rn = rn().getJSONObject("hidden_notice")
        assertEquals("النص زي RN", rn.getString("text"), HIDDEN_TEXT)
        assertEquals("الشرح زي RN", rn.getString("sub"), HIDDEN_SUB)
        assertEquals("المسار زي RN", "/community-rules", rn.getString("route"))
        assertTrue("بيدري المحتوى المخبّي بعد رموز", isHiddenBody("🙂 " + HIDDEN_TEXT + " وباقي كلام"))
        assertTrue("من غير رموز برضه", isHiddenBody(HIDDEN_TEXT))
        assertFalse("نص عادي مش مخبّي", isHiddenBody("منشور عادي"))
        assertFalse("فاضي مش مخبّي", isHiddenBody(null))
        var tapped = 0
        rule.setContent {
            WanasTheme { WanasDirection { HiddenNotice(onOpenRules = { tapped++ }) } }
        }
        rule.onNodeWithContentDescription(HIDDEN_TEXT).assertIsDisplayed()
        rule.onNodeWithContentDescription(HIDDEN_TEXT).performClick()
        rule.waitForIdle()
        assertEquals("الضغط بيفتح القواعد", 1, tapped)
        Log.i(tag, "HIDDEN_NOTICE ok=true text=1 detect=2 tap=1")
    }

    @Test
    fun hStripLikeRn() {
        val rn = rn().getJSONObject("h_strip")
        assertEquals("المسافة زي RN", rn.getInt("gap"), HSTRIP_GAP)
        assertEquals("الحشو زي RN", rn.getInt("padding"), HSTRIP_PADDING)
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    HStrip {
                        Text("أول")
                        Text("تاني")
                        Text("تالت")
                    }
                }
            }
        }
        rule.onNodeWithTag("h-strip").assertIsDisplayed()
        rule.onNodeWithText("أول").assertExists()
        rule.onNodeWithText("تاني").assertExists()
        rule.onNodeWithText("تالت").assertExists()
        Log.i(tag, "H_STRIP ok=true gap=$HSTRIP_GAP padding=$HSTRIP_PADDING rows=3")
    }
}
