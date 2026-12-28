package com.martin.fitness

import com.martin.fitness.domain.DefaultProgramSeed
import com.martin.fitness.domain.MuscleGroup
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.domain.VolumeSetItem
import com.martin.fitness.domain.VolumeStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultProgramSeedAuditTest {

    @Test
    fun seededProgram_hasExactly99WeeklySetsAndAll15MusclesOptimal() {
        val exercises = DefaultProgramSeed.exercises

        // Verify exact daily lifting set counts
        val setsByDay = exercises.groupBy { it.dayOfWeek }
            .mapValues { (_, list) -> list.sumOf { it.setsCount } }

        assertEquals(18, setsByDay[1] ?: 0) // Monday Push
        assertEquals(19, setsByDay[2] ?: 0) // Tuesday Pull
        assertEquals(18, setsByDay[3] ?: 0) // Wednesday Legs A
        assertEquals(0, setsByDay[4] ?: 0)  // Thursday Rest 1
        assertEquals(24, setsByDay[5] ?: 0) // Friday Upper
        assertEquals(20, setsByDay[6] ?: 0) // Saturday Legs B
        assertEquals(0, setsByDay[7] ?: 0)  // Sunday Rest 2

        // Audit through TrainingCalculators
        val audit = TrainingCalculators.auditWeeklyVolume(
            exercises.map { VolumeSetItem(it.muscleGroup, it.setsCount) }
        )

        assertEquals(99, audit.totalWeeklySets)
        assertEquals(15, MuscleGroup.entries.size)
        assertEquals(15, audit.perMuscle.size)

        audit.perMuscle.forEach { muscleAudit ->
            assertEquals(
                "Muscle ${muscleAudit.muscleGroup.displayName} (${muscleAudit.sets} sets) must be within [${muscleAudit.minSets}, ${muscleAudit.maxSets}]",
                VolumeStatus.OPTIMAL,
                muscleAudit.status
            )
        }
        assertTrue(audit.allOptimal)

        // Verify exactly 5 Top-Set Anchors and 8 Lengthened Partials tagged isolations
        assertEquals(5, exercises.count { it.isTopSetAnchor })
        assertEquals(8, exercises.count { it.isLengthenedPartialsEligible })
    }
}
