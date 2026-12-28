package com.martin.fitness.domain

data class SeedExercise(
    val id: Long,
    val dayOfWeek: Int,
    val orderIndex: Int,
    val name: String,
    val muscleGroup: MuscleGroup,
    val setsCount: Int,
    val repRangeLabel: String,
    val topSetRepRange: String? = null,
    val backOffRepRange: String? = null,
    val isTopSetAnchor: Boolean = false,
    val isLengthenedPartialsEligible: Boolean = false,
    val restSeconds: Int,
    val topSetRestSeconds: Int? = null,
    val supersetGroup: String? = null,
    val supersetLabel: String? = null,
    val tempoOrNote: String? = null,
    val setupCue: String,
    val swapAlternatives: List<String> = emptyList()
)

data class SeedCardioTemplate(
    val dayOfWeek: Int,
    val sessionType: CardioSessionType,
    val title: String,
    val protocol: String,
    val defaultModality: String,
    val defaultIntervals: String? = null,
    val defaultDurationMin: Int? = null,
    val defaultDropCm: Int? = null,
    val defaultBoxCm: Int? = null,
    val defaultPlyoSets: Int? = null,
    val defaultPlyoReps: Int? = null
)

object DefaultProgramSeed {

    const val POST_LEG_FLUSH_PROTOCOL =
        "3–5 min treadmill walk @ 0% incline, 2 km/h + 45s/side Couch Stretch"

    val daySchedules: List<DayScheduleMeta> = listOf(
        DayScheduleMeta(
            dayOfWeek = 1,
            shortLabel = "Mon",
            fullDayName = "Monday",
            splitTitle = "Push",
            subtitle = "18 sets + Optional Sprints (W2–W5)",
            hasPostLegFlush = false
        ),
        DayScheduleMeta(
            dayOfWeek = 2,
            shortLabel = "Tue",
            fullDayName = "Tuesday",
            splitTitle = "Pull",
            subtitle = "19 sets • Lower Body OFF",
            hasPostLegFlush = false
        ),
        DayScheduleMeta(
            dayOfWeek = 3,
            shortLabel = "Wed",
            fullDayName = "Wednesday",
            splitTitle = "Legs A",
            subtitle = "18 sets + Block A Plyo Primer + Flush",
            hasPostLegFlush = true
        ),
        DayScheduleMeta(
            dayOfWeek = 4,
            shortLabel = "Thu",
            fullDayName = "Thursday",
            splitTitle = "Rest Day 1",
            subtitle = "Zone 2 #1 Spin Bike (25–30 min)",
            hasPostLegFlush = false
        ),
        DayScheduleMeta(
            dayOfWeek = 5,
            shortLabel = "Fri",
            fullDayName = "Friday",
            splitTitle = "Upper",
            subtitle = "24 sets • Lower Body OFF",
            hasPostLegFlush = false
        ),
        DayScheduleMeta(
            dayOfWeek = 6,
            shortLabel = "Sat",
            fullDayName = "Saturday",
            splitTitle = "Legs B",
            subtitle = "20 sets + Post-Leg Flush",
            hasPostLegFlush = true
        ),
        DayScheduleMeta(
            dayOfWeek = 7,
            shortLabel = "Sun",
            fullDayName = "Sunday",
            splitTitle = "Rest Day 2",
            subtitle = "Zone 2 #2 Spin Bike / Brisk Walk",
            hasPostLegFlush = false
        )
    )

    fun dayMeta(dayOfWeek: Int): DayScheduleMeta =
        daySchedules.firstOrNull { it.dayOfWeek == dayOfWeek } ?: daySchedules.first()

