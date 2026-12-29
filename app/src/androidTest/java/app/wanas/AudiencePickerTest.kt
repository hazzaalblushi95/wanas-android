package app.wanas

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.AudiencePerson
import app.wanas.data.SupabaseClient
import app.wanas.data.AudiencePicker
import app.wanas.data.Expiry
import app.wanas.ui.AudiencePickerSheet
import app.wanas.ui.pkg_b.PostNewScreen
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٣: «مين يشوف» — `rn/components/audience-picker.tsx`.
 */
@RunWith(AndroidJUnit4::class)
class AudiencePickerTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasAudience"

    @Test
    fun theLabelsAndChipsMatchRn() {
        val ctx = InstrumentationRegistry.getInstrumentation().context
        val rn = JSONObject(ctx.assets.open("audience_picker_rn.json").bufferedReader().use { it.readText() })
        assertEquals("العنوان الافتراضي", rn.getString("title"), AudiencePicker.TITLE_DEFAULT)
        assertEquals("عنوان الدائرة", rn.getString("circleTitle"), AudiencePicker.TITLE_CIRCLE)
        assertEquals("نص الفاضي", rn.getString("empty"), AudiencePicker.EMPTY)
        assertEquals("نص سؤال الاختفاء", rn.getString("expiryLabel"), AudiencePicker.EXPIRY_LABEL)
        assertEquals("نص التوضيح", rn.getString("expiryHint"), AudiencePicker.EXPIRY_HINT)
        val chips = rn.getJSONArray("chips")
        assertEquals("عدد شرائح الاختفاء", 3, chips.length())
        for (i in 0 until chips.length()) {
            val pair = chips.getJSONArray(i)
            val mine = AudiencePicker.EXPIRY_CHIPS[i]
            assertEquals("مفتاح الشريحة $i", pair.getString(0), mine.first.key)
            assertEquals("نص الشريحة $i", pair.getString(1), mine.second)
        }
        assertEquals("زرار تمام", rn.getString("donePrefix") + "3)", AudiencePicker.doneLabel(3))
        Log.i(tag, "AUDIENCE_LABELS ok=true chips=3")
    }

    @Test
    fun theExpiryBecomesTheRightIsoTime() {
        val now = 1767000000000L
        assertEquals("لا = مفيش تاريخ", null, AudiencePicker.expiryToIso(now, Expiry.none))
        assertEquals("٢٤ ساعة", "2025-12-30T09:20:00.000Z", AudiencePicker.expiryToIso(now, Expiry.h24))
        assertEquals("٧ أيام", "2026-01-05T09:20:00.000Z", AudiencePicker.expiryToIso(now, Expiry.d7))
        Log.i(tag, "AUDIENCE_EXPIRY ok=true none=1 h24=1 d7=1")
    }

    @Test
    fun theChosenPeopleBecomeRowsForTheRightTable() {
        var sel = emptyList<String>()
        sel = AudiencePicker.toggle(sel, "u1")
        sel = AudiencePicker.toggle(sel, "u2")
        assertEquals("الاتنين اتضافوا بالترتيب", listOf("u1", "u2"), sel)
        sel = AudiencePicker.toggle(sel, "u1")
        assertEquals("اللي اتضاف بيتشال", listOf("u2"), sel)
        val rows = AudiencePicker.audienceRows("post-9", sel)
        assertEquals("صف لكل شخص", 1, rows.size)
        assertEquals("الصف مربوط بالمنشور", "post-9", rows[0].first)
        assertEquals("والمستخدم", "u2", rows[0].second)
        assertEquals("مفيش صفوف لقايمة فاضية", 0, AudiencePicker.audienceRows("post-9", emptyList()).size)
        assertEquals("جدول المنشور", "post_audience_members" to "post_id", AudiencePicker.tableFor(false))
        assertEquals("جدول القصة", "story_audience_members" to "story_id", AudiencePicker.tableFor(true))
        Log.i(tag, "AUDIENCE_ROWS ok=true toggle=1 rows=1")
    }

    @Test
    fun theSheetListsPeopleChecksThemAndCounts() {
        val selected = androidx.compose.runtime.mutableStateOf(listOf("p2"))
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        AudiencePickerSheet(
                            visible = true,
                            onClose = {},
                            selected = selected.value,
                            onChange = { selected.value = it },
                            initialPeople = listOf(AudiencePerson("p1", "نورة"), AudiencePerson("p2", "سالم")),
                            expiry = Expiry.none,
                            onExpiry = {},
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        assertTrue("الشيت ظاهر", rule.onAllNodesWithTag("audience", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        assertEquals("علامة واحدة مختارة في الأول", 1, rule.onAllNodesWithTag("audience-check-on", useUnmergedTree = true).fetchSemanticsNodes().size)
        rule.onNodeWithTag("audience-person-p1").performClick()
        rule.waitForIdle()
        assertEquals("الاختيار زاد لواحد زيادة", listOf("p2", "p1"), selected.value)
        assertEquals("زرار تمام بيعرض العدد الجديد", AudiencePicker.doneLabel(2), AudiencePicker.doneLabel(selected.value.size))
        assertEquals("علامتين اختيار", 2, rule.onAllNodesWithTag("audience-check-on", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals("٣ شرائح اختفاء", 3, listOf("none", "24h", "7d").count { rule.onAllNodesWithTag("audience-expiry-" + it).fetchSemanticsNodes().isNotEmpty() })
        Log.i(tag, "AUDIENCE_SHEET ok=true people=2 selected=2 chips=3")
    }

    @Test
    fun anEmptyFriendListSaysSoInsteadOfShowingNothing() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        AudiencePickerSheet(visible = true, onClose = {}, selected = emptyList(), onChange = {}, initialPeople = emptyList())
                    }
                }
            }
        }
        rule.waitForIdle()
        assertTrue("نص الفاضي ظاهر", rule.onAllNodesWithTag("audience-empty", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue("زرار تمام لسه موجود", rule.onAllNodesWithTag("audience-done").fetchSemanticsNodes().isNotEmpty())
        assertEquals("مفيش شرائح اخفاء", 0, listOf("none", "24h", "7d").count { rule.onAllNodesWithTag("audience-expiry-" + it).fetchSemanticsNodes().isNotEmpty() })
        Log.i(tag, "AUDIENCE_EMPTY ok=true empty=1 chips=0")
    }

    /** التوصيل الحقيقي: زر «مين يشوف» موجود في شاشة البوست، وبيفتح الشيت على الشاشة. */
    @Test
    fun thePostScreenHasTheAudienceChipAndItOpens() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val client = SupabaseClient(ctx)
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    PostNewScreen(client = client, onBack = {})
                }
            }
        }
        rule.waitForIdle()
        assertEquals("زر «مين يشوف» في شاشة البوست", 1, rule.onAllNodesWithTag("post-audience").fetchSemanticsNodes().size)
        val instr = InstrumentationRegistry.getInstrumentation()
        val ui = instr.uiAutomation
        val before = ui.takeScreenshot() ?: error("الشاشة مااتصورتش")
        rule.onNodeWithTag("post-audience").performClick()
        rule.waitForIdle()
        Thread.sleep(900)
        val after = ui.takeScreenshot() ?: error("الشاشة مااتصورتش بعد الفتح")
        var changed = 0
        if (before.width == after.width && before.height == after.height) {
            val pa = IntArray(before.width * before.height)
            val pb = IntArray(after.width * after.height)
            before.getPixels(pa, 0, before.width, 0, 0, before.width, before.height)
            after.getPixels(pb, 0, after.width, 0, 0, after.width, after.height)
            for (i in pa.indices) if (pa[i] != pb[i]) changed++
        }
        assertTrue("شيت «مين يشوف» لازم يبان (فرق=$changed)", changed > before.width * before.height / 20)
        Log.i(tag, "AUDIENCE_IN_POST ok=true chip=1 diff=$changed")
    }

    /**
     * الكتابة الحقيقية على السيرفر بجلسة QA (أمر main): بوست بجمهور محدود و`expires_at`،
     * قراءة رجوع من `posts`، صفوف `post_audience_members`، وبعدها تنضيف.
     */
    @Test
    fun theAudienceAndExpiryAreReallySavedToTheServer() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val me = client.profile()?.id
        assertTrue("معرّف حساب QA", me != null && me.isNotEmpty())
        val friends = runCatching { client.friendIds() }.getOrDefault(emptyList())
        val audience = friends.take(2).ifEmpty { listOf(me!!) }.distinct()
        val expires = AudiencePicker.expiryToIso(System.currentTimeMillis(), Expiry.h24)
        assertTrue("تاريخ الاختفاء", expires != null)
        Log.i(tag, "AUDIENCE_SAVE plan people=" + audience.size + " from=" + (if (friends.isEmpty()) "self" else "friends") + " expires=" + expires)

        val created = client.createPostReturningId(
            body = "QA audience " + System.currentTimeMillis(),
            audience = audience,
            expiresAt = expires,
        )
        assertTrue("البوست لازم يتكتب", created != null && created.isNotEmpty())
        val postId = created!!
        val storedExpires = client.postField(postId, "expires_at")
        val rows = client.postAudienceIds(postId)
        val cleaned = client.deletePostRow(postId)
        val gone = client.postField(postId, "expires_at") == null
        Log.i(
            tag,
            "AUDIENCE_SAVE stored=" + storedExpires + " rows=" + (rows?.size ?: -1) + " cleaned=" + cleaned + " gone=" + gone,
        )
        assertTrue("expires_at لازم يتخزن", storedExpires != null && storedExpires!!.take(16) == expires!!.take(16))
        assertEquals("صف لكل شخص في الجمهور", audience.size, rows?.size ?: -1)
        assertEquals("الجمهور اللي اتكتب", audience.toSet(), rows!!.toSet())
        assertTrue("تنضيف البوست", cleaned && gone)
        Log.i(
            tag,
            "AUDIENCE_SAVE ok=true expires=1 rows=" + audience.size + " readback=1 cleaned=1",
        )
    }

    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

}
