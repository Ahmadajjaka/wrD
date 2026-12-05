package com.drmaysam.clinic.desktopui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drmaysam.clinic.core.AppLanguage
import com.drmaysam.clinic.core.ClinicFormatter
import com.drmaysam.clinic.core.CurrencyCode
import com.drmaysam.clinic.core.ToothCondition
import com.drmaysam.clinic.dentalchart.FdiToothCatalog
import javax.swing.JFileChooser

@Composable
fun DentalChartScreen(store: ClinicDesktopStore) {
    val isAr = store.settings.language == AppLanguage.AR
    val patient = store.selectedPatient ?: store.patients.firstOrNull()

    if (patient == null) {
        LuxurySectionCard(title = if (isAr) "مخطط الأسنان التفاعلي FDI" else "Interactive FDI Dental Chart") {
            Text(if (isAr) "يرجى إضافة أو اختيار مريض أولاً." else "Please add or select a patient first.")
        }
        return
    }

    var showDeciduous by remember { mutableStateOf(false) }
    var selectedTeeth by remember { mutableStateOf(setOf<Int>()) }
    var chosenCondition by remember { mutableStateOf(ToothCondition.CARIES) }
    var procedureName by remember { mutableStateOf("") }
    var costSypStr by remember { mutableStateOf("350000") }
    var notes by remember { mutableStateOf("") }

    val chartMap = store.selectedPatientDentalChart

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        // Interactive FDI Chart Left Panel
        LuxurySectionCard(
            title = if (isAr) "مخطط الأسنان FDI — ${patient.fullName} (${patient.fileNumber})" else "FDI Dental Chart — ${patient.fullName}",
            modifier = Modifier.weight(0.64f).fillMaxHeight(),
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showDeciduous = false }) {
                        Text(if (isAr) "الأسنان الدائمة (32)" else "Permanent (32)", fontWeight = if (!showDeciduous) FontWeight.Bold else FontWeight.Normal)
                    }
                    OutlinedButton(onClick = { showDeciduous = true }) {
                        Text(if (isAr) "الأسنان اللبنية (20)" else "Deciduous (20)", fontWeight = if (showDeciduous) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        ) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Legend
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToothCondition.entries.forEach { cond ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(cond.colorHex),
                            border = BorderStroke(1.dp, ClinicColors.BorderHairline)
                        ) {
                            Text(
                                text = if (isAr) cond.titleAr else cond.titleEn,
                                fontSize = 10.sp,
                                color = if (cond == ToothCondition.HEALTHY) ClinicColors.DeepCharcoal else Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Upper Arch
                Text(
                    if (isAr) "الفك العلوي (يمين ◄──► يسار)" else "Upper Arch (Right ◄──► Left)",
                    style = MaterialTheme.typography.labelLarge,
                    color = ClinicColors.ChampagneGoldDark
                )
                val upperRight = if (showDeciduous) FdiToothCatalog.upperDeciduousRight else FdiToothCatalog.upperPermanentRight
                val upperLeft = if (showDeciduous) FdiToothCatalog.upperDeciduousLeft else FdiToothCatalog.upperPermanentLeft
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    upperRight.forEach { fdi ->
                        FdiInteractiveToothCell(
                            fdi = fdi,
                            isUpper = true,
                            condition = chartMap[fdi]?.condition ?: ToothCondition.HEALTHY,
                            isSelected = fdi in selectedTeeth,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                selectedTeeth = if (fdi in selectedTeeth) selectedTeeth - fdi else selectedTeeth + fdi
                            }
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    upperLeft.forEach { fdi ->
                        FdiInteractiveToothCell(
                            fdi = fdi,
                            isUpper = true,
                            condition = chartMap[fdi]?.condition ?: ToothCondition.HEALTHY,
                            isSelected = fdi in selectedTeeth,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                selectedTeeth = if (fdi in selectedTeeth) selectedTeeth - fdi else selectedTeeth + fdi
                            }
                        )
                    }
                }

                HorizontalDivider(color = ClinicColors.ChampagneGold.copy(alpha = 0.4f))

                // Lower Arch
                val lowerRight = if (showDeciduous) FdiToothCatalog.lowerDeciduousRight else FdiToothCatalog.lowerPermanentRight
                val lowerLeft = if (showDeciduous) FdiToothCatalog.lowerDeciduousLeft else FdiToothCatalog.lowerPermanentLeft
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    lowerRight.forEach { fdi ->
                        FdiInteractiveToothCell(
                            fdi = fdi,
                            isUpper = false,
                            condition = chartMap[fdi]?.condition ?: ToothCondition.HEALTHY,
                            isSelected = fdi in selectedTeeth,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                selectedTeeth = if (fdi in selectedTeeth) selectedTeeth - fdi else selectedTeeth + fdi
                            }
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    lowerLeft.forEach { fdi ->
                        FdiInteractiveToothCell(
                            fdi = fdi,
                            isUpper = false,
                            condition = chartMap[fdi]?.condition ?: ToothCondition.HEALTHY,
                            isSelected = fdi in selectedTeeth,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                selectedTeeth = if (fdi in selectedTeeth) selectedTeeth - fdi else selectedTeeth + fdi
                            }
                        )
                    }
                }
                Text(
                    if (isAr) "الفك السفلي (يمين ◄──► يسار)" else "Lower Arch (Right ◄──► Left)",
                    style = MaterialTheme.typography.labelLarge,
                    color = ClinicColors.ChampagneGoldDark
                )

                HorizontalDivider(color = ClinicColors.BorderHairline)

                // Treatment History for selected tooth(s) or all patient teeth
                val shownHistory = if (selectedTeeth.isNotEmpty()) {
                    store.selectedPatientTreatments.filter { it.fdiToothNumber in selectedTeeth }
                } else {
                    store.selectedPatientTreatments
                }
                Text(
                    if (isAr) "سجل علاجات الأسنان (${shownHistory.size})" else "Tooth Treatment History (${shownHistory.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                shownHistory.forEach { tr ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ClinicColors.PearlWhite,
                        border = BorderStroke(1.dp, ClinicColors.BorderHairline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("FDI #${tr.fdiToothNumber} — ${tr.procedureName} (${if (isAr) tr.condition.titleAr else tr.condition.titleEn})", fontWeight = FontWeight.SemiBold)
                                Text("${ClinicFormatter.formatTimestamp(tr.treatedAt)} | ${tr.notes}", fontSize = 11.sp, color = ClinicColors.MutedTaupe)
                            }
                            Text(
                                ClinicFormatter.formatMoney(tr.costSyp, CurrencyCode.SYP, store.settings.language),
                                fontWeight = FontWeight.Bold,
                                color = ClinicColors.ChampagneGoldDark
                            )
                        }
                    }
                }
            }
        }

        // Right Panel: Action Form for Selected Teeth
        LuxurySectionCard(
            title = if (isAr) "تسجيل حالة وعلاج السن" else "Record Tooth Treatment",
            modifier = Modifier.weight(0.36f).fillMaxHeight()
        ) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (selectedTeeth.isEmpty()) {
                        if (isAr) "اضغط على سن أو عدة أسنان في المخطط لتحديدها" else "Click one or more teeth on the chart"
                    } else {
                        if (isAr) "الأسنان المحددة: ${selectedTeeth.sorted().joinToString(", ")}" else "Selected Teeth: ${selectedTeeth.sorted().joinToString(", ")}"
                    },
                    fontWeight = FontWeight.Bold,
                    color = ClinicColors.ChampagneGoldDark
                )

                if (selectedTeeth.isNotEmpty()) {
                    OutlinedButton(onClick = { selectedTeeth = emptySet() }) {
                        Text(if (isAr) "مسح التحديد" else "Clear Selection", fontSize = 12.sp)
                    }
                }

                Text(if (isAr) "الحالة الطبية:" else "Condition:", style = MaterialTheme.typography.labelLarge)
                ToothCondition.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { cond ->
                            val active = chosenCondition == cond
                            OutlinedButton(
                                onClick = { chosenCondition = cond },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(if (active) 2.dp else 1.dp, if (active) ClinicColors.ChampagneGold else ClinicColors.BorderHairline)
                            ) {
                                Text(if (isAr) cond.titleAr else cond.titleEn, fontSize = 11.sp)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = procedureName,
                    onValueChange = { procedureName = it },
                    label = { Text(if (isAr) "الإجراء العلاجي (مثال: حشوة ضوئية)" else "Procedure Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = costSypStr,
                    onValueChange = { costSypStr = it },
                    label = { Text(if (isAr) "التكلفة لكل سن (ل.س)" else "Cost per tooth (SYP)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (isAr) "ملاحظات الطبيبة للسن" else "Tooth Notes") },
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        store.saveTeethTreatment(
                            patientId = patient.id,
                            teeth = selectedTeeth.toList(),
                            condition = chosenCondition,
                            procedureName = procedureName.ifBlank { if (isAr) chosenCondition.titleAr else chosenCondition.titleEn },
                            costSypPerTooth = costSypStr.toDoubleOrNull() ?: 0.0,
                            notes = notes
                        )
                        procedureName = ""
                        notes = ""
                    },
                    enabled = selectedTeeth.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                ) {
                    Text(if (isAr) "حفظ حالة الأسنان والعلاج" else "Save Dental Treatment")
                }

                if (selectedTeeth.size == 1) {
                    val targetTooth = selectedTeeth.first()
                    OutlinedButton(
                        onClick = {
                            val chooser = JFileChooser()
                            if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                                store.attachFileToPatient(
                                    patientId = patient.id,
                                    sourceFile = chooser.selectedFile,
                                    title = "X-Ray Tooth #$targetTooth",
                                    tooth = targetTooth
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isAr) "ربط صورة أشعة بالسن #$targetTooth" else "Attach X-Ray to Tooth #$targetTooth", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun FdiInteractiveToothCell(
    fdi: Int,
    isUpper: Boolean,
    condition: ToothCondition,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.height(78.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (isSelected) ClinicColors.ChampagneGoldSoft else ClinicColors.PearlWhite,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) ClinicColors.ChampagneGold else ClinicColors.BorderHairline
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (!isUpper) {
                Text(fdi.toString(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ClinicColors.DeepCharcoal)
            }
            Canvas(modifier = Modifier.size(28.dp, 38.dp)) {
                val w = size.width
                val h = size.height
                val path = if (isUpper) {
                    Path().apply {
                        moveTo(w * 0.25f, h * 0.08f)
                        lineTo(w * 0.44f, h * 0.44f)
                        lineTo(w * 0.56f, h * 0.44f)
                        lineTo(w * 0.75f, h * 0.08f)
                        lineTo(w * 0.88f, h * 0.56f)
                        quadraticTo(w * 0.85f, h * 0.94f, w * 0.50f, h * 0.92f)
                        quadraticTo(w * 0.15f, h * 0.94f, w * 0.12f, h * 0.56f)
                        close()
                    }
                } else {
                    Path().apply {
                        moveTo(w * 0.15f, h * 0.10f)
                        quadraticTo(w * 0.50f, h * 0.04f, w * 0.85f, h * 0.10f)
                        lineTo(w * 0.88f, h * 0.44f)
                        lineTo(w * 0.75f, h * 0.92f)
                        lineTo(w * 0.56f, h * 0.56f)
                        lineTo(w * 0.44f, h * 0.56f)
                        lineTo(w * 0.25f, h * 0.92f)
                        lineTo(w * 0.12f, h * 0.44f)
                        close()
                    }
                }
                val fillColor = if (condition == ToothCondition.HEALTHY) ClinicColors.PureCream else Color(condition.colorHex)
                drawPath(path = path, color = fillColor)
                drawPath(path = path, color = ClinicColors.ChampagneGoldDark, style = Stroke(width = 1.6f))
            }
            if (isUpper) {
                Text(fdi.toString(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ClinicColors.DeepCharcoal)
            }
        }
    }
}
