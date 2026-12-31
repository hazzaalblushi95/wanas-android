package app.wanas

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.FeedPost
import app.wanas.ui.PICKER_PAD_DP
import app.wanas.ui.PostCard
import app.wanas.ui.REACTION_PICKER_ORDER
import app.wanas.ui.ReactionPicker
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.pickerTypeAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ١٦: مكوّن ReactionPicker — `rn/components/ReactionPicker.tsx`.
 *
 * بيقيس التلاتة اللي بيفرقوا: ترتيب الـ٩ تفاعلات زي RN، إن الضغط في خانة معيّنة بيختار
 * **التفاعل اللي في الخانة دي** (والسحب كمان)، وإن اسم التفاعل بيظهر فوقه والنقطة تحت
 * التفاعل الحالي.
 */
@RunWith(AndroidJUnit4::class)
class ReactionPickerTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasPicker"

    private val rnOrder = listOf(
        "لا أوافقك الرأي", "سخسخني", "أبكاني", "أدعمه", "أحببته", "مبهر", "أثر فيّ", "ورود", "ونسّتني",
    )

    @Test
    fun theOrderAndTheMappingAreTheRnOnes() {
        assertEquals("ترتيب الـ٩ زي RN", rnOrder, REACTION_PICKER_ORDER)
        // خانة ٠ على يسار الشريط زي RN بالظبط
        val pad = 36.75f
        val itemW = 100f
        for (i in 0 until 9) {
            val x = pad + i * itemW + itemW / 2f
            assertEquals("خانة $i", rnOrder[i], pickerTypeAt(x, itemW, pad))
        }
        assertNull("قبل الشريط بـ0.5 عنصر مفيش اختيار", pickerTypeAt(pad - 0.5f * itemW, itemW, pad))
        assertNull("بعد آخر عنصر مفيش اختيار", pickerTypeAt(pad + 9.5f * itemW, itemW, pad))
        Log.i(tag, "PICKER_ORDER ok=true types=9 first=${rnOrder.first()} middle=${rnOrder[4]}")
    }

    @Test
    fun theFingerPicksWhatIsUnderIt() {
        val picked = mutableListOf<String>()
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        ReactionPicker(
                            visible = true,
                            onSelect = { picked.add(it) },
                            onClose = { },
                            current = "مبهر",
                            reducedMotion = true,
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val node = rule.onNodeWithTag("reaction-picker").fetchSemanticsNode()
        val barW = node.size.width.toFloat()
        val barH = node.size.height.toFloat()
        val pad = with(rule.density) { PICKER_PAD_DP.dp.toPx() }
        val itemW = (barW - pad * 2f) / 9f
        fun centerOf(i: Int) = Offset(pad + i * itemW + itemW / 2f, barH / 2f)

        assertEquals("النقطة تحت التفاعل الحالي", 1, rule.onAllNodesWithTag("picker-dot").fetchSemanticsNodes().size)

        // ضغطة على الخانة الوسطى (٤) → «أحببته»
        rule.onNodeWithTag("reaction-picker").performTouchInput { click(centerOf(4)) }
        rule.waitForIdle()
        assertEquals("الضغطة على الخانة ٤", listOf("أحببته"), picked)

        // سحب من أول خانة لآخر خانة → «ونسّتني»
        rule.onNodeWithTag("reaction-picker").performTouchInput {
            down(centerOf(0))
            moveTo(centerOf(4))
            moveTo(centerOf(8))
            up()
        }
        rule.waitForIdle()
        assertEquals("السحب من ٠ لـ٨", listOf("أحببته", "ونسّتني"), picked)

        // الاسم بيظهر فوق الإصبع وهو ضاغط
        rule.onNodeWithTag("reaction-picker").performTouchInput { down(centerOf(2)) }
        rule.waitForIdle()
        val tips = rule.onAllNodesWithTag("picker-tip").fetchSemanticsNodes().size
        rule.onNodeWithTag("reaction-picker").performTouchInput { up() }
        rule.waitForIdle()
        assertEquals("اسم التفاعل بيظهر أثناء اللمس", 1, tips)

        Log.i(tag, "PICKER ok=true order=9 tap=4 drag=0to8 tip=$tips dot=1")
    }

    @Test
    fun theLongPressInPostCardOpensTheCapsule() {
        val picked = mutableListOf<String?>()
        val post = FeedPost(
            id = "p1",
            authorName = "ونس تجريبي",
            authorUsername = "wanas",
            verified = false,
            body = "منشور للاختبار",
            mediaType = null,
            mediaPath = null,
            mediaUrl = null,
            likes = 0,
            comments = 0,
            createdAt = null,
        )
        rule.setContent {
            // المحاكي في الـCI بيقفل حركة النظام، فبنحقن «مفيش تقليل حركة» عشان نقيس الانفجار
            androidx.compose.runtime.CompositionLocalProvider(app.wanas.ui.LocalReduceMotion provides false) {
                WanasTheme {
                    WanasDirection {
                        Box(Modifier.fillMaxSize()) {
                            PostCard(post = post, onToggleReaction = { picked.add(it) })
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        assertEquals(
            "الشريط مقفول في الأول",
            0,
            rule.onAllNodesWithTag("reaction-picker").fetchSemanticsNodes().size,
        )

        rule.onNodeWithContentDescription("زر التفاعل").performTouchInput { longClick() }
        rule.waitForIdle()
        val opened = rule.onAllNodesWithTag("reaction-picker").fetchSemanticsNodes().size
        assertEquals("الضغط الطويل في الكارت بيفتح الكبسولة", 1, opened)

        val node = rule.onNodeWithTag("reaction-picker").fetchSemanticsNode()
        val barW = node.size.width.toFloat()
        val barH = node.size.height.toFloat()
        val pad = with(rule.density) { PICKER_PAD_DP.dp.toPx() }
        val itemW = (barW - pad * 2f) / 9f
        // الانفجار بيعيش ٨٠٠ms، فبنقفل تقدّم الساعة عشان نقيسه قبل ما يختفي
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("reaction-picker").performTouchInput {
            click(Offset(pad + 4 * itemW + itemW / 2f, barH / 2f))
        }
        rule.mainClock.advanceTimeBy(120)
        // RN: الكبسولة بتفضل ظاهرة والانفجار بيشتغل ٨٠٠ms وبعدها بتقفل
        val burstNodes = rule.onAllNodesWithTag("reaction-burst").fetchSemanticsNodes().size
        val burstType = rule.onAllNodesWithContentDescription("انفجار تفاعل أحببته").fetchSemanticsNodes().size
        val capsuleDuringBurst = rule.onAllNodesWithTag("reaction-picker").fetchSemanticsNodes().size
        Log.i(tag, "BURST_WIRED burst=$burstNodes type=$burstType capsule=$capsuleDuringBurst")
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals("الاختيار من الكبسولة بيوصل للكارت", listOf<String?>("أحببته"), picked)
        assertEquals("انفجار التفاعل ظهر على الكارت", 1, burstNodes)
        assertEquals("الانفجار بنوع التفاعل اللي اتختار", 1, burstType)
        assertEquals("الكبسولة بتفضل ظاهرة والانفجار شغال (زي RN)", 1, capsuleDuringBurst)
        val closed = runCatching {
            rule.waitUntil(3_000) { rule.onAllNodesWithTag("reaction-picker").fetchSemanticsNodes().isEmpty() }
            true
        }.getOrDefault(false)
        val burstGone = rule.onAllNodesWithTag("reaction-burst").fetchSemanticsNodes().isEmpty()
        assertEquals("الكبسولة بتقفل بعد الانفجار", true, closed)
        assertEquals("الانفجار بيتشال بعد ما يخلص", true, burstGone)
        Log.i(tag, "PICKER_WIRED ok=true opened=$opened picked=${picked.firstOrNull()} closed_after_burst=1")
        Log.i(tag, "BURST_WIRED ok=true burst=1 type=1 auto_close=1")
    }
}
