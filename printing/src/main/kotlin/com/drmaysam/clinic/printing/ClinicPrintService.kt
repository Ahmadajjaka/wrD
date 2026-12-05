package com.drmaysam.clinic.printing

import com.drmaysam.clinic.core.AppLanguage
import com.drmaysam.clinic.core.Appointment
import com.drmaysam.clinic.core.ClinicException
import com.drmaysam.clinic.core.ClinicFormatter
import com.drmaysam.clinic.core.CurrencyCode
import com.drmaysam.clinic.core.Invoice
import com.drmaysam.clinic.core.InvoiceItem
import com.drmaysam.clinic.core.MedicalHistory
import com.drmaysam.clinic.core.Patient
import com.drmaysam.clinic.core.PatientAccountLedger
import com.drmaysam.clinic.core.Payment
import com.drmaysam.clinic.core.Visit
import com.drmaysam.clinic.reports.ClinicFinancialReport
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.geom.Path2D
import java.awt.print.PageFormat
import java.awt.print.Printable
import java.awt.print.PrinterJob
import javax.print.PrintServiceLookup

data class PrintableLine(
    val leftText: String,
    val rightText: String = "",
    val isBold: Boolean = false,
    val isHeader: Boolean = false
)

class ClinicPrintService {
    fun listAvailablePrinters(): List<String> {
        return PrintServiceLookup.lookupPrintServices(null, null).map { it.name }
    }

    fun printInvoice(
        invoice: Invoice,
        items: List<InvoiceItem>,
        lang: AppLanguage,
        showDialog: Boolean = true
    ): Boolean {
        val lines = mutableListOf<PrintableLine>()
        val isAr = lang == AppLanguage.AR
        lines += PrintableLine(
            leftText = if (isAr) "فاتورة علاجية رقم: ${invoice.invoiceNumber}" else "Invoice #: ${invoice.invoiceNumber}",
            rightText = ClinicFormatter.formatTimestamp(invoice.issuedAt),
            isBold = true,
            isHeader = true
        )
        lines += PrintableLine(
            leftText = if (isAr) "اسم المريض: ${invoice.patientName}" else "Patient: ${invoice.patientName}",
            rightText = if (isAr) "العملة: ${invoice.currency.name}" else "Currency: ${invoice.currency.name}",
            isBold = true
        )
        lines += PrintableLine("------------------------------------------------------------")
        items.forEach { item ->
            val name = if (isAr) item.serviceNameAr else item.serviceNameEn
            lines += PrintableLine(
                leftText = "$name × ${item.quantity}",
                rightText = ClinicFormatter.formatMoney(item.totalPrice, invoice.currency, lang)
            )
        }
        lines += PrintableLine("------------------------------------------------------------")
        lines += PrintableLine(
            if (isAr) "المجموع الفرعي:" else "Subtotal:",
            ClinicFormatter.formatMoney(invoice.subtotalAmount, invoice.currency, lang)
        )
        lines += PrintableLine(
            if (isAr) "الخصم:" else "Discount:",
            ClinicFormatter.formatMoney(invoice.discountAmount, invoice.currency, lang)
        )
        lines += PrintableLine(
            if (isAr) "الإجمالي الصافي:" else "Net Total:",
            ClinicFormatter.formatMoney(invoice.totalAmount, invoice.currency, lang),
            isBold = true
        )
        lines += PrintableLine(
            if (isAr) "المدفوع:" else "Paid:",
            ClinicFormatter.formatMoney(invoice.paidAmount, invoice.currency, lang)
        )
        lines += PrintableLine(
            if (isAr) "المتبقي:" else "Remaining Balance:",
            ClinicFormatter.formatMoney(invoice.remainingAmount, invoice.currency, lang),
            isBold = true
        )
        return executePrintJob("DR. MAYSAM - ${invoice.invoiceNumber}", lines, lang, showDialog)
    }

    fun printPaymentReceipt(payment: Payment, patientName: String, invoiceNumber: String, lang: AppLanguage, showDialog: Boolean = true): Boolean {
        val isAr = lang == AppLanguage.AR
        val lines = listOf(
            PrintableLine(
                if (isAr) "إيصال قبض مالي: ${payment.receiptNumber}" else "Payment Receipt: ${payment.receiptNumber}",
                ClinicFormatter.formatTimestamp(payment.paidAt),
                isBold = true,
                isHeader = true
            ),
            PrintableLine(if (isAr) "المريض: $patientName" else "Patient: $patientName"),
            PrintableLine(if (isAr) "عن الفاتورة: $invoiceNumber" else "For Invoice: $invoiceNumber"),
            PrintableLine(
                if (isAr) "المبلغ المقبوض:" else "Amount Received:",
                ClinicFormatter.formatMoney(payment.amount, payment.currency, lang),
                isBold = true
            ),
            PrintableLine(
                if (isAr) "طريقة الدفع:" else "Method:",
                if (isAr) payment.paymentMethod.titleAr else payment.paymentMethod.titleEn
            )
        )
        return executePrintJob("DR. MAYSAM - ${payment.receiptNumber}", lines, lang, showDialog)
    }

