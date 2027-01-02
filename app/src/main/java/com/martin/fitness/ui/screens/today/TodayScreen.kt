package com.martin.fitness.ui.screens.today

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.martin.fitness.data.local.CardioPlyoLogEntity
import com.martin.fitness.domain.CardioSessionType
import com.martin.fitness.domain.CatalogEquipment
import com.martin.fitness.domain.DefaultProgramSeed
import com.martin.fitness.domain.SmartSwapRanker
import com.martin.fitness.domain.LandingSymmetry
import com.martin.fitness.domain.PlateCalculator
import com.martin.fitness.domain.PlyoContactStatus
import com.martin.fitness.domain.SessionStatsCalculator
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.domain.WorkoutSessionLifecycle
import com.martin.fitness.domain.WorkoutSessionPhase
import com.martin.fitness.ui.PendingFinishReviewRequest
import com.martin.fitness.ui.components.AdaptiveBottomSheet
import com.martin.fitness.ui.components.AdaptiveCheckbox
import com.martin.fitness.ui.components.AdaptiveDialog
import com.martin.fitness.ui.components.AdaptiveSwitch
import com.martin.fitness.ui.components.AdaptiveTabScaffold
import com.martin.fitness.ui.components.ColorOsContourStyle
import com.martin.fitness.ui.components.ColorOsMotionMode
import com.martin.fitness.ui.components.CompactNumberPillField
import com.martin.fitness.ui.components.IrisSetCheckButton
import com.martin.fitness.ui.components.LabeledPillField
import com.martin.fitness.ui.components.MartinCard
import com.martin.fitness.ui.components.SemanticBadge
import com.martin.fitness.ui.components.WeekWaveBanner
import com.martin.fitness.ui.components.adaptivePress
import com.martin.fitness.ui.components.colorOsInteractiveSurface
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.LocalSemanticColors
import dev.irisui.content.IrisDivider
import dev.irisui.effects.buttonRim
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic

private val DIGITS_REGEX = Regex("\\d+")
private val WEIGHT_STEP_OPTIONS = listOf(1.25, 2.5, 5.0)

