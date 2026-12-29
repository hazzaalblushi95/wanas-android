package app.wanas.data

/**
 * بند ٢٩: مشغّل فيديو فقاعات المحادثة — `rn/components/chat-video.tsx`.
 *
 * RN: صندوق عرضه ٢٥٠ افتراضيًا، وارتفاعه `round(width * 9/16) + 40`، استدارة ١٤،
 * خلفية سودا، `contentFit: contain`، عناصر تحكم النظام، ومن غير صورة-في-صورة.
 */
object ChatVideo {

    const val TAG = "WanasChatVideo"

    const val DEFAULT_WIDTH = 250f
    const val RATIO = 9f / 16f
    const val EXTRA_HEIGHT = 40
    const val RADIUS = 14f

    /** نفس حساب RN بالحرف: `Math.round(width * 9 / 16) + 40`. */
    fun heightFor(width: Float = DEFAULT_WIDTH): Int = Math.round(width * RATIO) + EXTRA_HEIGHT

    /**
     * الإعداد اللي بيتحط على مشغّل النظام — ثابت عشان يتقاس، والـview بياخد قيمه من هنا بس.
     * عناصر التحكم بتاعة النظام مطلوبة، والملاءمة «contain»، والتكرار مقفول.
     */
    data class PlayerConfig(val controller: Boolean, val fitContain: Boolean, val loop: Boolean)

    fun playerConfig(): PlayerConfig = PlayerConfig(controller = true, fitContain = true, loop = false)
}
