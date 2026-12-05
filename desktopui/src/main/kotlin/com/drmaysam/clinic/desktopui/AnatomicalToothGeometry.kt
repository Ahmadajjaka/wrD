package com.drmaysam.clinic.desktopui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import com.drmaysam.clinic.core.ToothCondition

enum class AnatomicalToothClass {
    INCISOR,
    CANINE,
    PREMOLAR,
    UPPER_MOLAR,
    LOWER_MOLAR
}

object AnatomicalToothGeometry {

    fun classifyFdi(fdi: Int): AnatomicalToothClass {
        val quadrant = fdi / 10
        val unit = fdi % 10
        val isUpper = quadrant in listOf(1, 2, 5, 6)
        val isDeciduous = quadrant in 5..8

        return if (isDeciduous) {
            when (unit) {
                1, 2 -> AnatomicalToothClass.INCISOR
                3 -> AnatomicalToothClass.CANINE
                4, 5 -> if (isUpper) AnatomicalToothClass.UPPER_MOLAR else AnatomicalToothClass.LOWER_MOLAR
                else -> AnatomicalToothClass.INCISOR
            }
        } else {
            when (unit) {
                1, 2 -> AnatomicalToothClass.INCISOR
                3 -> AnatomicalToothClass.CANINE
                4, 5 -> AnatomicalToothClass.PREMOLAR
                6, 7, 8 -> if (isUpper) AnatomicalToothClass.UPPER_MOLAR else AnatomicalToothClass.LOWER_MOLAR
                else -> AnatomicalToothClass.INCISOR
            }
        }
    }

    /**
     * Refined minimalist 3D anatomical tooth silhouette used for the DM luxury brand emblem.
     */
    fun buildBrandToothPath(w: Float, h: Float): Path {
        return Path().apply {
            // Smooth upper bicuspids depression -> left crown -> tapered root -> furcation -> right root -> right crown
            moveTo(w * 0.50f, h * 0.21f)
            cubicTo(w * 0.43f, h * 0.14f, w * 0.29f, h * 0.12f, w * 0.23f, h * 0.24f)
            cubicTo(w * 0.17f, h * 0.35f, w * 0.21f, h * 0.49f, w * 0.26f, h * 0.58f)
            cubicTo(w * 0.30f, h * 0.69f, w * 0.32f, h * 0.84f, w * 0.37f, h * 0.87f)
            cubicTo(w * 0.41f, h * 0.88f, w * 0.45f, h * 0.77f, w * 0.47f, h * 0.67f)
            quadraticTo(w * 0.50f, h * 0.61f, w * 0.53f, h * 0.67f)
            cubicTo(w * 0.55f, h * 0.77f, w * 0.59f, h * 0.88f, w * 0.63f, h * 0.87f)
            cubicTo(w * 0.68f, h * 0.84f, w * 0.70f, h * 0.69f, w * 0.74f, h * 0.58f)
            cubicTo(w * 0.79f, h * 0.49f, w * 0.83f, h * 0.35f, w * 0.77f, h * 0.24f)
            cubicTo(w * 0.71f, h * 0.12f, w * 0.57f, h * 0.14f, w * 0.50f, h * 0.21f)
            close()
        }
    }

    /**
     * Refined monogram letter 'D' path integrated inside the DM tooth logo.
     */
    fun buildBrandDPath(w: Float, h: Float): Path {
        return Path().apply {
            val left = w * 0.33f
            val mid = w * 0.485f
            val top = h * 0.315f
            val bottom = h * 0.505f
            moveTo(left, top)
            lineTo(left, bottom)
            lineTo(left + w * 0.065f, bottom)
            cubicTo(mid, bottom, mid, top, left + w * 0.065f, top)
            close()
        }
    }

    /**
     * Refined monogram letter 'M' path integrated inside the DM tooth logo.
     */
    fun buildBrandMPath(w: Float, h: Float): Path {
        return Path().apply {
            val left = w * 0.515f
            val right = w * 0.675f
            val center = (left + right) * 0.5f
            val top = h * 0.315f
            val bottom = h * 0.505f
            moveTo(left, bottom)
            lineTo(left + w * 0.015f, top)
            lineTo(center, top + h * 0.11f)
            lineTo(right - w * 0.015f, top)
            lineTo(right, bottom)
        }
    }

