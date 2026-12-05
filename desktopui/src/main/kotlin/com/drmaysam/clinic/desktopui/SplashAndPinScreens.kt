package com.drmaysam.clinic.desktopui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drmaysam.clinic.core.AppLanguage
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class AmbientParticle(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val driftSpeed: Float,
    val phase: Float,
    val isBlush: Boolean
)

@Composable
fun SplashScreen(
    store: ClinicDesktopStore,
    onFinished: () -> Unit
) {
    val isAr = store.settings.language == AppLanguage.AR
    val timeline = remember { Animatable(0f) }
    var animationCompleted by remember { mutableStateOf(false) }
    var skipped by remember { mutableStateOf(false) }
    var showSkipButton by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(store.settings.startupSoundMuted) }
    val soundPlayer = remember { StartupSoundPlayer(initialMuted = store.settings.startupSoundMuted) }

    val particles = remember {
        List(20) { idx ->
            AmbientParticle(
                xFraction = ((idx * 37 + 13) % 100) / 100f,
                yFraction = ((idx * 53 + 19) % 100) / 100f,
                radiusDp = 1.6f + (idx % 4) * 0.8f,
                driftSpeed = 0.04f + (idx % 5) * 0.015f,
                phase = idx * 0.7f,
                isBlush = idx % 3 == 0
            )
        }
    }

    DisposableEffect(Unit) {
        soundPlayer.playOnce()
        onDispose { soundPlayer.stop() }
    }

    LaunchedEffect(Unit) {
        delay(2000)
        showSkipButton = true
    }

    LaunchedEffect(Unit) {
        timeline.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 8200, easing = LinearEasing)
        )
        animationCompleted = true
    }

    LaunchedEffect(animationCompleted, skipped, store.isDatabaseReady) {
        if ((animationCompleted || skipped) && store.isDatabaseReady) {
            soundPlayer.stop()
            onFinished()
        }
    }

    val p = timeline.value

    fun segment(start: Float, end: Float): Float =
        ((p - start) / (end - start)).coerceIn(0f, 1f)

    fun smooth(x: Float): Float = x * x * (3f - 2f * x)

    // Scene 1: Opening light & particles (0.00 -> 0.16)
    val openingGlow = smooth(segment(0.02f, 0.22f))
    val lightSweep = smooth(segment(0.03f, 0.30f))

    // Scene 2: Tooth stroke + D & M formation + metallic fill (0.14 -> 0.50)
    val outlineProgress = smooth(segment(0.14f, 0.36f))
    val monogramProgress = smooth(segment(0.27f, 0.45f))
    val fillAlpha = smooth(segment(0.35f, 0.52f))

    // Scene 3: Brand rise + letter-by-letter DR. MAYSAM + subtitle + gold line (0.48 -> 0.78)
    val riseProgress = smooth(segment(0.48f, 0.62f))
    val brandTextProgress = segment(0.54f, 0.72f)
    val subtitleAlpha = smooth(segment(0.65f, 0.76f))
    val goldLineProgress = smooth(segment(0.60f, 0.78f))

    // Scene 4: Reflection sweep & gentle exit fade (0.78 -> 1.00)
    val reflectionSweep = if (p in 0.77f..0.94f) segment(0.77f, 0.93f) else -1f
    val sceneAlpha = 1f - smooth(segment(0.95f, 1.00f))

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
        // Scene 1 & ongoing ambient Champagne Gold light sweep + subtle floating particles
        Canvas(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = sceneAlpha }) {
            val w = size.width
            val h = size.height

            // Champagne Gold light ribbon passing softly across center
            val beamCenter = w * (-0.15f + lightSweep * 1.3f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ClinicColors.ChampagneGold.copy(alpha = 0.14f * openingGlow),
                        ClinicColors.SoftBlush.copy(alpha = 0.08f * openingGlow),
                        Color.Transparent
                    ),
                    center = Offset(beamCenter, h * 0.48f),
                    radius = w * 0.42f
                ),
                radius = w * 0.42f,
                center = Offset(beamCenter, h * 0.48f)
            )

            // Ambient soft glow halo around center composition
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ClinicColors.SoftBlush.copy(alpha = 0.22f * fillAlpha),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.44f),
                    radius = w * 0.26f
                ),
                radius = w * 0.26f,
                center = Offset(w * 0.5f, h * 0.44f)
            )

            // Delicate floating pearl/gold particles
            val particleMasterAlpha = smooth(segment(0.03f, 0.16f))
            particles.forEach { pt ->
                val driftY = (pt.yFraction - p * pt.driftSpeed + 1f) % 1f
                val swayX = pt.xFraction + sin(p * 2f * PI.toFloat() + pt.phase) * 0.015f
                val twinkle = 0.25f + 0.55f * (0.5f + 0.5f * cos(p * 6f + pt.phase))
                drawCircle(
                    color = (if (pt.isBlush) ClinicColors.SoftBlush else ClinicColors.ChampagneGold)
                        .copy(alpha = (0.36f * twinkle * particleMasterAlpha).coerceIn(0f, 1f)),
                    radius = pt.radiusDp.dp.toPx(),
                    center = Offset(swayX * w, driftY * h)
                )
            }
        }

        // Top-right Mute + Delayed Skip controls
        Row(
            modifier = Modifier.align(Alignment.TopEnd).padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    val nextMuted = store.toggleStartupSoundMuted()
                    muted = nextMuted
                    soundPlayer.setMuted(nextMuted)
                },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ClinicColors.BorderHairline)
            ) {
                Icon(
                    imageVector = if (muted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                    contentDescription = null,
                    tint = ClinicColors.ChampagneGoldDark,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (muted) {
                        if (isAr) "إلغاء الكتم" else "Unmute"
                    } else {
                        if (isAr) "كتم الصوت" else "Mute"
                    },
                    fontSize = 12.sp,
                    color = ClinicColors.DeepCharcoal
                )
            }

            AnimatedVisibility(
                visible = showSkipButton,
                enter = fadeIn(tween(400)),
                exit = fadeOut()
            ) {
                OutlinedButton(
                    onClick = { skipped = true },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ClinicColors.ChampagneGold.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = if (isAr) "تخطي" else "Skip",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ClinicColors.ChampagneGoldDark
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = null,
                        tint = ClinicColors.ChampagneGoldDark,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Center Brand Composition
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .graphicsLayer { alpha = sceneAlpha }
                .offset { IntOffset(0, ((1f - riseProgress) * 46f).roundToInt()) }
        ) {
            AnimatedDmToothLogo(
                size = 168.dp,
                animate = false,
                outlineProgress = outlineProgress,
                monogramProgress = monogramProgress,
                fillAlpha = fillAlpha,
                reflectionSweep = reflectionSweep,
                showFrame = false
            )

            Spacer(Modifier.height(14.dp))

            // Force LTR for "DR. MAYSAM" letter-by-letter reveal even when app language is Arabic
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                val brand = "DR. MAYSAM"
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    brand.forEachIndexed { idx, ch ->
                        val startFrac = idx.toFloat() / brand.length
                        val chProg = ((brandTextProgress - startFrac * 0.72f) / 0.28f).coerceIn(0f, 1f)
                        val eased = smooth(chProg)
                        Text(
                            text = ch.toString(),
                            fontSize = 38.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Serif,
                            letterSpacing = 4.sp,
                            color = ClinicColors.DeepCharcoal,
                            modifier = Modifier.graphicsLayer {
                                alpha = eased
                                translationY = (1f - eased) * 14f
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Horizontal gold accent line drawing outward beneath the brand
            Box(
                modifier = Modifier.width(290.dp).height(2.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val lineW = size.width * goldLineProgress
                    if (lineW > 1f) {
                        val startX = (size.width - lineW) * 0.5f
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    ClinicColors.ChampagneGold,
                                    ClinicColors.ChampagneGoldDark,
                                    ClinicColors.ChampagneGold,
                                    Color.Transparent
                                )
                            ),
                            start = Offset(startX, size.height * 0.5f),
                            end = Offset(startX + lineW, size.height * 0.5f),
                            strokeWidth = 2.4f
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "DENTAL CLINIC MANAGEMENT",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 3.5.sp,
                color = ClinicColors.ChampagneGoldDark,
                modifier = Modifier.graphicsLayer { alpha = subtitleAlpha }
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "د. ميسم ماهر حج حمدو",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = ClinicColors.MutedTaupe,
                modifier = Modifier.graphicsLayer { alpha = subtitleAlpha }
            )

            if (skipped && !store.isDatabaseReady) {
                Spacer(Modifier.height(18.dp))
                Text(
                    text = if (isAr) "جارٍ تهيئة قاعدة البيانات الآمنة..." else "Preparing encrypted clinic database...",
                    fontSize = 12.sp,
                    color = ClinicColors.MutedTaupe
                )
            }
            store.startupInitError?.let { err ->
                Spacer(Modifier.height(14.dp))
                Text(
                    text = err,
                    fontSize = 12.sp,
                    color = ClinicColors.ClinicalCrimson
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
            modifier = Modifier.width(500.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = ClinicColors.PureCream),
            border = BorderStroke(1.dp, ClinicColors.ChampagneGold.copy(alpha = 0.55f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(32.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedDmToothLogo(size = 82.dp, animate = false)
                Spacer(Modifier.height(12.dp))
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
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = ClinicColors.BorderHairline)
                Spacer(Modifier.height(16.dp))

                if (store.needsFirstRunPins) {
                    var adminUsername by remember { mutableStateOf("dr.maysam") }
                    var adminNameAr by remember { mutableStateOf("د. ميسم ماهر حج حمدو") }
                    var adminNameEn by remember { mutableStateOf("Dr. Maysam Haj Hamdo") }
                    var adminSecret by remember { mutableStateOf("") }
                    var secretarySecret by remember { mutableStateOf("") }
                    var showAdminSecret by remember { mutableStateOf(false) }

                    Text(s.firstRunSetupTitle, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        s.firstRunSetupDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ClinicColors.MutedTaupe
                    )
                    Spacer(Modifier.height(14.dp))

                    OutlinedTextField(
                        value = adminNameAr,
                        onValueChange = { adminNameAr = it },
                        label = { Text(if (isAr) "اسم الطبيبة المديرة" else "Director Name (AR)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = adminUsername,
                        onValueChange = { adminUsername = it.trim() },
                        label = { Text(s.usernameLabel) },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = adminSecret,
                        onValueChange = { if (it.length <= 64) adminSecret = it },
                        label = { Text(s.adminPinLabel) },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showAdminSecret = !showAdminSecret }) {
                                Icon(
                                    if (showAdminSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        visualTransformation = if (showAdminSecret) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = secretarySecret,
                        onValueChange = { if (it.length <= 64) secretarySecret = it },
                        label = { Text(s.secretaryPinLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            store.setupInitialAdmin(
                                adminUsername = adminUsername,
                                adminDisplayNameAr = adminNameAr,
                                adminDisplayNameEn = adminNameEn,
                                adminSecret = adminSecret,
                                secretaryUsername = "secretary",
                                secretarySecret = secretarySecret.ifBlank { null }
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ClinicColors.ChampagneGold)
                    ) {
                        Text(s.savePinsAndStart, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    val activeUsers = remember(store.usersList) {
                        store.usersList.filter { it.isActive }
                    }
                    var usernameInput by remember(activeUsers) {
                        mutableStateOf(activeUsers.firstOrNull()?.username.orEmpty())
                    }
                    var secretInput by remember { mutableStateOf("") }
                    var showSecret by remember { mutableStateOf(false) }

                    if (activeUsers.isNotEmpty()) {
                        Text(s.selectAccount, style = MaterialTheme.typography.labelLarge, color = ClinicColors.MutedTaupe)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeUsers.forEach { user ->
                                val selected = user.username.equals(usernameInput.trim(), ignoreCase = true)
                                Surface(
                                    modifier = Modifier.clickable {
                                        usernameInput = user.username
                                        store.toastMessage = null
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) ClinicColors.ChampagneGoldSoft else ClinicColors.Ivory,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) ClinicColors.ChampagneGold else ClinicColors.BorderHairline
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Person,
                                            contentDescription = null,
                                            tint = if (selected) ClinicColors.ChampagneGoldDark else ClinicColors.MutedTaupe,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Column {
                                            Text(
                                                text = if (isAr) user.displayNameAr else user.displayNameEn,
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = "${user.username} • ${if (isAr) user.role.titleAr else user.role.titleEn}",
                                                fontSize = 10.sp,
                                                color = ClinicColors.MutedTaupe
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }

                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = { usernameInput = it },
                        label = { Text(s.usernameLabel) },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = secretInput,
                        onValueChange = { if (it.length <= 64) secretInput = it },
                        label = { Text(s.secretPasswordLabel) },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showSecret = !showSecret }) {
                                Icon(
                                    if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onPreviewKeyEvent { ev ->
                                if (ev.type == KeyEventType.KeyDown && ev.key == Key.Enter && usernameInput.isNotBlank() && secretInput.length >= 4) {
                                    store.loginWithUsernameAndSecret(usernameInput, secretInput)
                                    true
                                } else {
                                    false
                                }
                            }
                    )

                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = { store.loginWithUsernameAndSecret(usernameInput, secretInput) },
                        enabled = usernameInput.isNotBlank() && secretInput.length >= 4,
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
