package org.recoverytrack.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class PinStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun hasPin(): Boolean = prefs.contains(KEY_PAYLOAD)

    fun setPin(pin: String) {
        val salt = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }
        val hash = sha256(salt + pin.toByteArray(Charsets.UTF_8))
        val plain = salt + hash
        prefs.edit().putString(KEY_PAYLOAD, encrypt(plain)).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_PAYLOAD).apply()
    }

    fun matches(pin: String): Boolean {
        val plain = decrypt(prefs.getString(KEY_PAYLOAD, null) ?: return false) ?: return false
        if (plain.size != 48) return false
        val salt = plain.copyOfRange(0, 16)
        val expected = plain.copyOfRange(16, 48)
        val actual = sha256(salt + pin.toByteArray(Charsets.UTF_8))
        return expected.contentEquals(actual)
    }

    private fun sha256(bytes: ByteArray): ByteArray {
        return java.security.MessageDigest.getInstance("SHA-256").digest(bytes)
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plain: ByteArray): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plain)
        val packed = ByteArray(iv.size + encrypted.size)
        iv.copyInto(packed)
        encrypted.copyInto(packed, iv.size)
        return Base64.encodeToString(packed, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): ByteArray? {
        return try {
            val packed = Base64.decode(encoded, Base64.NO_WRAP)
            if (packed.size < 13) return null
            val iv = packed.copyOfRange(0, 12)
            val encrypted = packed.copyOfRange(12, packed.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
            cipher.doFinal(encrypted)
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val FILE = "recoverytrack_pin"
        private const val KEY_PAYLOAD = "pin_hash"
        private const val ALIAS = "recoverytrack_pin_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
