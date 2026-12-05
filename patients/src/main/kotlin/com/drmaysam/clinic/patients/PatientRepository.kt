package com.drmaysam.clinic.patients

import com.drmaysam.clinic.core.ClinicException
import com.drmaysam.clinic.core.ClinicFormatter
import com.drmaysam.clinic.core.Gender
import com.drmaysam.clinic.core.MedicalHistory
import com.drmaysam.clinic.core.Patient
import com.drmaysam.clinic.core.PatientAttachment
import com.drmaysam.clinic.core.Permission
import com.drmaysam.clinic.core.UserAccount
import com.drmaysam.clinic.database.AuditRepository
import com.drmaysam.clinic.database.ClinicDatabase
import com.drmaysam.clinic.database.Patients
import com.drmaysam.clinic.security.AccessControl
import com.drmaysam.clinic.security.AesCryptoManager
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class PatientRepository(
    private val db: ClinicDatabase,
    private val crypto: AesCryptoManager,
    private val audit: AuditRepository,
    private val attachmentsRootDir: File
) {
    fun generateNextFileNumber(): String {
        val last = db.clinicDatabaseQueries.getMaxFileNumberSeq().executeAsOneOrNull()
        val lastNum = last?.removePrefix("DM-")?.toIntOrNull() ?: 0
        val existingCount = db.clinicDatabaseQueries.getAllPatients(0L).executeAsList().size +
            db.clinicDatabaseQueries.getAllPatients(1L).executeAsList().size
        val next = maxOf(lastNum, existingCount) + 1
        return "DM-%04d".format(next)
    }

    fun addPatient(
        actor: UserAccount?,
        fullName: String,
        phone: String,
        birthDate: String,
        gender: Gender,
        address: String,
        notes: String,
        medicalHistory: MedicalHistory? = null
    ): Patient {
        AccessControl.requirePermission(actor, Permission.MANAGE_PATIENTS)
        if (fullName.isBlank()) {
            throw ClinicException.ValidationError("Patient name is required", "اسم المريض مطلوب")
        }
        if (phone.isBlank()) {
            throw ClinicException.ValidationError("Phone number is required", "رقم الهاتف مطلوب")
        }
        val now = ClinicFormatter.nowMillis()
        val id = ClinicFormatter.newUuid()
        val fileNumber = generateNextFileNumber()
        val age = ClinicFormatter.calculateAge(birthDate)

        db.transaction {
            db.clinicDatabaseQueries.insertPatient(
                id = id,
                file_number = fileNumber,
                full_name = fullName.trim(),
                phone = phone.trim(),
                birth_date = birthDate.trim(),
                age = age.toLong(),
                gender = gender.name,
                address = address.trim(),
                notes = crypto.encryptText(notes.trim()),
                is_archived = 0L,
                created_at = now,
                updated_at = now
            )
            if (medicalHistory != null) {
                db.clinicDatabaseQueries.upsertMedicalHistory(
                    id = ClinicFormatter.newUuid(),
                    patient_id = id,
                    general_history = crypto.encryptText(medicalHistory.generalHistory),
                    chronic_diseases = crypto.encryptText(medicalHistory.chronicDiseases),
                    allergies = crypto.encryptText(medicalHistory.allergies),
                    medications = crypto.encryptText(medicalHistory.medications),
                    updated_at = now
                )
            }
            audit.log(actor, "CREATE_PATIENT", "Patients", id, "Created patient $fileNumber - ${fullName.trim()}")
        }
        return getPatientById(id)!!
    }

    fun updatePatient(
        actor: UserAccount?,
        patientId: String,
        fullName: String,
        phone: String,
        birthDate: String,
        gender: Gender,
        address: String,
        notes: String
    ): Patient {
        AccessControl.requirePermission(actor, Permission.MANAGE_PATIENTS)
        if (fullName.isBlank() || phone.isBlank()) {
            throw ClinicException.ValidationError("Name and phone required", "الاسم ورقم الهاتف مطلوبان")
        }
        val now = ClinicFormatter.nowMillis()
        val age = ClinicFormatter.calculateAge(birthDate)
        db.transaction {
            db.clinicDatabaseQueries.updatePatient(
                full_name = fullName.trim(),
                phone = phone.trim(),
                birth_date = birthDate.trim(),
                age = age.toLong(),
                gender = gender.name,
                address = address.trim(),
                notes = crypto.encryptText(notes.trim()),
                updated_at = now,
                id = patientId
            )
            audit.log(actor, "UPDATE_PATIENT", "Patients", patientId, "Updated patient ${fullName.trim()}")
        }
        return getPatientById(patientId)
            ?: throw ClinicException.NotFoundError("Patient not found", "المريض غير موجود")
    }

    fun saveMedicalHistory(
        actor: UserAccount?,
        patientId: String,
        generalHistory: String,
        chronicDiseases: String,
        allergies: String,
        medications: String
    ): MedicalHistory {
        AccessControl.requirePermission(actor, Permission.MANAGE_PATIENTS)
        val now = ClinicFormatter.nowMillis()
        val existing = db.clinicDatabaseQueries.getMedicalHistoryByPatient(patientId).executeAsOneOrNull()
        val id = existing?.id ?: ClinicFormatter.newUuid()
        db.transaction {
            db.clinicDatabaseQueries.upsertMedicalHistory(
                id = id,
                patient_id = patientId,
                general_history = crypto.encryptText(generalHistory),
                chronic_diseases = crypto.encryptText(chronicDiseases),
                allergies = crypto.encryptText(allergies),
                medications = crypto.encryptText(medications),
                updated_at = now
            )
            audit.log(actor, "UPDATE_MEDICAL_HISTORY", "MedicalHistory", patientId, "Updated medical history")
        }
        return getMedicalHistory(patientId)!!
    }

    fun archivePatient(actor: UserAccount?, patientId: String) {
        AccessControl.requirePermission(actor, Permission.MANAGE_PATIENTS)
        db.transaction {
            db.clinicDatabaseQueries.setPatientArchived(1L, ClinicFormatter.nowMillis(), patientId)
            audit.log(actor, "ARCHIVE_PATIENT", "Patients", patientId, "Archived patient file")
        }
    }

    fun restorePatient(actor: UserAccount?, patientId: String) {
        AccessControl.requirePermission(actor, Permission.MANAGE_PATIENTS)
        db.transaction {
            db.clinicDatabaseQueries.setPatientArchived(0L, ClinicFormatter.nowMillis(), patientId)
            audit.log(actor, "RESTORE_PATIENT", "Patients", patientId, "Restored archived patient file")
        }
    }

    fun getPatientById(id: String): Patient? =
        db.clinicDatabaseQueries.getPatientById(id).executeAsOneOrNull()?.toModel()

    fun getAllPatients(includeArchived: Boolean = false): List<Patient> =
        db.clinicDatabaseQueries.getAllPatients(if (includeArchived) 1L else 0L)
            .executeAsList()
            .map { it.toModel() }

    fun searchPatients(query: String, archived: Boolean = false): List<Patient> {
        val clean = query.trim()
        if (clean.isEmpty()) return getAllPatients(archived)
        return db.clinicDatabaseQueries.searchPatients(if (archived) 1L else 0L, clean)
            .executeAsList()
            .map { it.toModel() }
    }

    fun getMedicalHistory(patientId: String): MedicalHistory? {
        return db.clinicDatabaseQueries.getMedicalHistoryByPatient(patientId).executeAsOneOrNull()?.let { row ->
            MedicalHistory(
                id = row.id,
                patientId = row.patient_id,
                generalHistory = crypto.decryptText(row.general_history),
                chronicDiseases = crypto.decryptText(row.chronic_diseases),
                allergies = crypto.decryptText(row.allergies),
                medications = crypto.decryptText(row.medications),
                updatedAt = row.updated_at
            )
        }
    }

    fun addAttachment(
        actor: UserAccount?,
        patientId: String,
        sourceFile: File,
        title: String,
        visitId: String? = null,
        fdiToothNumber: Int? = null
    ): PatientAttachment {
        AccessControl.requirePermission(actor, Permission.MANAGE_PATIENTS)
        if (!sourceFile.exists() || !sourceFile.isFile) {
            throw ClinicException.ValidationError("Attachment file not found", "ملف الصورة أو الأشعة غير موجود")
        }
        val ext = sourceFile.extension.lowercase().ifBlank { "bin" }
        val patientDir = File(attachmentsRootDir, patientId).canonicalFile
        val rootCanonical = attachmentsRootDir.canonicalFile
        if (!patientDir.path.startsWith(rootCanonical.path + File.separator) && patientDir != rootCanonical) {
            throw ClinicException.SecurityError("Invalid attachment directory", "مسار المرفق غير مصرح به")
        }
        patientDir.mkdirs()
        val id = ClinicFormatter.newUuid()
        val destFile = File(patientDir, "$id.$ext").canonicalFile
        Files.copy(sourceFile.toPath(), destFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
        val mime = when (ext) {
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "pdf" -> "application/pdf"
            else -> "application/octet-stream"
        }
        val now = ClinicFormatter.nowMillis()
        db.transaction {
            db.clinicDatabaseQueries.insertAttachment(
                id = id,
                patient_id = patientId,
                visit_id = visitId,
                fdi_tooth_number = fdiToothNumber?.toLong(),
                title = title.ifBlank { sourceFile.name },
                file_path = destFile.absolutePath,
                mime_type = mime,
                created_at = now
            )
            audit.log(actor, "ADD_ATTACHMENT", "Attachments", id, "Attached $title for patient $patientId")
        }
        return PatientAttachment(id, patientId, visitId, fdiToothNumber, title.ifBlank { sourceFile.name }, destFile.absolutePath, mime, now)
    }

    fun getAttachmentsForPatient(patientId: String): List<PatientAttachment> {
        return db.clinicDatabaseQueries.getAttachmentsForPatient(patientId).executeAsList().map { row ->
            PatientAttachment(
                id = row.id,
                patientId = row.patient_id,
                visitId = row.visit_id,
                fdiToothNumber = row.fdi_tooth_number?.toInt(),
                title = row.title,
                filePath = row.file_path,
                mimeType = row.mime_type,
                createdAt = row.created_at
            )
        }
    }

    private fun Patients.toModel(): Patient = Patient(
        id = id,
        fileNumber = file_number,
        fullName = full_name,
        phone = phone,
        birthDate = birth_date,
        age = age.toInt(),
        gender = Gender.fromString(gender),
        address = address,
        notes = crypto.decryptText(notes),
        isArchived = is_archived == 1L,
        createdAt = created_at,
        updatedAt = updated_at
    )
}
