package com.omniai.studio.security

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.GeneralSecurityException

class BackupCryptoManagerTest {

    private val password = "correct horse battery staple"

    @Test
    fun roundTripReturnsOriginalPlaintext() {
        val plaintext = """{"chats":[{"id":1,"title":"v4.5 PMS"}]}"""
        val encrypted = BackupCryptoManager.encrypt(plaintext, password)
        assertEquals(plaintext, BackupCryptoManager.decrypt(encrypted, password))
    }

    @Test
    fun unicodeAndEmojiRoundTrip() {
        val plaintext = "नमस्ते दुनिया 🚀🔥"
        val encrypted = BackupCryptoManager.encrypt(plaintext, password)
        assertEquals(plaintext, BackupCryptoManager.decrypt(encrypted, password))
    }

    @Test
    fun emptyPlaintextRoundTrip() {
        val encrypted = BackupCryptoManager.encrypt("", password)
        assertEquals("", BackupCryptoManager.decrypt(encrypted, password))
    }

    @Test
    fun sameInputEncryptsDifferentlyEachTimeDueToRandomSaltAndIv() {
        val first = BackupCryptoManager.encrypt("same payload", password)
        val second = BackupCryptoManager.encrypt("same payload", password)
        assertFalse(
            "Encryption must use a fresh random salt and IV per call",
            first.contentEquals(second)
        )
    }

    @Test
    fun wrongPasswordIsRejectedByGcmTag() {
        val encrypted = BackupCryptoManager.encrypt("payload", password)
        assertThrows(GeneralSecurityException::class.java) {
            BackupCryptoManager.decrypt(encrypted, "wrong password")
        }
    }

    @Test
    fun tamperedCiphertextIsRejected() {
        val encrypted = BackupCryptoManager.encrypt("payload", password)
        val tampered = encrypted.copyOf()
        tampered[tampered.size - 1] = (tampered[tampered.size - 1].toInt() xor 0xFF).toByte()
        assertThrows(GeneralSecurityException::class.java) {
            BackupCryptoManager.decrypt(tampered, password)
        }
    }

    @Test
    fun shortPasswordIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            BackupCryptoManager.encrypt("payload", "12345")
        }
    }

    @Test
    fun invalidMagicHeaderIsRejected() {
        val garbage = ByteArray(64) { 7 }
        assertThrows(IllegalArgumentException::class.java) {
            BackupCryptoManager.decrypt(garbage, password)
        }
    }

    @Test
    fun truncatedPayloadIsRejected() {
        val encrypted = BackupCryptoManager.encrypt("payload", password)
        val truncated = encrypted.copyOf(20)
        assertThrows(IllegalArgumentException::class.java) {
            BackupCryptoManager.decrypt(truncated, password)
        }
    }

    @Test
    fun encryptedPayloadDoesNotContainPlaintext() {
        val plaintext = "UNIQUE_MARKER_12345"
        val encrypted = BackupCryptoManager.encrypt(plaintext, password)
        val asText = String(encrypted, Charsets.ISO_8859_1)
        assertFalse("Ciphertext must not embed the plaintext", asText.contains(plaintext))
    }

    @Test
    fun magicPrefixIsStable() {
        val encrypted = BackupCryptoManager.encrypt("payload", password)
        assertArrayEquals("OMNI".toByteArray(), encrypted.copyOf(4))
        assertTrue(encrypted.size > 4 + 1 + 16 + 12)
    }
}
