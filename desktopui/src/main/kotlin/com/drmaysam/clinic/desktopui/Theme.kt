package com.drmaysam.clinic.desktopui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.drmaysam.clinic.core.AppLanguage
import com.drmaysam.clinic.core.ClinicStrings

object ClinicColors {
    val PearlWhite = Color(0xFFFAF8F5)
    val Ivory = Color(0xFFF4EFE6)
    val PureCream = Color(0xFFFFFFFF)
    val ChampagneGold = Color(0xFFC5A059)
    val ChampagneGoldDark = Color(0xFF9A7738)
    val ChampagneGoldSoft = Color(0xFFF3EBD8)
    val WarmBeige = Color(0xFFE6DCCF)
    val SoftBlush = Color(0xFFEED6D3)
    val BlushDark = Color(0xFFB36B68)
    val DeepCharcoal = Color(0xFF23201D)
    val MutedTaupe = Color(0xFF6E655D)
    val BorderHairline = Color(0xFFDDD2C3)
    val ClinicalSage = Color(0xFF3E7B67)
    val ClinicalAmber = Color(0xFFB87A2B)
    val ClinicalCrimson = Color(0xFFB34343)
}

private val LuxuryColorScheme = lightColorScheme(
    primary = ClinicColors.ChampagneGold,
    onPrimary = Color.White,
    primaryContainer = ClinicColors.ChampagneGoldSoft,
    onPrimaryContainer = ClinicColors.ChampagneGoldDark,
    secondary = ClinicColors.WarmBeige,
    onSecondary = ClinicColors.DeepCharcoal,
    secondaryContainer = ClinicColors.Ivory,
    onSecondaryContainer = ClinicColors.DeepCharcoal,
    tertiary = ClinicColors.SoftBlush,
    onTertiary = ClinicColors.DeepCharcoal,
    background = ClinicColors.PearlWhite,
    onBackground = ClinicColors.DeepCharcoal,
    surface = ClinicColors.PureCream,
    onSurface = ClinicColors.DeepCharcoal,
    surfaceVariant = ClinicColors.Ivory,
    onSurfaceVariant = ClinicColors.MutedTaupe,
    outline = ClinicColors.BorderHairline,
    error = ClinicColors.ClinicalCrimson
)

private val ClinicTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 11.sp)
)

private val ClinicShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp)
)

val LocalClinicStrings = staticCompositionLocalOf { ClinicStrings(AppLanguage.AR) }

@Composable
fun DrMaysamTheme(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val direction = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val strings = ClinicStrings(language)
    CompositionLocalProvider(
        LocalLayoutDirection provides direction,
        LocalClinicStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = LuxuryColorScheme,
            typography = ClinicTypography,
            shapes = ClinicShapes,
            content = content
        )
    }
}
