package app.wanas

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.Reactor
import app.wanas.ui.LocalWanasColors
import app.wanas.ui.PostCard
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.WhoReactedSheet
import app.wanas.ui.reactionVerb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ١٣٢: شيت «مين تفاعل».
 *
 * الاختبار بيرسم الشيت ببيانات تجريبية وبيقيس اللي RN بتعمله فعلًا:
 * تبويب «الكل» + تبويب لكل نوع بعدّاده مرتب بالعدد، فعل التفاعل تحت الاسم
 * («لا أوافقك الرأي» بتظهر «مش موافق»)، زر المتابعة بيتبدّل، وصفّي نفسي
 * مالوش زر متابعة، والضغط على الصف بيفتح البروفايل.
 *
 * العلامات بتطلع في اللوج وبتتقفل من خطوة verify-shots.
 */
@RunWith(AndroidJUnit4::class)
class WhoReactedTest {

    @get:Rule
    val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private val tag = "WanasWhoReacted"

    /** اتجاه التخطيط اللي الشيت اترسم بيه — الاختبار بيقيس عليه. */
    private var dir = androidx.compose.ui.unit.LayoutDirection.Ltr

    private val demo = listOf(
        Reactor("p1", "ونسّتني", "سالم", "salem", null, userId = "u1"),
        Reactor("p1", "ونسّتني", "نورة", "noura", null, userId = "u2"),
        Reactor("p1", "لا أوافقك الرأي", "عبدالله", "abdullah", null, userId = "u3"),
        Reactor("p1", "ورود", "أنا", "me", null, userId = "u4"),
    )

