package com.drmaysam.clinic

import com.drmaysam.clinic.appointments.AppointmentRepository
import com.drmaysam.clinic.backup.BackupManager
import com.drmaysam.clinic.billing.BillingRepository
import com.drmaysam.clinic.billing.InvoiceLineRequest
import com.drmaysam.clinic.billing.ServiceRepository
import com.drmaysam.clinic.core.AppLanguage
import com.drmaysam.clinic.core.AppointmentStatus
import com.drmaysam.clinic.core.ClinicException
import com.drmaysam.clinic.core.ClinicFormatter
import com.drmaysam.clinic.core.CurrencyCode
import com.drmaysam.clinic.core.ExpenseCategory
import com.drmaysam.clinic.core.Gender
import com.drmaysam.clinic.core.PaymentMethod
import com.drmaysam.clinic.core.Permission
import com.drmaysam.clinic.core.ToothCondition
import com.drmaysam.clinic.core.UserRole
import com.drmaysam.clinic.database.AuditRepository
import com.drmaysam.clinic.database.DatabaseFactory
import com.drmaysam.clinic.database.UserRepository
import com.drmaysam.clinic.dentalchart.DentalChartRepository
import com.drmaysam.clinic.export.ClinicExportService
import com.drmaysam.clinic.medicalrecords.VisitRepository
import com.drmaysam.clinic.patients.PatientRepository
import com.drmaysam.clinic.printing.ClinicPrintService
import com.drmaysam.clinic.reports.ReportsRepository
import com.drmaysam.clinic.security.AesCryptoManager
import java.awt.image.BufferedImage
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ClinicAcceptanceSuiteTest {
    @Test
    fun `end to end acceptance scenarios cover persistence, conflicts, billing, export, and backup restore`() {
        val tempRoot = Files.createTempDirectory("drmaysam_accept_").toFile()
        try {
            val dbFile = File(tempRoot, "data/clinic.db")
            val attachmentsDir = File(tempRoot, "attachments")
            val keyFile = File(tempRoot, "security/master.key")
            val backupDir = File(tempRoot, "backups")
            val exportDir = File(tempRoot, "exports")

            val crypto = AesCryptoManager(keyFile)
            var (db, driver) = DatabaseFactory.openDatabase(dbFile)
            var audit = AuditRepository(db)
            var userRepo = UserRepository(db, audit)
            userRepo.setupInitialAdmin(
                adminUsername = "dr.maysam",
                adminDisplayNameAr = "د. ميسم ماهر حج حمدو",
                adminDisplayNameEn = "Dr. Maysam Haj Hamdo",
                adminSecret = "Maysam@2026",
                secretaryUsername = "secretary",
                secretarySecret = "Sec#5678"
            )

            val admin = userRepo.authenticateByUsernameAndSecret("dr.maysam", "Maysam@2026")
            val secretary = userRepo.authenticateByUsernameAndSecret("secretary", "Sec#5678")

            // Staff creation, custom permissions update, and disabled-account enforcement
            val assistant = userRepo.createEmployee(
                actor = admin,
                username = "dr.sara",
                displayNameAr = "د. سارة المساعدة",
                displayNameEn = "Dr. Sara Assistant",
                role = UserRole.ASSISTANT_DOCTOR,
                secret = "Sara@2026"
            )
            val authedAssistant = userRepo.authenticateByUsernameAndSecret("dr.sara", "Sara@2026")
            assertEquals(assistant.id, authedAssistant.id)

            userRepo.updateEmployee(
                actor = admin,
                userId = assistant.id,
                displayNameAr = "د. سارة المساعدة",
                displayNameEn = "Dr. Sara Assistant",
                role = UserRole.ASSISTANT_DOCTOR,
                isActive = false,
                customPermissions = setOf(Permission.MANAGE_PATIENTS)
            )
            assertFailsWith<ClinicException.UnauthorizedError> {
                userRepo.authenticateByUsernameAndSecret("dr.sara", "Sara$2026")
            }

            var patientRepo = PatientRepository(db, crypto, audit, attachmentsDir)
            val patient = patientRepo.addPatient(
                actor = admin,
                fullName = "سارة الأحمد",
                phone = "0991122334",
                birthDate = "1996-05-10",
                gender = Gender.FEMALE,
                address = "دمشق - المزة",
                notes = "مراجعة دورية"
            )

            // 1. Verify persistence after closing & reopening DB
            driver.close()
            val reopened = DatabaseFactory.openDatabase(dbFile)
            db = reopened.first
            driver = reopened.second
            audit = AuditRepository(db)
            patientRepo = PatientRepository(db, crypto, audit, attachmentsDir)
            val persistedPatient = patientRepo.getPatientById(patient.id)
            assertNotNull(persistedPatient)
            assertEquals("سارة الأحمد", persistedPatient.fullName)

            // 2. Book multiple appointments on same day & detect overlap conflict
            val apptRepo = AppointmentRepository(db, audit)
            val today = ClinicFormatter.todayDate()
            val a1 = apptRepo.createAppointment(secretary, patient.id, null, today, "10:00", 30, AppointmentStatus.CONFIRMED)
            val a2 = apptRepo.createAppointment(secretary, patient.id, null, today, "10:30", 30, AppointmentStatus.BOOKED)
            assertEquals("10:30", a1.endTime)
            assertEquals("11:00", a2.endTime)

            assertFailsWith<ClinicException.ConflictError> {
                apptRepo.createAppointment(secretary, patient.id, null, today, "10:15", 30)
            }

            // 3. Record two non-overwriting visits
            val visitRepo = VisitRepository(db, crypto, audit)
            val v1 = visitRepo.recordNewVisit(
                admin, patient.id, a1.id, "2026-12-04T10:05",
                "ألم ضرس", "ألم شديد مع البارد", "تسوس عميق", "التهاب لب",
                "سحب عصب", "فتح حجرة اللب", "16", "مضاد ألم", "علاج عصب", 900_000.0, 400_000.0, "2026-12-10"
            )
            val v2 = visitRepo.recordNewVisit(
                admin, patient.id, a2.id, "2026-12-04T10:35",
                "متابعة", "تحسن", "نظيف", "مستقر", "حشوة دائمة", "حشوة ضوئية", "16", "", "الحشوات", 350_000.0, 350_000.0, null
            )
            assertEquals(2, visitRepo.getVisitsForPatient(patient.id).size)
            assertTrue(v1.id != v2.id)

            // 4. Interactive FDI Dental Chart multi-tooth treatment + non-duplicate upsert check + attachment
            val chartRepo = DentalChartRepository(db, audit)
            chartRepo.recordTreatmentOnTeeth(
                admin, patient.id, listOf(16, 26), ToothCondition.CARIES, "فحص أولي", 0.0, 13500.0, "تسوس", v1.id
            )
            val initialTooth16Id = chartRepo.getChartForPatient(patient.id)[16]?.id
            assertNotNull(initialTooth16Id)

            chartRepo.recordTreatmentOnTeeth(
                admin, patient.id, listOf(16), ToothCondition.ROOT_CANAL, "علاج عصب", 900_000.0, 13500.0, "جلسة أولى", v1.id
            )
            val updatedChart = chartRepo.getChartForPatient(patient.id)
            assertEquals(2, updatedChart.size) // only teeth 16 and 26, no duplicate 16 row
            assertEquals(initialTooth16Id, updatedChart[16]?.id) // preserved row ID, not deleted/replaced
            assertEquals(ToothCondition.ROOT_CANAL, updatedChart[16]?.condition)
            assertEquals(ToothCondition.CARIES, updatedChart[26]?.condition)
            assertEquals(2, chartRepo.getTreatmentsForTooth(patient.id, 16).size)

            val sampleImg = File(tempRoot, "xray.png").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
            patientRepo.addAttachment(admin, patient.id, sampleImg, "أشعة سن 16", v1.id, 16)
            assertEquals(1, patientRepo.getAttachmentsForPatient(patient.id).size)

            // 5. Billing: custom patient price override, partial 1st payment, 2nd payment, debt calc, expenses & cash register
            val serviceRepo = ServiceRepository(db, audit)
            val endoService = serviceRepo.getAllServices().first { it.code == "SRV-ENDO" }
            val billingRepo = BillingRepository(db, patientRepo, audit)

            val invoice = billingRepo.createInvoice(
                actor = admin,
                patientId = patient.id,
                visitId = v1.id,
                currency = CurrencyCode.SYP,
                exchangeRateSypPerUsd = 13500.0,
                items = listOf(
                    InvoiceLineRequest(endoService.id, endoService.nameAr, endoService.nameEn, 1, 800_000.0, customOverrideApplied = true)
                ),
                discountAmount = 0.0,
                initialPaymentAmount = 300_000.0,
                paymentMethod = PaymentMethod.CASH,
                notes = "خصم خاص للمريضة"
            )
            // Base service price remains untouched
            assertEquals(900_000.0, serviceRepo.getAllServices().first { it.code == "SRV-ENDO" }.defaultPriceSyp)
            assertEquals(500_000.0, invoice.remainingAmount)

            // Second partial payment
            billingRepo.recordPayment(admin, invoice.id, 200_000.0, CurrencyCode.SYP, 13500.0, PaymentMethod.CASH, "دفعة ثانية")
            val ledger = billingRepo.getPatientAccountLedger(patient.id, 13500.0)
            assertEquals(800_000.0, ledger.totalTreatmentsSyp)
            assertEquals(500_000.0, ledger.totalPaidSyp)
            assertEquals(300_000.0, ledger.totalDebtSyp)

            billingRepo.recordExpense(admin, ExpenseCategory.MEDICAL_SUPPLIES, "مواد حشو", 100_000.0, CurrencyCode.SYP, 13500.0)
            val cash = billingRepo.getCashRegisterSummary(13500.0)
            assertEquals(500_000.0, cash.totalReceiptsSyp)
            assertEquals(100_000.0, cash.totalExpensesSyp)
            assertEquals(400_000.0, cash.expectedBalanceSyp)

            // 6. Reports & RBAC verification
            val reportsRepo = ReportsRepository(db, apptRepo, billingRepo)
            assertFailsWith<ClinicException.UnauthorizedError> {
                reportsRepo.generateReport(secretary, today, today, 0L, Long.MAX_VALUE)
            }
            val report = reportsRepo.generateReport(admin, today, today, 0L, Long.MAX_VALUE)
            assertEquals(800_000.0, report.billedRevenueSyp)
            assertEquals(500_000.0, report.actualCollectedSyp)
            assertEquals(300_000.0, report.totalDebtsSyp)
            assertEquals(400_000.0, report.netCashFlowSyp)

            // 7. Export PDF, Excel, CSV & Render Printable Page
            val exporter = ClinicExportService()
            val invPdf = exporter.exportInvoicePdf(File(exportDir, "inv.pdf"), billingRepo.getInvoiceById(invoice.id)!!, billingRepo.getInvoiceItems(invoice.id), AppLanguage.AR)
            val repPdf = exporter.exportFinancialReportPdf(File(exportDir, "report.pdf"), report, AppLanguage.AR)
            val repXlsx = exporter.exportFinancialReportExcel(File(exportDir, "report.xlsx"), report, AppLanguage.AR)
            val repCsv = exporter.exportFinancialReportCsv(File(exportDir, "report.csv"), report, AppLanguage.AR)
            assertTrue(invPdf.exists() && invPdf.length() > 500)
            assertTrue(repPdf.exists() && repPdf.length() > 500)
            assertTrue(repXlsx.exists() && repXlsx.length() > 1000)
            assertTrue(repCsv.exists() && repCsv.readText().contains("800000"))

            val printService = ClinicPrintService()
            val printable = printService.buildPrintable(emptyList(), AppLanguage.AR)
            val img = BufferedImage(600, 800, BufferedImage.TYPE_INT_ARGB)
            val pf = java.awt.print.PageFormat()
            assertEquals(java.awt.print.Printable.PAGE_EXISTS, printable.print(img.createGraphics(), pf, 0))

            // 8. Encrypted Backup, Integrity Verification, Wipe DB & Restore
            val backupMgr = BackupManager(dbFile, attachmentsDir, crypto, audit)
            val archive = backupMgr.createBackup(admin, backupDir, "BackupSecret2026", driver)
            val verification = backupMgr.verifyBackup(archive, "BackupSecret2026")
            assertTrue(verification.isValid)
            assertEquals(1, verification.attachmentsCount)

            driver.close()
            dbFile.delete()
            attachmentsDir.deleteRecursively()

            backupMgr.restoreBackup(admin, archive, "BackupSecret2026")
            val restored = DatabaseFactory.openDatabase(dbFile)
            val restoredPatients = PatientRepository(restored.first, crypto, AuditRepository(restored.first), attachmentsDir)
            assertEquals("سارة الأحمد", restoredPatients.getPatientById(patient.id)?.fullName)
            assertEquals(1, restoredPatients.getAttachmentsForPatient(patient.id).size)
            restored.second.close()
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}
