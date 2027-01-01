package com.martin.fitness.ui.screens.today

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.martin.fitness.domain.MuscleGroup
import com.martin.fitness.domain.MuscleMapResolver
import com.martin.fitness.domain.MuscleZone
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import dev.irisui.core.IrisTheme

/**
 * Realistic, sculpted Front & Back anatomical multi-path vector silhouette.
 *
 * Parses all SVG muscle paths via Compose's [PathParser] and caches the scaled/translated
 * [Path] objects inside [Modifier.drawWithCache] for 120Hz scrolling with zero per-frame allocations.
 */
@Composable
fun DualMuscleSilhouette(
    muscleGroups: List<MuscleGroup>,
    modifier: Modifier = Modifier.size(width = 112.dp, height = 108.dp),
    secondaryMuscleGroups: List<MuscleGroup> = emptyList()
) {
    val isDark = LocalIsDarkTheme.current
    val accent = IrisTheme.colors.accent

    // Crisp muted neutral tones with subtle contour separation across Light, Dark & AMOLED Pure Black
    val baseFill = if (isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.08f)
    val inactiveMuscleFill = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f)
    val subtleContour = if (isDark) Color.Black.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.55f)
    val activeFill = accent.copy(alpha = if (isDark) 0.92f else 0.88f)
    val activeSoftGlow = accent.copy(alpha = if (isDark) 0.24f else 0.16f)
    val secondaryFill = accent.copy(alpha = if (isDark) 0.36f else 0.30f)

    val activeZones = remember(muscleGroups) { MuscleMapResolver.resolveZones(muscleGroups) }
    val secondaryZones = remember(secondaryMuscleGroups, activeZones) {
        MuscleMapResolver.resolveZones(secondaryMuscleGroups) - activeZones
    }

    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val gap = w * 0.06f
            val slotW = (w - gap) * 0.5f

            val scale = minOf(
                slotW / MusclePaths.VIEWBOX_WIDTH,
                h / MusclePaths.VIEWBOX_HEIGHT
            )
            val drawnW = MusclePaths.VIEWBOX_WIDTH * scale
            val drawnH = MusclePaths.VIEWBOX_HEIGHT * scale
            val totalDrawnW = drawnW * 2f + gap
            val startX = (w - totalDrawnW) * 0.5f
            val startY = (h - drawnH) * 0.5f

            val frontMatrix = Matrix().apply {
                translate(x = startX, y = startY)
                scale(x = scale, y = scale)
            }
            val backMatrix = Matrix().apply {
                translate(x = startX + drawnW + gap, y = startY)
                scale(x = scale, y = scale)
            }

            fun parseAndTransform(pathData: String, matrix: Matrix): Path {
                val parsed = PathParser().parsePathString(pathData).toPath()
                parsed.transform(matrix)
                return parsed
            }

            val frontBasePaths = MusclePaths.frontBaseStructure.map { parseAndTransform(it, frontMatrix) }
            val backBasePaths = MusclePaths.backBaseStructure.map { parseAndTransform(it, backMatrix) }

            val frontParts = MusclePaths.frontMuscles.map { part ->
                part.zone to parseAndTransform(part.pathData, frontMatrix)
            }
            val backParts = MusclePaths.backMuscles.map { part ->
                part.zone to parseAndTransform(part.pathData, backMatrix)
            }

            val grooveStroke = Stroke(width = 0.55.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val glowStroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

            onDrawBehind {
                // 1. Neutral head / neck / hands / knees / feet base
                frontBasePaths.forEach { p -> drawPath(path = p, color = baseFill) }
                backBasePaths.forEach { p -> drawPath(path = p, color = baseFill) }

                // 2. Inactive muscle groups with clean internal contour separation
                frontParts.forEach { (zone, p) ->
                    if (zone == null || (zone !in activeZones && zone !in secondaryZones)) {
                        drawPath(path = p, color = inactiveMuscleFill)
                        drawPath(path = p, color = subtleContour, style = grooveStroke)
                    }
                }
                backParts.forEach { (zone, p) ->
                    if (zone == null || (zone !in activeZones && zone !in secondaryZones)) {
                        drawPath(path = p, color = inactiveMuscleFill)
                        drawPath(path = p, color = subtleContour, style = grooveStroke)
                    }
                }

                // 2.5 Secondary muscle groups in softer accent tint
                frontParts.forEach { (zone, p) ->
                    if (zone != null && zone in secondaryZones) {
                        drawPath(path = p, color = secondaryFill)
                        drawPath(path = p, color = subtleContour, style = grooveStroke)
                    }
                }
                backParts.forEach { (zone, p) ->
                    if (zone != null && zone in secondaryZones) {
                        drawPath(path = p, color = secondaryFill)
                        drawPath(path = p, color = subtleContour, style = grooveStroke)
                    }
                }

                // 3. Active target muscle groups in vibrant ColorOS accent blue
                frontParts.forEach { (zone, p) ->
                    if (zone != null && zone in activeZones) {
                        drawPath(path = p, color = activeSoftGlow, style = glowStroke)
                        drawPath(path = p, color = activeFill)
                    }
                }
                backParts.forEach { (zone, p) ->
                    if (zone != null && zone in activeZones) {
                        drawPath(path = p, color = activeSoftGlow, style = glowStroke)
                        drawPath(path = p, color = activeFill)
                    }
                }
            }
        }
    )
}
