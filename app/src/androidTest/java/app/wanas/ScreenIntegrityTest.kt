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

/** نفس تنسيق الأرقام اللي الشاشات بترسمه (٠١٢٣٤٥٦٧٨٩). */
private fun arNum(n: Int): String = n.toString().map { c ->
    if (c in '0'..'9') "٠١٢٣٤٥٦٧٨٩"[c - '0'] else c
}.joinToString("")

@RunWith(AndroidJUnit4::class)
class ScreenIntegrityTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasScreenAudit"
    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    private fun arg(k: String) = InstrumentationRegistry.getArguments().getString(k) ?: ""

    private val placeholderTexts = listOf("قيد التنفيذ", "قريبًا", "قريبا", "مبنعرضش حاجة ناقصة")
    private val emptyTexts = listOf("مفيش", "لا يوجد", "تعذّر", "خطأ", "حصل خطأ")
    /** الحالة الفاضية الصح: نص فاضي حقيقي — مش رسالة خطأ. */
    private val goodEmptyTexts = listOf("مفيش", "لا يوجد", "لسه", "لسة")
    /** بوابة الإدارة: الحساب مش أدمن فظهورها هو السلوك الصح. */
    private val gateTexts = listOf("للإدارة بس", "الشاشة دي للإدارة")

    private data class Screen(
        val slug: String,
        val route: String,
        val needsData: Boolean,
        val probe: (SupabaseClient) -> Int,
        /** نصوص من صفوف حقيقية على السيرفر — واحد منها لازم يظهر في الشجرة. */
        val candidates: (SupabaseClient) -> List<String> = { emptyList() },
        /** خطوة إضافية على الشاشة قبل القياس (زي كتابة بحث). */
        val action: () -> Unit = {},
        /** نص لازم يكون ظاهر على الشاشة — للقواعد اللي مش صف سيرفر (زي «من مجهول»). */
        val mustShow: String? = null,
    )

    private fun batch(client: SupabaseClient): List<Screen> {
        val publicStories = runCatching { client.publicStories(limit = 20) }.getOrDefault(emptyList())
        val starred = runCatching { client.starred() }.getOrDefault(emptyList())
        val memories = runCatching { client.memories() }.getOrDefault(emptyList())
        val earnings = runCatching { client.earningsRows() }.getOrDefault(emptyList())
        val subs = runCatching { client.subscriptions() }.getOrDefault(emptyList())
        val verification = runCatching { client.myVerificationRequest() }.getOrNull()
        val remixes = runCatching { client.remixRequests() }.getOrDefault(emptyList())
        val thanks = runCatching { client.thankCards() }.getOrDefault(emptyList())
        val stats = runCatching { client.creatorStats() }.getOrNull()
        val reports = runCatching {
            client.contentReports().mapNotNull { it.reason?.take(8)?.takeIf { t -> t.isNotBlank() } } +
                client.councilReports().mapNotNull { it.reason?.take(8)?.takeIf { t -> t.isNotBlank() } }
        }.getOrDefault(emptyList<String>())
        return listOf(
            Screen("public-stories", "/public-stories", true, { c -> c.publicStories(limit = 20).size }, { _ -> publicStories.mapNotNull { it.caption?.take(8)?.takeIf { t -> t.isNotBlank() } } }),
            Screen("starred", "/starred", true, { c -> c.starred().size }, { _ -> starred.mapNotNull { it.body.take(10).takeIf { t -> t.isNotBlank() } } }),
            Screen("memories", "/memories", true, { c -> c.memories().size }, { _ -> memories.mapNotNull { it.body.take(10).takeIf { t -> t.isNotBlank() } } }),
            Screen("earnings", "/earnings", true, { c -> c.earningsRows().size + c.withdrawals().size }, { _ -> earnings.mapNotNull { it.note?.take(8)?.takeIf { t -> t.isNotBlank() } } }),
            Screen("subscription", "/subscription", true, { c -> c.subscriptions().size }, { _ -> subs.map { it.plan.take(6) } }),
            // شاشة فورم: محتواها الحقيقي هو الفورم نفسه («حسابك لسه مش موثّق»)، مش صف سيرفر.
            Screen("verification", "/verification", false, { _ -> if (verification == null) 0 else 1 }),
            // بند ٢٦٥ كبسولة الزمن · بند ٢٦٤ الشلّة · بند ٢٦٦ «في مثل هذا اليوم»
            Screen("capsule", "/capsule", false, { c -> runCatching { c.capsules().size }.getOrDefault(0) },
                { c -> runCatching { c.capsules().mapNotNull { it.title.take(8).takeIf { t -> t.isNotBlank() } } }.getOrDefault(emptyList()) }),
            Screen("squad", "/squad", false, { c ->
                runCatching { c.mySquads().size + c.squadInvites().size }.getOrDefault(0)
            }, { c ->
                runCatching {
                    c.mySquads().mapNotNull { it.name.take(6).takeIf { t -> t.isNotBlank() } } +
                        c.squadInvites().mapNotNull { it.name.take(6).takeIf { t -> t.isNotBlank() } }
                }.getOrDefault(emptyList())
            }),
            Screen("on-this-day", "/on-this-day", false, { c -> runCatching { c.memories().size }.getOrDefault(0) },
                { c -> runCatching { c.memories().mapNotNull { it.body.take(10).takeIf { t -> t.isNotBlank() } } }.getOrDefault(emptyList()) }),
            Screen("remix", "/remix", true, { c -> c.remixRequests().size }),
            // بند ٢٦٨: الكروت مجهولة — لازم يظهر وسم المجهولية مش اسم المرسل.
            // النص الحالي «من غير اسم» (StringsA.Thank.anonymous)؛ RN بتقول «بطاقة شكر من شخص» —
            // الفرق مكتوب في ملاحظة الصف ومستني قرار main.
            Screen("thank-card", "/thank-card", true, { c -> c.thankCards().size }, { _ -> thanks.mapNotNull { it.message.take(8).takeIf { t -> t.isNotBlank() } } }, mustShow = "من غير اسم"),
            // بند ٢٦٧: الزوار — الشاشة التانية جنب «الرسائل المميزة»
            Screen("visitors", "/visitors", false, { c -> runCatching { c.visitors().size }.getOrDefault(0) }),
            Screen("creator", "/creator", true, { _ -> if (stats == null) 0 else 1 }, { _ ->
                // أرقام أكبر من صفر بس: «٠» بتطابق أي نص فيه صفر، فمش دليل على حاجة
                stats?.let { st ->
                    listOf(st.posts, st.followers, st.reactions).filter { n -> n > 0 }.map { n -> arNum(n) }
                } ?: emptyList()
            }),
            Screen("moderation", "/moderation", true, { c -> c.contentReports().size + c.councilReports().size + c.modCases().size }, { _ -> reports }),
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
                // القايمة الفاضية مش دليل نجاح: لو الشاشة محتاجة صفوف من السيرفر ومفيش ولا مرشّح، تبقى فاشلة.
                expectOk = if (candidates.isEmpty()) !s.needsData else candidates.any { c -> distinct.any { t -> t.contains(c) } }
                val hasPh = distinct.any { t -> placeholderTexts.any { t.contains(it) } }
                val onlyEmpty = distinct.isNotEmpty() && distinct.all { t -> emptyTexts.any { t.contains(it) } || t.length < 4 }
                if (distinct.size >= 3 && expectOk && !hasPh && !onlyEmpty) break
                tries++
            }

            val hasPlaceholder = distinct.any { t -> placeholderTexts.any { t.contains(it) } }
            val onlyEmpty = distinct.isNotEmpty() && distinct.all { t -> emptyTexts.any { t.contains(it) } || t.length < 4 }
            val mustOk = s.mustShow == null || distinct.any { t -> t.contains(s.mustShow!!) }
            val contentOk = distinct.size >= 3 && !hasPlaceholder && !onlyEmpty && expectOk && mustOk
            val dataOk = !s.needsData || data > 0
            // قاعدة main ٣٠/١٢: شاشة مفيش لها صفوف على السيرفر تعدّي لو رسمت حالة فاضية بنصها،
            // أو بوابة الإدارة بنصها. تفشل لو الشاشة فاضية/بيضا، أو النص خطأ، أو الحالة مش موجودة.
            val noRows = s.needsData && candidates.isEmpty()
            val goodEmpty = distinct.firstOrNull { t -> goodEmptyTexts.any { t.contains(it) } }
            val gateShown = distinct.firstOrNull { t -> gateTexts.any { t.contains(it) } }
            val errorText = distinct.firstOrNull { t -> emptyTexts.any { t.contains(it) } && goodEmptyTexts.none { t.contains(it) } }
            val emptyOk = noRows && (goodEmpty != null || gateShown != null) && errorText == null &&
                !hasPlaceholder && distinct.size >= 2
            // بوابة الإدارة تعدّي مهما كان فيه صفوف على السيرفر: الحساب مش أدمن فدي هي الشاشة الصح
            val gateOk = gateShown != null && errorText == null && !hasPlaceholder && distinct.size >= 2
            val ok = if (gateOk) rtl && actionErr.isEmpty()
            else if (noRows) emptyOk && rtl && actionErr.isEmpty()
            else contentOk && dataOk && rtl && actionErr.isEmpty()
            if (actionErr.isNotEmpty()) Log.i(tag, "SCREEN_ACTION_FAILED slug=" + s.slug + " err=" + actionErr)
            if (gateShown != null) {
                Log.i(tag, "SCREEN_EMPTY_TEXT ok=true text=\"" + gateShown.take(60) + "\" kind=admin-gate slug=" + s.slug)
            } else if (noRows) {
                val shown = goodEmpty ?: gateShown ?: ""
                Log.i(
                    tag,
                    "SCREEN_EMPTY_TEXT ok=" + (goodEmpty != null || gateShown != null) +
                        " text=\"" + shown.take(60) + "\"" +
                        " kind=" + (if (gateShown != null) "admin-gate" else if (goodEmpty != null) "empty-state" else "none") +
                        " slug=" + s.slug,
                )
            }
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
