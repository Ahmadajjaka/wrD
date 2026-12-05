package com.drmaysam.clinic.desktopui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AnimatedDmToothLogo(
    size: Dp = 84.dp,
    animate: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "dm_logo_pulse")
    val scale by if (animate) {
        infiniteTransition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "scale"
        )
    } else {
        androidx.compose.runtime.mutableStateOf(1f)
    }
    val glowAlpha by if (animate) {
        infiniteTransition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.65f,
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow"
        )
    } else {
        androidx.compose.runtime.mutableStateOf(0.35f)
    }

    Box(
        modifier = Modifier.size(size).scale(scale),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height

            // Soft Blush Halo
            drawCircle(
                color = ClinicColors.SoftBlush.copy(alpha = glowAlpha),
                radius = w * 0.48f
            )

            // Ivory Medal Card
            drawRoundRect(
                color = ClinicColors.Ivory,
                topLeft = Offset(w * 0.08f, h * 0.08f),
                size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.84f),
                cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
            )
            drawRoundRect(
                color = ClinicColors.ChampagneGold,
                topLeft = Offset(w * 0.08f, h * 0.08f),
                size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.84f),
                cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
                style = Stroke(width = w * 0.028f)
            )

            // Stylized Tooth Silhouette
            val toothPath = Path().apply {
                moveTo(w * 0.50f, h * 0.25f)
                cubicTo(w * 0.36f, h * 0.14f, w * 0.22f, h * 0.24f, w * 0.27f, h * 0.50f)
                lineTo(w * 0.34f, h * 0.78f)
                quadraticTo(w * 0.38f, h * 0.82f, w * 0.44f, h * 0.72f)
                lineTo(w * 0.50f, h * 0.61f)
                lineTo(w * 0.56f, h * 0.72f)
                quadraticTo(w * 0.62f, h * 0.82f, w * 0.66f, h * 0.78f)
                lineTo(w * 0.73f, h * 0.50f)
                cubicTo(w * 0.78f, h * 0.24f, w * 0.64f, h * 0.14f, w * 0.50f, h * 0.25f)
                close()
            }

            drawPath(
                path = toothPath,
                brush = Brush.linearGradient(
                    colors = listOf(ClinicColors.ChampagneGold, ClinicColors.ChampagneGoldDark)
                )
            )
        }

        Text(
            text = "DM",
            color = Color.White,
            fontSize = (size.value * 0.24f).sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif
        )
    }
}
