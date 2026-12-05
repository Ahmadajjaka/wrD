package com.drmaysam.clinic.desktopui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.drmaysam.clinic.appointments.AppointmentRepository
import com.drmaysam.clinic.backup.BackupManager
import com.drmaysam.clinic.backup.BackupVerificationResult
import com.drmaysam.clinic.billing.BillingRepository
import com.drmaysam.clinic.billing.InvoiceLineRequest
import com.drmaysam.clinic.billing.ServiceRepository
import com.drmaysam.clinic.core.AppLanguage
import com.drmaysam.clinic.core.Appointment
import com.drmaysam.clinic.core.AppointmentStatus
import com.drmaysam.clinic.core.AuditLogEntry
import com.drmaysam.clinic.core.CashRegisterSummary
import com.drmaysam.clinic.core.CashTransaction
import com.drmaysam.clinic.core.ClinicFormatter
import com.drmaysam.clinic.core.ClinicNotification
import com.drmaysam.clinic.core.ClinicResult
import com.drmaysam.clinic.core.ClinicSettings
import com.drmaysam.clinic.core.CurrencyCode
import com.drmaysam.clinic.core.DashboardMetrics
import com.drmaysam.clinic.core.DentalChartEntry
import com.drmaysam.clinic.core.DentalService
import com.drmaysam.clinic.core.Expense
import com.drmaysam.clinic.core.ExpenseCategory
import com.drmaysam.clinic.core.Gender
import com.drmaysam.clinic.core.Invoice
import com.drmaysam.clinic.core.MedicalHistory
import com.drmaysam.clinic.core.Patient
import com.drmaysam.clinic.core.PatientAccountLedger
import com.drmaysam.clinic.core.PatientAttachment
import com.drmaysam.clinic.core.PaymentMethod
import com.drmaysam.clinic.core.Permission
import com.drmaysam.clinic.core.ServiceLocator
import com.drmaysam.clinic.core.ToothCondition
import com.drmaysam.clinic.core.TreatmentRecord
import com.drmaysam.clinic.core.UserAccount
import com.drmaysam.clinic.core.Visit
import com.drmaysam.clinic.core.runClinicCatching
import com.drmaysam.clinic.database.AuditRepository
import com.drmaysam.clinic.database.ClinicDatabase
import com.drmaysam.clinic.database.DatabaseFactory
import com.drmaysam.clinic.database.SettingsRepository
import com.drmaysam.clinic.database.UserRepository
import com.drmaysam.clinic.dentalchart.DentalChartRepository
import com.drmaysam.clinic.export.ClinicExportService
import com.drmaysam.clinic.medicalrecords.VisitRepository
import com.drmaysam.clinic.patients.PatientRepository
import com.drmaysam.clinic.printing.ClinicPrintService
import com.drmaysam.clinic.reports.ClinicFinancialReport
import com.drmaysam.clinic.reports.ReportPeriod
import com.drmaysam.clinic.reports.ReportsRepository
import com.drmaysam.clinic.security.AccessControl
import com.drmaysam.clinic.security.AesCryptoManager
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

enum class DesktopScreen {
    DASHBOARD,
    PATIENTS,
    APPOINTMENTS,
    VISITS,
    DENTAL_CHART,
    SERVICES,
    ACCOUNTING,
    REPORTS,
    BACKUP,
    SETTINGS
}

enum class CalendarViewMode {
    DAILY, WEEKLY, MONTHLY
}

