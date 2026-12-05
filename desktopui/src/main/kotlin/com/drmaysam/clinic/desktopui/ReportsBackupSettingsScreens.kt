package com.drmaysam.clinic.desktopui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.drmaysam.clinic.core.Permission
import com.drmaysam.clinic.core.UserAccount
import com.drmaysam.clinic.core.UserRole
import com.drmaysam.clinic.reports.MonthlyComparisonPoint
import com.drmaysam.clinic.reports.ReportPeriod
import com.drmaysam.clinic.security.AccessControl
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(store: ClinicDesktopStore) {
    val isAr = store.settings.language == AppLanguage.AR
    var rateStr by remember(store.settings) { mutableStateOf(store.settings.exchangeRateSypPerUsd.toLong().toString()) }
    var examFeeStr by remember(store.settings) { mutableStateOf(store.settings.examFeeSyp.toLong().toString()) }
    var consFeeStr by remember(store.settings) { mutableStateOf(store.settings.consultationFeeSyp.toLong().toString()) }
    var lockMinStr by remember(store.settings) { mutableStateOf(store.settings.autoLockMinutes.toString()) }
    var secFinancial by remember(store.settings) { mutableStateOf(store.settings.secretaryCanViewSensitiveReports) }
    var startupMuted by remember(store.settings) { mutableStateOf(store.settings.startupSoundMuted) }

    val canManageUsers = AccessControl.hasPermission(store.currentUser, Permission.MANAGE_USERS)
    var showAddEmployeeDialog by remember { mutableStateOf(false) }
    var editingEmployee by remember { mutableStateOf<UserAccount?>(null) }
    var resettingSecretUser by remember { mutableStateOf<UserAccount?>(null) }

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = startupMuted, onCheckedChange = { startupMuted = it })
                Text(if (isAr) "كتم موسيقى وصوت شاشة البداية عند تشغيل البرنامج" else "Mute startup splash audio chime")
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
                            secretaryCanViewSensitiveReports = secFinancial,
                            startupSoundMuted = startupMuted
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
            ) {
                Text(if (isAr) "حفظ الإعدادات" else "Save Settings")
            }
        }

        if (canManageUsers) {
            LuxurySectionCard(
                title = if (isAr) "إدارة الموظفين والحسابات والصلاحيات" else "Staff Accounts & Permissions",
                trailing = {
                    Button(
                        onClick = { showAddEmployeeDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "إضافة موظف جديد" else "Add Employee")
                    }
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    store.usersList.forEach { emp ->
                        val effectivePerms = AccessControl.effectivePermissions(emp)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (emp.isActive) ClinicColors.PearlWhite else ClinicColors.Ivory.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, ClinicColors.BorderHairline)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (isAr) emp.displayNameAr else emp.displayNameEn,
                                            fontWeight = FontWeight.Bold,
                                            color = ClinicColors.DeepCharcoal
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (emp.isActive) ClinicColors.ChampagneGoldSoft else ClinicColors.SoftBlush
                                        ) {
                                            Text(
                                                text = if (emp.isActive) (if (isAr) "فعّال" else "Active") else (if (isAr) "معطّل" else "Disabled"),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (emp.isActive) ClinicColors.ChampagneGoldDark else ClinicColors.ClinicalCrimson,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "@${emp.username} • ${if (isAr) emp.role.titleAr else emp.role.titleEn} • ${effectivePerms.size} ${if (isAr) "صلاحية" else "permissions"}",
                                        fontSize = 12.sp,
                                        color = ClinicColors.MutedTaupe
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { resettingSecretUser = emp }) {
                                        Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isAr) "الرقم السري" else "Reset Secret", fontSize = 12.sp)
                                    }
                                    if (emp.role != UserRole.ADMIN) {
                                        OutlinedButton(onClick = { editingEmployee = emp }) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isAr) "تعديل الصلاحيات" else "Edit & Permissions", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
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

    if (showAddEmployeeDialog) {
        EmployeeEditorDialog(
            isAr = isAr,
            existingUser = null,
            onDismiss = { showAddEmployeeDialog = false },
            onSaveNew = { username, nameAr, nameEn, role, secret, perms ->
                if (store.createEmployee(username, nameAr, nameEn, role, secret, perms)) {
                    showAddEmployeeDialog = false
                }
            },
            onSaveEdit = { _, _, _, _, _, _ -> }
        )
    }

    editingEmployee?.let { emp ->
        EmployeeEditorDialog(
            isAr = isAr,
            existingUser = emp,
            onDismiss = { editingEmployee = null },
            onSaveNew = { _, _, _, _, _, _ -> },
            onSaveEdit = { userId, nameAr, nameEn, role, isActive, perms ->
                if (store.updateEmployee(userId, nameAr, nameEn, role, isActive, perms)) {
                    editingEmployee = null
                }
            }
        )
    }

    resettingSecretUser?.let { target ->
        var newSecret by remember(target.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { resettingSecretUser = null },
            title = {
                Text(if (isAr) "تحديث الرقم السري — ${target.displayNameAr}" else "Reset Secret — ${target.displayNameEn}")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (isAr) "أدخلي الرقم السري أو كلمة المرور الجديدة (4 إلى 64 خانة):" else "Enter new secret password (4-64 chars):",
                        fontSize = 13.sp,
                        color = ClinicColors.MutedTaupe
                    )
                    OutlinedTextField(
                        value = newSecret,
                        onValueChange = { if (it.length <= 64) newSecret = it },
                        label = { Text(if (isAr) "الرقم السري الجديد" else "New Secret") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        store.changePin(target.id, newSecret)
                        resettingSecretUser = null
                    },
                    enabled = newSecret.length >= 4,
                    colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                ) { Text(if (isAr) "حفظ" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = { resettingSecretUser = null }) { Text(if (isAr) "إلغاء" else "Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmployeeEditorDialog(
    isAr: Boolean,
    existingUser: UserAccount?,
    onDismiss: () -> Unit,
    onSaveNew: (username: String, nameAr: String, nameEn: String, role: UserRole, secret: String, perms: Set<Permission>) -> Unit,
    onSaveEdit: (userId: String, nameAr: String, nameEn: String, role: UserRole, isActive: Boolean, perms: Set<Permission>) -> Unit
) {
    val isEdit = existingUser != null
    var username by remember { mutableStateOf(existingUser?.username.orEmpty()) }
    var nameAr by remember { mutableStateOf(existingUser?.displayNameAr.orEmpty()) }
    var nameEn by remember { mutableStateOf(existingUser?.displayNameEn.orEmpty()) }
    var role by remember { mutableStateOf(existingUser?.role ?: UserRole.SECRETARY) }
    var isActive by remember { mutableStateOf(existingUser?.isActive ?: true) }
    var secret by remember { mutableStateOf("") }
    var perms by remember {
        mutableStateOf(
            if (existingUser != null) AccessControl.effectivePermissions(existingUser)
            else AccessControl.defaultPermissionsForRole(UserRole.SECRETARY)
        )
    }

    val assignableRoles = listOf(UserRole.ASSISTANT_DOCTOR, UserRole.SECRETARY, UserRole.NURSE, UserRole.ACCOUNTANT)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isEdit) {
                    if (isAr) "تعديل حساب وصلاحيات الموظف" else "Edit Employee & Permissions"
                } else {
                    if (isAr) "إضافة موظف جديد للعيادة" else "Add New Clinic Employee"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.width(520.dp).heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isEdit) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.trim() },
                        label = { Text(if (isAr) "اسم المستخدم (بالإنجليزية بدون مسافات)" else "Username (min 3 chars)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text("@${existingUser!!.username}", fontWeight = FontWeight.Bold, color = ClinicColors.ChampagneGoldDark)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameAr,
                        onValueChange = { nameAr = it },
                        label = { Text(if (isAr) "الاسم بالعربية" else "Name (AR)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = nameEn,
                        onValueChange = { nameEn = it },
                        label = { Text(if (isAr) "الاسم بالإنجليزية" else "Name (EN)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!isEdit) {
                    OutlinedTextField(
                        value = secret,
                        onValueChange = { if (it.length <= 64) secret = it },
                        label = { Text(if (isAr) "الرقم السري (4 أحرف/أرقام فأكثر)" else "Secret Password (4+ chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(if (isAr) "حالة الحساب:" else "Account Active:")
                        Switch(checked = isActive, onCheckedChange = { isActive = it })
                        Text(if (isActive) (if (isAr) "مفعّل" else "Active") else (if (isAr) "معطّل" else "Disabled"))
                    }
                }

                Text(if (isAr) "الدور الوظيفي:" else "Staff Role:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    assignableRoles.forEach { r ->
                        val selected = role == r
                        OutlinedButton(
                            onClick = {
                                role = r
                                perms = AccessControl.defaultPermissionsForRole(r)
                            },
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) ClinicColors.ChampagneGold else ClinicColors.BorderHairline)
                        ) {
                            Text(if (isAr) r.titleAr else r.titleEn, fontSize = 11.sp)
                        }
                    }
                }

                Text(if (isAr) "الصلاحيات التفصيلية:" else "Granular Permissions:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Permission.entries.forEach { perm ->
                        val checked = perm in perms
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.width(245.dp)) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { on ->
                                    perms = if (on) perms + perm else perms - perm
                                }
                            )
                            Text(permissionLabel(perm, isAr), fontSize = 11.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isEdit) {
                        onSaveEdit(existingUser!!.id, nameAr, nameEn, role, isActive, perms)
                    } else {
                        onSaveNew(username, nameAr, nameEn, role, secret, perms)
                    }
                },
                enabled = nameAr.isNotBlank() && (isEdit || (username.length >= 3 && secret.length >= 4)),
                colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
            ) {
                Text(if (isAr) "حفظ" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") }
        }
    )
}

private fun permissionLabel(perm: Permission, isAr: Boolean): String = when (perm) {
    Permission.MANAGE_PATIENTS -> if (isAr) "إدارة المرضى" else "Manage Patients"
    Permission.MANAGE_APPOINTMENTS -> if (isAr) "إدارة المواعيد" else "Manage Appointments"
    Permission.RECORD_ATTENDANCE -> if (isAr) "تسجيل الحضور" else "Record Attendance"
    Permission.VIEW_MEDICAL_RECORDS -> if (isAr) "عرض السجل الطبي" else "View Medical Records"
    Permission.EDIT_MEDICAL_RECORDS -> if (isAr) "تحرير الزيارات الطبية" else "Edit Visits"
    Permission.EDIT_DENTAL_CHART -> if (isAr) "مخطط الأسنان FDI" else "Edit FDI Chart"
    Permission.MANAGE_SERVICES -> if (isAr) "الخدمات والتسعيرة" else "Manage Services"
    Permission.MANAGE_BILLING -> if (isAr) "الفواتير والدفعات" else "Manage Billing"
    Permission.VIEW_SENSITIVE_REPORTS -> if (isAr) "التقارير المالية الحساسة" else "Sensitive Reports"
    Permission.MANAGE_CASH_REGISTER -> if (isAr) "الصندوق والإغلاق" else "Cash Register"
    Permission.MANAGE_EXPENSES -> if (isAr) "إدارة المصاريف" else "Manage Expenses"
    Permission.MANAGE_USERS -> if (isAr) "إدارة الموظفين" else "Manage Staff"
    Permission.MANAGE_BACKUPS -> if (isAr) "النسخ الاحتياطي" else "Manage Backups"
    Permission.MANAGE_SETTINGS -> if (isAr) "إعدادات العيادة" else "Manage Settings"
    Permission.VIEW_AUDIT_LOGS -> if (isAr) "سجل التدقيق الأمني" else "View Audit Logs"
}

