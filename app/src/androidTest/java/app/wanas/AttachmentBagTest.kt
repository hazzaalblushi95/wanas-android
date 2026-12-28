package app.wanas

import android.graphics.Bitmap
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
import app.wanas.data.AttachmentBag
import app.wanas.data.BagKind
import app.wanas.data.BagLocation
import app.wanas.data.BagPayload
import app.wanas.data.ContactsResult
import app.wanas.data.PickedMedia
import app.wanas.data.SupabaseClient
import app.wanas.ui.AttachmentBagSheet
import app.wanas.ui.ChatScreen
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢١: «الحقيبة» — `rn/components/attachment-bag.tsx`.
 *
 * بيقيس: الـ٩ أنواع وترتيبها ونصوصها وألوانها مقابل ملف اتولّد من RN · قواعد الأهلية · إن
 * «رسالة مؤقتة» بتروح بمدة الاختفاء المختارة · إن «تفتح لمرة واحدة» بتروح بالمدة المختارة ·
 * وإن شيت الحقيبة موجود فعلًا في شاشة المحادثة الحقيقية.
 */
@RunWith(AndroidJUnit4::class)
class AttachmentBagTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasBag"

    private fun hex(c: Long) = String.format(java.util.Locale.US, "%06X", c and 0xFFFFFF)

    private fun diffPixels(a: Bitmap, b: Bitmap): Int {
        if (a.width != b.width || a.height != b.height) return -1
        val pa = IntArray(a.width * a.height)
        val pb = IntArray(b.width * b.height)
        a.getPixels(pa, 0, a.width, 0, 0, a.width, a.height)
        b.getPixels(pb, 0, b.width, 0, 0, b.width, b.height)
        var n = 0
        for (i in pa.indices) if (pa[i] != pb[i]) n++
        return n
    }

    @Test
    fun theNineOptionsMatchRnVerbatim() {
        rule.runOnUiThread { checkAgainstRn() }
    }

    private fun checkAgainstRn() {
        val ctx = InstrumentationRegistry.getInstrumentation().context
        val rn = JSONObject(ctx.assets.open("attachment_bag_rn.json").bufferedReader().use { it.readText() })
        val opts = rn.getJSONArray("options")
        val accent = rn.getJSONObject("accent")
        assertEquals("عدد الأنواع في RN", 9, opts.length())
        assertEquals("عدد الأنواع في الكود", 9, AttachmentBag.OPTIONS.size)
        for (i in 0 until opts.length()) {
            val o = opts.getJSONObject(i)
            val mine = AttachmentBag.OPTIONS[i]
            assertEquals("ترتيب النوع $i", o.getString("kind"), mine.kind.key)
            assertEquals("نص النوع $i", o.getString("label"), mine.label)
            assertEquals("إيموجي النوع $i", o.getString("emoji"), mine.emoji)
            val a = accent.getJSONObject(mine.kind.key)
            assertEquals("لون النوع $i", a.getString("color").removePrefix("#").uppercase(), hex(AttachmentBag.accent(mine.kind).color))
            assertEquals("أيقونة النوع $i", a.getString("icon"), AttachmentBag.accent(mine.kind).icon)
        }
        assertEquals("مدد العرض", rn.getJSONArray("onceSeconds").length(), AttachmentBag.ONCE_SECONDS.size)
        assertEquals("اختيارات الموعد", rn.getJSONArray("scheduledMinutes").length(), AttachmentBag.SCHEDULED_MINUTES.size)
        assertEquals("خيارات الاختفاء", rn.getJSONArray("temporary").length(), AttachmentBag.TEMPORARY.size)
        Log.i(tag, "BAG_OPTIONS ok=true options=9 accent=9")
    }

    @Test
    fun theRulesForSendingMatchRn() {
        assertTrue("صورة من غير ملف ممنوعة", !AttachmentBag.canSubmit(BagKind.image, false, false, false, "", false, false))
        assertTrue("صورة بملف مسموحة", AttachmentBag.canSubmit(BagKind.image, true, false, false, "", false, false))
        assertTrue("موقع بلا موقع ممنوع", !AttachmentBag.canSubmit(BagKind.location, false, false, false, "", false, false))
        assertTrue("جهة اتصال بجهة مسموحة", AttachmentBag.canSubmit(BagKind.contact, false, false, true, "", false, false))
        assertTrue("مجدولة من غير نص ممنوعة", !AttachmentBag.canSubmit(BagKind.scheduled, false, false, false, "  ", false, true))
        assertTrue("مجدولة من غير موعد ممنوعة", !AttachmentBag.canSubmit(BagKind.scheduled, false, false, false, "نص", false, false))
        assertTrue("مجدولة بنص وموعد مسموحة", AttachmentBag.canSubmit(BagKind.scheduled, false, false, false, "نص", false, true))
        assertTrue("مؤقتة من غير نص ممنوعة", !AttachmentBag.canSubmit(BagKind.temporary, false, false, false, "", false, false))
        assertTrue("ترجمة من غير ترجمة ممنوعة", !AttachmentBag.canSubmit(BagKind.translate, false, false, false, "نص", false, false))
        assertTrue("ترجمة بترجمة مسموحة", AttachmentBag.canSubmit(BagKind.translate, false, false, false, "نص", true, false))
        assertEquals("الملف الكبير مرفوض", AttachmentBag.ERR_TOO_BIG, AttachmentBag.validateMedia(PickedMedia("u", "a", "image/jpeg", 301L * 1024 * 1024)))
        assertEquals("النوع الغريب مرفوض", AttachmentBag.ERR_MIME, AttachmentBag.validateMedia(PickedMedia("u", "a", "nonsense/thing", 10)))
        // RN بيقبل أي application/* — فده لازم يعدي زي الأصل بالحرف
        assertEquals("application/* مسموح زي RN", null, AttachmentBag.validateMedia(PickedMedia("u", "a.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", 10)))
        assertEquals("نص الموقع زي RN", "📍 30.0444, 31.2357", AttachmentBag.bodyFor(BagPayload(BagKind.location, location = BagLocation(30.04442, 31.23571))))
        Log.i(tag, "BAG_RULES ok=true cases=13")
    }

    @Test
    fun theTemporaryMessageCarriesItsDisappearWindow() {
        var sent: BagPayload? = null
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        AttachmentBagSheet(
                            visible = true,
                            onClose = {},
                            onSend = { sent = it },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val shown = AttachmentBag.OPTIONS.count { rule.onAllNodesWithTag("bag-option-" + it.kind.key).fetchSemanticsNodes().isNotEmpty() }
        assertEquals("الشبكة فيها ٩ أنواع", 9, shown)
        rule.onNodeWithTag("bag-option-temporary").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("bag-caption").performTextInput("هختفي بعد يوم")
        rule.onNodeWithTag("bag-temp-240000").performClick()
        rule.onNodeWithTag("bag-send").performClick()
        rule.waitForIdle()
        val p = sent
        assertNotNull("الرسالة المؤقتة اتبعتت", p)
        assertEquals("النوع مؤقتة", BagKind.temporary, p!!.kind)
        assertEquals("النص زي ما اتكتب", "هختفي بعد يوم", p.body)
        assertEquals("مدة الاختفاء المختارة", "24:00:00", p.disappearAfter)
        Log.i(tag, "BAG_TEMPORARY ok=true disappear=${p.disappearAfter}")
    }

    @Test
    fun theOnceViewToggleCarriesTheChosenWindow() {
        var sent: BagPayload? = null
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        AttachmentBagSheet(
                            visible = true,
                            onClose = {},
                            onSend = { sent = it },
                            pickMedia = { PickedMedia("content://qa/1.jpg", "1.jpg", "image/jpeg", 1024L) },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("bag-option-image").performClick()
        rule.waitForIdle()
        // تشخيص: هل الشيت دخل شاشة المعاينة أصلًا؟
        val pane = rule.onAllNodesWithTag("bag-change").fetchSemanticsNodes().size
        Log.i(tag, "BAG_DIAG pane=$pane change=$pane caption=" + rule.onAllNodesWithTag("bag-caption").fetchSemanticsNodes().size +
            " error=" + rule.onAllNodesWithTag("bag-error").fetchSemanticsNodes().size +
            " file=" + rule.onAllNodesWithTag("bag-file-name").fetchSemanticsNodes().size +
            " options=" + AttachmentBag.OPTIONS.count { rule.onAllNodesWithTag("bag-option-" + it.kind.key).fetchSemanticsNodes().isNotEmpty() })
        rule.waitUntil(8_000) { rule.onAllNodesWithTag("bag-file-name").fetchSemanticsNodes().isNotEmpty() }
        assertTrue("اسم الملف ظاهر في المعاينة", rule.onAllNodesWithTag("bag-file-name").fetchSemanticsNodes().isNotEmpty())
        rule.onNodeWithTag("bag-once").performClick()
        rule.waitUntil(8_000) { rule.onAllNodesWithTag("bag-once-30").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("bag-once-30").performClick()
        rule.onNodeWithTag("bag-caption").performTextInput("صورة الغروب")
        rule.onNodeWithTag("bag-send").performClick()
        rule.waitForIdle()
        val p = sent
        assertNotNull("الصورة اتبعتت", p)
        assertEquals("النوع صورة", BagKind.image, p!!.kind)
        assertTrue("معلّمة «تفتح لمرة واحدة»", p.onceView)
        assertEquals("المدة المختارة", 30, p.onceSeconds)
        assertEquals("الملف راح مع الحمولة", "1.jpg", p.media?.name)
        assertEquals("التعليق راح", "صورة الغروب", p.body)
        Log.i(tag, "BAG_ONCE ok=true seconds=${p.onceSeconds} media=1")
    }

    @Test
    fun theChatScreenShowsTheBagAndItOpens() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val client = SupabaseClient(ctx)
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    ChatScreen(client = client, peerId = "qa-peer", peerName = "QA", onBack = {})
                }
            }
        }
        rule.waitForIdle()
        val buttons = rule.onAllNodesWithTag("bag-open").fetchSemanticsNodes().size
        assertEquals("زر الحقيبة موجود في شاشة المحادثة", 1, buttons)
        val instr = InstrumentationRegistry.getInstrumentation()
        val ui = instr.uiAutomation
        val before = ui.takeScreenshot() ?: error("الشاشة مااتصورتش")
        rule.onNodeWithTag("bag-open").performClick()
        rule.waitForIdle()
        Thread.sleep(900)
        val after = ui.takeScreenshot() ?: error("الشاشة مااتصورتش بعد الفتح")
        val changed = diffPixels(before, after)
        assertTrue("الحقيبة لازم تبان على الشاشة (فرق=$changed)", changed > before.width * before.height / 20)
        Log.i(tag, "BAG_IN_CHAT ok=true button=1 diff=$changed")
    }

    @Test
    fun theTwoBagPermissionsAreDeclaredAndNothingBackground() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, android.content.pm.PackageManager.GET_PERMISSIONS)
        val declared = (info.requestedPermissions ?: emptyArray()).toSet()
        assertTrue("إذن الموقع معلن في المانيفست", declared.contains(android.Manifest.permission.ACCESS_FINE_LOCATION))
        assertTrue("إذن جهات الاتصال معلن في المانيفست", declared.contains(android.Manifest.permission.READ_CONTACTS))
        assertTrue("مفيش وصول موقع في الخلفية", !declared.contains("android.permission.ACCESS_BACKGROUND_LOCATION"))
        Log.i(tag, "BAG_PERMS ok=true fine=1 contacts=1 background=0")
    }

    @Test
    fun refusingThePermissionsShowsRnMessageAndDoesNotCrash() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        AttachmentBagSheet(
                            visible = true,
                            onClose = {},
                            onSend = {},
                            locate = { null },
                            contacts = { ContactsResult(denied = true) },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("bag-option-location").performClick()
        rule.waitForIdle()
        Log.i(tag, "BAG_DIAG2 change=" + rule.onAllNodesWithTag("bag-change").fetchSemanticsNodes().size +
            " caption=" + rule.onAllNodesWithTag("bag-caption").fetchSemanticsNodes().size +
            " error=" + rule.onAllNodesWithTag("bag-error").fetchSemanticsNodes().size +
            " options=" + AttachmentBag.OPTIONS.count { rule.onAllNodesWithTag("bag-option-" + it.kind.key).fetchSemanticsNodes().isNotEmpty() })
        rule.waitUntil(8_000) { rule.onAllNodesWithTag("bag-error").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText(AttachmentBag.ERR_LOCATION_PERM).assertExists()
        rule.onNodeWithTag("bag-option-contact").performClick()
        rule.waitUntil(8_000) { rule.onAllNodesWithText(AttachmentBag.ERR_CONTACTS_PERM).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText(AttachmentBag.ERR_CONTACTS_PERM).assertExists()
        assertEquals(
            "الشبكة لسه موجودة بعد الرفض",
            9,
            AttachmentBag.OPTIONS.count { rule.onAllNodesWithTag("bag-option-" + it.kind.key).fetchSemanticsNodes().isNotEmpty() },
        )
        Log.i(tag, "BAG_DENIED ok=true location=1 contacts=1")
    }
}
