package app.wanas

import android.content.Context
import android.content.SharedPreferences
import app.wanas.ui.LangMode

/**
 * حماية الحالة العامة بين التيستات (قرار main بعد الران الكامل ٥٢٤٣٦٦٩٥٠٨٧).
 *
 * الدرس: `RtlDirectionTest` كان بيغيّر لغة التطبيق ويفشل قبل ما يرجّعها، فساب `LangMode`
 * على «en» و`AlertSealTest` قاس الشكل في LTR وسقط. الماركر عدّى في ران البند وسقط في
 * السويت الكامل، لأن ران البند مش بيثبت الاستقلال.
 *
 * القاعدة من دلوقتي:
 *  - أي تيست بيغيّر حالة عامة (لغة · اتجاه · إعداد محفوظ · عنوان سيرفر · ستور) **يرجّعها
 *    في `finally` أو `@After`** حتى لو التيست فشل.
 *  - أي تيست بيقيس اتجاه أو لغة أو مقاس بيعتمد عليهم **يثبّتها بنفسه في `@Before`**،
 *    وميسيبش الاعتماد على ترتيب التشغيل.
 */
object TestState {

    /** يثبّت لغة التطبيق ويرجّع القيمة القديمة — خدها واحفظها وارجعها في `@After`. */
    fun pinLang(code: String): String {
        val previous = LangMode.code
        LangMode.code = code
        return previous
    }

    fun restoreLang(previous: String) {
        LangMode.code = previous
    }

    /** يرجّع قيمة إعداد محفوظ زي ما كانت (أو يشيله لو ماكانش موجود). */
    fun restorePref(prefs: SharedPreferences, key: String, previous: Boolean?) {
        val edit = prefs.edit()
        if (previous == null) edit.remove(key) else edit.putBoolean(key, previous)
        edit.commit()
    }

    /** قيمة الإعداد دلوقتي، أو null لو مش متسجّل — عشان [restorePref] ترجّعه زي ما كان. */
    fun readPref(prefs: SharedPreferences, key: String): Boolean? =
        if (prefs.contains(key)) prefs.getBoolean(key, false) else null

    fun callsPrefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences("wanas_calls", Context.MODE_PRIVATE)
}
