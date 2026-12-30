package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import app.wanas.data.VideoFilter
import app.wanas.ui.Nav
import app.wanas.ui.VideoTab
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ١٣٤: تاب الفيديو (/video).
 *
 * كل فحص هنا بيقيس سلوك الشاشة على عميل حقيقي: الشرائح اللي بتظهر، الشريحة اللي
 * بتتعلّم كمختارة لما تتضغط، والمسارات اللي بتفتح لما تتضغط. مفيش فحص بيعدّي
 * بقيمة صفر أو بقيمة متساوية قبل وبعد.
 */
@RunWith(AndroidJUnit4::class)
class VideoTabTest {

    private val tag = "WanasVideoTabTest"
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var routes = mutableListOf<String>()

    @After
    fun cleanUp() {
        Nav.open = null
    }

    private fun client(): SupabaseClient {
        val c = SupabaseClient(ctx)
        if (!c.hasSession) {
            assertTrue("دخول QA", c.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        return c
    }

    private fun render(c: SupabaseClient) {
        Nav.open = { route -> routes.add(route); Log.i(tag, "VIDEO_ROUTE $route") }
        rule.setContent {
            WanasTheme { WanasDirection { VideoTab(client = c) } }
        }
        val deadline = System.currentTimeMillis() + 40_000
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            if (rule.onAllNodes(hasTestTag("video-search")).fetchSemanticsNodes().isNotEmpty()) return
            Thread.sleep(500)
        }
        Log.i(tag, "VIDEO_RENDER ready=false")
    }

    private fun count(desc: String) =
        rule.onAllNodes(hasContentDescription(desc)).fetchSemanticsNodes().size

    /** الشرائح بتتعرّف بالـtestTag مش بالوصف — عدّها بالـtag. */
    private fun chip(tag: String) =
        rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().size

    /** كل تصنيفات RN لازم تبقى شرائح، والضغط بينقل التحديد. */
    @Test
    fun everyRnCategoryHasAChipAndClickingSelectsIt() {
        val c = client()
        render(c)

        val all = chip("video-cat-all")
        val missing = VideoFilter.CATEGORIES.filter { chip("video-cat-" + it.first) == 0 }
        val present = VideoFilter.CATEGORIES.count { chip("video-cat-" + it.first) > 0 }
        Log.i(tag, "VIDEO_CATEGORIES total=${VideoFilter.CATEGORIES.size} present=$present all=$all missing=$missing")
        assertTrue("شريحة «الكل» لازم تكون موجودة", all == 1)
        assertTrue("كل تصنيفات RN لازم تبقى شرائح، الناقص: $missing", missing.isEmpty())

        // الشريحة الأخيرة برّه الشاشة — بنسحب ليها الأول وبعدين نضغط
        rule.onNode(hasTestTag("video-cat-other")).performScrollTo().performClick()
        val selDeadline = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < selDeadline) {
            rule.waitForIdle()
            if (rule.onAllNodes(hasTestTag("video-cat-other") and isSelected())
                    .fetchSemanticsNodes().isNotEmpty()) break
            Thread.sleep(500)
        }
        rule.waitForIdle()
        val otherOn = rule.onAllNodes(hasTestTag("video-cat-other") and isSelected())
            .fetchSemanticsNodes().isNotEmpty()
        val allOn = rule.onAllNodes(hasTestTag("video-cat-all") and isSelected())
            .fetchSemanticsNodes().isNotEmpty()
        Log.i(tag, "VIDEO_CATEGORY_SELECT other=$otherOn all=$allOn")
        assertTrue("الضغط على «أخرى» لازم يخليها مختارة", otherOn)
        assertTrue("«الكل» لازم تخرج من التحديد", !allOn)

        Log.i(tag, "VIDEO_CATEGORIES ok=true present=$present")
    }

    /** البحث بنص RN: بيكتب ويفلتر القايمة (أو يفضّيها لو مفيش تطابق). */
    @Test
    fun theSearchFieldUsesTheRnPlaceholderAndFilters() {
        val c = client()
        render(c)

        val placeholder = rule.onAllNodes(hasText("دوّر في المقاطع")).fetchSemanticsNodes().size
        Log.i(tag, "VIDEO_SEARCH placeholder=$placeholder")
        assertTrue("نص البحث لازم يكون نص RN «دوّر في المقاطع»", placeholder == 1)

        val before = c.videos().size
        rule.onNode(hasTestTag("video-search")).performTextInput("zzz-لا-شيء-" + System.currentTimeMillis())
        rule.waitForIdle()
        Thread.sleep(1200)
        rule.waitForIdle()
        val emptyText = rule.onAllNodes(hasText("مفيش فيديوهات لسه، ارفع أول فيديو وخلّي الناس تتفرج."))
            .fetchSemanticsNodes().size
        Log.i(tag, "VIDEO_SEARCH_FILTER before=$before empty_state=$emptyText")
        assertTrue("القايمة عند السيرفر فيها فيديوهات ($before)", before > 0)
        assertTrue("بحث مش مطابق لازم يطلّع رسالة RN الفاضية", emptyText == 1)
        Log.i(tag, "VIDEO_SEARCH ok=true before=$before")
    }

    /** «قصتك» و«ارفع فيديو» بيفتحوا نفس مسارات RN. */
    @Test
    fun theStoryChipAndTheUploadButtonOpenTheRnRoutes() {
        val c = client()
        render(c)

        val story = count("قصة قصتك")
        val upload = count("ارفع فيديو")
        Log.i(tag, "VIDEO_ACTIONS story=$story upload=$upload")
        assertTrue("شريحة «قصتك» لازم تظهر فوق البحث", story == 1)
        assertTrue("زرار «ارفع فيديو» لازم يظهر", upload == 1)

        routes.clear()
        rule.onNode(hasContentDescription("قصة قصتك")).performClick()
        rule.waitForIdle()
        Thread.sleep(400)
        rule.onNode(hasContentDescription("ارفع فيديو")).performClick()
        rule.waitForIdle()
        Thread.sleep(400)
        Log.i(tag, "VIDEO_ROUTES ${routes.joinToString(",")}")
        assertTrue("«قصتك» لازم يفتح /public-story/new", routes.contains("/public-story/new"))
        assertTrue("«ارفع فيديو» لازم يفتح /post/new", routes.contains("/post/new"))
        Log.i(tag, "VIDEO_ACTIONS ok=true routes=${routes.joinToString(",")}")
    }
}
