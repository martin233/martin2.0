package com.martin.fitness.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class CatalogEquipment(val displayName: String, val chipLabel: String) {
    @SerialName("Machine")
    MACHINE("Machine", "Machine"),

    @SerialName("Smith")
    SMITH("Smith", "Smith"),

    @SerialName("Cable")
    CABLE("Cable", "Cable"),

    @SerialName("Dumbbell")
    DUMBBELL("Dumbbell", "Dumbbell"),

    @SerialName("Barbell")
    BARBELL("Barbell", "Barbell"),

    @SerialName("Bodyweight")
    BODYWEIGHT("Bodyweight", "BW"),

    @SerialName("Other")
    OTHER("Other", "Other")
}

@Serializable
data class CatalogExercise(
    val id: String,
    val name: String,
    val aliases: List<String> = emptyList(),
    val equipment: CatalogEquipment = CatalogEquipment.OTHER,
    val movementPattern: String = "other",
    val primaryMuscles: List<MuscleGroup> = emptyList(),
    val secondaryMuscles: List<MuscleGroup> = emptyList(),
    val isUnilateral: Boolean = false,
    val isBodyweight: Boolean = false,
    val instructions: List<String> = emptyList(),
    val mediaStartUrl: String? = null,
    val mediaPeakUrl: String? = null
) {
    val hasMediaPreview: Boolean
        get() = !mediaStartUrl.isNullOrBlank() && !mediaPeakUrl.isNullOrBlank()

    val primaryMuscle: MuscleGroup?
        get() = primaryMuscles.firstOrNull()

    // Precomputed lazily on first access (background-initialized by ExerciseCatalogRepository)
    // so keystroke search and ranking run with zero Regex overhead on the UI thread.
    val normalizedId: String by lazy(LazyThreadSafetyMode.PUBLICATION) {
        SmartSwapRanker.normalize(id)
    }
    val normalizedName: String by lazy(LazyThreadSafetyMode.PUBLICATION) {
        SmartSwapRanker.normalize(name)
    }
    val normalizedAliases: List<String> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        aliases.map { SmartSwapRanker.normalize(it) }.filter { it.isNotEmpty() }
    }
    val searchHaystack: String by lazy(LazyThreadSafetyMode.PUBLICATION) {
        SmartSwapRanker.normalize(
            "$name ${aliases.joinToString(" ")} ${equipment.displayName} ${primaryMuscles.joinToString(" ") { it.displayName }}"
        )
    }
    val nameAndAliasTokens: Set<String> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        buildSet {
            normalizedName.split(' ').forEach { if (it.length > 1) add(it) }
            normalizedAliases.forEach { alias ->
                alias.split(' ').forEach { if (it.length > 1) add(it) }
            }
        }
    }
}
