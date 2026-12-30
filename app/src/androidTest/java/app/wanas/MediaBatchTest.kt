package app.wanas

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.Cutout
import app.wanas.data.SupabaseClient
import app.wanas.data.Watermark
import app.wanas.ui.AssistantScreen
import app.wanas.ui.CreatorScreen
import app.wanas.ui.CutoutScreen
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * دفعة الملف والوسائط بسلوك حقيقي:
 *  • بند ٢٥٩ مساعد ونس: الشاشة بتاخد سؤال وتتكتب فيه، وفيها وضع الصور.
 *  • بند ٢٦٠ توليد صور/فيديو: شاشة المبدع بتعرض بطاقاتها ورصيدها من السيرفر.
 *  • بند ٢٦١ التفريغ: الخوارزمية بتشيل الخلفية فعلًا (بيكسلات) وتسيب الموضوع.
 *  • بند ٣٠١ ختم اختياري على التفريغ: السويتش بيتغيّر حالته بالضغط.
 *  • بند ٣٠٠ الختم على الصور: بيرسم على البيكسلات، والنص المخصص بيغيّر الناتج.
 */
@RunWith(AndroidJUnit4::class)
class MediaBatchTest {

    private val tag = "WanasMediaBatch"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    private fun client(): SupabaseClient {
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        return c
    }

    private fun count(desc: String) =
        rule.onAllNodes(hasContentDescription(desc, substring = true), useUnmergedTree = true)
            .fetchSemanticsNodes().size

