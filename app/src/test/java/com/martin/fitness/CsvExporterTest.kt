package com.martin.fitness

import com.martin.fitness.domain.CsvExporter
import com.martin.fitness.domain.CsvSetExportRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExporterTest {

    @Test
    fun emptyLogs_emitsHeaderOnly() {
        val csv = CsvExporter.export(emptyList())
        assertEquals("${CsvExporter.HEADER}\r\n", csv)
    }

    @Test
    fun rfc4180Escaping_quotesCommasQuotesAndNewlinesCorrectly() {
        val rows = listOf(
            CsvSetExportRow(
                dateIso = "2026-12-28",
                mesocycleName = "Mesocycle 1, \"Peak\"",
                weekNumber = 5,
                dayLabel = "Mon Push",
                exerciseName = "Dumbbell Incline Press",
                plannedExerciseName = "Incline Converging Chest Press 30°",
                swapped = true,
                isWarmup = false,
                setNumber = 1,
                weightKg = 100.0,
                reps = 6,
                rir = 1.0,
                setupNote = "Seat #4, \"notch B\"\nKeep chest tall"
            ),
            CsvSetExportRow(
                dateIso = "2026-12-28",
                mesocycleName = "Mesocycle 1",
                weekNumber = 5,
                dayLabel = "Mon Push",
                exerciseName = "Incline Converging Chest Press 30°",
                plannedExerciseName = "Incline Converging Chest Press 30°",
                swapped = false,
                isWarmup = true,
                setNumber = -1,
                weightKg = 50.0,
                reps = 6,
                rir = null,
                setupNote = ""
            )
        )

        val csv = CsvExporter.export(rows)
        val lines = csv.split("\r\n").filter { it.isNotEmpty() }
        assertEquals(CsvExporter.HEADER, lines[0])

        // Row 1: swapped working set with RFC 4180 escaped commas, doubled quotes, and newline inside SetupNote
        assertTrue(csv.contains("\"Mesocycle 1, \"\"Peak\"\"\""))
        assertTrue(csv.contains(",true,false,1,100,6,1,120.00,600,"))
        assertTrue(csv.contains("\"Seat #4, \"\"notch B\"\"\nKeep chest tall\""))

        // Row 2: warm-up set formats setNumber as W1 and leaves Epley1RM/VolumeKg blank
        assertTrue(csv.contains(",false,true,W1,50,6,,,,\r\n"))
    }
}
