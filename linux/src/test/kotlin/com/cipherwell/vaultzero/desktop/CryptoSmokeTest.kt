package com.cipherwell.vaultzero.desktop

import com.example.crypto.Bip39Recovery
import com.example.crypto.KdfSpec
import com.example.crypto.VaultCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CryptoSmokeTest {

    @Test
    fun `aes gcm round trip and tamper detection`() {
        val key = VaultCrypto.generateRandomKey()
        val aad = "test".toByteArray()
        val encrypted = VaultCrypto.encrypt("secret value", key, aad)
        assertEquals("secret value", VaultCrypto.decrypt(encrypted, key, aad))
        val tampered = encrypted.dropLast(2) + "AA"
        val failed = runCatching { VaultCrypto.decrypt(tampered, key, aad) }.isFailure
        assertTrue(failed)
    }

    @Test
    fun `argon2id derivation is deterministic and salt bound`() {
        val spec = KdfSpec.CURRENT
        val salt = ByteArray(16) { it.toByte() }
        val a = VaultCrypto.deriveKey("password", salt, spec).encoded
        val b = VaultCrypto.deriveKey("password", salt, spec).encoded
        val c = VaultCrypto.deriveKey("password", salt + 1, spec).encoded
        assertTrue(a.contentEquals(b))
        assertFalse(a.contentEquals(c))
    }

    @Test
    fun `bip39 phrase validates and rejects a changed word`() {
        val phrase = "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about"
        assertTrue(VaultCrypto.validateRecoveryPhrase(phrase))
        val changed = phrase.replaceLast("about", "abandon")
        assertNotEquals(phrase, changed)
        assertFalse(VaultCrypto.validateRecoveryPhrase(changed))
    }

    private fun String.replaceLast(old: String, new: String): String =
        substringBeforeLast(old) + new + substringAfterLast(old)
}
