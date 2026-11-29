package com.mb.mylove.domain

import java.security.MessageDigest
import java.security.SecureRandom

/** The app lock PIN is never stored; only a salted hash of it is. */
object PinHasher {
    const val MIN_LENGTH = 4
    const val MAX_LENGTH = 8

    fun isValidPin(pin: String): Boolean = pin.length in MIN_LENGTH..MAX_LENGTH && pin.all { it.isDigit() }

    fun newSalt(): String = ByteArray(16).also { SecureRandom().nextBytes(it) }.toHex()

    fun hash(pin: String, salt: String): String {
        var digest = (salt + pin).toByteArray(Charsets.UTF_8)
        val sha = MessageDigest.getInstance("SHA-256")
        repeat(ROUNDS) { digest = sha.digest(digest) }
        return digest.toHex()
    }

    fun matches(pin: String, salt: String, expectedHash: String): Boolean =
        MessageDigest.isEqual(hash(pin, salt).toByteArray(), expectedHash.toByteArray())

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private const val ROUNDS = 10_000
}
