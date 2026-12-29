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
import androidx.compose.ui.test.onAllNodes
import androidx.compose.ui.test.onRoot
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
 * فحص نزاهة الشاشات — الدفعة الأولى (١٠ شاشات بالأهمية للمستخدم).
 *
 * لكل شاشة: بتفتح بالراوت الحقيقي على جلسة QA مسجّلة الدخول، وبتتقاس:
 * ١) مفيش placeholder (لا NotReadyScreen ولا «قيد التنفيذ» ولا «قريبًا»).
 * ٢) فيه محتوى حقيقي على الشجرة (نصوص غير نصوص الهيدر/الرجوع) — والحالة الفاضية مش نجاح.
 * ٣) الداتا اللي الشاشة بتقراها موجودة فعلًا على السيرفر (نفس استدعاءات العميل).
 * ٤) الاتجاه RTL.
 * ٥) لقطة PNG باسم الشاشة في مجلد files/screens.
 *
 * الماركر: SCREEN_<slug> ok=true nodes=N data=D rtl=1
 */
@RunWith(AndroidJUnit4::class)
class ScreenIntegrityTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasScreenAudit"
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    private val placeholderTexts = listOf("قيد التنفيذ", "قريبًا", "قريبا", "مبنعرضش حاجة ناقصة")
    private val emptyTexts = listOf("مفيش", "مفيش حاجة", "لا يوجد", "تعذّر", "خطأ", "حصل خطأ")

    /** شاشة في الدفعة: الراوت اللي بيتفتح، واسمها في الماركر، والتحقق من داتا السيرفر. */
    private data class Screen(
        val slug: String,
        val route: String,
        val needsData: Boolean,
        val probe: (SupabaseClient) -> Int,
        /** نص من صف حقيقي على السيرفر لازم يظهر في الشجرة — أقوى دليل إن الشاشة بتعرض داتا مش حالة فاضية. */
        val expect: (SupabaseClient) -> String = { _ -> "" },
    )

    private fun batch(client: SupabaseClient): List<Screen> {
        val me = client.profile()
        val myId = me?.id ?: ""
        val myName = me?.displayName ?: me?.username ?: ""
        val firstConv = runCatching { client.conversations().firstOrNull() }.getOrNull()
        val firstPeer = firstConv?.peerId ?: myId
        val peerName = firstConv?.name ?: ""
        val firstRoom = runCatching { client.rooms().firstOrNull()?.id }.getOrNull() ?: "none"
        val firstPost = runCatching { client.feed(limit = 10).firstOrNull() }.getOrNull()
        val postBody = firstPost?.body?.take(18) ?: ""
        val firstNotif = runCatching { client.notifications().firstOrNull() }.getOrNull()
        val notifText = firstNotif?.text?.take(14) ?: ""
        return listOf(
            // الموجز أول — أهم شاشة: هيكل التطبيق الحقيقي بيبدأ على تاب الموجز
            Screen("feed", "SHELL", true, { c -> c.feed(limit = 10).size }, { _ -> postBody }),
            Screen("chat", "/chat/" + firstPeer, true, { c -> c.conversations().size }, { _ -> peerName }),
            Screen("user", "/user/" + myId, true, { c -> if (c.profileById(myId) != null) 1 else 0 }, { _ -> myName }),
            Screen("profile-settings", "/profile-settings", false, { _ -> 1 }),
            Screen("notifications", "/notifications", true, { c -> c.notifications().size }, { _ -> notifText }),
            Screen("settings", "/settings", false, { _ -> 1 }),
            Screen("settings-media", "/settings-media", false, { _ -> 1 }),
            Screen("discover", "/discover", true, { c -> c.feed(limit = 10).size }, { _ -> postBody }),
            Screen("stories", "/stories", true, { c -> if (myId.isEmpty()) 0 else c.storiesOf(myId).size }),
            Screen("council", "/council/" + firstRoom, true, { c -> c.rooms().size }),
            Screen("account", "/account", true, { c -> if (c.profile() != null) 1 else 0 }, { _ -> myName }),
        )
    }

    @Test
    fun theScreensShowRealData() {
        val client = SupabaseClient(ctx)
        if (!client.hasSession) {
            val ok = client.signIn(arg("QA_EMAIL"), arg("QA_PASSWORD")).isSuccess
            assertTrue("دخول QA", ok)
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
            current = s.route
            rule.waitForIdle()
            // بنستنى المحتوى يوصل من السيرفر (التحميل غير متزامن جوه الشاشة)
            var nodes = 0
            var tries = 0
            while (tries < 20) {
                Thread.sleep(500)
                rule.waitForIdle()
                val all = rule.onAllNodes(hasText("", substring = true), useUnmergedTree = true).fetchSemanticsNodes()
                val texts = all.mapNotNull { n ->
                    n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)?.joinToString(" ") { it.text }
                }.filter { it.isNotBlank() }
                nodes = texts.distinct().size
                val hasPh = texts.any { t -> placeholderTexts.any { t.contains(it) } }
                val onlyEmpty = texts.isNotEmpty() && texts.all { t -> emptyTexts.any { t.contains(it) } || t.length < 4 }
                if (nodes >= 3 && !hasPh && !onlyEmpty) break
                tries++
            }

            val all = rule.onAllNodes(hasText("", substring = true), useUnmergedTree = true).fetchSemanticsNodes()
            val texts = all.mapNotNull { n ->
                n.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)?.joinToString(" ") { it.text }
            }.filter { it.isNotBlank() }
            val distinct = texts.distinct()
            val hasPlaceholder = distinct.any { t -> placeholderTexts.any { t.contains(it) } }
            val onlyEmpty = distinct.isNotEmpty() && distinct.all { t -> emptyTexts.any { t.contains(it) } || t.length < 4 }
            val expected = runCatching { s.expect(client) }.getOrDefault("")
            val expectedOk = expected.isBlank() || distinct.any { t -> t.contains(expected) }
            val contentOk = distinct.size >= 3 && !hasPlaceholder && !onlyEmpty && expectedOk
            val dataOk = !s.needsData || data > 0
            val ok = contentOk && dataOk && rtl

            // لقطة بالاسم في المعرض (زي باقي لقطات البنود) — gradle بيلغي تثبيت التطبيق بعد الاختبار
            var bytes = 0L
            try {
                val name = "screen-" + s.slug + ".png"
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
                if (uri != null) {
                    ctx.contentResolver.openOutputStream(uri)?.use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    ctx.contentResolver.update(uri, values, null, null)
                    bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().size.toLong() } ?: 0L
                }
            } catch (t: Throwable) {
                Log.w(tag, "shot failed " + s.slug + ": " + t.message)
            }

            Log.i(
                tag,
                "SCREEN_" + s.slug.replace('-', '_') + " ok=" + ok +
                    " nodes=" + distinct.size + " data=" + data + " rtl=" + (if (rtl) 1 else 0) +
                    " placeholder=" + (if (hasPlaceholder) 1 else 0) +
                    " onlyEmpty=" + (if (onlyEmpty) 1 else 0) +
                    " expect=" + (if (expectedOk) 1 else 0) +
                    " shot=" + bytes +
                    " sample=" + distinct.take(3).joinToString(" | ").take(120),
            )
            if (ok) done++ else failed++
        }
        Log.i(tag, "SCREEN_BATCH ok=" + (failed == 0) + " done=" + done + " failed=" + failed + " total=" + screens.size)
    }
}
