package com.martin.fitness.domain

/**
 * Anatomical front/back highlight zones for the Workout Overview muscle silhouette.
 */
enum class MuscleZone(val isFront: Boolean, val isBack: Boolean) {
    CHEST(isFront = true, isBack = false),
    FRONT_DELTS(isFront = true, isBack = false),
    SIDE_DELTS(isFront = true, isBack = true),
    REAR_DELTS(isFront = false, isBack = true),
    UPPER_MID_BACK(isFront = false, isBack = true),
    LATS(isFront = false, isBack = true),
    BICEPS(isFront = true, isBack = false),
    TRICEPS(isFront = false, isBack = true),
    FOREARMS(isFront = true, isBack = true),
    ABS_CORE(isFront = true, isBack = false),
    QUADS(isFront = true, isBack = false),
    ADDUCTORS(isFront = true, isBack = false),
    GLUTES(isFront = false, isBack = true),
    HAMSTRINGS(isFront = false, isBack = true),
    CALVES(isFront = false, isBack = true)
}

/**
 * Pure mapper from domain [MuscleGroup]s to normalized front/back anatomical highlight zones.
 */
object MuscleMapResolver {

    fun zoneFor(group: MuscleGroup): MuscleZone = when (group) {
        MuscleGroup.CHEST -> MuscleZone.CHEST
        MuscleGroup.LATS -> MuscleZone.LATS
        MuscleGroup.UPPER_MID_BACK -> MuscleZone.UPPER_MID_BACK
        MuscleGroup.FRONT_DELTS -> MuscleZone.FRONT_DELTS
        MuscleGroup.SIDE_DELTS -> MuscleZone.SIDE_DELTS
        MuscleGroup.REAR_DELTS -> MuscleZone.REAR_DELTS
        MuscleGroup.BICEPS -> MuscleZone.BICEPS
        MuscleGroup.TRICEPS -> MuscleZone.TRICEPS
        MuscleGroup.FOREARMS -> MuscleZone.FOREARMS
        MuscleGroup.QUADS -> MuscleZone.QUADS
        MuscleGroup.HAMSTRINGS -> MuscleZone.HAMSTRINGS
        MuscleGroup.GLUTES -> MuscleZone.GLUTES
        MuscleGroup.ADDUCTORS -> MuscleZone.ADDUCTORS
        MuscleGroup.CALVES -> MuscleZone.CALVES
        MuscleGroup.ABS_CORE -> MuscleZone.ABS_CORE
    }

    fun resolveZones(muscleGroups: Iterable<MuscleGroup>): Set<MuscleZone> =
        muscleGroups.mapTo(linkedSetOf()) { zoneFor(it) }

    fun frontZones(muscleGroups: Iterable<MuscleGroup>): Set<MuscleZone> =
        resolveZones(muscleGroups).filterTo(linkedSetOf()) { it.isFront }

    fun backZones(muscleGroups: Iterable<MuscleGroup>): Set<MuscleZone> =
        resolveZones(muscleGroups).filterTo(linkedSetOf()) { it.isBack }
}
