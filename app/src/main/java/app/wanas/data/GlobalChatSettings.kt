package app.wanas.data

import android.content.Context

/**
 * إعدادات الونسة العامة — نفس `global` في `lib/chat-preferences` عند RN:
 * خفية النشاط والكتابة، إشعار القراءة، الإشعارات، الأصوات، قفل الونسة.
 * محلية على الجهاز (`MessageGlobalPreferences`) — مفيش كتابة على السيرفر.
 */
class GlobalChatSettings(context: Context) {
    private val prefs = context.getSharedPreferences("wanas.chat.global", Context.MODE_PRIVATE)

    fun hideActivity() = prefs.getBoolean(KEY_HIDE_ACTIVITY, false)
    fun hideTyping() = prefs.getBoolean(KEY_HIDE_TYPING, false)
    fun readReceipts() = prefs.getBoolean(KEY_READ_RECEIPTS, true)
    fun notifications() = prefs.getBoolean(KEY_NOTIFICATIONS, true)
    fun sounds() = prefs.getBoolean(KEY_SOUNDS, true)
    fun appLock() = prefs.getBoolean(KEY_APP_LOCK, false)

    fun setHideActivity(on: Boolean) = put(KEY_HIDE_ACTIVITY, on)
    fun setHideTyping(on: Boolean) = put(KEY_HIDE_TYPING, on)
    fun setReadReceipts(on: Boolean) = put(KEY_READ_RECEIPTS, on)
    fun setNotifications(on: Boolean) = put(KEY_NOTIFICATIONS, on)
    fun setSounds(on: Boolean) = put(KEY_SOUNDS, on)
    fun setAppLock(on: Boolean) = put(KEY_APP_LOCK, on)

    /** مفاتيح التفضيلات المحلية اللي بتتحفظ مع النسخة الاحتياطية (زي `localState` عند RN). */
    fun asMap(): Map<String, Boolean> = mapOf(
        "hideActivity" to hideActivity(),
        "hideTyping" to hideTyping(),
        "readReceipts" to readReceipts(),
        "notifications" to notifications(),
        "sounds" to sounds(),
        "appLock" to appLock(),
    )

    private fun put(key: String, on: Boolean) {
        prefs.edit().putBoolean(key, on).apply()
        android.util.Log.i("WanasChatSettings", "set key=$key on=$on")
    }

    private companion object {
        const val KEY_HIDE_ACTIVITY = "hideActivity"
        const val KEY_HIDE_TYPING = "hideTyping"
        const val KEY_READ_RECEIPTS = "readReceipts"
        const val KEY_NOTIFICATIONS = "notifications"
        const val KEY_SOUNDS = "sounds"
        const val KEY_APP_LOCK = "appLock"
    }
}