    fun printPatientStatement(ledger: PatientAccountLedger, lang: AppLanguage, showDialog: Boolean = true): Boolean {
        val isAr = lang == AppLanguage.AR
        val lines = mutableListOf(
            PrintableLine(
                if (isAr) "كشف حساب مريض: ${ledger.patient.fullName}" else "Account Statement: ${ledger.patient.fullName}",
                ledger.patient.fileNumber,
                isBold = true,
                isHeader = true
            ),
            PrintableLine(
                if (isAr) "إجمالي العلاجات:" else "Total Treatments:",
                ClinicFormatter.formatMoney(ledger.totalTreatmentsSyp, CurrencyCode.SYP, lang)
            ),
            PrintableLine(
                if (isAr) "إجمالي المدفوع:" else "Total Paid:",
                ClinicFormatter.formatMoney(ledger.totalPaidSyp, CurrencyCode.SYP, lang)
            ),
            PrintableLine(
                if (isAr) "إجمالي الديون المتبقية:" else "Total Debt:",
                ClinicFormatter.formatMoney(ledger.totalDebtSyp, CurrencyCode.SYP, lang),
                isBold = true
            ),
            PrintableLine("------------------------------------------------------------")
        )
        ledger.invoices.forEach { inv ->
            lines += PrintableLine(
                "${inv.invoiceNumber} (${ClinicFormatter.formatTimestamp(inv.issuedAt)})",
                "${ClinicFormatter.formatMoney(inv.totalAmount, inv.currency, lang)} | ${if (isAr) "متبقي" else "Rem"}: ${ClinicFormatter.formatMoney(inv.remainingAmount, inv.currency, lang)}"
            )
        }
        return executePrintJob("DR. MAYSAM - Statement ${ledger.patient.fileNumber}", lines, lang, showDialog)
    }

    fun printAppointmentsSchedule(title: String, appointments: List<Appointment>, lang: AppLanguage, showDialog: Boolean = true): Boolean {
        val lines = mutableListOf(
            PrintableLine(title, ClinicFormatter.todayDate(), isBold = true, isHeader = true)
        )
        appointments.forEach { ap ->
            val st = if (lang == AppLanguage.AR) ap.status.titleAr else ap.status.titleEn
            lines += PrintableLine(
                "${ap.appointmentDate} ${ap.startTime}-${ap.endTime} | ${ap.patientName} (${ap.patientFileNumber})",
                "${ap.serviceName} [$st]"
            )
        }
        return executePrintJob("DR. MAYSAM - Schedule", lines, lang, showDialog)
    }

    fun printFinancialReport(report: ClinicFinancialReport, lang: AppLanguage, showDialog: Boolean = true): Boolean {
        val isAr = lang == AppLanguage.AR
        val lines = mutableListOf(
            PrintableLine(
                if (isAr) "التقرير المالي للعيادة" else "Clinic Financial Report",
                "${report.startDate} -> ${report.endDate}",
                isBold = true,
                isHeader = true
            ),
            PrintableLine(if (isAr) "عدد الزيارات:" else "Visits:", "${report.totalVisitsInPeriod}"),
            PrintableLine(if (isAr) "المواعيد:" else "Appointments:", "${report.totalAppointmentsInPeriod}"),
            PrintableLine(if (isAr) "الإيرادات المفوترة:" else "Billed Revenue:", ClinicFormatter.formatMoney(report.billedRevenueSyp, CurrencyCode.SYP, lang)),
            PrintableLine(if (isAr) "التحصيل الفعلي:" else "Collected:", ClinicFormatter.formatMoney(report.actualCollectedSyp, CurrencyCode.SYP, lang)),
            PrintableLine(if (isAr) "الديون:" else "Debts:", ClinicFormatter.formatMoney(report.totalDebtsSyp, CurrencyCode.SYP, lang)),
            PrintableLine(if (isAr) "المصاريف:" else "Expenses:", ClinicFormatter.formatMoney(report.totalExpensesSyp, CurrencyCode.SYP, lang)),
            PrintableLine(if (isAr) "صافي التدفق النقدي:" else "Net Cash Flow:", ClinicFormatter.formatMoney(report.netCashFlowSyp, CurrencyCode.SYP, lang), isBold = true)
        )
        return executePrintJob("DR. MAYSAM - Financial Report", lines, lang, showDialog)
    }