@Composable
fun TodayScreen(
    selectedDayOfWeek: Int,
    isManualDayOverride: Boolean,
    keepScreenAwake: Boolean,
    pendingFinishReview: PendingFinishReviewRequest? = null,
    pendingOpenFocusedWorkout: Boolean = false,
    pendingFocusExerciseId: Long? = null,
    onConsumePendingFinishReview: () -> Unit = {},
    onConsumePendingOpenFocusedWorkout: () -> Unit = {},
    onConsumePendingFocusExerciseId: () -> Unit = {},
    onFocusedModeChange: (Boolean) -> Unit = {},
    onResetDayToToday: () -> Unit,
    onSelectDay: (Int) -> Unit,
    onOpenCardioTab: () -> Unit,
    onOpenWeekPicker: () -> Unit = {},
    viewModel: TodayViewModel = hiltViewModel()
) {
    LaunchedEffect(selectedDayOfWeek) {
        viewModel.selectDay(selectedDayOfWeek)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val catalogExercises by viewModel.catalogExercises.collectAsStateWithLifecycle()
    val historySheetState by viewModel.historySheetState.collectAsStateWithLifecycle()
    val wrapUpAutoOpenEvent by viewModel.wrapUpAutoOpenEvent.collectAsStateWithLifecycle()
    val style = LocalAppStyle.current
    val dayMeta = DefaultProgramSeed.dayMeta(state.selectedDayOfWeek)
    val waveSpec = TrainingCalculators.weekWaveSpec(state.activeWeek)
    val listState = rememberLazyListState()
    val view = LocalView.current

    var focusedExerciseIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var focusNavigationNonce by remember { mutableIntStateOf(0) }
    var showWrapUpSheet by remember { mutableStateOf(false) }
    var wrapUpSuggestedMinutesOverride by remember { mutableStateOf<Int?>(null) }
    var wrapUpDurationCaption by remember { mutableStateOf<String?>(null) }
    var showSessionMenuSheet by remember { mutableStateOf(false) }
    var showCancelConfirmDialog by remember { mutableStateOf(false) }

    // Hoisted Smart Swap & Exercise Detail state (preserves Swap query/filter across Detail roundtrip)
    var smartSwapExerciseId by remember { mutableStateOf<Long?>(null) }
    var swapSearchQuery by remember { mutableStateOf("") }
    var swapEquipmentFilter by remember { mutableStateOf<CatalogEquipment?>(null) }
    var detailPayload by remember { mutableStateOf<ExerciseDetailPayload?>(null) }
    var lastDetailPayload by remember { mutableStateOf<ExerciseDetailPayload?>(null) }
    var returnToSwapAfterDetail by remember { mutableStateOf(false) }
    if (detailPayload != null) {
        lastDetailPayload = detailPayload
    }

    LaunchedEffect(focusedExerciseIndex) {
        onFocusedModeChange(focusedExerciseIndex != null)
    }
    DisposableEffect(Unit) {
        onDispose { onFocusedModeChange(false) }
    }
    // Reset focused mode cleanly if user switches to a rest day with 0 exercises
    LaunchedEffect(state.selectedDayOfWeek, state.exercises.isEmpty()) {
        if (state.exercises.isEmpty()) {
            focusedExerciseIndex = null
        }
    }
    // Clear hoisted swap/detail sheets on day change so a swap can never write to the wrong day
    LaunchedEffect(state.selectedDayOfWeek) {
        smartSwapExerciseId = null
        detailPayload = null
        returnToSwapAfterDetail = false
    }

    // Notification handoff: EXTRA_START_WORKOUT_FROM_NOTIFICATION opens Focused Mode on first incomplete exercise.
    // Always consume once loaded (including Rest Days) so stale flags never hijack future lifting days.
    LaunchedEffect(pendingOpenFocusedWorkout, state.isLoading, state.exercises.size) {
        if (pendingOpenFocusedWorkout && !state.isLoading) {
            if (state.exercises.isNotEmpty()) {
                val firstIncomplete = state.exercises.indexOfFirst { !it.isAllCompleted }
                focusedExerciseIndex = if (firstIncomplete >= 0) firstIncomplete else 0
                focusNavigationNonce += 1
            }
            onConsumePendingOpenFocusedWorkout()
        }
    }

    // Widget / Live Pill row deep-link handoff: opens Focused Mode directly on the tapped exercise
    LaunchedEffect(
        pendingFocusExerciseId,
        state.isLoading,
        state.selectedDayOfWeek,
        state.exercises
    ) {
        val targetId = pendingFocusExerciseId ?: return@LaunchedEffect
        if (!state.isLoading && state.selectedDayOfWeek == selectedDayOfWeek) {
            val idx = state.exercises.indexOfFirst { it.exercise.id == targetId }
            if (idx >= 0) {
                focusedExerciseIndex = idx
                focusNavigationNonce += 1
            }
            onConsumePendingFocusExerciseId()
        }
    }
    LaunchedEffect(wrapUpAutoOpenEvent) {
        if (wrapUpAutoOpenEvent != null) {
            wrapUpSuggestedMinutesOverride = null
            wrapUpDurationCaption = null
            showWrapUpSheet = true
            viewModel.consumeWrapUpAutoOpen()
        }
    }

    // Cold-start safe handoff from the Unfinished Workout Reminder notification:
    // Wait until TodayUiState has fully loaded the matching (week, day) and exercises
    // before opening SessionWrapUpSheet so tonnage & completed sets are never 0/0.
    LaunchedEffect(
        pendingFinishReview,
        state.isLoading,
        state.mesocycle?.id,
        state.activeWeek,
        state.selectedDayOfWeek,
        state.exercises.size
    ) {
        val req = pendingFinishReview ?: return@LaunchedEffect
        val ready = !state.isLoading &&
            state.mesocycle != null &&
            state.activeWeek == req.targetWeek &&
            state.selectedDayOfWeek == req.targetDayOfWeek &&
            state.exercises.isNotEmpty()
        if (ready) {
            wrapUpSuggestedMinutesOverride = req.suggestedDurationMinutes
            wrapUpDurationCaption = if (req.fromInactivityReminder) "Suggested from last logged set" else null
            showWrapUpSheet = true
            onConsumePendingFinishReview()
        }
    }

    val activeSession = state.workoutSession
    val sessionPhase = WorkoutSessionLifecycle.resolvePhase(
        startedAtEpochMs = activeSession?.startedAtEpochMs,
        completedAtEpochMs = activeSession?.completedAtEpochMs
    )

    val pageTitle = "${dayMeta.fullDayName} · ${dayMeta.splitTitle}"
    val totalDaySets = state.exercises.sumOf { it.effectiveSetCount }
    val completedDaySets = state.exercises.sumOf { ex -> ex.sets.count { it.isCompleted } }

    // Computed strictly on demand when SessionWrapUpSheet opens (zero 1-second root ticker).
    val wrapUpProposedDurationSeconds = remember(
        showWrapUpSheet,
        sessionPhase,
        activeSession?.startedAtEpochMs,
        activeSession?.durationSeconds
    ) {
        when (sessionPhase) {
            WorkoutSessionPhase.COMPLETED -> (activeSession?.durationSeconds ?: 60).coerceAtLeast(60)
            WorkoutSessionPhase.ACTIVE -> {
                val started = activeSession?.startedAtEpochMs
                if (started != null) {
                    ((System.currentTimeMillis() - started) / 1_000L).toInt().coerceAtLeast(60)
                } else {
                    60
                }
            }
            WorkoutSessionPhase.IDLE -> 60
        }
    }

    val pageSubtitle = buildString {
        append("Week ${state.activeWeek} of 7 · ${waveSpec.rirTarget}")
        if (totalDaySets > 0 && sessionPhase != WorkoutSessionPhase.ACTIVE) {
            append(" · $completedDaySets/$totalDaySets sets")
        }
        if (waveSpec.isDeload) {
            append(" · Deload")
        }
    }

    DisposableEffect(keepScreenAwake, view) {
        val window = (view.context as? Activity)?.window
        if (keepScreenAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val primerEntries = state.cardioEntries.filter {
        it.sessionType == CardioSessionType.PLYO_PRIMER || it.sessionType == CardioSessionType.SPRINTS
    }
    val standaloneCardio = state.cardioEntries.filter { it.sessionType == CardioSessionType.ZONE2 }

    var toolsSheetExerciseId by remember { mutableStateOf<Long?>(null) }
    var toolsSheetInitialWeight by remember { mutableStateOf<Double?>(null) }
    var toolsSheetFocusPlates by remember { mutableStateOf(false) }

    AdaptiveTabScaffold(
        title = pageTitle,
        subtitle = pageSubtitle,
        listState = listState,
        edgeToEdgeHorizontal = true
    ) { scaffoldPadding, largeTitle ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = scaffoldPadding,
            verticalArrangement = Arrangement.spacedBy(style.sectionSpacing)
        ) {
            if (largeTitle != null) {
                item(key = "iris_large_title", contentType = "large_title") {
                    Box(
                        modifier = Modifier.clickable(
                            onClick = {
                                if (sessionPhase == WorkoutSessionPhase.COMPLETED) showWrapUpSheet = true else onOpenWeekPicker()
                            }
                        )
                    ) {
                        largeTitle()
                    }
                }
            }

            // Subtle override chip shown ONLY when viewing a non-today day picked from Plan.
            // Fades out cleanly in the draw phase alongside the collapsing LargeTitle so it
            // never sits half-submerged in the top ProgressiveBlur scrim while scrolling.
            if (isManualDayOverride) {
                item(key = "manual_day_override_chip", contentType = "override_chip") {
                    val density = LocalDensity.current
                    val fadeDistancePx = with(density) { 36.dp.toPx() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                val scrollPx = if (listState.firstVisibleItemIndex == 0) {
                                    listState.firstVisibleItemScrollOffset.toFloat()
                                } else {
                                    fadeDistancePx
                                }
                                val progress = (scrollPx / fadeDistancePx).coerceIn(0f, 1f)
                                alpha = 1f - progress
                                val s = 1f - 0.06f * progress
                                scaleX = s
                                scaleY = s
                            }
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        val chipShape = IrisTheme.shapes.pill
                        val accent = IrisTheme.colors.accent
                        Row(
                            modifier = Modifier
                                .colorOsInteractiveSurface(
                                    shape = chipShape,
                                    backgroundColor = accent.copy(alpha = 0.16f),
                                    contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                                    motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                    haptic = IrisHaptic.Selection,
                                    withGlow = true,
                                    onClick = onResetDayToToday
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restore,
                                contentDescription = "Reset to Today",
                                tint = accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Viewing ${dayMeta.shortLabel} · Reset to Today",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Stage 1: Hero Summary Header Card (Overview CTA + Front/Back Muscle Silhouette)
            if (totalDaySets > 0) {
                item(
                    key = "workout_overview_hero_${state.selectedDayOfWeek}_${state.activeWeek}",
                    contentType = "hero_card"
                ) {
                    val firstIncompleteIdx = state.exercises.indexOfFirst { !it.isAllCompleted }.let { if (it >= 0) it else 0 }
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        WorkoutOverviewHeroCard(
                            exerciseCount = state.exercises.size,
                            completedSets = completedDaySets,
                            totalSets = totalDaySets,
                            muscleGroups = state.exercises.map { it.exercise.muscleGroup },
                            phase = sessionPhase,
                            sessionStartedAtEpochMs = activeSession?.startedAtEpochMs,
                            completedDurationSeconds = activeSession?.durationSeconds,
                            onStartWorkout = {
                                viewModel.startWorkout()
                                focusedExerciseIndex = firstIncompleteIdx
                                focusNavigationNonce += 1
                            },
                            onResumeFocused = {
                                focusedExerciseIndex = firstIncompleteIdx
                                focusNavigationNonce += 1
                            },
                            onFinishClick = {
                                wrapUpSuggestedMinutesOverride = null
                                wrapUpDurationCaption = null
                                showWrapUpSheet = true
                            },
                            onOpenCompletedSummary = {
                                wrapUpSuggestedMinutesOverride = null
                                wrapUpDurationCaption = null
                                showWrapUpSheet = true
                            },
                            onOpenMenu = { showSessionMenuSheet = true }
                        )
                    }
                }
            }

            // Stage 1: Unified Exercise List Card (with integrated Plyo / Sprints primer rows at top)
            if (state.exercises.isNotEmpty() || primerEntries.isNotEmpty()) {
                item(
                    key = "overview_exercise_list_${state.selectedDayOfWeek}_${state.activeWeek}",
                    contentType = "exercise_list_card"
                ) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        WorkoutOverviewExerciseListCard(
                            exercises = state.exercises,
                            warmupProtocol = state.warmupProtocol,
                            checkedWarmupDrillIds = state.checkedWarmupDrillIds,
                            onToggleWarmupDrill = viewModel::toggleWarmupDrill,
                            primerEntries = primerEntries,
                            activeWeek = state.activeWeek,
                            onOpenCardioTab = onOpenCardioTab,
                            onSelectExercise = { index ->
                                focusedExerciseIndex = index
                                focusNavigationNonce += 1
                            }
                        )
                    }
                }
            }

            // Post-Leg Flush on Wed & Sat
            if (dayMeta.hasPostLegFlush) {
                item(
                    key = "post_leg_flush_${state.selectedDayOfWeek}_${state.activeWeek}",
                    contentType = "post_leg_flush"
                ) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        PostLegFlushCard(
                            treadmillDone = state.postLegFlush?.treadmillDone ?: false,
                            couchStretchDone = state.postLegFlush?.couchStretchDone ?: false,
                            onChange = viewModel::updatePostLegFlush
                        )
                    }
                }
            }

            // Rest-Day Zone 2 Cardio Cards (Thu / Sun)
            items(
                items = standaloneCardio,
                key = { "cardio_${it.id}" },
                contentType = { "cardio_card" }
            ) { entry ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    TodayCardioPlyoSummaryCard(
                        entry = entry,
                        activeWeek = state.activeWeek,
                        onUpdate = viewModel::updateCardioLog,
                        onOpenCardioTab = onOpenCardioTab
                    )
                }
            }
        }
    }

    // Stage 2: Focused Single-Exercise Mode Overlay (rendered before sheets so sheets stack cleanly above it)
    val openFocusedIdx = focusedExerciseIndex
    if (openFocusedIdx != null && state.exercises.isNotEmpty()) {
        val weekRirHint = remember(waveSpec.rirTarget) {
            DIGITS_REGEX.find(waveSpec.rirTarget)?.value ?: "—"
        }
        FocusedExerciseOverlay(
            splitTitle = dayMeta.splitTitle,
            exercises = state.exercises,
            initialIndex = openFocusedIdx,
            focusNavigationNonce = focusNavigationNonce,
            isDeloadWeek = waveSpec.isDeload,
            weekTargetRirHint = weekRirHint,
            sessionPhase = sessionPhase,
            sessionStartedAtEpochMs = activeSession?.startedAtEpochMs,
            timerStateFlow = viewModel.timerState,
            onClose = { focusedExerciseIndex = null },
            onStartWorkout = viewModel::startWorkout,
            onFinishWorkoutClick = {
                wrapUpSuggestedMinutesOverride = null
                wrapUpDurationCaption = null
                showWrapUpSheet = true
            },
            onOpenSessionMenu = { showSessionMenuSheet = true },
            onUpdateSet = { item, setNumber, weight, reps, rir, completed, triggerTimer ->
                viewModel.updateSet(
                    exercise = item.exercise,
                    setNumber = setNumber,
                    weightKg = weight,
                    reps = reps,
                    rir = rir,
                    isCompleted = completed,
                    startRestTimer = triggerTimer
                )
            },
            onUpdateWarmupSet = { item, setNumber, weight, reps, completed ->
                viewModel.updateWarmupSet(
                    exercise = item.exercise,
                    setNumber = setNumber,
                    weightKg = weight,
                    reps = reps,
                    isCompleted = completed
                )
            },
            onAddWarmupSet = { item, seedInitialPair ->
                viewModel.addWarmupSet(item, seedInitialPair = seedInitialPair)
            },
            onDeleteWarmupSet = { item, setNumber ->
                viewModel.deleteWarmupSet(item.exercise, setNumber)
            },
            onApplyBackOff = { item -> viewModel.applyBackOffToRemainingSets(item) },
            onFillLastWeek = { item -> viewModel.fillExerciseFromLastWeek(item) },
            onFillDeload = { item -> viewModel.fillExerciseForDeload(item) },
            onCycleWeightStep = { item ->
                val cur = item.exercise.weightStepKg.takeIf { it > 0.0 } ?: 2.5
                val nextStep = when {
                    cur < 2.0 -> 2.5
                    cur < 4.0 -> 5.0
                    else -> 1.25
                }
                viewModel.updateWeightStep(item.exercise, nextStep)
            },
            onResetExerciseSets = { item -> viewModel.resetSetsForExercise(item) },
            onOpenToolsSheet = { item, initialWeight, focusPlates ->
                toolsSheetExerciseId = item.exercise.id
                toolsSheetInitialWeight = initialWeight
                toolsSheetFocusPlates = focusPlates
            },
            onOpenSmartSwap = { item ->
                if (smartSwapExerciseId != item.exercise.id) {
                    swapSearchQuery = ""
                    swapEquipmentFilter = null
                }
                returnToSwapAfterDetail = false
                smartSwapExerciseId = item.exercise.id
            },
            onOpenExerciseDetail = { item ->
                val resolved = SmartSwapRanker.resolveExercise(
                    name = item.displayName,
                    fallbackPrimaryMuscle = item.exercise.muscleGroup,
                    catalog = catalogExercises
                )
                returnToSwapAfterDetail = false
                detailPayload = ExerciseDetailPayload(
                    title = item.displayName,
                    catalogExercise = resolved,
                    fallbackPrimaryMuscle = item.exercise.muscleGroup,
                    fallbackSetupCue = item.exercise.setupCue,
                    canSwapDirectly = false
                )
            },
            onOpenHistorySheet = { item -> viewModel.openExerciseHistory(item.exercise) },
            onStartManualRestTimer = { item, customSeconds ->
                viewModel.startManualRestTimer(item, customSeconds)
            },
            onAdjustTimer = viewModel::adjustTimer,
            onToggleTimerPause = viewModel::toggleTimerPause,
            onDismissTimer = viewModel::dismissTimer
        )
    }

    var lastHistoryState by remember { mutableStateOf<ExerciseHistorySheetState?>(null) }
    if (historySheetState != null) {
        lastHistoryState = historySheetState
    }
    ExerciseHistoryBottomSheet(
        visible = historySheetState != null,
        state = historySheetState ?: lastHistoryState,
        onDismiss = viewModel::closeExerciseHistory
    )

    val activeToolsItem = state.exercises.firstOrNull { it.exercise.id == toolsSheetExerciseId }
    var lastToolsItem by remember { mutableStateOf<TodayExerciseUiItem?>(null) }
    if (activeToolsItem != null) {
        lastToolsItem = activeToolsItem
    }
    ExerciseToolsBottomSheet(
        visible = activeToolsItem != null,
        item = activeToolsItem ?: lastToolsItem,
        initialWeightKg = toolsSheetInitialWeight,
        focusPlatesFirst = toolsSheetFocusPlates,
        onUpdateMachineNote = { note ->
            (activeToolsItem ?: lastToolsItem)?.let { viewModel.updateMachineNote(it.exercise, note) }
        },
        onUpdateWeightStep = { step ->
            (activeToolsItem ?: lastToolsItem)?.let { viewModel.updateWeightStep(it.exercise, step) }
        },
        onUpdateCarriageWeight = { carriage ->
            (activeToolsItem ?: lastToolsItem)?.let { viewModel.updateCarriageWeight(it.exercise, carriage) }
        },
        onDismiss = { toolsSheetExerciseId = null }
    )

    val activeSmartSwapItem = state.exercises.firstOrNull { it.exercise.id == smartSwapExerciseId }
    var lastSmartSwapItem by remember { mutableStateOf<TodayExerciseUiItem?>(null) }
    if (activeSmartSwapItem != null) {
        lastSmartSwapItem = activeSmartSwapItem
    }
    SmartSwapSheet(
        visible = activeSmartSwapItem != null && detailPayload == null,
        item = activeSmartSwapItem ?: lastSmartSwapItem,
        catalog = catalogExercises,
        searchQuery = swapSearchQuery,
        onSearchQueryChange = { swapSearchQuery = it },
        selectedEquipment = swapEquipmentFilter,
        onSelectedEquipmentChange = { swapEquipmentFilter = it },
        onSelectSwap = { swapName ->
            activeSmartSwapItem?.let { viewModel.setSessionSwap(it.exercise, swapName) }
            smartSwapExerciseId = null
            returnToSwapAfterDetail = false
        },
        onRevertSwap = {
            activeSmartSwapItem?.let { viewModel.clearSessionSwap(it.exercise) }
            smartSwapExerciseId = null
            returnToSwapAfterDetail = false
        },
        onInspectExercise = { candidate ->
            val currentSwapTarget = activeSmartSwapItem
            returnToSwapAfterDetail = currentSwapTarget != null
            detailPayload = ExerciseDetailPayload(
                title = candidate.name,
                catalogExercise = candidate,
                fallbackPrimaryMuscle = candidate.primaryMuscle
                    ?: currentSwapTarget?.exercise?.muscleGroup
                    ?: com.martin.fitness.domain.MuscleGroup.CHEST,
                canSwapDirectly = currentSwapTarget != null
            )
        },
        onDismiss = {
            smartSwapExerciseId = null
            returnToSwapAfterDetail = false
        }
    )

    // Reactively hydrate detailPayload if the catalog finishes loading while the sheet is already open
    val resolvedDetailPayload = remember(detailPayload, catalogExercises) {
        val current = detailPayload ?: return@remember null
        if (current.catalogExercise != null || catalogExercises.isEmpty()) {
            current
        } else {
            val resolved = SmartSwapRanker.resolveExercise(
                name = current.title,
                fallbackPrimaryMuscle = current.fallbackPrimaryMuscle,
                catalog = catalogExercises
            )
            current.copy(catalogExercise = resolved)
        }
    }
    ExerciseDetailSheet(
        visible = resolvedDetailPayload != null,
        payload = resolvedDetailPayload ?: lastDetailPayload,
        onSwapToThis = { swapName ->
            activeSmartSwapItem?.let { viewModel.setSessionSwap(it.exercise, swapName) }
            detailPayload = null
            smartSwapExerciseId = null
            returnToSwapAfterDetail = false
        },
        onDismiss = {
            detailPayload = null
            if (!returnToSwapAfterDetail) {
                smartSwapExerciseId = null
            }
            returnToSwapAfterDetail = false
        }
    )

    val liveTonnageKg = state.exercises.sumOf { ex ->
        ex.sets
            .filter { it.isCompleted }
            .sumOf { row -> (row.weightKg ?: 0.0) * (row.reps ?: 0) }
    }
    SessionWrapUpSheet(
        visible = showWrapUpSheet,
        dayTitle = pageTitle,
        activeWeek = state.activeWeek,
        isSessionCompleted = sessionPhase == WorkoutSessionPhase.COMPLETED,
        completedSets = completedDaySets,
        totalSets = totalDaySets,
        proposedDurationSeconds = wrapUpProposedDurationSeconds,
        suggestedDurationMinutesOverride = wrapUpSuggestedMinutesOverride,
        durationSuggestionCaption = wrapUpDurationCaption,
        totalTonnageKg = liveTonnageKg,
        previousWeekTonnageKg = state.previousWeekSessionTonnageKg,
        exercises = state.exercises,
        onSaveAndEnd = { editedMinutes ->
            viewModel.finishWorkout(editedMinutes)
            showWrapUpSheet = false
            focusedExerciseIndex = null
            wrapUpSuggestedMinutesOverride = null
            wrapUpDurationCaption = null
        },
        onUpdateCompletedDuration = { editedMinutes ->
            viewModel.updateSessionDurationMinutes(editedMinutes)
            showWrapUpSheet = false
            wrapUpSuggestedMinutesOverride = null
            wrapUpDurationCaption = null
        },
        onDismiss = {
            showWrapUpSheet = false
            wrapUpSuggestedMinutesOverride = null
            wrapUpDurationCaption = null
        }
    )

    SessionActionMenuSheet(
        visible = showSessionMenuSheet,
        phase = sessionPhase,
        onStartWorkout = {
            showSessionMenuSheet = false
            viewModel.startWorkout()
        },
        onFinishWorkout = {
            showSessionMenuSheet = false
            wrapUpSuggestedMinutesOverride = null
            wrapUpDurationCaption = null
            showWrapUpSheet = true
        },
        onResetTimer = {
            showSessionMenuSheet = false
            viewModel.resetSessionTimer()
        },
        onResumeWorkout = {
            showSessionMenuSheet = false
            viewModel.resumeWorkout()
        },
        onRequestCancelClear = {
            showSessionMenuSheet = false
            showCancelConfirmDialog = true
        },
        onDismiss = { showSessionMenuSheet = false }
    )

    AdaptiveDialog(
        visible = showCancelConfirmDialog,
        onDismissRequest = { showCancelConfirmDialog = false },
        title = if (sessionPhase == WorkoutSessionPhase.COMPLETED) "Reset Workout?" else "Cancel & Clear Workout?",
        message = "This will clear all logged working & warm-up sets for ${dayMeta.fullDayName} (Week ${state.activeWeek}) and reset the session timer back to Idle.",
        confirmText = "Clear Workout",
        destructive = true,
        onConfirm = {
            viewModel.cancelAndClearWorkout()
            showCancelConfirmDialog = false
            focusedExerciseIndex = null
        }
    )
}

