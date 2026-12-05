package com.drmaysam.clinic.core

data class Patient(
    val id: String,
    val fileNumber: String,
    val fullName: String,
    val phone: String,
    val birthDate: String,
    val age: Int,
    val gender: Gender,
    val address: String,
    val notes: String,
    val isArchived: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

data class MedicalHistory(
    val id: String,
    val patientId: String,
    val generalHistory: String,
    val chronicDiseases: String,
    val allergies: String,
    val medications: String,
    val updatedAt: Long
)

data class Appointment(
    val id: String,
    val patientId: String,
    val patientName: String = "",
    val patientFileNumber: String = "",
    val serviceId: String?,
    val serviceName: String = "",
    val appointmentDate: String, // YYYY-MM-DD
    val startTime: String,       // HH:mm
    val endTime: String,         // HH:mm
    val durationMinutes: Int,
    val status: AppointmentStatus,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long
)

data class Visit(
    val id: String,
    val patientId: String,
    val appointmentId: String?,
    val visitDateTime: String, // ISO YYYY-MM-DDTHH:mm
    val reason: String,
    val chiefComplaint: String,
    val examination: String,
    val diagnosis: String,
    val treatmentPlan: String,
    val medicalProcedure: String,
    val treatedTeeth: String,
    val doctorNotes: String,
    val servicesSummary: String,
    val totalCostSyp: Double,
    val paidAmountSyp: Double,
    val remainingAmountSyp: Double,
    val nextReviewDate: String?,
    val createdAt: Long
)

data class DentalChartEntry(
    val id: String,
    val patientId: String,
    val fdiToothNumber: Int,
    val isDeciduous: Boolean,
    val condition: ToothCondition,
    val notes: String,
    val updatedAt: Long
)

data class TreatmentRecord(
    val id: String,
    val patientId: String,
    val visitId: String?,
    val fdiToothNumber: Int,
    val condition: ToothCondition,
    val procedureName: String,
    val costSyp: Double,
    val costUsd: Double,
    val notes: String,
    val treatedAt: Long
)

data class DentalService(
    val id: String,
    val code: String,
    val nameAr: String,
    val nameEn: String,
    val defaultPriceSyp: Double,
    val defaultPriceUsd: Double,
    val durationMinutes: Int,
    val isExamOrConsultation: Boolean,
    val isActive: Boolean,
    val updatedAt: Long
)

data class Invoice(
    val id: String,
    val invoiceNumber: String,
    val patientId: String,
    val patientName: String = "",
    val visitId: String?,
    val currency: CurrencyCode,
    val exchangeRateSypPerUsd: Double,
    val subtotalAmount: Double,
    val discountAmount: Double,
    val totalAmount: Double,
    val paidAmount: Double,
    val remainingAmount: Double,
    val issuedAt: Long,
    val notes: String
)

data class InvoiceItem(
    val id: String,
    val invoiceId: String,
    val serviceId: String?,
    val serviceNameAr: String,
    val serviceNameEn: String,
    val quantity: Int,
    val unitPrice: Double,
    val totalPrice: Double,
    val customOverrideApplied: Boolean
)

data class Payment(
    val id: String,
    val receiptNumber: String,
    val invoiceId: String,
    val patientId: String,
    val amount: Double,
    val currency: CurrencyCode,
    val exchangeRateSypPerUsd: Double,
    val amountInSyp: Double,
    val paymentMethod: PaymentMethod,
    val paidAt: Long,
    val notes: String
)

data class Expense(
    val id: String,
    val category: ExpenseCategory,
    val description: String,
    val amount: Double,
    val currency: CurrencyCode,
    val exchangeRateSypPerUsd: Double,
    val amountInSyp: Double,
    val spentAt: Long,
    val notes: String
)

data class CashTransaction(
    val id: String,
    val type: CashTransactionType,
    val referenceId: String?,
    val description: String,
    val amountInSyp: Double,
    val amountInUsd: Double,
    val currency: CurrencyCode,
    val createdAt: Long
)

data class CashRegisterSummary(
    val totalReceiptsSyp: Double,
    val totalExpensesSyp: Double,
    val expectedBalanceSyp: Double,
    val expectedBalanceUsd: Double,
    val lastClosingAt: Long?,
    val lastActualCountedSyp: Double?
)

data class PatientAccountLedger(
    val patient: Patient,
    val totalTreatmentsSyp: Double,
    val totalPaidSyp: Double,
    val totalDebtSyp: Double,
    val exchangeRateSypPerUsd: Double,
    val invoices: List<Invoice>,
    val payments: List<Payment>
)

data class UserAccount(
    val id: String,
    val username: String,
    val displayNameAr: String,
    val displayNameEn: String,
    val role: UserRole,
    val pinHash: String,
    val pinSalt: String,
    val isActive: Boolean,
    val canSecretaryViewFinancials: Boolean,
    val createdAt: Long,
    val customPermissions: Set<Permission> = emptySet()
)

data class ClinicNotification(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val messageAr: String,
    val messageEn: String,
    val triggerAt: Long,
    val isRead: Boolean,
    val relatedAppointmentId: String?
)

data class AuditLogEntry(
    val id: String,
    val userId: String,
    val username: String,
    val action: String,
    val entityType: String,
    val entityId: String,
    val details: String,
    val createdAt: Long
)

data class PatientAttachment(
    val id: String,
    val patientId: String,
    val visitId: String?,
    val fdiToothNumber: Int?,
    val title: String,
    val filePath: String,
    val mimeType: String,
    val createdAt: Long
)

data class ClinicSettings(
    val clinicName: String = "DR. MAYSAM",
    val doctorNameAr: String = "د. ميسم ماهر حج حمدو",
    val doctorNameEn: String = "Dr. Maysam Maher Haj Hamdo",
    val language: AppLanguage = AppLanguage.AR,
    val activeCurrency: CurrencyCode = CurrencyCode.SYP,
    val exchangeRateSypPerUsd: Double = 13500.0,
    val examFeeSyp: Double = 100000.0,
    val consultationFeeSyp: Double = 75000.0,
    val autoLockMinutes: Int = 10,
    val backupDirectory: String = "",
    val secretaryCanViewSensitiveReports: Boolean = false,
    val startupSoundMuted: Boolean = false
)

data class DashboardMetrics(
    val totalPatients: Int,
    val newPatientsToday: Int,
    val todayAppointmentsCount: Int,
    val arrivedTodayCount: Int,
    val noShowTodayCount: Int,
    val totalVisits: Int,
    val dailyRevenueSyp: Double,
    val monthlyRevenueSyp: Double,
    val totalDebtsSyp: Double,
    val collectedAmountSyp: Double,
    val remainingBalanceSyp: Double,
    val todayAppointments: List<Appointment>
)
