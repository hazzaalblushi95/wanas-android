package app.wanas

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.AndroidBiometricGate
import app.wanas.data.BioOutcome
import app.wanas.data.BiometricGate
import app.wanas.data.ChatUnlock
import app.wanas.data.ChatUnlockFlow
import app.wanas.ui.ChatUnlockAlert
import app.wanas.ui.ChatUnlockSheet
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٨: فتح محادثة مقفولة — `rn/components/chat-unlock.tsx`.
 *
 * النصوص وأرقام الكارت بتتقارن بفيكستشر متولّد من ملف RN، وقرار الفتح بيتقاس
 * على الحالات الأربعة، والمودال بيتقاس بالبكسل واللمس.
 */
@RunWith(AndroidJUnit4::class)
class ChatUnlockTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasChatUnlock"

    private fun fixture(): JSONObject {
        val c = InstrumentationRegistry.getInstrumentation().context
        return JSONObject(c.assets.open("chat_unlock_rn.json").bufferedReader().use { it.readText() })
    }

    @Test
    fun theUnlockTextsMatchRn() {
        val rn = fixture()
        val s = rn.getJSONObject("strings")
        assertEquals("نص المودال", s.getString("sub"), ChatUnlock.SUB)
        assertEquals("زر الإلغاء", s.getString("cancel"), ChatUnlock.CANCEL)
        assertEquals("عنوان التنبيه", s.getString("alertTitle"), ChatUnlock.ALERT_TITLE)
        assertEquals("نص التنبيه", s.getString("alertBody"), ChatUnlock.ALERT_BODY)
        assertEquals("زر إلغاء البصمة", s.getString("bioCancel"), ChatUnlock.BIO_CANCEL)
        assertEquals("بديل رمز الجهاز", s.getString("bioFallback"), ChatUnlock.BIO_FALLBACK)
        val n = rn.getJSONObject("numbers")
        assertEquals("استدارة الكارت", n.getDouble("cardRadius").toFloat(), ChatUnlock.CARD_RADIUS, 0.001f)
        assertEquals("حشو الكارت", n.getDouble("cardPadding").toFloat(), ChatUnlock.CARD_PADDING, 0.001f)
        assertEquals("أقصى عرض", n.getDouble("cardMaxWidth").toFloat(), ChatUnlock.CARD_MAX_WIDTH, 0.001f)
        assertEquals("حجم العنوان", n.getDouble("titleSize").toFloat(), ChatUnlock.TITLE_SIZE, 0.001f)
        assertEquals("حجم النص", n.getDouble("subSize").toFloat(), ChatUnlock.SUB_SIZE, 0.001f)
        assertEquals("حجم الإلغاء", n.getDouble("cancelSize").toFloat(), ChatUnlock.CANCEL_SIZE, 0.001f)
        assertEquals("عتامة الخلفية", n.getDouble("backdropAlpha").toFloat(), ChatUnlock.BACKDROP_ALPHA, 0.001f)
        Log.i(tag, "CHAT_UNLOCK_LABELS ok=true strings=6 numbers=7")
    }

    @Test
    fun theUnlockFlowDecidesLikeRn() {
        // ١) بصمة نجحت → فتح
        assertEquals("بصمة نجحت", ChatUnlock.Step.Unlocked, ChatUnlock.decide(biometricOk = true, hasPin = true))
        assertEquals("بصمة نجحت ومفيش PIN برضه فتح", ChatUnlock.Step.Unlocked, ChatUnlock.decide(biometricOk = true, hasPin = false))
        // ٢) بصمة فشلت وفيه PIN → نطلب الـPIN
        assertEquals("بصمة فشلت وفيه PIN", ChatUnlock.Step.AskPin(ChatUnlock.SUB), ChatUnlock.decide(biometricOk = false, hasPin = true))
        // ٣) مفيش بصمة وفيه PIN → نطلب الـPIN
        assertEquals("مفيش بصمة وفيه PIN", ChatUnlock.Step.AskPin(ChatUnlock.SUB), ChatUnlock.decide(biometricOk = false, hasPin = true))
        // ٤) مفيش بصمة ومفيش PIN → تنبيه
        assertEquals(
            "مفيش بصمة ومفيش PIN",
            ChatUnlock.Step.TellToSetPin(ChatUnlock.ALERT_TITLE, ChatUnlock.ALERT_BODY),
            ChatUnlock.decide(biometricOk = false, hasPin = false),
        )
        assertTrue("بصمة متاحة = هاردوير ومسجّل", ChatUnlock.canTryBiometric(hasHardware = true, enrolled = true))
        assertTrue("من غير تسجيل مش بنجرّب", !ChatUnlock.canTryBiometric(hasHardware = true, enrolled = false))
        assertTrue("من غير هاردوير مش بنجرّب", !ChatUnlock.canTryBiometric(hasHardware = false, enrolled = true))
        assertTrue("المفتوح ميقفلش", !ChatUnlock.staysLocked(ChatUnlock.Step.Unlocked))
        assertTrue("طلب الـPIN لسه مقفول", ChatUnlock.staysLocked(ChatUnlock.Step.AskPin(ChatUnlock.SUB)))
        assertTrue("التنبيه لسه مقفول", ChatUnlock.staysLocked(ChatUnlock.Step.TellToSetPin(ChatUnlock.ALERT_TITLE, ChatUnlock.ALERT_BODY)))
        Log.i(tag, "CHAT_UNLOCK_FLOW ok=true cases=4 bio=1 pin=1 alert=1")
    }

    @Test
    fun theSheetShowsTheRnTextsAndChangesTheScreen() {
        val show = mutableStateOf(false)
        var cancelled = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.size(220.dp).background(Color(0xFF101010)).testTag("chat-under")) {
                        Text("رسايل المحادثة", modifier = Modifier.testTag("chat-under-text"))
                        if (show.value) {
                            ChatUnlockSheet(
                                title = "المحادثة مقفولة",
                                onCancel = { cancelled += 1 },
                                pinEntry = { Text("حقل الرمز", modifier = Modifier.testTag("fake-pin")) },
                            )
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        Thread.sleep(300)
        val before = rule.onNodeWithTag("chat-under").captureToImage().asAndroidBitmap()
        assertEquals("مفيش مودال في الأول", 0, rule.onAllNodesWithTag("chat-unlock-card", useUnmergedTree = true).fetchSemanticsNodes().size)

        show.value = true
        rule.waitForIdle()
        Thread.sleep(300)
        assertEquals("الكارت ظاهر", 1, rule.onAllNodesWithTag("chat-unlock-card", useUnmergedTree = true).fetchSemanticsNodes().size)
        rule.onNodeWithText(ChatUnlock.SUB).assertExists()
        rule.onNodeWithText(ChatUnlock.CANCEL).assertExists()
        val after = rule.onNodeWithTag("chat-under").captureToImage().asAndroidBitmap()

        var changed = 0
        if (before.width == after.width && before.height == after.height) {
            val pa = IntArray(before.width * before.height)
            val pb = IntArray(after.width * after.height)
            before.getPixels(pa, 0, before.width, 0, 0, before.width, before.height)
            after.getPixels(pb, 0, after.width, 0, 0, after.width, after.height)
            for (i in pa.indices) if (pa[i] != pb[i]) changed++
        }
        val total = before.width * before.height
        assertTrue("المودال لازم يغيّر الشكل (فرق=$changed من $total)", changed > total / 10)

        rule.onNodeWithTag("chat-unlock-cancel", useUnmergedTree = true).performClickCompat()
        rule.waitForIdle()
        assertEquals("الإلغاء بيقفل", 1, cancelled)
        Log.i(tag, "CHAT_UNLOCK_SHEET ok=true diff=$changed total=$total cancel=1")
    }

    @Test
    fun theAlertTellsTheUserToSetAPin() {
        var closed = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    ChatUnlockAlert(title = ChatUnlock.ALERT_TITLE, body = ChatUnlock.ALERT_BODY, onClose = { closed += 1 })
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("chat-unlock-alert", useUnmergedTree = true).assertExists()
        rule.onNodeWithText(ChatUnlock.ALERT_TITLE).assertExists()
        rule.onNodeWithText(ChatUnlock.ALERT_BODY).assertExists()
        rule.onNodeWithTag("chat-unlock-alert-close", useUnmergedTree = true).performClickCompat()
        rule.waitForIdle()
        assertEquals("التنبيه بيتقفل", 1, closed)
        Log.i(tag, "CHAT_UNLOCK_ALERT ok=true title=1 body=1 close=1")
    }

    /**
     * بند ٢٨: بوابة البصمة عبر واجهة قابلة للحقن — الحالات التلاتة والقرار اللي بعدها،
     * من غير أي هاردوير على المحاكي.
     */
    @Test
    fun theBiometricGateDecidesInAllThreeStates() { runBlocking {
        val ok = FakeGate(BioOutcome.Succeeded, hw = true, enrolled = true)
        assertEquals("نجحت وفيه PIN → فتح", ChatUnlock.Step.Unlocked, ChatUnlockFlow.run(ok, hasPin = true, title = "أحمد"))
        assertEquals("البرومبت اتعرض مرة", 1, ok.asked)
        assertEquals("عنوان البرومبت = عنوان المحادثة", "أحمد", ok.lastTitle)
        val okNoPin = FakeGate(BioOutcome.Succeeded, hw = true, enrolled = true)
        assertEquals("نجحت ومفيش PIN → فتح", ChatUnlock.Step.Unlocked, ChatUnlockFlow.run(okNoPin, hasPin = false, title = "أحمد"))
        assertEquals("البرومبت اتعرض مرة", 1, okNoPin.asked)

        val failed = FakeGate(BioOutcome.Failed, hw = true, enrolled = true)
        assertEquals("فشلت وفيه PIN → اطلب الـPIN", ChatUnlock.Step.AskPin(ChatUnlock.SUB), ChatUnlockFlow.run(failed, hasPin = true, title = "أحمد"))
        assertEquals("فشلت ومفيش PIN → تنبيه", ChatUnlock.Step.TellToSetPin(ChatUnlock.ALERT_TITLE, ChatUnlock.ALERT_BODY), ChatUnlockFlow.run(failed, hasPin = false, title = "أحمد"))
        assertEquals("فشلت = جرّبنا مرة", 2, failed.asked)

        val none = FakeGate(BioOutcome.Succeeded, hw = false, enrolled = false)
        assertEquals("مفيش هاردوير وفيه PIN → اطلب الـPIN", ChatUnlock.Step.AskPin(ChatUnlock.SUB), ChatUnlockFlow.run(none, hasPin = true, title = "أحمد"))
        assertEquals("مفيش هاردوير ومفيش PIN → تنبيه", ChatUnlock.Step.TellToSetPin(ChatUnlock.ALERT_TITLE, ChatUnlock.ALERT_BODY), ChatUnlockFlow.run(none, hasPin = false, title = "أحمد"))
        assertEquals("من غير هاردوير منعرضش برومبت", 0, none.asked)

        val notEnrolled = FakeGate(BioOutcome.Succeeded, hw = true, enrolled = false)
        assertEquals("هاردوير من غير بصمة مسجّلة → اطلب الـPIN", ChatUnlock.Step.AskPin(ChatUnlock.SUB), ChatUnlockFlow.run(notEnrolled, hasPin = true, title = "أحمد"))
        assertEquals("من غير تسجيل منعرضش برومبت", 0, notEnrolled.asked)

        Log.i(tag, "BIOMETRIC_GATE ok=true states=3 succeeded=1 failed=1 unsupported=1 pin=1 alert=1")
    } }

    /**
     * بند ٢٨: التنفيذ الحقيقي — لازم برومبت النظام يتبني فعلًا على الجهاز،
     * ولما الجهاز ميدعمش البصمة يرجع لطلب الـPIN من غير كراش.
     */
    @Test
    fun theRealBiometricGateBuildsThePromptAndFallsBackToPin() { runBlocking {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val gate = AndroidBiometricGate(ctx)
        val hw = gate.hasHardware()
        val enrolled = gate.isEnrolled()
        val builds = gate.buildPrompt("المحادثة مقفولة")
        val forcedUnsupported = object : BiometricGate by gate {
            override fun hasHardware() = false
            override fun isEnrolled() = false
        }
        val pinStep = ChatUnlockFlow.run(forcedUnsupported, hasPin = true, title = "المحادثة مقفولة")
        val alertStep = ChatUnlockFlow.run(forcedUnsupported, hasPin = false, title = "المحادثة مقفولة")
        assertTrue("برومبت النظام لازم يتبني على الجهاز", builds)
        assertEquals("من غير دعم → طلب الـPIN", ChatUnlock.Step.AskPin(ChatUnlock.SUB), pinStep)
        assertEquals("من غير دعم ومفيش PIN → تنبيه", ChatUnlock.Step.TellToSetPin(ChatUnlock.ALERT_TITLE, ChatUnlock.ALERT_BODY), alertStep)
        Log.i(tag, "BIOMETRIC_REAL ok=true hardware=$hw enrolled=$enrolled builds=$builds fallback=pin")
    } }
}

/** بوابة وهمية للقياس — بتحقن في التيست بدل الهاردوير. */
private class FakeGate(
    private val outcome: BioOutcome,
    private val hw: Boolean,
    private val enrolled: Boolean,
) : BiometricGate {
    var asked = 0
    var lastTitle: String? = null
    override fun hasHardware(): Boolean = hw
    override fun isEnrolled(): Boolean = enrolled
    override suspend fun authenticate(promptMessage: String): BioOutcome {
        asked += 1
        lastTitle = promptMessage
        return outcome
    }
}

/** ضغطة على عنصر جوه عنصر قابل للضغط — بنستخدم الشجرة غير المدموجة. */
private fun androidx.compose.ui.test.SemanticsNodeInteraction.performClickCompat() {
    this.performClick()
}
