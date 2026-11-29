package com.mb.mylove.domain

import kotlin.random.Random

/**
 * The short code a partner types to find you. Six characters from an alphabet without the
 * look-alikes 0, O, 1 and I, so it survives being read aloud or copied by hand.
 * The security rules accept exactly this shape; keep the two in step.
 */
object LoveId {
    const val LENGTH = 6
    const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    /** What a QR code carries: this prefix followed by the ID. */
    const val QR_PREFIX = "MYLOVE:"

    fun generate(random: Random = Random.Default): String =
        buildString { repeat(LENGTH) { append(ALPHABET[random.nextInt(ALPHABET.length)]) } }

    /** Tidies what a person typed or scanned: drops spaces, dashes and the QR prefix, upper-cases. */
    fun normalize(input: String): String =
        input.trim().uppercase().removePrefix(QR_PREFIX).filter { it.isLetterOrDigit() }

    fun isValid(code: String): Boolean = code.length == LENGTH && code.all { it in ALPHABET }
}
