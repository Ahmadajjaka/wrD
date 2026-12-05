package com.drmaysam.clinic.desktopui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import com.drmaysam.clinic.core.AppLanguage
import com.drmaysam.clinic.core.ClinicFormatter
import com.drmaysam.clinic.core.CurrencyCode
import com.drmaysam.clinic.core.DentalService
import com.drmaysam.clinic.core.Gender
import com.drmaysam.clinic.core.Patient
import javax.swing.JFileChooser

@Composable
fun PatientsScreen(store: ClinicDesktopStore) {
    val s = LocalClinicStrings.current
    val isAr = store.settings.language == AppLanguage.AR
    var filterQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<Patient?>(null) }

    val displayedPatients = remember(store.patients, filterQuery) {
        if (filterQuery.isBlank()) store.patients
        else store.patientRepo.searchPatients(filterQuery, store.showArchivedPatients)
    }

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        // Left: Patients Directory
        LuxurySectionCard(
            title = s.navPatients,
            modifier = Modifier.weight(0.42f).fillMaxHeight(),
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        store.showArchivedPatients = !store.showArchivedPatients
                        store.refreshAllData()
                    }) {
                        Text(if (store.showArchivedPatients) (if (isAr) "النشطون" else "Active") else (if (isAr) "المؤرشفون" else "Archived"), fontSize = 12.sp)
                    }
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                    ) {
                        Text("+ ${s.add}", fontSize = 12.sp)
                    }
                }
            }
        ) {
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                placeholder = { Text(s.searchPlaceholder, fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                displayedPatients.forEach { p ->
                    val selected = store.selectedPatient?.id == p.id
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { store.openPatientWorkspace(p.id) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) ClinicColors.ChampagneGoldSoft else ClinicColors.PearlWhite,
                        border = BorderStroke(1.dp, if (selected) ClinicColors.ChampagneGold else ClinicColors.BorderHairline)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(p.fullName, fontWeight = FontWeight.SemiBold)
                                Text(p.fileNumber, color = ClinicColors.ChampagneGoldDark, fontWeight = FontWeight.Bold)
                            }
                            Text("${p.phone}  |  ${if (isAr) "العمر" else "Age"}: ${p.age}", fontSize = 12.sp, color = ClinicColors.MutedTaupe)
                        }
                    }
                }
            }
        }

        // Right: Complete Medical File Workspace
        val patient = store.selectedPatient
        LuxurySectionCard(
            title = patient?.let { "${it.fullName} — ${it.fileNumber}" }
                ?: if (isAr) "اختر مريضاً لعرض الملف الطبي المتكامل" else "Select a patient to view full EMR",
            modifier = Modifier.weight(0.58f).fillMaxHeight(),
            trailing = {
                if (patient != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { editTarget = patient }) { Text(s.edit, fontSize = 12.sp) }
                        OutlinedButton(onClick = { store.toggleArchivePatient(patient) }) {
                            Text(if (patient.isArchived) s.restore else s.archive, fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = {
                            store.printService.printMedicalRecord(
                                patient = patient,
                                history = store.selectedPatientHistory,
                                visits = store.selectedPatientVisits,
                                lang = store.settings.language
                            )
                        }) {
                            Text(s.print, fontSize = 12.sp)
                        }
                    }
                }
            }
        ) {
            if (patient == null) {
                Text(
                    if (isAr) "يمكنك اختيار أي مريض من القائمة أو البحث من الشريط العلوي لفتح ملفه الطبي الكامل."
                    else "Select a patient from the list or use the top search bar.",
                    color = ClinicColors.MutedTaupe
                )
            } else {
                var activeTab by remember { mutableStateOf(0) }
                val tabs = if (isAr) {
                    listOf("البيانات والتاريخ الطبي", "سجل الزيارات (${store.selectedPatientVisits.size})", "العلاجات والأسنان", "المرفقات والأشعة", "كشف الحساب والديون")
                } else {
                    listOf("Profile & History", "Visits (${store.selectedPatientVisits.size})", "Teeth & Treatments", "X-Rays & Photos", "Account Ledger")
                }
                TabRow(selectedTabIndex = activeTab, containerColor = ClinicColors.Ivory) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(selected = activeTab == idx, onClick = { activeTab = idx }, text = { Text(label, fontSize = 11.sp) })
                    }
                }
                Spacer(Modifier.height(12.dp))
                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    when (activeTab) {
                        0 -> {
                            val h = store.selectedPatientHistory
                            InfoRow(if (isAr) "الهاتف" else "Phone", patient.phone)
                            InfoRow(if (isAr) "تاريخ الميلاد / العمر" else "DOB / Age", "${patient.birthDate} (${patient.age})")
                            InfoRow(if (isAr) "الجنس" else "Gender", if (isAr) patient.gender.titleAr else patient.gender.titleEn)
                            InfoRow(if (isAr) "العنوان" else "Address", patient.address)
                            InfoRow(if (isAr) "الملاحظات" else "Notes", patient.notes)
                            HorizontalDivider(Modifier.padding(vertical = 10.dp), color = ClinicColors.BorderHairline)
                            InfoRow(if (isAr) "التاريخ الطبي العام" else "General History", h?.generalHistory.orEmpty())
                            InfoRow(if (isAr) "الأمراض المزمنة" else "Chronic Diseases", h?.chronicDiseases.orEmpty())
                            InfoRow(if (isAr) "الحساسية" else "Allergies", h?.allergies.orEmpty())
                            InfoRow(if (isAr) "الأدوية الحالية" else "Medications", h?.medications.orEmpty())
                        }
                        1 -> {
                            Button(
                                onClick = { store.currentScreen = DesktopScreen.VISITS },
                                colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                            ) {
                                Text(if (isAr) "+ تسجيل زيارة جديدة" else "+ Record New Visit")
                            }
                            Spacer(Modifier.height(10.dp))
                            store.selectedPatientVisits.forEach { v ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    color = ClinicColors.PearlWhite,
                                    border = BorderStroke(1.dp, ClinicColors.BorderHairline)
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text("${v.visitDateTime} — ${v.reason}", fontWeight = FontWeight.Bold)
                                        Text("${if (isAr) "الشكوى" else "Complaint"}: ${v.chiefComplaint}", fontSize = 12.sp)
                                        Text("${if (isAr) "التشخيص" else "Diagnosis"}: ${v.diagnosis}", fontSize = 12.sp)
                                        Text("${if (isAr) "الإجراء" else "Procedure"}: ${v.medicalProcedure} | ${v.treatedTeeth}", fontSize = 12.sp)
                                        Text(
                                            "${if (isAr) "التكلفة" else "Cost"}: ${ClinicFormatter.formatMoney(v.totalCostSyp, CurrencyCode.SYP, store.settings.language)} | ${if (isAr) "المتبقي" else "Rem"}: ${ClinicFormatter.formatMoney(v.remainingAmountSyp, CurrencyCode.SYP, store.settings.language)}",
                                            fontSize = 12.sp,
                                            color = ClinicColors.ChampagneGoldDark
                                        )
                                    }
                                }
                            }
                        }
                        2 -> {
                            Button(
                                onClick = { store.currentScreen = DesktopScreen.DENTAL_CHART },
                                colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                            ) {
                                Text(if (isAr) "فتح مخطط الأسنان التفاعلي FDI" else "Open Interactive FDI Chart")
                            }
                            Spacer(Modifier.height(10.dp))
                            store.selectedPatientTreatments.forEach { tr ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    color = ClinicColors.PearlWhite,
                                    border = BorderStroke(1.dp, ClinicColors.BorderHairline)
                                ) {
                                    Column(Modifier.padding(10.dp)) {
                                        Text("FDI #${tr.fdiToothNumber} — ${tr.procedureName} (${if (isAr) tr.condition.titleAr else tr.condition.titleEn})", fontWeight = FontWeight.SemiBold)
                                        Text("${ClinicFormatter.formatTimestamp(tr.treatedAt)} | ${tr.notes}", fontSize = 12.sp, color = ClinicColors.MutedTaupe)
                                    }
                                }
                            }
                        }
                        3 -> {
                            var attachTitle by remember { mutableStateOf("") }
                            var attachTooth by remember { mutableStateOf("") }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = attachTitle,
                                    onValueChange = { attachTitle = it },
                                    label = { Text(if (isAr) "وصف الصورة/الأشعة" else "Image/X-Ray Title") },
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = attachTooth,
                                    onValueChange = { if (it.all(Char::isDigit)) attachTooth = it },
                                    label = { Text(if (isAr) "رقم السن FDI (اختياري)" else "FDI Tooth") },
                                    modifier = Modifier.width(130.dp)
                                )
                                Button(
                                    onClick = {
                                        val chooser = JFileChooser()
                                        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                                            store.attachFileToPatient(
                                                patientId = patient.id,
                                                sourceFile = chooser.selectedFile,
                                                title = attachTitle.ifBlank { chooser.selectedFile.name },
                                                tooth = attachTooth.toIntOrNull()
                                            )
                                            attachTitle = ""
                                            attachTooth = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                                ) {
                                    Text(if (isAr) "إرفاق ملف" else "Attach")
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            store.selectedPatientAttachments.forEach { att ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    color = ClinicColors.PearlWhite,
                                    border = BorderStroke(1.dp, ClinicColors.BorderHairline)
                                ) {
                                    Column(Modifier.padding(10.dp)) {
                                        Text("${att.title} ${att.fdiToothNumber?.let { "(FDI #$it)" }.orEmpty()}", fontWeight = FontWeight.SemiBold)
                                        Text(att.filePath, fontSize = 11.sp, color = ClinicColors.MutedTaupe)
                                    }
                                }
                            }
                        }
                        4 -> {
                            val ledger = store.selectedPatientLedger
                            if (ledger != null) {
                                InfoRow(if (isAr) "إجمالي العلاجات" else "Total Treatments", ClinicFormatter.formatMoney(ledger.totalTreatmentsSyp, CurrencyCode.SYP, store.settings.language))
                                InfoRow(if (isAr) "إجمالي المدفوع" else "Total Paid", ClinicFormatter.formatMoney(ledger.totalPaidSyp, CurrencyCode.SYP, store.settings.language))
                                InfoRow(if (isAr) "إجمالي الديون المتبقية" else "Total Debt", ClinicFormatter.formatMoney(ledger.totalDebtSyp, CurrencyCode.SYP, store.settings.language))
                                Spacer(Modifier.height(8.dp))
                                if (store.canViewFinancials()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = {
                                            store.printService.printPatientStatement(ledger, store.settings.language)
                                        }) {
                                            Text(if (isAr) "طباعة كشف الحساب" else "Print Statement")
                                        }
                                        Button(
                                            onClick = { store.currentScreen = DesktopScreen.ACCOUNTING },
                                            colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                                        ) {
                                            Text(if (isAr) "إدارة الفواتير والدفعات" else "Manage Invoices")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editTarget != null) {
        PatientEditorDialog(
            isAr = isAr,
            existing = editTarget,
            existingHistory = if (editTarget != null) store.selectedPatientHistory else null,
            onDismiss = {
                showAddDialog = false
                editTarget = null
            },
            onSave = { name, phone, dob, gender, address, notes, general, chronic, allergies, meds ->
                if (editTarget == null) {
                    store.saveNewPatient(name, phone, dob, gender, address, notes, chronic, allergies, meds)
                } else {
                    store.updateExistingPatient(editTarget!!.id, name, phone, dob, gender, address, notes, general, chronic, allergies, meds)
                }
                showAddDialog = false
                editTarget = null
            }
        )
    }
}

@Composable
fun VisitsScreen(store: ClinicDesktopStore) {
    val isAr = store.settings.language == AppLanguage.AR
    val patient = store.selectedPatient ?: store.patients.firstOrNull()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LuxurySectionCard(
            title = if (isAr) "تسجيل زيارة طبية جديدة (يُحفظ كسجل جديد دون استبدال السابق)" else "Record New Visit (Non-Overwriting)"
        ) {
            if (patient == null) {
                Text(if (isAr) "أضف مريضاً أولاً لتسجيل زيارة." else "Add a patient first.")
                return@LuxurySectionCard
            }
            var selectedPatient by remember(patient) { mutableStateOf(patient) }
            var selectedService by remember { mutableStateOf(store.servicesList.firstOrNull()) }
            var reason by remember { mutableStateOf("") }
            var complaint by remember { mutableStateOf("") }
            var examination by remember { mutableStateOf("") }
            var diagnosis by remember { mutableStateOf("") }
            var plan by remember { mutableStateOf("") }
            var procedure by remember { mutableStateOf("") }
            var teeth by remember { mutableStateOf("") }
            var doctorNotes by remember { mutableStateOf("") }
            var customPriceStr by remember(selectedService) {
                mutableStateOf(selectedService?.defaultPriceSyp?.toLong()?.toString() ?: store.settings.examFeeSyp.toLong().toString())
            }
            var paidNowStr by remember { mutableStateOf("0") }
            var nextReview by remember { mutableStateOf("") }

            Text("${if (isAr) "المريض النشط" else "Active Patient"}: ${selectedPatient.fullName} (${selectedPatient.fileNumber})", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))

            // Quick patient selector chips
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                store.patients.take(5).forEach { p ->
                    OutlinedButton(onClick = {
                        selectedPatient = p
                        store.openPatientWorkspace(p.id, DesktopScreen.VISITS)
                    }) {
                        Text(p.fullName, fontSize = 11.sp)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            // Service auto-price suggestion selector
            Text(if (isAr) "الخدمة المقترحة (السعر التلقائي مع إمكانية التعديل لهذا المريض):" else "Service (Auto Price + Custom Override):", fontSize = 12.sp, color = ClinicColors.MutedTaupe)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                store.servicesList.take(6).forEach { srv ->
                    val active = selectedService?.id == srv.id
                    OutlinedButton(
                        onClick = {
                            selectedService = srv
                            customPriceStr = srv.defaultPriceSyp.toLong().toString()
                        },
                        border = BorderStroke(1.dp, if (active) ClinicColors.ChampagneGold else ClinicColors.BorderHairline)
                    ) {
                        Text(if (isAr) srv.nameAr else srv.nameEn, fontSize = 11.sp)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(reason, { reason = it }, label = { Text(if (isAr) "سبب الزيارة" else "Visit Reason") }, modifier = Modifier.weight(1f))
                OutlinedTextField(complaint, { complaint = it }, label = { Text(if (isAr) "الشكوى الرئيسية" else "Chief Complaint") }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(examination, { examination = it }, label = { Text(if (isAr) "الفحص السريري" else "Examination") }, modifier = Modifier.weight(1f))
                OutlinedTextField(diagnosis, { diagnosis = it }, label = { Text(if (isAr) "التشخيص" else "Diagnosis") }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(plan, { plan = it }, label = { Text(if (isAr) "خطة العلاج" else "Treatment Plan") }, modifier = Modifier.weight(1f))
                OutlinedTextField(procedure, { procedure = it }, label = { Text(if (isAr) "الإجراء الطبي" else "Procedure") }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(teeth, { teeth = it }, label = { Text(if (isAr) "الأسنان المعالجة (FDI)" else "Treated Teeth") }, modifier = Modifier.weight(1f))
                OutlinedTextField(nextReview, { nextReview = it }, label = { Text(if (isAr) "موعد المراجعة القادمة (YYYY-MM-DD)" else "Next Review Date") }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(customPriceStr, { customPriceStr = it }, label = { Text(if (isAr) "التكلفة المخصصة (ل.س)" else "Cost (SYP)") }, modifier = Modifier.weight(1f))
                OutlinedTextField(paidNowStr, { paidNowStr = it }, label = { Text(if (isAr) "المدفوع اليوم (ل.س)" else "Paid Today (SYP)") }, modifier = Modifier.weight(1f))
                OutlinedTextField(doctorNotes, { doctorNotes = it }, label = { Text(if (isAr) "ملاحظات الطبيبة" else "Doctor Notes") }, modifier = Modifier.weight(1.5f))
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    store.recordVisitAndOptionalInvoice(
                        patientId = selectedPatient.id,
                        appointmentId = null,
                        reason = reason,
                        complaint = complaint,
                        examination = examination,
                        diagnosis = diagnosis,
                        plan = plan,
                        procedure = procedure,
                        treatedTeeth = teeth,
                        doctorNotes = doctorNotes,
                        selectedService = selectedService,
                        overridePriceSyp = customPriceStr.toDoubleOrNull(),
                        paidNowSyp = paidNowStr.toDoubleOrNull() ?: 0.0,
                        nextReviewDate = nextReview.ifBlank { null }
                    )
                    reason = ""; complaint = ""; examination = ""; diagnosis = ""; plan = ""; procedure = ""; teeth = ""; doctorNotes = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
            ) {
                Text(if (isAr) "حفظ الزيارة في السجل التراكمي" else "Save Visit Record")
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text("$label: ", fontWeight = FontWeight.SemiBold, color = ClinicColors.MutedTaupe, modifier = Modifier.width(170.dp))
        Text(value.ifBlank { "—" }, color = ClinicColors.DeepCharcoal)
    }
}

@Composable
private fun PatientEditorDialog(
    isAr: Boolean,
    existing: Patient?,
    existingHistory: com.drmaysam.clinic.core.MedicalHistory?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Gender, String, String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(existing?.fullName.orEmpty()) }
    var phone by remember { mutableStateOf(existing?.phone.orEmpty()) }
    var dob by remember { mutableStateOf(existing?.birthDate ?: "1995-01-01") }
    var gender by remember { mutableStateOf(existing?.gender ?: Gender.FEMALE) }
    var address by remember { mutableStateOf(existing?.address.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var general by remember { mutableStateOf(existingHistory?.generalHistory.orEmpty()) }
    var chronic by remember { mutableStateOf(existingHistory?.chronicDiseases.orEmpty()) }
    var allergies by remember { mutableStateOf(existingHistory?.allergies.orEmpty()) }
    var meds by remember { mutableStateOf(existingHistory?.medications.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) (if (isAr) "إضافة ملف مريض جديد" else "Add Patient") else (if (isAr) "تعديل ملف المريض" else "Edit Patient")) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text(if (isAr) "الاسم الكامل *" else "Full Name *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(phone, { phone = it }, label = { Text(if (isAr) "رقم الهاتف *" else "Phone *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(dob, { dob = it }, label = { Text(if (isAr) "تاريخ الميلاد (YYYY-MM-DD)" else "DOB (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = gender == Gender.FEMALE, onClick = { gender = Gender.FEMALE })
                    Text(if (isAr) Gender.FEMALE.titleAr else Gender.FEMALE.titleEn)
                    Spacer(Modifier.width(12.dp))
                    RadioButton(selected = gender == Gender.MALE, onClick = { gender = Gender.MALE })
                    Text(if (isAr) Gender.MALE.titleAr else Gender.MALE.titleEn)
                }
                OutlinedTextField(address, { address = it }, label = { Text(if (isAr) "العنوان" else "Address") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(chronic, { chronic = it }, label = { Text(if (isAr) "الأمراض المزمنة" else "Chronic Diseases") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(allergies, { allergies = it }, label = { Text(if (isAr) "الحساسية" else "Allergies") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(meds, { meds = it }, label = { Text(if (isAr) "الأدوية" else "Medications") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(general, { general = it }, label = { Text(if (isAr) "التاريخ الطبي" else "Medical History") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text(if (isAr) "ملاحظات" else "Notes") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, phone, dob, gender, address, notes, general, chronic, allergies, meds) },
                colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
            ) { Text(if (isAr) "حفظ" else "Save") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") }
        }
    )
}
