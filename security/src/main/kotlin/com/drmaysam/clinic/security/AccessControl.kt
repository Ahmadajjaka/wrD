package com.drmaysam.clinic.security

import com.drmaysam.clinic.core.ClinicException
import com.drmaysam.clinic.core.Permission
import com.drmaysam.clinic.core.UserAccount
import com.drmaysam.clinic.core.UserRole

object AccessControl {
    private val secretaryBasePermissions = setOf(
        Permission.MANAGE_PATIENTS,
        Permission.MANAGE_APPOINTMENTS,
        Permission.RECORD_ATTENDANCE
    )

    fun hasPermission(user: UserAccount?, permission: Permission): Boolean {
        if (user == null || !user.isActive) return false
        return when (user.role) {
            UserRole.ADMIN -> true
            UserRole.SECRETARY -> {
                if (permission in secretaryBasePermissions) true
                else if (permission == Permission.VIEW_SENSITIVE_REPORTS || permission == Permission.MANAGE_BILLING) {
                    user.canSecretaryViewFinancials
                } else {
                    false
                }
            }
        }
    }

    fun requirePermission(user: UserAccount?, permission: Permission) {
        if (!hasPermission(user, permission)) {
            throw ClinicException.UnauthorizedError(
                "Permission denied: $permission",
                "لا تملك صلاحية تنفيذ هذه العملية (${permission.name})"
            )
        }
    }
}
