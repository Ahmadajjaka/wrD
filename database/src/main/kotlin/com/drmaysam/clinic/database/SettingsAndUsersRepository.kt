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
            secretaryCanViewSensitiveReports = map["secretary_can_view_financials"]?.toBooleanStrictOrNull() ?: false,
            startupSoundMuted = map["startup_sound_muted"]?.toBooleanStrictOrNull() ?: false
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
            q.upsertSetting("startup_sound_muted", settings.startupSoundMuted.toString(), now)
            q.updateSecretaryFinancialPermission(if (settings.secretaryCanViewSensitiveReports) 1L else 0L)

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

    fun updateStartupSoundMutedOnly(muted: Boolean) {
        db.clinicDatabaseQueries.upsertSetting("startup_sound_muted", muted.toString(), ClinicFormatter.nowMillis())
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

    fun setupInitialAdmin(
        adminUsername: String,
        adminDisplayNameAr: String,
        adminDisplayNameEn: String,
        adminSecret: String,
        secretaryUsername: String? = null,
        secretarySecret: String? = null
    ) {
        if (!needsFirstRunPinSetup()) {
            throw ClinicException.UnauthorizedError(
                "Manager account already configured",
                "تم إعداد حساب المديرة مسبقاً"
            )
        }
        val cleanAdminUser = adminUsername.trim()
        if (cleanAdminUser.length < 3) {
            throw ClinicException.ValidationError(
                "Username must be at least 3 characters",
                "يجب أن يكون اسم المستخدم 3 أحرف على الأقل"
            )
        }
        if (!PinHasher.validateSecretFormat(adminSecret)) {
            throw ClinicException.ValidationError(
                "Secret password must be 4-64 characters",
                "يجب أن يتكون الرقم السري من 4 إلى 64 حرفاً أو رقماً"
            )
        }
        val users = getAllUsers()
        val admin = users.first { it.role == UserRole.ADMIN }
        val secretary = users.firstOrNull { it.role == UserRole.SECRETARY }
        val adminHashed = PinHasher.hashPin(adminSecret)

        db.transaction {
            db.clinicDatabaseQueries.updateUserCredentials(
                username = cleanAdminUser,
                display_name_ar = adminDisplayNameAr.trim().ifBlank { admin.displayNameAr },
                display_name_en = adminDisplayNameEn.trim().ifBlank { admin.displayNameEn },
                pin_hash = adminHashed.hashBase64,
                pin_salt = adminHashed.saltBase64,
                id = admin.id
            )
            if (secretary != null && !secretarySecret.isNullOrBlank()) {
                if (!PinHasher.validateSecretFormat(secretarySecret)) {
                    throw ClinicException.ValidationError(
                        "Staff secret must be 4-64 characters",
                        "الرقم السري للموظفة يجب أن يكون 4 أحرف/أرقام فأكثر"
                    )
                }
                val secHashed = PinHasher.hashPin(secretarySecret)
                val secUser = secretaryUsername?.trim()?.takeIf { it.length >= 3 } ?: secretary.username
                db.clinicDatabaseQueries.updateUserCredentials(
                    username = secUser,
                    display_name_ar = secretary.displayNameAr,
                    display_name_en = secretary.displayNameEn,
                    pin_hash = secHashed.hashBase64,
                    pin_salt = secHashed.saltBase64,
                    id = secretary.id
                )
            } else if (secretary != null) {
                db.clinicDatabaseQueries.setUserActiveStatus(0L, secretary.id)
            }
            audit.log(admin, "INITIAL_MANAGER_SETUP", "Users", admin.id, "Configured manager account $cleanAdminUser")
        }
    }

    fun setupInitialPins(adminPin: String, secretaryPin: String) {
        setupInitialAdmin(
            adminUsername = "dr.maysam",
            adminDisplayNameAr = "د. ميسم ماهر حج حمدو",
            adminDisplayNameEn = "Dr. Maysam Haj Hamdo",
            adminSecret = adminPin,
            secretaryUsername = "secretary",
            secretarySecret = secretaryPin
        )
    }

    fun authenticateByUsernameAndSecret(username: String, secret: String): UserAccount {
        val cleanUser = username.trim()
        if (cleanUser.isEmpty() || secret.isEmpty()) {
            throw ClinicException.ValidationError(
                "Enter username and secret password",
                "يرجى إدخال اسم المستخدم والرقم السري"
            )
        }
        val row = db.clinicDatabaseQueries.getUserByUsername(cleanUser).executeAsOneOrNull()
            ?: run {
                audit.log(null, "LOGIN_FAILED", "Users", cleanUser, "Unknown username login attempt: $cleanUser")
                throw ClinicException.UnauthorizedError("Invalid username or secret", "اسم المستخدم أو الرقم السري غير صحيح")
            }
        if (row.is_active == 0L) {
            throw ClinicException.UnauthorizedError("Account is disabled", "هذا الحساب معطّل من قبل مديرة العيادة")
        }
        if (row.pin_hash.isBlank() || !PinHasher.verifyPin(secret, row.pin_hash, row.pin_salt)) {
            audit.log(null, "LOGIN_FAILED", "Users", row.id, "Invalid secret attempt for ${row.username}")
            throw ClinicException.UnauthorizedError("Invalid username or secret", "اسم المستخدم أو الرقم السري غير صحيح")
        }
        val user = row.toModel()
        audit.log(user, "LOGIN_SUCCESS", "Users", user.id, "Authenticated ${user.username} (${user.role})")
        return user
    }

    fun authenticateByPin(userId: String, pin: String): UserAccount {
        val row = db.clinicDatabaseQueries.getUserById(userId).executeAsOneOrNull()
            ?: throw ClinicException.NotFoundError("User not found", "المستخدم غير موجود")
        return authenticateByUsernameAndSecret(row.username, pin)
    }

    fun createEmployee(
        actor: UserAccount?,
        username: String,
        displayNameAr: String,
        displayNameEn: String,
        role: UserRole,
        secret: String,
        customPermissions: Set<Permission> = AccessControl.defaultPermissionsForRole(role)
    ): UserAccount {
        AccessControl.requirePermission(actor, Permission.MANAGE_USERS)
        val cleanUser = username.trim()
        if (cleanUser.length < 3 || cleanUser.contains(" ")) {
            throw ClinicException.ValidationError(
                "Username must be at least 3 chars without spaces",
                "اسم المستخدم يجب أن يكون 3 أحرف على الأقل بدون مسافات"
            )
        }
        if (displayNameAr.isBlank()) {
            throw ClinicException.ValidationError("Display name is required", "الاسم الكامل للموظف مطلوب")
        }
        if (!PinHasher.validateSecretFormat(secret)) {
            throw ClinicException.ValidationError(
                "Secret password must be 4-64 characters",
                "الرقم السري يجب أن يكون 4 أحرف أو أرقام على الأقل"
            )
        }
        if (db.clinicDatabaseQueries.getUserByUsername(cleanUser).executeAsOneOrNull() != null) {
            throw ClinicException.ConflictError(
                "Username already exists: $cleanUser",
                "اسم المستخدم مستخدم مسبقاً: $cleanUser"
            )
        }
        val id = ClinicFormatter.newUuid()
        val now = ClinicFormatter.nowMillis()
        val hashed = PinHasher.hashPin(secret)
        val permsCsv = customPermissions.joinToString(",") { it.name }
        val canSeeFinancials = if (Permission.VIEW_SENSITIVE_REPORTS in customPermissions) 1L else 0L

        db.transaction {
            db.clinicDatabaseQueries.insertUser(
                id = id,
                username = cleanUser,
                display_name_ar = displayNameAr.trim(),
                display_name_en = displayNameEn.trim().ifBlank { displayNameAr.trim() },
                role = role.name,
                pin_hash = hashed.hashBase64,
                pin_salt = hashed.saltBase64,
                is_active = 1L,
                can_secretary_view_financials = canSeeFinancials,
                custom_permissions = permsCsv,
                created_at = now
            )
            audit.log(actor, "CREATE_EMPLOYEE", "Users", id, "Added employee $cleanUser (${role.name})")
        }
        return db.clinicDatabaseQueries.getUserById(id).executeAsOne().toModel()
    }

    fun updateEmployee(
        actor: UserAccount?,
        userId: String,
        displayNameAr: String,
        displayNameEn: String,
        role: UserRole,
        isActive: Boolean,
        customPermissions: Set<Permission>
    ): UserAccount {
        AccessControl.requirePermission(actor, Permission.MANAGE_USERS)
        val existing = db.clinicDatabaseQueries.getUserById(userId).executeAsOneOrNull()
            ?: throw ClinicException.NotFoundError("Employee not found", "الموظف غير موجود")
        if (existing.role == UserRole.ADMIN.name && (!isActive || role != UserRole.ADMIN)) {
            throw ClinicException.ValidationError(
                "Primary director account cannot be disabled or demoted",
                "لا يمكن تعطيل حساب المديرة الأساسي أو تغيير رتبته"
            )
        }
        val permsCsv = customPermissions.joinToString(",") { it.name }
        db.transaction {
            db.clinicDatabaseQueries.updateUserProfileAndPermissions(
                display_name_ar = displayNameAr.trim().ifBlank { existing.display_name_ar },
                display_name_en = displayNameEn.trim().ifBlank { existing.display_name_en },
                role = role.name,
                is_active = if (isActive) 1L else 0L,
                custom_permissions = permsCsv,
                id = userId
            )
            audit.log(actor, "UPDATE_EMPLOYEE", "Users", userId, "Updated ${existing.username}: role=$role active=$isActive")
        }
        return db.clinicDatabaseQueries.getUserById(userId).executeAsOne().toModel()
    }

    fun changeUserPin(actor: UserAccount?, targetUserId: String, newPin: String) {
        AccessControl.requirePermission(actor, Permission.MANAGE_USERS)
        if (!PinHasher.validateSecretFormat(newPin)) {
            throw ClinicException.ValidationError(
                "Secret must be 4-64 characters",
                "يجب أن يتكون الرقم السري من 4 إلى 64 حرفاً أو رقماً"
            )
        }
        val hashed = PinHasher.hashPin(newPin)
        db.transaction {
            db.clinicDatabaseQueries.updateUserPin(hashed.hashBase64, hashed.saltBase64, targetUserId)
            audit.log(actor, "CHANGE_SECRET", "Users", targetUserId, "Updated secret password for user $targetUserId")
        }
    }

    private fun Users.toModel(): UserAccount {
        val perms = custom_permissions.split(",")
            .mapNotNull { token -> Permission.entries.firstOrNull { it.name == token.trim() } }
            .toSet()
        return UserAccount(
            id = id,
            username = username,
            displayNameAr = display_name_ar,
            displayNameEn = display_name_en,
            role = UserRole.fromString(role),
            pinHash = pin_hash,
            pinSalt = pin_salt,
            isActive = is_active == 1L,
            canSecretaryViewFinancials = can_secretary_view_financials == 1L,
            createdAt = created_at,
            customPermissions = perms
        )
    }
}
