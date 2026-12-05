package com.drmaysam.clinic.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.drmaysam.clinic.core.ClinicException
import com.drmaysam.clinic.core.ClinicFormatter
import com.drmaysam.clinic.core.Permission
import com.drmaysam.clinic.core.UserAccount
import com.drmaysam.clinic.database.AuditRepository
import com.drmaysam.clinic.security.AccessControl
import com.drmaysam.clinic.security.AesCryptoManager
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.sql.DriverManager
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Properties
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.swing.filechooser.FileSystemView

data class BackupVerificationResult(
    val isValid: Boolean,
    val createdAt: String,
    val dbChecksum: String,
    val attachmentsCount: Int,
    val summaryMessageAr: String
)

class BackupManager(
    private val dbFile: File,
    private val attachmentsDir: File,
    private val crypto: AesCryptoManager,
    private val audit: AuditRepository
) {
    fun detectUsbAndLocalDrives(): List<File> {
        val fsv = FileSystemView.getFileSystemView()
        return File.listRoots().filter { root ->
            root.exists() && root.canWrite() && try {
                val desc = fsv.getSystemTypeDescription(root).orEmpty().lowercase()
                desc.contains("usb") || desc.contains("removable") || root.absolutePath != "C:\\"
            } catch (_: Exception) {
                true
            }
        }
    }

    fun createBackup(
        actor: UserAccount?,
        destinationDir: File,
        backupPassword: String,
        currentDriver: JdbcSqliteDriver? = null
    ): File {
        AccessControl.requirePermission(actor, Permission.MANAGE_BACKUPS)
        if (backupPassword.length < 4) {
            throw ClinicException.ValidationError(
                "Backup password must be at least 4 characters",
                "يجب أن تتكون كلمة مرور النسخة الاحتياطية من 4 أحرف على الأقل"
            )
        }
        destinationDir.mkdirs()

        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
        val stagingDir = Files.createTempDirectory("drmaysam_bkp_stage_").toFile()
        val rawZip = File(stagingDir, "bundle.zip")
        val finalArchive = File(destinationDir, "DR_MAYSAM_Backup_$stamp.drmbkp")

        try {
            val snapshotDb = File(stagingDir, "dr_maysam_clinic.db")
            if (currentDriver != null) {
                currentDriver.execute(null, "PRAGMA wal_checkpoint(FULL);", 0)
            }
            if (!dbFile.exists()) {
                throw ClinicException.BackupError("Database file missing", "ملف قاعدة البيانات غير موجود")
            }
            // Use SQLite VACUUM INTO for a consistent clean snapshot
            val escapedPath = snapshotDb.absolutePath.replace("'", "''")
            DriverManager.getConnection("jdbc:sqlite:${dbFile.absolutePath}").use { conn ->
                conn.createStatement().use { st ->
                    st.execute("VACUUM INTO '$escapedPath'")
                }
            }

            val dbHash = AesCryptoManager.sha256Hex(snapshotDb)
            val attachmentFiles = if (attachmentsDir.exists()) {
                attachmentsDir.walkTopDown().filter { it.isFile }.toList()
            } else {
                emptyList()
            }

            val manifestProps = Properties().apply {
                setProperty("app", "DR_MAYSAM_CLINIC")
                setProperty("version", "1")
                setProperty("created_at", ClinicFormatter.nowDateTimeString())
                setProperty("db_sha256", dbHash)
                setProperty("attachments_count", attachmentFiles.size.toString())
            }
            val manifestFile = File(stagingDir, "manifest.properties")
            manifestFile.outputStream().use { manifestProps.store(it, "DR. MAYSAM Backup Manifest") }

            ZipOutputStream(FileOutputStream(rawZip)).use { zos ->
                addFileToZip(zos, manifestFile, "manifest.properties")
                addFileToZip(zos, snapshotDb, "dr_maysam_clinic.db")
                attachmentFiles.forEach { file ->
                    val rel = attachmentsDir.toPath().relativize(file.toPath()).toString().replace('\\', '/')
                    addFileToZip(zos, file, "attachments/$rel")
                }
            }

            crypto.encryptFileWithPassword(rawZip, finalArchive, backupPassword)
            audit.log(
                actor,
                "CREATE_BACKUP",
                "Backup",
                finalArchive.name,
                "Created encrypted backup (${attachmentFiles.size} attachments) at ${finalArchive.absolutePath}"
            )
            return finalArchive
        } catch (e: ClinicException) {
            throw e
        } catch (e: Exception) {
            throw ClinicException.BackupError(
                "Backup failed: ${e.message}",
                "فشل إنشاء النسخة الاحتياطية: ${e.message}",
                e
            )
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    fun verifyBackup(backupFile: File, backupPassword: String): BackupVerificationResult {
        if (!backupFile.exists()) {
            throw ClinicException.BackupError("Backup file not found", "ملف النسخة الاحتياطية غير موجود")
        }
        val stagingDir = Files.createTempDirectory("drmaysam_bkp_verify_").toFile()
        try {
            val decryptedZip = File(stagingDir, "bundle.zip")
            crypto.decryptFileWithPassword(backupFile, decryptedZip, backupPassword)
            val extractedDir = File(stagingDir, "extracted").apply { mkdirs() }
            unzipSafely(decryptedZip, extractedDir)

            val manifestFile = File(extractedDir, "manifest.properties")
            val stagedDb = File(extractedDir, "dr_maysam_clinic.db")
            if (!manifestFile.exists() || !stagedDb.exists()) {
                throw ClinicException.BackupError("Corrupted backup archive", "النسخة الاحتياطية تالفة أو ناقصة")
            }
            val props = Properties().apply { manifestFile.inputStream().use { load(it) } }
            val expectedDbHash = props.getProperty("db_sha256").orEmpty()
            val actualDbHash = AesCryptoManager.sha256Hex(stagedDb)
            if (expectedDbHash != actualDbHash) {
                throw ClinicException.BackupError(
                    "Database checksum mismatch",
                    "فشل التحقق من سلامة النسخة: بصمة قاعدة البيانات غير متطابقة"
                )
            }

            // SQLite PRAGMA integrity_check on extracted DB
            val integrity = DriverManager.getConnection("jdbc:sqlite:${stagedDb.absolutePath}").use { conn ->
                conn.createStatement().use { st ->
                    st.executeQuery("PRAGMA integrity_check;").use { rs ->
                        if (rs.next()) rs.getString(1) else "fail"
                    }
                }
            }
            if (!integrity.equals("ok", ignoreCase = true)) {
                throw ClinicException.BackupError(
                    "SQLite integrity check failed: $integrity",
                    "فحص سلامة قاعدة البيانات أظهر تلفاً في النسخة الاحتياطية"
                )
            }

            val attCount = props.getProperty("attachments_count")?.toIntOrNull() ?: 0
            val createdAt = props.getProperty("created_at").orEmpty()
            return BackupVerificationResult(
                isValid = true,
                createdAt = createdAt,
                dbChecksum = actualDbHash,
                attachmentsCount = attCount,
                summaryMessageAr = "تم التحقق من سلامة النسخة بنجاح (تاريخ الإنشاء: $createdAt، المرفقات: $attCount)"
            )
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    fun restoreBackup(
        actor: UserAccount?,
        backupFile: File,
        backupPassword: String,
        closeActiveDriver: () -> Unit = {}
    ): BackupVerificationResult {
        AccessControl.requirePermission(actor, Permission.MANAGE_BACKUPS)
        val verification = verifyBackup(backupFile, backupPassword)
        val stagingDir = Files.createTempDirectory("drmaysam_bkp_restore_").toFile()
        val rollbackCopy = File(dbFile.parentFile, "${dbFile.name}.pre_restore_bak")

        try {
            val decryptedZip = File(stagingDir, "bundle.zip")
            crypto.decryptFileWithPassword(backupFile, decryptedZip, backupPassword)
            val extractedDir = File(stagingDir, "extracted").apply { mkdirs() }
            unzipSafely(decryptedZip, extractedDir)

            val stagedDb = File(extractedDir, "dr_maysam_clinic.db")
            val stagedAttachments = File(extractedDir, "attachments")

            closeActiveDriver()
            if (dbFile.exists()) {
                Files.copy(dbFile.toPath(), rollbackCopy.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            File(dbFile.parentFile, "${dbFile.name}-wal").delete()
            File(dbFile.parentFile, "${dbFile.name}-shm").delete()

            dbFile.parentFile?.mkdirs()
            Files.copy(stagedDb.toPath(), dbFile.toPath(), StandardCopyOption.REPLACE_EXISTING)

            if (stagedAttachments.exists()) {
                attachmentsDir.mkdirs()
                stagedAttachments.walkTopDown().filter { it.isFile }.forEach { src ->
                    val rel = stagedAttachments.toPath().relativize(src.toPath()).toString()
                    val dest = File(attachmentsDir, rel).canonicalFile
                    if (dest.path.startsWith(attachmentsDir.canonicalFile.path + File.separator)) {
                        dest.parentFile?.mkdirs()
                        Files.copy(src.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING)
                    }
                }
            }
            return verification
        } catch (e: Exception) {
            if (rollbackCopy.exists()) {
                Files.copy(rollbackCopy.toPath(), dbFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            if (e is ClinicException) throw e
            throw ClinicException.BackupError(
                "Restore failed: ${e.message}",
                "فشلت استعادة النسخة الاحتياطية وتم التراجع تلقائياً: ${e.message}",
                e
            )
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    private fun addFileToZip(zos: ZipOutputStream, file: File, entryName: String) {
        FileInputStream(file).use { fis ->
            zos.putNextEntry(ZipEntry(entryName))
            fis.copyTo(zos)
            zos.closeEntry()
        }
    }

    private fun unzipSafely(zipFile: File, targetDir: File) {
        val canonicalRoot = targetDir.canonicalFile
        ZipInputStream(FileInputStream(zipFile)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val outFile = File(canonicalRoot, entry.name).canonicalFile
                if (!outFile.path.startsWith(canonicalRoot.path + File.separator)) {
                    throw ClinicException.SecurityError("Unsafe zip entry path", "مسار غير آمن داخل الأرشيف")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }
}
