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
            .apply()
        android.util.Log.i("WanasPin", "pin set")
        return true
    }

    fun clear() {
        prefs.edit().remove(K_HASH).remove(K_SALT).putInt(K_FAIL, 0).apply()
        android.util.Log.i("WanasPin", "pin cleared")
    }

    fun verify(pin: String): Boolean {
        val saltHex = prefs.getString(K_SALT, null) ?: return false
        val stored = prefs.getString(K_HASH, null) ?: return false
        val salt = ByteArray(saltHex.length / 2) { saltHex.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
        val ok = hash(pin, salt) == stored
        val fails = prefs.getInt(K_FAIL, 0) + if (ok) 0 else 1
        prefs.edit().putInt(K_FAIL, if (ok) 0 else fails).apply()
        android.util.Log.i("WanasPin", "verify ok=$ok fails=$fails")
        return ok
    }

    private fun hash(pin: String, salt: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        // تكرار 20000 مرة — إبطاء للتخمين زي التطبيق الحالي
        var digest = md.digest(salt + pin.toByteArray())
        repeat(20000) { digest = md.digest(digest + salt) }
        return digest.joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val K_HASH = "wanas.pin.hash"
        const val K_SALT = "wanas.pin.salt"
        const val K_FAIL = "wanas.pin.fail"
    }
}
