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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Luxury 3D Metallic Champagne-Gold tooth emblem with integrated D & M monogram.
 * Supports both static/ambient sidebar usage and progressive PathMeasure formation
 * + specular reflection sweeps for the cinematic startup SplashScreen.
 */
@Composable
fun AnimatedDmToothLogo(
    size: Dp = 84.dp,
    animate: Boolean = true,
    outlineProgress: Float = 1f,
    monogramProgress: Float = 1f,
    fillAlpha: Float = 1f,
    reflectionSweep: Float = -1f,
    showFrame: Boolean = true
) {
    val infiniteTransition = rememberInfiniteTransition(label = "dm_logo_pulse")
    val scale by if (animate) {
        infiniteTransition.animateFloat(
            initialValue = 0.975f,
            targetValue = 1.025f,
            animationSpec = infiniteRepeatable(
                animation = tween(1900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "scale"
        )
    } else {
        remember { mutableStateOf(1f) }
    }
    val glowAlpha by if (animate) {
        infiniteTransition.animateFloat(
            initialValue = 0.16f,
            targetValue = 0.36f,
            animationSpec = infiniteRepeatable(
                animation = tween(1900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow"
        )
    } else {
        remember { mutableStateOf(0.20f) }
    }

    val toothSegment = remember { Path() }
    val dSegment = remember { Path() }
    val mSegment = remember { Path() }
    val measure = remember { PathMeasure() }

    Box(
        modifier = Modifier.size(size).scale(scale),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height

            if (showFrame) {
                drawCircle(
                    color = ClinicColors.SoftBlush.copy(alpha = glowAlpha),
                    radius = w * 0.48f
                )
                drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(ClinicColors.PureCream, ClinicColors.Ivory)
                    ),
                    topLeft = Offset(w * 0.06f, h * 0.06f),
                    size = Size(w * 0.88f, h * 0.88f),
                    cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
                )
                drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(
                            ClinicColors.ChampagneGold.copy(alpha = 0.85f),
                            ClinicColors.ChampagneGoldDark.copy(alpha = 0.65f)
                        )
                    ),
                    topLeft = Offset(w * 0.06f, h * 0.06f),
                    size = Size(w * 0.88f, h * 0.88f),
                    cornerRadius = CornerRadius(w * 0.24f, w * 0.24f),
                    style = Stroke(width = (w * 0.022f).coerceAtLeast(1.4f))
                )
            }

            val toothPath = AnatomicalToothGeometry.buildBrandToothPath(w, h)
            val dPath = AnatomicalToothGeometry.buildBrandDPath(w, h)
            val mPath = AnatomicalToothGeometry.buildBrandMPath(w, h)

            // Subtle 3D elevation shadow beneath the tooth
            if (fillAlpha > 0.02f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ClinicColors.ChampagneGoldDark.copy(alpha = 0.16f * fillAlpha),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.50f, h * 0.58f),
                        radius = w * 0.42f
                    ),
                    radius = w * 0.42f,
                    center = Offset(w * 0.50f, h * 0.58f)
                )

                // 3D Metallic Champagne Gold tooth surface fill
                drawPath(
                    path = toothPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFE9D29B).copy(alpha = fillAlpha),
                            ClinicColors.ChampagneGold.copy(alpha = fillAlpha),
                            Color(0xFFB18940).copy(alpha = fillAlpha),
                            ClinicColors.ChampagneGoldDark.copy(alpha = fillAlpha)
                        ),
                        start = Offset(w * 0.20f, h * 0.12f),
                        end = Offset(w * 0.82f, h * 0.88f)
                    )
                )

                // Delicate interior bevel & light reflection sweep
                clipPath(toothPath) {
                    drawLine(
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.45f * fillAlpha),
                                Color.Transparent
                            )
                        ),
                        start = Offset(w * 0.24f, h * 0.18f),
                        end = Offset(w * 0.44f, h * 0.58f),
                        strokeWidth = w * 0.07f,
                        cap = StrokeCap.Round
                    )

                    if (reflectionSweep in 0f..1.3f) {
                        val sheenX = w * (-0.3f + reflectionSweep * 1.6f)
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.58f * fillAlpha),
                                    Color.Transparent
                                ),
                                start = Offset(sheenX - w * 0.16f, 0f),
                                end = Offset(sheenX + w * 0.16f, h)
                            ),
                            start = Offset(sheenX, -h * 0.1f),
                            end = Offset(sheenX - w * 0.18f, h * 1.1f),
                            strokeWidth = w * 0.18f
                        )
                    }
                }
            }

            // Progressive outline drawing (PathMeasure) for Scene 2 logo formation
            val clampedOutline = outlineProgress.coerceIn(0f, 1f)
            if (clampedOutline > 0.001f) {
                measure.setPath(toothPath, false)
                toothSegment.reset()
                measure.getSegment(0f, measure.length * clampedOutline, toothSegment, true)
                drawPath(
                    path = toothSegment,
                    brush = Brush.linearGradient(
                        listOf(Color(0xFFDFBE76), ClinicColors.ChampagneGoldDark)
                    ),
                    style = Stroke(
                        width = (w * 0.026f).coerceAtLeast(1.8f),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            // Progressive "D" and "M" monogram lines integrated inside the tooth
            val clampedMono = monogramProgress.coerceIn(0f, 1f)
            if (clampedMono > 0.001f) {
                val monoColor = if (fillAlpha > 0.45f) {
                    ClinicColors.PearlWhite.copy(alpha = 0.96f)
                } else {
                    ClinicColors.ChampagneGoldDark
                }
                val monoStroke = Stroke(
                    width = (w * 0.030f).coerceAtLeast(1.7f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )

                measure.setPath(dPath, false)
                dSegment.reset()
                measure.getSegment(0f, measure.length * clampedMono, dSegment, true)
                drawPath(path = dSegment, color = monoColor, style = monoStroke)

                measure.setPath(mPath, false)
                mSegment.reset()
                measure.getSegment(0f, measure.length * clampedMono, mSegment, true)
                drawPath(path = mSegment, color = monoColor, style = monoStroke)
            }
        }
    }
}
