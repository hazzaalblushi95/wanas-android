package app.wanas.data

import android.content.Context

/**
 * تفضيلات المحادثة المحلية — نفس اللي RN بيحفظه في `lib/chat-preferences`
 * (مثبتة · مؤرشفة · صامتة). محلية على الجهاز، مفيش كتابة على السيرفر.
 */
class ChatPrefsStore(context: Context) {
    private val prefs = context.getSharedPreferences("wanas.chat.prefs", Context.MODE_PRIVATE)

    fun pinned(): Set<String> = prefs.getStringSet(KEY_PINNED, emptySet()) ?: emptySet()
    fun archived(): Set<String> = prefs.getStringSet(KEY_ARCHIVED, emptySet()) ?: emptySet()
    fun muted(): Set<String> = prefs.getStringSet(KEY_MUTED, emptySet()) ?: emptySet()

    fun isPinned(peerId: String) = pinned().contains(peerId)
    fun isArchived(peerId: String) = archived().contains(peerId)
    fun isMuted(peerId: String) = muted().contains(peerId)

    /** «حضوري مقفول» مع محادثة معيّنة — نفس `conversations[id].hideActivity` في RN. */
    fun hiddenFrom(): Set<String> = prefs.getStringSet(KEY_HIDE_ACTIVITY, emptySet()) ?: emptySet()
    fun isHiddenFrom(peerId: String) = hiddenFrom().contains(peerId)
    fun setHideActivity(peerId: String, on: Boolean) = set(KEY_HIDE_ACTIVITY, peerId, on)

    /** مفاتيح الخصوصية لكل محادثة — نفس `conversations[id]` في RN. */
    fun hideTyping(peerId: String) = prefs.getBoolean(KEY_HIDE_TYPING + peerId, false)
    fun setHideTyping(peerId: String, on: Boolean) = prefs.edit().putBoolean(KEY_HIDE_TYPING + peerId, on).apply()

    /** null = مفيش تفضيل للمحادثة (نرجع للعام)، true/false = تفضيل صريح. */
    fun readReceipts(peerId: String): Boolean? =
        if (prefs.contains(KEY_READ_RECEIPTS + peerId)) prefs.getBoolean(KEY_READ_RECEIPTS + peerId, true) else null
    fun setReadReceipts(peerId: String, on: Boolean) = prefs.edit().putBoolean(KEY_READ_RECEIPTS + peerId, on).apply()

    /** «حفظ الصور تلقائيًا» لكل محادثة — نفس `conversations[id].autoSaveMedia` في RN. */
    fun autoSaveMedia(peerId: String) = prefs.getBoolean(KEY_AUTO_SAVE + peerId, false)
    fun setAutoSaveMedia(peerId: String, on: Boolean) = prefs.edit().putBoolean(KEY_AUTO_SAVE + peerId, on).apply()

    /** معرّفات الرسايل اللي اتحفظت خلاص — عشان ما نكررش نفس الصورة كل مرة. */
    fun savedMedia(peerId: String): Set<String> =
        prefs.getStringSet(KEY_SAVED_MEDIA + peerId, emptySet()) ?: emptySet()
    fun markMediaSaved(peerId: String, messageId: String) {
        val cur = savedMedia(peerId).toMutableSet()
        cur.add(messageId)
        prefs.edit().putStringSet(KEY_SAVED_MEDIA + peerId, cur).apply()
    }

    fun restricted(peerId: String) = prefs.getBoolean(KEY_RESTRICTED + peerId, false)
    fun setRestricted(peerId: String, on: Boolean) = prefs.edit().putBoolean(KEY_RESTRICTED + peerId, on).apply()

    /** لون المحادثة (تلوين) — نفس `conversations[id].tint` في RN. */
    fun tint(peerId: String): String? = prefs.getString(KEY_TINT + peerId, null)?.takeIf { it.isNotBlank() }
    fun setTint(peerId: String, color: String?) {
        prefs.edit().apply {
            if (color.isNullOrBlank()) remove(KEY_TINT + peerId) else putString(KEY_TINT + peerId, color)
        }.apply()
    }

    /** لقب الطرف — عندي بس، نفس `conversations[id].nickname` في RN. */
    fun nickname(peerId: String): String? = prefs.getString(KEY_NICKNAME + peerId, null)?.takeIf { it.isNotBlank() }
    fun setNickname(peerId: String, value: String?) {
        prefs.edit().apply {
            if (value.isNullOrBlank()) remove(KEY_NICKNAME + peerId) else putString(KEY_NICKNAME + peerId, value.trim())
        }.apply()
    }

    /** نغمة الرنين الخاصة بالمحادثة — نفس `conversations[id].ringtone` في RN. */
    fun ringtone(peerId: String): String? = prefs.getString(KEY_RINGTONE + peerId, null)
    fun setRingtone(peerId: String, key: String?) {
        prefs.edit().apply {
            if (key.isNullOrEmpty()) remove(KEY_RINGTONE + peerId) else putString(KEY_RINGTONE + peerId, key)
        }.apply()
    }

    fun setPinned(peerId: String, on: Boolean) = set(KEY_PINNED, peerId, on)
    fun setArchived(peerId: String, on: Boolean) = set(KEY_ARCHIVED, peerId, on)
    fun setMuted(peerId: String, on: Boolean) = set(KEY_MUTED, peerId, on)

    private fun set(key: String, peerId: String, on: Boolean) {
        val current = (prefs.getStringSet(key, emptySet()) ?: emptySet()).toMutableSet()
        if (on) current.add(peerId) else current.remove(peerId)
        prefs.edit().putStringSet(key, current).apply()
        android.util.Log.i("WanasChatPrefs", "set key=$key peer=$peerId on=$on all=${current.size}")
    }

    private companion object {
        const val KEY_PINNED = "pinned"
        const val KEY_ARCHIVED = "archived"
        const val KEY_MUTED = "muted"
        const val KEY_RINGTONE = "ringtone:"
        const val KEY_HIDE_ACTIVITY = "hide_activity"
        const val KEY_NICKNAME = "nickname:"
        const val KEY_TINT = "tint:"
        const val KEY_HIDE_TYPING = "hide_typing:"
        const val KEY_READ_RECEIPTS = "read_receipts:"
        const val KEY_RESTRICTED = "restricted:"
        const val KEY_AUTO_SAVE = "auto_save:"
        const val KEY_SAVED_MEDIA = "saved_media:"
    }
}