    /**
     * Builds clinically faithful anatomical silhouette for any FDI tooth.
     * Coordinates match standard orientation: for Upper arch, roots point UP and crown faces DOWN;
     * for Lower arch, crown faces UP and roots point DOWN.
     */
    fun buildClinicalToothOutline(fdi: Int, isUpper: Boolean, w: Float, h: Float): Path {
        val toothClass = classifyFdi(fdi)
        val unit = fdi % 10
        val isLeftSide = (fdi / 10) in listOf(2, 3, 6, 7)
        val tilt = if (isLeftSide) -0.02f else 0.02f

        fun y(ny: Float): Float = if (isUpper) (1f - ny) * h else ny * h
        fun x(nx: Float): Float = (nx.coerceIn(0.02f, 0.98f)) * w

        return when (toothClass) {
            AnatomicalToothClass.INCISOR -> {
                val crownWidth = if (unit == 1 && isUpper) 0.34f else if (unit == 2 && isUpper) 0.28f else 0.24f
                Path().apply {
                    moveTo(x(0.50f - crownWidth), y(0.11f))
                    quadraticTo(x(0.50f), y(0.07f), x(0.50f + crownWidth), y(0.11f))
                    cubicTo(x(0.50f + crownWidth + 0.04f), y(0.28f), x(0.68f), y(0.45f), x(0.63f), y(0.52f))
                    // Single tapering incisor root
                    cubicTo(x(0.60f), y(0.70f), x(0.55f + tilt), y(0.89f), x(0.50f + tilt * 1.5f), y(0.93f))
                    cubicTo(x(0.45f + tilt), y(0.89f), x(0.40f), y(0.70f), x(0.37f), y(0.52f))
                    cubicTo(x(0.32f), y(0.45f), x(0.50f - crownWidth - 0.04f), y(0.28f), x(0.50f - crownWidth), y(0.11f))
                    close()
                }
            }

            AnatomicalToothClass.CANINE -> {
                Path().apply {
                    // Pointed canine cusp apex
                    moveTo(x(0.50f), y(0.05f))
                    cubicTo(x(0.66f), y(0.11f), x(0.82f), y(0.26f), x(0.74f), y(0.47f))
                    lineTo(x(0.66f), y(0.53f))
                    // Long sturdy single canine root
                    cubicTo(x(0.63f), y(0.73f), x(0.56f + tilt), y(0.93f), x(0.50f + tilt * 1.6f), y(0.96f))
                    cubicTo(x(0.44f + tilt), y(0.93f), x(0.37f), y(0.73f), x(0.34f), y(0.53f))
                    lineTo(x(0.26f), y(0.47f))
                    cubicTo(x(0.18f), y(0.26f), x(0.34f), y(0.11f), x(0.50f), y(0.05f))
                    close()
                }
            }

            AnatomicalToothClass.PREMOLAR -> {
                val isBifurcated = isUpper && unit == 4
                Path().apply {
                    // Bicuspid occlusal contour
                    moveTo(x(0.23f), y(0.17f))
                    quadraticTo(x(0.36f), y(0.07f), x(0.50f), y(0.14f))
                    quadraticTo(x(0.64f), y(0.07f), x(0.77f), y(0.17f))
                    cubicTo(x(0.86f), y(0.30f), x(0.80f), y(0.46f), x(0.71f), y(0.52f))
                    if (isBifurcated) {
                        cubicTo(x(0.72f), y(0.72f), x(0.69f), y(0.90f), x(0.62f), y(0.92f))
                        cubicTo(x(0.57f), y(0.90f), x(0.54f), y(0.74f), x(0.50f), y(0.69f))
                        cubicTo(x(0.46f), y(0.74f), x(0.43f), y(0.90f), x(0.38f), y(0.92f))
                        cubicTo(x(0.31f), y(0.90f), x(0.28f), y(0.72f), x(0.29f), y(0.52f))
                    } else {
                        cubicTo(x(0.66f), y(0.72f), x(0.58f + tilt), y(0.91f), x(0.50f + tilt), y(0.94f))
                        cubicTo(x(0.42f + tilt), y(0.91f), x(0.34f), y(0.72f), x(0.29f), y(0.52f))
                    }
                    cubicTo(x(0.20f), y(0.46f), x(0.14f), y(0.30f), x(0.23f), y(0.17f))
                    close()
                }
            }

            AnatomicalToothClass.UPPER_MOLAR -> {
                // Broad multi-cuspal crown + 3 distinct roots (mesiobuccal, palatal, distobuccal)
                Path().apply {
                    moveTo(x(0.14f), y(0.16f))
                    quadraticTo(x(0.30f), y(0.07f), x(0.49f), y(0.15f))
                    quadraticTo(x(0.70f), y(0.07f), x(0.86f), y(0.16f))
                    cubicTo(x(0.93f), y(0.31f), x(0.88f), y(0.46f), x(0.79f), y(0.52f))
                    // Right root
                    cubicTo(x(0.82f), y(0.70f), x(0.84f), y(0.88f), x(0.76f), y(0.92f))
                    cubicTo(x(0.69f), y(0.91f), x(0.65f), y(0.76f), x(0.61f), y(0.67f))
                    // Central palatal root (longer)
                    cubicTo(x(0.58f), y(0.82f), x(0.55f), y(0.95f), x(0.50f), y(0.96f))
                    cubicTo(x(0.45f), y(0.95f), x(0.42f), y(0.82f), x(0.39f), y(0.67f))
                    // Left root
                    cubicTo(x(0.35f), y(0.76f), x(0.31f), y(0.91f), x(0.24f), y(0.92f))
                    cubicTo(x(0.16f), y(0.88f), x(0.18f), y(0.70f), x(0.21f), y(0.52f))
                    cubicTo(x(0.12f), y(0.46f), x(0.07f), y(0.31f), x(0.14f), y(0.16f))
                    close()
                }
            }

            AnatomicalToothClass.LOWER_MOLAR -> {
                // Wide rectangular occlusal crown + 2 distinct mesial/distal roots
                Path().apply {
                    moveTo(x(0.14f), y(0.16f))
                    quadraticTo(x(0.32f), y(0.08f), x(0.50f), y(0.15f))
                    quadraticTo(x(0.68f), y(0.08f), x(0.86f), y(0.16f))
                    cubicTo(x(0.93f), y(0.31f), x(0.88f), y(0.46f), x(0.79f), y(0.52f))
                    // Right root (slightly curved)
                    cubicTo(x(0.82f), y(0.72f), x(0.78f), y(0.91f), x(0.69f), y(0.94f))
                    cubicTo(x(0.61f), y(0.92f), x(0.57f), y(0.74f), x(0.50f), y(0.64f))
                    // Left root
                    cubicTo(x(0.43f), y(0.74f), x(0.39f), y(0.92f), x(0.31f), y(0.94f))
                    cubicTo(x(0.22f), y(0.91f), x(0.18f), y(0.72f), x(0.21f), y(0.52f))
                    cubicTo(x(0.12f), y(0.46f), x(0.07f), y(0.31f), x(0.14f), y(0.16f))
                    close()
                }
            }
        }
    }

