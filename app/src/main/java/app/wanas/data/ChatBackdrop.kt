package app.wanas.data

import androidx.compose.ui.graphics.Color
import app.wanas.ui.ChatPattern
import app.wanas.ui.ChatTheme

/**
 * بند ٢٧: خلفية المحادثة — `rn/components/chat-backdrop.tsx`.
 *
 * طبقة تزيين فقط: مش بتاخد لمس ومش بتغيّر أي وظيفة. النمط بييجي من ثيم المحادثة:
 * موجات ذهبية في الافتراضي · نقط في أورورا · زخرفة زمردية · ومسطّحة في الورقي/الجريء.
 *
 * كل رقم ولون هنا منقول من ملف RN، والفيكستشر (`chat_backdrop_rn.json`) بيتولّد منه بسكربت.
 */
object ChatBackdrop {

    const val TAG = "WanasChatBackdrop"

    /** شفافية الزخرفة، وغيرها أقل — نفس RN. */
    const val OPACITY_ARABESQUE = 0.16f
    const val OPACITY_OTHER = 0.12f

    /** شبكة النقط: ٢٦×٢٦ ونصف قطر ١.٤. */
    const val DOTS_TILE = 26f
    const val DOTS_RADIUS = 1.4f

    /** شبكة الزخرفة: ٥٦×٥٦ ومعيّن بقطر ٢٢ ونقطة نصف قطر ٢ في النص. */
    const val ARAB_TILE = 56f
    const val ARAB_DIAMOND = 22f
    const val ARAB_DOT_RADIUS = 2f

    /** مساحة الرسم في RN (`viewBox="0 0 360 640"`). */
    const val VIEW_W = 360f
    const val VIEW_H = 640f

    /** سماكة خطوط الموجات: 1.6 و1.2، والتانية بتخفّ لـ0.8 و0.7 من الشفافية. */
    const val WAVE_STROKE = 1.6f
    const val WAVE_STROKE_THIN = 1.2f
    const val WAVE_FADE_A = 0.8f
    const val WAVE_FADE_B = 0.7f

    fun opacity(pattern: ChatPattern): Float =
        if (pattern == ChatPattern.Arabesque) OPACITY_ARABESQUE else OPACITY_OTHER

    /** «مسطّحة» = لون الخلفية بس، مفيش رسم. */
    fun draws(pattern: ChatPattern): Boolean = pattern != ChatPattern.None

    /**
     * لون الحبر. في RN: `theme.dark ? theme.accent : theme.accent` — يعني الـaccent
     * في الحالتين، فالفرق بين الفاتح والغامق في الخلفية نفسها مش في الحبر.
     */
    fun ink(theme: ChatTheme): Color = theme.accent

    /** أسماء النمط في اللوج والتست. */
    fun label(pattern: ChatPattern): String = when (pattern) {
        ChatPattern.Waves -> "waves"
        ChatPattern.Dots -> "dots"
        ChatPattern.Arabesque -> "arabesque"
        ChatPattern.None -> "none"
    }
}
