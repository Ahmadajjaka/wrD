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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drmaysam.clinic.core.AppLanguage
import com.drmaysam.clinic.core.Appointment
import com.drmaysam.clinic.core.AppointmentStatus

@Composable
fun AppointmentsScreen(store: ClinicDesktopStore) {
    val s = LocalClinicStrings.current
    val isAr = store.settings.language == AppLanguage.AR
    var showBookDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Calendar Mode & Date Navigation Header
        LuxurySectionCard(
            title = if (isAr) "تقويم المواعيد (${store.calendarDate})" else "Appointments Calendar (${store.calendarDate})",
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CalendarViewMode.entries.forEach { mode ->
                        val active = store.calendarMode == mode
                        val label = when (mode) {
                            CalendarViewMode.DAILY -> if (isAr) "يومي" else "Daily"
                            CalendarViewMode.WEEKLY -> if (isAr) "أسبوعي" else "Weekly"
                            CalendarViewMode.MONTHLY -> if (isAr) "شهري" else "Monthly"
                        }
                        OutlinedButton(
                            onClick = {
                                store.calendarMode = mode
                                store.refreshCalendarAppointments()
                            },
                            border = BorderStroke(1.dp, if (active) ClinicColors.ChampagneGold else ClinicColors.BorderHairline)
                        ) {
                            Text(label, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                    OutlinedButton(onClick = {
                        store.calendarDate = store.calendarDate.minusDays(1)
                        store.refreshCalendarAppointments()
                    }) { Text("<") }
                    OutlinedButton(onClick = {
                        store.calendarDate = java.time.LocalDate.now()
                        store.refreshCalendarAppointments()
                    }) { Text(if (isAr) "اليوم" else "Today") }
                    OutlinedButton(onClick = {
                        store.calendarDate = store.calendarDate.plusDays(1)
                        store.refreshCalendarAppointments()
                    }) { Text(">") }
                    OutlinedButton(onClick = {
                        store.printService.printAppointmentsSchedule(
                            title = if (isAr) "جدول المواعيد - ${store.calendarDate}" else "Schedule - ${store.calendarDate}",
                            appointments = store.appointmentsList,
                            lang = store.settings.language
                        )
                    }) { Text(s.print) }
                    Button(
                        onClick = { showBookDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                    ) {
                        Text(if (isAr) "+ حجز موعد" else "+ Book")
                    }
                }
            }
        ) {
            if (store.appointmentsList.isEmpty()) {
                Text(
                    if (isAr) "لا توجد مواعيد في هذه الفترة." else "No appointments in this range.",
                    color = ClinicColors.MutedTaupe
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    store.appointmentsList.forEach { ap ->
                        AppointmentRowCard(store, ap, isAr)
                    }
                }
            }
        }
    }

    if (showBookDialog) {
        BookAppointmentDialog(
            store = store,
            isAr = isAr,
            onDismiss = { showBookDialog = false }
        )
    }
}

@Composable
private fun AppointmentRowCard(store: ClinicDesktopStore, ap: Appointment, isAr: Boolean) {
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
                Text("${ap.appointmentDate} | ${ap.startTime} - ${ap.endTime} (${ap.durationMinutes} د)", fontWeight = FontWeight.Bold)
                Text("${ap.patientName} (${ap.patientFileNumber}) — ${ap.serviceName}", fontSize = 13.sp)
                if (ap.notes.isNotBlank()) {
                    Text(ap.notes, fontSize = 11.sp, color = ClinicColors.MutedTaupe)
                }
            }

            var statusMenu by remember { mutableStateOf(false) }
            Box(modifier = Modifier.weight(1f)) {
                OutlinedButton(onClick = { statusMenu = true }) {
                    Text(if (isAr) ap.status.titleAr else ap.status.titleEn, fontSize = 12.sp)
                }
                DropdownMenu(expanded = statusMenu, onDismissRequest = { statusMenu = false }) {
                    AppointmentStatus.entries.forEach { st ->
                        DropdownMenuItem(
                            text = { Text(if (isAr) st.titleAr else st.titleEn) },
                            onClick = {
                                store.updateAppointmentStatus(ap.id, st)
                                statusMenu = false
                            }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { store.openPatientWorkspace(ap.patientId) }) {
                    Text(if (isAr) "ملف المريض" else "Patient File", fontSize = 12.sp)
                }
                OutlinedButton(onClick = { store.updateAppointmentStatus(ap.id, AppointmentStatus.CANCELLED) }) {
                    Text(if (isAr) "إلغاء" else "Cancel", fontSize = 12.sp, color = ClinicColors.ClinicalCrimson)
                }
            }
        }
    }
}