    fun printMedicalRecord(
        patient: Patient,
        history: MedicalHistory?,
        visits: List<Visit>,
        lang: AppLanguage,
        showDialog: Boolean = true
    ): Boolean {
        val isAr = lang == AppLanguage.AR
        val lines = mutableListOf(
            PrintableLine(
                if (isAr) "السجل الطبي: ${patient.fullName}" else "Medical Record: ${patient.fullName}",
                "${patient.fileNumber} | ${patient.phone}",
                isBold = true,
                isHeader = true
            ),
            PrintableLine(if (isAr) "الأمراض المزمنة: ${history?.chronicDiseases.orEmpty()}" else "Chronic: ${history?.chronicDiseases.orEmpty()}"),
            PrintableLine(if (isAr) "الحساسية: ${history?.allergies.orEmpty()}" else "Allergies: ${history?.allergies.orEmpty()}"),
            PrintableLine(if (isAr) "الأدوية: ${history?.medications.orEmpty()}" else "Medications: ${history?.medications.orEmpty()}"),
            PrintableLine("------------------------------------------------------------")
        )
        visits.forEach { v ->
            lines += PrintableLine(
                "${v.visitDateTime} - ${v.reason}",
                v.treatedTeeth,
                isBold = true
            )
            lines += PrintableLine(if (isAr) "التشخيص: ${v.diagnosis} | الإجراء: ${v.medicalProcedure}" else "Dx: ${v.diagnosis} | Proc: ${v.medicalProcedure}")
        }
        return executePrintJob("DR. MAYSAM - Medical Record ${patient.fileNumber}", lines, lang, showDialog)
    }

    fun buildPrintable(lines: List<PrintableLine>, lang: AppLanguage): Printable {
        return Printable { graphics: Graphics, pageFormat: PageFormat, pageIndex: Int ->
            if (pageIndex > 0) return@Printable Printable.NO_SUCH_PAGE
            val g2 = graphics as Graphics2D
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
            g2.translate(pageFormat.imageableX, pageFormat.imageableY)

            val width = pageFormat.imageableWidth.toInt()
            val gold = Color(197, 160, 89)
            val dark = Color(35, 32, 29)
            val ivory = Color(244, 239, 230)

            // Luxury Header Box
            g2.color = ivory
            g2.fillRoundRect(0, 0, width, 68, 12, 12)
            g2.color = gold
            g2.stroke = BasicStroke(1.5f)
            g2.drawRoundRect(0, 0, width, 68, 12, 12)

            // Tooth DM emblem
            val tooth = Path2D.Double().apply {
                moveTo(22.0, 20.0)
                curveTo(16.0, 12.0, 10.0, 20.0, 14.0, 36.0)
                lineTo(17.0, 52.0)
                lineTo(22.0, 40.0)
                lineTo(27.0, 52.0)
                lineTo(30.0, 36.0)
                curveTo(34.0, 20.0, 28.0, 12.0, 22.0, 20.0)
                closePath()
            }
            g2.color = gold
            g2.fill(tooth)

            g2.color = dark
            g2.font = Font("Segoe UI", Font.BOLD, 16)
            g2.drawString("DR. MAYSAM", 46, 28)
            g2.font = Font("Tahoma", Font.PLAIN, 11)
            val subtitle = if (lang == AppLanguage.AR) "عيادة د. ميسم ماهر حج حمدو لطب وجراحة الأسنان" else "Dr. Maysam Maher Haj Hamdo Dental Clinic"
            g2.drawString(subtitle, 46, 48)

            var y = 94
            lines.forEach { line ->
                g2.color = if (line.isHeader) gold else dark
                g2.font = Font("Tahoma", if (line.isBold) Font.BOLD else Font.PLAIN, if (line.isHeader) 12 else 10)
                g2.drawString(line.leftText, 8, y)
                if (line.rightText.isNotBlank()) {
                    val rw = g2.fontMetrics.stringWidth(line.rightText)
                    g2.drawString(line.rightText, (width - rw - 8).coerceAtLeast(180), y)
                }
                y += if (line.isHeader) 22 else 17
            }
            Printable.PAGE_EXISTS
        }
    }

    private fun executePrintJob(jobName: String, lines: List<PrintableLine>, lang: AppLanguage, showDialog: Boolean): Boolean {
        return try {
            val job = PrinterJob.getPrinterJob()
            job.jobName = jobName
            job.setPrintable(buildPrintable(lines, lang))
            if (!showDialog || job.printDialog()) {
                job.print()
                true
            } else {
                false
            }
        } catch (e: Exception) {
            throw ClinicException.PrintError(
                "Windows printing failed: ${e.message}",
                "تعذرت الطباعة المباشرة عبر طابعة Windows: ${e.message}",
                e
            )
        }
    }
}
