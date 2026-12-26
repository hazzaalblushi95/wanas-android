package app.wanas

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.Maintenance
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٩٠ — وضع الصيانة: تفسير مفاتيح app_config، والنص الافتراضي،
 * وإن الجدول الفاضي/الفشل معناه «مفيش صيانة» مش «قفل التطبيق».
 */
@RunWith(AndroidJUnit4::class)
class MaintenanceTest {

    @Test
    fun truthyAcceptsWhatAdminsActuallyType() {
        assertTrue(Maintenance.truthy("1"))
        assertTrue(Maintenance.truthy("true"))
        assertTrue(Maintenance.truthy("TRUE "))
        assertTrue(Maintenance.truthy("on"))
        assertFalse(Maintenance.truthy("0"))
        assertFalse(Maintenance.truthy("off"))
        assertFalse(Maintenance.truthy(""))
        assertFalse(Maintenance.truthy(null))
        println("MAINTENANCE_TRUTHY ok=true")
    }

    @Test
    fun emptyConfigMeansNoMaintenance() {
        val st = Maintenance.fromRows(JSONArray("[]"))
        assertFalse(st.active)
        assertEquals(Maintenance.DEFAULT_MESSAGE, st.message)
        assertNull(st.until)
        // فشل القراءة كمان = مفيش صيانة
        assertFalse(Maintenance.fromRows(null).active)
        println("MAINTENANCE_EMPTY active=false")
    }

    @Test
    fun modeOnShowsMessageAndUntil() {
        val rows = JSONArray(
            """[
              {"key":"maintenance_mode","value":"1"},
              {"key":"maintenance_message","value":"بنرجع بعد ساعة"},
              {"key":"maintenance_until","value":"2026-12-27 02:00"}
            ]""",
        )
        val st = Maintenance.fromRows(rows)
        assertTrue(st.active)
        assertEquals("بنرجع بعد ساعة", st.message)
        assertEquals("2026-12-27 02:00", st.until)
        // مفتوح من غير نص = النص الافتراضي
        val bare = Maintenance.fromRows(JSONArray("""[{"key":"maintenance_mode","value":"on"}]"""))
        assertTrue(bare.active)
        assertEquals(Maintenance.DEFAULT_MESSAGE, bare.message)
        println("MAINTENANCE_ON message=${st.message} until=${st.until}")
        println("MAINTENANCE_OK=1")
    }
}
