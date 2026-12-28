package com.example.domain

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Cryptographic helpers for SG Football team registration security codes and invite tokens.
 * - Uses SecureRandom (CSPRNG) for unpredictable codes and salts.
 * - Stores only SHA-256 salted digests in Firestore (never plaintext codes).
 * - Uses MessageDigest.isEqual for constant-time digest comparison.
 */
object SecurityCodeUtil {
    private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" // avoids O/0/I/1 confusion
    private const val TOKEN_ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789"
    private val rng = SecureRandom()

    fun generateTeamCode(prefix: String = "SG"): String {
        val part1 = randomFromAlphabet(CODE_ALPHABET, 4)
        val part2 = randomFromAlphabet(CODE_ALPHABET, 4)
        val part3 = randomFromAlphabet(CODE_ALPHABET, 4)
        return "$prefix-$part1-$part2-$part3"
    }

    fun normalizeCode(raw: String): String =
        raw.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        rng.nextBytes(bytes)
        return bytes.toHex()
    }

    fun generateInviteToken(length: Int = 24): String =
        randomFromAlphabet(TOKEN_ALPHABET, length.coerceIn(16, 48))

    fun hashCodeWithSalt(rawCode: String, saltHex: String): String {
        val normalized = normalizeCode(rawCode)
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(saltHex.toByteArray(Charsets.UTF_8))
        digest.update(":".toByteArray(Charsets.UTF_8))
        digest.update(normalized.toByteArray(Charsets.UTF_8))
        return digest.digest().toHex()
    }

    fun verifyCode(rawCode: String, saltHex: String, expectedHashHex: String): Boolean {
        if (rawCode.isBlank() || saltHex.isBlank() || expectedHashHex.isBlank()) return false
        val actual = hashCodeWithSalt(rawCode, saltHex).toByteArray(Charsets.UTF_8)
        val expected = expectedHashHex.trim().lowercase().toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(actual, expected)
    }

    fun hintLast4(rawCode: String): String {
        val normalized = normalizeCode(rawCode)
        return if (normalized.length >= 4) normalized.takeLast(4) else normalized
    }

    private fun randomFromAlphabet(alphabet: String, length: Int): String {
        val sb = StringBuilder(length)
        repeat(length) {
            sb.append(alphabet[rng.nextInt(alphabet.length)])
        }
        return sb.toString()
    }

    private fun ByteArray.toHex(): String =
        joinToString("") { "%02x".format(it) }
}
