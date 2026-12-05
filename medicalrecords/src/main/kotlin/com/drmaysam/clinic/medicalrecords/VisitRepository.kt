package com.drmaysam.clinic.medicalrecords

import com.drmaysam.clinic.core.AppointmentStatus
import com.drmaysam.clinic.core.ClinicException
import com.drmaysam.clinic.core.ClinicFormatter
import com.drmaysam.clinic.core.Permission
import com.drmaysam.clinic.core.UserAccount
import com.drmaysam.clinic.core.Visit
import com.drmaysam.clinic.database.AuditRepository
import com.drmaysam.clinic.database.ClinicDatabase
import com.drmaysam.clinic.database.Visits
import com.drmaysam.clinic.security.AccessControl
import com.drmaysam.clinic.security.AesCryptoManager

class VisitRepository(
    private val db: ClinicDatabase,
    private val crypto: AesCryptoManager,
    private val audit: AuditRepository
) {
    /**
     * Records a brand-new visit row. Never overwrites previous visits.
     */
    fun recordNewVisit(
        actor: UserAccount?,
        patientId: String,
        appointmentId: String?,
        visitDateTime: String,
        reason: String,
        chiefComplaint: String,
        examination: String,
        diagnosis: String,
        treatmentPlan: String,
        medicalProcedure: String,
        treatedTeeth: String,
        doctorNotes: String,
        servicesSummary: String,
        totalCostSyp: Double,
        paidAmountSyp: Double,
        nextReviewDate: String?
    ): Visit {
        AccessControl.requirePermission(actor, Permission.EDIT_MEDICAL_RECORDS)
        if (reason.isBlank() && chiefComplaint.isBlank() && diagnosis.isBlank()) {
            throw ClinicException.ValidationError(
                "Please enter visit reason, complaint, or diagnosis",
                "يرجى إدخال سبب الزيارة أو الشكوى أو التشخيص"
            )
        }
        val remaining = (totalCostSyp - paidAmountSyp).coerceAtLeast(0.0)
        val id = ClinicFormatter.newUuid()
        val now = ClinicFormatter.nowMillis()

        db.transaction {
            db.clinicDatabaseQueries.insertVisit(
                id = id,
                patient_id = patientId,
                appointment_id = appointmentId,
                visit_date_time = visitDateTime.ifBlank { ClinicFormatter.nowDateTimeString() },
                reason = reason.trim(),
                chief_complaint = crypto.encryptText(chiefComplaint.trim()),
                examination = crypto.encryptText(examination.trim()),
                diagnosis = crypto.encryptText(diagnosis.trim()),
                treatment_plan = crypto.encryptText(treatmentPlan.trim()),
                medical_procedure = crypto.encryptText(medicalProcedure.trim()),
                treated_teeth = treatedTeeth.trim(),
                doctor_notes = crypto.encryptText(doctorNotes.trim()),
                services_summary = servicesSummary.trim(),
                total_cost_syp = totalCostSyp,
                paid_amount_syp = paidAmountSyp,
                remaining_amount_syp = remaining,
                next_review_date = nextReviewDate?.takeIf { it.isNotBlank() },
                created_at = now
            )
            if (!appointmentId.isNullOrBlank()) {
                db.clinicDatabaseQueries.updateAppointmentStatus(
                    AppointmentStatus.COMPLETED.name,
                    now,
                    appointmentId
                )
            }
            audit.log(actor, "RECORD_VISIT", "Visits", id, "Recorded clinical visit for patient $patientId")
        }
        return getVisitsForPatient(patientId).first { it.id == id }
    }

    fun getVisitsForPatient(patientId: String): List<Visit> {
        return db.clinicDatabaseQueries.getVisitsForPatient(patientId).executeAsList().map { it.toModel() }
    }

    fun getAllVisits(): List<Visit> {
        return db.clinicDatabaseQueries.getAllVisits().executeAsList().map { it.toModel() }
    }

    private fun Visits.toModel(): Visit = Visit(
        id = id,
        patientId = patient_id,
        appointmentId = appointment_id,
        visitDateTime = visit_date_time,
        reason = reason,
        chiefComplaint = crypto.decryptText(chief_complaint),
        examination = crypto.decryptText(examination),
        diagnosis = crypto.decryptText(diagnosis),
        treatmentPlan = crypto.decryptText(treatment_plan),
        medicalProcedure = crypto.decryptText(medical_procedure),
        treatedTeeth = treated_teeth,
        doctorNotes = crypto.decryptText(doctor_notes),
        servicesSummary = services_summary,
        totalCostSyp = total_cost_syp,
        paidAmountSyp = paid_amount_syp,
        remainingAmountSyp = remaining_amount_syp,
        nextReviewDate = next_review_date,
        createdAt = created_at
    )
}
