package app.wanas.data

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * رمز PIN لقفل ونس — بيتخزن مملّح ومتجزّأ (SHA-256) على الجهاز بس،
 * زي التطبيق الحالي (lib/app-pin.ts): مش بنحتفظ بالرمز نفسه في أي مكان.
 */
class PinStore(private val context: Context) {

    private val prefs: SharedPreferences = runCatching {
        val master = androidx.security.crypto.MasterKey.Builder(context)
            .setKeyScheme(androidx.security.crypto.MasterKey.KeyScheme.AES256_GCM)
            .build()
        androidx.security.crypto.EncryptedSharedPreferences.create(
            context,
            "wanas.pin",
            master,
            androidx.security.crypto.EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            androidx.security.crypto.EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        ) as SharedPreferences
    }.getOrElse {
        android.util.Log.e("WanasPin", "secure store unavailable, falling back: ${it.message}")
        context.getSharedPreferences("wanas.pin.plain", Context.MODE_PRIVATE)
    }

    /** نتيجة التحقق — نفس عقد RN: فتح؟ ولا محظور مع مدة انتظار؟ */
    data class PinCheck(val ok: Boolean, val waitMs: Long = 0)

    fun hasPin(): Boolean = !prefs.getString(K_HASH, null).isNullOrBlank()

    fun setPin(pin: String): Boolean {
        if (pin.length !in 4..8 || pin.any { !it.isDigit() }) {
            android.util.Log.e("WanasPin", "pin rejected: needs 4-8 digits")
            return false
        }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs.edit()
            .putString(K_SALT, salt.joinToString("") { "%02x".format(it) })
            .putString(K_HASH, hash(pin, salt))
            .putInt(K_FAIL, 0)
            .putLong(K_FAIL_AT, 0L)
            .apply()
        android.util.Log.i("WanasPin", "pin set")
        return true
    }

    fun clear() {
        prefs.edit().remove(K_HASH).remove(K_SALT).putInt(K_FAIL, 0).putLong(K_FAIL_AT, 0L).apply()
        android.util.Log.i("WanasPin", "pin cleared")
    }

    /**
     * التحقق — بنفس منطق `verifyPin` في RN حرفيًا:
     * ٣ محاولات حرة، وبعدها قفل: ٣٠ ثانية ثم دقيقة ثم ٥ دقايق.
     * القفل بيتحسب من آخر محاولة غلط، والرمز الصح مايفتحش وهو محظور.
     */
    fun verify(pin: String, now: Long = System.currentTimeMillis()): PinCheck {
        val saltHex = prefs.getString(K_SALT, null) ?: return PinCheck(false)
        val stored = prefs.getString(K_HASH, null) ?: return PinCheck(false)
        val fails = prefs.getInt(K_FAIL, 0)
        val at = prefs.getLong(K_FAIL_AT, 0L)
        val wait = at + lockoutMs(fails) - now
        if (fails >= 3 && wait > 0) {
            android.util.Log.i("WanasPin", "verify blocked fails=$fails waitMs=$wait")
            return PinCheck(false, wait)
        }
        val salt = ByteArray(saltHex.length / 2) { saltHex.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
        if (hash(pin, salt) == stored) {
            prefs.edit().putInt(K_FAIL, 0).putLong(K_FAIL_AT, 0L).apply()
            android.util.Log.i("WanasPin", "verify ok=true fails=0")
            return PinCheck(true)
        }
        val n = fails + 1
        prefs.edit().putInt(K_FAIL, n).putLong(K_FAIL_AT, now).apply()
        android.util.Log.i("WanasPin", "verify ok=false fails=$n lockoutMs=${lockoutMs(n)}")
        return PinCheck(false, lockoutMs(n))
    }

    private fun hash(pin: String, salt: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        // تكرار 20000 مرة — إبطاء للتخمين زي التطبيق الحالي
        var digest = md.digest(salt + pin.toByteArray())
        repeat(20000) { digest = md.digest(digest + salt) }
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val K_HASH = "wanas.pin.hash"
        private const val K_SALT = "wanas.pin.salt"
        private const val K_FAIL = "wanas.pin.fail"
        private const val K_FAIL_AT = "wanas.pin.fail.at"

        /** نفس أرقام RN بالحرف: `lockoutMs` في lib/app-pin.ts. */
        fun lockoutMs(fails: Int): Long = when {
            fails < 3 -> 0L
            fails < 5 -> 30_000L
            fails < 7 -> 60_000L
            else -> 300_000L
        }
    }
}
