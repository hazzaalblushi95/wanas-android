package app.wanas

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import app.wanas.data.PostMedia
import app.wanas.data.PostTagsRules
import app.wanas.data.TagStats
import app.wanas.data.TaggedPerson
import app.wanas.ui.AccountCard
import app.wanas.ui.TagChip
import app.wanas.ui.TagPeopleSheet
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.json.JSONObject

/** بند ٧٧ — وسوم المنشور: الشيب، كارت الحساب، ورقة الاختيار، وتحليل الوسوم. */
class PostTagsTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasPostTags"

    private fun person(id: String = "u1", username: String = "salem", name: String? = "سالم") =
        TaggedPerson(id = id, username = username, name = name)

    @Test
    fun theChipLabelsMatchReactNative() {
        val withName = PostTagsRules.chipLabel(person())
        val withoutName = PostTagsRules.chipLabel(person(name = null))
        val initial = PostTagsRules.initial(person())
        val more = PostTagsRules.moreLabel(2)
        val noMore = PostTagsRules.moreLabel(0)
        val user = PostTagsRules.userLine("salem")
        val follow = PostTagsRules.followLabel(false)
        val following = PostTagsRules.followLabel(true)
        val emptyStat = PostTagsRules.statValue(null)
        val stat = PostTagsRules.statValue(12)
        val doneEmpty = PostTagsRules.doneLabel(0)
        val doneTwo = PostTagsRules.doneLabel(2)
        val ok = withName == "سالم" && withoutName == "salem" && initial == "س" && more == "+2" &&
            noMore == null && user == "@salem" && follow == "متابعة" && following == "متابَع" &&
            emptyStat == "—" && stat == "12" && doneEmpty == "اختار حد الأول" && doneTwo == "وسم 2"
        Log.i(tag, "POSTTAGS_RULES ok=$ok chip=$withName/$withoutName more=$more done=$doneTwo")
        assertEquals("سالم", withName)
        assertEquals("+2", more)
        assertNull(noMore)
        assertEquals("وسم 2", doneTwo)
    }

    @Test
    fun theSearchFiltersAndToggles() {
        val rows = listOf(
            person(id = "u1", username = "salem", name = "سالم"),
            person(id = "u2", username = "mona", name = "منى"),
            person(id = "u3", username = "sara", name = null),
        )
        val byName = PostTagsRules.filterRows(rows, "منى", emptyList())
        val byUser = PostTagsRules.filterRows(rows, "sar", emptyList())
        val excluded = PostTagsRules.filterRows(rows, "", listOf("u2"))
        val allowed = PostTagsRules.filterRows(rows, "", emptyList(), setOf("u1", "u3"))
        val none = PostTagsRules.filterRows(rows, "zzz", emptyList())
        val picked = PostTagsRules.toggle(PostTagsRules.toggle(emptyList(), rows[0]), rows[0])
        val ok = byName.map { it.id } == listOf("u2") && byUser.map { it.id } == listOf("u3") &&
            excluded.map { it.id } == listOf("u1", "u3") && allowed.map { it.id } == listOf("u1", "u3") &&
            none.isEmpty() && picked.isEmpty()
        Log.i(tag, "POSTTAGS_FILTER ok=$ok byName=${byName.size} byUser=${byUser.size} excluded=${excluded.size} allowed=${allowed.size}")
        assertEquals(listOf("u2"), byName.map { it.id })
        assertEquals(listOf("u1", "u3"), excluded.map { it.id })
        assertTrue(none.isEmpty())
    }

    @Test
    fun theMediaJsonCarriesItsTags() {
        val json = JSONObject()
            .put("url", "chat-media/a.jpg")
            .put("type", "image")
            .put(
                "tags",
                org.json.JSONArray().put(
                    JSONObject().put("id", "u1").put("username", "salem").put("name", "سالم"),
                ).put(JSONObject().put("id", "u2").put("username", "mona")),
            )
        val media = PostMedia.fromJson(json)
        val roundTrip = media?.toJson()?.optJSONArray("tags")?.length()
        val ok = media != null && media.tags.size == 2 && media.tags[0].name == "سالم" &&
            media.tags[1].name == null && roundTrip == 2 && PostTagsRules.chipVisible(media.tags)
        Log.i(tag, "POSTTAGS_PARSE ok=$ok tags=${media?.tags?.size} round=$roundTrip")
        assertEquals(2, media?.tags?.size)
        assertEquals("salem", media?.tags?.get(0)?.username)
        assertEquals(2, roundTrip)
    }

    @Test
    fun theChipShowsTheNameAndTheExtraCount() {
        var opened = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        TagChip(person = person(), extra = 2, onPress = { opened++ })
                    }
                }
            }
        }
        rule.waitForIdle()
        val chip = rule.onAllNodesWithTag("tagchip").fetchSemanticsNodes().size
        val name = rule.onAllNodesWithTag("tagchip-name", useUnmergedTree = true).fetchSemanticsNodes().size
        val more = rule.onAllNodesWithTag("tagchip-more", useUnmergedTree = true).fetchSemanticsNodes().size
        rule.onAllNodesWithTag("tagchip")[0].performClick()
        rule.waitForIdle()
        val ok = chip == 1 && name == 1 && more == 1 && opened == 1
        Log.i(tag, "POSTTAGS_CHIP ok=$ok chip=$chip name=$name more=$more opened=$opened")
        assertEquals(1, chip)
        assertEquals(1, more)
        assertEquals(1, opened)
    }

    @Test
    fun theAccountCardShowsStatsAndReportsActions() {
        var follows = 0
        var openedProfile = ""
        var closed = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        AccountCard(
                            person = person(),
                            stats = TagStats(posts = 12, followers = 40, following = 7),
                            following = false,
                            onClose = { closed++ },
                            onToggleFollow = { follows++ },
                            onOpenProfile = { openedProfile = it },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val card = rule.onAllNodesWithTag("accountcard").fetchSemanticsNodes().size
        val posts = rule.onAllNodesWithTag("accountcard-stat-posts", useUnmergedTree = true).fetchSemanticsNodes().size
        val followBtn = rule.onAllNodesWithTag("accountcard-follow").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("accountcard-follow")[0].performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("accountcard-profile-row")[0].performClick()
        rule.waitForIdle()
        val ok = card == 1 && posts == 1 && followBtn == 1 && follows == 1 && openedProfile == "u1"
        Log.i(tag, "POSTTAGS_CARD ok=$ok card=$card posts=$posts follow=$follows profile=$openedProfile closed=$closed")
        assertEquals(1, card)
        assertEquals(1, follows)
        assertEquals("u1", openedProfile)
    }

    @Test
    fun theSheetPicksPeopleAndReturnsThem() {
        var done: List<TaggedPerson> = emptyList()
        var query = ""
        val rows = listOf(person(id = "u1", username = "salem", name = "سالم"), person(id = "u2", username = "mona", name = "منى"))
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        TagPeopleSheet(
                            visible = true,
                            rows = rows,
                            onQuery = { query = it },
                            onDone = { done = it },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val sheet = rule.onAllNodesWithTag("tagpeople-sheet").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("tagpeople-search")[0].performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("tagpeople-search")[0].performTextInput("mo")
        rule.waitForIdle()
        rule.onAllNodesWithTag("tagpeople-row-u2")[0].performClick()
        rule.waitForIdle()
        rule.onAllNodesWithTag("tagpeople-done")[0].performClick()
        rule.waitForIdle()
        val ok = sheet == 1 && query == "mo" && done.map { it.id } == listOf("u2")
        Log.i(tag, "POSTTAGS_SHEET ok=$ok sheet=$sheet query=$query done=${done.map { it.id }}")
        assertEquals(1, sheet)
        assertEquals("mo", query)
        assertEquals(listOf("u2"), done.map { it.id })
    }

    @Test
    fun anEmptySheetSaysSo() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        TagPeopleSheet(visible = true, rows = emptyList())
                    }
                }
            }
        }
        rule.waitForIdle()
        val empty = rule.onAllNodesWithTag("tagpeople-empty").fetchSemanticsNodes().size
        val ok = empty == 1
        Log.i(tag, "POSTTAGS_EMPTY ok=$ok empty=$empty")
        assertEquals(1, empty)
    }
}
