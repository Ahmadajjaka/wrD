package com.drmaysam.clinic.desktopui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drmaysam.clinic.core.AppLanguage
import com.drmaysam.clinic.core.CurrencyCode
import com.drmaysam.clinic.core.Permission
import com.drmaysam.clinic.security.AccessControl
import kotlinx.coroutines.delay

private data class NavEntry(
    val screen: DesktopScreen,
    val label: String,
    val icon: ImageVector,
    val visible: Boolean = true
)

@Composable
fun DesktopWorkspaceShell(store: ClinicDesktopStore) {
    val s = LocalClinicStrings.current
    val isAr = store.settings.language == AppLanguage.AR
    val user = store.currentUser

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            store.checkAutoLock()
        }
    }

    val navItems = listOf(
        NavEntry(DesktopScreen.DASHBOARD, s.navDashboard, Icons.Default.Dashboard, true),
        NavEntry(DesktopScreen.PATIENTS, s.navPatients, Icons.Default.People, true),
        NavEntry(DesktopScreen.APPOINTMENTS, s.navAppointments, Icons.Default.CalendarMonth, true),
        NavEntry(DesktopScreen.VISITS, s.navVisits, Icons.Default.Medication, AccessControl.hasPermission(user, Permission.EDIT_MEDICAL_RECORDS)),
        NavEntry(DesktopScreen.DENTAL_CHART, s.navDentalChart, Icons.Default.MedicalServices, AccessControl.hasPermission(user, Permission.EDIT_DENTAL_CHART)),
        NavEntry(DesktopScreen.SERVICES, s.navServices, Icons.Default.ReceiptLong, AccessControl.hasPermission(user, Permission.MANAGE_SERVICES)),
        NavEntry(DesktopScreen.ACCOUNTING, s.navAccounting, Icons.Default.AccountBalanceWallet, store.canViewFinancials()),
        NavEntry(DesktopScreen.REPORTS, s.navReports, Icons.Default.BarChart, store.canViewFinancials()),
        NavEntry(DesktopScreen.BACKUP, s.navBackup, Icons.Default.Backup, AccessControl.hasPermission(user, Permission.MANAGE_BACKUPS)),
        NavEntry(DesktopScreen.SETTINGS, s.navSettings, Icons.Default.Settings, AccessControl.hasPermission(user, Permission.MANAGE_SETTINGS))
    ).filter { it.visible }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(ClinicColors.PearlWhite)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press || event.type == PointerEventType.Move) {
                            store.recordUserActivity()
                        }
                    }
                }
            }
    ) {
        // Luxury Fixed Sidebar
        Surface(
            modifier = Modifier.width(248.dp).fillMaxHeight(),
            color = ClinicColors.Ivory,
            border = BorderStroke(1.dp, ClinicColors.BorderHairline)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                    ) {
                        AnimatedDmToothLogo(size = 46.dp, animate = false)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                s.clinicBrand,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Serif,
                                fontSize = 16.sp,
                                color = ClinicColors.DeepCharcoal
                            )
                            Text(
                                s.doctorTitle,
                                fontSize = 11.sp,
                                color = ClinicColors.ChampagneGoldDark
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = ClinicColors.BorderHairline)
                    Spacer(Modifier.height(14.dp))

                    navItems.forEach { item ->
                        val active = store.currentScreen == item.screen
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable {
                                    store.recordUserActivity()
                                    store.currentScreen = item.screen
                                    store.refreshAllData()
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) ClinicColors.ChampagneGold else Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = if (active) Color.White else ClinicColors.ChampagneGoldDark,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = item.label,
                                    color = if (active) Color.White else ClinicColors.DeepCharcoal,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                // Active Operator & Lock Footer
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ClinicColors.PureCream,
                    border = BorderStroke(1.dp, ClinicColors.BorderHairline)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (isAr) user?.displayNameAr.orEmpty() else user?.displayNameEn.orEmpty(),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = if (isAr) user?.role?.titleAr.orEmpty() else user?.role?.titleEn.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = ClinicColors.ChampagneGoldDark
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { store.lockSession() },
                            modifier = Modifier.fillMaxWidth().height(34.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.lockApp, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Main Content Column
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            // Top Desktop Search & Utility Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = ClinicColors.PureCream,
                border = BorderStroke(1.dp, ClinicColors.BorderHairline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                        OutlinedTextField(
                            value = store.globalSearchQuery,
                            onValueChange = { store.updateGlobalSearch(it) },
                            placeholder = { Text(s.searchPlaceholder, fontSize = 13.sp) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ClinicColors.ChampagneGoldDark) },
                            trailingIcon = {
                                if (store.globalSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { store.updateGlobalSearch("") }) {
                                        Icon(Icons.Default.Close, contentDescription = null)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        )

                        DropdownMenu(
                            expanded = store.globalSearchResults.isNotEmpty(),
                            onDismissRequest = { store.updateGlobalSearch("") },
                            modifier = Modifier.width(440.dp)
                        ) {
                            store.globalSearchResults.forEach { p ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("${p.fullName} (${p.fileNumber})", fontWeight = FontWeight.Medium)
                                            Text(p.phone, color = ClinicColors.MutedTaupe)
                                        }
                                    },
                                    onClick = { store.openPatientWorkspace(p.id) }
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        var showNotifs by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { showNotifs = true }) {
                                BadgedBox(
                                    badge = {
                                        if (store.dueNotifications.isNotEmpty()) {
                                            Badge(containerColor = ClinicColors.ChampagneGold) {
                                                Text(store.dueNotifications.size.toString(), color = Color.White)
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Notifications, contentDescription = null, tint = ClinicColors.DeepCharcoal)
                                }
                            }
                            DropdownMenu(
                                expanded = showNotifs,
                                onDismissRequest = { showNotifs = false },
                                modifier = Modifier.width(320.dp)
                            ) {
                                if (store.dueNotifications.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text(if (isAr) "لا توجد تنبيهات مواعيد حالياً" else "No due reminders") },
                                        onClick = { showNotifs = false }
                                    )
                                } else {
                                    store.dueNotifications.forEach { n ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(if (isAr) n.titleAr else n.titleEn, fontWeight = FontWeight.Bold)
                                                    Text(if (isAr) n.messageAr else n.messageEn, fontSize = 12.sp)
                                                }
                                            },
                                            onClick = {
                                                store.appointmentRepo.markNotificationRead(n.id)
                                                store.refreshAllData()
                                                showNotifs = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Currency Toggle (SYP / USD)
                        OutlinedButton(onClick = { store.toggleCurrency() }) {
                            Text(
                                text = if (store.settings.activeCurrency == CurrencyCode.SYP) "SYP (ل.س)" else "USD ($)",
                                color = ClinicColors.ChampagneGoldDark,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Instant RTL/LTR Language Switcher
                        OutlinedButton(onClick = { store.toggleLanguage() }) {
                            Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "EN" else "عربي")
                        }
                    }
                }
            }

            // Toast Feedback Banner
            store.toastMessage?.let { msg ->
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = if (store.toastIsError) ClinicColors.SoftBlush else ClinicColors.ChampagneGoldSoft,
                    border = BorderStroke(
                        1.dp,
                        if (store.toastIsError) ClinicColors.ClinicalCrimson else ClinicColors.ChampagneGold
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = msg,
                            color = if (store.toastIsError) ClinicColors.ClinicalCrimson else ClinicColors.DeepCharcoal,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        IconButton(onClick = { store.toastMessage = null }, modifier = Modifier.size(22.dp)) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Screen Router
            Box(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                when (store.currentScreen) {
                    DesktopScreen.DASHBOARD -> DashboardScreen(store)
                    DesktopScreen.PATIENTS -> PatientsScreen(store)
                    DesktopScreen.APPOINTMENTS -> AppointmentsScreen(store)
                    DesktopScreen.VISITS -> VisitsScreen(store)
                    DesktopScreen.DENTAL_CHART -> DentalChartScreen(store)
                    DesktopScreen.SERVICES -> ServicesScreen(store)
                    DesktopScreen.ACCOUNTING -> AccountingScreen(store)
                    DesktopScreen.REPORTS -> ReportsScreen(store)
                    DesktopScreen.BACKUP -> BackupScreen(store)
                    DesktopScreen.SETTINGS -> SettingsScreen(store)
                }
            }
        }
    }
}

@Composable
fun LuxurySectionCard(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ClinicColors.PureCream),
        border = BorderStroke(1.dp, ClinicColors.BorderHairline)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = ClinicColors.DeepCharcoal)
                if (trailing != null) trailing()
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = ClinicColors.BorderHairline)
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}
