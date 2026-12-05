package com.drmaysam.clinic.export

import com.drmaysam.clinic.core.AppLanguage
import com.drmaysam.clinic.core.ClinicException
import com.drmaysam.clinic.core.ClinicFormatter
import com.drmaysam.clinic.core.CurrencyCode
import com.drmaysam.clinic.core.Invoice
import com.drmaysam.clinic.core.InvoiceItem
import com.drmaysam.clinic.core.PatientAccountLedger
import com.drmaysam.clinic.reports.ClinicFinancialReport
import com.ibm.icu.text.ArabicShaping
import com.ibm.icu.text.Bidi
import com.lowagie.text.Document
import com.lowagie.text.Element
import com.lowagie.text.Font
import com.lowagie.text.PageSize
import com.lowagie.text.Paragraph
import com.lowagie.text.Phrase
import com.lowagie.text.pdf.BaseFont
import com.lowagie.text.pdf.PdfPCell
import com.lowagie.text.pdf.PdfPTable
import com.lowagie.text.pdf.PdfWriter
import org.apache.poi.ss.usermodel.FillPatternType
import org.apache.poi.ss.usermodel.HorizontalAlignment
import org.apache.poi.xssf.usermodel.XSSFColor
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.awt.Color
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets

class ClinicExportService {
    private val goldColor = Color(197, 160, 89)
    private val ivoryColor = Color(244, 239, 230)
    private val darkText = Color(35, 32, 29)

        private fun shapeArabicIfNeeded(text: String): String {
        return try {
            val shaper = ArabicShaping(
                ArabicShaping.LETTERS_SHAPE or
                    ArabicShaping.LENGTH_GROW_SHRINK
            )
            val shaped = shaper.shape(text)
            val bidi = Bidi(
                shaped,
                Bidi.DIRECTION_DEFAULT_RIGHT_TO_LEFT
            )
            bidi.writeReordered(Bidi.DO_MIRRORING.toInt())
        } catch (_: Exception) {
            text
        }
    }

    private fun shapeArabicForCell(text: String): String {
        return shapeArabicIfNeeded(text)
    }