@Composable
private fun PostLegFlushCard(
    treadmillDone: Boolean,
    couchStretchDone: Boolean,
    onChange: (Boolean, Boolean) -> Unit
) {
    val semantics = LocalSemanticColors.current
    MartinCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = semantics.zone2Cyan,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Post-Leg Flush Protocol",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = IrisTheme.colors.content
            )
        }
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onChange(!treadmillDone, couchStretchDone) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlushSquircleCheck(
                    checked = treadmillDone,
                    onCheckedChange = { onChange(it, couchStretchDone) }
                )
                Text(
                    text = "3–5 min treadmill walk @ 0% incline, 2\u00A0km/h",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IrisTheme.colors.content,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onChange(treadmillDone, !couchStretchDone) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlushSquircleCheck(
                    checked = couchStretchDone,
                    onCheckedChange = { onChange(treadmillDone, it) }
                )
                Text(
                    text = "45s/side Couch Stretch (hip flexors & quads)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IrisTheme.colors.content,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun FlushSquircleCheck(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val semantics = LocalSemanticColors.current
    val shape = IrisTheme.shapes.small
    val bg = if (checked) semantics.optimalGreen else IrisTheme.colors.field
    val tint = if (checked) Color.White else IrisTheme.colors.contentSecondary
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(shape)
            .background(bg)
            .buttonRim(shape, strength = if (checked) 0.26f else 0.12f)
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = if (checked) "Completed" else "Mark complete",
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun TodayCardioPlyoSummaryCard(
    entry: CardioPlyoLogEntity,
    activeWeek: Int,
    onUpdate: (CardioPlyoLogEntity) -> Unit,
    onOpenCardioTab: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    val wave = TrainingCalculators.weekWaveSpec(activeWeek)
    val template = DefaultProgramSeed.cardioTemplates.firstOrNull {
        it.dayOfWeek == entry.dayOfWeek && it.sessionType == entry.sessionType
    }

    val (accent, container, onContainer, icon) = when (entry.sessionType) {
        CardioSessionType.PLYO_PRIMER -> Quad(
            semantics.plyoViolet,
            semantics.plyoVioletContainer,
            semantics.plyoVioletOnContainer,
            Icons.Rounded.Bolt
        )
        CardioSessionType.SPRINTS -> Quad(
            semantics.sprintRose,
            semantics.sprintRoseContainer,
            semantics.sprintRoseOnContainer,
            Icons.AutoMirrored.Rounded.DirectionsRun
        )
        CardioSessionType.ZONE2 -> Quad(
            semantics.zone2Cyan,
            semantics.zone2CyanContainer,
            semantics.zone2CyanOnContainer,
            Icons.Rounded.Favorite
        )
    }

    val isSkippedThisWeek = when (entry.sessionType) {
        CardioSessionType.SPRINTS -> wave.skipSprints
        CardioSessionType.PLYO_PRIMER -> wave.skipPlyo
        CardioSessionType.ZONE2 -> false
    }

    val isCollapsiblePlyo = entry.sessionType == CardioSessionType.PLYO_PRIMER
    var expanded by remember(entry.id, activeWeek, isSkippedThisWeek) {
        mutableStateOf(!(isCollapsiblePlyo && isSkippedThisWeek))
    }

    MartinCard(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = if (expanded) 16.dp else 13.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isCollapsiblePlyo) Modifier.clickable { expanded = !expanded } else Modifier),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (entry.sessionType == CardioSessionType.PLYO_PRIMER) {
                            "Plyo Primer"
                        } else {
                            template?.title ?: entry.sessionType.displayName
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = IrisTheme.colors.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (expanded) {
                        Text(
                            text = if (entry.sessionType == CardioSessionType.PLYO_PRIMER) {
                                "Standing Box Jump or Depth → Box · max 20 contacts"
                            } else {
                                "Synced live with Cardio & Plyo tab"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = IrisTheme.colors.contentSecondary
                        )
                    }
                }
            }

            if (isCollapsiblePlyo && !expanded && isSkippedThisWeek) {
                SemanticBadge(
                    text = "W$activeWeek · Skip",
                    containerColor = semantics.topSetAmberContainer,
                    contentColor = semantics.topSetAmberOnContainer
                )
            }

            if (isCollapsiblePlyo) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = IrisTheme.colors.contentSecondary,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                FlushSquircleCheck(
                    checked = entry.isCompleted,
                    onCheckedChange = { onUpdate(entry.copy(isCompleted = it)) }
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column {
                if (isSkippedThisWeek) {
                    Spacer(Modifier.height(8.dp))
                    SemanticBadge(
                        text = "W$activeWeek · Skip recommended",
                        containerColor = semantics.topSetAmberContainer,
                        contentColor = semantics.topSetAmberOnContainer
                    )
                } else if (entry.sessionType == CardioSessionType.PLYO_PRIMER && wave.optionalReducedPlyo) {
                    Spacer(Modifier.height(8.dp))
                    SemanticBadge(
                        text = "W6 Peak · Optional 2×3 plyo",
                        containerColor = container,
                        contentColor = onContainer
                    )
                }

                if (entry.sessionType != CardioSessionType.PLYO_PRIMER && !template?.protocol.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = template?.protocol.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = IrisTheme.colors.contentSecondary
                    )
                }

                // Plyo live safety status & clean status pill right on Today
                if (entry.sessionType == CardioSessionType.PLYO_PRIMER) {
                    val contacts = TrainingCalculators.evaluatePlyoContacts(entry.plyoSets, entry.plyoReps)
                    val plyoModeLabel = if ((entry.dropHeightCm ?: 0) > 0) "Depth → Box" else "Box Jump"
                    val cleanStatusLabel = when (entry.landingSymmetry) {
                        LandingSymmetry.CRISP_BUM -> "Crisp · $plyoModeLabel"
                        LandingSymmetry.SLIGHT_DRIFT -> "Sloppy"
                        LandingSymmetry.TA_DAM_STOP -> "Stop / Sore"
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SemanticBadge(
                                text = "${entry.plyoSets ?: 0}×${entry.plyoReps ?: 0} (${contacts.totalContacts} contacts)",
                                containerColor = when (contacts.status) {
                                    PlyoContactStatus.DANGER_RED -> semantics.sprintRoseContainer
                                    PlyoContactStatus.WARNING_AMBER -> semantics.topSetAmberContainer
                                    PlyoContactStatus.SAFE -> container
                                },
                                contentColor = when (contacts.status) {
                                    PlyoContactStatus.DANGER_RED -> semantics.sprintRoseOnContainer
                                    PlyoContactStatus.WARNING_AMBER -> semantics.topSetAmberOnContainer
                                    PlyoContactStatus.SAFE -> onContainer
                                }
                            )
                            SemanticBadge(
                                text = cleanStatusLabel,
                                containerColor = if (entry.landingSymmetry == LandingSymmetry.TA_DAM_STOP) {
                                    semantics.sprintRose
                                } else {
                                    IrisTheme.colors.field
                                },
                                contentColor = if (entry.landingSymmetry == LandingSymmetry.TA_DAM_STOP) {
                                    Color.White
                                } else {
                                    IrisTheme.colors.content
                                }
                            )
                        }
                        FlushSquircleCheck(
                            checked = entry.isCompleted,
                            onCheckedChange = { onUpdate(entry.copy(isCompleted = it)) }
                        )
                    }
                    if (entry.landingSymmetry == LandingSymmetry.TA_DAM_STOP) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(IrisTheme.shapes.pill)
                                .background(semantics.sprintRose)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Stop jumping — move to Seated Leg Curl",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                }

                // Inline quick-log inputs for Zone 2 on Rest Days (Thu / Sun) directly backed by CardioPlyoLogEntity
                if (entry.sessionType == CardioSessionType.ZONE2) {
                    Spacer(Modifier.height(10.dp))
                    var durText by remember(entry.id, entry.durationMinutes) {
                        mutableStateOf(entry.durationMinutes?.toString() ?: "")
                    }
                    var hrText by remember(entry.id, entry.avgHrBpm) {
                        mutableStateOf(entry.avgHrBpm?.toString() ?: "")
                    }
                    var wattsText by remember(entry.id, entry.wattsOrResistance) {
                        mutableStateOf(entry.wattsOrResistance)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LabeledPillField(
                            label = "Min",
                            value = durText,
                            onValueChange = { raw ->
                                val clean = raw.filter { it.isDigit() }
                                durText = clean
                                onUpdate(entry.copy(durationMinutes = clean.toIntOrNull()))
                            },
                            placeholder = "min",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        LabeledPillField(
                            label = "Avg HR",
                            value = hrText,
                            onValueChange = { raw ->
                                val clean = raw.filter { it.isDigit() }
                                hrText = clean
                                onUpdate(entry.copy(avgHrBpm = clean.toIntOrNull()))
                            },
                            placeholder = "bpm",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        LabeledPillField(
                            label = "W / Res",
                            value = wattsText,
                            onValueChange = { raw ->
                                wattsText = raw
                                onUpdate(entry.copy(wattsOrResistance = raw))
                            },
                            placeholder = "W / Lv",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Strict Nasal Breathing (120–135 bpm)",
                            style = MaterialTheme.typography.bodySmall,
                            color = IrisTheme.colors.contentSecondary
                        )
                        AdaptiveSwitch(
                            checked = entry.strictNasal,
                            onCheckedChange = { onUpdate(entry.copy(strictNasal = it)) }
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start
                ) {
                    TextButton(
                        onClick = onOpenCardioTab,
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)
                    ) {
                        Text("Open Full Cardio & Plyo Controls")
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseHistoryBottomSheet(
    visible: Boolean,
    state: ExerciseHistorySheetState?,
    onDismiss: () -> Unit
) {
    val style = LocalAppStyle.current
    val semantics = LocalSemanticColors.current
    AdaptiveBottomSheet(
        visible = visible && state != null,
        onDismissRequest = onDismiss,
        showHandle = true
    ) {
        if (state == null) return@AdaptiveBottomSheet
        val primaryInk = IrisTheme.colors.content
        val secondaryInk = IrisTheme.colors.contentSecondary
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = TrainingCalculators.cleanExerciseDisplayName(state.exercise.name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = primaryInk
                )
                Text(
                    text = "${state.exercise.muscleGroup.displayName} • ${state.sessions.size} logged session(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryInk
                )
            }

            if (state.bestAllTime != null) {
                val best = state.bestAllTime
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(semantics.topSetAmberContainer)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "All-Time Best",
                            tint = semantics.topSetAmber,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = "Best All-Time Set",
                                style = MaterialTheme.typography.labelMedium,
                                color = semantics.topSetAmberOnContainer
                            )
                            Text(
                                text = "${TrainingCalculators.formatWeight(best.weightKg)} kg × ${best.reps} reps",
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = semantics.topSetAmberOnContainer
                            )
                            Text(
                                text = best.sessionLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = semantics.topSetAmberOnContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                    SemanticBadge(
                        text = "1RM ${TrainingCalculators.formatWeight(best.estimated1Rm)} kg",
                        containerColor = semantics.topSetAmber,
                        contentColor = Color(0xFF1C1917)
                    )
                }
            }

            if (state.sparklinePoints.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Estimated Epley 1RM Trend",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryInk
                    )
                    ExerciseHistorySparkline(
                        points = state.sparklinePoints,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                    )
                }
            }

            if (state.sessions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(IrisTheme.colors.field)
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No logged sets yet for this exercise. Enter Weight and Reps in Today to build your 1RM trend.",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryInk
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Past Logged Sessions",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryInk
                    )
                    state.sessions.forEach { session ->
                        MartinCard(contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${session.mesocycleLabel} • Week ${session.weekNumber}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryInk
                                )
                                SemanticBadge(
                                    text = "Peak 1RM ${TrainingCalculators.formatWeight(session.peakSession1Rm)} kg",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                session.sets.forEach { set ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Set ${set.setNumber}: ${TrainingCalculators.formatWeight(set.weightKg)} kg × ${set.reps}${
                                                set.rir?.let { " @ ${TrainingCalculators.formatWeight(it)} RIR" } ?: ""
                                            }",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = primaryInk
                                        )
                                        Text(
                                            text = "1RM ${TrainingCalculators.formatWeight(set.estimated1Rm)} kg",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = secondaryInk
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseHistorySparkline(
    points: List<HistorySparklinePoint>,
    modifier: Modifier = Modifier
) {
    val lineColor = LocalSemanticColors.current.topSetAmber
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    val minVal = ((points.minOfOrNull { it.peak1Rm } ?: 0.0) * 0.94).coerceAtLeast(0.0)
    val maxVal = ((points.maxOfOrNull { it.peak1Rm } ?: 100.0) * 1.05).coerceAtLeast(minVal + 5.0)
    val range = (maxVal - minVal).coerceAtLeast(1.0)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Min ${TrainingCalculators.formatWeight(points.minOf { it.peak1Rm })} kg",
                style = MaterialTheme.typography.labelSmall,
                color = labelColor
            )
            Text(
                text = "Peak ${TrainingCalculators.formatWeight(points.maxOf { it.peak1Rm })} kg",
                style = MaterialTheme.typography.labelSmall,
                color = lineColor,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val gridStrokePx = 1.dp.toPx()
                    val resolvedGridColor = gridColor.copy(alpha = 0.5f)
                    val lineStroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    val dotRadiusPx = 3.8.dp.toPx()
                    val coords = points.mapIndexed { idx, pt ->
                        val x = if (points.size == 1) w / 2f else (idx.toFloat() / (points.size - 1).toFloat()) * w
                        val norm = ((pt.peak1Rm - minVal) / range).toFloat().coerceIn(0f, 1f)
                        Offset(x, h - (norm * h))
                    }
                    val strokePath = Path()
                    val fillPath = Path()
                    val fillBrush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f))
                    )
                    if (coords.size >= 2) {
                        coords.forEachIndexed { idx, pt ->
                            if (idx == 0) {
                                strokePath.moveTo(pt.x, pt.y)
                                fillPath.moveTo(pt.x, h)
                                fillPath.lineTo(pt.x, pt.y)
                            } else {
                                strokePath.lineTo(pt.x, pt.y)
                                fillPath.lineTo(pt.x, pt.y)
                            }
                        }
                        fillPath.lineTo(coords.last().x, h)
                        fillPath.close()
                    }
                    onDrawBehind {
                        drawLine(
                            color = resolvedGridColor,
                            start = Offset(0f, h),
                            end = Offset(w, h),
                            strokeWidth = gridStrokePx
                        )
                        if (coords.size >= 2) {
                            drawPath(path = fillPath, brush = fillBrush)
                            drawPath(path = strokePath, color = lineColor, style = lineStroke)
                        }
                        coords.forEach { pt ->
                            drawCircle(color = lineColor, radius = dotRadiusPx, center = pt)
                        }
                    }
                }
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().label,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor
            )
            if (points.size > 1) {
                Text(
                    text = points.last().label,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseToolsBottomSheet(
    visible: Boolean,
    item: TodayExerciseUiItem?,
    initialWeightKg: Double?,
    focusPlatesFirst: Boolean,
    onUpdateMachineNote: (String) -> Unit,
    onUpdateWeightStep: (Double) -> Unit,
    onUpdateCarriageWeight: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalAppStyle.current
    val semantics = LocalSemanticColors.current
    val haptics = LocalHapticFeedback.current

    AdaptiveBottomSheet(
        visible = visible && item != null,
        onDismissRequest = onDismiss,
        showHandle = true
    ) {
        if (item == null) return@AdaptiveBottomSheet
        val exercise = item.exercise
        val accent = IrisTheme.colors.accent
        val fieldBg = IrisTheme.colors.field
        val elevatedBg = IrisTheme.colors.surfaceElevated
        val primaryInk = IrisTheme.colors.content
        val secondaryInk = IrisTheme.colors.contentSecondary
        val pillShape = IrisTheme.shapes.pill
        val cardShape = IrisTheme.shapes.small

        var targetWeightText by remember(exercise.id, initialWeightKg, visible) {
            mutableStateOf(
                initialWeightKg?.takeIf { it > 0.0 }?.let { TrainingCalculators.formatWeight(it) } ?: ""
            )
        }
        var machineNoteText by remember(exercise.id, exercise.machineNote) {
            mutableStateOf(exercise.machineNote)
        }

        val carriageKg = exercise.carriageWeightKg.coerceAtLeast(0.0)
        val weightStepKg = exercise.weightStepKg.takeIf { it > 0.0 } ?: 2.5
        val targetWeightKg = targetWeightText.toDoubleOrNull() ?: 0.0
        val plateResult = remember(targetWeightKg, carriageKg) {
            PlateCalculator.calculatePerSide(
                targetTotalKg = targetWeightKg,
                carriageWeightKg = carriageKg
            )
        }

        val plateCalculatorSection: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(fieldBg)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FitnessCenter,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Per-Side Plate Calculator",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryInk
                    )
                }

                LabeledPillField(
                    label = "Target Total Load (kg)",
                    value = targetWeightText,
                    onValueChange = { raw -> targetWeightText = raw.filter { it.isDigit() || it == '.' } },
                    placeholder = "e.g. 100",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textAlign = TextAlign.Start
                )

                // Carriage / Bar starting weight presets (persisted per exercise)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Bar / Carriage Weight",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryInk
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PlateCalculator.CARRIAGE_PRESETS_KG.forEach { preset ->
                            val selected = kotlin.math.abs(carriageKg - preset) < 0.01
                            Box(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(pillShape)
                                    .background(if (selected) accent.copy(alpha = 0.22f) else elevatedBg)
                                    .adaptivePress(
                                        shape = pillShape,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onUpdateCarriageWeight(preset)
                                        }
                                    )
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${PlateCalculator.formatPlateKg(preset)} kg",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) accent else primaryInk,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Per-side breakdown
                if (targetWeightKg > 0.0) {
                    if (plateResult.warningMessage != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(semantics.topSetAmberContainer)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = semantics.topSetAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = plateResult.warningMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = semantics.topSetAmberOnContainer
                            )
                        }
                    }

                    if (!plateResult.isBelowCarriage) {
                        Text(
                            text = "Load each side (${PlateCalculator.formatPlateKg(plateResult.perSideTargetKg)} kg/side):",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryInk
                        )
                        if (plateResult.platesPerSide.isEmpty()) {
                            Text(
                                text = "Bar / carriage only (no plates needed)",
                                style = MaterialTheme.typography.bodySmall,
                                color = primaryInk,
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                plateResult.platesPerSide.forEach { stack ->
                                    SemanticBadge(
                                        text = "${stack.countPerSide}× ${PlateCalculator.formatPlateKg(stack.plateKg)} kg",
                                        containerColor = accent.copy(alpha = 0.18f),
                                        contentColor = primaryInk
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val setupAndNotesSection: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(fieldBg)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Setup Cue",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryInk
                )
                Text(
                    text = exercise.setupCue,
                    style = MaterialTheme.typography.bodySmall,
                    color = primaryInk
                )

                // Persistent 1-line Machine / Setup Note
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(elevatedBg)
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = secondaryInk,
                        modifier = Modifier.size(16.dp)
                    )
                    BasicTextField(
                        value = machineNoteText,
                        onValueChange = { updated ->
                            machineNoteText = updated
                            onUpdateMachineNote(updated)
                        },
                        singleLine = true,
                        cursorBrush = SolidColor(accent),
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = primaryInk),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (machineNoteText.isEmpty()) {
                                    Text(
                                        text = "Machine note (e.g., Seat #4, pulley #7)...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = secondaryInk.copy(alpha = 0.7f),
                                        maxLines = 1
                                    )
                                }
                                inner()
                            }
                        }
                    )
                }

                // Weight Step selector (1.25 / 2.5 / 5 kg)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Weight Step",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryInk
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WEIGHT_STEP_OPTIONS.forEach { step ->
                            val selected = kotlin.math.abs(weightStepKg - step) < 0.01
                            Box(
                                modifier = Modifier
                                    .clip(pillShape)
                                    .background(if (selected) accent.copy(alpha = 0.22f) else elevatedBg)
                                    .adaptivePress(
                                        shape = pillShape,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onUpdateWeightStep(step)
                                        }
                                    )
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "${TrainingCalculators.formatWeight(step)} kg",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) accent else primaryInk
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = TrainingCalculators.cleanExerciseDisplayName(item.displayName),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = primaryInk
                )
                Text(
                    text = buildString {
                        append(exercise.muscleGroup.displayName)
                        if (item.activeSwap != null) {
                            append(" · Planned: ${TrainingCalculators.cleanExerciseDisplayName(exercise.name)}")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryInk
                )
            }

            if (item.progressionRecommendation != null) {
                val rec = item.progressionRecommendation
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(semantics.optimalGreenContainer)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ready to Progress (+${TrainingCalculators.formatWeight(rec.bumpKg)} kg next)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = semantics.optimalGreenOnContainer
                        )
                        Text(
                            text = "${rec.reason} · Next target: ${TrainingCalculators.formatWeight(rec.suggestedNextWeightKg)} kg × ${rec.targetLowerReps}+",
                            style = MaterialTheme.typography.labelSmall,
                            color = semantics.optimalGreenOnContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            if (focusPlatesFirst) {
                plateCalculatorSection()
                setupAndNotesSection()
            } else {
                setupAndNotesSection()
                plateCalculatorSection()
            }
        }
    }
}

@Composable
private fun SessionActionMenuSheet(
    visible: Boolean,
    phase: WorkoutSessionPhase,
    onStartWorkout: () -> Unit,
    onFinishWorkout: () -> Unit,
    onResetTimer: () -> Unit,
    onResumeWorkout: () -> Unit,
    onRequestCancelClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalAppStyle.current
    val semantics = LocalSemanticColors.current

    AdaptiveBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        showHandle = true
    ) {
        val fieldBg = IrisTheme.colors.field
        val primaryInk = IrisTheme.colors.content
        val secondaryInk = IrisTheme.colors.contentSecondary
        val cardShape = IrisTheme.shapes.small
        val accent = IrisTheme.colors.accent

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Workout Session",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = primaryInk
            )

            if (phase == WorkoutSessionPhase.IDLE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .colorOsInteractiveSurface(
                            shape = cardShape,
                            backgroundColor = fieldBg,
                            contourStyle = ColorOsContourStyle.RECESSED_PILL,
                            motionMode = ColorOsMotionMode.FLOATING_2D,
                            haptic = IrisHaptic.Confirm,
                            withGlow = true,
                            onClick = onStartWorkout
                        )
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Start Workout",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryInk
                        )
                        Text(
                            text = "Begin live session timer now",
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryInk
                        )
                    }
                }
            } else if (phase == WorkoutSessionPhase.ACTIVE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .colorOsInteractiveSurface(
                            shape = cardShape,
                            backgroundColor = semantics.optimalGreenContainer.copy(alpha = 0.78f),
                            contourStyle = ColorOsContourStyle.COMPLETED_EMERALD,
                            motionMode = ColorOsMotionMode.FLOATING_2D,
                            haptic = IrisHaptic.Confirm,
                            withGlow = true,
                            onClick = onFinishWorkout
                        )
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = semantics.optimalGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Finish Workout",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = semantics.optimalGreenOnContainer
                        )
                        Text(
                            text = "Review session wrap-up and save duration",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantics.optimalGreenOnContainer.copy(alpha = 0.85f)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .colorOsInteractiveSurface(
                            shape = cardShape,
                            backgroundColor = fieldBg,
                            contourStyle = ColorOsContourStyle.RECESSED_PILL,
                            motionMode = ColorOsMotionMode.FLOATING_2D,
                            haptic = IrisHaptic.Tap,
                            withGlow = true,
                            onClick = onResetTimer
                        )
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Reset Timer",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryInk
                        )
                        Text(
                            text = "Restart clock from 00:00 while keeping logged sets",
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryInk
                        )
                    }
                }
            } else if (phase == WorkoutSessionPhase.COMPLETED) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .colorOsInteractiveSurface(
                            shape = cardShape,
                            backgroundColor = fieldBg,
                            contourStyle = ColorOsContourStyle.RECESSED_PILL,
                            motionMode = ColorOsMotionMode.FLOATING_2D,
                            haptic = IrisHaptic.Confirm,
                            withGlow = true,
                            onClick = onResumeWorkout
                        )
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Resume Workout",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryInk
                        )
                        Text(
                            text = "Continue live timer from your saved session duration",
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryInk
                        )
                    }
                }
            }

            if (phase != WorkoutSessionPhase.IDLE) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .colorOsInteractiveSurface(
                            shape = cardShape,
                            backgroundColor = semantics.sprintRoseContainer.copy(alpha = 0.72f),
                            contourStyle = ColorOsContourStyle.RECESSED_PILL,
                            motionMode = ColorOsMotionMode.FLOATING_2D,
                            haptic = IrisHaptic.Tick,
                            withGlow = true,
                            onClick = onRequestCancelClear
                        )
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = semantics.sprintRose,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (phase == WorkoutSessionPhase.COMPLETED) "Reset Workout" else "Discard Workout",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = semantics.sprintRoseOnContainer
                        )
                        Text(
                            text = "Clear today's logged working & warm-up sets and reset timer",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantics.sprintRoseOnContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionWrapUpSheet(
    visible: Boolean,
    dayTitle: String,
    activeWeek: Int,
    isSessionCompleted: Boolean,
    completedSets: Int,
    totalSets: Int,
    proposedDurationSeconds: Int,
    suggestedDurationMinutesOverride: Int? = null,
    durationSuggestionCaption: String? = null,
    totalTonnageKg: Double,
    previousWeekTonnageKg: Double?,
    exercises: List<TodayExerciseUiItem>,
    onSaveAndEnd: (Int) -> Unit,
    onUpdateCompletedDuration: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalAppStyle.current
    val semantics = LocalSemanticColors.current

    val initialMinutes = (suggestedDurationMinutesOverride ?: ((proposedDurationSeconds + 30) / 60)).coerceIn(1, 240)
    var editedMinutes by remember(visible, suggestedDurationMinutesOverride) { mutableStateOf(initialMinutes) }
    var minutesInputText by remember(visible, suggestedDurationMinutesOverride) { mutableStateOf(initialMinutes.toString()) }

    fun applyMinutes(next: Int) {
        val clamped = next.coerceIn(1, 240)
        editedMinutes = clamped
        minutesInputText = clamped.toString()
    }

    AdaptiveBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        showHandle = true
    ) {
        val accent = IrisTheme.colors.accent
        val fieldBg = IrisTheme.colors.field
        val elevatedBg = IrisTheme.colors.surfaceElevated
        val primaryInk = IrisTheme.colors.content
        val secondaryInk = IrisTheme.colors.contentSecondary
        val cardShape = IrisTheme.shapes.small
        val pillShape = IrisTheme.shapes.pill

        val tonnageDelta = remember(totalTonnageKg, previousWeekTonnageKg) {
            SessionStatsCalculator.calculateTonnageDelta(totalTonnageKg, previousWeekTonnageKg)
        }
        val tonnageFormatted = if (totalTonnageKg >= 1000.0) {
            String.format(java.util.Locale.US, "%,.0f kg", totalTonnageKg)
        } else {
            "${TrainingCalculators.formatWeight(totalTonnageKg)} kg"
        }

        val prsToday = remember(exercises) {
            exercises.mapNotNull { ex ->
                val bestPr = ex.sets
                    .filter { it.isPr && it.weightKg != null && it.reps != null }
                    .maxByOrNull { TrainingCalculators.calculateEpley1Rm(it.weightKg!!, it.reps!!) }
                bestPr?.let { ex.displayName to "${TrainingCalculators.formatWeight(it.weightKg!!)} kg × ${it.reps}" }
            }
        }
        val readyToProgress = remember(exercises) {
            exercises.mapNotNull { ex ->
                ex.progressionRecommendation?.let { rec -> ex.displayName to rec }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(semantics.optimalGreenContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = semantics.optimalGreen,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = if (isSessionCompleted) "Session Wrap-Up" else "Finish Workout",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = primaryInk
                    )
                    Text(
                        text = "$dayTitle · Week $activeWeek of 7",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryInk
                    )
                }
            }

            // Pre-Commit Editable Duration Control (-5m, -1m, tappable numeric input, +1m, +5m)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(fieldBg)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Workout Duration",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = secondaryInk
                            )
                            if (!durationSuggestionCaption.isNullOrBlank()) {
                                Text(
                                    text = durationSuggestionCaption,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Text(
                        text = SessionStatsCalculator.formatDurationShort(editedMinutes * 60),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = primaryInk,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    @Composable
                    fun DurationStepPill(label: String, delta: Int) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .colorOsInteractiveSurface(
                                    shape = pillShape,
                                    backgroundColor = elevatedBg,
                                    contourStyle = ColorOsContourStyle.RECESSED_PILL,
                                    motionMode = ColorOsMotionMode.FLOATING_2D,
                                    haptic = IrisHaptic.Tick,
                                    withGlow = true,
                                    onClick = { applyMinutes(editedMinutes + delta) }
                                )
                                .padding(horizontal = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = primaryInk,
                                softWrap = false,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    DurationStepPill("-5m", -5)
                    DurationStepPill("-1m", -1)

                    CompactNumberPillField(
                        value = minutesInputText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(3)
                            minutesInputText = digits
                            digits.toIntOrNull()?.let { parsed ->
                                if (parsed >= 1) editedMinutes = parsed.coerceIn(1, 240)
                            }
                        },
                        placeholder = "min",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        onFocusChange = { focused ->
                            if (!focused) {
                                val parsed = minutesInputText.toIntOrNull() ?: editedMinutes
                                applyMinutes(parsed)
                            }
                        },
                        shape = pillShape,
                        fieldHeight = 42.dp,
                        horizontalPadding = 4.dp,
                        modifier = Modifier.widthIn(min = 54.dp, max = 64.dp)
                    )

                    DurationStepPill("+1m", 1)
                    DurationStepPill("+5m", 5)
                }
            }

            // Working Tonnage & Sets Completed row (equalized width + matched height + 1-line captions)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(cardShape)
                        .background(fieldBg)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Working Tonnage",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryInk,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tonnageFormatted,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = primaryInk,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (tonnageDelta != null) {
                        val positive = tonnageDelta.deltaKg >= 0.0
                        SemanticBadge(
                            text = tonnageDelta.formatSummary(),
                            containerColor = if (positive) semantics.optimalGreenContainer else semantics.sprintRoseContainer,
                            contentColor = if (positive) semantics.optimalGreenOnContainer else semantics.sprintRoseOnContainer
                        )
                    } else {
                        Text(
                            text = "Working sets only",
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryInk,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(cardShape)
                        .background(fieldBg)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Sets Completed",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryInk,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$completedSets/$totalSets",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = primaryInk,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "Warm-ups excluded",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryInk,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // PRs Hit Today
            if (prsToday.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(semantics.topSetAmberContainer)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "PRs Hit Today (${prsToday.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = semantics.topSetAmberOnContainer
                    )
                    prsToday.forEach { (name, summary) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.topSetAmberOnContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = semantics.topSetAmberOnContainer
                            )
                        }
                    }
                }
            }

            // Ready to Progress Next Week
            if (readyToProgress.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(semantics.optimalGreenContainer)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Ready to Progress Next Week (${readyToProgress.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = semantics.optimalGreenOnContainer
                    )
                    readyToProgress.forEach { (name, rec) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.optimalGreenOnContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "+${TrainingCalculators.formatWeight(rec.bumpKg)} kg → ${TrainingCalculators.formatWeight(rec.suggestedNextWeightKg)} kg",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = semantics.optimalGreenOnContainer
                            )
                        }
                    }
                }
            }

            // Primary & Secondary Pre-Commit / Completed CTAs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .colorOsInteractiveSurface(
                            shape = pillShape,
                            backgroundColor = fieldBg,
                            contourStyle = ColorOsContourStyle.RECESSED_PILL,
                            motionMode = ColorOsMotionMode.FLOATING_2D,
                            haptic = IrisHaptic.Tap,
                            withGlow = true,
                            onClick = onDismiss
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isSessionCompleted) "Close" else "Keep Training",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryInk,
                        softWrap = false,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1.35f)
                        .height(48.dp)
                        .colorOsInteractiveSurface(
                            shape = pillShape,
                            backgroundColor = accent,
                            contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                            motionMode = ColorOsMotionMode.FLOATING_2D,
                            haptic = IrisHaptic.Confirm,
                            withGlow = true,
                            onClick = {
                                val finalMins = (minutesInputText.toIntOrNull() ?: editedMinutes).coerceIn(1, 240)
                                if (isSessionCompleted) {
                                    onUpdateCompletedDuration(finalMins)
                                } else {
                                    onSaveAndEnd(finalMins)
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isSessionCompleted) "Save Duration" else "Save & End Workout",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
