package app.wanas.sound

import android.content.Context
import android.media.AudioManager
import android.media.SoundPool
import app.wanas.R

/**
 * أصوات الواجهة القصيرة — نفس ملفات `assets/sfx` في التطبيق الحالي (lib/sfx.ts):
 * تكة لكل زر (tab)، ونغمة نشر (publish)، ومشاركة (share)، وخلص التحديث (done).
 *
 * قاعدة عبدالله: الصوت مايشتغلش لو الموبايل على صامت أو اهتزاز.
 */
object UiSounds {

    /** الأصوات المتاحة، بنفس أسماء RN. */
    enum class Name(val res: Int) {
        Tab(R.raw.ui_tab),
        Publish(R.raw.ui_publish),
        Share(R.raw.ui_share),
        Done(R.raw.ui_done),

        /** نغمة الإشعارات — نفس ملف RN بالبايت (assets/sounds/ui/notify.wav). */
        Notify(R.raw.notify),

        /** تنقّل — نفس ملف RN بالبايت (assets/sounds/ui/nav.wav)، بيشتغل عند لمس التاب زي `haptic-tab`. */
        Nav(R.raw.ui_nav),
    }

    /** آخر صوت اشتغل — الاختبار بيقيس عليه إن الصوت الصح اتنادى. */
    @Volatile
    var lastPlayed: Name? = null
        private set

    /** سجل الأصوات اللي اتنادت بالترتيب — الاختبار بيتأكد إن «nav» قبل «tab». */
    val played: MutableList<Name> = java.util.Collections.synchronizedList(mutableListOf())

    private var pool: SoundPool? = null
    private val loaded = mutableMapOf<Name, Int>()

    /** آخر مرة اشتغل فيها صوت واجهة (ms) — نغمة الإشعار بتقيس عليها المهلة. */
    @Volatile
    private var lastAt = 0L

    fun lastAt(): Long = lastAt

    /** للاختبارات بس: تصفير الحارس. */
    fun resetForTest() {
        lastAt = 0L
    }

    /**
     * الحارس: الصوت بيشتغل في الوضع العادي بس.
     * دالة نقية عشان تتقاس باختبار من غير ما نغيّر وضع رنين المحاكي.
     */
    fun shouldPlay(ringerMode: Int): Boolean = ringerMode == AudioManager.RINGER_MODE_NORMAL

    fun ringerMode(context: Context): Int =
        (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).ringerMode

    fun play(context: Context, name: Name, now: Long = System.currentTimeMillis()) {
        val mode = ringerMode(context)
        val allowed = shouldPlay(mode)
        android.util.Log.i("WanasUiSound", "sfx=${name.name} ringer=$mode played=$allowed")
        lastPlayed = name
        played.add(name)
        if (!allowed) return
        lastAt = now
        val p = pool ?: SoundPool.Builder().setMaxStreams(3).build().also { pool = it }
        val id = loaded.getOrPut(name) { p.load(context, name.res, 1) }
        p.play(id, 1f, 1f, 1, 0, 1f)
    }
}
