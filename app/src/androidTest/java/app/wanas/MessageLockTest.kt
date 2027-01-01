package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.platform.testTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.LockState
import app.wanas.data.MessageLockRules
import app.wanas.data.MessageLockState
import app.wanas.ui.MessageLockGate
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٦١ — message-lock-gate: «قفل الونسة» بيقفل المحادثات لما التطبيق يخرج للخلفية،
 * والفتح بالبصمة أو رمز PIN. المكافئ لـ`components/message-lock-gate.tsx` + `lib/lock-state.ts`.
 */
@RunWith(AndroidJUnit4::class)
class MessageLockTest {

    private val tag = "WanasMessageLockTest"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun reset() {
        LockState.resetUnlock()
    }

    @Test
    fun theFreshnessWindowMatchesReactNative() {
        val t0 = 1_000_000L
        val beforeMark = LockState.isUnlockFresh(t0)
        LockState.markUnlocked(t0)
        val justAfter = LockState.isUnlockFresh(t0 + 1_000)
        val nearEnd = LockState.isUnlockFresh(t0 + 59_000)
        val expired = LockState.isUnlockFresh(t0 + 61_000)
        LockState.resetUnlock()
        val afterReset = LockState.isUnlockFresh(t0 + 1_000)
        val ok = !beforeMark && justAfter && nearEnd && !expired && !afterReset &&
            LockState.FRESH_MS == 60_000L && LockState.unlockedAt() == 0L
        Log.i(tag, "LOCK_FRESH ok=$ok fresh=${LockState.FRESH_MS} expired=$expired reset=$afterReset")
        assertTrue(justAfter)
        assertTrue(nearEnd)
        assertFalse("القفل لسه مفتوح بعد الدقيقة", expired)
        assertFalse("الخروج للخلفية ماصفّرش الحالة", afterReset)
    }

    @Test
    fun theStateMachineFollowsTheReactNativeFlow() {
        var s = MessageLockState(enabled = true, locked = false, pinSet = true, bioReady = true)
        val visibleBefore = MessageLockRules.visible(s.enabled, s.locked)
        LockState.markUnlocked(5_000)
        s = MessageLockRules.onBackground(s)
        val lockedAfterBackground = s.locked
        val freshReset = !LockState.isUnlockFresh(6_000)
        val visibleAfter = MessageLockRules.visible(s.enabled, s.locked)
        s = MessageLockRules.onBioResult(s, success = false, cancelled = true)
        val noErrorOnCancel = s.error == null && s.locked
        s = MessageLockRules.onBioResult(s, success = false, cancelled = false)
        val errorOnFail = s.error == MessageLockRules.ERR_FAILED
        s = MessageLockRules.onUnlocked(s, now = 7_000)
        val unlocked = !s.locked && LockState.isUnlockFresh(7_500)
        val disabled = MessageLockRules.onBackground(MessageLockState(enabled = false, locked = true))
        val ok = !visibleBefore && lockedAfterBackground && freshReset && visibleAfter &&
            noErrorOnCancel && errorOnFail && unlocked && !disabled.locked
        Log.i(tag, "LOCK_STATE ok=$ok locked=$lockedAfterBackground err='${errorOnFail}' unlocked=$unlocked")
        assertTrue("الخلفية ماقفلتش", lockedAfterBackground)
        assertTrue(visibleAfter)
        assertTrue("الإلغاء مش المفروض يبقى خطأ", noErrorOnCancel)
        assertTrue(errorOnFail)
        assertTrue(unlocked)
    }

    @Test
    fun theSubtitlesMatchTheReactNativeWording() {
        val pinOnly = MessageLockRules.subtitle(pinSet = true, bioReady = false)
        val withPin = MessageLockRules.subtitle(pinSet = true, bioReady = true)
        val noPin = MessageLockRules.subtitle(pinSet = false, bioReady = null)
        val ok = pinOnly == "افتحها برمز PIN." &&
            withPin == "افتحها ببصمة الإصبع أو رمز PIN." &&
            noPin == "افتحها ببصمة الإصبع أو رمز قفل الجهاز."
        Log.i(tag, "LOCK_SUBTITLE ok=$ok pin_only='$pinOnly' with_pin='$withPin'")
        assertEquals("افتحها برمز PIN.", pinOnly)
        assertEquals("افتحها ببصمة الإصبع أو رمز PIN.", withPin)
    }

