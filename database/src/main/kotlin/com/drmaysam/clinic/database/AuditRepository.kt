package com.drmaysam.clinic.database

import com.drmaysam.clinic.core.AuditLogEntry
import com.drmaysam.clinic.core.ClinicFormatter
import com.drmaysam.clinic.core.UserAccount

class AuditRepository(private val db: ClinicDatabase) {
    fun log(
        actor: UserAccount?,
        action: String,
        entityType: String,
        entityId: String,
        details: String
    ) {
        db.clinicDatabaseQueries.insertAuditLog(
            id = ClinicFormatter.newUuid(),
            user_id = actor?.id ?: "system",
            username = actor?.username ?: "system",
            action = action,
            entity_type = entityType,
            entity_id = entityId,
            details = details,
            created_at = ClinicFormatter.nowMillis()
        )
    }

    fun getRecent(limit: Int = 200): List<AuditLogEntry> {
        return db.clinicDatabaseQueries.getRecentAuditLogs(limit.toLong()).executeAsList().map { row ->
            AuditLogEntry(
                id = row.id,
                userId = row.user_id,
                username = row.username,
                action = row.action,
                entityType = row.entity_type,
                entityId = row.entity_id,
                details = row.details,
                createdAt = row.created_at
            )
        }
    }
}
