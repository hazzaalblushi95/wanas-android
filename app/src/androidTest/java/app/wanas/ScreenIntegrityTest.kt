package app.wanas

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.SupabaseClient
import app.wanas.ui.HomeShell
import app.wanas.ui.Routes
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * فحص نزاهة الشاشات — الدفعة الأولى (١١ شاشة: الموجز الأول، وبعده المحادثات والباقي).
 *
 * لكل شاشة:
 * ١) بتفتح بالراوت الحقيقي على جلسة QA مسجّلة الدخول.
 * ٢) مفيش placeholder (لا NotReadyScreen ولا «قيد التنفيذ» ولا «قريبًا»).
 * ٣) محتوى حقيقي: نصوص على الشجرة + **نص من صف حقيقي على السيرفر لازم يبان**.
 *    الحالة الفاضية أو السبينر مش نجاح.
 * ٤) الاتجاه RTL.
 * ٥) لقطة PNG باسمها في المعرض، والسكربت بيسحبها وبيتحقق من حجمها.
 *
 * الماركر: SCREEN_<slug> ok=true nodes=N data=D rtl=1 expect=1 shot=<bytes>
 */
@RunWith(AndroidJUnit4::class)
class ScreenIntegrityTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasScreenAudit"
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    private val placeholderTexts = listOf("قيد التنفيذ", "قريبًا", "قريبا", "مبنعرضش حاجة ناقصة")
    private val emptyTexts = listOf("مفيش", "لا يوجد", "تعذّر", "خطأ", "حصل خطأ")

    private data class Screen(
        val slug: String,
        val route: String,
        val needsData: Boolean,
        val probe: (SupabaseClient) -> Int,
        /** نصوص من صفوف حقيقية على السيرفر — واحد منها لازم يظهر في الشجرة. */
        val candidates: (SupabaseClient) -> List<String> = { emptyList() },
        /** خطوة إضافية على الشاشة قبل القياس (زي كتابة بحث). */
        val action: () -> Unit = {},
    )

    private fun batch(client: SupabaseClient): List<Screen> {
        val me = client.profile()
        val myId = me?.id ?: ""
        val myName = me?.displayName ?: me?.username ?: ""
        val myUsername = me?.username ?: ""
        val feed = runCatching { client.feed(limit = 10) }.getOrDefault(emptyList())
        val post = feed.firstOrNull()
        val saved = runCatching { client.savedPosts(limit = 5) }.getOrDefault(emptyList())
        val visitors = runCatching { client.visitors() }.getOrDefault(emptyList())
        val medals = runCatching { client.medalsOverview() }.getOrDefault(emptyList())
        val pages = runCatching { client.myPages() + client.otherPages() }.getOrDefault(emptyList())
        val squads = runCatching { client.mySquads() }.getOrDefault(emptyList())
        val friends = runCatching { client.friendIds() }.getOrDefault(emptyList())
        val friendNames = runCatching { client.profileNamesById(friends.take(5)).values.toList() }.getOrDefault(emptyList())
        val tagged = runCatching { if (myUsername.isBlank()) emptyList() else client.taggedPosts(myUsername, 5) }.getOrDefault(emptyList())
        return listOf(
            Screen("post", "/post/" + (post?.id ?: ""), true, { _ -> if (post?.id == null) 0 else 1 }, { _ -> listOfNotNull(post?.body?.take(12)) }),
            Screen("saved", "/saved", true, { c -> c.savedPosts(limit = 5).size }, { _ -> listOfNotNull(saved.firstOrNull()?.body?.take(12)) }),
            Screen("visitors", "/visitors", true, { c -> c.visitors().size }, { _ -> listOfNotNull(visitors.firstOrNull()?.name?.take(6)) }),
            Screen("medals", "/medals", true, { c -> c.medalsOverview().size }, { _ -> listOfNotNull(medals.firstOrNull()?.name?.take(6)) }),
            Screen("my-card", "/my-card", true, { c -> if (c.profile() != null) 1 else 0 }, { _ -> listOf(myName) }),
            Screen("tagged-posts", "/tagged-posts", true, { c -> if (myUsername.isBlank()) 0 else c.taggedPosts(myUsername, 5).size }, { _ -> listOfNotNull(tagged.firstOrNull()?.body?.take(12)) }),
            Screen("profile-extras", "/profile-extras", true, { c -> if (c.profile() != null) 1 else 0 }, { _ -> listOf(myName) }),
            Screen(
                "people-list", "/people-list", true,
                { c -> c.friendIds().size },
                { _ -> friendNames.map { it.take(6) } },
                {
                    // تاب «أصدقاء» هو اللي بيقرا friendIds — «متابعين» الافتراضي وممكن يكون فاضي
                    rule.onNodeWithText("أصدقاء").performClick()
                },
            ),
            Screen("squad", "/squad", true, { c -> c.mySquads().size }, { _ -> listOfNotNull(squads.firstOrNull()?.name?.take(6)) }),
            Screen("page", "/page/" + (pages.firstOrNull()?.id ?: ""), true, { _ -> pages.size }, { _ -> listOfNotNull(pages.firstOrNull()?.name?.take(6)) }),
        )
    }

    /** كل النصوص الظاهرة في شجرة الواجهة دلوقتي. */
    private fun visibleTexts(): List<String> {
        val nodes = rule.onAllNodes(hasText("", substring = true), useUnmergedTree = true).fetchSemanticsNodes()
        val out = ArrayList<String>(nodes.size)
        for (node in nodes) {
            val t = runCatching {
                node.config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString(" ") { it.text }
            }.getOrNull()
            if (!t.isNullOrBlank()) out.add(t)
        }
        return out
    }

    private fun shoot(slug: String): Long {
        return try {
            val name = "screen-" + slug + ".png"
            val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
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
            val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return 0L
            ctx.contentResolver.openOutputStream(uri)?.use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            ctx.contentResolver.update(uri, values, null, null)
            ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().size.toLong() } ?: 0L
        } catch (t: Throwable) {
            Log.w(tag, "shot failed " + slug + ": " + t.message)
            0L
        }
    }

    @Test
    fun theScreensShowRealData() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            assertTrue("دخول QA", client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess)
        }
        val screens = batch(client)
        var current by mutableStateOf<String?>(null)
        var rtl = false

        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        val r = current
                        if (r == "SHELL") {
                            HomeShell(client = client, onSignOut = {})
                        } else if (r != null) {
                            Routes.resolve(r, client, onBack = {})
                        }
                        rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                    }
                }
            }
        }

        var done = 0
        var failed = 0
        for (s in screens) {
            val data = runCatching { s.probe(client) }.getOrDefault(-1)
            val candidates = runCatching { s.candidates(client) }.getOrDefault(emptyList()).filter { it.isNotBlank() }
            current = s.route
            rule.waitForIdle()
            var actionErr = ""
            runCatching { s.action() }.onFailure { actionErr = (it.message ?: it.javaClass.simpleName).take(70) }

            var distinct: List<String> = emptyList()
            var expectOk = false
            var tries = 0
            while (tries < 30) {
                Thread.sleep(700)
                rule.waitForIdle()
                distinct = visibleTexts().distinct()
                expectOk = candidates.isEmpty() || candidates.any { c -> distinct.any { t -> t.contains(c) } }
                val hasPh = distinct.any { t -> placeholderTexts.any { t.contains(it) } }
                val onlyEmpty = distinct.isNotEmpty() && distinct.all { t -> emptyTexts.any { t.contains(it) } || t.length < 4 }
                if (distinct.size >= 3 && expectOk && !hasPh && !onlyEmpty) break
                tries++
            }

            val hasPlaceholder = distinct.any { t -> placeholderTexts.any { t.contains(it) } }
            val onlyEmpty = distinct.isNotEmpty() && distinct.all { t -> emptyTexts.any { t.contains(it) } || t.length < 4 }
            val contentOk = distinct.size >= 3 && !hasPlaceholder && !onlyEmpty && expectOk
            val dataOk = !s.needsData || data > 0
            val ok = contentOk && dataOk && rtl && actionErr.isEmpty()
            if (actionErr.isNotEmpty()) Log.i(tag, "SCREEN_ACTION_FAILED slug=" + s.slug + " err=" + actionErr)
            val bytes = shoot(s.slug)

            Log.i(
                tag,
                "SCREEN_" + s.slug.replace('-', '_') + " ok=" + ok +
                    " nodes=" + distinct.size + " data=" + data + " rtl=" + (if (rtl) 1 else 0) +
                    " placeholder=" + (if (hasPlaceholder) 1 else 0) +
                    " onlyEmpty=" + (if (onlyEmpty) 1 else 0) +
                    " expect=" + (if (expectOk) 1 else 0) +
                    " action=" + (if (actionErr.isEmpty()) "ok" else actionErr) +
                    " shot=" + bytes +
                    " sample=" + distinct.take(3).joinToString(" | ").take(110),
            )
            if (ok) done++ else failed++
        }
        Log.i(tag, "SCREEN_BATCH ok=" + (failed == 0) + " done=" + done + " failed=" + failed + " total=" + screens.size)
    }
}
