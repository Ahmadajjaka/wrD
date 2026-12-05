package com.drmaysam.clinic.desktopui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drmaysam.clinic.billing.InvoiceLineRequest
import com.drmaysam.clinic.core.AppLanguage
import com.drmaysam.clinic.core.ClinicFormatter
import com.drmaysam.clinic.core.CurrencyCode
import com.drmaysam.clinic.core.DentalService
import com.drmaysam.clinic.core.ExpenseCategory
import com.drmaysam.clinic.core.Invoice
import com.drmaysam.clinic.core.PaymentMethod
import java.io.File
import javax.swing.JFileChooser

@Composable
fun ServicesScreen(store: ClinicDesktopStore) {
    val isAr = store.settings.language == AppLanguage.AR
    var editingService by remember { mutableStateOf<DentalService?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    LuxurySectionCard(
        title = if (isAr) "إدارة الخدمات والأسعار الطبية" else "Dental Services & Pricing",
        trailing = {
            Button(
                onClick = { showCreateDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
            ) {
                Text(if (isAr) "+ إضافة خدمة" else "+ Add Service")
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            store.servicesList.forEach { srv ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ClinicColors.PearlWhite,
                    border = BorderStroke(1.dp, ClinicColors.BorderHairline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(2f)) {
                            Text("${srv.nameAr} / ${srv.nameEn}", fontWeight = FontWeight.Bold)
                            Text("${srv.code}  |  ${srv.durationMinutes} ${if (isAr) "دقيقة" else "min"}", fontSize = 12.sp, color = ClinicColors.MutedTaupe)
                        }
                        Column(modifier = Modifier.weight(1.2f)) {
                            Text(ClinicFormatter.formatMoney(srv.defaultPriceSyp, CurrencyCode.SYP, store.settings.language), fontWeight = FontWeight.Bold)
                            Text(ClinicFormatter.formatMoney(srv.defaultPriceUsd, CurrencyCode.USD, store.settings.language), fontSize = 12.sp, color = ClinicColors.ChampagneGoldDark)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { editingService = srv }) {
                                Text(if (isAr) "تعديل" else "Edit", fontSize = 12.sp)
                            }
                            if (!srv.isExamOrConsultation) {
                                OutlinedButton(onClick = { store.deleteService(srv.id) }) {
                                    Text(if (isAr) "حذف" else "Delete", fontSize = 12.sp, color = ClinicColors.ClinicalCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog || editingService != null) {
        var nameAr by remember(editingService) { mutableStateOf(editingService?.nameAr.orEmpty()) }
        var nameEn by remember(editingService) { mutableStateOf(editingService?.nameEn.orEmpty()) }
        var priceStr by remember(editingService) { mutableStateOf(editingService?.defaultPriceSyp?.toLong()?.toString() ?: "250000") }
        var durStr by remember(editingService) { mutableStateOf(editingService?.durationMinutes?.toString() ?: "30") }
        var isExam by remember(editingService) { mutableStateOf(editingService?.isExamOrConsultation ?: false) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false; editingService = null },
            title = { Text(if (editingService == null) (if (isAr) "إضافة خدمة طبية" else "Add Service") else (if (isAr) "تعديل الخدمة" else "Edit Service")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(nameAr, { nameAr = it }, label = { Text(if (isAr) "اسم الخدمة بالعربية" else "Arabic Name") })
                    OutlinedTextField(nameEn, { nameEn = it }, label = { Text(if (isAr) "اسم الخدمة بالإنجليزية" else "English Name") })
                    OutlinedTextField(priceStr, { priceStr = it }, label = { Text(if (isAr) "السعر الأساسي (ل.س)" else "Base Price (SYP)") })
                    OutlinedTextField(durStr, { if (it.all(Char::isDigit)) durStr = it }, label = { Text(if (isAr) "المدة الافتراضية (دقيقة)" else "Duration (min)") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isExam, onCheckedChange = { isExam = it })
                        Text(if (isAr) "خدمة كشفية / معاينة" else "Exam / Consultation")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        store.addOrUpdateService(
                            existingId = editingService?.id,
                            nameAr = nameAr,
                            nameEn = nameEn,
                            priceSyp = priceStr.toDoubleOrNull() ?: 0.0,
                            durationMinutes = durStr.toIntOrNull() ?: 30,
                            isExam = isExam
                        )
                        showCreateDialog = false
                        editingService = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                ) { Text(if (isAr) "حفظ" else "Save") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCreateDialog = false; editingService = null }) {
                    Text(if (isAr) "إلغاء" else "Cancel")
                }
            }
        )
    }
}

@Composable
fun AccountingScreen(store: ClinicDesktopStore) {
    val isAr = store.settings.language == AppLanguage.AR
    var tab by remember { mutableStateOf(0) }
    val tabs = if (isAr) listOf("الفواتير والدفعات", "الصندوق وإغلاق اليومية", "المصاريف")
    else listOf("Invoices & Payments", "Cash Register & Closing", "Expenses")

    var showCreateInvoice by remember { mutableStateOf(false) }
    var paymentTarget by remember { mutableStateOf<Invoice?>(null) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TabRow(selectedTabIndex = tab, containerColor = ClinicColors.Ivory) {
            tabs.forEachIndexed { idx, label ->
                Tab(selected = tab == idx, onClick = { tab = idx }, text = { Text(label, fontWeight = FontWeight.SemiBold) })
            }
        }

        when (tab) {
            0 -> {
                LuxurySectionCard(
                    title = if (isAr) "سجل الفواتير (${store.invoicesList.size})" else "Invoices Ledger",
                    trailing = {
                        Button(
                            onClick = { showCreateInvoice = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                        ) {
                            Text(if (isAr) "+ فاتورة جديدة" else "+ New Invoice")
                        }
                    }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        store.invoicesList.forEach { inv ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ClinicColors.PearlWhite,
                                border = BorderStroke(1.dp, ClinicColors.BorderHairline)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1.8f)) {
                                        Text("${inv.invoiceNumber} — ${inv.patientName}", fontWeight = FontWeight.Bold)
                                        Text(
                                            "${ClinicFormatter.formatTimestamp(inv.issuedAt)}  |  1 USD = ${inv.exchangeRateSypPerUsd.toInt()} SYP",
                                            fontSize = 11.sp,
                                            color = ClinicColors.MutedTaupe
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1.4f)) {
                                        Text(
                                            "${if (isAr) "الإجمالي" else "Total"}: ${ClinicFormatter.formatMoney(inv.totalAmount, inv.currency, store.settings.language)}",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "${if (isAr) "المدفوع" else "Paid"}: ${ClinicFormatter.formatMoney(inv.paidAmount, inv.currency, store.settings.language)}  |  ${if (isAr) "المتبقي" else "Rem"}: ${ClinicFormatter.formatMoney(inv.remainingAmount, inv.currency, store.settings.language)}",
                                            fontSize = 12.sp,
                                            color = if (inv.remainingAmount > 0.0) ClinicColors.ClinicalCrimson else ClinicColors.ClinicalSage
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (inv.remainingAmount > 0.01) {
                                            Button(
                                                onClick = { paymentTarget = inv },
                                                colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                                            ) {
                                                Text(if (isAr) "تسجيل دفعة" else "Pay", fontSize = 11.sp)
                                            }
                                        }
                                        OutlinedButton(onClick = {
                                            val items = store.billingRepo.getInvoiceItems(inv.id)
                                            store.printService.printInvoice(inv, items, store.settings.language)
                                        }) {
                                            Text(if (isAr) "طباعة" else "Print", fontSize = 11.sp)
                                        }
                                        OutlinedButton(onClick = {
                                            val chooser = JFileChooser().apply { selectedFile = File("${inv.invoiceNumber}.pdf") }
                                            if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
                                                val items = store.billingRepo.getInvoiceItems(inv.id)
                                                store.exportService.exportInvoicePdf(chooser.selectedFile, inv, items, store.settings.language)
                                                store.showToast(if (isAr) "تم تصدير الفاتورة PDF بنجاح" else "Invoice PDF exported")
                                            }
                                        }) {
                                            Text("PDF", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                val cash = store.cashRegisterSummary
                var actualCountedStr by remember { mutableStateOf("") }
                var closingNotes by remember { mutableStateOf("") }

                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (cash != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Surface(Modifier.weight(1f), shape = RoundedCornerShape(10.dp), color = ClinicColors.ChampagneGoldSoft) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(if (isAr) "إجمالي المقبوضات" else "Total Receipts", fontSize = 12.sp)
                                    Text(ClinicFormatter.formatMoney(cash.totalReceiptsSyp, CurrencyCode.SYP, store.settings.language), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                }
                            }
                            Surface(Modifier.weight(1f), shape = RoundedCornerShape(10.dp), color = ClinicColors.SoftBlush) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(if (isAr) "إجمالي المصروفات" else "Total Expenses", fontSize = 12.sp)
                                    Text(ClinicFormatter.formatMoney(cash.totalExpensesSyp, CurrencyCode.SYP, store.settings.language), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                }
                            }
                            Surface(Modifier.weight(1f), shape = RoundedCornerShape(10.dp), color = ClinicColors.Ivory) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(if (isAr) "رصيد الصندوق المتوقع" else "Expected Balance", fontSize = 12.sp)
                                    Text(ClinicFormatter.formatMoney(cash.expectedBalanceSyp, CurrencyCode.SYP, store.settings.language), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                    Text(ClinicFormatter.formatMoney(cash.expectedBalanceUsd, CurrencyCode.USD, store.settings.language), fontSize = 12.sp, color = ClinicColors.ChampagneGoldDark)
                                }
                            }
                        }
                    }

                    LuxurySectionCard(title = if (isAr) "إغلاق اليومية ومطابقة الرصيد الفعلي" else "Daily Cash Closing & Reconciliation") {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(actualCountedStr, { actualCountedStr = it }, label = { Text(if (isAr) "الرصيد الفعلي المعدود (ل.س)" else "Actual Counted Cash (SYP)") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(closingNotes, { closingNotes = it }, label = { Text(if (isAr) "ملاحظات الإغلاق" else "Closing Notes") }, modifier = Modifier.weight(1.4f))
                            Button(
                                onClick = {
                                    actualCountedStr.toDoubleOrNull()?.let {
                                        store.closeCashRegister(it, closingNotes)
                                        actualCountedStr = ""
                                        closingNotes = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                            ) {
                                Text(if (isAr) "إغلاق اليومية" else "Close Register")
                            }
                        }
                    }

                    LuxurySectionCard(title = if (isAr) "سجل حركات الصندوق" else "Cash Transactions") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            store.cashTransactions.take(40).forEach { tx ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${ClinicFormatter.formatTimestamp(tx.createdAt)} | ${tx.description}", fontSize = 12.sp)
                                    Text(ClinicFormatter.formatMoney(tx.amountInSyp, CurrencyCode.SYP, store.settings.language), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                var selectedCat by remember { mutableStateOf(ExpenseCategory.MEDICAL_SUPPLIES) }
                var desc by remember { mutableStateOf("") }
                var amountStr by remember { mutableStateOf("") }
                var currency by remember { mutableStateOf(CurrencyCode.SYP) }

                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LuxurySectionCard(title = if (isAr) "تسجيل مصروف عيادة جديد" else "Record Clinic Expense") {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            ExpenseCategory.entries.forEach { cat ->
                                val active = selectedCat == cat
                                OutlinedButton(
                                    onClick = { selectedCat = cat },
                                    border = BorderStroke(if (active) 2.dp else 1.dp, if (active) ClinicColors.ChampagneGold else ClinicColors.BorderHairline)
                                ) {
                                    Text(if (isAr) cat.titleAr else cat.titleEn, fontSize = 11.sp)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(desc, { desc = it }, label = { Text(if (isAr) "البيان" else "Description") }, modifier = Modifier.weight(1.5f))
                            OutlinedTextField(amountStr, { amountStr = it }, label = { Text(if (isAr) "المبلغ" else "Amount") }, modifier = Modifier.weight(0.8f))
                            OutlinedButton(onClick = { currency = if (currency == CurrencyCode.SYP) CurrencyCode.USD else CurrencyCode.SYP }) {
                                Text(currency.name)
                            }
                            Button(
                                onClick = {
                                    store.addExpense(selectedCat, desc, amountStr.toDoubleOrNull() ?: 0.0, currency, "")
                                    desc = ""; amountStr = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                            ) {
                                Text(if (isAr) "حفظ المصروف" else "Save Expense")
                            }
                        }
                    }

                    LuxurySectionCard(title = if (isAr) "سجل المصاريف" else "Expenses History") {
                        store.expensesList.forEach { exp ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${ClinicFormatter.formatTimestamp(exp.spentAt)} | ${if (isAr) exp.category.titleAr else exp.category.titleEn} — ${exp.description}")
                                Text(ClinicFormatter.formatMoney(exp.amountInSyp, CurrencyCode.SYP, store.settings.language), fontWeight = FontWeight.Bold, color = ClinicColors.ClinicalCrimson)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateInvoice) {
        CreateInvoiceDialog(store, isAr) { showCreateInvoice = false }
    }
    paymentTarget?.let { inv ->
        RecordPaymentDialog(store, inv, isAr) { paymentTarget = null }
    }
}

@Composable
private fun CreateInvoiceDialog(store: ClinicDesktopStore, isAr: Boolean, onDismiss: () -> Unit) {
    var selectedPatient by remember { mutableStateOf(store.selectedPatient ?: store.patients.firstOrNull()) }
    var selectedService by remember { mutableStateOf(store.servicesList.firstOrNull()) }
    var currency by remember { mutableStateOf(store.settings.activeCurrency) }
    var unitPriceStr by remember(selectedService, currency) {
        val base = if (currency == CurrencyCode.SYP) selectedService?.defaultPriceSyp ?: 100000.0
        else selectedService?.defaultPriceUsd ?: 10.0
        mutableStateOf(base.toString())
    }
    var discountStr by remember { mutableStateOf("0") }
    var paidStr by remember { mutableStateOf("0") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAr) "إنشاء فاتورة جديدة" else "Create Invoice") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                var pMenu by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { pMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedPatient?.let { "${it.fullName} (${it.fileNumber})" } ?: (if (isAr) "اختر مريضاً" else "Select Patient"))
                    }
                    DropdownMenu(expanded = pMenu, onDismissRequest = { pMenu = false }) {
                        store.patients.forEach { p ->
                            DropdownMenuItem(text = { Text("${p.fullName} (${p.fileNumber})") }, onClick = {
                                selectedPatient = p; pMenu = false
                            })
                        }
                    }
                }
                var sMenu by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { sMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedService?.let { if (isAr) it.nameAr else it.nameEn } ?: (if (isAr) "اختر الخدمة" else "Select Service"))
                    }
                    DropdownMenu(expanded = sMenu, onDismissRequest = { sMenu = false }) {
                        store.servicesList.forEach { srv ->
                            DropdownMenuItem(text = { Text(if (isAr) srv.nameAr else srv.nameEn) }, onClick = {
                                selectedService = srv; sMenu = false
                            })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { currency = CurrencyCode.SYP }) { Text("SYP") }
                    OutlinedButton(onClick = { currency = CurrencyCode.USD }) { Text("USD") }
                }
                OutlinedTextField(unitPriceStr, { unitPriceStr = it }, label = { Text(if (isAr) "السعر المخصص (${currency.name})" else "Unit Price (${currency.name})") })
                OutlinedTextField(discountStr, { discountStr = it }, label = { Text(if (isAr) "الخصم" else "Discount") })
                OutlinedTextField(paidStr, { paidStr = it }, label = { Text(if (isAr) "الدفعة الأولى (للدفع الجزئي أو الكامل)" else "Initial Payment") })
            }
        },
        confirmButton = {
            if (selectedPatient != null && selectedService != null) {
                Button(
                    onClick = {
                        val srv = selectedService!!
                        val price = unitPriceStr.toDoubleOrNull() ?: 0.0
                        val defaultForCur = if (currency == CurrencyCode.SYP) srv.defaultPriceSyp else srv.defaultPriceUsd
                        store.createInvoice(
                            patientId = selectedPatient!!.id,
                            currency = currency,
                            items = listOf(
                                InvoiceLineRequest(
                                    serviceId = srv.id,
                                    serviceNameAr = srv.nameAr,
                                    serviceNameEn = srv.nameEn,
                                    quantity = 1,
                                    unitPriceInInvoiceCurrency = price,
                                    customOverrideApplied = kotlin.math.abs(price - defaultForCur) > 0.01
                                )
                            ),
                            discount = discountStr.toDoubleOrNull() ?: 0.0,
                            initialPaid = paidStr.toDoubleOrNull() ?: 0.0,
                            method = method,
                            notes = ""
                        )
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                ) { Text(if (isAr) "إصدار الفاتورة" else "Issue Invoice") }
            }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") } }
    )
}

@Composable
private fun RecordPaymentDialog(store: ClinicDesktopStore, invoice: Invoice, isAr: Boolean, onDismiss: () -> Unit) {
    var amountStr by remember { mutableStateOf(invoice.remainingAmount.toString()) }
    var currency by remember { mutableStateOf(invoice.currency) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAr) "تسجيل دفعة — ${invoice.invoiceNumber}" else "Record Payment — ${invoice.invoiceNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${if (isAr) "المتبقي الحالي" else "Remaining"}: ${ClinicFormatter.formatMoney(invoice.remainingAmount, invoice.currency, store.settings.language)}")
                OutlinedTextField(amountStr, { amountStr = it }, label = { Text(if (isAr) "مبلغ الدفعة" else "Payment Amount") })
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { m ->
                        OutlinedButton(
                            onClick = { method = m },
                            border = BorderStroke(if (method == m) 2.dp else 1.dp, if (method == m) ClinicColors.ChampagneGold else ClinicColors.BorderHairline)
                        ) { Text(if (isAr) m.titleAr else m.titleEn, fontSize = 11.sp) }
                    }
                }
                OutlinedTextField(notes, { notes = it }, label = { Text(if (isAr) "ملاحظات الإيصال" else "Receipt Notes") })
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    store.addPaymentToInvoice(invoice.id, amountStr.toDoubleOrNull() ?: 0.0, currency, method, notes)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
            ) { Text(if (isAr) "تأكيد الدفعة وإصدار الإيصال" else "Save Payment") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") } }
    )
}
