package app.wanas.data

import androidx.compose.runtime.mutableStateOf

/**
 * بند ٥٨ — حضور غرفة المجلس: مين بيتكلم ومين مكتوم دلوقتي، المكافئ لـ`lib/room-presence.ts`.
 * الغرفة بتحط القيم من حالة الصوت، وشاشة المجلس بتقراها عشان ترسم حلقة الكلام وأيقونة الميكروفون المقفول،
 * ولما تخرج من الغرفة بتتفضّى.
 */
data class RoomPresenceState(val speaking: List<String> = emptyList(), val muted: List<String> = emptyList()) {
    fun isEmpty(): Boolean = speaking.isEmpty() && muted.isEmpty()
}

object RoomPresence {
    private val state = mutableStateOf(RoomPresenceState())
    val current: RoomPresenceState get() = state.value

    /** نفس setPresence في RN: لو مفيش تغيير مبنعملش حاجة. */
    fun set(speaking: List<String>, muted: List<String>) {
        val next = RoomPresenceState(speaking.distinct().sorted(), muted.distinct().sorted())
        if (same(next, state.value)) return
        state.value = next
    }

    fun clear() {
        if (state.value.isEmpty()) return
        state.value = RoomPresenceState()
    }

    fun same(a: RoomPresenceState, b: RoomPresenceState): Boolean =
        a.speaking == b.speaking && a.muted == b.muted

    /** هل الشخص ده بيتكلم؟ (بيستخدمها المسرح عشان الحلقة). */
    fun isSpeaking(userId: String): Boolean = state.value.speaking.contains(userId)

    /** هل ميكروفونه مقفول؟ */
    fun isMuted(userId: String): Boolean = state.value.muted.contains(userId)
}
