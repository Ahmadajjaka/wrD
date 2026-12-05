package com.drmaysam.clinic.billing

import com.drmaysam.clinic.core.ClinicException
import com.drmaysam.clinic.core.ClinicFormatter
import com.drmaysam.clinic.core.DentalService
import com.drmaysam.clinic.core.Permission
import com.drmaysam.clinic.core.UserAccount
import com.drmaysam.clinic.database.AuditRepository
import com.drmaysam.clinic.database.ClinicDatabase
import com.drmaysam.clinic.database.Services
import com.drmaysam.clinic.security.AccessControl

class ServiceRepository(
    private val db: ClinicDatabase,
    private val audit: AuditRepository
) {
    fun getAllServices(activeOnly: Boolean = false): List<DentalService> {
        val rows = if (activeOnly) {
            db.clinicDatabaseQueries.getActiveServices().executeAsList()
        } else {
            db.clinicDatabaseQueries.getAllServices().executeAsList()
        }
        return rows.map { it.toModel() }
    }

    fun addService(
        actor: UserAccount?,
        code: String,
        nameAr: String,
        nameEn: String,
        priceSyp: Double,
        exchangeRate: Double,
        durationMinutes: Int,
        isExamOrConsultation: Boolean = false
    ): DentalService {
        AccessControl.requirePermission(actor, Permission.MANAGE_SERVICES)
        if (nameAr.isBlank() || priceSyp < 0.0 || durationMinutes <= 0) {
            throw ClinicException.ValidationError("Invalid service details", "بيانات الخدمة غير مكتملة أو غير صالحة")
        }
        val id = ClinicFormatter.newUuid()
        val now = ClinicFormatter.nowMillis()
        val finalCode = code.trim().ifBlank { "SRV-${id.take(6).uppercase()}" }
        val priceUsd = ClinicFormatter.convertSypToUsd(priceSyp, exchangeRate)
        db.transaction {
            db.clinicDatabaseQueries.insertService(
                id = id,
                code = finalCode,
                name_ar = nameAr.trim(),
                name_en = nameEn.trim().ifBlank { nameAr.trim() },
                default_price_syp = priceSyp,
                default_price_usd = priceUsd,
                duration_minutes = durationMinutes.toLong(),
                is_exam_or_consultation = if (isExamOrConsultation) 1L else 0L,
                is_active = 1L,
                updated_at = now
            )
            audit.log(actor, "CREATE_SERVICE", "Services", id, "Added service ${nameAr.trim()} ($priceSyp SYP)")
        }
        return db.clinicDatabaseQueries.getServiceById(id).executeAsOne().toModel()
    }

    fun updateService(
        actor: UserAccount?,
        serviceId: String,
        nameAr: String,
        nameEn: String,
        priceSyp: Double,
        exchangeRate: Double,
        durationMinutes: Int,
        isExamOrConsultation: Boolean,
        isActive: Boolean
    ): DentalService {
        AccessControl.requirePermission(actor, Permission.MANAGE_SERVICES)
        if (nameAr.isBlank() || priceSyp < 0.0 || durationMinutes <= 0) {
            throw ClinicException.ValidationError("Invalid service details", "بيانات الخدمة غير صالحة")
        }
        val now = ClinicFormatter.nowMillis()
        val priceUsd = ClinicFormatter.convertSypToUsd(priceSyp, exchangeRate)
        db.transaction {
            db.clinicDatabaseQueries.updateService(
                name_ar = nameAr.trim(),
                name_en = nameEn.trim().ifBlank { nameAr.trim() },
                default_price_syp = priceSyp,
                default_price_usd = priceUsd,
                duration_minutes = durationMinutes.toLong(),
                is_exam_or_consultation = if (isExamOrConsultation) 1L else 0L,
                is_active = if (isActive) 1L else 0L,
                updated_at = now,
                id = serviceId
            )
            audit.log(actor, "UPDATE_SERVICE", "Services", serviceId, "Updated service ${nameAr.trim()} -> $priceSyp SYP")
        }
        return db.clinicDatabaseQueries.getServiceById(serviceId).executeAsOne().toModel()
    }

    fun deleteService(actor: UserAccount?, serviceId: String) {
        AccessControl.requirePermission(actor, Permission.MANAGE_SERVICES)
        db.transaction {
            db.clinicDatabaseQueries.deleteService(serviceId)
            audit.log(actor, "DELETE_SERVICE", "Services", serviceId, "Deleted service $serviceId")
        }
    }

    private fun Services.toModel(): DentalService = DentalService(
        id = id,
        code = code,
        nameAr = name_ar,
        nameEn = name_en,
        defaultPriceSyp = default_price_syp,
        defaultPriceUsd = default_price_usd,
        durationMinutes = duration_minutes.toInt(),
        isExamOrConsultation = is_exam_or_consultation == 1L,
        isActive = is_active == 1L,
        updatedAt = updated_at
    )
}
