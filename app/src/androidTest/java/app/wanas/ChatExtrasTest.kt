package app.wanas

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import app.wanas.ui.ChatThemeOrder
import app.wanas.ui.ChatThemeSurface
import app.wanas.ui.Routes
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.readTickGlyph
import app.wanas.ui.readTickLabel
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * قياس بنود المحادثة اللي دليلها كان غلط (بند ٢٢٨ · ٢٥١ · ٢٥٤):
 *  ١) خمس ثيمات للمحادثة — كل ثيم بيتطبق فعلاً وله لون مختلف (بالبكسل).
 *  ٢) علامات القراءة — العلامة والتسمية بيتغيّروا مع حالة الرسالة (دالة نقية).
 *  ٣) تحقق بخطوتين — الراوت الحقيقي بيرسم شاشة فيها محتوى، مش placeholder.
 *
 * الماركرات: CHAT_THEMES · READ_TICKS · TWO_FACTOR
 */
@RunWith(AndroidJUnit4::class)
class ChatExtrasTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasChatExtras"
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private fun shoot(name: String, bmp: Bitmap): Long {
        return try {
            ctx.contentResolver.delete(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                MediaStore.Images.Media.DISPLAY_NAME + "=?",
                arrayOf(name),
            )
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/wanas")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return 0L
            ctx.contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            ctx.contentResolver.update(uri, values, null, null)
            ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().size.toLong() } ?: 0L
        } catch (t: Throwable) {
            Log.w(tag, "shot failed $name: ${t.message}")
            0L
        }
    }

    /** خمس ثيمات، كل واحد بيتطبق وله لون خلفية مختلف فعلاً. */
    @Test
    fun fiveChatThemesAreRealAndDifferent() {
        var index by mutableStateOf(0)
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    val theme = ChatThemeOrder[index.coerceIn(0, ChatThemeOrder.size - 1)]
                    Box(Modifier.fillMaxSize()) {
                        ChatThemeSurface(theme = theme, modifier = Modifier.size(64.dp).testTag("surface")) {}
                    }
                }
            }
        }
        rule.waitForIdle()
        Thread.sleep(300)

        val colors = ArrayList<Int>()
        var shots = 0
        for (i in ChatThemeOrder.indices) {
            index = i
            rule.waitForIdle()
            Thread.sleep(250)
            val bmp = rule.onNodeWithTag("surface").captureToImage().asAndroidBitmap()
            colors.add(bmp.getPixel(bmp.width / 2, bmp.height / 2))
            if (shoot("chat-theme-${ChatThemeOrder[i].id}.png", bmp) > 0) shots++
        }
        val distinct = colors.distinct().size
        val ok = ChatThemeOrder.size == 5 && distinct == 5 && shots == 5
        Log.i(tag, "CHAT_THEMES ok=$ok themes=${ChatThemeOrder.size} distinct=$distinct shots=$shots")
        assertTrue("خمس ثيمات مختلفة", ok)
    }

    /** العلامة والتسمية بيتغيّروا مع الحالة — الدالة اللي الشاشة بترسم بيها فعلاً. */
    @Test
    fun readTicksChangeWithMessageState() {
        val sentGlyph = readTickGlyph(read = false, delivered = false)
        val deliveredGlyph = readTickGlyph(read = false, delivered = true)
        val readGlyph = readTickGlyph(read = true, delivered = true)
        val sentLabel = readTickLabel(read = false, delivered = false)
        val deliveredLabel = readTickLabel(read = false, delivered = true)
        val readLabel = readTickLabel(read = true, delivered = true)

        val oneTick = sentGlyph == "\u2713"
        val twoTicks = deliveredGlyph == "\u2713\u2713" && readGlyph == "\u2713\u2713"
        val labels = sentLabel == "اتبعتت" && deliveredLabel == "اتسلمت" && readLabel == "اتقرأت"
        val changed = sentGlyph != deliveredGlyph
        val ok = oneTick && twoTicks && labels && changed
        Log.i(
            tag,
            "READ_TICKS ok=$ok one=$oneTick two=$twoTicks label=$labels changed=$changed" +
                " glyphs=${sentGlyph}|${deliveredGlyph} labels=${sentLabel}|${deliveredLabel}|${readLabel}",
        )
        assertTrue("علامات القراءة بتتغيّر مع الحالة", ok)
    }

    /** راوت التحقق بخطوتين الحقيقي بيرسم شاشة فيها محتوى، مش placeholder. */
    @Test
    fun twoFactorScreenRendersRealContent() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            val args = InstrumentationRegistry.getArguments()
            assertTrue(
                "دخول QA",
                client.signIn(args.getString("QA_EMAIL") ?: "", args.getString("QA_PASSWORD") ?: "").isSuccess,
            )
        }
        rule.setContent {
            WanasTheme {
                WanasDirection { Routes.resolve("/two-factor", client, onBack = {}) }
            }
        }
        rule.waitForIdle()
        var texts: List<String> = emptyList()
        var tries = 0
        while (tries < 20) {
            Thread.sleep(500)
            rule.waitForIdle()
            texts = rule.onAllNodes(hasText("", substring = true), useUnmergedTree = true)
                .fetchSemanticsNodes()
                .mapNotNull { n -> n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)?.joinToString(" ") }
                .distinct()
            if (texts.size >= 3) break
            tries++
        }
        val placeholders = listOf("قيد التنفيذ", "قريبًا", "NotReady", "قريبا")
        val hasPlaceholder = texts.any { t -> placeholders.any { t.contains(it) } }
        val ok = texts.size >= 3 && !hasPlaceholder
        Log.i(tag, "TWO_FACTOR ok=$ok nodes=${texts.size} placeholder=$hasPlaceholder sample=${texts.take(3).joinToString(" | ").take(90)}")
        assertTrue("شاشة التحقق بخطوتين بترسم محتوى", ok)
    }
}
