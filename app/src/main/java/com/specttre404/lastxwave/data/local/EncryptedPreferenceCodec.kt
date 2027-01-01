package com.specttre404.lastxwave.data.local

import android.content.Context
import com.specttre404.lastxwave.util.SecureVault

/**
 * Pluggable cipher interface so DataStore AEAD encoding is directly unit-testable
 * on JVM without Android Keystore hardware.
 */
interface CipherBackend {
    fun encrypt(plaintext: String, associatedData: String): String
    fun decrypt(ciphertext: String, associatedData: String): String
}

/**
 * Tink AES256-GCM AEAD codec for sensitive DataStore string entries (tokens,
 * API keys, sync secrets). Prefixes encrypted payloads with [PREFIX] so legacy
 * plaintext entries migrate seamlessly on first read.
 */
object EncryptedPreferenceCodec {
    const val PREFIX = "enc:v1:"
    private const val ASSOCIATED_DATA = "lastxwave_datastore_v1"

    fun androidBackend(context: Context): CipherBackend = object : CipherBackend {
        override fun encrypt(plaintext: String, associatedData: String): String =
            SecureVault.encrypt(context, plaintext, associatedData)

        override fun decrypt(ciphertext: String, associatedData: String): String =
            SecureVault.decrypt(context, ciphertext, associatedData)
    }

    fun encode(plaintext: String, backend: CipherBackend): String {
        if (plaintext.isEmpty()) return ""
        if (plaintext.startsWith(PREFIX)) return plaintext
        val cipher = runCatching { backend.encrypt(plaintext, ASSOCIATED_DATA) }.getOrNull().orEmpty()
        return if (cipher.isEmpty() || cipher == plaintext) plaintext else "$PREFIX$cipher"
    }

    fun decode(stored: String?, backend: CipherBackend): String {
        if (stored.isNullOrEmpty()) return ""
        if (!stored.startsWith(PREFIX)) return stored
        val payload = stored.removePrefix(PREFIX)
        if (payload.isEmpty()) return ""
        return runCatching { backend.decrypt(payload, ASSOCIATED_DATA) }.getOrDefault("")
    }

    fun encryptForStorage(context: Context, plaintext: String): String =
        encode(plaintext, androidBackend(context))

    fun decryptFromStorage(context: Context, stored: String?): String =
        decode(stored, androidBackend(context))
}
