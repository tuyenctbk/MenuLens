package com.example.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val TAG = "ByokKeyVault"
private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
private const val KEY_ALIAS = "menulens_byok_gemini_aes_key"
private const val PREFS_NAME = "menulens_byok_vault"
private const val PREF_CIPHERTEXT = "gemini_key_ciphertext"
private const val PREF_IV = "gemini_key_iv"
private const val PREF_HINT = "gemini_key_hint"

/**
 * Hardware-backed Android Keystore AES-GCM vault for optional user-supplied BYOK Gemini API keys.
 * End-user keys remain strictly on-device and are never stored in .env or BuildConfig.
 */
class ByokKeyVault(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasSavedKey(): Boolean {
        val hasCipher = !prefs.getString(PREF_CIPHERTEXT, null).isNullOrBlank()
        val hasIv = !prefs.getString(PREF_IV, null).isNullOrBlank()
        return hasCipher && hasIv
    }

    fun getMaskedHint(): String? = prefs.getString(PREF_HINT, null)?.takeIf { it.isNotBlank() }

    fun saveKey(rawKey: String): Boolean {
        val trimmed = rawKey.trim()
        if (trimmed.length < 16) return false
        return try {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val encrypted = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
            val hint = if (trimmed.length >= 10) {
                "${trimmed.take(6)}••••${trimmed.takeLast(4)}"
            } else {
                "••••••••"
            }
            prefs.edit()
                .putString(PREF_CIPHERTEXT, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString(PREF_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                .putString(PREF_HINT, hint)
                .commit()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to encrypt BYOK API key", e)
            false
        }
    }

    fun loadKey(): String? {
        val cipherB64 = prefs.getString(PREF_CIPHERTEXT, null) ?: return null
        val ivB64 = prefs.getString(PREF_IV, null) ?: return null
        return try {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val spec = GCMParameterSpec(128, Base64.decode(ivB64, Base64.NO_WRAP))
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)
            val plain = cipher.doFinal(Base64.decode(cipherB64, Base64.NO_WRAP))
            String(plain, Charsets.UTF_8).takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decrypt BYOK API key; clearing unreadable entry", e)
            clearKey()
            null
        }
    }

    fun clearKey() {
        prefs.edit().clear().commit()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }
}
