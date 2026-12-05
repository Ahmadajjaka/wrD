package com.drmaysam.clinic.dentalchart

import com.drmaysam.clinic.core.ClinicException
import com.drmaysam.clinic.core.ClinicFormatter
import com.drmaysam.clinic.core.DentalChartEntry
import com.drmaysam.clinic.core.Permission
import com.drmaysam.clinic.core.ToothCondition
import com.drmaysam.clinic.core.TreatmentRecord
import com.drmaysam.clinic.core.UserAccount
import com.drmaysam.clinic.database.AuditRepository
import com.drmaysam.clinic.database.ClinicDatabase
import com.drmaysam.clinic.security.AccessControl

class DentalChartRepository(
    private val db: ClinicDatabase,
    private val audit: AuditRepository
) {
    fun getChartForPatient(patientId: String): Map<Int, DentalChartEntry> {
        return db.clinicDatabaseQueries.getDentalChartForPatient(patientId).executeAsList()
            .associate { row ->
                row.fdi_tooth_number.toInt() to DentalChartEntry(
                    id = row.id,
                    patientId = row.patient_id,
                    fdiToothNumber = row.fdi_tooth_number.toInt(),
                    isDeciduous = row.is_deciduous == 1L,
                    condition = ToothCondition.fromString(row.condition),
                    notes = row.notes,
                    updatedAt = row.updated_at
                )
            }
    }

    fun recordTreatmentOnTeeth(
        actor: UserAccount?,
        patientId: String,
        fdiTeeth: List<Int>,
        condition: ToothCondition,
        procedureName: String,
        costSypPerTooth: Double,
        exchangeRateSypPerUsd: Double,
        notes: String,
        visitId: String? = null
    ): List<TreatmentRecord> {
        AccessControl.requirePermission(actor, Permission.EDIT_DENTAL_CHART)
        if (fdiTeeth.isEmpty()) {
            throw ClinicException.ValidationError("Select at least one tooth", "يرجى اختيار سن واحد على الأقل")
        }
        val invalid = fdiTeeth.filterNot { FdiToothCatalog.isValidFdi(it) }
        if (invalid.isNotEmpty()) {
            throw ClinicException.ValidationError("Invalid FDI numbers: $invalid", "أرقام FDI غير صالحة: $invalid")
        }
        val now = ClinicFormatter.nowMillis()
        val costUsdPerTooth = ClinicFormatter.convertSypToUsd(costSypPerTooth, exchangeRateSypPerUsd)
        val createdIds = mutableListOf<String>()

        db.transaction {
            fdiTeeth.distinct().forEach { tooth ->
                val isDeciduous = if (FdiToothCatalog.isDeciduous(tooth)) 1L else 0L
                db.clinicDatabaseQueries.upsertDentalChart(
                    id = ClinicFormatter.newUuid(),
                    patient_id = patientId,
                    fdi_tooth_number = tooth.toLong(),
                    is_deciduous = isDeciduous,
                    condition = condition.name,
                    notes = notes.trim(),
                    updated_at = now
                )
                val trId = ClinicFormatter.newUuid()
                createdIds += trId
                db.clinicDatabaseQueries.insertTreatment(
                    id = trId,
                    patient_id = patientId,
                    visit_id = visitId,
                    fdi_tooth_number = tooth.toLong(),
                    condition = condition.name,
                    procedure_name = procedureName.ifBlank { condition.titleAr },
                    cost_syp = costSypPerTooth,
                    cost_usd = costUsdPerTooth,
                    notes = notes.trim(),
                    treated_at = now
                )
            }
            audit.log(
                actor,
                "DENTAL_TREATMENT",
                "DentalChart",
                patientId,
                "Updated FDI teeth ${fdiTeeth.joinToString(",")} -> ${condition.name}"
            )
        }
        return getTreatmentsForPatient(patientId).filter { it.id in createdIds }
    }

    fun getTreatmentsForPatient(patientId: String): List<TreatmentRecord> {
        return db.clinicDatabaseQueries.getTreatmentsForPatient(patientId).executeAsList().map { row ->
            TreatmentRecord(
                id = row.id,
                patientId = row.patient_id,
                visitId = row.visit_id,
                fdiToothNumber = row.fdi_tooth_number.toInt(),
                condition = ToothCondition.fromString(row.condition),
                procedureName = row.procedure_name,
                costSyp = row.cost_syp,
                costUsd = row.cost_usd,
                notes = row.notes,
                treatedAt = row.treated_at
            )
        }
    }

    fun getTreatmentsForTooth(patientId: String, fdiToothNumber: Int): List<TreatmentRecord> {
        return db.clinicDatabaseQueries.getTreatmentsForTooth(patientId, fdiToothNumber.toLong())
            .executeAsList()
            .map { row ->
                TreatmentRecord(
                    id = row.id,
                    patientId = row.patient_id,
                    visitId = row.visit_id,
                    fdiToothNumber = row.fdi_tooth_number.toInt(),
                    condition = ToothCondition.fromString(row.condition),
                    procedureName = row.procedure_name,
                    costSyp = row.cost_syp,
                    costUsd = row.cost_usd,
                    notes = row.notes,
                    treatedAt = row.treated_at
                )
            }
    }
}
