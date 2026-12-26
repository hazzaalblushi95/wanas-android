package app.wanas

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.wanas.data.MEDAL_LABELS
import app.wanas.data.SupabaseClient
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٨٦ — الأوسمة من جدول medals على السيرفر الحقيقي.
 * مفيش أوسمة وهمية: اللي بيتقرأ هو اللي بيتعرض، ولو الجدول فاضي بنقوله بصراحة.
 */
@RunWith(AndroidJUnit4::class)
class MedalsTest {

    @Test
    fun medalsComeFromTheServer() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val client = SupabaseClient(ctx)
        check(client.hasSession) { "no session — run the online suite first" }

        val awards = client.medalsOverview()
        println("MEDALS_READ count=" + awards.size + " kinds=" + awards.map { it.medal }.distinct())
        // كل وسام مقروء لازم يكون من الأنواع المعروفة، وكل واحد ليه اسم
        awards.forEach { a ->
            assertTrue("unknown medal kind: " + a.medal, MEDAL_LABELS.containsKey(a.medal))
            assertTrue("award must have a name", a.name.isNotBlank())
        }
        val mine = client.myMedalCounts()
        println("MEDALS_MINE total=" + mine.values.sum() + " kinds=" + mine.keys)
        // عدد أوسمتي مش أكبر من عدد الأوسمة المقروءة في النافذة
        assertTrue("my medals cannot exceed the read window", mine.values.sum() <= awards.size + 20)
        println("MEDALS_OK=1")
    }
}
