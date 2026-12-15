package com.lastwave.app.util

import android.content.Context
import com.google.crypto.tink.Aead
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.PredefinedAeadParameters
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import java.nio.charset.StandardCharsets
import java.util.Base64

/**
 * Local-first AEAD encryption/decryption wrapper backed by Google Tink + Android Keystore.
 * Stores user-supplied Last.fm & self-hosted tokens securely on-device with zero cloud dependencies.
 */
object SecureVault {

    private const val KEYSET_NAME = "lastxwave_vault_keyset"
    private const val PREF_FILE_NAME = "lastxwave_vault_prefs"
    private const val MASTER_KEY_URI = "android-keystore://lastxwave_master_key"

    @Volatile
    private var aeadInstance: Aead? = null

    private fun getAead(context: Context): Aead {
        val existing = aeadInstance
        if (existing != null) return existing
        return synchronized(this) {
            val instance = aeadInstance
            if (instance != null) {
                instance
            } else {
                AeadConfig.register()
                val keysetHandle = AndroidKeysetManager.Builder()
                    .withSharedPref(context, KEYSET_NAME, PREF_FILE_NAME)
                    .withKeyTemplate(com.google.crypto.tink.KeyTemplates.get("AES256_GCM"))
                    .withMasterKeyUri(MASTER_KEY_URI)
                    .build()
                    .keysetHandle

                val created: Aead = keysetHandle.getPrimitive(Aead::class.java)
                aeadInstance = created
                created
            }
        }
    }

    /**
     * Encrypts plain text value into Base64-encoded Tink AEAD ciphertext.
     */
    fun encrypt(context: Context, plaintext: String, associatedData: String = "lastxwave_v1"): String {
        if (plaintext.isEmpty()) return ""
        return try {
            val aead = getAead(context)
            val ciphertext = aead.encrypt(
                plaintext.toByteArray(StandardCharsets.UTF_8),
                associatedData.toByteArray(StandardCharsets.UTF_8),
            )
            Base64.getEncoder().encodeToString(ciphertext)
        } catch (_: Exception) {
            plaintext
        }
    }

    /**
     * Decrypts Base64-encoded Tink AEAD ciphertext back into plain text.
     */
    fun decrypt(context: Context, ciphertextBase64: String, associatedData: String = "lastxwave_v1"): String {
        if (ciphertextBase64.isEmpty()) return ""
        return try {
            val aead = getAead(context)
            val decodedBytes = Base64.getDecoder().decode(ciphertextBase64)
            val plaintextBytes = aead.decrypt(
                decodedBytes,
                associatedData.toByteArray(StandardCharsets.UTF_8),
            )
            String(plaintextBytes, StandardCharsets.UTF_8)
        } catch (_: Exception) {
            ciphertextBase64
        }
    }
}
