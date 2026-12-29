package app.wanas

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.AppUpdate
import app.wanas.data.SupabaseClient
import app.wanas.ui.AlertKind
import app.wanas.ui.AlertRow
import app.wanas.ui.AlertSeal
import app.wanas.ui.AlertSeals
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import app.wanas.ui.pkg_b.WhatsnewScreen
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

/**
 * بند ٢٠: أختام التنبيهات — `rn/components/alert-seals.tsx`.
 *
 * بيقيس: الـ١٣ نوع (إيموجي/لون/شكل/نص/نصف قطر) مقابل ملف اتولّد من ملف RN نفسه · الشكل فعلًا
 * بيتغيّر على البكسلات (دايرة مش مربّع) · الصف بيحط الختم على حرف الصورة · والشاشة الحقيقية
 * («الجديد في ونس») بتعرض ختم الإصدار.
 */
@RunWith(AndroidJUnit4::class)
class AlertSealTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasAlertSeal"

    private var previousLang: String? = null

    /** التيست بيقيس اتجاه عربي — نثبّت لغة التطبيق بدل ما نعتمد على اللي كلاس تاني سابه. */
    @org.junit.Before
    fun forceArabic() {
        previousLang = app.wanas.ui.LangMode.code
        app.wanas.ui.LangMode.code = "ar"
    }

    @org.junit.After
    fun restoreLang() {
        previousLang?.let { app.wanas.ui.LangMode.code = it }
    }

    private fun rgb(c: Long): Triple<Int, Int, Int> = Triple(
        ((c shr 16) and 0xFF).toInt(),
        ((c shr 8) and 0xFF).toInt(),
        (c and 0xFF).toInt(),
    )

    private fun near(actual: Int, expected: Long, tol: Int = 10): Boolean {
        val (r, g, b) = rgb(expected)
        val ar = (actual shr 16) and 0xFF
        val ag = (actual shr 8) and 0xFF
        val ab = actual and 0xFF
        return kotlin.math.abs(ar - r) <= tol && kotlin.math.abs(ag - g) <= tol && kotlin.math.abs(ab - b) <= tol
    }

    private fun diffPixels(a: Bitmap, b: Bitmap): Int {
        if (a.width != b.width || a.height != b.height) return -1
        val pa = IntArray(a.width * a.height)
        val pb = IntArray(b.width * b.height)
        a.getPixels(pa, 0, a.width, 0, 0, a.width, a.height)
        b.getPixels(pb, 0, b.width, 0, 0, b.width, b.height)
        var n = 0
        for (i in pa.indices) {
            if (pa[i] != pb[i]) n++
        }
        return n
    }

    @Test
    fun theThirteenSealsMatchRnVerbatim() {
        rule.runOnUiThread { checkAgainstRn() }
    }

    private fun checkAgainstRn() {
        val json = InstrumentationRegistry.getInstrumentation().context.assets
            .open("alert_seals_rn.json").bufferedReader().readText()
        val o = JSONObject(json)
        val kinds = o.getJSONArray("kinds")
        val specs = o.getJSONObject("specs")
        val radius = o.getJSONObject("radius")

        assertEquals("عدد الأنواع زي RN", 13, kinds.length())
        assertEquals("عدد الأنواع في الكود", 13, AlertKind.values().size)
        for (i in 0 until kinds.length()) {
            val key = kinds.getString(i)
            val kind = AlertKind.values().firstOrNull { it.key == key }
            assertTrue("النوع $key موجود", kind != null)
            val s = specs.getJSONObject(key)
            val spec = AlertSeals.of(kind!!)
            assertEquals("إيموجي $key", s.getString("emoji"), spec.emoji)
            assertEquals(
                "لون $key",
                s.getString("color").removePrefix("#").uppercase(Locale.US),
                String.format(Locale.US, "%06X", spec.color and 0xFFFFFF),
            )
            assertEquals("شكل $key", s.getString("shape"), spec.shape.name)
            assertEquals("نص $key", s.getString("label"), spec.label)
            assertEquals(
                "نصف قطر $key",
                radius.getDouble(s.getString("shape")).toFloat(),
                spec.shape.radius,
                0.001f,
            )
        }
        Log.i(tag, "ALERT_SEALS ok=true kinds=13 match=1")
    }

    @Test
    fun aRoundSealAndASquareSealPaintDifferentPixels() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Column(Modifier.background(Color.Black).padding(6.dp)) {
                        AlertSeal(AlertKind.reaction, 44.dp, Modifier.testTag("seal-round"))
                        AlertSeal(AlertKind.clip_ready, 44.dp, Modifier.testTag("seal-square"))
                    }
                }
            }
        }
        rule.waitForIdle()
        val round = rule.onNodeWithTag("seal-round").captureToImage().asAndroidBitmap()
        val square = rule.onNodeWithTag("seal-square").captureToImage().asAndroidBitmap()

        val roundSpec = AlertSeals.of(AlertKind.reaction).color
        val squareSpec = AlertSeals.of(AlertKind.clip_ready).color
        // اللون لازم يكون اتدهن فعلًا في النص — مش أسود افتراضي
        // نقطة جوّه الشكل وبعيد عن الإيموجي اللي في النص (الإيموجي بيتلوّن بلونه هو مش بلون الختم)
        val sx = round.width / 4
        val sy = round.height / 2
        assertTrue(
            "خلفية الختم الدايرة بلون النوع ($roundSpec) وطلعت ${Integer.toHexString(round.getPixel(sx, sy))}",
            near(round.getPixel(sx, sy), roundSpec),
        )
        assertTrue(
            "خلفية الختم المربع بلون النوع وطلعت ${Integer.toHexString(square.getPixel(square.width / 4, square.height / 2))}",
            near(square.getPixel(square.width / 4, square.height / 2), squareSpec),
        )
        // الشكل: ركن الدايرة برّه الشكل (خلفية)، وركن المربع جوّه الشكل (لون النوع)
        assertFalse("ركن الدايرة لازم يكون خلفية", near(round.getPixel(4, 4), roundSpec))
        assertTrue("ركن المربع لازم يكون لون النوع", near(square.getPixel(4, 4), squareSpec))
        val changed = diffPixels(round, square)
        assertTrue("الشكلين لازم يرسموا بكسلات مختلفة (فرق=$changed)", changed > 200)
        Log.i(tag, "ALERT_SEAL_PIXELS ok=true circle=round square=square diff=$changed")
    }

    @Test
    fun theRowPutsTheSealOnTheAvatarCorner() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.background(Color.Black).padding(8.dp)) {
                        AlertRow(
                            kind = AlertKind.message,
                            title = "ونسة جديدة",
                            preview = "من نورة",
                            time = "٣د",
                            avatar = {
                                Box(Modifier.size(40.dp).background(Color.Gray))
                            },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val a = rule.onNodeWithTag("alert-avatar").getBoundsInRoot()
        val s = rule.onNodeWithTag("alert-seal-message").getBoundsInRoot()
        assertEquals("حرف الختم على حرف الصورة (+٢ برّه زي RN)", a.right.value + 2f, s.right.value, 2f)
        assertEquals("قاع الختم تحت الصورة (+٢ زي RN)", a.bottom.value + 2f, s.bottom.value, 2f)
        rule.onNodeWithText("ونسة جديدة").assertExists()
        rule.onNodeWithText("من نورة").assertExists()
        rule.onNodeWithText("٣د").assertExists()
        Log.i(tag, "ALERT_SEAL_ROW ok=true corner=1 seal=${(s.right.value - s.left.value)}x${(s.bottom.value - s.top.value)}")
    }

    @Test
    fun theWhatsNewScreenShowsTheVersionSeal() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    WhatsnewScreen(SupabaseClient(ctx), onBack = {})
                }
            }
        }
        rule.waitForIdle()
        val n = rule.onAllNodesWithTag("alert-seal-new_version").fetchSemanticsNodes().size
        assertEquals("شاشة «الجديد في ونس» بتعرض ختم الإصدار", 1, n)
        rule.onNodeWithText("الإصدار " + AppUpdate.installedVersion()).assertExists()
        Log.i(tag, "ALERT_SEAL_IN_WHATSNEW ok=true seal=$n version=${AppUpdate.installedVersion()}")
    }
}
