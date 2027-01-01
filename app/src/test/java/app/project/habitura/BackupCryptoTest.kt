package app.project.habitura

import app.project.habitura.data.backup.BackupCrypto
import app.project.habitura.data.repository.BackupManager
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class BackupCryptoTest {
    private val passphrase = "my_secure_passphrase".toCharArray()
    private val wrongPassphrase = "wrong_passphrase".toCharArray()
    private val plaintext = "{\"app\":\"habitura\",\"version\":1,\"habits\":[],\"logs\":[]}".toByteArray(Charsets.UTF_8)

    @Test
    fun encryptAndDecryptSuccess() {
        val envelope = BackupCrypto.encrypt(plaintext, passphrase)
        val decrypted = BackupCrypto.decrypt(envelope, passphrase)
        assertArrayEquals(plaintext, decrypted)
    }

    @Test(expected = Exception::class)
    fun decryptWrongPassphraseThrows() {
        val envelope = BackupCrypto.encrypt(plaintext, passphrase)
        BackupCrypto.decrypt(envelope, wrongPassphrase)
    }

    @Test(expected = Exception::class)
    fun decryptModifiedCiphertextThrows() {
        val envelope = BackupCrypto.encrypt(plaintext, passphrase)
        val modifiedCiphertext = envelope.ciphertext.let {
            if (it.isNotEmpty()) it.substring(0, it.length - 1) + (if (it.last() == 'A') 'B' else 'A') else "ABC"
        }
        val tamperedEnvelope = envelope.copy(ciphertext = modifiedCiphertext)
        BackupCrypto.decrypt(tamperedEnvelope, passphrase)
    }

    @Test(expected = Exception::class)
    fun invalidVersionThrows() {
        val envelope = BackupCrypto.encrypt(plaintext, passphrase)
        val invalidEnvelope = envelope.copy(version = 2)
        BackupCrypto.decrypt(invalidEnvelope, passphrase)
    }

    @Test
    fun passphraseDerivedBkIsPortableAcrossDevices() {
        val salt = ByteArray(16) { 7 }
        val firstBk = BackupCrypto.deriveKey(passphrase, salt, 100_000)
        val envelope = BackupCrypto.encrypt(plaintext, firstBk, salt, 100_000)
        val independentlyDerivedBk = BackupCrypto.deriveKey(passphrase, salt, 100_000)
        assertArrayEquals(plaintext, BackupCrypto.decrypt(envelope, independentlyDerivedBk))
    }

    @Test
    fun autoAndManualNamesDoNotCollide() {
        val date = LocalDate.of(2026, 12, 31)
        val dateTime = LocalDateTime.of(2026, 12, 31, 14, 35)
        assertEquals("habitura-auto-2026-12-31.hab", BackupManager.autoFileName(date))
        assertEquals("habitura-manual-2026-12-31_1435.hab", BackupManager.manualFileName(dateTime))
    }

    @Test
    fun autoRetentionDeletesOnlyOlderThanThirtyDays() {
        val now = LocalDate.of(2026, 12, 31)
        assertFalse(BackupManager.shouldDeleteAutoFile(LocalDate.of(2026, 12, 1), now))
        assertTrue(BackupManager.shouldDeleteAutoFile(LocalDate.of(2026, 11, 30), now))
    }
}
