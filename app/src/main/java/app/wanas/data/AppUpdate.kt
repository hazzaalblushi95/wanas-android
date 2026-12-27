package app.wanas.data

/**
 * بند ٢٨٩ — تحديث التطبيق داخل التطبيق، نفس `lib/app-update.ts` و`lib/app-config.ts` في RN:
 * - `app_releases`: آخر إصدار منشور (version, size_mb, notes, apk_url, mandatory).
 * - `app_config`: مفتاح/قيمة، ومنه `min_app_version` و`update_url` — لو النسخة أقدم من الحد الأدنى
 *   التطبيق بيتقفل بشاشة تحديث بدل ما يشتغل غلط.
 */
object AppUpdate {

    /** منصة الإصدار: نسخة النيتيف ليها سكيم أرقام خاص بيها (2.x) ومينفعش تتقارن بصفوف RN (1.0.21). */
    const val PLATFORM_NATIVE = "native"
    const val PLATFORM_RN = "rn"

    data class Release(
        val version: String,
        val sizeMb: Double,
        val notes: String?,
        val apkUrl: String?,
        val mandatory: Boolean,
        val platform: String = PLATFORM_RN,
    )

    data class Config(
        val minAppVersion: String,
        val updateUrl: String,
        val withdrawMinEgp: Int,
    ) {
        companion object {
            val DEFAULTS = Config(minAppVersion = "1.0.0", updateUrl = "", withdrawMinEgp = 200)
        }
    }

    /** صفحة التحميل الرسمية — الزرار يروح عليها لو مفيش update_url ولا apk_url. */
    const val FALLBACK_DOWNLOAD_URL = "https://wanas-download.surge.sh"

    /** رابط زرار «تحديث الآن»: update_url ← apk_url ← صفحة التحميل. عمره ما بيرجع فاضي. */
    fun actionUrl(updateUrl: String?, apkUrl: String?): String {
        val u = updateUrl?.trim().orEmpty()
        if (u.isNotBlank() && u != "null") return u
        val a = apkUrl?.trim().orEmpty()
        if (a.isNotBlank() && a != "null") return a
        return FALLBACK_DOWNLOAD_URL
    }

    /** مقارنة نسخ x.y.z — نفس compareVersions في RN (أي جزء ناقص = ٠). */
    fun compareVersions(a: String, b: String): Int {
        val pa = a.split(".").map { it.trim().toIntOrNull() ?: 0 }
        val pb = b.split(".").map { it.trim().toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val d = (pa.getOrNull(i) ?: 0) - (pb.getOrNull(i) ?: 0)
            if (d != 0) return if (d > 0) 1 else -1
        }
        return 0
    }

    /** true لو a أقدم من b. */
    fun versionLess(a: String, b: String): Boolean = compareVersions(a, b) < 0

    /** النسخة اللي على الجهاز فعلًا (من البيلد، مش من الإعدادات). */
    fun installedVersion(): String = try {
        app.wanas.BuildConfig.VERSION_NAME
    } catch (t: Throwable) {
        "0.0.0"
    }

    /** هل لازم نقفل التطبيق؟ الحد الأدنى فاضي = مفيش قفل. */
    fun needsBlock(installed: String, minVersion: String?): Boolean =
        !minVersion.isNullOrBlank() && versionLess(installed, minVersion)

    /**
     * آخر إصدار يخصّ نفس المنصة. صفوف RN (1.0.21) مبتعملش «تحديث» لنيتيف 2.0.0،
     * والصفوف اللي مفيهاش platform بتتحسب RN — يعني النيتيف بيتجاهلها.
     */
    fun latestForPlatform(releases: List<Release>, platform: String = PLATFORM_NATIVE): Release? =
        releases.firstOrNull { it.platform.equals(platform, ignoreCase = true) }

    /** هل فيه إصدار أحدث من اللي معاك؟ */
    fun isNewer(latest: String?, installed: String): Boolean =
        !latest.isNullOrBlank() && compareVersions(latest, installed) > 0

    /** notes في RN ممكن تيجي نص أو مصفوفة — بنحوّلها لسطور. */
    fun notesText(raw: String?): String? {
        if (raw.isNullOrBlank() || raw == "null") return null
        val trimmed = raw.trim()
        if (!trimmed.startsWith("[")) return trimmed.trim('"')
        return try {
            val arr = org.json.JSONArray(trimmed)
            (0 until arr.length()).mapNotNull { i ->
                arr.optString(i).takeIf { it.isNotBlank() }
            }.joinToString("\n").ifBlank { null }
        } catch (t: Throwable) {
            null
        }
    }

    /** صف واحد من app_releases → Release. */
    fun parseRelease(row: org.json.JSONObject?): Release? {
        if (row == null) return null
        val version = row.optString("version").takeIf { it.isNotBlank() && it != "null" } ?: return null
        return Release(
            version = version,
            sizeMb = row.optDouble("size_mb", 0.0).takeIf { !it.isNaN() } ?: 0.0,
            notes = notesText(row.optString("notes")),
            apkUrl = row.optString("apk_url").takeIf { it.isNotBlank() && it != "null" },
            mandatory = row.optBoolean("mandatory", false),
            platform = row.optString("platform").takeIf { it.isNotBlank() && it != "null" } ?: PLATFORM_RN,
        )
    }

    /** [{key,value}] → Config (نفس افتراضيات RN لو مفيش صف). */
    fun parseConfig(rows: org.json.JSONArray?): Config {
        val map = HashMap<String, String>()
        if (rows != null) {
            for (i in 0 until rows.length()) {
                val r = rows.optJSONObject(i) ?: continue
                val k = r.optString("key").takeIf { it.isNotBlank() } ?: continue
                map[k] = r.optString("value")
            }
        }
        return Config(
            minAppVersion = map["min_app_version"]?.takeIf { it.isNotBlank() } ?: Config.DEFAULTS.minAppVersion,
            updateUrl = map["update_url"].orEmpty(),
            withdrawMinEgp = map["withdraw_min_egp"]?.toIntOrNull() ?: Config.DEFAULTS.withdrawMinEgp,
        )
    }
}

/** بوابة التحديث في وضع المعاينة (تصحيح بس): بتشتغل من intent extra ومش موجودة في نسخة الإصدار. */
object DebugGates {
    @Volatile
    var forceUpdate: Boolean = false

    /** تجاوز الحد الأدنى في نسخة التصحيح بس — عشان نجرّب مسار القفل الحقيقي من غير ما نلمس app_config. */
    @Volatile
    var minVersionOverride: String? = null

    /** معاينة شاشة الصيانة (بند ٢٩٠) من intent في نسخة التصحيح بس. */
    @Volatile
    var forceMaintenance: Boolean = false

    /** معاينة بوابة قواعد المجتمع أول دخول (بند ٢٢٩) من intent في نسخة التصحيح بس. */
    @Volatile
    var forceRulesGate: Boolean = false

    @Volatile
    var maintenanceMessage: String? = null

    @Volatile
    var maintenanceUntil: String? = null
}
