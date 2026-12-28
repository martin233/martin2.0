package com.martin.fitness.domain

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

data class PlateStackItem(
    val plateKg: Double,
    val countPerSide: Int
)

data class PlateLoadResult(
    val targetTotalKg: Double,
    val carriageWeightKg: Double,
    val perSideTargetKg: Double,
    val platesPerSide: List<PlateStackItem>,
    val achievableTotalKg: Double,
    val remainderTotalKg: Double,
    val isBelowCarriage: Boolean,
    val warningMessage: String?
)

/**
 * Pure Kotlin metric per-side plate-load calculator supporting standard metric plates
 * (25, 20, 15, 10, 5, 2.5, 1.25 kg) and configurable starting carriage/bar weights.
 */
object PlateCalculator {
    val STANDARD_METRIC_PLATES: List<Double> = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
    val CARRIAGE_PRESETS_KG: List<Double> = listOf(0.0, 10.0, 15.0, 20.0)

    fun calculatePerSide(
        targetTotalKg: Double,
        carriageWeightKg: Double = 0.0,
        availablePlates: List<Double> = STANDARD_METRIC_PLATES
    ): PlateLoadResult {
        val safeCarriage = carriageWeightKg.coerceAtLeast(0.0)
        val safeTarget = targetTotalKg.coerceAtLeast(0.0)

        if (safeTarget < safeCarriage - 1e-6) {
            return PlateLoadResult(
                targetTotalKg = safeTarget,
                carriageWeightKg = safeCarriage,
                perSideTargetKg = 0.0,
                platesPerSide = emptyList(),
                achievableTotalKg = safeCarriage,
                remainderTotalKg = roundToTwoDecimals(safeTarget - safeCarriage),
                isBelowCarriage = true,
                warningMessage = "Target (${TrainingCalculators.formatWeight(safeTarget)} kg) is below starting bar/carriage (${TrainingCalculators.formatWeight(safeCarriage)} kg)."
            )
        }

        val loadToAddTotal = (safeTarget - safeCarriage).coerceAtLeast(0.0)
        val perSideTarget = loadToAddTotal / 2.0
        var remainingPerSide = perSideTarget

        val sortedPlates = availablePlates.filter { it > 0.0 }.sortedDescending()
        val stack = mutableListOf<PlateStackItem>()

        for (plate in sortedPlates) {
            val count = floor((remainingPerSide + 1e-6) / plate).toInt()
            if (count > 0) {
                stack.add(PlateStackItem(plateKg = plate, countPerSide = count))
                remainingPerSide = (remainingPerSide - count * plate).coerceAtLeast(0.0)
            }
        }

        val loadedPerSide = stack.sumOf { it.plateKg * it.countPerSide }
        val achievableTotal = roundToTwoDecimals(safeCarriage + loadedPerSide * 2.0)
        val remainderTotal = roundToTwoDecimals(safeTarget - achievableTotal)
        val warning = if (abs(remainderTotal) > 1e-4) {
            "Closest symmetric load is ${formatPlateKg(achievableTotal)} kg (${formatPlateKg(remainderTotal)} kg unachievable remainder)."
        } else {
            null
        }

        return PlateLoadResult(
            targetTotalKg = safeTarget,
            carriageWeightKg = safeCarriage,
            perSideTargetKg = roundToTwoDecimals(perSideTarget),
            platesPerSide = stack,
            achievableTotalKg = achievableTotal,
            remainderTotalKg = remainderTotal,
            isBelowCarriage = false,
            warningMessage = warning
        )
    }

    fun formatPlateKg(weightKg: Double): String {
        val rounded = roundToTwoDecimals(weightKg)
        return when {
            rounded % 1.0 == 0.0 -> rounded.toInt().toString()
            (rounded * 10.0) % 1.0 == 0.0 -> String.format(java.util.Locale.US, "%.1f", rounded)
            else -> String.format(java.util.Locale.US, "%.2f", rounded)
        }
    }

    private fun roundToTwoDecimals(value: Double): Double =
        (value * 100.0).roundToLong() / 100.0
}
