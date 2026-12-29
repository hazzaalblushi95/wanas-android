package app.wanas

import android.util.Log
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.ui.LangMode
import app.wanas.ui.WanasDirection
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٦٠٢ (صف ٦٠٣): اتجاه التخطيط بيتبع **لغة التطبيق**، مش لغة النظام.
 *
 * بنقيس الاتجاه الفعلي اللي الكومبوز شايفه (`LocalLayoutDirection.current`) جوه نفس
 * `WanasDirection` اللي التطبيق بيستخدمها في الـroot — مرة والتطبيق عربي والنظام
 * إنجليزي، ومرة والتطبيق إنجليزي، **في نفس التركيب** (setContent مينفعش يتنادى مرتين).
 */
@RunWith(AndroidJUnit4::class)
class RtlDirectionTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasRtl"

    @Test
    fun arabicAppOnAnEnglishPhoneIsStillRtl() {
        val sys = Locale.getDefault().toString()
        val previous = LangMode.code
        val code = mutableStateOf("ar")
        val seen = mutableStateOf(LayoutDirection.Ltr)
        try {
            rule.setContent {
                WanasDirection(code = code.value) {
                    // القراءة لازم تكون جوه الكومبوزيشن — SideEffect مش @Composable
                    val dir = LocalLayoutDirection.current
                    SideEffect { seen.value = dir }
                }
            }
            rule.waitForIdle()
            val ar = seen.value
            code.value = "en"
            rule.waitForIdle()
            val en = seen.value
            Log.i(tag, "RTL_DIR ar=$ar en=$en app_lang=ar sys_locale=$sys")
            assertEquals("التطبيق العربي لازم يكون RTL مهما كانت لغة النظام", LayoutDirection.Rtl, ar)
            assertEquals("التطبيق الإنجليزي لازم يكون LTR", LayoutDirection.Ltr, en)
            Log.i(tag, "RTL_DIR ok=true ar=Rtl en=Ltr sys_locale=$sys")
        } finally {
            // من غير كده لغة التطبيق تفضل متغيّرة وتلوّث التيستات اللي بعدنا
            LangMode.code = previous
        }
    }
}
