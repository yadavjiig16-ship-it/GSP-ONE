package com.example.data

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordSecurity {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 10_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    // PBKDF2-HMAC-SHA256 verifier digest for Admin Studio owner access (no plaintext credential stored)
    private val ADMIN_VERIFIER_SALT = "gsp_mart_owner_v1_salt_93b76".toByteArray(Charsets.UTF_8)
    private const val ADMIN_VERIFIER_DIGEST_B64 = "gW8Z+wpVaygR1gj+d0mDNd6ciRo58ujjJ9Qmra23FSQ="

    data class HashedPassword(
        val saltBase64: String,
        val hashBase64: String,
    )

    fun hashPassword(password: String): HashedPassword {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val derived = deriveKey(password, salt)
        return HashedPassword(
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            hashBase64 = Base64.encodeToString(derived, Base64.NO_WRAP)
        )
    }

    fun verifyPassword(password: String, saltBase64: String, expectedHashBase64: String): Boolean {
        return try {
            val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
            val expected = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
            val actual = deriveKey(password, salt)
            MessageDigest.isEqual(actual, expected)
        } catch (_: Exception) {
            false
        }
    }

    fun verifyAdminCredentials(mobileId: String, password: String): Boolean {
        return try {
            val combined = "${mobileId.trim()}:${password.trim()}"
            val actual = deriveKey(combined, ADMIN_VERIFIER_SALT)
            val expected = Base64.decode(ADMIN_VERIFIER_DIGEST_B64, Base64.NO_WRAP)
            MessageDigest.isEqual(actual, expected)
        } catch (_: Exception) {
            false
        }
    }

    private fun deriveKey(secret: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(secret.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
