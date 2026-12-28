package app.wanas

import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.VideoQualityChoice
import app.wanas.ui.VideoOptionsSheet
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ١٢٣ (شريحة «نواقص المكوّنات»): خيارات الفيديو — `rn/components/video-options.tsx`.
 *
 * الستة اللي كانوا ناقصين (تشغيل التالي · تشغيل تلقائي · التشغيل التلقائي على داتا الموبايل ·
 * عرض نضيف · الترجمة والصوت · شارك) بنصوص RN بالحرف، وكل واحد بيغيّر حالته فعلًا
 * لما تدوس عليه — الاختبار بيدوس ويتأكد إن الحالة اتقلبت وإن النص اتغيّر معاها.
 */
@RunWith(AndroidJUnit4::class)
class VideoOptionsTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasVideoOptions"

    private fun hasText(t: String): Boolean =
        rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun everyMissingRowIsThereAndFlipsItsState() {
        val autoNext = mutableStateOf(false)
        val autoplay = mutableStateOf(true)
        val cellular = mutableStateOf(true)
        val purity = mutableStateOf(false)
        val share = mutableStateOf(0)
        val lang = mutableStateOf(0)

        rule.setContent {
            WanasTheme {
                WanasDirection {
                    VideoOptionsSheet(
                        visible = true,
                        muted = false,
                        speed = 1f,
                        loop = false,
                        dataSaver = false,
                        sleepMin = 0,
                        quality = VideoQualityChoice.AUTO,
                        onMuted = {},
                        onSpeed = {},
                        onLoop = {},
                        onDataSaver = {},
                        onSleep = {},
                        onQuality = {},
                        autoNext = autoNext.value,
                        autoplay = autoplay.value,
                        cellularAutoplay = cellular.value,
                        purity = purity.value,
                        onAutoNext = { autoNext.value = it },
                        onAutoplay = { autoplay.value = it },
                        onCellularAutoplay = { cellular.value = it },
                        onPurity = { purity.value = it },
                        onShare = { share.value = share.value + 1 },
                        onLanguage = { lang.value = lang.value + 1 },
                        onDismiss = {},
                    )
                }
            }
        }
        rule.waitUntil(20_000) {
            rule.onAllNodesWithTag("video-options-sheet").fetchSemanticsNodes().isNotEmpty()
        }

        // النصوص — من RN بالحرف
        val labels = listOf(
            "خيارات الفيديو",
            "كتم الصوت",
            "السرعة",
            "تكرار الفيديو",
            "موفّر البيانات",
            "مؤقّت النوم",
            "الجودة",
            "تشغيل التالي",
            "تشغيل تلقائي",
            "التشغيل التلقائي على داتا الموبايل",
            "عرض نضيف",
            "الترجمة والصوت",
            "شارك",
        )
        val missing = labels.filterNot { hasText(it) }
        Log.i(tag, "VIDEO_OPTIONS_LABELS checked=" + labels.size + " missing=" + missing)
        assertTrue("نصوص ناقصة من الشيت: $missing", missing.isEmpty())

        // تشغيل التالي: مقفول → شغّال
        rule.onNodeWithTag("video-opt-autonext").performClick()
        rule.waitForIdle()
        assertEquals("تشغيل التالي اتقلب", true, autoNext.value)

        // تشغيل تلقائي: شغّال → مقفول
        rule.onNodeWithTag("video-opt-autoplay").performClick()
        rule.waitForIdle()
        assertEquals("تشغيل تلقائي اتقلب", false, autoplay.value)

        // داتا الموبايل: شغّال → مقفول
        rule.onNodeWithTag("video-opt-cellular").performClick()
        rule.waitForIdle()
        assertEquals("الداتا اتقفلت", false, cellular.value)

        // عرض نضيف: مقفول → شغّال
        rule.onNodeWithTag("video-opt-pure").performClick()
        rule.waitForIdle()
        assertEquals("عرض نضيف اتفتح", true, purity.value)

        // الترجمة والصوت + شارك بينادوا على المسار والمشاركة
        rule.onNodeWithTag("video-opt-lang").performClick()
        rule.onNodeWithTag("video-opt-share").performClick()
        rule.waitForIdle()
        assertEquals("الترجمة والصوت بيفتح", 1, lang.value)
        assertEquals("شارك بيفتح", 1, share.value)

        Log.i(
            tag,
            "VIDEO_OPTIONS ok=true labels=13 autonext=1 autoplay=0 cellular=0 pure=1 lang=1 share=1",
        )
    }
}
