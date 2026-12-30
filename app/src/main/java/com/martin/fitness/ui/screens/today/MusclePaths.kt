package com.martin.fitness.ui.screens.today

import com.martin.fitness.domain.MuscleZone

/**
 * Clean, anatomically proportioned Front & Back multi-path SVG geometry on a `0..200 x 0..420`
 * viewBox per figure (symmetric around x = 100), mapped directly to [MuscleZone].
 *
 * Parsed once and transformed/cached inside `Modifier.drawWithCache` for 120Hz zero-allocation draws.
 */
internal object MusclePaths {
    const val VIEWBOX_WIDTH = 200f
    const val VIEWBOX_HEIGHT = 420f

    data class AnatomicalPart(
        val zone: MuscleZone?,
        val pathData: String
    )

    // Shared non-muscle structural silhouettes (head, neck, hands, knees, ankles, feet)
    val frontBaseStructure: List<String> = listOf(
        // Head & sculpted jawline
        "M 100,10 C 85,10 78,22 79,36 C 80,48 88,58 100,60 C 112,58 120,48 121,36 C 122,22 115,10 100,10 Z",
        // Neck & clavicle bridge
        "M 88,56 L 85,73 L 100,79 L 115,73 L 112,56 C 106,60 94,60 88,56 Z",
        // Left & right hands
        "M 27,208 C 22,216 21,228 26,236 C 31,239 37,234 39,224 L 41,210 Z",
        "M 173,208 C 178,216 179,228 174,236 C 169,239 163,234 161,224 L 159,210 Z",
        // Pelvis / groin neutral bridge
        "M 82,202 L 118,202 L 112,222 L 100,228 L 88,222 Z",
        // Left & right knees + shins + feet
        "M 64,316 C 65,326 68,334 75,335 C 82,334 86,326 87,316 Z",
        "M 136,316 C 135,326 132,334 125,335 C 118,334 114,326 113,316 Z",
        "M 70,384 L 82,384 L 84,406 C 84,412 76,415 67,414 C 60,413 58,408 62,402 Z",
        "M 130,384 L 118,384 L 116,406 C 116,412 124,415 133,414 C 140,413 142,408 138,402 Z"
    )

    val backBaseStructure: List<String> = listOf(
        // Back of head / cranium
        "M 100,10 C 85,10 78,22 79,36 C 80,47 87,56 100,58 C 113,56 120,47 121,36 C 122,22 115,10 100,10 Z",
        // Neck base
        "M 88,54 L 86,68 L 114,68 L 112,54 Z",
        // Left & right hands
        "M 27,208 C 22,216 21,228 26,236 C 31,239 37,234 39,224 L 41,210 Z",
        "M 173,208 C 178,216 179,228 174,236 C 169,239 163,234 161,224 L 159,210 Z",
        // Back of knees / Achilles / heels
        "M 66,314 L 86,314 L 84,326 L 68,326 Z",
        "M 134,314 L 114,314 L 116,326 L 132,326 Z",
        "M 70,382 L 82,382 L 83,407 C 83,413 76,415 69,414 C 63,413 62,408 65,402 Z",
        "M 130,382 L 118,382 L 117,407 C 117,413 124,415 131,414 C 137,413 138,408 135,402 Z"
    )

