package com.martin.fitness.domain

import java.util.Locale

data class CsvSetExportRow(
    val dateIso: String,
    val mesocycleName: String,
    val weekNumber: Int,
    val dayLabel: String,
    val exerciseName: String,
    val plannedExerciseName: String,
    val swapped: Boolean,
    val isWarmup: Boolean,
    val setNumber: Int,
    val weightKg: Double?,
    val reps: Int?,
    val rir: Double?,
    val setupNote: String
)

/**
 * Pure Kotlin RFC 4180 CSV exporter for Martin 2.0 workout logs.
 */
object CsvExporter {

    const val HEADER: String =
        "Date,Mesocycle,Week,Day,Exercise,PlannedExercise,Swapped,IsWarmup,SetNumber,WeightKg,Reps,RIR,Epley1RM,VolumeKg,SetupNote"

    fun export(rows: List<CsvSetExportRow>): String {
        val sb = StringBuilder()
        sb.append(HEADER).append("\r\n")
        for (row in rows) {
            val weight = row.weightKg?.takeIf { it > 0.0 }
            val reps = row.reps?.takeIf { it > 0 }
            val epley = if (!row.isWarmup && weight != null && reps != null) {
                String.format(Locale.US, "%.2f", TrainingCalculators.calculateEpley1Rm(weight, reps))
            } else {
                ""
            }
            val volume = if (!row.isWarmup && weight != null && reps != null) {
                TrainingCalculators.formatWeight(weight * reps)
            } else {
                ""
            }
            val displaySetNum = if (row.isWarmup && row.setNumber < 0) {
                "W${-row.setNumber}"
            } else {
                row.setNumber.toString()
            }

            val fields = listOf(
                row.dateIso,
                row.mesocycleName,
                row.weekNumber.toString(),
                row.dayLabel,
                row.exerciseName,
                row.plannedExerciseName,
                row.swapped.toString(),
                row.isWarmup.toString(),
                displaySetNum,
                weight?.let { TrainingCalculators.formatWeight(it) }.orEmpty(),
                reps?.toString().orEmpty(),
                row.rir?.let { TrainingCalculators.formatWeight(it) }.orEmpty(),
                epley,
                volume,
                row.setupNote
            )
            sb.append(fields.joinToString(",") { escapeRfc4180(it) }).append("\r\n")
        }
        return sb.toString()
    }

    internal fun escapeRfc4180(field: String): String {
        val needsQuoting = field.contains(',') ||
            field.contains('"') ||
            field.contains('\n') ||
            field.contains('\r')
        if (!needsQuoting) return field
        return "\"" + field.replace("\"", "\"\"") + "\""
    }
}
