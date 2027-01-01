package com.specttre404.lastxwave.security

import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Zero-dependency passphrase-encrypted `.lxw` backup vault (AES-256-GCM + PBKDF2-HMAC-SHA256).
 * Binary layout: `"LXW1"` (4B) | Salt (16B) | IV (12B) | AES-GCM ciphertext + 128-bit auth tag.
 */
object EncryptedBackupVault {

    private val MAGIC = byteArrayOf('L'.code.toByte(), 'X'.code.toByte(), 'W'.code.toByte(), '1'.code.toByte())
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val TAG_BITS = 128
    private const val KEY_BITS = 256
    private const val PBKDF2_ITERATIONS = 120_000
    const val MIN_PASSPHRASE_LENGTH = 8

    fun isValidPassphrase(passphrase: CharArray): Boolean = passphrase.size >= MIN_PASSPHRASE_LENGTH

    private fun deriveKey(passphrase: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase, salt, PBKDF2_ITERATIONS, KEY_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    fun encryptPayload(plainJson: String, passphrase: CharArray): ByteArray {
        require(isValidPassphrase(passphrase)) { "Passphrase must be at least $MIN_PASSPHRASE_LENGTH characters" }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_LEN).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { rng.nextBytes(it) }
        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(MAGIC)
        val ciphertext = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))

        val out = ByteBuffer.allocate(MAGIC.size + SALT_LEN + IV_LEN + ciphertext.size)
        out.put(MAGIC)
        out.put(salt)
        out.put(iv)
        out.put(ciphertext)
        return out.array()
    }

    fun decryptPayload(lxwBytes: ByteArray, passphrase: CharArray): Result<String> = runCatching {
        require(isValidPassphrase(passphrase)) { "Passphrase must be at least $MIN_PASSPHRASE_LENGTH characters" }
        val minSize = MAGIC.size + SALT_LEN + IV_LEN + (TAG_BITS / 8)
        require(lxwBytes.size >= minSize) { "Vault file too small or truncated" }
        val header = lxwBytes.copyOfRange(0, MAGIC.size)
        require(header.contentEquals(MAGIC)) { "Invalid .lxw vault header" }

        val saltStart = MAGIC.size
        val ivStart = saltStart + SALT_LEN
        val ctStart = ivStart + IV_LEN
        val salt = lxwBytes.copyOfRange(saltStart, ivStart)
        val iv = lxwBytes.copyOfRange(ivStart, ctStart)
        val ciphertext = lxwBytes.copyOfRange(ctStart, lxwBytes.size)

        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(MAGIC)
        val plain = cipher.doFinal(ciphertext)
        String(plain, Charsets.UTF_8)
    }
}
