package `in`.nijatva.notes

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Passphrase vault. PBKDF2-HMAC-SHA256 (the platform KDF; Argon2 needs a native library)
 * derives a 256-bit key, AES-256-GCM encrypts each note with a fresh nonce, and the key lives in
 * memory only until the app goes to the background.
 */
object Vault {

    private const val PREFS = "vault"
    private const val K_SALT = "salt"
    private const val K_CHECK = "check"
    private const val CHECK_TEXT = "nijatva-vault-check"
    private const val ITERATIONS = 120000
    private val RNG = SecureRandom()

    private var key: ByteArray? = null

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @JvmStatic
    fun isSet(context: Context): Boolean = prefs(context).contains(K_SALT)

    @JvmStatic
    fun isUnlocked(): Boolean = key != null

    @JvmStatic
    fun key(): ByteArray? = key

    /** Wipes the key rather than dropping the reference: the bytes should not linger. */
    @JvmStatic
    fun lock() {
        key?.let { java.util.Arrays.fill(it, 0.toByte()) }
        key = null
    }

    @Throws(Exception::class)
    @JvmStatic
    fun setup(context: Context, pass: String) {
        val salt = ByteArray(16).also { RNG.nextBytes(it) }
        val k = derive(pass, salt)
        prefs(context).edit()
            .putString(K_SALT, b64(salt))
            .putString(K_CHECK, encrypt(k, CHECK_TEXT))
            .apply()
        key = k
    }

    @JvmStatic
    fun unlock(context: Context, pass: String): Boolean {
        try {
            val saltStr = prefs(context).getString(K_SALT, "").orEmpty()
            val checkStr = prefs(context).getString(K_CHECK, "").orEmpty()
            if (saltStr.isEmpty() || checkStr.isEmpty()) return false

            val k = derive(pass, Base64.decode(saltStr, Base64.NO_WRAP))
            if (CHECK_TEXT == decrypt(k, checkStr)) {
                key = k
                return true
            }
            java.util.Arrays.fill(k, 0.toByte())
        } catch (ignored: Exception) {
            // A wrong passphrase is not an error; it is a no.
        }
        return false
    }

    @Throws(Exception::class)
    private fun derive(pass: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pass.toCharArray(), salt, ITERATIONS, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val out = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return out
    }

    @Throws(Exception::class)
    @JvmStatic
    fun encrypt(k: ByteArray, plain: String): String {
        val iv = ByteArray(12).also { RNG.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(k, "AES"), GCMParameterSpec(128, iv))
        val cipherText = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return b64(iv) + ":" + b64(cipherText)
    }

    @Throws(Exception::class)
    @JvmStatic
    fun decrypt(k: ByteArray, blob: String): String {
        val i = blob.indexOf(':')
        require(i >= 0) { "bad blob" }
        val iv = Base64.decode(blob.substring(0, i), Base64.NO_WRAP)
        val cipherText = Base64.decode(blob.substring(i + 1), Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(k, "AES"), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(cipherText), Charsets.UTF_8)
    }

    private fun b64(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
}
