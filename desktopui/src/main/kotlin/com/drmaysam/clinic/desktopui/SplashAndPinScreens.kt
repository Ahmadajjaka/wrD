package com.drmaysam.clinic.desktopui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drmaysam.clinic.core.AppLanguage
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val s = LocalClinicStrings.current
    LaunchedEffect(Unit) {
        delay(1800)
        onFinished()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(ClinicColors.PureCream, ClinicColors.PearlWhite, ClinicColors.Ivory)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedDmToothLogo(size = 132.dp, animate = true)
            Spacer(Modifier.height(24.dp))
            Text(
                text = s.clinicBrand,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                color = ClinicColors.DeepCharcoal,
                letterSpacing = 3.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = s.doctorTitle,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = ClinicColors.ChampagneGoldDark
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = s.systemSubtitle,
                fontSize = 13.sp,
                color = ClinicColors.MutedTaupe
            )
            Spacer(Modifier.height(28.dp))
            LinearProgressIndicator(
                modifier = Modifier.width(240.dp).height(4.dp),
                color = ClinicColors.ChampagneGold,
                trackColor = ClinicColors.WarmBeige
            )
        }
    }
}

@Composable
fun PinAuthScreen(store: ClinicDesktopStore) {
    val s = LocalClinicStrings.current
    val isAr = store.settings.language == AppLanguage.AR

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(ClinicColors.PearlWhite, ClinicColors.Ivory))),
        contentAlignment = Alignment.Center
    ) {
        // Language quick toggle in corner
        Row(
            modifier = Modifier.align(Alignment.TopEnd).padding(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = { store.toggleLanguage() }) {
                Icon(Icons.Default.Language, contentDescription = null, tint = ClinicColors.ChampagneGoldDark)
                Spacer(Modifier.width(6.dp))
                Text(if (isAr) "English (LTR)" else "العربية (RTL)", color = ClinicColors.DeepCharcoal)
            }
        }

        Card(
            modifier = Modifier.width(460.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = ClinicColors.PureCream),
            border = BorderStroke(1.dp, ClinicColors.ChampagneGold.copy(alpha = 0.55f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedDmToothLogo(size = 76.dp, animate = false)
                Spacer(Modifier.height(14.dp))
                Text(
                    text = s.clinicBrand,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    color = ClinicColors.DeepCharcoal
                )
                Text(
                    text = s.doctorTitle,
                    fontSize = 14.sp,
                    color = ClinicColors.ChampagneGoldDark
                )
                Spacer(Modifier.height(18.dp))
                HorizontalDivider(color = ClinicColors.BorderHairline)
                Spacer(Modifier.height(18.dp))

                if (store.needsFirstRunPins) {
                    var adminPin by remember { mutableStateOf("") }
                    var secretaryPin by remember { mutableStateOf("") }
                    Text(s.firstRunSetupTitle, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        s.firstRunSetupDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ClinicColors.MutedTaupe
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = adminPin,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 8) adminPin = it },
                        label = { Text(s.adminPinLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = secretaryPin,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 8) secretaryPin = it },
                        label = { Text(s.secretaryPinLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { store.setupInitialPins(adminPin, secretaryPin) },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                    ) {
                        Text(s.savePinsAndStart)
                    }
                } else {
                    var selectedUserId by remember(store.usersList) {
                        mutableStateOf(store.usersList.firstOrNull()?.id.orEmpty())
                    }
                    var pinInput by remember { mutableStateOf("") }

                    Text(s.selectAccount, style = MaterialTheme.typography.labelLarge, color = ClinicColors.MutedTaupe)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        store.usersList.forEach { user ->
                            val selected = user.id == selectedUserId
                            Surface(
                                modifier = Modifier.weight(1f).clickable { selectedUserId = user.id },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) ClinicColors.ChampagneGoldSoft else ClinicColors.Ivory,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) ClinicColors.ChampagneGold else ClinicColors.BorderHairline
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        tint = if (selected) ClinicColors.ChampagneGoldDark else ClinicColors.MutedTaupe,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isAr) user.displayNameAr else user.displayNameEn,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 8) pinInput = it },
                        label = { Text(s.enterPin) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            if (pinInput.isNotEmpty()) {
                                IconButton(onClick = { pinInput = pinInput.dropLast(1) }) {
                                    Icon(Icons.Default.Backspace, contentDescription = null)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(12.dp))
                    // Numeric Desktop Keypad
                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("C", "0", "⌫")
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        rows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { key ->
                                    OutlinedButton(
                                        onClick = {
                                            when (key) {
                                                "C" -> pinInput = ""
                                                "⌫" -> if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                                                else -> if (pinInput.length < 8) pinInput += key
                                            }
                                        },
                                        modifier = Modifier.weight(1f).height(40.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(key, fontWeight = FontWeight.SemiBold, color = ClinicColors.DeepCharcoal)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { store.loginWithPin(selectedUserId, pinInput) },
                        enabled = pinInput.length >= 4 && selectedUserId.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                    ) {
                        Text(s.unlock, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                AnimatedVisibility(
                    visible = store.toastMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Text(
                        text = store.toastMessage.orEmpty(),
                        color = if (store.toastIsError) ClinicColors.ClinicalCrimson else ClinicColors.ClinicalSage,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
        }
    }
}
