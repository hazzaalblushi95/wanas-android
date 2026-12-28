package app.wanas

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.AiCaption
import app.wanas.data.SupabaseClient
import app.wanas.ui.AiCaptionChip
import app.wanas.ui.AiCaptionSheet
import app.wanas.ui.ComposerSheet
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ١٩: كاتب الكابشن — `rn/components/ai-caption.tsx`.
 *
 * بيقيس: الـ٥ نبرات ونص الـprompt بالحرف زي RN · تنضيف رد السيرفر (ترقيم/نقاط/تنصيص/سطور
 * فاضية/أكتر من ٣) · والشيت نفسه بمولّد مزيّف (٣ اقتراحات، النبرة بتغيّر الـprompt،
 * والاختيار بيرجّع النص) · **والتوصيل الحقيقي**: شيب «كابشن ذكي» جوه شيت الكتابة بيفتح الشيت
 * والاختيار بيروح لخانة الكابشن.
 */
@RunWith(AndroidJUnit4::class)
class AiCaptionTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasAiCaption"

    @Test
    fun theTonesAndThePromptAreTheRnOnes() {
        assertEquals("٥ نبرات زي RN", 5, AiCaption.TONES.size)
        assertEquals(listOf("funny", "chill", "feels", "formal", "short"), AiCaption.TONES.map { it.key })
        assertEquals(listOf("هزار", "رايق", "مشاعر", "رسمي", "قصير"), AiCaption.TONES.map { it.label })
        assertEquals(
            listOf(
                "خفيفة ومرحة وفيها هزار مصري",
                "هادية ورايقة",
                "عاطفية وصادقة",
                "مهذبة ومحترمة",
                "قصيرة جدًا (جملة واحدة)",
            ),
            AiCaption.TONES.map { it.ask },
        )
        assertEquals("النبرة الافتراضية زي RN", "chill", AiCaption.DEFAULT_TONE)

        val about = "قهوة الصبح في الجونة"
        val expected = "اكتب 3 كابشنز قصيرة لمنشور على تطبيق اجتماعي، بالعامية المصرية، " +
            "نبرتها خفيفة ومرحة وفيها هزار مصري. كل كابشن في سطر لوحده، من غير ترقيم ولا شرح " +
            "ولا علامات تنصيص، وبحد أقصى 140 حرف لكل واحد. موضوع المنشور: " + about
        assertEquals("نص الـprompt زي RN بالحرف", expected, AiCaption.prompt("funny", about))

        val long = "ا".repeat(600)
        assertTrue("الموضوع بيتقص عند ٥٠٠ حرف زي RN", AiCaption.prompt("chill", long).endsWith("ا".repeat(500)))
        Log.i(tag, "AI_CAPTION_TEXT ok=true tones=5 prompt=1")
    }

    @Test
    fun theReplyIsCleanedLikeRn() {
        val numbered = AiCaption.parse("1. كابشن أول\n2) كابشن تاني\n- كابشن تالت\n4. كابشن رابع")
        assertEquals("أول ٣ بعد شيل الترقيم", listOf("كابشن أول", "كابشن تاني", "كابشن تالت"), numbered)
        val quoted = AiCaption.parse("«اقتباس»\n\"تنصيص\"\n\n  • نقطة  \n")
        assertEquals(listOf("اقتباس", "تنصيص", "نقطة"), quoted)
        assertEquals("رد فاضي", emptyList<String>(), AiCaption.parse("\n\n"))
        Log.i(tag, "AI_CAPTION_PARSE ok=true numbered=3 quoted=3")
    }

    @Test
    fun theSheetUsesTheChosenToneAndReturnsThePick() {
        var promptSeen = ""
        var picked: String? = null
        val reply = "أول كابشن\n2. تاني كابشن\n«تالت كابشن»"
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        AiCaptionSheet(
                            visible = true,
                            seed = "",
                            onClose = {},
                            onPick = { picked = it },
                            generate = { p ->
                                promptSeen = p
                                reply
                            },
                        )
                    }
                }
            }
        }
        rule.onNodeWithTag("ai-tone-short").performClick()
        rule.onNodeWithTag("ai-caption-topic").performTextInput("مشي على النيل")
        rule.onNodeWithTag("ai-caption-go").performClick()
        rule.waitForIdle()

        assertEquals("الـprompt استخدم النبرة المختارة والموضوع", AiCaption.prompt("short", "مشي على النيل"), promptSeen)
        for (i in 0 until 3) {
            assertEquals("اقتراح $i ظاهر", 1, rule.onAllNodesWithTag("ai-caption-opt-$i").fetchSemanticsNodes().size)
        }
        assertEquals("مفيش اقتراح رابع", 0, rule.onAllNodesWithTag("ai-caption-opt-3").fetchSemanticsNodes().size)
        rule.onNodeWithTag("ai-caption-opt-1").performClick()
        rule.waitForIdle()
        assertEquals("الاختيار بيرجّع النص النضيف", "تاني كابشن", picked)
        Log.i(tag, "AI_CAPTION_SHEET ok=true tone=short options=3 picked=1")
    }

    @Test
    fun theCaptionChipOpensTheSheetAndFillsTheText() {
        var caption = ""
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        AiCaptionChip(
                            currentText = caption,
                            onPick = { caption = it },
                            generate = { "كابشن من الكاتب\nتاني\nتالت" },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        assertEquals("الشيت مقفول في الأول", 0, rule.onAllNodesWithTag("ai-caption").fetchSemanticsNodes().size)
        rule.onNodeWithTag("composer-ai-caption").performClick()
        // الشيت نافذة تانية: بتتكوّن على الفريم اللي بعد الضغطة، فبنستنى ظهورها مش بنفترضه
        rule.waitUntil(8_000) { rule.onAllNodesWithTag("ai-caption").fetchSemanticsNodes().isNotEmpty() }
        val opened = rule.onAllNodesWithTag("ai-caption").fetchSemanticsNodes().size
        assertEquals("شيب «كابشن ذكي» بيفتح الشيت", 1, opened)
        rule.onNodeWithTag("ai-caption-topic").performTextInput("غروب")
        rule.onNodeWithTag("ai-caption-go").performClick()
        rule.waitUntil(8_000) { rule.onAllNodesWithTag("ai-caption-opt-0").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("ai-caption-opt-0").performClick()
        rule.waitUntil(8_000) { rule.onAllNodesWithTag("ai-caption").fetchSemanticsNodes().isEmpty() }
        assertEquals("الكابشن المختار بيرجع لصاحب الشيب", "كابشن من الكاتب", caption)
        assertEquals("الشيت بيتقفل بعد الاختيار", 0, rule.onAllNodesWithTag("ai-caption").fetchSemanticsNodes().size)
        Log.i(tag, "AI_CAPTION_WIRED ok=true opened=$opened picked=1 closed=1")
    }

    @Test
    fun theComposerActuallyShowsTheChip() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val client = SupabaseClient(ctx)
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        ComposerSheet(client = client, onClose = {}, onPosted = {})
                    }
                }
            }
        }
        rule.waitForIdle()
        val chips = rule.onAllNodesWithTag("composer-ai-caption").fetchSemanticsNodes().size
        assertEquals("شيب الكابشن موجود جوه شيت الكتابة الحقيقي", 1, chips)
        Log.i(tag, "AI_CAPTION_IN_COMPOSER ok=true chip=$chips")
    }
}
