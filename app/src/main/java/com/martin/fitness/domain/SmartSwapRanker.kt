package com.martin.fitness.domain

import java.util.Locale

/**
 * Pure Kotlin resolver, ranker, and local instant-search engine for Smart Swap.
 */
object SmartSwapRanker {

    private val NON_ALNUM = Regex("[^a-z0-9]+")

    fun normalize(raw: String): String =
        raw.lowercase(Locale.US)
            .replace("°", "")
            .replace(NON_ALNUM, " ")
            .trim()

    /**
     * Resolves a planned/swapped exercise name to its canonical [CatalogExercise], matching:
     * 1. Exact normalized `id`, `name`, or `alias`
     * 2. Stripped-parenthetical normalized `name` or `alias`
     * 3. Highest token-overlap entry sharing [fallbackPrimaryMuscle] (when provided)
     */
    fun resolveExercise(
        name: String,
        fallbackPrimaryMuscle: MuscleGroup? = null,
        catalog: List<CatalogExercise>
    ): CatalogExercise? {
        if (catalog.isEmpty() || name.isBlank()) return null
        val target = normalize(name)
        val stripped = normalize(name.replace(Regex("\\s*\\([^)]*\\)"), ""))

        // Pass 1: exact normalized id or canonical name (prevents alias shadowing)
        catalog.firstOrNull { entry ->
            entry.normalizedId == target || entry.normalizedName == target
        }?.let { return it }

        // Pass 2: exact normalized alias
        catalog.firstOrNull { entry ->
            entry.normalizedAliases.any { it == target }
        }?.let { return it }

        // Pass 3: stripped-parenthetical canonical name, then alias
        if (stripped.isNotBlank() && stripped != target) {
            catalog.firstOrNull { entry -> entry.normalizedName == stripped }?.let { return it }
            catalog.firstOrNull { entry -> entry.normalizedAliases.any { it == stripped } }?.let { return it }
        }

        val queryTokens = target.split(' ').filter { it.length > 1 }.toSet()
        if (queryTokens.isEmpty()) return null

        return catalog
            .asSequence()
            .filter { fallbackPrimaryMuscle == null || fallbackPrimaryMuscle in it.primaryMuscles }
            .map { entry ->
                val candidateTokens = entry.nameAndAliasTokens
                val overlap = queryTokens.intersect(candidateTokens).size
                val ratio = overlap.toDouble() / queryTokens.size.coerceAtLeast(1)
                entry to (overlap * 10 + (ratio * 10).toInt())
            }
            .filter { it.second >= 15 }
            .maxByOrNull { it.second }
            ?.first
    }

    /**
     * Ranks top substitutes matching [source]'s movementPattern + primary/secondary muscles
     * (and boosting curated [seedSwapAlternatives]). Excludes the source exercise itself
     * and non-strength mobility/cardio stretches when swapping a strength lift.
     */
    fun rankBestMatches(
        source: CatalogExercise?,
        plannedName: String,
        plannedMuscle: MuscleGroup,
        seedSwapAlternatives: List<String> = emptyList(),
        equipmentFilter: CatalogEquipment? = null,
        catalog: List<CatalogExercise>,
        limit: Int = 8
    ): List<CatalogExercise> {
        if (catalog.isEmpty()) return emptyList()

        val sourceId = source?.id
        val normalizedPlanned = normalize(plannedName)
        val sourcePattern = source?.movementPattern ?: inferFallbackPattern(plannedName, plannedMuscle)
        val sourcePrimary = source?.primaryMuscles?.takeIf { it.isNotEmpty() } ?: listOf(plannedMuscle)
        val sourceSecondary = source?.secondaryMuscles.orEmpty().toSet()
        val seedAltNormalized = seedSwapAlternatives.map { normalize(it) }.filter { it.isNotEmpty() }.toSet()
        val sourceIsStrength = sourcePattern !in setOf("mobility", "cardio", "plyo")

        return catalog
            .asSequence()
            .filter { candidate ->
                if (sourceId != null && candidate.id == sourceId) return@filter false
                if (candidate.normalizedName == normalizedPlanned) return@filter false
                if (equipmentFilter != null && candidate.equipment != equipmentFilter) return@filter false
                if (sourceIsStrength && candidate.movementPattern in setOf("mobility", "cardio")) return@filter false
                true
            }
            .mapNotNull { candidate ->
                var score = 0

                val exactPattern = candidate.movementPattern == sourcePattern && sourcePattern != "other"
                val primaryOverlap = candidate.primaryMuscles.count { it in sourcePrimary }
                val primaryFirstMatch = candidate.primaryMuscle != null && candidate.primaryMuscle in sourcePrimary
                val secondaryOverlap = candidate.secondaryMuscles.count { it in sourceSecondary || it in sourcePrimary }

                if (exactPattern) score += 60
                if (primaryFirstMatch) score += 40
                score += primaryOverlap * 20
                score += secondaryOverlap * 5

                // Boost if listed in Martin 2.0's curated seed alternatives (exact, substring, or token subset)
                val candNorm = candidate.normalizedName
                val candTokens = candNorm.split(' ').filter { it.length > 1 }.toSet()
                val matchesSeedAlt = seedAltNormalized.any { alt ->
                    val altTokens = alt.split(' ').filter { it.length > 1 }.toSet()
                    candNorm == alt ||
                        candidate.normalizedAliases.any { it == alt } ||
                        candNorm.contains(alt) ||
                        alt.contains(candNorm) ||
                        (candTokens.size >= 2 && candTokens.all { it in altTokens })
                }
                if (matchesSeedAlt) score += 35

                // Equipment-family affinity (same equipment or Machine <-> Smith) + gym-friendly mechanics
                val sourceEquip = source?.equipment
                if (sourceEquip != null) {
                    if (candidate.equipment == sourceEquip) {
                        score += 12
                    } else if (
                        (sourceEquip == CatalogEquipment.MACHINE && candidate.equipment == CatalogEquipment.SMITH) ||
                        (sourceEquip == CatalogEquipment.SMITH && candidate.equipment == CatalogEquipment.MACHINE)
                    ) {
                        score += 10
                    }
                }
                if (source != null && candidate.isUnilateral == source.isUnilateral) score += 6
                if (candidate.hasMediaPreview) score += 4
                if (candidate.equipment in setOf(
                        CatalogEquipment.MACHINE,
                        CatalogEquipment.SMITH,
                        CatalogEquipment.CABLE,
                        CatalogEquipment.DUMBBELL,
                        CatalogEquipment.BARBELL
                    )
                ) {
                    score += 4
                }

                // Require at least pattern or primary-muscle relevance
                if (score < 40) return@mapNotNull null
                candidate to score
            }
            .sortedWith(
                compareByDescending<Pair<CatalogExercise, Int>> { it.second }
                    .thenBy { it.first.name }
            )
            .take(limit)
            .map { it.first }
            .toList()
    }

