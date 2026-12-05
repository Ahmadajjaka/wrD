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

    private val assistantDoctorPermissions = setOf(
        Permission.MANAGE_PATIENTS,
        Permission.MANAGE_APPOINTMENTS,
        Permission.RECORD_ATTENDANCE,
        Permission.VIEW_MEDICAL_RECORDS,
        Permission.EDIT_MEDICAL_RECORDS,
        Permission.EDIT_DENTAL_CHART
    )

    private val nursePermissions = setOf(
        Permission.MANAGE_PATIENTS,
        Permission.MANAGE_APPOINTMENTS,
        Permission.RECORD_ATTENDANCE,
        Permission.VIEW_MEDICAL_RECORDS
    )

    private val accountantPermissions = setOf(
        Permission.MANAGE_BILLING,
        Permission.VIEW_SENSITIVE_REPORTS,
        Permission.MANAGE_CASH_REGISTER,
        Permission.MANAGE_EXPENSES
    )

    fun defaultPermissionsForRole(role: UserRole): Set<Permission> = when (role) {
        UserRole.ADMIN -> Permission.entries.toSet()
        UserRole.ASSISTANT_DOCTOR -> assistantDoctorPermissions
        UserRole.SECRETARY -> secretaryBasePermissions
        UserRole.NURSE -> nursePermissions
        UserRole.ACCOUNTANT -> accountantPermissions
    }

    fun hasPermission(user: UserAccount?, permission: Permission): Boolean {
        if (user == null || !user.isActive) return false
        if (user.role == UserRole.ADMIN) return true

        if (user.customPermissions.isNotEmpty()) {
            return permission in user.customPermissions
        }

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
            UserRole.ASSISTANT_DOCTOR -> permission in assistantDoctorPermissions
            UserRole.NURSE -> permission in nursePermissions
            UserRole.ACCOUNTANT -> permission in accountantPermissions
        }
    }

    fun effectivePermissions(user: UserAccount?): Set<Permission> {
        if (user == null || !user.isActive) return emptySet()
        return Permission.entries.filterTo(mutableSetOf()) { hasPermission(user, it) }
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
