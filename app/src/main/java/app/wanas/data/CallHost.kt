package app.wanas.data

/**
 * بند ٢٤: مضيف المكالمة العالمي — `rn/lib/active-call.ts` + `rn/components/call-host.tsx`.
 *
 * المكالمة بتفضل شغالة بعد الخروج من شاشة المكالمة: الشاشة بتتحول لنافذة عائمة صغيرة
 * فوق التطبيق والصوت مكمّل. النصوص والأرقام والمقاسات هنا منقولة من ملف RN بالحرف.
 */
data class ActiveCall(
    /** `call` أو `council` — نفس `kind` في RN. */
    val kind: String = "call",
    val room: String,
    val name: String,
    val video: Boolean,
    val minimized: Boolean = false,
    val startedAt: Long = 0L,
    /** الطرف التاني (عشان نبلّغه إن المكالمة خلصت). */
    val peer: String? = null,
    /** أنا. */
    val self: String? = null,
)

/** صندوق المضيف: ملء الشاشة، أو النافذة العائمة بأرقام RN. */
data class HostBox(
    val top: Float,
    val left: Float,
    val width: Float,
    val height: Float,
    val radius: Float,
    val full: Boolean,
)

object CallHost {

    const val TAG = "WanasCallHost"

    // نصوص RN بالحرف
    const val MINIMIZE = "تصغير"
    const val REC_ON = "بيتم التسجيل"
    const val REC_OFF = "سجّل"
    const val REC_MINE = "انت بتسجّل المكالمة"
    const val REC_PEER = "الطرف التاني بيسجّل"
    const val A11Y_MINIMIZE = "صغّر المكالمة"
    const val A11Y_EXPAND = "رجّع المكالمة بحجم كامل"
    const val A11Y_END = "إنهاء"
    const val A11Y_REC_ON = "وقّف إعلان التسجيل"
    const val A11Y_REC_OFF = "اعلن إنك بتسجّل المكالمة"

    /** أيقونة «إنهاء» في RN مائلة ١٣٥ درجة. */
    const val HANG_ROTATION = 135f

    // مقاسات RN (dp)
    const val MINI_WIDTH = 130f
    const val MINI_LEFT_GAP = 142f
    const val MINI_VOICE_H = 96f
    const val MINI_VIDEO_H = 180f
    const val MINI_RADIUS = 18f
    const val MINI_TOP_OFFSET = 56f
    const val BANNER_MINI_OFFSET = 4f
    const val BANNER_FULL_OFFSET = 56f

    @Volatile
    private var current: ActiveCall? = null
    private val listeners = LinkedHashSet<() -> Unit>()

    fun get(): ActiveCall? = current

    fun subscribe(listener: () -> Unit): () -> Unit {
        listeners.add(listener)
        return { listeners.remove(listener) }
    }

    private fun emit() {
        listeners.toList().forEach { runCatching { it() } }
    }

    /** نفس RN: نفس الغرفة = المكالمة تكمل من غير ما تبدأ من الأول، وغير كده تبدأ من جديد. */
    fun start(call: ActiveCall, now: Long = System.currentTimeMillis()) {
        val cur = current
        current = if (cur != null && cur.room == call.room) {
            cur.copy(minimized = false)
        } else {
            call.copy(minimized = false, startedAt = now)
        }
        emit()
    }

    fun setMinimized(minimized: Boolean) {
        val cur = current ?: return
        current = cur.copy(minimized = minimized)
        emit()
    }

    fun end() {
        current = null
        emit()
    }

    /** للاختبارات: مفيش حالة قديمة تسرّب بين التيستات. */
    fun reset() {
        current = null
        listeners.clear()
    }

    /** mm:ss زي RN بالحرف (`padStart(2,"0")`). */
    fun elapsedLabel(startedAt: Long, now: Long): String {
        val total = ((now - startedAt) / 1000L).coerceAtLeast(0L).toInt()
        val mm = total / 60
        val ss = total % 60
        return two(mm) + ":" + two(ss)
    }

    private fun two(v: Int): String = if (v < 10) "0" + v else v.toString()

    /** صندوق المضيف بأرقام RN: `{top: insets.top+56, left: width-142, width:130, height: video?180:96}`. */
    fun box(minimized: Boolean, video: Boolean, insetsTop: Float, screenWidth: Float, screenHeight: Float): HostBox =
        if (minimized) {
            HostBox(
                top = insetsTop + MINI_TOP_OFFSET,
                left = screenWidth - MINI_LEFT_GAP,
                width = MINI_WIDTH,
                height = if (video) MINI_VIDEO_H else MINI_VOICE_H,
                radius = MINI_RADIUS,
                full = false,
            )
        } else {
            HostBox(top = 0f, left = 0f, width = screenWidth, height = screenHeight, radius = 0f, full = true)
        }

    /** الغرفة بتختفي بصريًا في المكالمة الصوتية المصغّرة (الصوت شغال) — نفس RN. */
    fun roomOpacity(video: Boolean, minimized: Boolean): Float = if (video || !minimized) 1f else 0f

    /** مكان شريط «بيتم التسجيل» — RN: `insets.top + (minimized ? 4 : 56)`. */
    fun bannerTop(insetsTop: Float, minimized: Boolean): Float =
        insetsTop + if (minimized) BANNER_MINI_OFFSET else BANNER_FULL_OFFSET

    fun bannerVisible(recording: Boolean, peerRecording: Boolean): Boolean = recording || peerRecording

    fun bannerText(recording: Boolean): String = if (recording) REC_MINE else REC_PEER

    fun recordButtonText(recording: Boolean): String = if (recording) REC_ON else REC_OFF

    fun recordButtonA11y(recording: Boolean): String = if (recording) A11Y_REC_ON else A11Y_REC_OFF

    /** إشارة الإنهاء للطرف التاني — بترجّع (الطرف، أنا) أو null لو ناقص واحد منهم. */
    fun endSignal(call: ActiveCall?): Pair<String, String>? {
        val peer = call?.peer ?: return null
        val self = call.self ?: return null
        if (peer.isEmpty() || self.isEmpty()) return null
        return peer to self
    }
}
