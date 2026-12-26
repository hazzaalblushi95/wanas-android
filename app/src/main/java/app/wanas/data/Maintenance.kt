package app.wanas.data

/**
 * بند ٢٩٠ — وضع الصيانة/الحجب: مفاتيح في `app_config` بتتحكم من السيرفر بدون نسخة جديدة.
 * - `maintenance_mode`: "1"/"true"/"on" = التطبيق في الصيانة، الشاشة بتحل محل المحتوى.
 * - `maintenance_message`: النص اللي بيتعرض (اختياري).
 * - `maintenance_until`: وقت الرجوع (اختياري، بيتعرض كسطر إضافي).
 * فشل الشبكة أو غياب المفاتيح = مفيش صيانة، التطبيق بيفتح عادي.
 */
object Maintenance {

    const val KEY_MODE = "maintenance_mode"
    const val KEY_MESSAGE = "maintenance_message"
    const val KEY_UNTIL = "maintenance_until"

    const val DEFAULT_MESSAGE = "ونس بياخد بريك صغير للصيانة. بنرجع بعد شوية — شكرًا لصبرك."

    data class State(
        val active: Boolean,
        val message: String,
        val until: String?,
    ) {
        companion object {
            val OFF = State(active = false, message = DEFAULT_MESSAGE, until = null)
        }
    }

    /** تفسير قيمة المفتاح زي ما المستخدم بيكتبها في الجدول. */
    fun truthy(raw: String?): Boolean {
        val v = raw?.trim()?.lowercase() ?: return false
        return v == "1" || v == "true" || v == "on" || v == "yes"
    }

    fun fromConfig(rows: Map<String, String>): State {
        val active = truthy(rows[KEY_MODE])
        val message = rows[KEY_MESSAGE]?.trim()?.takeIf { it.isNotBlank() } ?: DEFAULT_MESSAGE
        val until = rows[KEY_UNTIL]?.trim()?.takeIf { it.isNotBlank() && it != "null" }
        return State(active = active, message = message, until = until)
    }

    /** من نفس شكل صفوف app_config [{key,value}]. */
    fun fromRows(rows: org.json.JSONArray?): State {
        val map = HashMap<String, String>()
        if (rows != null) {
            for (i in 0 until rows.length()) {
                val r = rows.optJSONObject(i) ?: continue
                val k = r.optString("key").takeIf { it.isNotBlank() } ?: continue
                map[k] = r.optString("value")
            }
        }
        return fromConfig(map)
    }
}
