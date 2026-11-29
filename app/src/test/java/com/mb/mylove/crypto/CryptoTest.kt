package com.mb.mylove.crypto

import java.io.File
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.OAEPParameterSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CryptoTest {
    private fun keyPair(bits: Int = 2048): KeyPair = KeyPairGenerator.getInstance("RSA").apply { initialize(bits) }.generateKeyPair()
    private fun KeyPair.publicBase64() = Base64.getEncoder().encodeToString(public.encoded)
    private fun KeyPair.unwrapper(oaep: OAEPParameterSpec): (ByteArray) -> ByteArray? = { wrapped ->
        runCatching { Cipher.getInstance("RSA/ECB/OAEPPadding").run { init(Cipher.DECRYPT_MODE, private, oaep); doFinal(wrapped) } }.getOrNull()
    }

    @Test
    fun sharedKeyRoundTrip() {
        val key = Crypto.newKey()
        val box = Crypto.encrypt(key, "Thank you for the tea ☕ அன்பு")
        assertEquals("Thank you for the tea ☕ அன்பு", Crypto.decrypt(key, box))
    }

    @Test
    fun sharedKeyCiphertextIsDifferentEveryTimeAndHidesThePlaintext() {
        val key = Crypto.newKey()
        val a = Crypto.encrypt(key, "Priya")
        val b = Crypto.encrypt(key, "Priya")
        assertNotEquals(a, b)
        assert(!String(Base64.getDecoder().decode(a), Charsets.ISO_8859_1).contains("Priya"))
    }

    @Test
    fun wrongKeyOrTamperedDataDoesNotDecrypt() {
        val box = Crypto.encrypt(Crypto.newKey(), "secret")
        assertNull(Crypto.decrypt(Crypto.newKey(), box))
        val key = Crypto.newKey()
        val bytes = Base64.getDecoder().decode(Crypto.encrypt(key, "secret"))
        bytes[bytes.size - 1] = (bytes[bytes.size - 1].toInt() xor 1).toByte()
        assertNull(Crypto.decrypt(key, Base64.getEncoder().encodeToString(bytes)))
        assertNull(Crypto.decrypt(key, "not base64 at all!"))
    }

    @Test
    fun userBoxOpensOnlyForItsOwner() {
        val alice = keyPair()
        val bob = keyPair()
        val box = Crypto.sealForUser(alice.publicBase64(), """{"name":"Bob"}""")
        assertEquals("""{"name":"Bob"}""", Crypto.open(Crypto.KIND_USER_BOX, box, alice.unwrapper(Crypto.userOaep)))
        assertNull(Crypto.open(Crypto.KIND_USER_BOX, box, bob.unwrapper(Crypto.userOaep)))
        assertNull(Crypto.open(Crypto.KIND_ADMIN_BOX, box, alice.unwrapper(Crypto.userOaep)))
    }

    @Test
    fun wrappedCoupleKeyReachesBothPartners() {
        val alice = keyPair()
        val bob = keyPair()
        val coupleKey = Crypto.newKey()
        val message = Crypto.encrypt(coupleKey, "Our start date")
        for (partner in listOf(alice, bob)) {
            val wrapped = Base64.getDecoder().decode(Crypto.wrapKeyForUser(partner.publicBase64(), coupleKey))
            val unwrapped = partner.unwrapper(Crypto.userOaep)(wrapped)!!
            assertEquals("Our start date", Crypto.decrypt(unwrapped, message))
        }
    }

    @Test
    fun adminBoxOpensWithTheAdminKeyOnly() {
        val admin = keyPair(3072)
        val box = Crypto.sealForAdmin(admin.publicBase64(), """{"name":"Alice"}""")
        assertEquals("""{"name":"Alice"}""", Crypto.open(Crypto.KIND_ADMIN_BOX, box, admin.unwrapper(Crypto.adminOaep)))
        assertNull(Crypto.open(Crypto.KIND_ADMIN_BOX, box, keyPair().unwrapper(Crypto.adminOaep)))
    }

    @Test
    fun theBundledAdminKeyIsAUsable3072BitRsaKey() {
        val key = Crypto.publicKey(ADMIN_PUBLIC_KEY) as java.security.interfaces.RSAPublicKey
        assertEquals(3072, key.modulus.bitLength())
        assert(Crypto.sealForAdmin(ADMIN_PUBLIC_KEY, "x").isNotEmpty())
    }

    /** Writes a box made with the real admin public key, for firebase/admin-tools/decrypt.mjs to open. */
    @Test
    fun writeSampleForTheAdminTool() {
        val out = File("build/admin-box-sample.txt")
        out.parentFile.mkdirs()
        out.writeText(Crypto.sealForAdmin(ADMIN_PUBLIC_KEY, """{"name":"Sample user"}"""))
    }

    @Test
    fun fingerprintIsStableAndDistinguishesKeys() {
        val a = keyPair().publicBase64()
        assertEquals(Crypto.fingerprint(a), Crypto.fingerprint(a))
        assertNotEquals(Crypto.fingerprint(a), Crypto.fingerprint(keyPair().publicBase64()))
        assertEquals(16, Crypto.fingerprint(a).length)
    }
}