    val cardioTemplates: List<SeedCardioTemplate> = listOf(
        SeedCardioTemplate(
            dayOfWeek = 1,
            sessionType = CardioSessionType.SPRINTS,
            title = "Mon Optional Sprints",
            protocol = "W2–W5: 6–8×10–15s Uphill OR High-Resistance Spin/Assault Bike (full walk/spin recovery).",
            defaultModality = "Spin / Assault Bike",
            defaultIntervals = "6–8×10–15s",
            defaultDurationMin = 15
        ),
        SeedCardioTemplate(
            dayOfWeek = 3,
            sessionType = CardioSessionType.PLYO_PRIMER,
            title = "Block A Plyo Primer",
            protocol = "FIRST while fresh (W2–W5): Standing Box Jump (up to 90 cm) or Depth→Box (30→60 cm), 3–4×3–5 (max 20 contacts), 2–3 min rest.",
            defaultModality = "Depth→Box (30→60 cm)",
            defaultDropCm = 30,
            defaultBoxCm = 60,
            defaultPlyoSets = 4,
            defaultPlyoReps = 4
        ),
        SeedCardioTemplate(
            dayOfWeek = 4,
            sessionType = CardioSessionType.ZONE2,
            title = "Zone 2 #1 — Spin Bike",
            protocol = "25–30 min @ 120–135 bpm, strict nasal breathing. Flush lower-body fatigue.",
            defaultModality = "Spin Bike",
            defaultDurationMin = 30
        ),
        SeedCardioTemplate(
            dayOfWeek = 7,
            sessionType = CardioSessionType.ZONE2,
            title = "Zone 2 #2 — Spin / Brisk Walk",
            protocol = "25–30 min @ 120–135 bpm, strict nasal breathing. Spin Bike or incline-free brisk walk.",
            defaultModality = "Spin Bike / Brisk Walk",
            defaultDurationMin = 30
        )
    )