    // Front View Sculpted Muscle Groups
    val frontMuscles: List<AnatomicalPart> = listOf(
        // Upper traps (visible from front along neck-shoulder slope)
        AnatomicalPart(
            MuscleZone.UPPER_MID_BACK,
            "M 84,72 C 74,77 65,81 58,85 C 66,87 77,85 87,79 Z"
        ),
        AnatomicalPart(
            MuscleZone.UPPER_MID_BACK,
            "M 116,72 C 126,77 135,81 142,85 C 134,87 123,85 113,79 Z"
        ),

        // Left & right sculpted pectoralis major
        AnatomicalPart(
            MuscleZone.CHEST,
            "M 98,84 C 84,82 68,87 60,97 C 57,108 62,122 72,128 C 82,133 93,130 98,123 Z"
        ),
        AnatomicalPart(
            MuscleZone.CHEST,
            "M 102,84 C 116,82 132,87 140,97 C 143,108 138,122 128,128 C 118,133 107,130 102,123 Z"
        ),

        // Front & Side Deltoid caps
        AnatomicalPart(
            MuscleZone.FRONT_DELTS,
            "M 57,86 C 45,89 37,99 35,114 C 35,123 41,129 49,128 C 56,123 59,110 60,96 Z"
        ),
        AnatomicalPart(
            MuscleZone.FRONT_DELTS,
            "M 143,86 C 155,89 163,99 165,114 C 165,123 159,129 151,128 C 144,123 141,110 140,96 Z"
        ),
        AnatomicalPart(
            MuscleZone.SIDE_DELTS,
            "M 46,90 C 37,96 33,108 33,121 C 36,127 42,128 46,124 C 44,113 45,100 50,91 Z"
        ),
        AnatomicalPart(
            MuscleZone.SIDE_DELTS,
            "M 154,90 C 163,96 167,108 167,121 C 164,127 158,128 154,124 C 156,113 155,100 150,91 Z"
        ),

        // Biceps (curved anterior upper arm)
        AnatomicalPart(
            MuscleZone.BICEPS,
            "M 49,130 C 40,132 34,142 33,156 C 33,167 38,175 45,176 C 52,172 56,158 56,143 C 56,136 53,131 49,130 Z"
        ),
        AnatomicalPart(
            MuscleZone.BICEPS,
            "M 151,130 C 160,132 166,142 167,156 C 167,167 162,175 155,176 C 148,172 144,158 144,143 C 144,136 147,131 151,130 Z"
        ),

        // Forearms (tapered brachioradialis + flexors)
        AnatomicalPart(
            MuscleZone.FOREARMS,
            "M 34,174 C 28,184 25,196 27,208 L 41,210 C 44,199 47,188 47,178 Z"
        ),
        AnatomicalPart(
            MuscleZone.FOREARMS,
            "M 166,174 C 172,184 175,196 173,208 L 159,210 C 156,199 153,188 153,178 Z"
        ),

        // Lats visible from front (subtle lateral torso wing)
        AnatomicalPart(
            MuscleZone.LATS,
            "M 62,126 C 60,141 64,157 70,168 L 76,158 C 72,146 70,136 70,130 Z"
        ),
        AnatomicalPart(
            MuscleZone.LATS,
            "M 138,126 C 140,141 136,157 130,168 L 124,158 C 128,146 130,136 130,130 Z"
        ),

        // Abs & Obliques (6-pack segmented rectus + tapered oblique flanks)
        AnatomicalPart(
            MuscleZone.ABS_CORE,
            "M 84,134 L 98,134 L 98,148 L 83,148 Z M 102,134 L 116,134 L 117,148 L 102,148 Z"
        ),
        AnatomicalPart(
            MuscleZone.ABS_CORE,
            "M 83,152 L 98,152 L 98,167 L 84,167 Z M 102,152 L 117,152 L 116,167 L 102,167 Z"
        ),
        AnatomicalPart(
            MuscleZone.ABS_CORE,
            "M 84,171 L 98,171 L 98,196 C 90,196 86,188 84,171 Z M 102,171 L 116,171 C 114,188 110,196 102,196 Z"
        ),
        AnatomicalPart(
            MuscleZone.ABS_CORE,
            "M 72,158 C 68,172 68,187 74,200 L 82,196 C 80,183 80,170 80,158 Z"
        ),
        AnatomicalPart(
            MuscleZone.ABS_CORE,
            "M 128,158 C 132,172 132,187 126,200 L 118,196 C 120,183 120,170 120,158 Z"
        ),

        // Quads (sweeping outer vastus lateralis + central rectus femoris + VMO)
        AnatomicalPart(
            MuscleZone.QUADS,
            "M 72,208 C 58,224 54,254 57,282 C 59,297 64,310 73,314 C 81,314 86,302 88,284 C 89,260 88,236 85,220 Z"
        ),
        AnatomicalPart(
            MuscleZone.QUADS,
            "M 128,208 C 142,224 146,254 143,282 C 141,297 136,310 127,314 C 119,314 114,302 112,284 C 111,260 112,236 115,220 Z"
        ),

        // Adductors (inner thigh wedge)
        AnatomicalPart(
            MuscleZone.ADDUCTORS,
            "M 87,224 L 97,230 C 96,252 94,274 90,292 C 88,274 88,248 87,224 Z"
        ),
        AnatomicalPart(
            MuscleZone.ADDUCTORS,
            "M 113,224 L 103,230 C 104,252 106,274 110,292 C 112,274 112,248 113,224 Z"
        ),

        // Lower legs / calves visible from front
        AnatomicalPart(
            MuscleZone.CALVES,
            "M 66,336 C 60,350 61,368 69,382 L 82,382 C 86,368 88,350 85,336 Z"
        ),
        AnatomicalPart(
            MuscleZone.CALVES,
            "M 134,336 C 140,350 139,368 131,382 L 118,382 C 114,368 112,350 115,336 Z"
        )
    )