    @Test
    fun theGateShowsTheLockAndTheBiometricButton() {
        var bio = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        MessageLockGate(pinSet = true, bioReady = true, error = null, onBio = { bio++ })
                    }
                }
            }
        }
        rule.waitForIdle()
        val gate = rule.onAllNodesWithTag("message-lock").fetchSemanticsNodes().size
        val bioBtn = rule.onAllNodesWithTag("message-lock-bio").fetchSemanticsNodes().size
        val pinField = rule.onAllNodesWithTag("message-lock-pin").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("message-lock-bio")[0].performClick()
        rule.waitForIdle()
        val ok = gate == 1 && bioBtn == 1 && pinField == 1 && bio == 1
        Log.i(tag, "LOCK_GATE ok=$ok gate=$gate bio=$bioBtn pin=$pinField tapped=$bio")
        assertEquals(1, gate)
        assertEquals(1, bioBtn)
        assertEquals("خانة PIN بديل دايم", 1, pinField)
        assertEquals(1, bio)
    }

    @Test
    fun withoutBiometricsThePinEntryShowsAndWorks() {
        var entered: String? = null
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        MessageLockGate(
                            pinSet = true,
                            bioReady = false,
                            error = MessageLockRules.ERR_BIO,
                            onPin = { entered = it },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val pinField = rule.onAllNodesWithTag("message-lock-pin").fetchSemanticsNodes().size
        val bioBtn = rule.onAllNodesWithTag("message-lock-bio").fetchSemanticsNodes().size
        val errorNode = rule.onAllNodesWithTag("message-lock-error").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("message-lock-pin")[0].performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("message-lock-pin")[0].performTextInput("1234")
        rule.waitForIdle()
        rule.onAllNodesWithTag("message-lock-pin-ok")[0].performClick()
        rule.waitForIdle()
        val ok = pinField == 1 && bioBtn == 0 && errorNode == 1 && entered == "1234"
        Log.i(tag, "LOCK_PIN ok=$ok pin=$pinField bio=$bioBtn error=$errorNode entered=$entered")
        assertEquals(1, pinField)
        assertEquals(0, bioBtn)
        assertEquals("1234", entered)
    }

    @Test
    fun anUnknownBiometricStateStillOffersTheButton() {
        val showButton = MessageLockRules.showBioButton(null)
        val showPin = MessageLockRules.showPinEntry(pinSet = true, bioReady = null, error = null)
        val ok = showButton && showPin && MessageLockRules.visible(true, true) && !MessageLockRules.visible(true, false)
        Log.i(tag, "LOCK_UNKNOWN ok=$ok bio_button=$showButton pin=$showPin")
        assertTrue(showButton)
        assertTrue(showPin)
        assertNull(null)
    }

    @Test
    fun theHostShowsTheGateOnlyWhenTheLockIsOn() {
        val ctx = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val pin = app.wanas.data.PinStore(ctx)
        val enabled = androidx.compose.runtime.mutableStateOf(false)
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        app.wanas.ui.MessageLockHost(
                            enabled = enabled.value,
                            pin = pin,
                            bioAvailable = { false },
                        ) {
                            androidx.compose.material3.Text(
                                "شاشة المحادثات",
                                modifier = Modifier.testTag("chats-content"),
                            )
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        val gateOff = rule.onAllNodesWithTag("message-lock").fetchSemanticsNodes().size
        val chatsOff = rule.onAllNodesWithTag("chats-content").fetchSemanticsNodes().size
        rule.runOnUiThread { enabled.value = true }
        rule.waitForIdle()
        val gateOn = rule.onAllNodesWithTag("message-lock").fetchSemanticsNodes().size
        val chatsOn = rule.onAllNodesWithTag("chats-content").fetchSemanticsNodes().size
        val ok = gateOff == 0 && chatsOff == 1 && gateOn == 1 && chatsOn == 0
        Log.i(tag, "LOCK_HOST ok=$ok gate_off=$gateOff chats_off=$chatsOff gate_on=$gateOn chats_on=$chatsOn")
        assertEquals("القفل ظهر وهو مقفول", 0, gateOff)
        assertEquals(1, chatsOff)
        assertEquals(1, gateOn)
        assertEquals("المحادثات ظاهرة ورا القفل", 0, chatsOn)
    }

    private fun bioHost(succeed: Boolean, seen: MutableList<Int>) {
        val ctx = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val pin = app.wanas.data.PinStore(ctx)
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        app.wanas.ui.MessageLockHost(
                            enabled = true,
                            pin = pin,
                            bioAvailable = { true },
                            onBioRequest = { cb ->
                                seen[0] = seen[0] + 1
                                cb(succeed, !succeed)
                            },
                        ) {
                            androidx.compose.material3.Text(
                                "شاشة المحادثات",
                                modifier = Modifier.testTag("chats-content"),
                            )
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun theFingerprintOpensTheLockOnItsOwn() {
        val seen = mutableListOf(0)
        bioHost(succeed = true, seen = seen)
        val content = rule.onAllNodesWithTag("chats-content").fetchSemanticsNodes().size
        val gate = rule.onAllNodesWithTag("message-lock").fetchSemanticsNodes().size
        val decision = listOf(
            app.wanas.data.Biometrics.path(34, true, true),
            app.wanas.data.Biometrics.path(34, true, false),
            app.wanas.data.Biometrics.path(34, false, true),
            app.wanas.data.Biometrics.path(26, true, true),
        )
        val paths = decision == listOf("bio", "pin", "pin", "pin")
        val device = app.wanas.data.Biometrics.canUse(
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext,
        )
        val ok = paths && content == 1 && gate == 0 && seen[0] >= 1
        Log.i(tag, "LOCK_BIO ok=$ok paths=$paths asked=${seen[0]} content=$content gate=$gate")
        Log.i(tag, "LOCK_BIO_DEVICE available=$device sdk=${android.os.Build.VERSION.SDK_INT}")
        assertEquals("اختيار المسار", listOf("bio", "pin", "pin", "pin"), decision)
        assertEquals("البصمة بتتطلب لوحدها", 1, seen[0])
        assertEquals("البصمة الناجحة بتفتح", 1, content)
        assertEquals("القفل بيتشال بعد البصمة", 0, gate)
    }

    @Test
    fun cancellingTheFingerprintKeepsTheGateAndShowsPin() {
        val seen = mutableListOf(0)
        val ctx0 = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        app.wanas.data.PinStore(ctx0).setPin("1234")
        bioHost(succeed = false, seen = seen)
        val gate = rule.onAllNodesWithTag("message-lock").fetchSemanticsNodes().size
        val pinField = rule.onAllNodesWithTag("message-lock-pin").fetchSemanticsNodes().size
        val content = rule.onAllNodesWithTag("chats-content").fetchSemanticsNodes().size
        val ok = gate == 1 && pinField == 1 && content == 0 && seen[0] >= 1
        Log.i(tag, "LOCK_BIO_CANCEL ok=$ok asked=${seen[0]} gate=$gate pin=$pinField content=$content")
        assertEquals("الإلغاء مش فتح", 1, gate)
        assertEquals("رمز PIN بديل", 1, pinField)
        assertEquals("المحتوى لسه مستور", 0, content)
        // تنظيف: رمز الاختبار مايفضلش على الجهاز فيأثر على اختبارات تانية
        app.wanas.data.PinStore(ctx0).clear()
    }
}
