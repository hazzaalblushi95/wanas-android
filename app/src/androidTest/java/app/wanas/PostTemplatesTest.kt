package app.wanas

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import app.wanas.data.PostTemplates
import app.wanas.data.TemplateSpec
import app.wanas.ui.TemplateCard
import app.wanas.ui.TemplateStudio
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** بند ٧٨ — قوالب الكتابة: الخلفيات والأنماط والخطوط والحجم، البطاقة، والاستوديو، والتصدير. */
class PostTemplatesTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasTemplates"

    @Test
    fun theCatalogsMatchReactNative() {
        val grads = PostTemplates.GRADIENTS.map { it.key }
        val patterns = PostTemplates.PATTERNS.map { it.key }
        val fonts = PostTemplates.FONTS.map { it.key }
        val firstGrad = PostTemplates.gradient("gold")
        val fallback = PostTemplates.gradient("nope").key
        val default = PostTemplates.DEFAULT
        val ok = grads.size == 10 && patterns == listOf("none", "dots", "stripes", "circles", "grid", "waves") &&
            fonts.size == 5 && firstGrad.label == "ذهبي" && firstGrad.fg == "#F2C85B" &&
            fallback == "gold" && default.grad == "gold" && default.pattern == "dots" &&
            default.font == "black" && default.align == "center"
        Log.i(tag, "TEMPLATES_RULES ok=$ok grads=${grads.size} patterns=$patterns fonts=${fonts.size} fallback=$fallback")
        assertEquals(10, grads.size)
        assertEquals(listOf("none", "dots", "stripes", "circles", "grid", "waves"), patterns)
        assertEquals("gold", fallback)
    }

    @Test
    fun theFontSizeFollowsTheTextLengthAndTheScale() {
        val short = PostTemplates.autoFontSize("نص قصير")
        val long = PostTemplates.autoFontSize("ا".repeat(400))
        val mid = PostTemplates.autoFontSize("ا".repeat(210))
        val scaled = PostTemplates.fontSize("نص قصير", TemplateSpec(size = 1.5f))
        val at1080 = PostTemplates.fontSize("نص قصير", TemplateSpec(), width = 1080)
        val placeholder = PostTemplates.cardText("   ")
        val sanitized = PostTemplates.sanitize(TemplateSpec(grad = "zzz", pattern = "yyy", font = "xxx", align = "middle"))
        val ok = short == 34 && long == 14 && mid in 14..34 && scaled == 51 && at1080 > 34 &&
            placeholder == "اكتب هنا…" && sanitized.grad == "gold" && sanitized.pattern == "none" &&
            sanitized.font == "bold" && sanitized.align == "center"
        Log.i(tag, "TEMPLATES_FONT ok=$ok short=$short mid=$mid long=$long scaled=$scaled at1080=$at1080 sanitized=$sanitized")
        assertEquals(34, short)
        assertEquals(14, long)
        assertEquals(51, scaled)
        assertEquals("اكتب هنا…", placeholder)
    }

    @Test
    fun theCardDrawsTheTextAndTheWatermark() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        TemplateCard(text = "كلام على صورة", spec = TemplateSpec())
                    }
                }
            }
        }
        rule.waitForIdle()
        val card = rule.onAllNodesWithTag("template-card").fetchSemanticsNodes().size
        val text = rule.onAllNodesWithTag("template-text", useUnmergedTree = true).fetchSemanticsNodes().size
        val mark = rule.onAllNodesWithTag("template-mark", useUnmergedTree = true).fetchSemanticsNodes().size
        val ok = card == 1 && text == 1 && mark == 1
        Log.i(tag, "TEMPLATES_CARD ok=$ok card=$card text=$text mark=$mark")
        assertEquals(1, card)
        assertEquals(1, text)
        assertEquals(1, mark)
    }

    @Test
    fun theStudioPicksBackgroundPatternAndFontThenHandsThemBack() {
        var usedText = ""
        var usedSpec = TemplateSpec()
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        TemplateStudio(
                            visible = true,
                            initialText = "ابدأ من هنا",
                            onUse = { t, s -> usedText = t; usedSpec = s },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val studio = rule.onAllNodesWithTag("template-studio").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("template-grad-night")[0].performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onAllNodesWithTag("template-pattern-waves")[0].performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onAllNodesWithTag("template-font-serif")[0].performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onAllNodesWithTag("template-align-right")[0].performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onAllNodesWithTag("template-input")[0].performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onAllNodesWithTag("template-input")[0].performTextInput("جملة")
        rule.waitForIdle()
        rule.onAllNodesWithTag("template-use")[0].performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        val ok = studio == 1 && usedSpec.grad == "night" && usedSpec.pattern == "waves" &&
            usedSpec.font == "serif" && usedSpec.align == "right" && usedText.isNotBlank()
        Log.i(tag, "TEMPLATES_STUDIO ok=$ok studio=$studio")
        Log.i(tag, "TEMPLATES_STUDIO_PICK grad=" + usedSpec.grad + " pattern=" + usedSpec.pattern + " font=" + usedSpec.font + " align=" + usedSpec.align)
        Log.i(tag, "TEMPLATES_STUDIO_TEXT len=" + usedText.length)
        assertEquals(1, studio)
        assertEquals("night", usedSpec.grad)
        assertEquals("waves", usedSpec.pattern)
        assertEquals("serif", usedSpec.font)
        assertEquals("right", usedSpec.align)
        assertTrue(usedText.isNotBlank())
    }

    @Test
    fun theExportProducesARealSquareImage() {
        val spec = TemplateSpec(grad = "ocean", pattern = "grid", font = "bold", align = "center", size = 1.2f)
        val bmp = PostTemplates.renderCard("ونس على البحر", spec, px = 256)
        val w = bmp.width
        val h = bmp.height
        val corner = bmp.getPixel(2, 2)
        val center = bmp.getPixel(w / 2, h / 2)
        val painted = (0 until w step 8).sumOf { x ->
            (0 until h step 8).count { y -> bmp.getPixel(x, y) != corner }
        }
        val ok = w == 256 && h == 256 && painted > 50 && center != corner
        Log.i(tag, "TEMPLATES_BITMAP ok=$ok size=$w x $h painted=$painted corner=$corner center=$center")
        assertEquals(256, w)
        assertEquals(256, h)
        assertTrue("الصورة فيها رسم مش لون واحد", painted > 50)
        bmp.recycle()
    }

    @Test
    fun theStudioOutputBecomesARealImageFile() {
        val ctx = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val spec = TemplateSpec(grad = "rose", pattern = "dots", font = "black", align = "right", size = 1f)
        val file = PostTemplates.saveCard(ctx, "بطاقة من الاستوديو", spec, px = 540)
        val bytes = file?.length() ?: 0L
        val decoded = file?.let { android.graphics.BitmapFactory.decodeFile(it.absolutePath) }
        val w = decoded?.width ?: 0
        val h = decoded?.height ?: 0
        val ok = file != null && file.exists() && bytes > 1000 && w == 540 && h == 540
        Log.i(tag, "TEMPLATES_SAVE ok=$ok file=" + (file?.name ?: "null") + " bytes=" + bytes + " size=" + w + "x" + h)
        assertEquals(540, w)
        assertEquals(540, h)
        assertTrue("الملف مكتوب", bytes > 1000)
        decoded?.recycle()
        file?.delete()
    }
}
