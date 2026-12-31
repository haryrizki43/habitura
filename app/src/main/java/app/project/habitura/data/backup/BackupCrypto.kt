package app.project.habitura.data.backup

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object BackupCrypto {
    private const val KEY_LENGTH = 256
    private const val TAG_LENGTH = 128
    const val DEFAULT_ITERATIONS = 100_000
    const val MAX_FILE_SIZE = 10 * 1024 * 1024L // 10 MB

    fun deriveKey(passphrase: CharArray, salt: ByteArray, iterations: Int): SecretKey {
        val spec = PBEKeySpec(passphrase, salt, iterations, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val tmp = factory.generateSecret(spec)
        spec.clearPassword()
        return SecretKeySpec(tmp.encoded, "AES")
    }

    fun encrypt(plaintext: ByteArray, passphrase: CharArray, iterations: Int = DEFAULT_ITERATIONS): BackupEnvelope {
        val salt = ByteArray(16).apply { SecureRandom().nextBytes(this) }
        val bk = deriveKey(passphrase, salt, iterations)
        return encrypt(plaintext, bk, salt, iterations)
    }

    fun encrypt(plaintext: ByteArray, bk: SecretKey, salt: ByteArray? = null, iterations: Int = DEFAULT_ITERATIONS): BackupEnvelope {
        val actualSalt = salt ?: ByteArray(16).apply { SecureRandom().nextBytes(this) }
        val iv = ByteArray(12).apply { SecureRandom().nextBytes(this) }

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, bk, GCMParameterSpec(TAG_LENGTH, iv))
        val ciphertextBytes = cipher.doFinal(plaintext)

        val encoder = Base64.getEncoder()
        val ciphertextStr = encoder.encodeToString(ciphertextBytes)
        val ivStr = encoder.encodeToString(iv)

        val checkBytes = computeCheck(ciphertextBytes, iv, bk)
        val checkStr = encoder.encodeToString(checkBytes)

        return BackupEnvelope(
            version = 1,
            salt = encoder.encodeToString(actualSalt),
            iterations = iterations,
            iv = ivStr,
            ciphertext = ciphertextStr,
            check = checkStr
        )
    }

    fun decrypt(envelope: BackupEnvelope, passphrase: CharArray): ByteArray {
        val key = deriveKey(passphrase, Base64.getDecoder().decode(envelope.salt), envelope.iterations)
        return decrypt(envelope, key)
    }

    fun decrypt(envelope: BackupEnvelope, bk: SecretKey): ByteArray {
        require(envelope.version == 1) { "Versi backup tidak didukung." }

        val decoder = Base64.getDecoder()
        val salt = decoder.decode(envelope.salt)
        val iv = decoder.decode(envelope.iv)
        val ciphertext = decoder.decode(envelope.ciphertext)
        val expectedCheck = decoder.decode(envelope.check)

        require(verifyHmac(ciphertext, iv, expectedCheck, bk)) {
            "Passphrase salah atau file telah dimodifikasi"
        }

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, bk, GCMParameterSpec(TAG_LENGTH, iv))
        return cipher.doFinal(ciphertext)
    }

    fun computeCheck(ciphertext: ByteArray, iv: ByteArray, bk: SecretKey): ByteArray =
        hmac(ciphertext, iv, bk)

    fun verifyHmac(ciphertext: ByteArray, iv: ByteArray, check: ByteArray, bk: SecretKey): Boolean =
        MessageDigest.isEqual(hmac(ciphertext, iv, bk), check)

    private fun hmac(ciphertext: ByteArray, iv: ByteArray, key: SecretKey): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(key)
        mac.update(ciphertext)
        mac.update(iv)
        return mac.doFinal()
    }
}
