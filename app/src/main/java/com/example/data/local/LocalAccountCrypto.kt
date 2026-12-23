package com.example.data.local

import java.security.MessageDigest
import java.security.SecureRandom

object LocalAccountCrypto {
    const val GUEST_USERNAME = "guest"
    private val rng = SecureRandom()

    fun normalizeUsername(raw: String): String = raw.trim().lowercase()

    fun validateUsername(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.length !in 3..20) {
            return "Username must be 3 to 20 characters."
        }
        if (!trimmed.matches(Regex("^[a-zA-Z0-9_]+$"))) {
            return "Username can only use letters, numbers, and underscores."
        }
        if (normalizeUsername(trimmed) == GUEST_USERNAME) {
            return "\"guest\" is reserved for Guest mode. Pick another username or use Continue as Guest."
        }
        return null
    }

    fun validatePassword(password: String): String? {
        if (password.length < 6) {
            return "Password must be at least 6 characters."
        }
        if (password.length > 128) {
            return "Password must be 128 characters or fewer."
        }
        return null
    }

    fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        rng.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPassword(saltHex: String, password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$saltHex:$password".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(saltHex: String, password: String, expectedHashHex: String): Boolean {
        if (saltHex.isBlank() || expectedHashHex.isBlank()) return false
        val actual = hashPassword(saltHex, password).toByteArray(Charsets.UTF_8)
        val expected = expectedHashHex.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(actual, expected)
    }
}