    // Back View Sculpted Muscle Groups
    val backMuscles: List<AnatomicalPart> = listOf(
        // Upper & Mid Back (Trapezius diamond hood + rhomboids + infraspinatus)
        AnatomicalPart(
            MuscleZone.UPPER_MID_BACK,
            "M 86,68 C 75,75 64,81 58,86 C 64,97 72,110 82,126 C 89,138 95,148 100,154 C 105,148 111,138 118,126 C 128,110 136,97 142,86 C 136,81 125,75 114,68 Z"
        ),

        // Rear & Side Delts (posterior scapular wrap)
        AnatomicalPart(
            MuscleZone.REAR_DELTS,
            "M 56,87 C 44,91 36,102 35,116 C 36,125 43,130 51,128 C 58,122 61,109 60,95 Z"
        ),
        AnatomicalPart(
            MuscleZone.REAR_DELTS,
            "M 144,87 C 156,91 164,102 165,116 C 164,125 157,130 149,128 C 142,122 139,109 140,95 Z"
        ),
        AnatomicalPart(
            MuscleZone.SIDE_DELTS,
            "M 45,91 C 37,97 33,109 33,121 C 36,127 42,128 46,124 C 44,113 45,101 49,92 Z"
        ),
        AnatomicalPart(
            MuscleZone.SIDE_DELTS,
            "M 155,91 C 163,97 167,109 167,121 C 164,127 158,128 154,124 C 156,113 155,101 151,92 Z"
        ),

        // Wide Swept V-Taper Lats
        AnatomicalPart(
            MuscleZone.LATS,
            "M 62,116 C 58,136 62,162 72,184 L 94,186 C 95,168 92,152 84,136 C 77,126 70,119 62,116 Z"
        ),
        AnatomicalPart(
            MuscleZone.LATS,
            "M 138,116 C 142,136 138,162 128,184 L 106,186 C 105,168 108,152 116,136 C 123,126 130,119 138,116 Z"
        ),

        // Triceps (sculpted lateral + long head horseshoe)
        AnatomicalPart(
            MuscleZone.TRICEPS,
            "M 49,130 C 40,132 34,143 33,157 C 33,168 38,175 45,176 C 52,172 56,158 56,143 C 56,136 53,131 49,130 Z"
        ),
        AnatomicalPart(
            MuscleZone.TRICEPS,
            "M 151,130 C 160,132 166,143 167,157 C 167,168 162,175 155,176 C 148,172 144,158 144,143 C 144,136 147,131 151,130 Z"
        ),

        // Posterior Forearms
        AnatomicalPart(
            MuscleZone.FOREARMS,
            "M 34,174 C 28,184 25,196 27,208 L 41,210 C 44,199 47,188 47,178 Z"
        ),
        AnatomicalPart(
            MuscleZone.FOREARMS,
            "M 166,174 C 172,184 175,196 173,208 L 159,210 C 156,199 153,188 153,178 Z"
        ),

        // Glutes (sculpted left & right gluteus maximus)
        AnatomicalPart(
            MuscleZone.GLUTES,
            "M 72,190 C 60,202 58,224 64,238 C 72,246 88,244 98,234 L 98,192 Z"
        ),
        AnatomicalPart(
            MuscleZone.GLUTES,
            "M 128,190 C 140,202 142,224 136,238 C 128,246 112,244 102,234 L 102,192 Z"
        ),

        // Hamstrings (posterior thigh bellies)
        AnatomicalPart(
            MuscleZone.HAMSTRINGS,
            "M 64,244 C 58,266 59,292 66,312 L 87,312 C 92,290 94,266 94,242 C 84,248 72,248 64,244 Z"
        ),
        AnatomicalPart(
            MuscleZone.HAMSTRINGS,
            "M 136,244 C 142,266 141,292 134,312 L 113,312 C 108,290 106,266 106,242 C 116,248 128,248 136,244 Z"
        ),

        // Calves (distinct gastrocnemius heads tapering to Achilles)
        AnatomicalPart(
            MuscleZone.CALVES,
            "M 66,328 C 58,344 60,364 69,380 L 82,380 C 89,364 90,344 85,328 Z"
        ),
        AnatomicalPart(
            MuscleZone.CALVES,
            "M 134,328 C 142,344 140,364 131,380 L 118,380 C 111,364 110,344 115,328 Z"
        )
    )
}
