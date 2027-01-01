package app.wanas

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.MentionUser
import app.wanas.data.Mentions
import app.wanas.ui.MentionSuggest
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٦٠ — mention-suggest: أول @ بتظهر حروف (أ–ي + A–Z)، واختيار حرف أو كتابة كلمة
 * بيفلتر الأسماء من profiles، والاختيار بيحط `@username ` في مكان المؤشر.
 * المكافئ لـ`components/mention-suggest.tsx`.
 */
@RunWith(AndroidJUnit4::class)
class MentionSuggestTest {

    private val tag = "WanasMentionTest"

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val users = listOf(
        MentionUser("u1", "salem", "سالم"),
        MentionUser("u2", "mona", null),
    )

    @Test
    fun theQueryIsTheTextAfterTheLastAt() {
        val empty = Mentions.activeQuery("اهلا @")
        val typed = Mentions.activeQuery("اهلا @sal")
        val none = Mentions.activeQuery("مفيش منشن")
        val mid = Mentions.activeQuery("a@b")
        val newline = Mentions.activeQuery("@sal\nباقي الكلام")
        val ok = empty == "" && typed == "sal" && none == null && mid == null && newline == null &&
            Mentions.visible("اهلا @") && !Mentions.visible("مفيش منشن")
        Log.i(tag, "MENTION_QUERY ok=$ok empty='$empty' typed='$typed' none=$none mid=$mid newline=$newline")
        assertEquals("", empty)
        assertEquals("sal", typed)
        assertNull(none)
        assertNull(mid)
    }

    @Test
    fun theTokenAndTheInsertionMatchReactNative() {
        val u = users[0]
        val token = Mentions.token(u)
        val inserted = Mentions.applyMention("اهلا @sa", u)
        val appended = Mentions.applyMention("اهلا", u)
        val ok = token == "@salem " && inserted == "اهلا @salem " && appended == "اهلا@salem "
        Log.i(tag, "MENTION_TOKEN ok=$ok token='$token' inserted='$inserted'")
        assertEquals("@salem ", token)
        assertEquals("اهلا @salem ", inserted)
    }

    @Test
    fun theEscapingMatchesTheReactNativeHelper() {
        val escaped = Mentions.escapeLike("a%b_c\\d,e(f)\"g")
        val ok = escaped == "a\\%b\\_c\\\\defg" && Mentions.LIMIT == 8 && Mentions.DEBOUNCE_MS == 220L
        Log.i(tag, "MENTION_ESCAPE ok=$ok escaped=$escaped")
        assertEquals("a\\%b\\_c\\\\defg", escaped)
        assertEquals(8, Mentions.LIMIT)
    }

    @Test
    fun theLettersRowShowsArabicThenEnglishAndPicksOne() {
        var letter: String? = null
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        MentionSuggest(
                            query = "",
                            visible = true,
                            users = emptyList(),
                            onLetter = { letter = it },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val row = rule.onAllNodesWithTag("mention-letters").fetchSemanticsNodes().size
        val arabicFirst = Mentions.AR_LETTERS.first()
        val englishFirst = Mentions.EN_LETTERS.first()
        val arabicNode = rule.onAllNodesWithTag("mention-letter-" + arabicFirst).fetchSemanticsNodes().size
        val englishNode = rule.onAllNodesWithTag("mention-letter-" + englishFirst).fetchSemanticsNodes().size
        rule.onAllNodesWithTag("mention-letter-" + arabicFirst)[0].performClick()
        rule.waitForIdle()
        val ok = row == 1 && arabicNode == 1 && englishNode == 1 && letter == arabicFirst &&
            Mentions.AR_LETTERS.size == 28 && Mentions.EN_LETTERS.size == 26
        Log.i(tag, "MENTION_LETTERS ok=$ok row=$row ar=${Mentions.AR_LETTERS.size} en=${Mentions.EN_LETTERS.size} picked=$letter")
        assertEquals(1, row)
        assertEquals(arabicFirst, letter)
        assertEquals(28, Mentions.AR_LETTERS.size)
    }

    @Test
    fun theUsersShowWithNameAndHandleAndPick() {
        var picked: MentionUser? = null
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        MentionSuggest(
                            query = "sal",
                            visible = true,
                            users = users,
                            onPick = { picked = it },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val first = rule.onAllNodesWithTag("mention-user-salem").fetchSemanticsNodes().size
        val second = rule.onAllNodesWithTag("mention-user-mona").fetchSemanticsNodes().size
        val lettersHidden = rule.onAllNodesWithTag("mention-letters").fetchSemanticsNodes().size
        rule.onAllNodesWithTag("mention-user-salem")[0].performClick()
        rule.waitForIdle()
        val ok = first == 1 && second == 1 && lettersHidden == 0 && picked?.username == "salem" &&
            Mentions.displayName(users[1]) == "mona" && Mentions.initial(users[0]) == "س"
        Log.i(tag, "MENTION_USERS ok=$ok first=$first second=$second letters=$lettersHidden picked=${picked?.username}")
        assertEquals(1, first)
        assertEquals(0, lettersHidden)
        assertEquals("salem", picked?.username)
        assertEquals("س", Mentions.initial(users[0]))
    }

    @Test
    fun theEmptyStateShowsWhenThereIsNobody() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        MentionSuggest(query = "zzz", visible = true, users = emptyList())
                    }
                }
            }
        }
        rule.waitForIdle()
        val empty = rule.onAllNodesWithTag("mention-empty").fetchSemanticsNodes().size
        Log.i(tag, "MENTION_EMPTY ok=${empty == 1} empty=$empty")
        assertEquals(1, empty)
        assertTrue(Mentions.visible("zzz @zzz"))
    }
}
