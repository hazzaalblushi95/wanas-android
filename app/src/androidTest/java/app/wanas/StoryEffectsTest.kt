package app.wanas

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.StoryEffects
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/**
 * بند ٥٩٦ (شريحة Skia، الجزء الأول): مصفوفات تأثيرات `rn/lib/story-effects.ts`.
 *
 * الاختبار مش بيقارن الكود بالكود: الملف `story_effects_rn.json` اتولّد من **تنفيذ ملف RN
 * نفسه** بـnode (نفس الملف اللي التطبيق بيستخدمه)، فالمقارنة بين حساب Kotlin وحساب RN الحقيقي.
 * بنقارن: العدد · الترتيب · المفتاح · الاسم · المجموعة · لون التقييم · قائمة fx · وكل خلية
 * في المصفوفة (٤×٥) بفرق أقل من 1e-4.
 */
@RunWith(AndroidJUnit4::class)
class StoryEffectsTest {

    // نفس هارنس باقي اختبارات البنود: من غيره TouchTargetTest (اللي بيشتغل بعده في نفس السكوب)
    // بيقع بـ"The current thread must have a looper!" جوه createAndroidComposeRule.
    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasStoryFx"

    @Test
    fun theSeventyTwoEffectsAreTheRnOnes() {
        rule.runOnUiThread { checkAgainstRn() }
    }

    private fun checkAgainstRn() {
        val ctx = InstrumentationRegistry.getInstrumentation().context
        val raw = ctx.assets.open("story_effects_rn.json").bufferedReader().use { it.readText() }
        val rn = JSONObject(raw)
        val rnEffects = rn.getJSONArray("effects")
        val rnGroups = rn.getJSONArray("groups")

        assertEquals("عدد المجموعات زي RN", rnGroups.length(), StoryEffects.GROUPS.size)
        for (i in 0 until rnGroups.length()) {
            val g = rnGroups.getJSONObject(i)
            val kt = StoryEffects.GROUPS[i]
            assertEquals("مفتاح المجموعة $i", g.getString("key"), kt.first)
            assertEquals("اسم المجموعة $i", g.getString("label"), kt.second)
        }

        assertEquals("عدد التأثيرات زي RN", rnEffects.length(), StoryEffects.EFFECTS.size)

        var maxDelta = 0f
        var checked = 0
        for (i in 0 until rnEffects.length()) {
            val e = rnEffects.getJSONObject(i)
            val key = e.getString("key")
            val kt = StoryEffects.byKey(key) ?: error("تأثير ناقص في النقل: $key")
            assertEquals("ترتيب $i", key, StoryEffects.EFFECTS[i].key)
            assertEquals("اسم $key", e.getString("label"), kt.label)
            assertEquals("مجموعة $key", e.getString("group"), kt.group)
            assertEquals("لون تقييم $key", e.getString("swatch"), kt.swatch)

            // ٢٧ تأثير من غير fx خالص في RN، فالمفتاح مش موجود في الـJSON
            val fxRn = e.optJSONArray("fx") ?: JSONArray()
            assertEquals("عدد fx في $key", fxRn.length(), kt.fx.size)
            for (j in 0 until fxRn.length()) {
                assertEquals("fx $j في $key", fxRn.getString(j), kt.fx[j])
            }

            if (e.isNull("m")) {
                assertTrue("مصفوفة $key لازم تكون فاضية", kt.m == null)
                continue
            }
            val mRn = e.getJSONArray("m")
            val mKt = kt.m ?: error("مصفوفة $key ناقصة")
            assertEquals("طول مصفوفة $key", mRn.length(), mKt.size)
            for (j in 0 until mRn.length()) {
                val d = abs(mRn.getDouble(j).toFloat() - mKt[j])
                if (d > maxDelta) maxDelta = d
                assertTrue("خلية $j في $key مختلفة (delta=$d)", d < 1e-4f)
            }
            checked++
        }

        // حساب مستقل بالورقة: bwsoft = satM(0) ثم conM(0.9) ثم briM(0.03)
        val bw = StoryEffects.matrix("bwsoft") ?: error("bwsoft ناقص")
        assertEquals("معامل الأحمر في bwsoft", 0.9f * 0.2126f, bw[0], 1e-5f)
        assertEquals("إزاحة bwsoft", 0.08f, bw[4], 1e-5f)
        // blendM: t=0 يرجّع الأساس (ID) وt=1 يرجّع المصفوفة نفسها
        assertEquals("blendM عند 0", 1f, StoryEffects.blendM(bw, 0f)[0], 1e-6f)
        assertEquals("blendM عند 1", bw[0], StoryEffects.blendM(bw, 1f)[0], 1e-6f)
        assertEquals("blendM عند 0.5", 1f + (bw[0] - 1f) * 0.5f, StoryEffects.blendM(bw, 0.5f)[0], 1e-6f)

        Log.i(
            tag,
            "STORY_FX ok=true effects=${StoryEffects.EFFECTS.size} matrices=$checked " +
                "groups=${StoryEffects.GROUPS.size} max_delta=$maxDelta",
        )
    }
}
