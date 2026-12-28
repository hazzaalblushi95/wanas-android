package app.wanas.data

/**
 * يونيفورمات شيدر التأثير — نسخة Kotlin من `params()` في `rn/components/fx-canvas.tsx`.
 *
 * نفس الحساب بالحرف: المصفوفة بتتمزج بقوة [strength] بـ`blendM`، وبعدين ٣ صفوف (r0/r1/r2)
 * بتتاخد من أعمدة RGB + الإزاحة، وقوة كل طبقة (فينييت · حبيبات · شحذ · جلتش · تموّج ·
 * خطوط مسح · فاصل ألوان) بتتبع وجودها في قائمة fx الخاصة بالتأثير.
 */
data class FxParams(
    val r0: FloatArray,
    val r1: FloatArray,
    val r2: FloatArray,
    val vig: Float,
    val grain: Float,
    val sharp: Float,
    val glitch: Float,
    val ripple: Float,
    val scan: Float,
    val split: Float,
) {
    companion object {
        fun of(
            key: String,
            strength: Float,
            mat: FloatArray = StoryEffects.matrix(key) ?: StoryEffects.ID,
        ): FxParams {
            val fx = StoryEffects.fx(key)
            val t = strength
            val m = StoryEffects.blendM(mat, t)
            fun has(k: String) = fx.contains(k)
            return FxParams(
                r0 = floatArrayOf(m[0], m[1], m[2], m[4]),
                r1 = floatArrayOf(m[5], m[6], m[7], m[9]),
                r2 = floatArrayOf(m[10], m[11], m[12], m[14]),
                vig = if (has("vignette")) 0.55f * t else 0f,
                grain = if (has("grain")) 0.1f * t else 0f,
                sharp = if (has("sharp")) 0.8f * t else 0f,
                glitch = if (has("glitch")) t else 0f,
                ripple = if (has("ripple")) t else 0f,
                scan = if (has("scan")) t else 0f,
                split = when (key) {
                    "vhs" -> 0.004f * t
                    "glitch", "cyber" -> 0.003f * t
                    else -> 0f
                },
            )
        }
    }
}
