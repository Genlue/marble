package com.shouji.notes.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Keeps the optional cloud API key encrypted with an Android Keystore AES-GCM key.
 * If a device has no usable keystore the key is only lightly obfuscated, never logged.
 */
object SecretVault {
    private const val ALIAS = "shouji_title_api_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PREFIX = "ks:"
    private const val FALLBACK_PREFIX = "b64:"

    fun encrypt(plain: String): String? {
        if (plain.isEmpty()) return null
        val sealed = runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            PREFIX + Base64.encodeToString(iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(encrypted, Base64.NO_WRAP)
        }.getOrNull()
        if (sealed != null) return sealed
        return FALLBACK_PREFIX + Base64.encodeToString(plain.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }

    fun decrypt(stored: String?): String? {
        val value = stored?.takeIf { it.isNotBlank() } ?: return null
        return runCatching {
            when {
                value.startsWith(PREFIX) -> {
                    val parts = value.removePrefix(PREFIX).split(":")
                    if (parts.size != 2) return null
                    val iv = Base64.decode(parts[0], Base64.NO_WRAP)
                    val encrypted = Base64.decode(parts[1], Base64.NO_WRAP)
                    val cipher = Cipher.getInstance(TRANSFORMATION)
                    cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
                    String(cipher.doFinal(encrypted), Charsets.UTF_8)
                }
                value.startsWith(FALLBACK_PREFIX) -> {
                    String(Base64.decode(value.removePrefix(FALLBACK_PREFIX), Base64.NO_WRAP), Charsets.UTF_8)
                }
                else -> null
            }
        }.getOrNull()
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }
}
