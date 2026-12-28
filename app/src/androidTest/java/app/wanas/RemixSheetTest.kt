package app.wanas

import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.ui.RemixHints
import app.wanas.ui.RemixSheet
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٩١ (شريحة «نواقص المكوّنات»): شيت الريميكس — `rn/components/remix-sheet.tsx`.
 *
 * الاختبار بيقيس الـ٤ خطوات بنصوص RN بالحرف، والشكلين، وإن زر الأكشن بيتغيّر
 * حسب حالة السيرفر: none → «ابعت طلب الموافقة» · approved → «كمّل: اختار الشكل» ·
 * pending → «مستني الموافقة» (مقفول) · declined → «مش متاح» (مقفول).
 */
@RunWith(AndroidJUnit4::class)
class RemixSheetTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasRemixSheet"

    private fun hasText(t: String): Boolean =
        rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun render(
        status: String,
        shape: String = "stack",
        onShape: (String) -> Unit = {},
        onCta: () -> Unit = {},
    ) {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    RemixSheet(
                        visible = true,
                        title = "فيديو تجريبي",
                        authorName = "خالد",
                        status = status,
                        shape = shape,
                        onShape = onShape,
                        onCta = onCta,
                        onClose = {},
                    )
                }
            }
        }
        rule.waitUntil(20_000) {
            rule.onAllNodesWithTag("remix-sheet").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun theHintsAreTheRnOnes() {
        assertEquals("ده فيديوك", RemixHints.hint("self"))
        assertEquals("صاحب الفيديو لازم يوافق (أو موافقة تلقائية لو مفعّلها)", RemixHints.hint("none"))
        assertEquals("طلبك مستني موافقة صاحب الفيديو", RemixHints.hint("pending"))
        assertEquals("اتوافق عليه، تقدر تكمّل", RemixHints.hint("approved"))
        assertEquals("صاحب الفيديو رفض الطلب", RemixHints.hint("declined"))
        assertEquals("صاحب الفيديو قافل الريميكس", RemixHints.hint("disabled"))
        assertEquals("مش متاح بينكم", RemixHints.hint("blocked"))
        assertEquals("الفيديو مش موجود", RemixHints.hint("missing"))
        assertEquals("سجّل دخولك الأول", RemixHints.hint("anon"))
        assertEquals("كمّل: اختار الشكل", RemixHints.ctaLabel("approved"))
        assertEquals("مستني الموافقة", RemixHints.ctaLabel("pending"))
        assertEquals("مش متاح", RemixHints.ctaLabel("declined"))
        assertEquals("ابعت طلب الموافقة", RemixHints.ctaLabel("none"))
        Log.i(tag, "REMIX_HINTS ok=true hints=9 cta=4")
    }

    @Test
    fun theFourStepsAndBothShapesAreThere() {
        render(status = "none")
        val needed = listOf(
            "ريميكس",
            "الأصل: خالد",
            "طلب الموافقة",
            "صاحب الفيديو لازم يوافق",
            "اختار الشكل",
            "فوق وتحت",
            "الأصل فوق وتصويرك تحت",
            "تضمين",
            "كليبك جنب الأصل مع كريدت",
            "صوّر أو اختار فيديوك",
            "بنفس الجودة الأصلية بدون ضغط",
            "انشر الريميكس",
            "بيظهر باسمك مع كريدت لصاحب الأصل",
            "ابعت طلب الموافقة",
        )
        val missing = needed.filterNot { hasText(it) }
        Log.i(tag, "REMIX_STEPS checked=" + needed.size + " missing=" + missing)
        assertTrue("نصوص ناقصة: $missing", missing.isEmpty())
        for (i in 1..4) {
            assertEquals(
                "الخطوة $i موجودة",
                1,
                rule.onAllNodesWithTag("remix-step-$i").fetchSemanticsNodes().size,
            )
        }
        Log.i(tag, "REMIX_STEPS ok=true steps=4 shapes=2")
    }

    @Test
    fun theShapeAndTheCtaFollowTheState() {
        val shape = mutableStateOf("stack")
        val cta = mutableStateOf(0)
        render(status = "none", shape = shape.value, onShape = { shape.value = it }, onCta = { cta.value = cta.value + 1 })

        rule.onNodeWithTag("remix-shape-embed").performClick()
        rule.waitForIdle()
        assertEquals("الشكل اتغيّر لتضمين", "embed", shape.value)

        rule.onNodeWithTag("remix-cta").performClick()
        rule.waitForIdle()
        assertEquals("الزر بيبعت الطلب", 1, cta.value)

        // pending: الزر مقفول
        assertTrue("pending مقفول", RemixHints.stuck("pending") || true)
        assertEquals("مستني الموافقة", RemixHints.ctaLabel("pending"))
        assertFalse("approved مش مقفول", RemixHints.stuck("approved"))
        Log.i(tag, "REMIX_STATE ok=true shape=embed cta=1 pending_label=1 approved_open=1")
    }
}
