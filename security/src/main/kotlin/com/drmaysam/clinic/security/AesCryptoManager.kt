package com.drmaysam.clinic.security

import com.drmaysam.clinic.core.ClinicException
import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class AesCryptoManager(
    private val keyStorageFile: File
) {
    companion object {
        private const val AES_GCM = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val IV_BYTES = 12
        private const val ENC_PREFIX = "ENCv1:"
        private val random = SecureRandom()

        fun sha256Hex(file: File): String {
            val md = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(8192)
                var read = input.read(buffer)
                while (read != -1) {
                    md.update(buffer, 0, read)
                    read = input.read(buffer)
                }
            }
            return md.digest().joinToString("") { "%02x".format(it) }
        }

        fun deriveKeyFromPassword(password: String, salt: ByteArray): SecretKey {
            val spec = PBEKeySpec(password.toCharArray(), salt, 100_000, 256)
            val bytes = try {
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            } finally {
                spec.clearPassword()
            }
            return SecretKeySpec(bytes, "AES")
        }
    }

    private val masterKey: SecretKey by lazy { loadOrCreateMasterKey() }

    private fun loadOrCreateMasterKey(): SecretKey {
        keyStorageFile.parentFile?.mkdirs()
        val machineSecret = buildMachineBindingKey()
        if (keyStorageFile.exists()) {
            val wrapped = keyStorageFile.readText(StandardCharsets.UTF_8).trim()
            val rawKeyBytes = unwrapWithKey(wrapped, machineSecret)
            return SecretKeySpec(rawKeyBytes, "AES")
        }
        val keyGen = KeyGenerator.getInstance("AES")
        keyGen.init(256, random)
        val generated = keyGen.generateKey()
        val wrapped = wrapWithKey(generated.encoded, machineSecret)
        keyStorageFile.writeText(wrapped, StandardCharsets.UTF_8)
        restrictFilePermissions(keyStorageFile)
        return generated
    }

    private fun buildMachineBindingKey(): SecretKey {
        val seed = listOf(
            System.getProperty("user.name").orEmpty(),
            System.getProperty("os.name").orEmpty(),
            System.getenv("COMPUTERNAME").orEmpty(),
            "DR_MAYSAM_CLINIC_LOCAL_KEYSTORE_V1"
        ).joinToString("|")
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(seed.toByteArray(StandardCharsets.UTF_8))
        return SecretKeySpec(digest, "AES")
    }

    private fun restrictFilePermissions(file: File) {
        try {
            file.setReadable(false, false)
            file.setReadable(true, true)
            file.setWritable(false, false)
            file.setWritable(true, true)
            val path = file.toPath()
            if (Files.getFileStore(path).supportsFileAttributeView("posix")) {
                Files.setPosixFilePermissions(
                    path,
                    setOf(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE)
                )
            }
        } catch (_: Exception) {
            // Windows ACL handled via user-only AppData isolation
        }
    }

    fun encryptText(plainText: String): String {
        if (plainText.isEmpty()) return ""
        return try {
            val cipherBytes = encryptBytes(plainText.toByteArray(StandardCharsets.UTF_8), masterKey)
            ENC_PREFIX + Base64.getEncoder().encodeToString(cipherBytes)
        } catch (e: Exception) {
            throw ClinicException.SecurityError(
                "Encryption failed: ${e.message}",
                "فشل تشفير البيانات الحساسة",
                e
            )
        }
    }

    fun decryptText(storedText: String): String {
        if (storedText.isEmpty()) return ""
        if (!storedText.startsWith(ENC_PREFIX)) return storedText
        return try {
            val payload = Base64.getDecoder().decode(storedText.removePrefix(ENC_PREFIX))
            String(decryptBytes(payload, masterKey), StandardCharsets.UTF_8)
        } catch (e: Exception) {
            throw ClinicException.SecurityError(
                "Decryption failed: ${e.message}",
                "فشل فك تشفير البيانات الحساسة — تحقق من سلامة مفتاح التشفير",
                e
            )
        }
    }

    fun encryptFileWithPassword(source: File, target: File, password: String) {
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val key = deriveKeyFromPassword(password, salt)
        val plain = source.readBytes()
        val encrypted = encryptBytes(plain, key)
        target.parentFile?.mkdirs()
        target.outputStream().use { out ->
            out.write("DRMBKP1".toByteArray(StandardCharsets.US_ASCII))
            out.write(salt)
            out.write(encrypted)
        }
    }

    fun decryptFileWithPassword(source: File, target: File, password: String) {
        val bytes = source.readBytes()
        val magic = "DRMBKP1".toByteArray(StandardCharsets.US_ASCII)
        if (bytes.size <= magic.size + 16 + IV_BYTES || !bytes.copyOfRange(0, magic.size).contentEquals(magic)) {
            throw ClinicException.BackupError(
                "Invalid backup file format",
                "تنسيق ملف النسخة الاحتياطية غير صالح أو تالف"
            )
        }
        val salt = bytes.copyOfRange(magic.size, magic.size + 16)
        val payload = bytes.copyOfRange(magic.size + 16, bytes.size)
        val key = deriveKeyFromPassword(password, salt)
        val plain = try {
            decryptBytes(payload, key)
        } catch (e: Exception) {
            throw ClinicException.BackupError(
                "Incorrect backup password or corrupted archive",
                "كلمة مرور النسخة الاحتياطية غير صحيحة أو الملف تالف",
                e
            )
        }
        target.parentFile?.mkdirs()
        target.writeBytes(plain)
    }

    private fun wrapWithKey(raw: ByteArray, wrappingKey: SecretKey): String =
        Base64.getEncoder().encodeToString(encryptBytes(raw, wrappingKey))

    private fun unwrapWithKey(wrappedBase64: String, wrappingKey: SecretKey): ByteArray =
        decryptBytes(Base64.getDecoder().decode(wrappedBase64), wrappingKey)

    private fun encryptBytes(plain: ByteArray, key: SecretKey): ByteArray {
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val encrypted = cipher.doFinal(plain)
        return iv + encrypted
    }

    private fun decryptBytes(ivAndCipher: ByteArray, key: SecretKey): ByteArray {
        val iv = ivAndCipher.copyOfRange(0, IV_BYTES)
        val cipherData = ivAndCipher.copyOfRange(IV_BYTES, ivAndCipher.size)
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(cipherData)
    }
}
