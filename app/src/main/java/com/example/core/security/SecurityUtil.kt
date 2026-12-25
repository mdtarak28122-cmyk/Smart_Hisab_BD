package com.example.core.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographically strong local credential hashing using PBKDF2WithHmacSHA256
 * with per-record random salt and constant-time comparison.
 */
object SecurityUtil {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    fun generateSalt(): String {
        val bytes = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun hashSecret(secret: CharArray, saltBase64: String): String {
        val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
        val spec = PBEKeySpec(secret, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            val derived = factory.generateSecret(spec).encoded
            Base64.encodeToString(derived, Base64.NO_WRAP)
        } finally {
            spec.clearPassword()
        }
    }

    fun hashSecret(secret: String, saltBase64: String): String =
        hashSecret(secret.toCharArray(), saltBase64)

    fun verifySecret(secret: String, saltBase64: String, expectedHashBase64: String): Boolean {
        val computed = hashSecret(secret, saltBase64)
        val a = Base64.decode(computed, Base64.NO_WRAP)
        val b = runCatching { Base64.decode(expectedHashBase64, Base64.NO_WRAP) }.getOrNull() ?: return false
        return MessageDigest.isEqual(a, b)
    }

    fun maskNid(nid: String?): String {
        if (nid.isNullOrBlank()) return ""
        val clean = nid.trim()
        if (clean.length <= 4) return "••••"
        return "•".repeat((clean.length - 4).coerceAtMost(8)) + clean.takeLast(4)
    }

    fun generateRecoveryCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString(8) {
            repeat(8) { append(chars[random.nextInt(chars.length)]) }
        }
    }
}
