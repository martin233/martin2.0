package com.martin.fitness

import com.martin.fitness.domain.AnchorProgressionCalculator
import com.martin.fitness.domain.AnchorSetLogPoint
import com.martin.fitness.domain.CatalogEquipment
import com.martin.fitness.domain.CatalogExercise
import com.martin.fitness.domain.CompletedSetVolumePoint
import com.martin.fitness.domain.DefaultProgramSeed
import com.martin.fitness.domain.MuscleGroup
import com.martin.fitness.domain.SmartSwapRanker
import com.martin.fitness.domain.TrainingCalculators
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExerciseCatalogAndSwapTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun loadBundledCatalog(): List<CatalogExercise> {
        val candidates = listOf(
            File("src/main/assets/exercises_catalog.json"),
            File("app/src/main/assets/exercises_catalog.json")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("exercises_catalog.json not found in ${candidates.map { it.absolutePath }}")
        return json.decodeFromString(file.readText())
    }

    @Test
    fun `bundled RepDB catalog parses cleanly with valid ids, equipment, and 15-muscle mappings`() {
        val catalog = loadBundledCatalog()

        assertTrue("Expected at least 708 catalog exercises, got ${catalog.size}", catalog.size >= 708)

        val uniqueIds = catalog.map { it.id }.toSet()
        assertEquals("Catalog exercise IDs must be unique", catalog.size, uniqueIds.size)

        catalog.forEach { entry ->
            assertTrue("Blank id in catalog", entry.id.isNotBlank())
            assertTrue("Blank name for ${entry.id}", entry.name.isNotBlank())
            assertTrue("Empty primaryMuscles for ${entry.id}", entry.primaryMuscles.isNotEmpty())
            assertTrue(
                "primaryMuscles must belong to Martin 2.0 15-muscle enum for ${entry.id}",
                entry.primaryMuscles.all { it in MuscleGroup.entries }
            )
            assertTrue(
                "secondaryMuscles must belong to Martin 2.0 15-muscle enum for ${entry.id}",
                entry.secondaryMuscles.all { it in MuscleGroup.entries }
            )
            if (entry.hasMediaPreview) {
                assertTrue(
                    "Invalid mediaStartUrl for ${entry.id}",
                    entry.mediaStartUrl!!.startsWith("https://")
                )
                assertTrue(
                    "Invalid mediaPeakUrl for ${entry.id}",
                    entry.mediaPeakUrl!!.startsWith("https://")
                )
            }
        }
    }

    @Test
    fun `every exercise in DefaultProgramSeed resolves cleanly against bundled catalog`() {
        val catalog = loadBundledCatalog()
        assertTrue(DefaultProgramSeed.exercises.isNotEmpty())

        DefaultProgramSeed.exercises.forEach { planned ->
            val resolved = SmartSwapRanker.resolveExercise(
                name = planned.name,
                fallbackPrimaryMuscle = planned.muscleGroup,
                catalog = catalog
            )
            assertNotNull("Failed to resolve seeded exercise '${planned.name}'", resolved)
            assertTrue(
                "Resolved '${resolved!!.name}' for '${planned.name}' does not include muscle ${planned.muscleGroup}",
                planned.muscleGroup in resolved.primaryMuscles || planned.muscleGroup in resolved.secondaryMuscles
            )
        }
    }

    @Test
    fun `SmartSwapRanker ranks quad compounds for Hack Squat and excludes itself`() {
        val catalog = loadBundledCatalog()
        val hackPlan = DefaultProgramSeed.exercises.first { it.id == 302L }
        val resolvedHack = SmartSwapRanker.resolveExercise(
            name = hackPlan.name,
            fallbackPrimaryMuscle = hackPlan.muscleGroup,
            catalog = catalog
        )
        assertNotNull(resolvedHack)

        val matches = SmartSwapRanker.rankBestMatches(
            source = resolvedHack,
            plannedName = hackPlan.name,
            plannedMuscle = hackPlan.muscleGroup,
            seedSwapAlternatives = hackPlan.swapAlternatives,
            catalog = catalog,
            limit = 8
        )

        assertTrue("Expected non-empty Best Matches for Hack Squat", matches.isNotEmpty())
        assertFalse("Source exercise must be excluded from Best Matches", matches.any { it.id == resolvedHack!!.id })
        assertTrue(
            "Top Best Matches should be quad-focused compounds",
            matches.take(4).all { MuscleGroup.QUADS in it.primaryMuscles }
        )
        assertTrue(
            "Smith Machine Squat or Leg Press should rank in top matches for Hack Squat",
            matches.any {
                val n = it.name.lowercase()
                n.contains("smith") && n.contains("squat") || n.contains("leg press")
            }
        )
    }

    @Test
    fun `SmartSwapRanker ranks horizontal rows for Wide T-Bar Row and respects equipment filter`() {
        val catalog = loadBundledCatalog()
        val tBarPlan = DefaultProgramSeed.exercises.first { it.id == 202L }
        val resolvedTBar = SmartSwapRanker.resolveExercise(
            name = tBarPlan.name,
            fallbackPrimaryMuscle = tBarPlan.muscleGroup,
            catalog = catalog
        )
        assertNotNull(resolvedTBar)

        val matches = SmartSwapRanker.rankBestMatches(
            source = resolvedTBar,
            plannedName = tBarPlan.name,
            plannedMuscle = tBarPlan.muscleGroup,
            seedSwapAlternatives = tBarPlan.swapAlternatives,
            catalog = catalog,
            limit = 8
        )

        assertTrue("Expected Best Matches for Wide T-Bar Row", matches.isNotEmpty())
        assertFalse("Source T-Bar Row must be excluded", matches.any { it.id == resolvedTBar!!.id })
        assertTrue(
            "Top matches for Wide T-Bar Row should be horizontal rows",
            matches.take(5).all { it.movementPattern == "horizontal_row" }
        )

        val cableOnly = SmartSwapRanker.rankBestMatches(
            source = resolvedTBar,
            plannedName = tBarPlan.name,
            plannedMuscle = tBarPlan.muscleGroup,
            seedSwapAlternatives = tBarPlan.swapAlternatives,
            equipmentFilter = CatalogEquipment.CABLE,
            catalog = catalog,
            limit = 8
        )
        assertTrue("Expected cable row matches", cableOnly.isNotEmpty())
        assertTrue(cableOnly.all { it.equipment == CatalogEquipment.CABLE })
    }

    @Test
    fun `SmartSwapRanker searchCatalog finds exercises by name, alias, and equipment`() {
        val catalog = loadBundledCatalog()

        val smithResults = SmartSwapRanker.searchCatalog(
            query = "squat",
            equipmentFilter = CatalogEquipment.SMITH,
            preferredMuscle = MuscleGroup.QUADS,
            catalog = catalog
        )
        assertTrue("Expected Smith squat search results", smithResults.isNotEmpty())
        assertTrue(smithResults.all { it.equipment == CatalogEquipment.SMITH })
        assertTrue(smithResults.any { it.name.contains("Squat", ignoreCase = true) })

        val aliasResults = SmartSwapRanker.searchCatalog(
            query = "Hack / Pendulum",
            catalog = catalog
        )
        assertTrue("Alias search should match Hack Squat", aliasResults.isNotEmpty())
    }

    @Test
    fun `swapping an anchor to a catalog exercise preserves 5-Anchor 1RM and 15-Muscle Volume Audit`() {
        val catalog = loadBundledCatalog()
        val hackAnchorId = 302L
        val smithSquat = SmartSwapRanker.resolveExercise(
            name = "Smith Machine Squat",
            fallbackPrimaryMuscle = MuscleGroup.QUADS,
            catalog = catalog
        )
        assertNotNull(smithSquat)
        assertEquals(MuscleGroup.QUADS, smithSquat!!.primaryMuscle)

        // Logs stay anchored to exerciseId = 302L while SessionExerciseSwapEntity stores "Smith Machine Squat"
        val logs = listOf(
            AnchorSetLogPoint(
                exerciseId = hackAnchorId,
                weekNumber = 1,
                setNumber = -1,
                weightKg = 60.0,
                reps = 6,
                isCompleted = true,
                isWarmup = true
            ),
            AnchorSetLogPoint(
                exerciseId = hackAnchorId,
                weekNumber = 1,
                setNumber = 1,
                weightKg = 110.0,
                reps = 6,
                isCompleted = true,
                isWarmup = false
            ),
            AnchorSetLogPoint(
                exerciseId = hackAnchorId,
                weekNumber = 1,
                setNumber = 2,
                weightKg = 92.5,
                reps = 10,
                isCompleted = true,
                isWarmup = false
            ),
            AnchorSetLogPoint(
                exerciseId = hackAnchorId,
                weekNumber = 1,
                setNumber = 3,
                weightKg = 92.5,
                reps = 10,
                isCompleted = true,
                isWarmup = false
            )
        )

        // 1. 5-Anchor Epley 1RM still plots Set 1 working set under canonical anchor id 302L
        val progression = AnchorProgressionCalculator.computeWeeklyProgression(hackAnchorId, logs)
        val expected1Rm = TrainingCalculators.calculateEpley1Rm(110.0, 6)
        assertEquals(expected1Rm, progression.weeklyEpley1Rm[1]!!, 0.001)

        // 2. 15-Muscle Weekly Set Audit attributes working sets to the swapped catalog entry's primary muscle (QUADS)
        //    and strictly excludes warm-ups
        val effectiveMuscle = smithSquat.primaryMuscle ?: MuscleGroup.QUADS
        val volumePoints = logs.map { CompletedSetVolumePoint(muscleGroup = effectiveMuscle, isWarmup = it.isWarmup) }
        val audit = TrainingCalculators.auditCompletedWorkingSets(volumePoints)

        assertEquals(3, audit.totalWeeklySets)
        assertEquals(3, audit.perMuscle.first { it.muscleGroup == MuscleGroup.QUADS }.sets)
    }

    @Test
    fun `biomechanical primary muscle ordering and alias non-shadowing hold for key RepDB lifts`() {
        val catalog = loadBundledCatalog()

        // Smith Machine Incline Bench Press must lead with CHEST + incline_push (not FRONT_DELTS + vertical_push)
        val smithIncline = catalog.firstOrNull { it.id == "smith-machine-incline-bench-press" }
        assertNotNull(smithIncline)
        assertEquals(MuscleGroup.CHEST, smithIncline!!.primaryMuscle)
        assertEquals("incline_push", smithIncline.movementPattern)

        // Legs B anchor resolves directly to RepDB's smith-machine-rdl (both renamed and legacy strings)
        listOf("Smith Machine RDL", "Smith Machine RDL (Alt: DB RDL)").forEach { label ->
            val smithRdl = SmartSwapRanker.resolveExercise(
                name = label,
                fallbackPrimaryMuscle = MuscleGroup.HAMSTRINGS,
                catalog = catalog
            )
            assertNotNull("Failed to resolve $label", smithRdl)
            assertEquals("smith-machine-rdl", smithRdl!!.id)
            assertEquals(MuscleGroup.HAMSTRINGS, smithRdl.primaryMuscle)
            assertTrue("smith-machine-rdl should retain RepDB media preview URLs", smithRdl.hasMediaPreview)
        }

        // Canonical name "Preacher Curl" must not be shadowed by machine-preacher-curl's alias
        val preacher = SmartSwapRanker.resolveExercise(
            name = "Preacher Curl",
            catalog = catalog
        )
        assertNotNull(preacher)
        assertEquals("Preacher Curl", preacher!!.name)
    }
}
