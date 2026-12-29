package app.wanas.data

/**
 * بند ٢٦: غرفة المكالمة — `rn/components/call-room.tsx`.
 *
 * النسخة دي نيتيف (LiveKit في [app.wanas.ui.pkg_c.CallRoomBody]) مش WebView، فالمطلوب
 * هنا هو نفس الكلام والحالات اللي الغرفة بتظهر بيها: العنوان، زر السماعة، زر الإقفال،
 * شاشة التجهيز، رسايل الأعطال، وإعادة المحاولة (٣ محاولات تلقائية زي RN).
 *
 * كل نص هنا منقول من ملف RN بالحرف، والفيكستشر (`call_room_rn.json`) بيتولّد منه بسكربت.
 */
object CallRoom {

    const val TAG = "WanasCallRoomUi"

    // ===== الكلام الظاهر =====
    const val TITLE_VIDEO = "مكالمة فيديو · داخل ونس"
    const val TITLE_VOICE = "غرفة الصوت · داخل ونس"
    const val LOADING = "بنجهّز الغرفة…"
    const val RETRY = "جرّب تاني"
    const val ERR_MIC = "لازم تسمح بالميكروفون من إعدادات الهاتف عشان تتكلم في الغرفة."
    const val ERR_CAMERA = "لازم تسمح بالكاميرا من إعدادات الهاتف عشان مكالمة الفيديو تشتغل."
    const val ERR_TOKEN = "مقدرناش نجهّز الغرفة دلوقتي — جرّب تاني بعد شوية."
    const val ERR_ROOM = "مقدرناش نفتح الغرفة — اتأكد من النت وجرّب تاني."

    // ===== أوصاف الأزرار =====
    const val A11Y_SPEAKER = "السماعة"
    const val A11Y_CLOSE = "اقفل"

    /** RN بيعيد المحاولة تلقائيًا ٣ مرات قبل ما يعلن العطل. */
    const val MAX_AUTO_RETRIES = 3

    /** السماعة الخارجية مفتوحة افتراضي في مكالمة الفيديو، وسماعة الأذن في الصوت. */
    fun speakerDefault(video: Boolean): Boolean = video

    fun toggleSpeaker(current: Boolean): Boolean = !current

    /** مكالمة الصوت بس اللي فيها زر السماعة (زي RN). */
    fun showsSpeakerButton(video: Boolean): Boolean = !video

    fun title(video: Boolean): String = if (video) TITLE_VIDEO else TITLE_VOICE

    /** هل نعيد المحاولة تلقائيًا ولا نعلن العطل؟ نفس عدّاد RN. */
    fun shouldAutoRetry(attempts: Int): Boolean = attempts < MAX_AUTO_RETRIES

    /** عطل الإذن مش بيتصلح بإعادة المحاولة — لازم المستخدم يغيّر الإعدادات. */
    fun errorNeedsSettings(error: String): Boolean = error == ERR_MIC || error == ERR_CAMERA

    /**
     * خطوة الغرفة الجاية لما يوصل عطل من الغرفة نفسها.
     * `attempts` = عدد المحاولات اللي اتعملت قبل كده.
     */
    fun stepOnRoomError(attempts: Int): RoomStep =
        if (shouldAutoRetry(attempts)) RoomStep.Retry(attempts + 1) else RoomStep.Failed(ERR_ROOM)

    /** رسالة عطل تجهيز الغرفة (التوكن) — من غير إعادة محاولة تلقائية. */
    fun stepOnSetupFailure(): RoomStep = RoomStep.Failed(ERR_TOKEN)
}

sealed class RoomStep {
    data class Retry(val attempts: Int) : RoomStep()
    data class Failed(val message: String) : RoomStep()
}