    private fun waitFor(desc: String, ms: Long = 25_000): Int {
        val deadline = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            val n = count(desc)
            if (n > 0) return n
            Thread.sleep(300)
        }
        return count(desc)
    }

    @Test
    fun assistantTakesAQuestionAndHasImageMode() {
        val c = client()
        rule.setContent { WanasTheme { WanasDirection { AssistantScreen(client = c, onBack = {}) } } }
        rule.waitForIdle()

        val screen = waitFor("مساعد ونس")
        val field = count("سؤال للمساعد")
        val send = count("ابعت للمساعد")
        val images = count("وضع الصور")
        Log.i(tag, "ASSISTANT screen=$screen field=$field send=$send image_mode=$images")
        assertTrue("شاشة المساعد لازم تفتح", screen >= 1)
        assertTrue("حقل السؤال موجود", field == 1)
        assertTrue("زرار الإرسال موجود", send == 1)
        assertTrue("وضع الصور موجود", images == 1)

        rule.onNode(hasContentDescription("سؤال للمساعد", substring = true), useUnmergedTree = true)
            .performTextInput("إيه أخبار اليوم؟")
        rule.waitForIdle()
        val typed = rule.onAllNodes(hasContentDescription("سؤال للمساعد", substring = true), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .mapNotNull { n -> n.config.getOrNull(SemanticsProperties.EditableText)?.text }
            .joinToString("|")
        Log.i(tag, "ASSISTANT typed='$typed'")
        assertTrue("السؤال لازم يتكتب في الحقل (كان '$typed')", typed.contains("إيه أخبار اليوم؟"))

        rule.onNode(hasContentDescription("وضع الصور", substring = true), useUnmergedTree = true).performClick()
        rule.waitForIdle()
        val stillThere = count("سؤال للمساعد")
        Log.i(tag, "ASSISTANT after_image_toggle field=$stillThere")
        assertTrue("الشاشة تفضل شغالة بعد تبديل وضع الصور", stillThere == 1)
        Log.i(tag, "ASSISTANT ok=true field=1 send=1 image_mode=1")
    }

    @Test
    fun creatorScreenShowsItsCardsAndBalance() {
        val c = client()
        rule.setContent { WanasTheme { WanasDirection { CreatorScreen(client = c, onBack = {}) } } }
        rule.waitForIdle()

        val balance = waitFor("الرصيد المتاح", 40_000)
        // الأرقام بتوصل من السيرفر بعد الرصيد — بنستنى الكروت نفسها مش لحظة الرصيد
        val cards = waitFor("بطاقة ", 40_000)
        Log.i(tag, "CREATOR balance=$balance cards=$cards")
        assertTrue("الرصيد لازم يظهر", balance >= 1)
        assertTrue("بطاقات المبدع لازم تظهر (كان $cards)", cards >= 2)
        Log.i(tag, "CREATOR ok=true cards=$cards balance=1")
    }

    @Test
    fun cutoutRemovesTheBackgroundAndKeepsTheSubject() {
        // صورة ٨٠×٨٠ بخلفية بيضا ومربع أحمر في النص
        val src = Bitmap.createBitmap(80, 80, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(src)
        canvas.drawColor(Color.WHITE)
        val p = Paint().apply { color = Color.RED }
        canvas.drawRect(28f, 28f, 52f, 52f, p)

        val (out, removed) = Cutout.removeBackground(src)
        val corner = out.getPixel(1, 1)
        val centre = out.getPixel(40, 40)
        val cornerAlpha = Color.alpha(corner)
        val centreAlpha = Color.alpha(centre)
        Log.i(tag, "CUTOUT removed=$removed corner_alpha=$cornerAlpha centre_alpha=$centreAlpha size=${out.width}x${out.height}")
        assertTrue("نسبة الإزالة لازم تكون أكبر من صفر (كان $removed)", removed > 0.2f)
        assertTrue("الكورنر (خلفية) لازم يبقى شفاف (كان alpha=$cornerAlpha)", cornerAlpha < 40)
        assertTrue("الموضوع في النص لازم يفضل ظاهر (كان alpha=$centreAlpha)", centreAlpha > 200)
        Log.i(tag, "CUTOUT ok=true removed=${"%.2f".format(removed)}")
    }

    @Test
    fun cutoutSealSwitchToggles() {
        rule.setContent { WanasTheme { WanasDirection { CutoutScreen(onBack = {}) } } }
        rule.waitForIdle()

        val screen = waitFor("تفريغ صورة")
        val row = count("سويتش الختم")
        Log.i(tag, "CUTOUT_SEAL screen=$screen row=$row")
        assertTrue("شاشة التفريغ لازم تفتح", screen >= 1)
        assertTrue("سويتش الختم موجود", row == 1)

        fun switchState(): ToggleableState? = rule
            .onAllNodes(hasContentDescription("حط الختم", substring = true), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .firstOrNull()
            ?.config?.getOrNull(SemanticsProperties.ToggleableState)

        val before = switchState()
        rule.onNode(hasContentDescription("حط الختم", substring = true), useUnmergedTree = true).performClick()
        rule.waitForIdle()
        val after = switchState()
        Log.i(tag, "CUTOUT_SEAL before=$before after=$after")
        assertTrue("السويتش لازم يكون له حالة (كان $before)", before != null)
        assertTrue("الضغط لازم يغيّر حالة السويتش ($before -> $after)", before != after)
        Log.i(tag, "CUTOUT_SEAL ok=true before=$before after=$after")
    }

    @Test
    fun watermarkChangesPixelsAndTakesACustomLine() {
        val src = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888)
        Canvas(src).drawColor(Color.WHITE)

        val plain = Watermark.onImage(ctx, src, "qa_user", null)
        val custom = Watermark.onImage(ctx, src, "qa_user", "نصي المخصص")

        fun changedFrom(a: Bitmap, b: Bitmap): Int {
            var n = 0
            for (y in 0 until a.height step 4) for (x in 0 until a.width step 4) {
                if (a.getPixel(x, y) != b.getPixel(x, y)) n++
            }
            return n
        }

        val marked = changedFrom(src, plain)
        val differs = changedFrom(plain, custom)
        Log.i(tag, "WATERMARK marked=$marked custom_diff=$differs size=${plain.width}x${plain.height}")
        assertTrue("الختم لازم يغيّر بيكسلات الصورة (كان $marked)", marked > 0)
        assertTrue("النص المخصص لازم يغيّر الناتج عن الختم الافتراضي (كان $differs)", differs > 0)
        Log.i(tag, "WATERMARK ok=true marked=$marked custom=$differs")
    }
}
