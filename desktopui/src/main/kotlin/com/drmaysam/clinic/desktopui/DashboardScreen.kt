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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drmaysam.clinic.core.AppLanguage
import com.drmaysam.clinic.core.AppointmentStatus
import com.drmaysam.clinic.core.ClinicFormatter

@Composable
fun DashboardScreen(store: ClinicDesktopStore) {
    val s = LocalClinicStrings.current
    val isAr = store.settings.language == AppLanguage.AR
    val m = store.dashboardMetrics
    val activeCur = store.settings.activeCurrency
    val rate = store.settings.exchangeRateSypPerUsd

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (isAr) "مرحباً ${store.settings.doctorNameAr}" else "Welcome, ${store.settings.doctorNameEn}",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = if (isAr) "ملخص العيادة اليومي — ${ClinicFormatter.todayDate()}" else "Clinic Daily Summary — ${ClinicFormatter.todayDate()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ClinicColors.MutedTaupe
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { store.currentScreen = DesktopScreen.PATIENTS },
                    colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                ) {
                    Text(if (isAr) "+ مريض جديد" else "+ New Patient")
                }
                OutlinedButton(onClick = { store.currentScreen = DesktopScreen.APPOINTMENTS }) {
                    Text(if (isAr) "+ حجز موعد" else "+ Book Appointment")
                }
            }
        }

        if (m != null) {
            // Clinical KPIs Row (6 metrics)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KpiCard(s.totalPatients, m.totalPatients.toString(), ClinicColors.ChampagneGoldSoft, Modifier.weight(1f))
                KpiCard(s.newPatientsToday, m.newPatientsToday.toString(), ClinicColors.Ivory, Modifier.weight(1f))
                KpiCard(s.todayAppointments, m.todayAppointmentsCount.toString(), ClinicColors.Ivory, Modifier.weight(1f))
                KpiCard(s.arrivedPatients, m.arrivedTodayCount.toString(), Color(0xFFE7F2EE), Modifier.weight(1f))
                KpiCard(s.noShowPatients, m.noShowTodayCount.toString(), ClinicColors.SoftBlush, Modifier.weight(1f))
                KpiCard(s.totalVisits, m.totalVisits.toString(), ClinicColors.Ivory, Modifier.weight(1f))
            }

            // Financial KPIs Row (5 metrics - only shown if user has financial permission)
            if (store.canViewFinancials()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KpiCard(
                        s.dailyRevenue,
                        ClinicFormatter.formatDualMoney(m.dailyRevenueSyp, activeCur, rate, store.settings.language),
                        ClinicColors.ChampagneGoldSoft,
                        Modifier.weight(1f)
                    )
                    KpiCard(
                        s.monthlyRevenue,
                        ClinicFormatter.formatDualMoney(m.monthlyRevenueSyp, activeCur, rate, store.settings.language),
                        ClinicColors.Ivory,
                        Modifier.weight(1f)
                    )
                    KpiCard(
                        s.collectedAmount,
                        ClinicFormatter.formatDualMoney(m.collectedAmountSyp, activeCur, rate, store.settings.language),
                        Color(0xFFE7F2EE),
                        Modifier.weight(1f)
                    )
                    KpiCard(
                        s.totalDebts,
                        ClinicFormatter.formatDualMoney(m.totalDebtsSyp, activeCur, rate, store.settings.language),
                        ClinicColors.SoftBlush,
                        Modifier.weight(1f)
                    )
                    KpiCard(
                        s.remainingBalance,
                        ClinicFormatter.formatDualMoney(m.remainingBalanceSyp, activeCur, rate, store.settings.language),
                        ClinicColors.Ivory,
                        Modifier.weight(1f)
                    )
                }
            }

            // Today's Appointments Table with direct Open Patient File
            LuxurySectionCard(
                title = "${s.todayAppointments} (${m.todayAppointments.size})",
                trailing = {
                    OutlinedButton(onClick = {
                        store.printService.printAppointmentsSchedule(
                            title = s.todayAppointments,
                            appointments = m.todayAppointments,
                            lang = store.settings.language,
                            showDialog = true
                        )
                    }) {
                        Text(s.print)
                    }
                }
            ) {
                if (m.todayAppointments.isEmpty()) {
                    Text(
                        text = if (isAr) "لا توجد مواعيد مسجلة لهذا اليوم حتى الآن." else "No appointments scheduled for today yet.",
                        color = ClinicColors.MutedTaupe,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        m.todayAppointments.forEach { ap ->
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
                                        Text("${ap.patientName} (${ap.patientFileNumber})", fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${ap.startTime} - ${ap.endTime}  |  ${ap.serviceName}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ClinicColors.MutedTaupe
                                        )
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

                                    Button(
                                        onClick = { store.openPatientWorkspace(ap.patientId) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                                    ) {
                                        Text(s.openPatientFile, fontSize = 12.sp)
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

@Composable
private fun KpiCard(title: String, value: String, bg: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = BorderStroke(1.dp, ClinicColors.BorderHairline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = ClinicColors.MutedTaupe, maxLines = 1)
            Spacer(Modifier.height(6.dp))
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ClinicColors.DeepCharcoal, maxLines = 1)
        }
    }
}