    private fun resolvePdfBaseFont(): BaseFont {
        val candidates = listOf(
            "C:/Windows/Fonts/tahoma.ttf",
            "C:/Windows/Fonts/arial.ttf",
            "C:/Windows/Fonts/segoeui.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
        )
        for (path in candidates) {
            val file = File(path)
            if (file.exists()) {
                return BaseFont.createFont(file.absolutePath, BaseFont.IDENTITY_H, BaseFont.EMBEDDED)
            }
        }
        return BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED)
    }

    fun exportInvoicePdf(
        outputFile: File,
        invoice: Invoice,
        items: List<InvoiceItem>,
        lang: AppLanguage
    ): File {
        outputFile.parentFile?.mkdirs()
        return try {
            val baseFont = resolvePdfBaseFont()
            val titleFont = Font(baseFont, 18f, Font.BOLD, goldColor)
            val headerFont = Font(baseFont, 12f, Font.BOLD, darkText)
            val bodyFont = Font(baseFont, 10.5f, Font.NORMAL, darkText)
            val isAr = lang == AppLanguage.AR

            val doc = Document(PageSize.A4, 36f, 36f, 36f, 36f)
            PdfWriter.getInstance(doc, FileOutputStream(outputFile))
            doc.open()

            val brand = Paragraph("DR. MAYSAM — Dental Clinic", titleFont).apply {
                alignment = Element.ALIGN_CENTER
            }
            doc.add(brand)

            val sub = Paragraph(
                shapeArabicIfNeeded(if (isAr) "عيادة د. ميسم ماهر حج حمدو لطب الأسنان" else "Dr. Maysam Maher Haj Hamdo"),
                headerFont
            ).apply {
                alignment = Element.ALIGN_CENTER
                spacingAfter = 14f
            }
            doc.add(sub)

            val meta = Paragraph(
                shapeArabicIfNeeded(
                    if (isAr) {
                        "فاتورة رقم: ${invoice.invoiceNumber}   |   المريض: ${invoice.patientName}   |   التاريخ: ${ClinicFormatter.formatTimestamp(invoice.issuedAt)}"
                    } else {
                        "Invoice: ${invoice.invoiceNumber} | Patient: ${invoice.patientName} | Date: ${ClinicFormatter.formatTimestamp(invoice.issuedAt)}"
                    }
                ),
                bodyFont
            ).apply {
                alignment = if (isAr) Element.ALIGN_RIGHT else Element.ALIGN_LEFT
                spacingAfter = 12f
            }
            doc.add(meta)

            val table = PdfPTable(4).apply {
                widthPercentage = 100f
                runDirection = if (isAr) PdfWriter.RUN_DIRECTION_RTL else PdfWriter.RUN_DIRECTION_LTR
            }
            val headers = if (isAr) listOf("الخدمة", "الكمية", "السعر", "الإجمالي") else listOf("Service", "Qty", "Unit Price", "Total")
            headers.forEach { h ->
                val cell = PdfPCell(Phrase(shapeArabicForCell(h), headerFont)).apply {
                    backgroundColor = ivoryColor
                    setPadding(7f)
                }
                table.addCell(cell)
            }
            items.forEach { item ->
                val name = if (isAr) item.serviceNameAr else item.serviceNameEn
                table.addCell(PdfPCell(Phrase(shapeArabicForCell(name), bodyFont)).apply { setPadding(6f) })
                table.addCell(PdfPCell(Phrase(item.quantity.toString(), bodyFont)).apply { setPadding(6f) })
                table.addCell(PdfPCell(Phrase(ClinicFormatter.formatMoney(item.unitPrice, invoice.currency, lang), bodyFont)).apply { setPadding(6f) })
                table.addCell(PdfPCell(Phrase(ClinicFormatter.formatMoney(item.totalPrice, invoice.currency, lang), bodyFont)).apply { setPadding(6f) })
            }
            doc.add(table)

            val totals = Paragraph(
                shapeArabicIfNeeded(
                    if (isAr) {
                        "\nالإجمالي: ${ClinicFormatter.formatMoney(invoice.totalAmount, invoice.currency, lang)}   |   المدفوع: ${ClinicFormatter.formatMoney(invoice.paidAmount, invoice.currency, lang)}   |   المتبقي: ${ClinicFormatter.formatMoney(invoice.remainingAmount, invoice.currency, lang)}"
                    } else {
                        "\nTotal: ${ClinicFormatter.formatMoney(invoice.totalAmount, invoice.currency, lang)} | Paid: ${ClinicFormatter.formatMoney(invoice.paidAmount, invoice.currency, lang)} | Remaining: ${ClinicFormatter.formatMoney(invoice.remainingAmount, invoice.currency, lang)}"
                    }
                ),
                headerFont
            ).apply {
                alignment = if (isAr) Element.ALIGN_RIGHT else Element.ALIGN_LEFT
                spacingBefore = 12f
            }
            doc.add(totals)
            doc.close()
            outputFile
        } catch (e: Exception) {
            throw ClinicException.ExportError("PDF export failed: ${e.message}", "فشل تصدير ملف PDF: ${e.message}", e)
        }
    }

    fun exportFinancialReportPdf(outputFile: File, report: ClinicFinancialReport, lang: AppLanguage): File {
        outputFile.parentFile?.mkdirs()
        return try {
            val baseFont = resolvePdfBaseFont()
            val titleFont = Font(baseFont, 16f, Font.BOLD, goldColor)
            val headerFont = Font(baseFont, 11.5f, Font.BOLD, darkText)
            val bodyFont = Font(baseFont, 10.5f, Font.NORMAL, darkText)
            val isAr = lang == AppLanguage.AR

            val doc = Document(PageSize.A4, 36f, 36f, 36f, 36f)
            PdfWriter.getInstance(doc, FileOutputStream(outputFile))
            doc.open()

            doc.add(Paragraph("DR. MAYSAM — Financial & Clinical Report", titleFont).apply {
                alignment = Element.ALIGN_CENTER
                spacingAfter = 8f
            })
            doc.add(Paragraph("${report.startDate} -> ${report.endDate}", bodyFont).apply {
                alignment = Element.ALIGN_CENTER
                spacingAfter = 14f
            })

            val table = PdfPTable(2).apply {
                widthPercentage = 100f
                runDirection = if (isAr) PdfWriter.RUN_DIRECTION_RTL else PdfWriter.RUN_DIRECTION_LTR
            }
            val rows = listOf(
                (if (isAr) "إجمالي المرضى النشطين" else "Active Patients") to report.totalPatientsInPeriod.toString(),
                (if (isAr) "المرضى الجدد" else "New Patients") to report.newPatientsInPeriod.toString(),
                (if (isAr) "عدد الزيارات" else "Visits") to report.totalVisitsInPeriod.toString(),
                (if (isAr) "عدد المواعيد" else "Appointments") to report.totalAppointmentsInPeriod.toString(),
                (if (isAr) "الإيرادات المفوترة" else "Billed Revenue") to ClinicFormatter.formatMoney(report.billedRevenueSyp, CurrencyCode.SYP, lang),
                (if (isAr) "التحصيل الفعلي" else "Actual Collected") to ClinicFormatter.formatMoney(report.actualCollectedSyp, CurrencyCode.SYP, lang),
                (if (isAr) "إجمالي الديون" else "Total Debts") to ClinicFormatter.formatMoney(report.totalDebtsSyp, CurrencyCode.SYP, lang),
                (if (isAr) "المصاريف" else "Expenses") to ClinicFormatter.formatMoney(report.totalExpensesSyp, CurrencyCode.SYP, lang),
                (if (isAr) "صافي التدفق النقدي" else "Net Cash Flow") to ClinicFormatter.formatMoney(report.netCashFlowSyp, CurrencyCode.SYP, lang)
            )
            rows.forEach { (k, v) ->
                table.addCell(PdfPCell(Phrase(shapeArabicForCell(k), headerFont)).apply {
                    backgroundColor = ivoryColor
                    setPadding(7f)
                })
                table.addCell(PdfPCell(Phrase(shapeArabicForCell(v), bodyFont)).apply { setPadding(7f) })
            }
            doc.add(table)
            doc.close()
            outputFile
        } catch (e: Exception) {
            throw ClinicException.ExportError("Report PDF export failed: ${e.message}", "فشل تصدير تقرير PDF: ${e.message}", e)
        }
    }

    fun exportPatientStatementPdf(outputFile: File, ledger: PatientAccountLedger, lang: AppLanguage): File {
        outputFile.parentFile?.mkdirs()
        return try {
            val baseFont = resolvePdfBaseFont()
            val titleFont = Font(baseFont, 16f, Font.BOLD, goldColor)
            val bodyFont = Font(baseFont, 10.5f, Font.NORMAL, darkText)
            val isAr = lang == AppLanguage.AR

            val doc = Document(PageSize.A4, 36f, 36f, 36f, 36f)
            PdfWriter.getInstance(doc, FileOutputStream(outputFile))
            doc.open()
            doc.add(Paragraph("DR. MAYSAM — ${ledger.patient.fileNumber}", titleFont).apply {
                alignment = Element.ALIGN_CENTER
                spacingAfter = 10f
            })
            doc.add(Paragraph(shapeArabicIfNeeded(ledger.patient.fullName), bodyFont))
            doc.add(
                Paragraph(
                    shapeArabicIfNeeded(
                        if (isAr) "إجمالي العلاجات: ${ClinicFormatter.formatMoney(ledger.totalTreatmentsSyp, CurrencyCode.SYP, lang)} | المدفوع: ${ClinicFormatter.formatMoney(ledger.totalPaidSyp, CurrencyCode.SYP, lang)} | الديون: ${ClinicFormatter.formatMoney(ledger.totalDebtSyp, CurrencyCode.SYP, lang)}"
                        else "Treatments: ${ledger.totalTreatmentsSyp} | Paid: ${ledger.totalPaidSyp} | Debt: ${ledger.totalDebtSyp}"
                    ),
                    bodyFont
                )
            )
            doc.close()
            outputFile
        } catch (e: Exception) {
            throw ClinicException.ExportError("Statement PDF failed: ${e.message}", "فشل تصدير كشف الحساب PDF", e)
        }
    }

    fun exportFinancialReportExcel(outputFile: File, report: ClinicFinancialReport, lang: AppLanguage): File {
        outputFile.parentFile?.mkdirs()
        return try {
            val isAr = lang == AppLanguage.AR
            XSSFWorkbook().use { wb ->
                val summarySheet = wb.createSheet(if (isAr) "الملخص المالي" else "Financial Summary").apply {
                    isRightToLeft = isAr
                }
                val headerStyle = wb.createCellStyle().apply {
                    setFillForegroundColor(XSSFColor(byteArrayOf(197.toByte(), 160.toByte(), 89.toByte()), null))
                    fillPattern = FillPatternType.SOLID_FOREGROUND
                    alignment = HorizontalAlignment.CENTER
                }
                val headerFont = wb.createFont().apply {
                    bold = true
                }
                headerStyle.setFont(headerFont)

                val hRow = summarySheet.createRow(0)
                hRow.createCell(0).apply {
                    setCellValue(if (isAr) "المؤشر" else "Metric")
                    cellStyle = headerStyle
                }
                hRow.createCell(1).apply {
                    setCellValue(if (isAr) "القيمة" else "Value")
                    cellStyle = headerStyle
                }

                val metrics = listOf(
                    (if (isAr) "الفترة" else "Period") to "${report.startDate} -> ${report.endDate}",
                    (if (isAr) "المرضى النشطون" else "Active Patients") to report.totalPatientsInPeriod.toString(),
                    (if (isAr) "المرضى الجدد" else "New Patients") to report.newPatientsInPeriod.toString(),
                    (if (isAr) "الزيارات" else "Visits") to report.totalVisitsInPeriod.toString(),
                    (if (isAr) "المواعيد" else "Appointments") to report.totalAppointmentsInPeriod.toString(),
                    (if (isAr) "الإيرادات المفوترة (ل.س)" else "Billed Revenue (SYP)") to report.billedRevenueSyp.toString(),
                    (if (isAr) "التحصيل الفعلي (ل.س)" else "Collected (SYP)") to report.actualCollectedSyp.toString(),
                    (if (isAr) "إجمالي الديون (ل.س)" else "Total Debts (SYP)") to report.totalDebtsSyp.toString(),
                    (if (isAr) "المصاريف (ل.س)" else "Expenses (SYP)") to report.totalExpensesSyp.toString(),
                    (if (isAr) "صافي التدفق النقدي (ل.س)" else "Net Cash Flow (SYP)") to report.netCashFlowSyp.toString()
                )
                metrics.forEachIndexed { idx, (label, value) ->
                    val r = summarySheet.createRow(idx + 1)
                    r.createCell(0).setCellValue(label)
                    r.createCell(1).setCellValue(value)
                }
                summarySheet.setColumnWidth(0, 9000)
                summarySheet.setColumnWidth(1, 7000)

                val monthlySheet = wb.createSheet(if (isAr) "مقارنة الأشهر" else "Monthly Comparison").apply {
                    isRightToLeft = isAr
                }
                val mh = monthlySheet.createRow(0)
                listOf(
                    if (isAr) "الشهر" else "Month",
                    if (isAr) "الإيرادات" else "Revenue",
                    if (isAr) "التحصيل" else "Collected",
                    if (isAr) "المصاريف" else "Expenses"
                ).forEachIndexed { cIdx, title ->
                    mh.createCell(cIdx).apply {
                        setCellValue(title)
                        cellStyle = headerStyle
                    }
                }
                report.monthlySeries.forEachIndexed { idx, pt ->
                    val r = monthlySheet.createRow(idx + 1)
                    r.createCell(0).setCellValue(pt.yearMonth)
                    r.createCell(1).setCellValue(pt.revenueSyp)
                    r.createCell(2).setCellValue(pt.collectedSyp)
                    r.createCell(3).setCellValue(pt.expensesSyp)
                }

                FileOutputStream(outputFile).use { wb.write(it) }
            }
            outputFile
        } catch (e: Exception) {
            throw ClinicException.ExportError("Excel export failed: ${e.message}", "فشل تصدير ملف Excel: ${e.message}", e)
        }
    }

    fun exportFinancialReportCsv(outputFile: File, report: ClinicFinancialReport, lang: AppLanguage): File {
        outputFile.parentFile?.mkdirs()
        return try {
            val isAr = lang == AppLanguage.AR
            val sb = StringBuilder()
            sb.append('\uFEFF') // UTF-8 BOM for Microsoft Excel Arabic support
            sb.append(if (isAr) "المؤشر,القيمة\n" else "Metric,Value\n")
            sb.append("${if (isAr) "الفترة" else "Period"},\"${report.startDate} -> ${report.endDate}\"\n")
            sb.append("${if (isAr) "المرضى الجدد" else "New Patients"},${report.newPatientsInPeriod}\n")
            sb.append("${if (isAr) "الزيارات" else "Visits"},${report.totalVisitsInPeriod}\n")
            sb.append("${if (isAr) "المواعيد" else "Appointments"},${report.totalAppointmentsInPeriod}\n")
            sb.append("${if (isAr) "الإيرادات المفوترة" else "Billed Revenue"},${report.billedRevenueSyp}\n")
            sb.append("${if (isAr) "التحصيل الفعلي" else "Collected"},${report.actualCollectedSyp}\n")
            sb.append("${if (isAr) "الديون" else "Debts"},${report.totalDebtsSyp}\n")
            sb.append("${if (isAr) "المصاريف" else "Expenses"},${report.totalExpensesSyp}\n")
            sb.append("${if (isAr) "صافي التدفق النقدي" else "Net Cash Flow"},${report.netCashFlowSyp}\n")
            outputFile.writeText(sb.toString(), StandardCharsets.UTF_8)
            outputFile
        } catch (e: Exception) {
            throw ClinicException.ExportError("CSV export failed: ${e.message}", "فشل تصدير CSV: ${e.message}", e)
        }
    }
}
