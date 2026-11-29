package com.mb.mylove.crypto

import java.nio.ByteBuffer
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.PublicKey
import java.security.SecureRandom
import java.security.spec.MGF1ParameterSpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource
import javax.crypto.spec.SecretKeySpec

/**
 * All encryption of data that leaves the phone. Nothing here depends on Android, so it is tested
 * on a plain JVM.
 *
 * Three kinds of ciphertext, each a base64 string whose first byte says which it is:
 *
 *  1  A box for the admin key. `01 | len(2) | RSA-OAEP(SHA-256, MGF1-SHA-256)(aesKey) | iv(12) | AES-256-GCM`
 *     Only the holder of the admin private key can open it. Used for account data staff may see.
 *  2  A box for one user. Same layout, but MGF1 uses SHA-1, which is what the phone's hardware
 *     key store supports. Only that user's phone can open it.
 *  3  Data under a couple's shared key. `03 | iv(12) | AES-256-GCM`. Only the two partners hold the key.
 *
 * The GCM tag is 128 bits and is the last 16 bytes of the AES output.
 */
object Crypto {
    const val KIND_ADMIN_BOX: Byte = 1
    const val KIND_USER_BOX: Byte = 2
    const val KIND_SHARED: Byte = 3

    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val KEY_BYTES = 32
    private val random = SecureRandom()

    val adminOaep = OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT)
    val userOaep = OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA1, PSource.PSpecified.DEFAULT)

    fun newKey(): ByteArray = ByteArray(KEY_BYTES).also(random::nextBytes)

    fun publicKey(base64: String): PublicKey =
        KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(base64)))

    /** A short name for a public key, to tell whether a wrapped key was made for it. */
    fun fingerprint(publicKeyBase64: String): String =
        MessageDigest.getInstance("SHA-256").digest(Base64.getDecoder().decode(publicKeyBase64))
            .take(8).joinToString("") { "%02x".format(it) }

    /** Encrypts a key for one user's public key. The result is raw RSA output, base64. */
    fun wrapKeyForUser(publicKeyBase64: String, key: ByteArray): String =
        Base64.getEncoder().encodeToString(rsaEncrypt(publicKeyBase64, key, userOaep))

    fun sealForAdmin(adminPublicKeyBase64: String, plaintext: String): String =
        seal(KIND_ADMIN_BOX, adminPublicKeyBase64, adminOaep, plaintext)

    fun sealForUser(publicKeyBase64: String, plaintext: String): String =
        seal(KIND_USER_BOX, publicKeyBase64, userOaep, plaintext)

    /**
     * Opens a box of [kind]. [unwrap] turns the RSA-encrypted key back into the AES key; on a phone
     * that happens inside the hardware key store. Returns null if the box is not valid or not ours.
     */
    fun open(kind: Byte, box: String, unwrap: (ByteArray) -> ByteArray?): String? = runCatching {
        val buffer = ByteBuffer.wrap(Base64.getDecoder().decode(box))
        if (buffer.get() != kind) return null
        val wrapped = ByteArray(buffer.short.toInt() and 0xFFFF).also { buffer.get(it) }
        val key = unwrap(wrapped) ?: return null
        aesDecrypt(key, buffer)
    }.getOrNull()

    fun encrypt(key: ByteArray, plaintext: String): String {
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val body = aes(Cipher.ENCRYPT_MODE, key, iv).doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(byteArrayOf(KIND_SHARED) + iv + body)
    }

    fun decrypt(key: ByteArray, box: String): String? = runCatching {
        val buffer = ByteBuffer.wrap(Base64.getDecoder().decode(box))
        if (buffer.get() != KIND_SHARED) return null
        aesDecrypt(key, buffer)
    }.getOrNull()

    private fun seal(kind: Byte, publicKeyBase64: String, oaep: OAEPParameterSpec, plaintext: String): String {
        val key = newKey()
        val wrapped = rsaEncrypt(publicKeyBase64, key, oaep)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val body = aes(Cipher.ENCRYPT_MODE, key, iv).doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val out = ByteBuffer.allocate(1 + 2 + wrapped.size + iv.size + body.size)
        out.put(kind).putShort(wrapped.size.toShort()).put(wrapped).put(iv).put(body)
        return Base64.getEncoder().encodeToString(out.array())
    }

    private fun rsaEncrypt(publicKeyBase64: String, data: ByteArray, oaep: OAEPParameterSpec): ByteArray =
        Cipher.getInstance("RSA/ECB/OAEPPadding").run {
            init(Cipher.ENCRYPT_MODE, publicKey(publicKeyBase64), oaep)
            doFinal(data)
        }

    private fun aesDecrypt(key: ByteArray, buffer: ByteBuffer): String {
        val iv = ByteArray(IV_BYTES).also { buffer.get(it) }
        val body = ByteArray(buffer.remaining()).also { buffer.get(it) }
        return String(aes(Cipher.DECRYPT_MODE, key, iv).doFinal(body), Charsets.UTF_8)
    }

    private fun aes(mode: Int, key: ByteArray, iv: ByteArray): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply { init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, iv)) }
}
