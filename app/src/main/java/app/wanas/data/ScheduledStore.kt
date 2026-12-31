package app.wanas.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * رسائل مجدولة — التخزين على الجهاز زي التطبيق الحالي (scheduledMessages في
 * lib/chat-preferences.ts)، والإرسال بيحصل والتطبيق شغال.
 */
class ScheduledStore(context: Context) {
    private val prefs = context.getSharedPreferences("wanas.scheduled", Context.MODE_PRIVATE)

    data class Item(val id: String, val peerId: String, val body: String, val atMillis: Long)

    fun all(): List<Item> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Item(
                    id = o.getString("id"),
                    peerId = o.getString("peerId"),
                    body = o.getString("body"),
                    atMillis = o.getLong("at"),
                )
            }
        }.getOrElse {
            android.util.Log.e("WanasScheduled", "read failed ${it.message}")
            emptyList()
        }
    }

    fun add(peerId: String, body: String, atMillis: Long): Item {
        val item = Item("sch-" + System.currentTimeMillis(), peerId, body, atMillis)
        save(all() + item)
        android.util.Log.i("WanasScheduled", "queued id=${item.id} peer=$peerId at=$atMillis")
        return item
    }

    fun remove(id: String) {
        save(all().filterNot { it.id == id })
    }

    fun due(now: Long = System.currentTimeMillis()): List<Item> = all().filter { it.atMillis <= now }

    private fun save(items: List<Item>) {
        val arr = JSONArray()
        items.forEach { i ->
            arr.put(
                JSONObject()
                    .put("id", i.id)
                    .put("peerId", i.peerId)
                    .put("body", i.body)
                    .put("at", i.atMillis),
            )
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    private companion object {
        const val KEY = "items"
    }

    companion object {
        /**
         * تأكيد الحفظ بنص RN بالحرف: `اتحفظت على الجهاز للإرسال ${fmtDate} ${fmtTime}`
         * (app/chat/[id].tsx) — والتنسيق بـ`ar-EG-u-nu-latn` زي RN: تاريخ `d/M/yyyy` ووقت `HH:mm`.
         */
        fun queuedNote(atMillis: Long): String {
            val zone = java.time.ZoneId.systemDefault()
            val at = java.time.Instant.ofEpochMilli(atMillis).atZone(zone)
            val locale = java.util.Locale.forLanguageTag(QUEUED_LOCALE)
            val date = at.format(java.time.format.DateTimeFormatter.ofPattern("d/M/yyyy", locale))
            val time = at.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm", locale))
            return QUEUED_PREFIX + date + " " + time
        }

        const val QUEUED_PREFIX = "اتحفظت على الجهاز للإرسال "
        const val QUEUED_LOCALE = "ar-EG-u-nu-latn"
    }
}
