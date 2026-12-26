package app.wanas

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.AppUpdate
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * بند ٢٨٩ — تحديث التطبيق: مقارنة النسخ، قرار القفل من app_config،
 * وقراءة صف app_releases (بما فيها notes لما تيجي مصفوفة).
 */
@RunWith(AndroidJUnit4::class)
class AppUpdateTest {

    @Test
    fun compareVersionsMatchesRn() {
        assertEquals(0, AppUpdate.compareVersions("1.2.3", "1.2.3"))
        assertEquals(1, AppUpdate.compareVersions("1.10.0", "1.9.9"))
        assertEquals(-1, AppUpdate.compareVersions("1.9.9", "1.10.0"))
        assertEquals(1, AppUpdate.compareVersions("2", "1.9.9"))
        assertEquals(0, AppUpdate.compareVersions("1.0", "1.0.0"))
        assertTrue(AppUpdate.versionLess("1.0.0", "1.0.1"))
        assertFalse(AppUpdate.versionLess("1.0.1", "1.0.0"))
        println("UPDATE_CMP ok=true")
    }

    @Test
    fun installedVersionIsFromBuild() {
        val v = AppUpdate.installedVersion()
        assertTrue("installed version blank", v.isNotBlank())
        println("UPDATE_INSTALLED version=$v")
    }

    @Test
    fun blockDecisionUsesMinAppVersion() {
        assertTrue(AppUpdate.needsBlock("1.0.0", "1.2.0"))
        assertFalse(AppUpdate.needsBlock("1.2.0", "1.2.0"))
        assertFalse(AppUpdate.needsBlock("1.3.0", "1.2.0"))
        // مفيش حد أدنى = مفيش قفل
        assertFalse(AppUpdate.needsBlock("1.0.0", ""))
        assertFalse(AppUpdate.needsBlock("1.0.0", null))
        println("UPDATE_BLOCK_RULES ok=true")
    }

    @Test
    fun configRowsBecomeSettings() {
        val rows = JSONArray(
            """[{"key":"min_app_version","value":"1.4.0"},{"key":"update_url","value":"https://wanas.surge.sh/app.apk"},{"key":"withdraw_min_egp","value":"250"}]""",
        )
        val cfg = AppUpdate.parseConfig(rows)
        assertEquals("1.4.0", cfg.minAppVersion)
        assertEquals("https://wanas.surge.sh/app.apk", cfg.updateUrl)
        assertEquals(250, cfg.withdrawMinEgp)
        // جدول فاضي = الافتراضيات زي RN
        val def = AppUpdate.parseConfig(JSONArray("[]"))
        assertEquals("1.0.0", def.minAppVersion)
        assertEquals("", def.updateUrl)
        assertEquals(200, def.withdrawMinEgp)
        println("UPDATE_CONFIG min=${cfg.minAppVersion} url=${cfg.updateUrl} withdraw=${cfg.withdrawMinEgp}")
    }

    @Test
    fun releaseRowParses() {
        val row = JSONObject(
            """{"version":"1.5.2","size_mb":48.5,"notes":["إصلاح الإشعارات","سرعة أعلى"],"apk_url":"https://wanas.surge.sh/wanas-1.5.2.apk","mandatory":true}""",
        )
        val rel = AppUpdate.parseRelease(row)!!
        assertEquals("1.5.2", rel.version)
        assertEquals(48.5, rel.sizeMb, 0.001)
        assertEquals("إصلاح الإشعارات\nسرعة أعلى", rel.notes)
        assertEquals("https://wanas.surge.sh/wanas-1.5.2.apk", rel.apkUrl)
        assertTrue(rel.mandatory)
        // notes كنص عادي
        val rel2 = AppUpdate.parseRelease(JSONObject("""{"version":"1.5.3","notes":"نص عادي"}"""))!!
        assertEquals("نص عادي", rel2.notes)
        assertNull(rel2.apkUrl)
        // صف من غير نسخة مش إصدار
        assertNull(AppUpdate.parseRelease(JSONObject("""{"size_mb":1}""")))
        assertTrue(AppUpdate.isNewer("1.5.2", "1.4.9"))
        assertFalse(AppUpdate.isNewer("1.4.9", "1.5.2"))
        println("UPDATE_RELEASE version=${rel.version} size=${rel.sizeMb} notes_lines=${rel.notes?.lines()?.size}")
        println("UPDATE_OK=1")
    }

    @Test
    fun nativeSchemeIsSeparateFromRn() {
        val rows = JSONArray(
            """[
              {"version":"1.0.21","platform":"rn","apk_url":"https://x/rn.apk","mandatory":false},
              {"version":"2.0.0","platform":"native","apk_url":"https://x/native.apk","mandatory":false}
            ]""",
        )
        val releases = (0 until rows.length()).mapNotNull { AppUpdate.parseRelease(rows.optJSONObject(it)) }
        assertEquals("2.0.0", AppUpdate.latestForPlatform(releases, AppUpdate.PLATFORM_NATIVE)?.version)
        assertEquals("1.0.21", AppUpdate.latestForPlatform(releases, AppUpdate.PLATFORM_RN)?.version)
        val rnOnly = listOf(AppUpdate.parseRelease(JSONObject("""{"version":"9.9.9","platform":"rn"}"""))!!)
        assertNull(AppUpdate.latestForPlatform(rnOnly, AppUpdate.PLATFORM_NATIVE))
        val legacy = listOf(AppUpdate.parseRelease(JSONObject("""{"version":"9.9.9"}"""))!!)
        assertEquals(AppUpdate.PLATFORM_RN, legacy[0].platform)
        assertNull(AppUpdate.latestForPlatform(legacy, AppUpdate.PLATFORM_NATIVE))
        assertFalse(AppUpdate.needsBlock("2.0.0", "1.0.0"))
        assertTrue(AppUpdate.needsBlock("2.0.0", "2.1.0"))
        println("UPDATE_PLATFORM native=" + AppUpdate.latestForPlatform(releases, AppUpdate.PLATFORM_NATIVE)?.version + " rn=" + AppUpdate.latestForPlatform(releases, AppUpdate.PLATFORM_RN)?.version)
        println("UPDATE_NO_FALSE_BLOCK ok=true")
    }

    @Test
    fun updateActionAlwaysHasATarget() {
        assertEquals("https://x/app.apk", AppUpdate.actionUrl("https://x/app.apk", null))
        assertEquals("https://x/native.apk", AppUpdate.actionUrl("", "https://x/native.apk"))
        assertEquals(AppUpdate.FALLBACK_DOWNLOAD_URL, AppUpdate.actionUrl(null, null))
        assertEquals(AppUpdate.FALLBACK_DOWNLOAD_URL, AppUpdate.actionUrl("   ", "null"))
        assertTrue(AppUpdate.actionUrl("", "").startsWith("https://"))
        println("UPDATE_ACTION_URL fallback=" + AppUpdate.FALLBACK_DOWNLOAD_URL)
        println("UPDATE_ACTION_PRESENT=true")
    }
}