    /**
     * Instant local search across `name` and `aliases` with optional equipment filter.
     */
    fun searchCatalog(
        query: String,
        equipmentFilter: CatalogEquipment? = null,
        preferredMuscle: MuscleGroup? = null,
        catalog: List<CatalogExercise>,
        limit: Int = 40
    ): List<CatalogExercise> {
        val normQuery = normalize(query)
        val tokens = normQuery.split(' ').filter { it.isNotEmpty() }

        return catalog
            .asSequence()
            .filter { entry ->
                if (equipmentFilter != null && entry.equipment != equipmentFilter) return@filter false
                if (tokens.isEmpty()) return@filter true
                val haystack = entry.searchHaystack
                tokens.all { haystack.contains(it) }
            }
            .map { entry ->
                var rank = 0
                val normName = entry.normalizedName
                if (normQuery.isNotEmpty()) {
                    if (normName == normQuery) rank += 120
                    else if (normName.startsWith(normQuery)) rank += 80
                    else if (normName.contains(normQuery)) rank += 50
                    if (entry.normalizedAliases.any { it.contains(normQuery) }) rank += 40
                }
                if (preferredMuscle != null && preferredMuscle in entry.primaryMuscles) rank += 25
                if (entry.hasMediaPreview) rank += 5
                entry to rank
            }
            .sortedWith(
                compareByDescending<Pair<CatalogExercise, Int>> { it.second }
                    .thenBy { it.first.name }
            )
            .take(limit)
            .map { it.first }
            .toList()
    }

    private fun inferFallbackPattern(name: String, muscle: MuscleGroup): String {
        val n = name.lowercase(Locale.US)
        return when (muscle) {
            MuscleGroup.CHEST -> when {
                n.contains("fly") || n.contains("pec") -> "chest_fly"
                n.contains("incline") -> "incline_push"
                else -> "flat_push"
            }
            MuscleGroup.LATS -> if (n.contains("row")) "horizontal_row" else "vertical_pull"
            MuscleGroup.UPPER_MID_BACK -> "horizontal_row"
            MuscleGroup.FRONT_DELTS -> "vertical_push"
            MuscleGroup.SIDE_DELTS -> "lateral_raise"
            MuscleGroup.REAR_DELTS -> "rear_delt"
            MuscleGroup.BICEPS -> "biceps"
            MuscleGroup.TRICEPS -> "triceps"
            MuscleGroup.FOREARMS -> "forearms"
            MuscleGroup.QUADS -> if (n.contains("extension")) "quad_isolation" else "quad_compound"
            MuscleGroup.HAMSTRINGS -> if (n.contains("curl")) "hamstring_curl" else "hip_hinge"
            MuscleGroup.GLUTES -> "glute_isolation"
            MuscleGroup.ADDUCTORS -> "adductor"
            MuscleGroup.CALVES -> "calves"
            MuscleGroup.ABS_CORE -> "core"
        }
    }
}
