package com.drmaysam.clinic.database

import com.drmaysam.clinic.core.AppLanguage
import com.drmaysam.clinic.core.ClinicException
import com.drmaysam.clinic.core.ClinicFormatter
import com.drmaysam.clinic.core.ClinicSettings
import com.drmaysam.clinic.core.CurrencyCode
import com.drmaysam.clinic.core.Permission
import com.drmaysam.clinic.core.UserAccount
import com.drmaysam.clinic.core.UserRole
import com.drmaysam.clinic.security.AccessControl
import com.drmaysam.clinic.security.PinHasher

class SettingsRepository(
    private val db: ClinicDatabase,
    private val audit: AuditRepository
) {
    fun getSettings(): ClinicSettings {
        val map = db.clinicDatabaseQueries.getAllSettings().executeAsList()
            .associate { it.setting_key to it.setting_value }

        return ClinicSettings(
            clinicName = map["clinic_name"] ?: "DR. MAYSAM",
            doctorNameAr = map["doctor_name_ar"] ?: "د. ميسم ماهر حج حمدو",
            doctorNameEn = map["doctor_name_en"] ?: "Dr. Maysam Maher Haj Hamdo",
            language = AppLanguage.fromCode(map["language"]),
            activeCurrency = CurrencyCode.fromString(map["active_currency"]),
            exchangeRateSypPerUsd = map["exchange_rate_syp_per_usd"]?.toDoubleOrNull() ?: 13500.0,
            examFeeSyp = map["exam_fee_syp"]?.toDoubleOrNull() ?: 100000.0,
            consultationFeeSyp = map["consultation_fee_syp"]?.toDoubleOrNull() ?: 75000.0,
            autoLockMinutes = map["auto_lock_minutes"]?.toIntOrNull() ?: 10,
            backupDirectory = map["backup_directory"] ?: DatabaseFactory.defaultBackupsDir().absolutePath,
            secretaryCanViewSensitiveReports = map["secretary_can_view_financials"]?.toBooleanStrictOrNull() ?: false
        )
    }

    fun updateSettings(actor: UserAccount?, settings: ClinicSettings) {
        AccessControl.requirePermission(actor, Permission.MANAGE_SETTINGS)
        if (settings.exchangeRateSypPerUsd <= 0.0) {
            throw ClinicException.ValidationError(
                "Exchange rate must be positive",
                "يجب أن يكون سعر الصرف أكبر من صفر"
            )
        }
        val now = ClinicFormatter.nowMillis()
        db.transaction {
            val q = db.clinicDatabaseQueries
            q.upsertSetting("language", settings.language.code, now)
            q.upsertSetting("active_currency", settings.activeCurrency.name, now)
            q.upsertSetting("exchange_rate_syp_per_usd", settings.exchangeRateSypPerUsd.toString(), now)
            q.upsertSetting("exam_fee_syp", settings.examFeeSyp.toString(), now)
            q.upsertSetting("consultation_fee_syp", settings.consultationFeeSyp.toString(), now)
            q.upsertSetting("auto_lock_minutes", settings.autoLockMinutes.coerceIn(1, 120).toString(), now)
            q.upsertSetting("backup_directory", settings.backupDirectory, now)
            q.upsertSetting("secretary_can_view_financials", settings.secretaryCanViewSensitiveReports.toString(), now)
            q.updateSecretaryFinancialPermission(if (settings.secretaryCanViewSensitiveReports) 1L else 0L)

            // Sync Exam & Consultation default service prices
            q.getServiceByCode("SRV-EXAM").executeAsOneOrNull()?.let { srv ->
                q.updateService(
                    name_ar = srv.name_ar,
                    name_en = srv.name_en,
                    default_price_syp = settings.examFeeSyp,
                    default_price_usd = settings.examFeeSyp / settings.exchangeRateSypPerUsd,
                    duration_minutes = srv.duration_minutes,
                    is_exam_or_consultation = srv.is_exam_or_consultation,
                    is_active = srv.is_active,
                    updated_at = now,
                    id = srv.id
                )
            }
            q.getServiceByCode("SRV-CHECK").executeAsOneOrNull()?.let { srv ->
                q.updateService(
                    name_ar = srv.name_ar,
                    name_en = srv.name_en,
                    default_price_syp = settings.consultationFeeSyp,
                    default_price_usd = settings.consultationFeeSyp / settings.exchangeRateSypPerUsd,
                    duration_minutes = srv.duration_minutes,
                    is_exam_or_consultation = srv.is_exam_or_consultation,
                    is_active = srv.is_active,
                    updated_at = now,
                    id = srv.id
                )
            }
            audit.log(
                actor = actor,
                action = "UPDATE_SETTINGS",
                entityType = "Settings",
                entityId = "clinic_settings",
                details = "Updated clinic settings (rate=${settings.exchangeRateSypPerUsd}, lang=${settings.language.code})"
            )
        }
    }

    fun updateLanguageOnly(language: AppLanguage) {
        db.clinicDatabaseQueries.upsertSetting("language", language.code, ClinicFormatter.nowMillis())
    }

    fun updateActiveCurrencyOnly(currency: CurrencyCode) {
        db.clinicDatabaseQueries.upsertSetting("active_currency", currency.name, ClinicFormatter.nowMillis())
    }
}