class ClinicDesktopStore(
    private val dbFile: File = DatabaseFactory.defaultDatabaseFile(),
    private val attachmentsDir: File = DatabaseFactory.defaultAttachmentsDir(),
    private val masterKeyFile: File = DatabaseFactory.defaultMasterKeyFile(),
    initializeAsync: Boolean = false
) {
    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: ClinicDatabase
    private val crypto = AesCryptoManager(masterKeyFile)

    lateinit var auditRepo: AuditRepository
    lateinit var settingsRepo: SettingsRepository
    lateinit var userRepo: UserRepository
    lateinit var patientRepo: PatientRepository
    lateinit var appointmentRepo: AppointmentRepository
    lateinit var visitRepo: VisitRepository
    lateinit var dentalChartRepo: DentalChartRepository
    lateinit var serviceRepo: ServiceRepository
    lateinit var billingRepo: BillingRepository
    lateinit var reportsRepo: ReportsRepository
    lateinit var backupManager: BackupManager
    val printService = ClinicPrintService()
    val exportService = ClinicExportService()

    // Observable Compose UI State
    var isDatabaseReady by mutableStateOf(false)
    var startupInitError by mutableStateOf<String?>(null)
    var hasCompletedSplashThisLaunch by mutableStateOf(false)
    var showSplash by mutableStateOf(true)
    var currentUser by mutableStateOf<UserAccount?>(null)
    var needsFirstRunPins by mutableStateOf(false)
    var usersList by mutableStateOf<List<UserAccount>>(emptyList())
    var settings by mutableStateOf(ClinicSettings())
    var currentScreen by mutableStateOf(DesktopScreen.DASHBOARD)

    var globalSearchQuery by mutableStateOf("")
    var globalSearchResults by mutableStateOf<List<Patient>>(emptyList())
    var toastMessage by mutableStateOf<String?>(null)
    var toastIsError by mutableStateOf(false)

    // Module States
    var dashboardMetrics by mutableStateOf<DashboardMetrics?>(null)
    var patients by mutableStateOf<List<Patient>>(emptyList())
    var showArchivedPatients by mutableStateOf(false)
    var selectedPatient by mutableStateOf<Patient?>(null)
    var selectedPatientHistory by mutableStateOf<MedicalHistory?>(null)
    var selectedPatientVisits by mutableStateOf<List<Visit>>(emptyList())
    var selectedPatientAppointments by mutableStateOf<List<Appointment>>(emptyList())
    var selectedPatientAttachments by mutableStateOf<List<PatientAttachment>>(emptyList())
    var selectedPatientLedger by mutableStateOf<PatientAccountLedger?>(null)
    var selectedPatientDentalChart by mutableStateOf<Map<Int, DentalChartEntry>>(emptyMap())
    var selectedPatientTreatments by mutableStateOf<List<TreatmentRecord>>(emptyList())

    var calendarDate by mutableStateOf(LocalDate.now())
    var calendarMode by mutableStateOf(CalendarViewMode.DAILY)
    var appointmentsList by mutableStateOf<List<Appointment>>(emptyList())
    var dueNotifications by mutableStateOf<List<ClinicNotification>>(emptyList())

    var servicesList by mutableStateOf<List<DentalService>>(emptyList())
    var invoicesList by mutableStateOf<List<Invoice>>(emptyList())
    var expensesList by mutableStateOf<List<Expense>>(emptyList())
    var cashTransactions by mutableStateOf<List<CashTransaction>>(emptyList())
    var cashRegisterSummary by mutableStateOf<CashRegisterSummary?>(null)

    var reportPeriod by mutableStateOf(ReportPeriod.MONTHLY)
    var reportStartDate by mutableStateOf(LocalDate.now().withDayOfMonth(1).toString())
    var reportEndDate by mutableStateOf(LocalDate.now().toString())
    var financialReport by mutableStateOf<ClinicFinancialReport?>(null)

    var auditLogs by mutableStateOf<List<AuditLogEntry>>(emptyList())
    var lastActivityMillis by mutableStateOf(ClinicFormatter.nowMillis())

    init {
        if (initializeAsync) {
            Thread({
                runCatching {
                    bootstrapDatabaseSync()
                }.onFailure { err ->
                    startupInitError = err.message ?: "Database initialization error"
                }
            }, "dr-maysam-db-init").apply {
                isDaemon = true
                start()
            }
        } else {
            bootstrapDatabaseSync()
        }
    }

    private fun bootstrapDatabaseSync() {
        val pair = DatabaseFactory.openDatabase(dbFile)
        db = pair.first
        driver = pair.second
        wireRepositories()
        refreshAuthBootstrap()
        isDatabaseReady = true
    }

    private fun wireRepositories() {
        auditRepo = AuditRepository(db)
        settingsRepo = SettingsRepository(db, auditRepo)
        userRepo = UserRepository(db, auditRepo)
        patientRepo = PatientRepository(db, crypto, auditRepo, attachmentsDir)
        appointmentRepo = AppointmentRepository(db, auditRepo)
        visitRepo = VisitRepository(db, crypto, auditRepo)
        dentalChartRepo = DentalChartRepository(db, auditRepo)
        serviceRepo = ServiceRepository(db, auditRepo)
        billingRepo = BillingRepository(db, patientRepo, auditRepo)
        reportsRepo = ReportsRepository(db, appointmentRepo, billingRepo)
        backupManager = BackupManager(dbFile, attachmentsDir, crypto, auditRepo)

        ServiceLocator.clear()
        ServiceLocator.register(auditRepo)
        ServiceLocator.register(settingsRepo)
        ServiceLocator.register(userRepo)
        ServiceLocator.register(patientRepo)
        ServiceLocator.register(appointmentRepo)
        ServiceLocator.register(visitRepo)
        ServiceLocator.register(dentalChartRepo)
        ServiceLocator.register(serviceRepo)
        ServiceLocator.register(billingRepo)
        ServiceLocator.register(reportsRepo)
        ServiceLocator.register(backupManager)
    }

    fun refreshAuthBootstrap() {
        settings = settingsRepo.getSettings()
        usersList = userRepo.getAllUsers()
        needsFirstRunPins = userRepo.needsFirstRunPinSetup()
    }

    fun completeSplash() {
        hasCompletedSplashThisLaunch = true
        showSplash = false
    }

    fun toggleStartupSoundMuted(): Boolean {
        val next = !settings.startupSoundMuted
        settings = settings.copy(startupSoundMuted = next)
        if (isDatabaseReady) {
            runCatching { settingsRepo.updateStartupSoundMutedOnly(next) }
        }
        return next
    }

    fun recordUserActivity() {
        lastActivityMillis = ClinicFormatter.nowMillis()
    }

    fun checkAutoLock() {
        val user = currentUser ?: return
        val timeoutMs = settings.autoLockMinutes * 60_000L
        if (ClinicFormatter.nowMillis() - lastActivityMillis >= timeoutMs) {
            auditRepo.log(user, "AUTO_LOCK", "Security", user.id, "Session auto-locked after inactivity")
            lockSession()
        }
    }

    fun lockSession() {
        currentUser = null
        toastMessage = null
    }

    fun setupInitialAdmin(
        adminUsername: String,
        adminDisplayNameAr: String,
        adminDisplayNameEn: String,
        adminSecret: String,
        secretaryUsername: String? = null,
        secretarySecret: String? = null
    ) {
        handleResult(
            runClinicCatching("فشل تهيئة حساب المديرة") {
                userRepo.setupInitialAdmin(
                    adminUsername = adminUsername,
                    adminDisplayNameAr = adminDisplayNameAr,
                    adminDisplayNameEn = adminDisplayNameEn,
                    adminSecret = adminSecret,
                    secretaryUsername = secretaryUsername,
                    secretarySecret = secretarySecret
                )
                refreshAuthBootstrap()
                val admin = usersList.first { it.role.name == "ADMIN" }
                currentUser = admin
                recordUserActivity()
                refreshAllData()
            },
            successMsgAr = "تم تهيئة حساب المديرة بنجاح وفتح النظام"
        )
    }

    fun setupInitialPins(adminPin: String, secretaryPin: String) {
        handleResult(
            runClinicCatching("فشل إعداد رموز الدخول") {
                userRepo.setupInitialPins(adminPin, secretaryPin)
                refreshAuthBootstrap()
                val admin = usersList.first { it.role.name == "ADMIN" }
                currentUser = admin
                recordUserActivity()
                refreshAllData()
            },
            successMsgAr = "تم إعداد رموز الدخول بنجاح وفتح النظام"
        )
    }

    fun loginWithUsernameAndSecret(username: String, secret: String) {
        handleResult(
            runClinicCatching("فشل التحقق من بيانات الدخول") {
                val user = userRepo.authenticateByUsernameAndSecret(username, secret)
                currentUser = user
                currentScreen = DesktopScreen.DASHBOARD
                recordUserActivity()
                refreshAllData()
            }
        )
    }

    fun loginWithPin(userId: String, pin: String) {
        handleResult(
            runClinicCatching("فشل التحقق من رمز الدخول") {
                val user = userRepo.authenticateByPin(userId, pin)
                currentUser = user
                currentScreen = DesktopScreen.DASHBOARD
                recordUserActivity()
                refreshAllData()
            }
        )
    }

    fun createEmployee(
        username: String,
        displayNameAr: String,
        displayNameEn: String,
        role: com.drmaysam.clinic.core.UserRole,
        secret: String,
        customPermissions: Set<Permission>
    ): Boolean {
        val res = runClinicCatching("فشل إضافة الموظف") {
            userRepo.createEmployee(
                actor = currentUser,
                username = username,
                displayNameAr = displayNameAr,
                displayNameEn = displayNameEn,
                role = role,
                secret = secret,
                customPermissions = customPermissions
            )
            refreshAllData()
        }
        handleResult(res, successMsgAr = "تمت إضافة الموظف وصلاحياته بنجاح")
        return res is ClinicResult.Success
    }

    fun updateEmployee(
        userId: String,
        displayNameAr: String,
        displayNameEn: String,
        role: com.drmaysam.clinic.core.UserRole,
        isActive: Boolean,
        customPermissions: Set<Permission>
    ): Boolean {
        val res = runClinicCatching("فشل تحديث بيانات الموظف") {
            userRepo.updateEmployee(
                actor = currentUser,
                userId = userId,
                displayNameAr = displayNameAr,
                displayNameEn = displayNameEn,
                role = role,
                isActive = isActive,
                customPermissions = customPermissions
            )
            refreshAllData()
        }
        handleResult(res, successMsgAr = "تم تحديث حساب الموظف وصلاحياته")
        return res is ClinicResult.Success
    }

    fun toggleLanguage() {
        val next = if (settings.language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
        settingsRepo.updateLanguageOnly(next)
        settings = settings.copy(language = next)
    }

    fun toggleCurrency() {
        val next = if (settings.activeCurrency == CurrencyCode.SYP) CurrencyCode.USD else CurrencyCode.SYP
        settingsRepo.updateActiveCurrencyOnly(next)
        settings = settings.copy(activeCurrency = next)
    }

    fun updateGlobalSearch(query: String) {
        globalSearchQuery = query
        globalSearchResults = if (query.isBlank()) emptyList() else patientRepo.searchPatients(query, archived = false).take(8)
    }

    fun openPatientWorkspace(patientId: String, targetScreen: DesktopScreen = DesktopScreen.PATIENTS) {
        val patient = patientRepo.getPatientById(patientId) ?: return
        selectedPatient = patient
        selectedPatientHistory = patientRepo.getMedicalHistory(patientId)
        selectedPatientVisits = visitRepo.getVisitsForPatient(patientId)
        selectedPatientAppointments = appointmentRepo.getAppointmentsForPatient(patientId)
        selectedPatientAttachments = patientRepo.getAttachmentsForPatient(patientId)
        selectedPatientDentalChart = dentalChartRepo.getChartForPatient(patientId)
        selectedPatientTreatments = dentalChartRepo.getTreatmentsForPatient(patientId)
        selectedPatientLedger = billingRepo.getPatientAccountLedger(patientId, settings.exchangeRateSypPerUsd)
        globalSearchQuery = ""
        globalSearchResults = emptyList()
        currentScreen = targetScreen
    }

    fun refreshAllData() {
        settings = settingsRepo.getSettings()
        usersList = userRepo.getAllUsers()
        dashboardMetrics = reportsRepo.getDashboardMetrics()
        patients = patientRepo.getAllPatients(includeArchived = showArchivedPatients)
        servicesList = serviceRepo.getAllServices()
        refreshCalendarAppointments()
        dueNotifications = appointmentRepo.getDueLocalNotifications()

        if (canViewFinancials()) {
            invoicesList = billingRepo.getAllInvoices()
            expensesList = billingRepo.getAllExpenses()
            cashTransactions = billingRepo.getAllCashTransactions()
            cashRegisterSummary = billingRepo.getCashRegisterSummary(settings.exchangeRateSypPerUsd)
            refreshFinancialReport()
        } else {
            financialReport = null
        }

        if (AccessControl.hasPermission(currentUser, Permission.VIEW_AUDIT_LOGS)) {
            auditLogs = auditRepo.getRecent(150)
        }
        selectedPatient?.let { openPatientWorkspace(it.id, currentScreen) }
    }

    fun canViewFinancials(): Boolean =
        AccessControl.hasPermission(currentUser, Permission.VIEW_SENSITIVE_REPORTS)

    fun refreshCalendarAppointments() {
        val base = calendarDate
        appointmentsList = when (calendarMode) {
            CalendarViewMode.DAILY -> appointmentRepo.getAppointmentsForDay(base.toString())
            CalendarViewMode.WEEKLY -> {
                val start = base.minusDays((base.dayOfWeek.value % 7).toLong())
                val end = start.plusDays(6)
                appointmentRepo.getAppointmentsInRange(start.toString(), end.toString())
            }
            CalendarViewMode.MONTHLY -> {
                val start = base.withDayOfMonth(1)
                val end = base.withDayOfMonth(base.lengthOfMonth())
                appointmentRepo.getAppointmentsInRange(start.toString(), end.toString())
            }
        }
    }

    fun refreshFinancialReport() {
        if (!canViewFinancials()) return
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        val (sDate, eDate) = when (reportPeriod) {
            ReportPeriod.DAILY -> today to today
            ReportPeriod.WEEKLY -> today.minusDays(6) to today
            ReportPeriod.MONTHLY -> today.withDayOfMonth(1) to today
            ReportPeriod.YEARLY -> today.withDayOfYear(1) to today
            ReportPeriod.CUSTOM -> {
                val s = runCatching { LocalDate.parse(reportStartDate) }.getOrElse { today.withDayOfMonth(1) }
                val e = runCatching { LocalDate.parse(reportEndDate) }.getOrElse { today }
                s to e
            }
        }
        reportStartDate = sDate.toString()
        reportEndDate = eDate.toString()
        val startMs = sDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMs = eDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        financialReport = reportsRepo.generateReport(currentUser, reportStartDate, reportEndDate, startMs, endMs)
    }

    // ---- Domain Actions ----
    fun saveNewPatient(
        fullName: String,
        phone: String,
        birthDate: String,
        gender: Gender,
        address: String,
        notes: String,
        chronic: String,
        allergies: String,
        meds: String
    ) {
        handleResult(
            runClinicCatching {
                val p = patientRepo.addPatient(
                    actor = currentUser,
                    fullName = fullName,
                    phone = phone,
                    birthDate = birthDate,
                    gender = gender,
                    address = address,
                    notes = notes,
                    medicalHistory = MedicalHistory("", "", "", chronic, allergies, meds, 0L)
                )
                refreshAllData()
                openPatientWorkspace(p.id)
            },
            successMsgAr = "تم إنشاء ملف المريض بنجاح"
        )
    }

    fun updateExistingPatient(
        patientId: String,
        fullName: String,
        phone: String,
        birthDate: String,
        gender: Gender,
        address: String,
        notes: String,
        generalHistory: String,
        chronic: String,
        allergies: String,
        meds: String
    ) {
        handleResult(
            runClinicCatching {
                patientRepo.updatePatient(currentUser, patientId, fullName, phone, birthDate, gender, address, notes)
                patientRepo.saveMedicalHistory(currentUser, patientId, generalHistory, chronic, allergies, meds)
                refreshAllData()
            },
            successMsgAr = "تم تحديث بيانات الملف الطبي بنجاح"
        )
    }

    fun toggleArchivePatient(patient: Patient) {
        handleResult(
            runClinicCatching {
                if (patient.isArchived) patientRepo.restorePatient(currentUser, patient.id)
                else patientRepo.archivePatient(currentUser, patient.id)
                refreshAllData()
            },
            successMsgAr = if (patient.isArchived) "تمت استعادة ملف المريض" else "تمت أرشفة ملف المريض"
        )
    }

    fun attachFileToPatient(patientId: String, sourceFile: File, title: String, tooth: Int? = null, visitId: String? = null) {
        handleResult(
            runClinicCatching {
                patientRepo.addAttachment(currentUser, patientId, sourceFile, title, visitId, tooth)
                refreshAllData()
            },
            successMsgAr = "تم إرفاق الصورة/الأشعة بالملف"
        )
    }

    fun bookAppointment(
        patientId: String,
        serviceId: String?,
        date: String,
        startTime: String,
        durationMinutes: Int,
        notes: String,
        allowOverride: Boolean = false
    ): Boolean {
        val res = runClinicCatching {
            appointmentRepo.createAppointment(
                actor = currentUser,
                patientId = patientId,
                serviceId = serviceId,
                appointmentDate = date,
                startTime = startTime,
                durationMinutes = durationMinutes,
                notes = notes,
                allowOverlapOverride = allowOverride
            )
            refreshAllData()
        }
        handleResult(res, successMsgAr = "تم حجز الموعد بنجاح")
        return res is ClinicResult.Success
    }

    fun updateAppointmentStatus(appointmentId: String, status: AppointmentStatus) {
        handleResult(
            runClinicCatching {
                appointmentRepo.updateStatus(currentUser, appointmentId, status)
                refreshAllData()
            }
        )
    }

    fun recordVisitAndOptionalInvoice(
        patientId: String,
        appointmentId: String?,
        reason: String,
        complaint: String,
        examination: String,
        diagnosis: String,
        plan: String,
        procedure: String,
        treatedTeeth: String,
        doctorNotes: String,
        selectedService: DentalService?,
        overridePriceSyp: Double?,
        paidNowSyp: Double,
        nextReviewDate: String?
    ) {
        handleResult(
            runClinicCatching {
                val finalPriceSyp = overridePriceSyp ?: selectedService?.defaultPriceSyp ?: settings.examFeeSyp
                val serviceName = selectedService?.nameAr ?: "كشفية ومعاينة"
                val visit = visitRepo.recordNewVisit(
                    actor = currentUser,
                    patientId = patientId,
                    appointmentId = appointmentId,
                    visitDateTime = ClinicFormatter.nowDateTimeString(),
                    reason = reason,
                    chiefComplaint = complaint,
                    examination = examination,
                    diagnosis = diagnosis,
                    treatmentPlan = plan,
                    medicalProcedure = procedure,
                    treatedTeeth = treatedTeeth,
                    doctorNotes = doctorNotes,
                    servicesSummary = serviceName,
                    totalCostSyp = finalPriceSyp,
                    paidAmountSyp = paidNowSyp,
                    nextReviewDate = nextReviewDate
                )
                if (finalPriceSyp > 0.0 && canViewFinancials()) {
                    billingRepo.createInvoice(
                        actor = currentUser,
                        patientId = patientId,
                        visitId = visit.id,
                        currency = CurrencyCode.SYP,
                        exchangeRateSypPerUsd = settings.exchangeRateSypPerUsd,
                        items = listOf(
                            InvoiceLineRequest(
                                serviceId = selectedService?.id,
                                serviceNameAr = selectedService?.nameAr ?: "الكشفية",
                                serviceNameEn = selectedService?.nameEn ?: "Examination",
                                quantity = 1,
                                unitPriceInInvoiceCurrency = finalPriceSyp,
                                customOverrideApplied = overridePriceSyp != null && overridePriceSyp != selectedService?.defaultPriceSyp
                            )
                        ),
                        initialPaymentAmount = paidNowSyp.coerceAtMost(finalPriceSyp),
                        notes = "فاتورة زيارة ${visit.visitDateTime}"
                    )
                }
                refreshAllData()
            },
            successMsgAr = "تم حفظ الزيارة الطبية في السجل التراكمي بنجاح"
        )
    }

    fun saveTeethTreatment(
        patientId: String,
        teeth: List<Int>,
        condition: ToothCondition,
        procedureName: String,
        costSypPerTooth: Double,
        notes: String
    ) {
        handleResult(
            runClinicCatching {
                dentalChartRepo.recordTreatmentOnTeeth(
                    actor = currentUser,
                    patientId = patientId,
                    fdiTeeth = teeth,
                    condition = condition,
                    procedureName = procedureName,
                    costSypPerTooth = costSypPerTooth,
                    exchangeRateSypPerUsd = settings.exchangeRateSypPerUsd,
                    notes = notes
                )
                refreshAllData()
            },
            successMsgAr = "تم تحديث مخطط الأسنان FDI وتسجيل العلاج"
        )
    }

    fun addOrUpdateService(
        existingId: String?,
        nameAr: String,
        nameEn: String,
        priceSyp: Double,
        durationMinutes: Int,
        isExam: Boolean
    ) {
        handleResult(
            runClinicCatching {
                if (existingId == null) {
                    serviceRepo.addService(currentUser, "", nameAr, nameEn, priceSyp, settings.exchangeRateSypPerUsd, durationMinutes, isExam)
                } else {
                    serviceRepo.updateService(currentUser, existingId, nameAr, nameEn, priceSyp, settings.exchangeRateSypPerUsd, durationMinutes, isExam, true)
                }
                refreshAllData()
            },
            successMsgAr = "تم حفظ بيانات الخدمة والأسعار"
        )
    }

    fun deleteService(serviceId: String) {
        handleResult(
            runClinicCatching {
                serviceRepo.deleteService(currentUser, serviceId)
                refreshAllData()
            },
            successMsgAr = "تم حذف الخدمة"
        )
    }

    fun createInvoice(
        patientId: String,
        currency: CurrencyCode,
        items: List<InvoiceLineRequest>,
        discount: Double,
        initialPaid: Double,
        method: PaymentMethod,
        notes: String
    ) {
        handleResult(
            runClinicCatching {
                billingRepo.createInvoice(
                    actor = currentUser,
                    patientId = patientId,
                    visitId = null,
                    currency = currency,
                    exchangeRateSypPerUsd = settings.exchangeRateSypPerUsd,
                    items = items,
                    discountAmount = discount,
                    initialPaymentAmount = initialPaid,
                    paymentMethod = method,
                    notes = notes
                )
                refreshAllData()
            },
            successMsgAr = "تم إصدار الفاتورة بنجاح"
        )
    }

    fun addPaymentToInvoice(invoiceId: String, amount: Double, currency: CurrencyCode, method: PaymentMethod, notes: String) {
        handleResult(
            runClinicCatching {
                billingRepo.recordPayment(currentUser, invoiceId, amount, currency, settings.exchangeRateSypPerUsd, method, notes)
                refreshAllData()
            },
            successMsgAr = "تم تسجيل الدفعة وإصدار الإيصال وتحديث الصندوق"
        )
    }

    fun addExpense(category: ExpenseCategory, description: String, amount: Double, currency: CurrencyCode, notes: String) {
        handleResult(
            runClinicCatching {
                billingRepo.recordExpense(currentUser, category, description, amount, currency, settings.exchangeRateSypPerUsd, notes)
                refreshAllData()
            },
            successMsgAr = "تم تسجيل المصروف وخصمه من الصندوق"
        )
    }

    fun closeCashRegister(actualCountedSyp: Double, notes: String) {
        handleResult(
            runClinicCatching {
                billingRepo.closeDailyRegister(currentUser, actualCountedSyp, settings.exchangeRateSypPerUsd, notes)
                refreshAllData()
            },
            successMsgAr = "تم إغلاق اليومية ومطابقة رصيد الصندوق الفعلي"
        )
    }

    fun createEncryptedBackup(destDir: File, password: String): File? {
        var created: File? = null
        handleResult(
            runClinicCatching {
                created = backupManager.createBackup(currentUser, destDir, password, driver)
                refreshAllData()
            },
            successMsgAr = "تم إنشاء النسخة الاحتياطية المشفرة بنجاح"
        )
        return created
    }

    fun verifyBackupFile(file: File, password: String): BackupVerificationResult? {
        var result: BackupVerificationResult? = null
        handleResult(
            runClinicCatching {
                result = backupManager.verifyBackup(file, password)
            },
            successMsgAr = "تم فحص النسخة الاحتياطية وهي سليمة 100%"
        )
        return result
    }

    fun restoreEncryptedBackup(file: File, password: String) {
        handleResult(
            runClinicCatching {
                backupManager.restoreBackup(currentUser, file, password) {
                    driver.close()
                }
                val reopened = DatabaseFactory.openDatabase(dbFile)
                db = reopened.first
                driver = reopened.second
                wireRepositories()
                refreshAllData()
            },
            successMsgAr = "تمت استعادة النسخة الاحتياطية وإعادة تحميل قاعدة البيانات بنجاح"
        )
    }

    fun updateSettings(newSettings: ClinicSettings) {
        handleResult(
            runClinicCatching {
                settingsRepo.updateSettings(currentUser, newSettings)
                refreshAllData()
            },
            successMsgAr = "تم حفظ إعدادات العيادة بنجاح"
        )
    }

    fun changePin(userId: String, newPin: String) {
        handleResult(
            runClinicCatching {
                userRepo.changeUserPin(currentUser, userId, newPin)
                refreshAllData()
            },
            successMsgAr = "تم تحديث الرقم السري بنجاح"
        )
    }

    fun showToast(message: String, isError: Boolean = false) {
        toastMessage = message
        toastIsError = isError
    }

    private fun <T> handleResult(result: ClinicResult<T>, successMsgAr: String? = null) {
        when (result) {
            is ClinicResult.Success -> {
                if (successMsgAr != null) {
                    toastMessage = successMsgAr
                    toastIsError = false
                }
            }
            is ClinicResult.Failure -> {
                toastMessage = if (settings.language == AppLanguage.AR) {
                    result.error.arabicMessage
                } else {
                    result.error.message
                }
                toastIsError = true
            }
        }
    }

    fun close() {
        if (::driver.isInitialized) {
            driver.close()
        }
    }
}
