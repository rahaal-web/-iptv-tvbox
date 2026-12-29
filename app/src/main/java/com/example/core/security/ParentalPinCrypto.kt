package com.example.core.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Stores and verifies the parental control PIN strictly as a salted SHA-256 digest
 * ("base64(salt):base64(hash)") with constant-time comparison. Never stores plaintext PINs.
 */
object ParentalPinCrypto {
    private const val SALT_BYTES = 16
    private const val SEPARATOR = ":"
    private val random = SecureRandom()

    fun isValidPinFormat(pin: String): Boolean =
        pin.length in 4..6 && pin.all { it.isDigit() }

    fun hashPin(pin: String): String {
        val salt = ByteArray(SALT_BYTES)
        random.nextBytes(salt)
        val digest = computeDigest(salt, pin)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(digest, Base64.NO_WRAP)
        return "$saltB64$SEPARATOR$hashB64"
    }

    fun verifyPin(pin: String, stored: String): Boolean {
        if (stored.isBlank() || !isValidPinFormat(pin)) return false
        val parts = stored.split(SEPARATOR)
        if (parts.size != 2) return false
        val salt = runCatching { Base64.decode(parts[0], Base64.NO_WRAP) }.getOrNull() ?: return false
        val expected = runCatching { Base64.decode(parts[1], Base64.NO_WRAP) }.getOrNull() ?: return false
        val actual = computeDigest(salt, pin)
        return MessageDigest.isEqual(actual, expected)
    }

    private fun computeDigest(salt: ByteArray, pin: String): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        return md.digest(pin.toByteArray(Charsets.UTF_8))
    }
}