class UserRepository(
    private val db: ClinicDatabase,
    private val audit: AuditRepository
) {
    fun getAllUsers(): List<UserAccount> {
        return db.clinicDatabaseQueries.getAllUsers().executeAsList().map { it.toModel() }
    }

    fun needsFirstRunPinSetup(): Boolean {
        val admin = getAllUsers().firstOrNull { it.role == UserRole.ADMIN }
        return admin == null || admin.pinHash.isBlank()
    }

    fun setupInitialPins(adminPin: String, secretaryPin: String) {
        if (!needsFirstRunPinSetup()) {
            throw ClinicException.UnauthorizedError(
                "Initial PINs already configured",
                "تم إعداد رموز الدخول مسبقاً"
            )
        }
        if (!PinHasher.validatePinFormat(adminPin) || !PinHasher.validatePinFormat(secretaryPin)) {
            throw ClinicException.ValidationError(
                "PIN must be 4-8 digits",
                "يجب أن يتكون رمز PIN من 4 إلى 8 أرقام"
            )
        }
        val users = getAllUsers()
        val admin = users.first { it.role == UserRole.ADMIN }
        val secretary = users.first { it.role == UserRole.SECRETARY }
        val adminHashed = PinHasher.hashPin(adminPin)
        val secHashed = PinHasher.hashPin(secretaryPin)
        db.transaction {
            db.clinicDatabaseQueries.updateUserPin(adminHashed.hashBase64, adminHashed.saltBase64, admin.id)
            db.clinicDatabaseQueries.updateUserPin(secHashed.hashBase64, secHashed.saltBase64, secretary.id)
            audit.log(admin, "INITIAL_PIN_SETUP", "Users", admin.id, "Configured initial clinic PIN codes")
        }
    }

    fun authenticateByPin(userId: String, pin: String): UserAccount {
        val row = db.clinicDatabaseQueries.getUserById(userId).executeAsOneOrNull()
            ?: throw ClinicException.NotFoundError("User not found", "المستخدم غير موجود")
        if (row.is_active == 0L) {
            throw ClinicException.UnauthorizedError("Account disabled", "هذا الحساب معطّل")
        }
        if (!PinHasher.verifyPin(pin, row.pin_hash, row.pin_salt)) {
            audit.log(null, "LOGIN_FAILED", "Users", row.id, "Invalid PIN attempt for ${row.username}")
            throw ClinicException.UnauthorizedError("Invalid PIN", "رمز PIN غير صحيح")
        }
        val user = row.toModel()
        audit.log(user, "LOGIN_SUCCESS", "Users", user.id, "Authenticated ${user.username} (${user.role})")
        return user
    }

    fun changeUserPin(actor: UserAccount?, targetUserId: String, newPin: String) {
        AccessControl.requirePermission(actor, Permission.MANAGE_USERS)
        if (!PinHasher.validatePinFormat(newPin)) {
            throw ClinicException.ValidationError(
                "PIN must be 4-8 digits",
                "يجب أن يتكون رمز PIN من 4 إلى 8 أرقام"
            )
        }
        val hashed = PinHasher.hashPin(newPin)
        db.transaction {
            db.clinicDatabaseQueries.updateUserPin(hashed.hashBase64, hashed.saltBase64, targetUserId)
            audit.log(actor, "CHANGE_PIN", "Users", targetUserId, "Updated PIN for user $targetUserId")
        }
    }

    private fun Users.toModel(): UserAccount = UserAccount(
        id = id,
        username = username,
        displayNameAr = display_name_ar,
        displayNameEn = display_name_en,
        role = UserRole.fromString(role),
        pinHash = pin_hash,
        pinSalt = pin_salt,
        isActive = is_active == 1L,
        canSecretaryViewFinancials = can_secretary_view_financials == 1L,
        createdAt = created_at
    )
}
