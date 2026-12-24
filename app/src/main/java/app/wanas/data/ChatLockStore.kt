package app.wanas.data

import android.content.Context

/**
 * قفل محادثة معيّنة برمز PIN التطبيق — التخزين على الجهاز بس (زي التطبيق الحالي:
 * الحالة في state.conversations[peer].locked، والفتح بالبصمة أو PIN).
 */
class ChatLockStore(context: Context) {
    private val prefs = context.getSharedPreferences("wanas.chat.lock", Context.MODE_PRIVATE)
    private val unlockedThisSession = mutableSetOf<String>()

    fun isLocked(peerId: String): Boolean =
        prefs.getStringSet(KEY, emptySet())?.contains(peerId) == true

    fun setLocked(peerId: String, locked: Boolean) {
        val current = (prefs.getStringSet(KEY, emptySet()) ?: emptySet()).toMutableSet()
        if (locked) current.add(peerId) else current.remove(peerId)
        prefs.edit().putStringSet(KEY, current).apply()
        if (!locked) unlockedThisSession.remove(peerId)
        android.util.Log.i("WanasChatLock", "setLocked peer=$peerId locked=$locked all=${current.size}")
    }

    /** المحادثة بتفتح مرة واحدة في الجلسة بعد الرمز — مش كل ما تتنقل. */
    fun hasAccess(peerId: String): Boolean = unlockedThisSession.contains(peerId)

    fun grantAccess(peerId: String) {
        unlockedThisSession.add(peerId)
        android.util.Log.i("WanasChatLock", "access granted peer=$peerId")
    }

    private companion object {
        const val KEY = "locked_peers"
    }
}
