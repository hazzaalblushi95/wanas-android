package app.wanas.sound

import android.content.Context
import android.media.AudioManager
import android.media.SoundPool
import app.wanas.R

/**
 * أصوات التفاعلات — نفس ملفات assets/sfx في التطبيق الحالي.
 * قاعدة عبدالله: الصوت مايشتغلش لو الموبايل على صامت.
 */
object ReactionSounds {
    private val RAW = mapOf(
        "ونسّتني" to R.raw.react_wansatni,
        "ورود" to R.raw.react_wrood,
        "أثر فيّ" to R.raw.react_athar,
        "مبهر" to R.raw.react_mobhir,
        "أحببته" to R.raw.react_ahbbto,
        "أدعمه" to R.raw.react_adaamo,
        "أبكاني" to R.raw.react_abkani,
        "سخسخني" to R.raw.react_sakhsakhni,
        "لا أوافقك الرأي" to R.raw.react_laauafiq,
    )

    private var pool: SoundPool? = null
    private var loaded: Map<String, Int> = emptyMap()

    fun init(context: Context) {
        if (pool != null) return
        val p = SoundPool.Builder().setMaxStreams(3).build()
        loaded = RAW.mapValues { (_, res) -> p.load(context, res, 1) }
        pool = p
    }

    fun play(context: Context, type: String) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val mode = when (audio.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "SILENT"
            AudioManager.RINGER_MODE_VIBRATE -> "VIBRATE"
            else -> "NORMAL"
        }
        // صامت أو اهتزاز = مفيش صوت
        if (mode != "NORMAL") {
            android.util.Log.i("WanasReactionSound", "reaction=$type ringer=$mode played=false")
            return
        }
        init(context)
        val id = loaded[type] ?: return
        val stream = pool?.play(id, 1f, 1f, 1, 0, 1f) ?: 0
        android.util.Log.i("WanasReactionSound", "reaction=$type ringer=$mode played=${stream > 0}")
    }
}
