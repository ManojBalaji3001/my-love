package com.mb.mylove.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.util.Base64
import javax.crypto.Cipher
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Each account's private key on this phone. It is created inside the Android key store, which
 * will use it to decrypt but never hands it out, so it cannot be copied off the phone, backed up
 * or sent anywhere. Reinstalling the app or changing phone therefore means a new key; the
 * partner's phone then shares the couple's key with it again.
 */
@Singleton
class KeyVault @Inject constructor() {
    private val store: KeyStore = KeyStore.getInstance(PROVIDER).apply { load(null) }

    private fun alias(uid: String) = "mylove_account_$uid"

    /** This account's public key as base64 X.509, or null if this phone has no key for it. */
    fun publicKey(uid: String): String? = runCatching {
        store.getCertificate(alias(uid))?.publicKey?.encoded?.let(Base64.getEncoder()::encodeToString)
    }.getOrNull()

    /** Returns the public key, creating the key pair first if this phone does not have one. */
    @Synchronized
    fun ensure(uid: String): String {
        publicKey(uid)?.let { return it }
        val spec = KeyGenParameterSpec.Builder(alias(uid), KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(2048)
            .setDigests(KeyProperties.DIGEST_SHA256, KeyProperties.DIGEST_SHA1)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_RSA_OAEP)
            .build()
        KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_RSA, PROVIDER).apply { initialize(spec) }.generateKeyPair()
        return checkNotNull(publicKey(uid)) { "Key pair was not created" }
    }

    /** Decrypts something encrypted for this account's public key. Null if it was not, or there is no key. */
    fun unwrap(uid: String, wrapped: ByteArray): ByteArray? = runCatching {
        val privateKey = store.getKey(alias(uid), null) as? PrivateKey ?: return null
        Cipher.getInstance("RSA/ECB/OAEPPadding").run {
            init(Cipher.DECRYPT_MODE, privateKey, Crypto.userOaep)
            doFinal(wrapped)
        }
    }.getOrNull()

    fun delete(uid: String) {
        runCatching { store.deleteEntry(alias(uid)) }
    }

    private companion object {
        const val PROVIDER = "AndroidKeyStore"
    }
}