    fun DrawScope.drawClinicalTooth(
        fdi: Int,
        isUpper: Boolean,
        condition: ToothCondition,
        isSelected: Boolean
    ) {
        val w = size.width
        val h = size.height
        val toothClass = classifyFdi(fdi)
        val path = buildClinicalToothOutline(fdi, isUpper, w, h)
        fun y(ny: Float): Float = if (isUpper) (1f - ny) * h else ny * h

        val crownTopColor = when (condition) {
            ToothCondition.CROWN -> Color(0xFFF3DE9B)
            ToothCondition.IMPLANT -> Color(0xFFF7F4EC)
            ToothCondition.EXTRACTION -> Color(0xFFF2ECE4).copy(alpha = 0.45f)
            else -> Color(0xFFFFFDF9)
        }
        val rootTintColor = when (condition) {
            ToothCondition.CROWN -> Color(0xFFD0A955)
            ToothCondition.IMPLANT -> Color(0xFFBAC4CC)
            ToothCondition.EXTRACTION -> Color(0xFFDCD3C8).copy(alpha = 0.40f)
            else -> Color(0xFFEBDDC6)
        }

        val enamelBrush = if (isUpper) {
            Brush.verticalGradient(listOf(rootTintColor, crownTopColor), startY = 0f, endY = h)
        } else {
            Brush.verticalGradient(listOf(crownTopColor, rootTintColor), startY = 0f, endY = h)
        }

        drawPath(path = path, brush = enamelBrush)

        clipPath(path) {
            // Subtle 3D cylindrical side shading
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.06f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.28f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.07f)
                    )
                )
            )

            // Anatomical cervical line (CEJ) separating crown and root
            val cejY = y(0.50f)
            drawLine(
                color = ClinicColors.ChampagneGoldDark.copy(alpha = 0.35f),
                start = Offset(w * 0.14f, cejY),
                end = Offset(w * 0.86f, cejY),
                strokeWidth = 1.2f
            )

            // Occlusal fissure grooves on molars/premolars
            if (toothClass == AnatomicalToothClass.UPPER_MOLAR ||
                toothClass == AnatomicalToothClass.LOWER_MOLAR ||
                toothClass == AnatomicalToothClass.PREMOLAR
            ) {
                drawLine(
                    color = ClinicColors.MutedTaupe.copy(alpha = 0.25f),
                    start = Offset(w * 0.34f, y(0.24f)),
                    end = Offset(w * 0.66f, y(0.24f)),
                    strokeWidth = 1.1f,
                    cap = StrokeCap.Round
                )
                if (toothClass != AnatomicalToothClass.PREMOLAR) {
                    drawLine(
                        color = ClinicColors.MutedTaupe.copy(alpha = 0.22f),
                        start = Offset(w * 0.50f, y(0.16f)),
                        end = Offset(w * 0.50f, y(0.32f)),
                        strokeWidth = 1.1f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Condition overlays inside clipped tooth anatomy
            when (condition) {
                ToothCondition.HEALTHY -> Unit
                ToothCondition.CARIES -> {
                    drawCircle(
                        color = Color(0xFFD96B6B).copy(alpha = 0.88f),
                        radius = w * 0.14f,
                        center = Offset(w * 0.50f, y(0.27f))
                    )
                    drawCircle(
                        color = Color(0xFF7B2121),
                        radius = w * 0.07f,
                        center = Offset(w * 0.50f, y(0.27f))
                    )
                }

                ToothCondition.FILLING -> {
                    val fillPath = Path().apply {
                        moveTo(w * 0.32f, y(0.22f))
                        quadraticTo(w * 0.50f, y(0.17f), w * 0.68f, y(0.22f))
                        quadraticTo(w * 0.62f, y(0.36f), w * 0.50f, y(0.37f))
                        quadraticTo(w * 0.38f, y(0.36f), w * 0.32f, y(0.22f))
                        close()
                    }
                    drawPath(
                        fillPath,
                        brush = Brush.linearGradient(listOf(Color(0xFF5B8FB9), Color(0xFF3E6F96)))
                    )
                }

                ToothCondition.ROOT_CANAL -> {
                    // Pulp chamber + endodontic gutta-percha canals in roots
                    drawCircle(
                        color = Color(0xFFC5A059),
                        radius = w * 0.085f,
                        center = Offset(w * 0.50f, y(0.40f))
                    )
                    val canalTargets = when (toothClass) {
                        AnatomicalToothClass.UPPER_MOLAR -> listOf(0.26f, 0.50f, 0.74f)
                        AnatomicalToothClass.LOWER_MOLAR -> listOf(0.32f, 0.68f)
                        else -> listOf(0.50f)
                    }
                    canalTargets.forEach { rx ->
                        drawLine(
                            color = Color(0xFFD4763B),
                            start = Offset(w * 0.50f, y(0.42f)),
                            end = Offset(w * rx, y(0.88f)),
                            strokeWidth = 2.0f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                ToothCondition.CROWN -> {
                    val crownCap = Path().apply {
                        moveTo(0f, y(0f))
                        lineTo(w, y(0f))
                        lineTo(w, y(0.50f))
                        lineTo(0f, y(0.50f))
                        close()
                    }
                    drawPath(
                        crownCap,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFE7CA7B).copy(alpha = 0.88f),
                                Color(0xFFC59B38).copy(alpha = 0.85f),
                                Color(0xFFFAF0C8).copy(alpha = 0.72f)
                            )
                        )
                    )
                }

                ToothCondition.IMPLANT -> {
                    // Threaded titanium fixture in root region
                    drawLine(
                        color = Color(0xFF456D61),
                        start = Offset(w * 0.50f, y(0.48f)),
                        end = Offset(w * 0.50f, y(0.90f)),
                        strokeWidth = w * 0.14f,
                        cap = StrokeCap.Round
                    )
                    listOf(0.58f, 0.67f, 0.76f, 0.84f).forEach { ry ->
                        drawLine(
                            color = Color(0xFFD8EBE4),
                            start = Offset(w * 0.39f, y(ry)),
                            end = Offset(w * 0.61f, y(ry)),
                            strokeWidth = 1.4f
                        )
                    }
                }

                ToothCondition.EXTRACTION -> {
                    drawLine(
                        color = ClinicColors.ClinicalCrimson.copy(alpha = 0.78f),
                        start = Offset(w * 0.22f, h * 0.20f),
                        end = Offset(w * 0.78f, h * 0.80f),
                        strokeWidth = 2.2f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = ClinicColors.ClinicalCrimson.copy(alpha = 0.78f),
                        start = Offset(w * 0.78f, h * 0.20f),
                        end = Offset(w * 0.22f, h * 0.80f),
                        strokeWidth = 2.2f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        val outlineColor = when {
            isSelected -> ClinicColors.ChampagneGold
            condition == ToothCondition.EXTRACTION -> ClinicColors.MutedTaupe.copy(alpha = 0.65f)
            condition != ToothCondition.HEALTHY -> Color(condition.colorHex)
            else -> ClinicColors.ChampagneGoldDark.copy(alpha = 0.80f)
        }

        drawPath(
            path = path,
            color = outlineColor,
            style = Stroke(
                width = if (isSelected) 2.2f else 1.5f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}