    val exercises: List<SeedExercise> = listOf(
        // ==================== MONDAY — PUSH (18 sets) ====================
        SeedExercise(
            id = 101L,
            dayOfWeek = 1,
            orderIndex = 1,
            name = "Incline Converging Chest Press 30°",
            muscleGroup = MuscleGroup.CHEST,
            setsCount = 3,
            repRangeLabel = "1×5–7 Top + 2×8–10 Back-Off (-15%)",
            topSetRepRange = "5–7",
            backOffRepRange = "8–10",
            isTopSetAnchor = true,
            isLengthenedPartialsEligible = false,
            restSeconds = 150,
            topSetRestSeconds = 180,
            tempoOrNote = "150–180s rest • Controlled 2s eccentric",
            setupCue = "Seat height so handles align across mid-upper sternum. Pin scapulae down & back, 30° elbow tuck, drive smoothly along the converging arc without rolling shoulders forward.",
            swapAlternatives = listOf(
                "30° Smith Machine Incline Press",
                "30° Incline Dumbbell Press",
                "Plate-Loaded Iso-Lateral Incline Press"
            )
        ),
        SeedExercise(
            id = 102L,
            dayOfWeek = 1,
            orderIndex = 2,
            name = "65° Smith Machine Shoulder Press",
            muscleGroup = MuscleGroup.FRONT_DELTS,
            setsCount = 2,
            repRangeLabel = "2×8–10",
            restSeconds = 120,
            setupCue = "Set bench near 65° (one notch below vertical) centered under Smith bar so it tracks just in front of chin/upper chest. Grip slightly wider than shoulders with stacked wrists, elbows angled ~30° forward in the scapular plane, and press smoothly without lumbar arch.",
            swapAlternatives = listOf(
                "High-Incline Shoulder Press 65° (Machine)",
                "Seated Dumbbell Shoulder Press 65°",
                "Plate-Loaded Converging Overhead Press"
            )
        ),
        SeedExercise(
            id = 103L,
            dayOfWeek = 1,
            orderIndex = 3,
            name = "Dual-Cable Chest Fly",
            muscleGroup = MuscleGroup.CHEST,
            setsCount = 3,
            repRangeLabel = "3×10–12",
            isLengthenedPartialsEligible = true,
            restSeconds = 90,
            setupCue = "Set dual pulleys at mid-chest height (seated on upright bench or staggered standing stance). Keep chest proud with a slight fixed elbow bend, sweep inner biceps together across mid-sternum, and pause briefly in the deep lengthened stretch.",
            swapAlternatives = listOf(
                "Pec Deck Fly (Machine)",
                "Converging Pec Fly Machine"
            )
        ),
        SeedExercise(
            id = 104L,
            dayOfWeek = 1,
            orderIndex = 4,
            name = "Cuffed One-Arm Cable Lateral Raise",
            muscleGroup = MuscleGroup.SIDE_DELTS,
            setsCount = 4,
            repRangeLabel = "4×10–12",
            isLengthenedPartialsEligible = true,
            restSeconds = 60,
            setupCue = "Set pulley at wrist/hip height so peak tension hits the lengthened range. Brace off-hand on upright, sweep cuff out 30° in front of torso (scapular plane), lead with elbow to shoulder height.",
            swapAlternatives = listOf(
                "Single-Arm Cable Lateral Raise (D-Handle)",
                "Egyptian Cable Lateral Raise",
                "Lean-Away Dumbbell Lateral Raise"
            )
        ),
        SeedExercise(
            id = 105L,
            dayOfWeek = 1,
            orderIndex = 5,
            name = "Cross-Body Single-Arm Triceps Ext (Cable)",
            muscleGroup = MuscleGroup.TRICEPS,
            setsCount = 3,
            repRangeLabel = "3×10–12",
            restSeconds = 75,
            setupCue = "High pulley, grab bare ball/cuff across body. Pin upper arm slightly abducted (~25°) along the cable line, extend elbow smoothly to full lockout without letting shoulder roll.",
            swapAlternatives = listOf(
                "Single-Arm Rope Triceps Pushdown",
                "V-Bar Cable Triceps Pushdown"
            )
        ),
        SeedExercise(
            id = 106L,
            dayOfWeek = 1,
            orderIndex = 6,
            name = "Katana Overhead Dual-Cable Ext",
            muscleGroup = MuscleGroup.TRICEPS,
            setsCount = 3,
            repRangeLabel = "3×10–12",
            restSeconds = 75,
            setupCue = "Dual cables set around waist height; step forward into staggered stance with arms raised overhead. Keep elbows pointed forward/upward, let forearms drop deep behind head for full long-head stretch, then extend cleanly.",
            swapAlternatives = listOf(
                "Overhead Rope Cable Triceps Extension",
                "Single-Arm Overhead Cable Extension"
            )
        ),

        // ==================== TUESDAY — PULL (19 sets) ====================
        SeedExercise(
            id = 201L,
            dayOfWeek = 2,
            orderIndex = 1,
            name = "Single-Arm Kneeling Iliac Lat Pulldown",
            muscleGroup = MuscleGroup.LATS,
            setsCount = 3,
            repRangeLabel = "3×8–10/arm",
            restSeconds = 90,
            setupCue = "Half-kneel facing high cable with ~20° torso lean. Align cable with working arm, drive elbow straight down toward hip pocket (iliac crest) — stop when elbow reaches torso line to avoid shoulder roll.",
            swapAlternatives = listOf(
                "Seated Single-Arm High-Cable Lat Pulldown",
                "Iso-Lateral High-Row Machine (Unilateral)"
            )
        ),
        SeedExercise(
            id = 202L,
            dayOfWeek = 2,
            orderIndex = 2,
            name = "Chest-Supported Wide T-Bar Row (Machine)",
            muscleGroup = MuscleGroup.UPPER_MID_BACK,
            setsCount = 3,
            repRangeLabel = "1×6–8 Top + 2×9–11 Back-Off (-15%)",
            topSetRepRange = "6–8",
            backOffRepRange = "9–11",
            isTopSetAnchor = true,
            restSeconds = 150,
            setupCue = "Position upper sternum flush on pad with wide pronated/semi-pronated handles. Let scapulae protract fully at bottom, then flare elbows ~45–60° and drive them back to squeeze traps & rhomboids.",
            swapAlternatives = listOf(
                "Plate-Loaded Wide Chest-Supported Row",
                "Incline Bench Wide Dumbbell Row"
            )
        ),
        SeedExercise(
            id = 203L,
            dayOfWeek = 2,
            orderIndex = 3,
            name = "Chest-Supported Neutral Close Row (Machine)",
            muscleGroup = MuscleGroup.LATS,
            setsCount = 3,
            repRangeLabel = "3×8–10",
            restSeconds = 120,
            setupCue = "Use neutral narrow handles with seat adjusted so forearms track parallel to the floor. Keep elbows tight to ribs and pull toward lower abdomen/hips; pause 1s at peak contraction.",
            swapAlternatives = listOf(
                "Close Neutral-Grip Seated Cable Row",
                "Single-Arm Chest-Supported Machine Row"
            )
        ),
        SeedExercise(
            id = 204L,
            dayOfWeek = 2,
            orderIndex = 4,
            name = "Cross-Body Dual-Cable Rear Delt Fly",
            muscleGroup = MuscleGroup.REAR_DELTS,
            setsCount = 3,
            repRangeLabel = "3×12–15",
            isLengthenedPartialsEligible = true,
            restSeconds = 60,
            setupCue = "Set dual pulleys at shoulder height and grab opposite bare cables/cuffs (left hand right cable, right hand left cable). Step back into tension, keep scapulae quiet (avoid hard pinching), and sweep arms out & back along a ~45° rear-delt line until humerus aligns with torso.",
            swapAlternatives = listOf(
                "Reverse Pec Deck Neutral Grip",
                "Chest-Supported Rear Delt Machine Fly"
            )
        ),
        SeedExercise(
            id = 205L,
            dayOfWeek = 2,
            orderIndex = 5,
            name = "Preacher Curl (Machine/Cable)",
            muscleGroup = MuscleGroup.BICEPS,
            setsCount = 3,
            repRangeLabel = "3×8–10",
            isLengthenedPartialsEligible = true,
            restSeconds = 75,
            setupCue = "Armpits firmly tucked over top of pad, triceps glued down. Lower under 2–3s control to ~95% elbow extension (tension on, no slamming lockout), then curl smoothly without lifting elbows off pad.",
            swapAlternatives = listOf(
                "Single-Arm Dumbbell Preacher Curl",
                "Machine Biceps Curl (Cam-Loaded)"
            )
        ),
        SeedExercise(
            id = 206L,
            dayOfWeek = 2,
            orderIndex = 6,
            name = "60° Incline Behind-the-Back Cable Curl",
            muscleGroup = MuscleGroup.BICEPS,
            setsCount = 2,
            repRangeLabel = "2×10–12",
            restSeconds = 75,
            setupCue = "Low pulley behind you (or 60° incline bench facing away). Step forward until humerus sits ~20–30° behind torso for deep long-head stretch; keep elbow pinned in space as you curl.",
            swapAlternatives = listOf(
                "60° Incline Dumbbell Curl",
                "Bayesian Single-Arm Cable Curl"
            )
        ),
        SeedExercise(
            id = 207L,
            dayOfWeek = 2,
            orderIndex = 7,
            name = "Reverse EZ-Bar Curl (Cable)",
            muscleGroup = MuscleGroup.FOREARMS,
            setsCount = 2,
            repRangeLabel = "2×12–15",
            restSeconds = 60,
            setupCue = "Low cable with EZ-bar attachment, pronated (overhand) thumb-over or full grip. Keep wrists neutral (don't flex down), elbows pinned at sides, squeeze brachioradialis & extensors at top.",
            swapAlternatives = listOf(
                "Reverse Straight-Bar Cable Curl",
                "Zottman Dumbbell Curl"
            )
        ),

        // ==================== WEDNESDAY — LEGS A (18 sets) ====================
        SeedExercise(
            id = 301L,
            dayOfWeek = 3,
            orderIndex = 1,
            name = "Seated Leg Curl (Machine)",
            muscleGroup = MuscleGroup.HAMSTRINGS,
            setsCount = 3,
            repRangeLabel = "3×8–10",
            isLengthenedPartialsEligible = true,
            restSeconds = 90,
            setupCue = "Align knee joint directly with machine pivot, lock lap pad tightly over thighs to prevent pelvic tuck. Start from full knee extension for maximal lengthened tension, curl smoothly and hold 1s at peak.",
            swapAlternatives = listOf(
                "Single-Leg Seated Leg Curl",
                "Lying Leg Curl (Machine)"
            )
        ),
        SeedExercise(
            id = 302L,
            dayOfWeek = 3,
            orderIndex = 2,
            name = "Hack / Pendulum Squat (Alt: Smith)",
            muscleGroup = MuscleGroup.QUADS,
            setsCount = 3,
            repRangeLabel = "1×6–8 Top + 2×9–12 Back-Off (-15%)",
            topSetRepRange = "6–8",
            backOffRepRange = "9–12",
            isTopSetAnchor = true,
            restSeconds = 180,
            setupCue = "Place feet mid-low on platform, shoulder-width with toes slightly turned out. Brace back & pelvis flush into pad, descend under 3s control to full knee flexion (hamstrings to calves), drive smoothly out of bottom.",
            swapAlternatives = listOf(
                "Smith Machine High-Bar Squat (Heels Elevated)",
                "Belt Squat Machine",
                "V-Squat Machine"
            )
        ),
        SeedExercise(
            id = 303L,
            dayOfWeek = 3,
            orderIndex = 3,
            name = "45° Leg Press Low & Narrow",
            muscleGroup = MuscleGroup.QUADS,
            setsCount = 3,
            repRangeLabel = "3×10–12",
            restSeconds = 150,
            setupCue = "Feet low on sled (heels stay glued!) at hip-width stance to maximize knee flexion. Pull yourself into the seat using side handles so lower back never rounds off the pad; stop right before lumbar tuck.",
            swapAlternatives = listOf(
                "Horizontal Selectorized Leg Press (Low Stance)",
                "Linear Hack Press"
            )
        ),
        SeedExercise(
            id = 304L,
            dayOfWeek = 3,
            orderIndex = 4,
            name = "Leg Extension (Machine)",
            muscleGroup = MuscleGroup.QUADS,
            setsCount = 3,
            repRangeLabel = "3×12–15",
            isLengthenedPartialsEligible = true,
            restSeconds = 75,
            setupCue = "Align knees with cam pivot, shin pad just above ankle crease. Grip handles to pin hips into seat, extend to crisp top squeeze (1s pause), and control full 3s lowering into deep knee bend.",
            swapAlternatives = listOf(
                "Single-Leg Extension (Machine)",
                "Reverse Nordic / Sissy Squat (Supported)"
            )
        ),
        SeedExercise(
            id = 305L,
            dayOfWeek = 3,
            orderIndex = 5,
            name = "Standing / Leg Press Calf Raise",
            muscleGroup = MuscleGroup.CALVES,
            setsCount = 3,
            repRangeLabel = "3×10–12",
            restSeconds = 75,
            tempoOrNote = "2s dead-stop bottom pause",
            setupCue = "Knees nearly straight (soft unlock, not bending during reps). Lower slowly into full dorsiflexion, hold a strict 2-second dead-stop pause at the bottom to kill Achilles bounce, then drive up through big-toe mound.",
            swapAlternatives = listOf(
                "Smith Machine Standing Calf Raise (on Block)",
                "Donkey Calf Raise Machine"
            )
        ),
        SeedExercise(
            id = 306L,
            dayOfWeek = 3,
            orderIndex = 6,
            name = "Panatta Dual-Axis Ab Crunch",
            muscleGroup = MuscleGroup.ABS_CORE,
            setsCount = 3,
            repRangeLabel = "3×10–15",
            restSeconds = 60,
            setupCue = "Lock hips/legs stably, exhale fully as you flex thoracic & lumbar spine (think ribs rolling toward pelvis rather than hinging at hips). Control slow spinal extension back to neutral-stretch.",
            swapAlternatives = listOf(
                "Selectorized Seated Ab Crunch Machine",
                "Kneeling Cable Rope Crunch"
            )
        ),

        // ==================== FRIDAY — UPPER (24 sets) ====================
        SeedExercise(
            id = 501L,
            dayOfWeek = 5,
            orderIndex = 1,
            name = "Flat Converging Chest Press (Machine)",
            muscleGroup = MuscleGroup.CHEST,
            setsCount = 3,
            repRangeLabel = "1×6–8 Top + 2×8–10 Back-Off (-15%)",
            topSetRepRange = "6–8",
            backOffRepRange = "8–10",
            isTopSetAnchor = true,
            restSeconds = 150,
            setupCue = "Set seat so handles line up with mid-lower chest. Retract & depress scapulae into pad, keep wrists stacked over forearms, pause briefly in deep stretch and press smoothly along converging path.",
            swapAlternatives = listOf(
                "Smith Machine Flat Bench Press",
                "Flat Dumbbell Chest Press",
                "Plate-Loaded Iso-Lateral Flat Press"
            )
        ),
        SeedExercise(
            id = 502L,
            dayOfWeek = 5,
            orderIndex = 2,
            name = "Wide Neutral-Grip Lat Pulldown",
            muscleGroup = MuscleGroup.LATS,
            setsCount = 3,
            repRangeLabel = "3×8–10",
            restSeconds = 120,
            setupCue = "Use MAG/neutral shoulder-to-wide bar with thighs snug under pad. Slight 15° torso lean, initiate by depressing shoulder blades, pull elbows down toward front of ribs; let lats stretch fully overhead.",
            swapAlternatives = listOf(
                "Assisted Wide Neutral Pull-Up",
                "Diverging Lat Pulldown Machine"
            )
        ),
        SeedExercise(
            id = 503L,
            dayOfWeek = 5,
            orderIndex = 3,
            name = "30° Low-to-High Seated Cable Fly",
            muscleGroup = MuscleGroup.CHEST,
            setsCount = 3,
            repRangeLabel = "3×10–12",
            restSeconds = 75,
            setupCue = "Set bench at 30° centered between low pulleys. Keep chest lifted and elbows softly locked, sweep hands upward and inward across upper pecs (clavicular fibers) to meet at eye/chin line.",
            swapAlternatives = listOf(
                "Standing Low-to-High Cable Fly",
                "Incline Converging Fly Machine"
            )
        ),
        SeedExercise(
            id = 504L,
            dayOfWeek = 5,
            orderIndex = 4,
            name = "Wide Pronated Seated Cable Row",
            muscleGroup = MuscleGroup.UPPER_MID_BACK,
            setsCount = 3,
            repRangeLabel = "3×8–10",
            restSeconds = 120,
            setupCue = "Wide pronated bar or dual D-handles. Keep torso tall and braced (no swinging), let shoulders round forward smoothly on eccentric, then pull elbows wide at ~45–60° to lower sternum.",
            swapAlternatives = listOf(
                "Wide Chest-Supported Machine Row",
                "High-Pulley Wide Cable Row"
            )
        ),
        SeedExercise(
            id = 505L,
            dayOfWeek = 5,
            orderIndex = 5,
            name = "Machine Lateral Raise",
            muscleGroup = MuscleGroup.SIDE_DELTS,
            setsCount = 4,
            repRangeLabel = "4×12–15",
            isLengthenedPartialsEligible = true,
            restSeconds = 60,
            setupCue = "Align shoulder joint with machine pivot, lean chest lightly forward into pad. Drive pads outward with outer elbows (keep traps relaxed & depressed), pause briefly at horizontal.",
            swapAlternatives = listOf(
                "Cuffed Cable Lateral Raise",
                "Seated Dumbbell Lateral Raise"
            )
        ),
        SeedExercise(
            id = 506L,
            dayOfWeek = 5,
            orderIndex = 6,
            name = "Rope Hammer Curl (Cable)",
            muscleGroup = MuscleGroup.BICEPS,
            setsCount = 3,
            repRangeLabel = "3×10–12",
            restSeconds = 0,
            supersetGroup = "FRI_ARMS",
            supersetLabel = "Superset A",
            tempoOrNote = "0s rest → straight into Superset B",
            setupCue = "Low cable with rope, neutral thumb-up grip. Pin elbows tightly at sides, curl smoothly toward shoulders without swinging torso, control eccentric — immediately transition to Superset B.",
            swapAlternatives = listOf(
                "Cross-Body Dumbbell Hammer Curl",
                "Single-Arm Cable Hammer Curl"
            )
        ),
        SeedExercise(
            id = 507L,
            dayOfWeek = 5,
            orderIndex = 7,
            name = "Incline Rope Skull Crushers 45°",
            muscleGroup = MuscleGroup.TRICEPS,
            setsCount = 3,
            repRangeLabel = "3×10–12",
            restSeconds = 75,
            supersetGroup = "FRI_ARMS",
            supersetLabel = "Superset B",
            tempoOrNote = "75s rest after completing A+B pair",
            setupCue = "45° incline bench facing away from low-mid cable with rope. Keep upper arms angled slightly back behind vertical, fold elbows deeply behind head for long-head stretch, extend cleanly.",
            swapAlternatives = listOf(
                "Overhead Rope Cable Extension",
                "Seated EZ-Bar Overhead Extension (Cable)"
            )
        ),
        SeedExercise(
            id = 508L,
            dayOfWeek = 5,
            orderIndex = 8,
            name = "High-to-Forehead Rope Face Pull",
            muscleGroup = MuscleGroup.REAR_DELTS,
            setsCount = 2,
            repRangeLabel = "2×15–20",
            restSeconds = 60,
            setupCue = "Pulley slightly above head height, neutral thumbs-back grip on long rope. Pull center of rope toward forehead while externally rotating forearms so wrists beat elbows back; hold 1s peak.",
            swapAlternatives = listOf(
                "Seated High-Cable Face Pull",
                "Reverse Pec Deck (High Reps)"
            )
        ),

        // ==================== SATURDAY — LEGS B (20 sets) ====================
        SeedExercise(
            id = 601L,
            dayOfWeek = 6,
            orderIndex = 1,
            name = "Lying Leg Curl (Machine)",
            muscleGroup = MuscleGroup.HAMSTRINGS,
            setsCount = 3,
            repRangeLabel = "3×10–12",
            isLengthenedPartialsEligible = true,
            restSeconds = 90,
            setupCue = "Align knees just off pad edge with pivot, press hips firmly DOWN into bench (glutes slightly braced) so pelvis never pops up as you curl. Smooth 3s lowering to full extension.",
            swapAlternatives = listOf(
                "Seated Leg Curl (Machine)",
                "Standing Unilateral Leg Curl Machine"
            )
        ),
        SeedExercise(
            id = 602L,
            dayOfWeek = 6,
            orderIndex = 2,
            name = "Smith Machine RDL (Alt: DB RDL)",
            muscleGroup = MuscleGroup.HAMSTRINGS,
            setsCount = 3,
            repRangeLabel = "1×6–8 Top + 2×8–10 Back-Off (-15%)",
            topSetRepRange = "6–8",
            backOffRepRange = "8–10",
            isTopSetAnchor = true,
            restSeconds = 180,
            setupCue = "Stand with bar over mid-foot, soft fixed knee angle (~15°). Lock lats tight, push hips straight BACK until hamstrings hit maximal stretch (usually mid-shin), then drive hips forward without lumbar hyperextension.",
            swapAlternatives = listOf(
                "Dumbbell Romanian Deadlift",
                "45° Back Extension (Hamstring-Biased)"
            )
        ),
        SeedExercise(
            id = 603L,
            dayOfWeek = 6,
            orderIndex = 3,
            name = "Smith Bulgarian Split Squat",
            muscleGroup = MuscleGroup.QUADS,
            setsCount = 3,
            repRangeLabel = "3×8–10/leg",
            restSeconds = 120,
            setupCue = "Rear foot relaxed on roller/bench, front foot planted under bar with vertical torso for quad bias. Drop straight down letting front knee travel over toes, keep weight through whole front foot.",
            swapAlternatives = listOf(
                "Dumbbell Bulgarian Split Squat (Supported)",
                "Single-Leg 45° Leg Press"
            )
        ),
        SeedExercise(
            id = 604L,
            dayOfWeek = 6,
            orderIndex = 4,
            name = "Hip Thrust / Glute Drive Machine",
            muscleGroup = MuscleGroup.GLUTES,
            setsCount = 3,
            repRangeLabel = "3×8–10",
            restSeconds = 120,
            setupCue = "Upper back/scapulae anchored on pad, belt snug across hip crease, shins vertical at lockout. Keep chin tucked (ribs down), drive through heels into full posterior pelvic tilt and pause 1s at top.",
            swapAlternatives = listOf(
                "Smith Machine Hip Thrust",
                "Cable Pull-Through / Glute Bridge Machine"
            )
        ),
        SeedExercise(
            id = 605L,
            dayOfWeek = 6,
            orderIndex = 5,
            name = "Hip Adduction Machine",
            muscleGroup = MuscleGroup.ADDUCTORS,
            setsCount = 2,
            repRangeLabel = "2×10–12",
            restSeconds = 75,
            setupCue = "Set starting pin for a comfortable deep stretch without pelvis tipping. Sit tall holding side handles, squeeze inner thighs smoothly together (1s hold), control eccentric without letting weight stack slam.",
            swapAlternatives = listOf(
                "Copenhagen Plank (Short Lever)",
                "Cable Standing Hip Adduction"
            )
        ),
        SeedExercise(
            id = 606L,
            dayOfWeek = 6,
            orderIndex = 6,
            name = "Standing / Leg Press Calf Raise",
            muscleGroup = MuscleGroup.CALVES,
            setsCount = 3,
            repRangeLabel = "3×12–15",
            restSeconds = 75,
            tempoOrNote = "2s dead-stop bottom pause",
            setupCue = "Straight-leg position on standing machine or leg press sled. Full controlled stretch into deep dorsiflexion, hold strict 2-second dead-stop bottom pause on every rep, then explode to full plantarflexion.",
            swapAlternatives = listOf(
                "Smith Machine Standing Calf Raise",
                "45° Leg Press Calf Raise"
            )
        ),
        SeedExercise(
            id = 607L,
            dayOfWeek = 6,
            orderIndex = 7,
            name = "Kneeling Cable Crunch",
            muscleGroup = MuscleGroup.ABS_CORE,
            setsCount = 3,
            repRangeLabel = "3×10–12",
            restSeconds = 60,
            setupCue = "Kneel facing high pulley with rope locked beside temples/ears. Keep hips stacked vertically over knees (no sitting back on heels), curl sternum down toward pelvis via spinal flexion, exhale hard at bottom.",
            swapAlternatives = listOf(
                "Panatta Dual-Axis Ab Crunch",
                "Hanging Knee / Leg Raise (Controlled)"
            )
        )
    )
}