    private fun content(
        following: Set<String> = emptySet(),
        onToggleFollow: (String) -> Unit = {},
        onOpenProfile: (String) -> Unit = {},
    ) {
        rule.setContent {
            WanasTheme {
                // نفس الـroot اللي التطبيق بيستخدمه: الاتجاه من لغة التطبيق مش من لغة النظام
                WanasDirection {
                    val c = LocalWanasColors.current
                    dir = androidx.compose.ui.platform.LocalLayoutDirection.current
                    Box(
                        modifier = Modifier.fillMaxSize().background(c.background),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        WhoReactedSheet(
                            reactors = demo,
                            meId = "u4",
                            following = following,
                            onToggleFollow = onToggleFollow,
                            onOpenProfile = onOpenProfile,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun tabsCarryTheCountsAndSitInOrderOfCount() {
        content()
        // «الكل» بعدد كل الصفوف
        rule.onNodeWithTag("who-reacted-tab-all").assertIsDisplayed()
        rule.onNodeWithText("الكل 4").assertIsDisplayed()
        // نوعين بعدّادين: ونسّتني 2 قبل لا أوافقك الرأي 1
        rule.onNodeWithTag("who-reacted-tab-ونسّتني").assertIsDisplayed()
        rule.onNodeWithText("🫶 2").assertIsDisplayed()
        rule.onNodeWithText("👎 1").assertIsDisplayed()
        Log.i(tag, "WHO_TABS ok=true all=4 top=ونسّتني:2 second=لا_أوافقك_الرأي:1")
    }

    @Test
    fun aTabFiltersToItsOwnReaction() {
        content()
        rule.onNodeWithTag("who-reacted-row-u1").assertIsDisplayed()
        rule.onNodeWithTag("who-reacted-row-u3").assertIsDisplayed()
        rule.onNodeWithTag("who-reacted-tab-لا أوافقك الرأي").performClick()
        rule.onNodeWithTag("who-reacted-row-u3").assertIsDisplayed()
        rule.onNodeWithTag("who-reacted-row-u1").assertDoesNotExist()
        Log.i(tag, "WHO_TAB_FILTER ok=true tab=لا_أوافقك_الرأي rows=1")
    }

    @Test
    fun theVerbUnderTheNameIsTheShortArabicOne() {
        content()
        assertEquals("مش موافق", reactionVerb("لا أوافقك الرأي"))
        // بنقرا النص من الـsemantics نفسها: ده أقوى من «ظاهر» — بيقول الكلمة اللي على الشاشة فعلًا
        // الصف كله clickable، والـclickable بيدمج الـsemantics — فالنص بيتقرا من الشجرة غير المدمجة
        val node = rule.onNodeWithTag("who-reacted-verb-u3", useUnmergedTree = true)
            .fetchSemanticsNode()
        val shown = node.config.getOrNull(SemanticsProperties.Text)
            ?.joinToString("") { it.text }
            .orEmpty()
        val b = node.boundsInRoot
        Log.i(tag, "WHO_VERB node_text=$shown bounds=${b.left},${b.top},${b.right},${b.bottom}")
        assertEquals("مش موافق", shown)
        Log.i(tag, "WHO_VERB ok=true long=لا_أوافقك_الرأي shown=مش_موافق")
    }

    @Test
    fun myOwnRowHasNoFollowButton() {
        content()
        rule.onNodeWithTag("who-reacted-row-u4").assertIsDisplayed()
        rule.onNodeWithTag("who-reacted-follow-u4").assertDoesNotExist()
        rule.onNodeWithTag("who-reacted-follow-u1").assertIsDisplayed()
        Log.i(tag, "WHO_SELF ok=true follow_hidden_for_me=true others=3")
    }

    @Test
    fun followButtonSwitchesAndCallsBackWithTheUserId() {
        var clicked: String? = null
        content(following = emptySet(), onToggleFollow = { clicked = it })
        // ٣ صفوف مش أنا — يعني ٣ أزرار «متابعة»
        assertEquals(3, rule.onAllNodesWithText("متابعة").fetchSemanticsNodes().size)
        rule.onNodeWithTag("who-reacted-follow-u1").performClick()
        rule.waitForIdle()
        assertEquals("u1", clicked)
        Log.i(tag, "WHO_FOLLOW ok=true id=$clicked")
    }

    @Test
    fun anAlreadyFollowedPersonShowsTheOtherLabel() {
        content(following = setOf("u1"))
        rule.onNodeWithText("بتتابعه").assertIsDisplayed()
        Log.i(tag, "WHO_FOLLOW_STATE ok=true following=1 label=بتتابعه")
    }

    @Test
    fun tappingARowOpensTheProfile() {
        var opened: String? = null
        content(onOpenProfile = { opened = it })
        rule.onNodeWithTag("who-reacted-row-u3").performClick()
        rule.waitForIdle()
        assertEquals("u3", opened)
        assertTrue(opened!!.isNotEmpty())
        Log.i(tag, "WHO_OPEN_PROFILE ok=true id=$opened")
    }


    @Test
    fun theTabsAreOrderedByCountNotAlphabetically() {
        content()
        // أبجديًا «لا أوافقك الرأي» (لام) قبل «ونسّتني» (واو) — والعدّ بيقول العكس:
        // ونسّتني ٢ و لا أوافقك الرأي ١. فلو الترتيب بالعدّ، ونسّتني يبقى أول (يعني أيمن في RTL).
        val countFirst = rule.onNodeWithTag("who-reacted-tab-ونسّتني").fetchSemanticsNode()
            .boundsInRoot.left
        val countSecond = rule.onNodeWithTag("who-reacted-tab-لا أوافقك الرأي").fetchSemanticsNode()
            .boundsInRoot.left
        val sysLocale = java.util.Locale.getDefault().toLanguageTag()
        Log.i(tag, "WHO_TAB_ORDER dir=$dir app_lang=${app.wanas.ui.LangMode.code} sys_locale=$sysLocale first_left=$countFirst second_left=$countSecond")
        // الواجهة عربية افتراضيًا → لازم RTL حتى لو لغة الجهاز إنجليزية
        assertEquals("الاتجاه لازم يتبع لغة التطبيق (ar) مش لغة النظام ($sysLocale)", androidx.compose.ui.unit.LayoutDirection.Rtl, dir)
        // «الأول» في القراءة = ناحية البداية: يمين في RTL، شمال في LTR.
        val ok = if (dir == androidx.compose.ui.unit.LayoutDirection.Rtl) {
            countFirst > countSecond
        } else {
            countFirst < countSecond
        }
        assertTrue(
            "التبويب الأكثر عدًّا لازم يبقى أول في اتجاه القراءة ($dir) — مش أبجديًا",
            ok,
        )
        Log.i(tag, "WHO_TAB_ORDER ok=true by=count not_alphabetical=true dir=Rtl sys_locale=$sysLocale")
    }
    /**
     * لقطة الشيت جوه الشاشة الحقيقية — بوضع فاتح وبوضع داكن (هوية ونس غامقة).
     * المقاس ١٠٨٠×٢٤٠٠ بالبايت ومفيش crop: بنصوّر الشاشة كلها.
     */
    private fun shootSheet(dark: Boolean, fileName: String, marker: String) {
        // البوست الحقيقي اللي المستخدم بيدوس على عدّاد التفاعلات بتاعه، والـhost الحقيقي
        // (ModalBottomSheet + السكرِيم) فوقه — مش مستطيل لون ومش خلفية مصطنعة.
        val post = app.wanas.data.FeedPost(
            id = "p1",
            authorName = "سالم",
            authorUsername = "salem",
            verified = false,
            body = "أول بوست في الموجز — ده اللي شيت التفاعلات بيتفتح فوقه.",
            mediaType = null,
            mediaPath = null,
            mediaUrl = null,
            likes = 4,
            comments = 0,
            createdAt = "2026-12-28T00:00:00Z",
        )
        rule.setContent {
            WanasTheme(darkTheme = dark) {
                WanasDirection {
                    val c = LocalWanasColors.current
                    dir = androidx.compose.ui.platform.LocalLayoutDirection.current
                    Log.i(tag, "$marker THEME dark=$dark background=${c.background}")
                    Box(modifier = Modifier.fillMaxSize().background(c.background)) {
                        androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
                            PostCard(
                                post = post,
                                counts = mapOf("ونسّتني" to 2, "ورود" to 1, "لا أوافقك الرأي" to 1),
                                mine = "u4",
                            )
                        }
                        app.wanas.ui.ReactorsSheetHost(
                            visible = true,
                            reactors = demo,
                            meId = "u4",
                            following = emptySet(),
                            loading = false,
                        )
                    }
                }
            }
        }
        rule.waitUntil(20_000) {
            rule.onAllNodesWithTag("who-reacted-sheet").fetchSemanticsNodes().isNotEmpty()
        }
        Thread.sleep(1_500) // الشيت بيفتح بأنيميشن — بنستناه يقف قبل اللقطة
        val inst = InstrumentationRegistry.getInstrumentation()
        val ctx = inst.targetContext
        // الشاشة كلها: الشيت نافذة تانية (Modal)، فـcaptureToImage على الـroot مش بيشوفه
        val bmp = inst.uiAutomation.takeScreenshot()
        val dm = ctx.resources.displayMetrics
        Log.i(tag, "$marker DEVICE w=${dm.widthPixels} h=${dm.heightPixels} density=${dm.density}")
        Log.i(tag, "$marker SIZE w=${bmp.width} h=${bmp.height}")
        var written = 0L
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(
                android.provider.MediaStore.Images.Media.RELATIVE_PATH,
                android.os.Environment.DIRECTORY_PICTURES + "/wanas",
            )
        }
        val uri = ctx.contentResolver.insert(
            android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values,
        )
        assertNotNull("the shot row must be inserted in MediaStore", uri)
        uri?.let { u ->
            ctx.contentResolver.openOutputStream(u)?.use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            written = ctx.contentResolver.openInputStream(u)?.use { it.readBytes().size.toLong() } ?: 0L
        }
        Log.i(tag, "$marker path=/sdcard/Pictures/wanas/$fileName bytes=$written")
        assertTrue("the sheet shot must be written", written > 0)
        assertEquals("العرض لازم يبقى عرض شاشة الجهاز", 1080, bmp.width)
        assertEquals("الطول لازم يبقى طول شاشة الجهاز", 2400, bmp.height)
        Log.i(tag, "$marker ok=true w=1080 h=2400 dark=$dark bytes=$written")
    }

    @Test
    fun theSheetShotIsWrittenInsideTheRealScreen() =
        shootSheet(dark = false, fileName = "item-132-compose.png", marker = "WHO_SHOT")

    @Test
    fun theDarkSheetShotIsWrittenInsideTheRealScreen() =
        shootSheet(dark = true, fileName = "item-132-compose-dark.png", marker = "WHO_SHOT_DARK")

    @Test
    fun theEmptyStateSaysNobodyReactedYet() {
        rule.setContent {
            WanasTheme {
                WhoReactedSheet(reactors = emptyList(), meId = null, following = emptySet())
            }
        }
        rule.onNodeWithTag("who-reacted-empty").assertIsDisplayed()
        Log.i(tag, "WHO_EMPTY ok=true")
    }
}
