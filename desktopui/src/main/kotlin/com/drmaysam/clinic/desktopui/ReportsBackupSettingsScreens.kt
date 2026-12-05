package com.drmaysam.clinic.desktopui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drmaysam.clinic.core.AppLanguage
import com.drmaysam.clinic.core.ClinicFormatter
import com.drmaysam.clinic.core.CurrencyCode
import com.drmaysam.clinic.reports.MonthlyComparisonPoint
import com.drmaysam.clinic.reports.ReportPeriod
import java.io.File
import javax.swing.JFileChooser

@Composable
fun ReportsScreen(store: ClinicDesktopStore) {
    val isAr = store.settings.language == AppLanguage.AR
    val report = store.financialReport

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        LuxurySectionCard(
            title = if (isAr) "التقارير المالية والسريرية (بيانات SQLite حقيقية)" else "Financial & Clinical Reports (Live SQLite)",
            trailing = {
                if (report != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            store.printService.printFinancialReport(report, store.settings.language)
                        }) { Text(if (isAr) "طباعة" else "Print", fontSize = 12.sp) }
                        OutlinedButton(onClick = {
                            val chooser = JFileChooser().apply { selectedFile = File("DR_MAYSAM_Report.pdf") }
                            if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
                                store.exportService.exportFinancialReportPdf(chooser.selectedFile, report, store.settings.language)
                                store.showToast(if (isAr) "تم تصدير التقرير PDF بنجاح" else "PDF Exported")
                            }
                        }) { Text("PDF", fontSize = 12.sp) }
                        OutlinedButton(onClick = {
                            val chooser = JFileChooser().apply { selectedFile = File("DR_MAYSAM_Report.xlsx") }
                            if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
                                store.exportService.exportFinancialReportExcel(chooser.selectedFile, report, store.settings.language)
                                store.showToast(if (isAr) "تم تصدير ملف Excel بنجاح" else "Excel Exported")
                            }
                        }) { Text("Excel", fontSize = 12.sp) }
                        OutlinedButton(onClick = {
                            val chooser = JFileChooser().apply { selectedFile = File("DR_MAYSAM_Report.csv") }
                            if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
                                store.exportService.exportFinancialReportCsv(chooser.selectedFile, report, store.settings.language)
                                store.showToast(if (isAr) "تم تصدير CSV بنجاح" else "CSV Exported")
                            }
                        }) { Text("CSV", fontSize = 12.sp) }
                    }
                }
            }
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ReportPeriod.entries.forEach { p ->
                    val active = store.reportPeriod == p
                    OutlinedButton(
                        onClick = {
                            store.reportPeriod = p
                            store.refreshFinancialReport()
                        },
                        border = BorderStroke(if (active) 2.dp else 1.dp, if (active) ClinicColors.ChampagneGold else ClinicColors.BorderHairline)
                    ) {
                        Text(if (isAr) p.titleAr else p.titleEn, fontSize = 12.sp)
                    }
                }
            }
            if (store.reportPeriod == ReportPeriod.CUSTOM) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(store.reportStartDate, { store.reportStartDate = it }, label = { Text("YYYY-MM-DD") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(store.reportEndDate, { store.reportEndDate = it }, label = { Text("YYYY-MM-DD") }, modifier = Modifier.weight(1f))
                    Button(
                        onClick = { store.refreshFinancialReport() },
                        colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                    ) { Text(if (isAr) "تحديث" else "Apply") }
                }
            }
        }

        if (report != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatChip(if (isAr) "الإيرادات المفوترة" else "Billed Revenue", ClinicFormatter.formatMoney(report.billedRevenueSyp, CurrencyCode.SYP, store.settings.language), Modifier.weight(1f))
                StatChip(if (isAr) "التحصيل الفعلي" else "Collected", ClinicFormatter.formatMoney(report.actualCollectedSyp, CurrencyCode.SYP, store.settings.language), Modifier.weight(1f))
                StatChip(if (isAr) "الديون" else "Debts", ClinicFormatter.formatMoney(report.totalDebtsSyp, CurrencyCode.SYP, store.settings.language), Modifier.weight(1f))
                StatChip(if (isAr) "المصاريف" else "Expenses", ClinicFormatter.formatMoney(report.totalExpensesSyp, CurrencyCode.SYP, store.settings.language), Modifier.weight(1f))
                StatChip(if (isAr) "صافي التدفق النقدي" else "Net Cash Flow", ClinicFormatter.formatMoney(report.netCashFlowSyp, CurrencyCode.SYP, store.settings.language), Modifier.weight(1f))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                LuxurySectionCard(
                    title = if (isAr) "مقارنة الأشهر (الإيرادات / التحصيل / المصاريف)" else "Monthly Comparison Chart",
                    modifier = Modifier.weight(1.3f)
                ) {
                    MonthlyBarChart(report.monthlySeries, isAr)
                }

                LuxurySectionCard(
                    title = if (isAr) "الخدمات الأكثر طلباً" else "Top Requested Services",
                    modifier = Modifier.weight(1f)
                ) {
                    if (report.topServices.isEmpty()) {
                        Text(if (isAr) "لا توجد بيانات خدمات في هذه الفترة." else "No service data in period.", color = ClinicColors.MutedTaupe)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            report.topServices.forEach { ts ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${if (isAr) ts.serviceNameAr else ts.serviceNameEn} (${ts.count})")
                                    Text(ClinicFormatter.formatMoney(ts.revenueSyp, CurrencyCode.SYP, store.settings.language), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyBarChart(points: List<MonthlyComparisonPoint>, isAr: Boolean) {
    val maxVal = points.maxOfOrNull { maxOf(it.revenueSyp, it.collectedSyp, it.expensesSyp) }?.coerceAtLeast(1.0) ?: 1.0
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LegendDot(ClinicColors.ChampagneGold, if (isAr) "الإيرادات" else "Revenue")
            LegendDot(ClinicColors.ClinicalSage, if (isAr) "التحصيل" else "Collected")
            LegendDot(ClinicColors.ClinicalCrimson, if (isAr) "المصاريف" else "Expenses")
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(190.dp)) {
            val count = points.size.coerceAtLeast(1)
            val groupW = size.width / count
            val barW = (groupW * 0.22f).coerceAtLeast(8f)
            val chartH = size.height - 20f

            points.forEachIndexed { idx, pt ->
                val x0 = idx * groupW + groupW * 0.14f
                val hRev = ((pt.revenueSyp / maxVal) * chartH).toFloat()
                val hCol = ((pt.collectedSyp / maxVal) * chartH).toFloat()
                val hExp = ((pt.expensesSyp / maxVal) * chartH).toFloat()

                drawRect(ClinicColors.ChampagneGold, topLeft = Offset(x0, chartH - hRev), size = Size(barW, hRev))
                drawRect(ClinicColors.ClinicalSage, topLeft = Offset(x0 + barW + 4f, chartH - hCol), size = Size(barW, hCol))
                drawRect(ClinicColors.ClinicalCrimson, topLeft = Offset(x0 + (barW + 4f) * 2, chartH - hExp), size = Size(barW, hExp))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            points.forEach { Text(it.yearMonth, fontSize = 11.sp, color = ClinicColors.MutedTaupe) }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(color = color, shape = RoundedCornerShape(4.dp), modifier = Modifier.width(12.dp).height(12.dp)) {}
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 11.sp)
    }
}

@Composable
private fun StatChip(title: String, value: String, modifier: Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(10.dp), color = ClinicColors.Ivory, border = BorderStroke(1.dp, ClinicColors.BorderHairline)) {
        Column(Modifier.padding(12.dp)) {
            Text(title, fontSize = 11.sp, color = ClinicColors.MutedTaupe)
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun BackupScreen(store: ClinicDesktopStore) {
    val isAr = store.settings.language == AppLanguage.AR
    var backupDirPath by remember { mutableStateOf(store.settings.backupDirectory) }
    var backupPassword by remember { mutableStateOf("") }
    var verificationInfo by remember { mutableStateOf<String?>(null) }
    val drives = remember { store.backupManager.detectUsbAndLocalDrives() }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LuxurySectionCard(title = if (isAr) "النسخ الاحتياطي المشفر المحلي وإلى USB" else "Local & USB Encrypted Backup") {
            OutlinedTextField(
                value = backupDirPath,
                onValueChange = { backupDirPath = it },
                label = { Text(if (isAr) "مجلد حفظ النسخ الاحتياطية" else "Backup Folder") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val chooser = JFileChooser().apply { fileSelectionMode = JFileChooser.DIRECTORIES_ONLY }
                    if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                        backupDirPath = chooser.selectedFile.absolutePath
                    }
                }) { Text(if (isAr) "اختيار مجلد" else "Choose Folder") }
                drives.forEach { d ->
                    OutlinedButton(onClick = {
                        backupDirPath = File(d, "DR_MAYSAM_Backups").absolutePath
                    }) { Text("USB / ${d.absolutePath}") }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = backupPassword,
                onValueChange = { backupPassword = it },
                label = { Text(if (isAr) "كلمة مرور تشفير النسخة الاحتياطية (AES-256)" else "Backup Encryption Password") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { store.createEncryptedBackup(File(backupDirPath), backupPassword) },
                    colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                ) {
                    Text(if (isAr) "إنشاء نسخة احتياطية مشفرة (مع الصور والمرفقات)" else "Create Encrypted Backup")
                }
                OutlinedButton(onClick = {
                    val chooser = JFileChooser(File(backupDirPath))
                    if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                        val res = store.verifyBackupFile(chooser.selectedFile, backupPassword)
                        verificationInfo = res?.summaryMessageAr
                    }
                }) {
                    Text(if (isAr) "فحص سلامة نسخة قبل الاستعادة" else "Verify Integrity")
                }
                OutlinedButton(onClick = {
                    val chooser = JFileChooser(File(backupDirPath))
                    if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                        store.restoreEncryptedBackup(chooser.selectedFile, backupPassword)
                    }
                }) {
                    Text(if (isAr) "استعادة نسخة احتياطية" else "Restore Backup", color = ClinicColors.ClinicalCrimson)
                }
            }
            verificationInfo?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, color = ClinicColors.ClinicalSage, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun SettingsScreen(store: ClinicDesktopStore) {
    val isAr = store.settings.language == AppLanguage.AR
    var rateStr by remember(store.settings) { mutableStateOf(store.settings.exchangeRateSypPerUsd.toLong().toString()) }
    var examFeeStr by remember(store.settings) { mutableStateOf(store.settings.examFeeSyp.toLong().toString()) }
    var consFeeStr by remember(store.settings) { mutableStateOf(store.settings.consultationFeeSyp.toLong().toString()) }
    var lockMinStr by remember(store.settings) { mutableStateOf(store.settings.autoLockMinutes.toString()) }
    var secFinancial by remember(store.settings) { mutableStateOf(store.settings.secretaryCanViewSensitiveReports) }
    var newAdminPin by remember { mutableStateOf("") }
    var newSecPin by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LuxurySectionCard(title = if (isAr) "إعدادات العيادة والتسعيرة وسعر الصرف" else "Clinic Settings & Exchange Rate") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(rateStr, { rateStr = it }, label = { Text(if (isAr) "سعر صرف الدولار (ل.س)" else "USD -> SYP Rate") }, modifier = Modifier.weight(1f))
                OutlinedTextField(examFeeStr, { examFeeStr = it }, label = { Text(if (isAr) "أجرة الكشفية (ل.س)" else "Exam Fee (SYP)") }, modifier = Modifier.weight(1f))
                OutlinedTextField(consFeeStr, { consFeeStr = it }, label = { Text(if (isAr) "أجرة المعاينة (ل.س)" else "Checkup Fee (SYP)") }, modifier = Modifier.weight(1f))
                OutlinedTextField(lockMinStr, { if (it.all(Char::isDigit)) lockMinStr = it }, label = { Text(if (isAr) "القفل التلقائي (دقائق)" else "Auto-Lock (min)") }, modifier = Modifier.weight(0.8f))
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = secFinancial, onCheckedChange = { secFinancial = it })
                Text(if (isAr) "السماح لحساب السكرتيرة بالاطلاع على التقارير المالية الحساسة والفواتير" else "Allow Secretary to view sensitive financial reports")
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    store.updateSettings(
                        store.settings.copy(
                            exchangeRateSypPerUsd = rateStr.toDoubleOrNull() ?: store.settings.exchangeRateSypPerUsd,
                            examFeeSyp = examFeeStr.toDoubleOrNull() ?: store.settings.examFeeSyp,
                            consultationFeeSyp = consFeeStr.toDoubleOrNull() ?: store.settings.consultationFeeSyp,
                            autoLockMinutes = lockMinStr.toIntOrNull() ?: 10,
                            secretaryCanViewSensitiveReports = secFinancial
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
            ) {
                Text(if (isAr) "حفظ الإعدادات" else "Save Settings")
            }
        }

        LuxurySectionCard(title = if (isAr) "تحديث رموز PIN للمستخدمين" else "Update User PIN Codes") {
            val admin = store.usersList.firstOrNull { it.role.name == "ADMIN" }
            val sec = store.usersList.firstOrNull { it.role.name == "SECRETARY" }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(newAdminPin, { if (it.all(Char::isDigit) && it.length <= 8) newAdminPin = it }, label = { Text(if (isAr) "PIN جديد للطبيبة" else "New Admin PIN") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.weight(1f))
                Button(onClick = { if (admin != null) { store.changePin(admin.id, newAdminPin); newAdminPin = "" } }, colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)) {
                    Text(if (isAr) "تغيير" else "Update")
                }
                OutlinedTextField(newSecPin, { if (it.all(Char::isDigit) && it.length <= 8) newSecPin = it }, label = { Text(if (isAr) "PIN جديد للسكرتيرة" else "New Secretary PIN") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.weight(1f))
                Button(onClick = { if (sec != null) { store.changePin(sec.id, newSecPin); newSecPin = "" } }, colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)) {
                    Text(if (isAr) "تغيير" else "Update")
                }
            }
        }

        LuxurySectionCard(title = if (isAr) "سجل التدقيق الأمني (Audit Log)" else "Security Audit Log") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                store.auditLogs.take(40).forEach { log ->
                    HorizontalDivider(color = ClinicColors.BorderHairline)
                    Text("${ClinicFormatter.formatTimestamp(log.createdAt)} | [${log.username}] ${log.action} (${log.entityType}) — ${log.details}", fontSize = 12.sp)
                }
            }
        }
    }
}
