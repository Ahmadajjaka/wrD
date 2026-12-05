package com.drmaysam.clinic.appointments

import com.drmaysam.clinic.core.Appointment
import com.drmaysam.clinic.core.AppointmentStatus
import com.drmaysam.clinic.core.ClinicException
import com.drmaysam.clinic.core.ClinicFormatter
import com.drmaysam.clinic.core.ClinicNotification
import com.drmaysam.clinic.core.Permission
import com.drmaysam.clinic.core.UserAccount
import com.drmaysam.clinic.database.AuditRepository
import com.drmaysam.clinic.database.ClinicDatabase
import com.drmaysam.clinic.security.AccessControl
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class AppointmentRepository(
    private val db: ClinicDatabase,
    private val audit: AuditRepository
) {
    fun createAppointment(
        actor: UserAccount?,
        patientId: String,
        serviceId: String?,
        appointmentDate: String,
        startTime: String,
        durationMinutes: Int,
        status: AppointmentStatus = AppointmentStatus.BOOKED,
        notes: String = "",
        allowOverlapOverride: Boolean = false
    ): Appointment {
        AccessControl.requirePermission(actor, Permission.MANAGE_APPOINTMENTS)
        if (durationMinutes <= 0) {
            throw ClinicException.ValidationError("Duration must be positive", "يجب أن تكون مدة الموعد أكبر من صفر")
        }
        val endTime = ClinicFormatter.computeEndTime(startTime, durationMinutes)
        if (!allowOverlapOverride) {
            checkConflict(appointmentDate, startTime, endTime, excludeId = "")
        }
        val id = ClinicFormatter.newUuid()
        val now = ClinicFormatter.nowMillis()
        db.transaction {
            db.clinicDatabaseQueries.insertAppointment(
                id = id,
                patient_id = patientId,
                service_id = serviceId,
                appointment_date = appointmentDate,
                start_time = startTime,
                end_time = endTime,
                duration_minutes = durationMinutes.toLong(),
                status = status.name,
                notes = notes.trim(),
                created_at = now,
                updated_at = now
            )
            scheduleLocalReminder(id, patientId, appointmentDate, startTime)
            audit.log(actor, "CREATE_APPOINTMENT", "Appointments", id, "Booked $appointmentDate $startTime-$endTime")
        }
        return getAppointmentById(id)!!
    }

    fun updateAppointment(
        actor: UserAccount?,
        appointmentId: String,
        patientId: String,
        serviceId: String?,
        appointmentDate: String,
        startTime: String,
        durationMinutes: Int,
        status: AppointmentStatus,
        notes: String,
        allowOverlapOverride: Boolean = false
    ): Appointment {
        AccessControl.requirePermission(actor, Permission.MANAGE_APPOINTMENTS)
        val endTime = ClinicFormatter.computeEndTime(startTime, durationMinutes)
        if (!allowOverlapOverride && status != AppointmentStatus.CANCELLED) {
            checkConflict(appointmentDate, startTime, endTime, excludeId = appointmentId)
        }
        val now = ClinicFormatter.nowMillis()
        db.transaction {
            db.clinicDatabaseQueries.updateAppointment(
                patient_id = patientId,
                service_id = serviceId,
                appointment_date = appointmentDate,
                start_time = startTime,
                end_time = endTime,
                duration_minutes = durationMinutes.toLong(),
                status = status.name,
                notes = notes.trim(),
                updated_at = now,
                id = appointmentId
            )
            audit.log(actor, "UPDATE_APPOINTMENT", "Appointments", appointmentId, "Updated $appointmentDate $startTime ($status)")
        }
        return getAppointmentById(appointmentId)!!
    }

    fun updateStatus(actor: UserAccount?, appointmentId: String, newStatus: AppointmentStatus) {
        val perm = if (newStatus == AppointmentStatus.ARRIVED || newStatus == AppointmentStatus.NO_SHOW) {
            Permission.RECORD_ATTENDANCE
        } else {
            Permission.MANAGE_APPOINTMENTS
        }
        AccessControl.requirePermission(actor, perm)
        db.transaction {
            db.clinicDatabaseQueries.updateAppointmentStatus(newStatus.name, ClinicFormatter.nowMillis(), appointmentId)
            audit.log(actor, "APPOINTMENT_STATUS", "Appointments", appointmentId, "Changed status to ${newStatus.name}")
        }
    }

    fun hasConflict(appointmentDate: String, startTime: String, endTime: String, excludeId: String = ""): List<Appointment> {
        val existing = db.clinicDatabaseQueries.getActiveAppointmentsOnDate(appointmentDate, excludeId).executeAsList()
        return existing.filter { row ->
            ClinicFormatter.timesOverlap(startTime, endTime, row.start_time, row.end_time)
        }.mapNotNull { getAppointmentById(it.id) }
    }

    private fun checkConflict(appointmentDate: String, startTime: String, endTime: String, excludeId: String) {
        val conflicts = hasConflict(appointmentDate, startTime, endTime, excludeId)
        if (conflicts.isNotEmpty()) {
            val first = conflicts.first()
            throw ClinicException.ConflictError(
                "Appointment time conflicts with ${first.patientName} (${first.startTime}-${first.endTime})",
                "تعارض في الموعد مع المريض ${first.patientName} (${first.startTime} - ${first.endTime})"
            )
        }
    }

    fun getAppointmentsForDay(date: String): List<Appointment> {
        return db.clinicDatabaseQueries.getAppointmentsForDay(date).executeAsList().map { row ->
            Appointment(
                id = row.id,
                patientId = row.patient_id,
                patientName = row.patient_name,
                patientFileNumber = row.patient_file_number,
                serviceId = row.service_id,
                serviceName = row.service_name_ar,
                appointmentDate = row.appointment_date,
                startTime = row.start_time,
                endTime = row.end_time,
                durationMinutes = row.duration_minutes.toInt(),
                status = AppointmentStatus.fromString(row.status),
                notes = row.notes,
                createdAt = row.created_at,
                updatedAt = row.updated_at
            )
        }
    }

    fun getAppointmentsInRange(startDate: String, endDate: String): List<Appointment> {
        return db.clinicDatabaseQueries.getAppointmentsByDateRange(startDate, endDate).executeAsList().map { row ->
            Appointment(
                id = row.id,
                patientId = row.patient_id,
                patientName = row.patient_name,
                patientFileNumber = row.patient_file_number,
                serviceId = row.service_id,
                serviceName = row.service_name_ar,
                appointmentDate = row.appointment_date,
                startTime = row.start_time,
                endTime = row.end_time,
                durationMinutes = row.duration_minutes.toInt(),
                status = AppointmentStatus.fromString(row.status),
                notes = row.notes,
                createdAt = row.created_at,
                updatedAt = row.updated_at
            )
        }
    }

    fun getAppointmentsForPatient(patientId: String): List<Appointment> {
        return db.clinicDatabaseQueries.getAppointmentsForPatient(patientId).executeAsList().map { row ->
            Appointment(
                id = row.id,
                patientId = row.patient_id,
                patientName = row.patient_name,
                patientFileNumber = row.patient_file_number,
                serviceId = row.service_id,
                serviceName = row.service_name_ar,
                appointmentDate = row.appointment_date,
                startTime = row.start_time,
                endTime = row.end_time,
                durationMinutes = row.duration_minutes.toInt(),
                status = AppointmentStatus.fromString(row.status),
                notes = row.notes,
                createdAt = row.created_at,
                updatedAt = row.updated_at
            )
        }
    }

    fun getAppointmentById(id: String): Appointment? {
        val row = db.clinicDatabaseQueries.getAppointmentById(id).executeAsOneOrNull() ?: return null
        val patient = db.clinicDatabaseQueries.getPatientById(row.patient_id).executeAsOneOrNull()
        val service = row.service_id?.let { db.clinicDatabaseQueries.getServiceById(it).executeAsOneOrNull() }
        return Appointment(
            id = row.id,
            patientId = row.patient_id,
            patientName = patient?.full_name.orEmpty(),
            patientFileNumber = patient?.file_number.orEmpty(),
            serviceId = row.service_id,
            serviceName = service?.name_ar.orEmpty(),
            appointmentDate = row.appointment_date,
            startTime = row.start_time,
            endTime = row.end_time,
            durationMinutes = row.duration_minutes.toInt(),
            status = AppointmentStatus.fromString(row.status),
            notes = row.notes,
            createdAt = row.created_at,
            updatedAt = row.updated_at
        )
    }

    fun getDueLocalNotifications(nowMillis: Long = ClinicFormatter.nowMillis()): List<ClinicNotification> {
        return db.clinicDatabaseQueries.getUnreadNotifications().executeAsList()
            .filter { it.trigger_at <= nowMillis }
            .map { row ->
                ClinicNotification(
                    id = row.id,
                    titleAr = row.title_ar,
                    titleEn = row.title_en,
                    messageAr = row.message_ar,
                    messageEn = row.message_en,
                    triggerAt = row.trigger_at,
                    isRead = row.is_read == 1L,
                    relatedAppointmentId = row.related_appointment_id
                )
            }
    }

    fun markNotificationRead(id: String) {
        db.clinicDatabaseQueries.markNotificationRead(id)
    }

    private fun scheduleLocalReminder(appointmentId: String, patientId: String, dateStr: String, timeStr: String) {
        val patient = db.clinicDatabaseQueries.getPatientById(patientId).executeAsOneOrNull() ?: return
        val dt = LocalDateTime.of(
            LocalDate.parse(dateStr, ClinicFormatter.dateFormatter),
            LocalTime.parse(timeStr, ClinicFormatter.timeFormatter)
        ).minusMinutes(30)
        val triggerMillis = dt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        db.clinicDatabaseQueries.insertNotification(
            id = ClinicFormatter.newUuid(),
            title_ar = "تذكير موعد قادم",
            title_en = "Upcoming Appointment",
            message_ar = "موعد المريض ${patient.full_name} الساعة $timeStr ($dateStr)",
            message_en = "Appointment for ${patient.full_name} at $timeStr ($dateStr)",
            trigger_at = triggerMillis,
            is_read = 0L,
            related_appointment_id = appointmentId
        )
    }
}
