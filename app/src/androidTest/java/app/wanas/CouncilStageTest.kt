package app.wanas

import android.util.Log
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.ui.WanasTheme
import app.wanas.ui.pkg_c.CouncilInfo
import app.wanas.ui.pkg_c.CouncilPerson
import app.wanas.ui.pkg_c.Stage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٤٥ (صف ٢٤٦): المسرح — الضيوف والمتحدثون.
 *
 * RN (app/council/[id].tsx): المسرح = المضيف + المشرفين + المتحدثين بس،
 * والمستمعين في المدرّج. لواحق الأدوار «· مضيف» و«· مشرف»، والنص
 * «مفيش متحدثين على المرسح لسه» لما المسرح يبقى فاضي.
 *
 * الاختبار بيرسم نفس الـ`Stage` اللي الشاشة بترسمها ببيانات فيها مستمعين،
 * وبيعدّ اللي ظهر على المسرح من الشجرة نفسها — مش بيتأكد إن الـcomposable موجود.
 */
@RunWith(AndroidJUnit4::class)
class CouncilStageTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasCouncilStage"

    private val host = CouncilInfo(
        id = "room-1",
        title = "مجلس التجربة",
        topic = "موضوع المجلس",
        hostId = "u-host",
        hostName = "أبو محمد",
        hostUsername = "abu",
        hostAvatar = null,
        live = true,
        listeners = 7,
        visibility = "public",
        kind = "voice",
    )

    private fun person(id: String, name: String, role: String) =
        CouncilPerson(userId = id, name = name, username = null, avatar = null, role = role)

    /**
     * كل واحد على المسرح بياخد وصف «على المسرح · <الاسم>».
     * الفاصل «· » مقصود: من غيره العدّاد بيلقط كمان «السؤال المطروح على المسرح»
     * و«باقي على المسرح ٣» — وده كان بيخلي العدد +١ (اتكشف في ران 52270884881).
     */
    private fun stageNodes(): Int =
        rule.onAllNodesWithContentDescription("على المسرح · ", substring = true)
            .fetchSemanticsNodes().size

    @Test
    fun theStageShowsHostSpeakersAndModeratorsOnly() {
        val members = listOf(
            person("u-host", "أبو محمد", "host"),
            person("u-sp1", "سالم", "speaker"),
            person("u-sp2", "منى", "speaker"),
            person("u-mod", "خالد", "moderator"),
            person("u-l1", "مستمع ١", "listener"),
            person("u-l2", "مستمع ٢", "listener"),
            person("u-l3", "مستمع ٣", "listener"),
        )
        rule.setContent {
            WanasTheme {
                Stage(
                    info = host,
                    members = members,
                    me = "u-sp1",
                    picked = "هل السوق هيكمل طالع؟",
                    speakers = setOf("u-sp1", "u-sp2"),
                    avatarUrl = { null },
                )
            }
        }
        rule.waitForIdle()

        val onStage = stageNodes()
        Log.i(tag, "MAJLIS_STAGE_COUNT stage=$onStage members=${members.size} listeners=3")
        // المضيف + متحدثين + مشرف = ٤ — المستمعين التلاتة بره المسرح
        assertEquals("المسرح لازم يكون المضيف + متحدثين + مشرف بس", 4, onStage)

        // «انت» بدل اسمي أنا، ولاحقة «· مشرف» موجودة
        rule.onNodeWithContentDescription("على المسرح · انت", substring = true).assertExists()
        rule.onNodeWithContentDescription("على المسرح · خالد · مشرف", substring = true).assertExists()
        rule.onNodeWithContentDescription("على المسرح · أبو محمد · مضيف", substring = true).assertExists()
        // السؤال المطروح على المسرح
        rule.onNodeWithContentDescription("السؤال المطروح على المسرح").assertExists()
        // مفيش مستمع ظاهر على المسرح
        val listeners = rule.onAllNodesWithContentDescription("مستمع", substring = true)
            .fetchSemanticsNodes().size
        Log.i(tag, "MAJLIS_STAGE_LISTENERS shown=$listeners")
        assertEquals("المستمعين مش بيظهروا على المسرح", 0, listeners)

        Log.i(
            tag,
            "MAJLIS_STAGE ok=true stage=4 host=1 speakers=2 moderator=1 listeners_excluded=3" +
                " role_suffix=1 picked=1",
        )
    }

    @Test
    fun anEmptyStageSaysSo() {
        rule.setContent {
            WanasTheme {
                Stage(
                    info = null,
                    members = listOf(person("u-l1", "مستمع ١", "listener")),
                    me = null,
                    picked = null,
                    speakers = emptySet(),
                    avatarUrl = { null },
                )
            }
        }
        rule.waitForIdle()
        val onStage = stageNodes()
        rule.onNodeWithContentDescription("المسرح فاضي").assertExists()
        Log.i(tag, "MAJLIS_STAGE_EMPTY stage=$onStage empty_text=1")
        assertEquals("مفيش حد على المسرح", 0, onStage)
        Log.i(tag, "MAJLIS_STAGE ok=true empty=1")
    }

    @Test
    fun moreThanSevenOnStageCollapsesIntoAPlusCount() {
        val members = ArrayList<CouncilPerson>()
        for (i in 1..10) members.add(person("u-s$i", "متحدث $i", "speaker"))
        rule.setContent {
            WanasTheme {
                Stage(
                    info = null,
                    members = members,
                    me = null,
                    picked = null,
                    speakers = emptySet(),
                    avatarUrl = { null },
                )
            }
        }
        rule.waitForIdle()
        val onStage = stageNodes()
        Log.i(tag, "MAJLIS_STAGE_OVERFLOW stage=$onStage total=10")
        assertEquals("٧ على المسرح بس", 7, onStage)
        rule.onNodeWithContentDescription("باقي على المسرح ٣").assertExists()
        Log.i(tag, "MAJLIS_STAGE ok=true overflow=+3 shown=7")
    }
}