@Composable
private fun BookAppointmentDialog(store: ClinicDesktopStore, isAr: Boolean, onDismiss: () -> Unit) {
    var selectedPatient by remember { mutableStateOf(store.selectedPatient ?: store.patients.firstOrNull()) }
    var selectedService by remember { mutableStateOf(store.servicesList.firstOrNull()) }
    var date by remember { mutableStateOf(store.calendarDate.toString()) }
    var startTime by remember { mutableStateOf("10:00") }
    var durationStr by remember(selectedService) { mutableStateOf((selectedService?.durationMinutes ?: 30).toString()) }
    var notes by remember { mutableStateOf("") }

    val conflicts = remember(date, startTime, durationStr) {
        runCatching {
            val dur = durationStr.toIntOrNull() ?: 30
            val end = com.drmaysam.clinic.core.ClinicFormatter.computeEndTime(startTime, dur)
            store.appointmentRepo.hasConflict(date, startTime, end)
        }.getOrDefault(emptyList())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAr) "حجز موعد جديد" else "Book New Appointment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (store.patients.isEmpty()) {
                    Text(if (isAr) "يجب إضافة مريض أولاً." else "Add a patient first.")
                } else {
                    var pMenu by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(onClick = { pMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(selectedPatient?.let { "${it.fullName} (${it.fileNumber})" } ?: "")
                        }
                        DropdownMenu(expanded = pMenu, onDismissRequest = { pMenu = false }) {
                            store.patients.forEach { p ->
                                DropdownMenuItem(text = { Text("${p.fullName} (${p.fileNumber})") }, onClick = {
                                    selectedPatient = p
                                    pMenu = false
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
                                    selectedService = srv
                                    durationStr = srv.durationMinutes.toString()
                                    sMenu = false
                                })
                            }
                        }
                    }

                    OutlinedTextField(date, { date = it }, label = { Text(if (isAr) "التاريخ (YYYY-MM-DD)" else "Date") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(startTime, { startTime = it }, label = { Text(if (isAr) "البداية (HH:mm)" else "Start (HH:mm)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(durationStr, { if (it.all(Char::isDigit)) durationStr = it }, label = { Text(if (isAr) "المدة (دقيقة)" else "Duration (min)") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(notes, { notes = it }, label = { Text(if (isAr) "ملاحظات" else "Notes") }, modifier = Modifier.fillMaxWidth())

                    if (conflicts.isNotEmpty()) {
                        Surface(
                            color = ClinicColors.SoftBlush,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, ClinicColors.ClinicalCrimson)
                        ) {
                            Text(
                                text = if (isAr) "تنبيه تعارض: يوجد موعد للمريض ${conflicts.first().patientName} (${conflicts.first().startTime}-${conflicts.first().endTime})"
                                else "Conflict alert: overlaps with ${conflicts.first().patientName}",
                                color = ClinicColors.ClinicalCrimson,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (selectedPatient != null) {
                Button(
                    onClick = {
                        val ok = store.bookAppointment(
                            patientId = selectedPatient!!.id,
                            serviceId = selectedService?.id,
                            date = date,
                            startTime = startTime,
                            durationMinutes = durationStr.toIntOrNull() ?: 30,
                            notes = notes
                        )
                        if (ok) onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                ) {
                    Text(if (isAr) "تأكيد الحجز" else "Book")
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") }
        }
    )
}
