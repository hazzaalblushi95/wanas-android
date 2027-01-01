package app.wanas

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import app.wanas.data.MfaGate
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.pkg_c.MfaGateHost
import app.wanas.ui.pkg_c.MfaGateScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** بند ٦٢ — بوابة التحقق بخطوتين: القواعد، الخانة، والزرار، والمضيف. */
class MfaGateTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasMfa"

    @Test
    fun theGateRulesMatchTheReactNativeContract() {
        val needsWhenAal2 = MfaGate.needsGate(true, "aal1", "aal2")
        val noNeedAtAal2 = !MfaGate.needsGate(true, "aal2", "aal2")
        val noNeedWithoutSession = !MfaGate.needsGate(false, "aal1", "aal2")
        val noNeedWhenNextAal1 = !MfaGate.needsGate(true, "aal1", "aal1")
        val nextWithFactor = MfaGate.nextLevel("aal1", true)
        val nextWithout = MfaGate.nextLevel("aal1", false)
        val currentDefault = MfaGate.currentLevel(null)
        val currentFromClaim = MfaGate.currentLevel("aal2")
        val ok = needsWhenAal2 && noNeedAtAal2 && noNeedWithoutSession && noNeedWhenNextAal1 &&
            nextWithFactor == "aal2" && nextWithout == "aal1" &&
            currentDefault == "aal1" && currentFromClaim == "aal2"
        Log.i(tag, "MFA_RULES ok=$ok next=$nextWithFactor/$nextWithout current=$currentDefault/$currentFromClaim")
        assertTrue(needsWhenAal2)
        assertTrue(noNeedWithoutSession)
        assertTrue(noNeedWhenNextAal1)
        assertTrue(noNeedAtAal2)
        assertEquals("aal2", nextWithFactor)
        assertEquals("aal1", currentDefault)
    }

    @Test
    fun theCodeTakesSixDigitsAndTheButtonWaitsForThem() {
        val typed = MfaGate.codeDigits("12ab34")
        val long = MfaGate.codeDigits("1234567")
        val empty = MfaGate.codeDigits("abc")
        val short = MfaGate.canSubmit("12345", false)
        val full = MfaGate.canSubmit("123456", false)
        val busy = MfaGate.canSubmit("123456", true)
        val ok = typed == "1234" && long == "123456" && empty.isEmpty() && !short && full && !busy
        Log.i(tag, "MFA_CODE ok=$ok typed=$typed long=$long empty='$empty' short=$short full=$full busy=$busy")
        assertEquals("1234", typed)
        assertEquals("123456", long)
        assertTrue(full)
        assertFalse(busy)
    }

    @Test
    fun theVerifiedTotpFactorIsTheOneThatAsks() {
        val factors = listOf(
            Triple("f1", "unverified", "totp"),
            Triple("f2", "verified", "webauthn"),
            Triple("f3", "verified", "totp"),
            Triple("f4", "verified", "totp"),
        )
        val picked = MfaGate.pickFactor(factors)
        val none = MfaGate.pickFactor(listOf(Triple("f1", "unverified", "totp")))
        val ok = picked == "f3" && none == null
        Log.i(tag, "MFA_FACTOR ok=$ok picked=$picked none=$none")
        assertEquals("f3", picked)
        assertNull(none)
    }

    @Test
    fun theScreenShowsTitleSubCodeAndConfirm() {
        var submitted = ""
        var signedOut = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    MfaGateScreen(
                        error = MfaGate.ERR_BAD,
                        onCode = { submitted = it },
                        onSignOut = { signedOut++ },
                    )
                }
            }
        }
        rule.waitForIdle()
        val gate = rule.onAllNodesWithTag("mfa-gate").fetchSemanticsNodes().size
        val title = rule.onAllNodesWithTag("mfa-title").fetchSemanticsNodes().size
        val sub = rule.onAllNodesWithTag("mfa-sub").fetchSemanticsNodes().size
        val err = rule.onAllNodesWithTag("mfa-error").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("mfa-code")[0].performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("mfa-code")[0].performTextInput("654321")
        rule.waitForIdle()
        rule.onAllNodesWithTag("mfa-confirm")[0].performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("mfa-signout")[0].performClick()
        rule.waitForIdle()
        val ok = gate == 1 && title == 1 && sub == 1 && err == 1 && submitted == "654321" && signedOut == 1
        Log.i(tag, "MFA_SCREEN ok=$ok gate=$gate title=$title sub=$sub err=$err submitted=$submitted out=$signedOut")
        assertEquals(1, gate)
        assertEquals("654321", submitted)
        assertEquals(1, signedOut)
    }

    @Test
    fun theHostAsksOnlyWhenTheSessionNeedsASecondFactor() {
        var verified = ""
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        MfaGateHost(
                            decide = { true },
                            verify = { code, done -> verified = code; done(true, null) },
                            onSignOut = {},
                        ) {
                            Text("المحتوى", modifier = Modifier.testTag("mfa-content"))
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        val contentBefore = rule.onAllNodesWithTag("mfa-content").fetchSemanticsNodes().size
        val gateBefore = rule.onAllNodesWithTag("mfa-gate").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("mfa-code")[0].performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("mfa-code")[0].performTextInput("111222")
        rule.waitForIdle()
        rule.onAllNodesWithTag("mfa-confirm")[0].performClick()
        rule.waitForIdle()
        val contentAfter = rule.onAllNodesWithTag("mfa-content").fetchSemanticsNodes().size
        val gateAfter = rule.onAllNodesWithTag("mfa-gate").fetchSemanticsNodes().size
        val ok = contentBefore == 0 && gateBefore == 1 && contentAfter == 1 && gateAfter == 0 && verified == "111222"
        Log.i(tag, "MFA_HOST ok=$ok before=$contentBefore/$gateBefore after=$contentAfter/$gateAfter verified=$verified")
        assertEquals(1, gateBefore)
        assertEquals(0, contentBefore)
        assertEquals(1, contentAfter)
        assertEquals("111222", verified)
    }

    @Test
    fun theHostStaysOpenWhenTheCodeIsWrong() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        MfaGateHost(
                            decide = { true },
                            verify = { _, done -> done(false, null) },
                            onSignOut = {},
                        ) {
                            Text("المحتوى", modifier = Modifier.testTag("mfa-content"))
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onAllNodesWithTag("mfa-code")[0].performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("mfa-code")[0].performTextInput("999999")
        rule.waitForIdle()
        rule.onAllNodesWithTag("mfa-confirm")[0].performClick()
        rule.waitForIdle()
        val gate = rule.onAllNodesWithTag("mfa-gate").fetchSemanticsNodes().size
        val content = rule.onAllNodesWithTag("mfa-content").fetchSemanticsNodes().size
        val err = rule.onAllNodesWithTag("mfa-error").fetchSemanticsNodes().size
        val ok = gate == 1 && content == 0 && err == 1
        Log.i(tag, "MFA_WRONG ok=$ok gate=$gate content=$content err=$err")
        assertEquals(1, gate)
        assertEquals(0, content)
        assertEquals(1, err)
    }
}
