package com.martin.fitness.domain

/**
 * A single lightweight pre-workout mobility / activation drill.
 */
data class WarmupDrill(
    val id: String,
    val name: String,
    val prescription: String
)

/**
 * Day-specific pre-workout warm-up protocol (3–4 quick drills, ~3–5 min).
 */
data class DayWarmupProtocol(
    val title: String,
    val subtitle: String,
    val drills: List<WarmupDrill>
)

/**
 * Pure Kotlin registry of day-specific pre-workout warm-ups matched to Martin 2.0's 7-day split.
 * Returns `null` on Rest Days (Thursday & Sunday).
 */
object DayWarmupProtocols {

    fun forDay(dayOfWeek: Int): DayWarmupProtocol? = when (dayOfWeek) {
        1 -> DayWarmupProtocol(
            title = "Push Warm-Up",
            subtitle = "3–4 min · Shoulders, pecs & scapulae",
            drills = listOf(
                WarmupDrill("push_pull_aparts", "Band Pull-Aparts", "2×15"),
                WarmupDrill("push_dislocates", "Shoulder Dislocates", "10 reps"),
                WarmupDrill("push_scap_pushups", "Scapular Push-Ups", "12 reps"),
                WarmupDrill("push_ext_rot", "Cable External Rotations", "1×12/side")
            )
        )

        2 -> DayWarmupProtocol(
            title = "Pull Warm-Up",
            subtitle = "3–4 min · Thoracic, lats & scapulae",
            drills = listOf(
                WarmupDrill("pull_dead_hang", "Dead Hang + Scap Pull-Ups", "20s + 8"),
                WarmupDrill("pull_face_pulls", "Band Face Pulls", "2×15"),
                WarmupDrill("pull_open_book", "Thoracic Open-Books", "6/side"),
                WarmupDrill("pull_straight_arm", "Light Straight-Arm Pulldown", "1×12")
            )
        )

        3 -> DayWarmupProtocol(
            title = "Legs A Warm-Up",
            subtitle = "4–5 min · Ankles, hips & glutes",
            drills = listOf(
                WarmupDrill("legsa_9090", "90/90 Hip Switches", "8/side"),
                WarmupDrill("legsa_ankle_rocks", "Knee-to-Wall Ankle Rocks", "10/side"),
                WarmupDrill("legsa_pause_squats", "Bodyweight Pause Squats", "10 reps"),
                WarmupDrill("legsa_glute_bridges", "Glute Bridges", "15 reps")
            )
        )

        5 -> DayWarmupProtocol(
            title = "Upper Warm-Up",
            subtitle = "3–4 min · Shoulders, t-spine & elbows",
            drills = listOf(
                WarmupDrill("upper_pull_aparts", "Band Pull-Aparts", "2×15"),
                WarmupDrill("upper_wall_slides", "Wall Slides", "10 reps"),
                WarmupDrill("upper_arm_circles", "Arm Circles + Chest Openers", "10/dir"),
                WarmupDrill("upper_cable_primer", "Light Cable Press & Row", "1×12 ea")
            )
        )

        6 -> DayWarmupProtocol(
            title = "Legs B Warm-Up",
            subtitle = "4–5 min · Hips & posterior chain",
            drills = listOf(
                WarmupDrill("legsb_leg_swings", "Leg Swings (Front & Side)", "10/side"),
                WarmupDrill("legsb_wgs", "World's Greatest Stretch", "5/side"),
                WarmupDrill("legsb_hip_hinges", "Bodyweight / Band Hip Hinges", "12 reps"),
                WarmupDrill("legsb_sl_bridge", "Single-Leg Glute Bridges", "10/side")
            )
        )

        else -> null
    }
}
