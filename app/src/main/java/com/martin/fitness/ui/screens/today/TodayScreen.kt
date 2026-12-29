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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.EmojiEvents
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.martin.fitness.domain.DefaultProgramSeed
import com.martin.fitness.domain.LandingSymmetry
import com.martin.fitness.domain.PlateCalculator
import com.martin.fitness.domain.PlyoContactStatus
import com.martin.fitness.domain.SessionStatsCalculator
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.domain.WorkoutSessionLifecycle
import com.martin.fitness.domain.WorkoutSessionPhase
import com.martin.fitness.ui.PendingFinishReviewRequest
import kotlinx.coroutines.delay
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

@Composable
fun TodayScreen(
    selectedDayOfWeek: Int,
    isManualDayOverride: Boolean,
    keepScreenAwake: Boolean,
    pendingFinishReview: PendingFinishReviewRequest? = null,
    onConsumePendingFinishReview: () -> Unit = {},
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
    val historySheetState by viewModel.historySheetState.collectAsStateWithLifecycle()
    val wrapUpAutoOpenEvent by viewModel.wrapUpAutoOpenEvent.collectAsStateWithLifecycle()
    val style = LocalAppStyle.current
    val dayMeta = DefaultProgramSeed.dayMeta(state.selectedDayOfWeek)
    val waveSpec = TrainingCalculators.weekWaveSpec(state.activeWeek)
    val listState = rememberLazyListState()
    val view = LocalView.current

    var showWrapUpSheet by remember { mutableStateOf(false) }
    var wrapUpSuggestedMinutesOverride by remember { mutableStateOf<Int?>(null) }
    var wrapUpDurationCaption by remember { mutableStateOf<String?>(null) }
    var showSessionMenuSheet by remember { mutableStateOf(false) }
    var showCancelConfirmDialog by remember { mutableStateOf(false) }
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
    var liveNowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(sessionPhase, activeSession?.startedAtEpochMs) {
        if (sessionPhase == WorkoutSessionPhase.ACTIVE) {
            while (true) {
                liveNowMs = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    val pageTitle = "${dayMeta.fullDayName} · ${dayMeta.splitTitle}"
    val totalDaySets = state.exercises.sumOf { it.effectiveSetCount }
    val completedDaySets = state.exercises.sumOf { ex -> ex.sets.count { it.isCompleted } }
    val isWorkoutComplete = totalDaySets > 0 && completedDaySets >= totalDaySets

    val liveElapsedSeconds: Int = when (sessionPhase) {
        WorkoutSessionPhase.COMPLETED -> (activeSession?.durationSeconds ?: 60).coerceAtLeast(60)
        WorkoutSessionPhase.ACTIVE -> {
            val started = activeSession?.startedAtEpochMs ?: liveNowMs
            ((liveNowMs - started) / 1_000L).toInt().coerceAtLeast(0)
        }
        WorkoutSessionPhase.IDLE -> 0
    }

    val pageSubtitle = buildString {
        append("Week ${state.activeWeek} of 7 · ${waveSpec.rirTarget}")
        if (totalDaySets > 0) {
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

    val plyoCards = state.cardioEntries.filter { it.sessionType == CardioSessionType.PLYO_PRIMER }
    val nonPlyoCardio = state.cardioEntries.filter { it.sessionType != CardioSessionType.PLYO_PRIMER }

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
            modifier = Modifier.fillMaxSize(),
            contentPadding = scaffoldPadding,
            verticalArrangement = Arrangement.spacedBy(style.sectionSpacing)
        ) {
            if (largeTitle != null) {
                item(key = "iris_large_title") {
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

            // Subtle override chip shown ONLY when viewing a non-today day picked from Plan
            if (isManualDayOverride) {
                item(key = "manual_day_override_chip") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        val chipShape = if (style.isColorOsFluid) IrisTheme.shapes.pill else RoundedCornerShape(14.dp)
                        val accent = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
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

            // Explicit Workout Session Control Bar (hidden on 0-exercise rest days)
            if (totalDaySets > 0) {
                item(key = "workout_session_bar_${state.selectedDayOfWeek}_${state.activeWeek}") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        WorkoutSessionControlBar(
                            phase = sessionPhase,
                            elapsedSeconds = liveElapsedSeconds,
                            completedSets = completedDaySets,
                            totalSets = totalDaySets,
                            onStartWorkout = viewModel::startWorkout,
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

            // Permanent inline WeekWaveBanner only for MATERIAL_YOU & STEALTH_GYM (ColorOS uses modal WeekPickerBottomSheet)
            if (!style.isColorOsFluid) {
                item(key = "week_banner") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        WeekWaveBanner(
                            activeWeek = state.activeWeek,
                            onSelectWeek = viewModel::selectWeek
                        )
                    }
                }
            }

            // Day Header Summary for MATERIAL_YOU & STEALTH_GYM
            if (!style.isColorOsFluid) {
                item(key = "day_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${dayMeta.fullDayName} — ${dayMeta.splitTitle}",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = dayMeta.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (totalDaySets > 0) {
                            SemanticBadge(
                                text = "$completedDaySets / $totalDaySets sets",
                                containerColor = if (completedDaySets == totalDaySets) {
                                    LocalSemanticColors.current.optimalGreenContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                contentColor = if (completedDaySets == totalDaySets) {
                                    LocalSemanticColors.current.optimalGreenOnContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                        }
                    }
                }
            }

            // Workout Complete Banner when all lifting sets for the day are finished
            if (isWorkoutComplete) {
                item(key = "workout_complete_${state.selectedDayOfWeek}_${state.activeWeek}") {
                    val totalVolumeKg = state.exercises.sumOf { ex ->
                        ex.sets
                            .filter { it.isCompleted }
                            .sumOf { row -> (row.weightKg ?: 0.0) * (row.reps ?: 0) }
                    }
                    val prCountToday = state.exercises.sumOf { ex -> ex.sets.count { it.isPr } }
                    val nextDay = if (state.selectedDayOfWeek < 7) state.selectedDayOfWeek + 1 else 1
                    val nextDayMeta = DefaultProgramSeed.dayMeta(nextDay)
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        WorkoutCompleteBannerCard(
                            dayTitle = pageTitle,
                            completedSets = completedDaySets,
                            totalSets = totalDaySets,
                            totalVolumeKg = totalVolumeKg,
                            prCount = prCountToday,
                            activeWeek = state.activeWeek,
                            nextDayLabel = "${nextDayMeta.shortLabel} · ${nextDayMeta.splitTitle}",
                            showAdvanceWeek = state.selectedDayOfWeek >= 6 && state.activeWeek < 7,
                            onOpenWrapUp = { showWrapUpSheet = true },
                            onNextDay = { onSelectDay(nextDay) },
                            onAdvanceWeek = {
                                viewModel.selectWeek(state.activeWeek + 1)
                                onSelectDay(1)
                            }
                        )
                    }
                }
            }

            // Wednesday Block A Plyo Primer FIRST while fresh
            items(plyoCards, key = { "plyo_${it.id}" }) { plyo ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    TodayCardioPlyoSummaryCard(
                        entry = plyo,
                        activeWeek = state.activeWeek,
                        onUpdate = viewModel::updateCardioLog,
                        onOpenCardioTab = onOpenCardioTab
                    )
                }
            }

            // Lifting Exercises
            items(state.exercises, key = { "ex_${it.exercise.id}_${state.activeWeek}" }) { item ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    TodayExerciseCard(
                        item = item,
                        isDeloadWeek = waveSpec.isDeload,
                        onUpdateSet = { setNumber, weight, reps, rir, completed, triggerTimer ->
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
                        onUpdateWarmupSet = { setNumber, weight, reps, completed ->
                            viewModel.updateWarmupSet(
                                exercise = item.exercise,
                                setNumber = setNumber,
                                weightKg = weight,
                                reps = reps,
                                isCompleted = completed
                            )
                        },
                        onAddWarmupSet = { seedInitialPair ->
                            viewModel.addWarmupSet(item, seedInitialPair = seedInitialPair)
                        },
                        onDeleteWarmupSet = { setNumber ->
                            viewModel.deleteWarmupSet(item.exercise, setNumber)
                        },
                        onApplyBackOff = { viewModel.applyBackOffToRemainingSets(item) },
                        onFillLastWeek = { viewModel.fillExerciseFromLastWeek(item) },
                        onFillDeload = { viewModel.fillExerciseForDeload(item) },
                        onUpdateWeightStep = { step -> viewModel.updateWeightStep(item.exercise, step) },
                        onOpenToolsSheet = { initialWeight, focusPlates ->
                            toolsSheetExerciseId = item.exercise.id
                            toolsSheetInitialWeight = initialWeight
                            toolsSheetFocusPlates = focusPlates
                        },
                        onOpenHistory = { viewModel.openExerciseHistory(item.exercise) }
                    )
                }
            }

            // Post-Leg Flush on Wed & Sat
            if (dayMeta.hasPostLegFlush) {
                item(key = "post_leg_flush_${state.selectedDayOfWeek}_${state.activeWeek}") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        PostLegFlushCard(
                            treadmillDone = state.postLegFlush?.treadmillDone ?: false,
                            couchStretchDone = state.postLegFlush?.couchStretchDone ?: false,
                            onChange = viewModel::updatePostLegFlush
                        )
                    }
                }
            }

            // Single-Source Cardio Cards (Mon Sprints, Thu/Sun Zone 2)
            items(nonPlyoCardio, key = { "cardio_${it.id}" }) { entry ->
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
        onSetSessionSwap = { altName ->
            (activeToolsItem ?: lastToolsItem)?.let { viewModel.setSessionSwap(it.exercise, altName) }
        },
        onClearSessionSwap = {
            (activeToolsItem ?: lastToolsItem)?.let { viewModel.clearSessionSwap(it.exercise) }
        },
        onDismiss = { toolsSheetExerciseId = null }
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
        proposedDurationSeconds = liveElapsedSeconds.coerceAtLeast(60),
        suggestedDurationMinutesOverride = wrapUpSuggestedMinutesOverride,
        durationSuggestionCaption = wrapUpDurationCaption,
        totalTonnageKg = liveTonnageKg,
        previousWeekTonnageKg = state.previousWeekSessionTonnageKg,
        exercises = state.exercises,
        onSaveAndEnd = { editedMinutes ->
            viewModel.finishWorkout(editedMinutes)
            showWrapUpSheet = false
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
        }
    )
}

private enum class SetInputField { WEIGHT, REPS, RIR }

private val WEIGHT_STEP_OPTIONS = listOf(1.25, 2.5, 5.0)

@Composable
private fun WorkoutCompleteBannerCard(
    dayTitle: String,
    completedSets: Int,
    totalSets: Int,
    totalVolumeKg: Double,
    prCount: Int,
    activeWeek: Int,
    nextDayLabel: String,
    showAdvanceWeek: Boolean,
    onOpenWrapUp: () -> Unit,
    onNextDay: () -> Unit,
    onAdvanceWeek: () -> Unit
) {
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current
    val emerald = Color(0xFF22C55E)
    val volumeFormatted = if (totalVolumeKg >= 1000.0) {
        String.format(java.util.Locale.US, "%,.0f kg", totalVolumeKg)
    } else {
        "${TrainingCalculators.formatWeight(totalVolumeKg)} kg"
    }

    MartinCard(
        containerColor = emerald.copy(alpha = if (isDark) 0.24f else 0.14f),
        irisAccentBorderColor = emerald.copy(alpha = if (isDark) 0.55f else 0.38f),
        borderColor = emerald
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(emerald.copy(alpha = 0.24f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = "Workout complete",
                        tint = emerald,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Workout Complete",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = buildString {
                            append("$dayTitle · $completedSets/$totalSets sets")
                            if (totalVolumeKg > 0.0) append(" · $volumeFormatted")
                            if (prCount > 0) append(" · $prCount PR${if (prCount == 1) "" else "s"}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val pillShape = if (style.isColorOsFluid) IrisTheme.shapes.pill else RoundedCornerShape(12.dp)
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(pillShape)
                    .background(emerald.copy(alpha = if (isDark) 0.22f else 0.16f))
                    .adaptivePress(shape = pillShape, withGlow = true, onClick = onOpenWrapUp)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Wrap-Up",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(pillShape)
                    .background(emerald.copy(alpha = if (isDark) 0.28f else 0.22f))
                    .adaptivePress(shape = pillShape, withGlow = true, onClick = onNextDay),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Next: $nextDayLabel →",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
            if (showAdvanceWeek) {
                val accent = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(pillShape)
                        .background(accent.copy(alpha = 0.24f))
                        .adaptivePress(shape = pillShape, withGlow = true, onClick = onAdvanceWeek),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Start Week ${activeWeek + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayExerciseCard(
    item: TodayExerciseUiItem,
    isDeloadWeek: Boolean,
    onUpdateSet: (Int, Double?, Int?, Double?, Boolean, Boolean) -> Unit,
    onUpdateWarmupSet: (Int, Double?, Int?, Boolean) -> Unit,
    onAddWarmupSet: (Boolean) -> Unit,
    onDeleteWarmupSet: (Int) -> Unit,
    onApplyBackOff: () -> Unit,
    onFillLastWeek: () -> Unit,
    onFillDeload: () -> Unit,
    onUpdateWeightStep: (Double) -> Unit,
    onOpenToolsSheet: (Double?, Boolean) -> Unit,
    onOpenHistory: () -> Unit
) {
    val exercise = item.exercise
    val semantics = LocalSemanticColors.current
    val style = LocalAppStyle.current
    val haptics = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var focusedSetNumber by remember(exercise.id) { mutableStateOf<Int?>(null) }
    var focusedField by remember(exercise.id) { mutableStateOf(SetInputField.WEIGHT) }
    var manuallyExpanded by remember(exercise.id) { mutableStateOf(false) }
    var prevAllCompleted by remember(exercise.id) { mutableStateOf(item.isAllCompleted) }
    var warmupsExpanded by remember(exercise.id) { mutableStateOf(item.warmupSets.isNotEmpty()) }

    LaunchedEffect(item.warmupSets.isNotEmpty()) {
        if (item.warmupSets.isNotEmpty()) {
            warmupsExpanded = true
        }
    }

    val currentWeightForPlates = remember(item.sets, focusedSetNumber) {
        val focusedRow = item.sets.firstOrNull { it.setNumber == focusedSetNumber }
        focusedRow?.weightKg ?: focusedRow?.ghostWeightKg
            ?: item.sets.firstOrNull()?.weightKg
            ?: item.sets.firstOrNull()?.ghostWeightKg
    }

    // Auto-collapse when transitioning from incomplete -> all sets complete
    LaunchedEffect(item.isAllCompleted) {
        if (item.isAllCompleted && !prevAllCompleted) {
            manuallyExpanded = false
            focusedSetNumber = null
        }
        prevAllCompleted = item.isAllCompleted
    }

    val isCollapsed = item.isAllCompleted && !manuallyExpanded
    val isDark = LocalIsDarkTheme.current
    val weightStepKg = exercise.weightStepKg.takeIf { it > 0.0 } ?: 2.5

    val restLabel = if (exercise.topSetRestSeconds != null) {
        "${exercise.restSeconds}–${exercise.topSetRestSeconds}s"
    } else {
        "${exercise.restSeconds}s rest"
    }

    val emeraldHighlight = Color(0xFF22C55E)
    val completedCardTint = if (item.isAllCompleted) {
        emeraldHighlight.copy(alpha = if (isDark) 0.24f else 0.15f)
    } else {
        Color.Unspecified
    }
    val completedIrisBorder = if (item.isAllCompleted) {
        emeraldHighlight.copy(alpha = if (isDark) 0.45f else 0.32f)
    } else {
        Color.Unspecified
    }

    MartinCard(
        modifier = Modifier.animateContentSize(),
        containerColor = completedCardTint,
        irisAccentBorderColor = completedIrisBorder,
        borderColor = when {
            item.isAllCompleted -> emeraldHighlight.copy(alpha = 0.65f)
            exercise.isTopSetAnchor -> semantics.topSetAmber.copy(alpha = 0.65f)
            exercise.supersetGroup != null -> semantics.supersetIndigo.copy(alpha = 0.6f)
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        onClick = if (isCollapsed) {
            { manuallyExpanded = true }
        } else {
            null
        }
    ) {
        if (isCollapsed) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface,
                            softWrap = false,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (item.activeSwap != null) {
                            SemanticBadge(
                                text = "Swapped",
                                containerColor = semantics.supersetIndigoContainer,
                                contentColor = semantics.supersetIndigoOnContainer
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            append("${item.completedSetCount}/${item.effectiveSetCount}")
                            if (item.bestTodaySummary != null) {
                                append(" · Best: ${item.bestTodaySummary}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (item.progressionRecommendation != null) {
                        SemanticBadge(
                            text = "+${TrainingCalculators.formatWeight(item.progressionRecommendation.bumpKg)} kg next",
                            containerColor = semantics.optimalGreenContainer,
                            contentColor = semantics.optimalGreenOnContainer
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = "Expand exercise",
                        tint = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            return@MartinCard
        }

        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenHistory)
                    .padding(end = 6.dp, top = 1.dp, bottom = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!style.isColorOsFluid && exercise.isTopSetAnchor) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Top-Set Anchor",
                            tint = semantics.topSetAmber,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = item.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            lineHeight = 22.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
                    )
                }
                if (item.activeSwap != null) {
                    Spacer(Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SemanticBadge(
                            text = "Swapped",
                            containerColor = semantics.supersetIndigoContainer,
                            contentColor = semantics.supersetIndigoOnContainer
                        )
                        Text(
                            text = "Planned: ${exercise.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                val repSchemeText = if (
                    exercise.repRangeLabel.contains('×') ||
                    exercise.repRangeLabel.contains('x', ignoreCase = true)
                ) {
                    exercise.repRangeLabel
                } else {
                    "${item.effectiveSetCount}×${exercise.repRangeLabel}"
                }
                if (style.isColorOsFluid && exercise.isTopSetAnchor) {
                    SemanticBadge(
                        text = "★ TOP",
                        containerColor = semantics.topSetAmberContainer,
                        contentColor = semantics.topSetAmberOnContainer
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Text(
                    text = if (style.isColorOsFluid) {
                        buildString {
                            append("${exercise.muscleGroup.displayName} · $repSchemeText · $restLabel")
                            if (exercise.tempoOrNote?.contains("pause", ignoreCase = true) == true) {
                                append(" · 2s pause")
                            }
                        }
                    } else {
                        "${exercise.muscleGroup.displayName} • $repSchemeText • Rest ${
                            if (exercise.topSetRestSeconds != null) "${exercise.restSeconds}–${exercise.topSetRestSeconds}s"
                            else "${exercise.restSeconds}s"
                        }"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (exercise.machineNote.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.clickable { onOpenToolsSheet(currentWeightForPlates, false) }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Machine setup note",
                            tint = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = exercise.machineNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isDeloadWeek && item.hasFillableDeloadSets) {
                    TextButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onFillDeload()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "Fill Deload -15%",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (style.isColorOsFluid) "-15%" else "Fill Deload",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else if (item.hasFillableLastWeekSets) {
                    TextButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onFillLastWeek()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "Fill Last Week",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (style.isColorOsFluid) "Last Wk" else "Fill Last Week",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (style.isColorOsFluid) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .colorOsInteractiveSurface(
                                shape = CircleShape,
                                backgroundColor = IrisTheme.colors.surfaceVariant,
                                contourStyle = ColorOsContourStyle.RECESSED_PILL,
                                motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                haptic = IrisHaptic.Tap,
                                withGlow = true,
                                glowRadius = 64.dp,
                                onClick = { onOpenToolsSheet(currentWeightForPlates, false) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Exercise Tools & Info",
                            tint = IrisTheme.colors.contentSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = { onOpenToolsSheet(currentWeightForPlates, false) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Exercise Tools & Info",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Semantic badges row — strictly minimal in COLOR_OS_FLUID (zero clutter or clipping)
        val hasOptionalBadges = item.showLengthenedPartialsBadge ||
            !exercise.supersetLabel.isNullOrBlank() ||
            isDeloadWeek ||
            (!style.isColorOsFluid && (exercise.isTopSetAnchor || !exercise.tempoOrNote.isNullOrBlank()))

        if (hasOptionalBadges) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!style.isColorOsFluid && exercise.isTopSetAnchor) {
                    SemanticBadge(
                        text = "★ Top-Set Anchor (-15% Back-Off)",
                        containerColor = semantics.topSetAmberContainer,
                        contentColor = semantics.topSetAmberOnContainer
                    )
                }
                if (!exercise.supersetLabel.isNullOrBlank()) {
                    SemanticBadge(
                        text = exercise.supersetLabel,
                        containerColor = semantics.supersetIndigoContainer,
                        contentColor = semantics.supersetIndigoOnContainer
                    )
                }
                if (item.showLengthenedPartialsBadge) {
                    SemanticBadge(
                        text = "Lengthened Partials (+4–5)",
                        containerColor = semantics.plyoVioletContainer,
                        contentColor = semantics.plyoVioletOnContainer
                    )
                }
                if (!style.isColorOsFluid && !exercise.tempoOrNote.isNullOrBlank()) {
                    SemanticBadge(
                        text = exercise.tempoOrNote,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isDeloadWeek) {
                    SemanticBadge(
                        text = "Deload · ${item.effectiveSetCount}/${exercise.setsCount} sets · ~85%",
                        containerColor = semantics.zone2CyanContainer,
                        contentColor = semantics.zone2CyanOnContainer
                    )
                }
            }
        }

        // Auto-calculated -15% Back-Off Banner when Set 1 weight is entered
        if (exercise.isTopSetAnchor && item.suggestedBackOffKg != null) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(semantics.topSetAmberContainer)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Back-Off Target: ${TrainingCalculators.formatWeight(item.suggestedBackOffKg)}\u00A0kg",
                        style = MaterialTheme.typography.labelLarge,
                        color = semantics.topSetAmberOnContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Nearest 2.5 kg · Sets 2–${item.effectiveSetCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = semantics.topSetAmberOnContainer.copy(alpha = 0.85f),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(semantics.topSetAmber.copy(alpha = if (isDark) 0.22f else 0.16f))
                        .then(
                            if (style.isColorOsFluid) {
                                Modifier.buttonRim(CircleShape, strength = 0.22f)
                            } else {
                                Modifier
                            }
                        )
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onApplyBackOff()
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Fill Sets",
                        style = MaterialTheme.typography.labelMedium,
                        color = semantics.topSetAmberOnContainer,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        if (style.isColorOsFluid) {
            IrisDivider()
        } else {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        }
        Spacer(Modifier.height(8.dp))

        // Collapsible Warm-Up Sets Toolbar & Rows (zero volume / PR / 1RM impact)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val pillShape = if (style.isColorOsFluid) IrisTheme.shapes.pill else RoundedCornerShape(12.dp)
            val warmupBg = if (style.isColorOsFluid) IrisTheme.colors.field else MaterialTheme.colorScheme.surfaceContainerHigh
            val warmupFg = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
            Row(
                modifier = Modifier
                    .colorOsInteractiveSurface(
                        shape = pillShape,
                        backgroundColor = warmupBg,
                        contourStyle = ColorOsContourStyle.RECESSED_PILL,
                        motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                        haptic = IrisHaptic.Tap,
                        withGlow = true,
                        onClick = {
                            if (item.warmupSets.isEmpty()) {
                                warmupsExpanded = true
                                onAddWarmupSet(true)
                            } else {
                                warmupsExpanded = !warmupsExpanded
                            }
                        }
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = warmupFg,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = if (item.warmupSets.isEmpty()) {
                        "Warm-up"
                    } else if (warmupsExpanded) {
                        "Warm-up (${item.warmupSets.size})"
                    } else {
                        "Show Warm-ups (${item.warmupSets.size})"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = warmupFg,
                    softWrap = false,
                    maxLines = 1
                )
            }
            if (warmupsExpanded && item.warmupSets.isNotEmpty()) {
                val accent = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
                Box(
                    modifier = Modifier
                        .colorOsInteractiveSurface(
                            shape = pillShape,
                            backgroundColor = accent.copy(alpha = 0.14f),
                            contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                            motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                            haptic = IrisHaptic.Tap,
                            withGlow = true,
                            onClick = { onAddWarmupSet(false) }
                        )
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "+ Add W",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }

        AnimatedVisibility(visible = warmupsExpanded && item.warmupSets.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item.warmupSets.forEach { wRow ->
                    WarmupInputRow(
                        row = wRow,
                        onUpdate = { weight, reps, completed ->
                            onUpdateWarmupSet(wRow.setNumber, weight, reps, completed)
                        },
                        onDelete = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDeleteWarmupSet(wRow.setNumber)
                        }
                    )
                }
            }
        }

        // Subtle fixed KG / REPS / RIR column mini-header above Set 1
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val headerColor = if (style.isColorOsFluid) IrisTheme.colors.contentTertiary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            Text(
                text = "KG",
                style = MaterialTheme.typography.labelSmall,
                color = headerColor,
                textAlign = TextAlign.Center,
                softWrap = false,
                maxLines = 1,
                modifier = Modifier.weight(1.15f)
            )
            Text(
                text = "REPS",
                style = MaterialTheme.typography.labelSmall,
                color = headerColor,
                textAlign = TextAlign.Center,
                softWrap = false,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "RIR",
                style = MaterialTheme.typography.labelSmall,
                color = headerColor,
                textAlign = TextAlign.Center,
                softWrap = false,
                maxLines = 1,
                modifier = Modifier.weight(0.85f)
            )
            Spacer(Modifier.width(44.dp))
        }

        // Set Rows
        Column(verticalArrangement = Arrangement.spacedBy(if (style.isColorOsFluid) 8.dp else 8.dp)) {
            item.sets.forEach { setRow ->
                SetInputRow(
                    row = setRow,
                    weightStepKg = weightStepKg,
                    progressionBumpKg = if (setRow.setNumber == 1) item.progressionBumpFromPrevWeekKg else null,
                    isRowFocused = focusedSetNumber == setRow.setNumber,
                    focusedField = if (focusedSetNumber == setRow.setNumber) focusedField else SetInputField.WEIGHT,
                    onFocusField = { field, focused ->
                        if (focused) {
                            focusedSetNumber = setRow.setNumber
                            focusedField = field
                        }
                    },
                    onToggleStepperBar = {
                        if (focusedSetNumber == setRow.setNumber) {
                            focusedSetNumber = null
                        } else {
                            focusedSetNumber = setRow.setNumber
                            focusedField = SetInputField.WEIGHT
                        }
                    },
                    onCycleWeightStep = {
                        val idx = WEIGHT_STEP_OPTIONS.indexOfFirst { kotlin.math.abs(it - weightStepKg) < 0.01 }
                        val next = WEIGHT_STEP_OPTIONS[(idx + 1) % WEIGHT_STEP_OPTIONS.size]
                        onUpdateWeightStep(next)
                    },
                    onOpenPlateCalculator = { weight ->
                        onOpenToolsSheet(weight, true)
                    },
                    onUpdate = { weight, reps, rir, completed, triggerTimer ->
                        onUpdateSet(setRow.setNumber, weight, reps, rir, completed, triggerTimer)
                        if (completed && !setRow.isCompleted) {
                            // Auto-advance focus to next uncompleted set & dismiss keyboard
                            keyboardController?.hide()
                            focusManager.clearFocus(force = true)
                            val nextUncompleted = item.sets.firstOrNull { !it.isCompleted && it.setNumber > setRow.setNumber }
                                ?: item.sets.firstOrNull { !it.isCompleted && it.setNumber != setRow.setNumber }
                            focusedSetNumber = nextUncompleted?.setNumber
                            focusedField = SetInputField.WEIGHT
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SetInputRow(
    row: TodaySetUiRow,
    weightStepKg: Double,
    progressionBumpKg: Double?,
    isRowFocused: Boolean,
    focusedField: SetInputField,
    onFocusField: (SetInputField, Boolean) -> Unit,
    onToggleStepperBar: () -> Unit,
    onCycleWeightStep: () -> Unit,
    onOpenPlateCalculator: (Double?) -> Unit,
    onUpdate: (Double?, Int?, Double?, Boolean, Boolean) -> Unit
) {
    val semantics = LocalSemanticColors.current
    val style = LocalAppStyle.current
    val haptics = LocalHapticFeedback.current
    val inputShape = RoundedCornerShape(style.inputCornerRadius)
    var weightText by remember(row.setNumber) {
        mutableStateOf(row.weightKg?.let { TrainingCalculators.formatWeight(it) } ?: "")
    }
    var repsText by remember(row.setNumber) {
        mutableStateOf(row.reps?.toString() ?: "")
    }
    var rirText by remember(row.setNumber) {
        mutableStateOf(row.rir?.let { TrainingCalculators.formatWeight(it) } ?: "")
    }

    LaunchedEffect(row.weightKg) {
        val parsed = weightText.toDoubleOrNull()
        if (row.weightKg != parsed) {
            weightText = row.weightKg?.let { TrainingCalculators.formatWeight(it) } ?: ""
        }
    }
    LaunchedEffect(row.reps) {
        if (row.reps != repsText.toIntOrNull()) {
            repsText = row.reps?.toString() ?: ""
        }
    }
    LaunchedEffect(row.rir) {
        if (row.rir != rirText.toDoubleOrNull()) {
            rirText = row.rir?.let { TrainingCalculators.formatWeight(it) } ?: ""
        }
    }

    val weightPlaceholder = when {
        row.suggestedBackOffKg != null -> TrainingCalculators.formatWeight(row.suggestedBackOffKg)
        row.suggestedDeloadKg != null -> "~${TrainingCalculators.formatWeight(row.suggestedDeloadKg)}"
        row.ghostWeightKg != null -> TrainingCalculators.formatWeight(row.ghostWeightKg)
        else -> "kg"
    }
    val repsPlaceholder = row.ghostReps?.toString() ?: "Reps"
    val stepLabel = TrainingCalculators.formatWeight(weightStepKg)

    val stepWeightBy: (Double) -> Unit = { delta ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val seed = weightText.toDoubleOrNull() ?: row.ghostWeightKg
        val next = TrainingCalculators.stepWeight(seed, delta)
        weightText = TrainingCalculators.formatWeight(next)
        onUpdate(
            next,
            repsText.toIntOrNull(),
            rirText.toDoubleOrNull(),
            row.isCompleted,
            false
        )
    }

    val stepRepsBy: (Int) -> Unit = { delta ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val seed = repsText.toIntOrNull() ?: row.ghostReps
        val next = TrainingCalculators.stepReps(seed, delta)
        repsText = next.toString()
        onUpdate(
            weightText.toDoubleOrNull(),
            next,
            rirText.toDoubleOrNull(),
            row.isCompleted,
            false
        )
    }

    val applyQuickRir: (Int) -> Unit = { rirVal ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        rirText = rirVal.toString()
        onUpdate(
            weightText.toDoubleOrNull(),
            repsText.toIntOrNull(),
            rirVal.toDouble(),
            row.isCompleted,
            false
        )
    }

    val onToggleCompleted: (Boolean) -> Unit = { checked ->
        haptics.performHapticFeedback(
            if (checked) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
        )
        // One-tap ghost commit: checking off an uncompleted set commits ghost weight & reps immediately
        val committedWeight = if (checked) {
            weightText.toDoubleOrNull() ?: row.ghostWeightKg
        } else {
            weightText.toDoubleOrNull()
        }
        val committedReps = if (checked) {
            repsText.toIntOrNull() ?: row.ghostReps
        } else {
            repsText.toIntOrNull()
        }
        if (checked) {
            if (weightText.isEmpty() && committedWeight != null) {
                weightText = TrainingCalculators.formatWeight(committedWeight)
            }
            if (repsText.isEmpty() && committedReps != null) {
                repsText = committedReps.toString()
            }
        }
        onUpdate(
            committedWeight,
            committedReps,
            rirText.toDoubleOrNull(),
            checked,
            checked
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(if (style.isColorOsFluid) 4.dp else 6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (style.isColorOsFluid) Modifier.clickable(onClick = onToggleStepperBar) else Modifier),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = when {
                        row.isTopSet && style.isColorOsFluid -> "Set ${row.setNumber} · ${row.targetRepRange} reps"
                        row.isTopSet -> "Set ${row.setNumber} · ★ TOP (${row.targetRepRange})"
                        row.isBackOffSet -> "Set ${row.setNumber} · Back-Off (${row.targetRepRange})"
                        else -> "Set ${row.setNumber}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (row.isTopSet) {
                        semantics.topSetAmber
                    } else if (style.isColorOsFluid) {
                        IrisTheme.colors.contentSecondary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = FontWeight.SemiBold
                )
                if (row.isPr) {
                    SemanticBadge(
                        text = "PR",
                        containerColor = semantics.topSetAmberContainer,
                        contentColor = semantics.topSetAmberOnContainer,
                        leadingDotColor = semantics.topSetAmber
                    )
                }
                if (progressionBumpKg != null) {
                    SemanticBadge(
                        text = "+${TrainingCalculators.formatWeight(progressionBumpKg)} kg",
                        containerColor = semantics.optimalGreenContainer,
                        contentColor = semantics.optimalGreenOnContainer
                    )
                }
            }
            if (row.previousWeekGhost != null) {
                Text(
                    text = row.previousWeekGhost,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (style.isColorOsFluid) {
            // Compact borderless pill inputs + native Iris checkbox
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompactNumberPillField(
                    value = weightText,
                    onValueChange = { input ->
                        val clean = input.filter { it.isDigit() || it == '.' }
                        weightText = clean
                        onUpdate(
                            clean.toDoubleOrNull(),
                            repsText.toIntOrNull(),
                            rirText.toDoubleOrNull(),
                            row.isCompleted,
                            false
                        )
                    },
                    placeholder = weightPlaceholder,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    onFocusChange = { focused -> onFocusField(SetInputField.WEIGHT, focused) },
                    highlighted = isRowFocused && focusedField == SetInputField.WEIGHT,
                    modifier = Modifier.weight(1.15f)
                )
                CompactNumberPillField(
                    value = repsText,
                    onValueChange = { input ->
                        val clean = input.filter { it.isDigit() }
                        repsText = clean
                        onUpdate(
                            weightText.toDoubleOrNull(),
                            clean.toIntOrNull(),
                            rirText.toDoubleOrNull(),
                            row.isCompleted,
                            false
                        )
                    },
                    placeholder = repsPlaceholder,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    onFocusChange = { focused -> onFocusField(SetInputField.REPS, focused) },
                    highlighted = isRowFocused && focusedField == SetInputField.REPS,
                    modifier = Modifier.weight(1f)
                )
                CompactNumberPillField(
                    value = rirText,
                    onValueChange = { input ->
                        val clean = input.filter { it.isDigit() || it == '.' }
                        rirText = clean
                        onUpdate(
                            weightText.toDoubleOrNull(),
                            repsText.toIntOrNull(),
                            clean.toDoubleOrNull(),
                            row.isCompleted,
                            false
                        )
                    },
                    placeholder = "RIR",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    onFocusChange = { focused -> onFocusField(SetInputField.RIR, focused) },
                    highlighted = isRowFocused && focusedField == SetInputField.RIR,
                    modifier = Modifier.weight(0.85f)
                )
                IrisSetCheckButton(
                    checked = row.isCompleted,
                    onCheckedChange = onToggleCompleted
                )
            }

            // Contextual quick-stepper bar (Weight/Reps with step toggle, or 1-tap RIR 0..4 pills when RIR is focused)
            AnimatedVisibility(visible = isRowFocused) {
                if (focusedField == SetInputField.RIR) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(IrisTheme.shapes.small)
                            .background(IrisTheme.colors.field)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "RIR",
                            style = MaterialTheme.typography.labelSmall,
                            color = IrisTheme.colors.contentSecondary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        listOf(0, 1, 2, 3, 4).forEach { rirOption ->
                            val selected = rirText.toDoubleOrNull() == rirOption.toDouble()
                            SegmentedStepItem(
                                label = "$rirOption",
                                selected = selected,
                                onClick = { applyQuickRir(rirOption) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(IrisTheme.shapes.small)
                            .background(IrisTheme.colors.field)
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SegmentedStepItem(
                            label = "±$stepLabel",
                            selected = true,
                            onClick = onCycleWeightStep,
                            modifier = Modifier.weight(0.85f)
                        )
                        SegmentedStepItem(
                            label = "-$stepLabel",
                            onClick = { stepWeightBy(-weightStepKg) },
                            modifier = Modifier.weight(0.95f)
                        )
                        SegmentedStepItem(
                            label = "+$stepLabel",
                            onClick = { stepWeightBy(weightStepKg) },
                            modifier = Modifier.weight(0.95f)
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(16.dp)
                                .background(IrisTheme.colors.divider)
                        )
                        SegmentedStepItem(
                            label = "-1r",
                            onClick = { stepRepsBy(-1) },
                            modifier = Modifier.weight(0.75f)
                        )
                        SegmentedStepItem(
                            label = "+1r",
                            onClick = { stepRepsBy(1) },
                            modifier = Modifier.weight(0.75f)
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(16.dp)
                                .background(IrisTheme.colors.divider)
                        )
                        val plateShape = RoundedCornerShape(10.dp)
                        Box(
                            modifier = Modifier
                                .size(width = 34.dp, height = 30.dp)
                                .colorOsInteractiveSurface(
                                    shape = plateShape,
                                    backgroundColor = IrisTheme.colors.accent.copy(alpha = 0.16f),
                                    contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                                    motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                    haptic = IrisHaptic.Tap,
                                    withGlow = true,
                                    glowRadius = 56.dp,
                                    onClick = {
                                        onOpenPlateCalculator(weightText.toDoubleOrNull() ?: row.ghostWeightKg)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FitnessCenter,
                                contentDescription = "Plate Calculator",
                                tint = IrisTheme.colors.accent,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        } else {
            // MATERIAL_YOU and STEALTH_GYM remain untouched
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { input ->
                        val clean = input.filter { it.isDigit() || it == '.' }
                        weightText = clean
                        onUpdate(
                            clean.toDoubleOrNull(),
                            repsText.toIntOrNull(),
                            rirText.toDoubleOrNull(),
                            row.isCompleted,
                            false
                        )
                    },
                    placeholder = { Text(weightPlaceholder, style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    shape = inputShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1.3f)
                )
                OutlinedTextField(
                    value = repsText,
                    onValueChange = { input ->
                        val clean = input.filter { it.isDigit() }
                        repsText = clean
                        onUpdate(
                            weightText.toDoubleOrNull(),
                            clean.toIntOrNull(),
                            rirText.toDoubleOrNull(),
                            row.isCompleted,
                            false
                        )
                    },
                    placeholder = { Text(repsPlaceholder, style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    shape = inputShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = rirText,
                    onValueChange = { input ->
                        val clean = input.filter { it.isDigit() || it == '.' }
                        rirText = clean
                        onUpdate(
                            weightText.toDoubleOrNull(),
                            repsText.toIntOrNull(),
                            clean.toDoubleOrNull(),
                            row.isCompleted,
                            false
                        )
                    },
                    placeholder = { Text("RIR", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    shape = inputShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(0.85f)
                )
                AdaptiveCheckbox(
                    checked = row.isCompleted,
                    onCheckedChange = onToggleCompleted
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickStepperPill(
                    label = "-$stepLabel kg",
                    onClick = { stepWeightBy(-weightStepKg) },
                    modifier = Modifier.weight(1f)
                )
                QuickStepperPill(
                    label = "+$stepLabel kg",
                    onClick = { stepWeightBy(weightStepKg) },
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(4.dp))
                QuickStepperPill(
                    label = "-1 rep",
                    onClick = { stepRepsBy(-1) },
                    modifier = Modifier.weight(0.9f)
                )
                QuickStepperPill(
                    label = "+1 rep",
                    onClick = { stepRepsBy(1) },
                    modifier = Modifier.weight(0.9f)
                )
            }
        }
    }
}

@Composable
private fun SegmentedStepItem(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false
) {
    val isIris = LocalAppStyle.current.isColorOsFluid
    val shape = RoundedCornerShape(10.dp)
    val accent = if (isIris) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
    val bg = if (selected) accent.copy(alpha = 0.18f) else Color.Transparent
    Box(
        modifier = modifier
            .height(30.dp)
            .colorOsInteractiveSurface(
                shape = shape,
                backgroundColor = bg,
                contourStyle = if (selected) ColorOsContourStyle.ACCENT_PRIMARY else ColorOsContourStyle.RECESSED_PILL,
                motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                haptic = IrisHaptic.Tick,
                withGlow = true,
                glowRadius = 56.dp,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) accent else if (isIris) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            softWrap = false,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickStepperPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalAppStyle.current
    val shape = if (style.isColorOsFluid) CircleShape else RoundedCornerShape(style.chipCornerRadius)
    Box(
        modifier = modifier
            .height(if (style.isColorOsFluid) 34.dp else 30.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .adaptivePress(shape = shape, withGlow = true, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PostLegFlushCard(
    treadmillDone: Boolean,
    couchStretchDone: Boolean,
    onChange: (Boolean, Boolean) -> Unit
) {
    val semantics = LocalSemanticColors.current
    MartinCard(
        borderColor = semantics.zone2Cyan.copy(alpha = 0.5f)
    ) {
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
                style = MaterialTheme.typography.titleSmall
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onChange(!treadmillDone, couchStretchDone) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            AdaptiveCheckbox(
                checked = treadmillDone,
                onCheckedChange = { onChange(it, couchStretchDone) }
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "3–5 min treadmill walk @ 0% incline, 2 km/h",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onChange(treadmillDone, !couchStretchDone) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            AdaptiveCheckbox(
                checked = couchStretchDone,
                onCheckedChange = { onChange(treadmillDone, it) }
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "45s/side Couch Stretch (hip flexors & quads)",
                style = MaterialTheme.typography.bodyMedium
            )
        }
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

    MartinCard(borderColor = accent.copy(alpha = 0.65f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Column {
                    Text(
                        text = template?.title ?: entry.sessionType.displayName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (entry.sessionType == CardioSessionType.PLYO_PRIMER) {
                            "Perform FIRST while CNS & tendons are fresh"
                        } else {
                            "Synced live with Cardio & Plyo tab"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            AdaptiveCheckbox(
                checked = entry.isCompleted,
                onCheckedChange = { onUpdate(entry.copy(isCompleted = it)) }
            )
        }

        if (isSkippedThisWeek) {
            Spacer(Modifier.height(6.dp))
            SemanticBadge(
                text = "Week $activeWeek Wave: Skip recommended",
                containerColor = semantics.topSetAmberContainer,
                contentColor = semantics.topSetAmberOnContainer
            )
        } else if (entry.sessionType == CardioSessionType.PLYO_PRIMER && wave.optionalReducedPlyo) {
            Spacer(Modifier.height(6.dp))
            SemanticBadge(
                text = "Week 6 Peak: Optional reduced 2×3 plyo only",
                containerColor = container,
                contentColor = onContainer
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = template?.protocol.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Plyo live safety status & ta-dam STOP banner right on Today
        if (entry.sessionType == CardioSessionType.PLYO_PRIMER) {
            val contacts = TrainingCalculators.evaluatePlyoContacts(entry.plyoSets, entry.plyoReps)
            Spacer(Modifier.height(8.dp))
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
                    text = entry.landingSymmetry.displayName,
                    containerColor = if (entry.landingSymmetry == LandingSymmetry.TA_DAM_STOP) {
                        semantics.sprintRose
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (entry.landingSymmetry == LandingSymmetry.TA_DAM_STOP) {
                        MaterialTheme.colorScheme.onError
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
            if (entry.landingSymmetry == LandingSymmetry.TA_DAM_STOP) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(semantics.sprintRose)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onError)
                    Text(
                        text = "ta-dam STOP: Terminate plyo block immediately & move to lifting.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onError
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
                OutlinedTextField(
                    value = durText,
                    onValueChange = { raw ->
                        val clean = raw.filter { it.isDigit() }
                        durText = clean
                        onUpdate(entry.copy(durationMinutes = clean.toIntOrNull()))
                    },
                    label = { Text("Min") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = hrText,
                    onValueChange = { raw ->
                        val clean = raw.filter { it.isDigit() }
                        hrText = clean
                        onUpdate(entry.copy(avgHrBpm = clean.toIntOrNull()))
                    },
                    label = { Text("Avg HR") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = wattsText,
                    onValueChange = { raw ->
                        wattsText = raw
                        onUpdate(entry.copy(wattsOrResistance = raw))
                    },
                    label = { Text("W / Res") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Strict Nasal Breathing (120–135 bpm)",
                    style = MaterialTheme.typography.bodySmall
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
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onOpenCardioTab) {
                Text("Open Full Cardio & Plyo Controls")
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
        val primaryInk = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
        val secondaryInk = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = state.exercise.name,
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
                                style = MaterialTheme.typography.titleMedium,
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
                        contentColor = MaterialTheme.colorScheme.onPrimary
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
                        .background(if (style.isColorOsFluid) IrisTheme.colors.field else MaterialTheme.colorScheme.surfaceContainerHigh)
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
                                            style = MaterialTheme.typography.bodySmall,
                                            color = primaryInk
                                        )
                                        Text(
                                            text = "1RM ${TrainingCalculators.formatWeight(set.estimated1Rm)} kg",
                                            style = MaterialTheme.typography.labelSmall,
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
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            val w = size.width
            val h = size.height

            drawLine(
                color = gridColor.copy(alpha = 0.5f),
                start = Offset(0f, h),
                end = Offset(w, h),
                strokeWidth = 1.dp.toPx()
            )

            val coords = points.mapIndexed { idx, pt ->
                val x = if (points.size == 1) w / 2f else (idx.toFloat() / (points.size - 1).toFloat()) * w
                val norm = ((pt.peak1Rm - minVal) / range).toFloat().coerceIn(0f, 1f)
                val y = h - (norm * h)
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val strokePath = Path()
                val fillPath = Path()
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

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f))
                    )
                )
                drawPath(
                    path = strokePath,
                    color = lineColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            coords.forEach { pt ->
                drawCircle(
                    color = lineColor,
                    radius = 3.8.dp.toPx(),
                    center = pt
                )
            }
        }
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

@Composable
private fun WarmupInputRow(
    row: TodayWarmupUiRow,
    onUpdate: (Double?, Int?, Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val style = LocalAppStyle.current
    val haptics = LocalHapticFeedback.current

    var weightText by remember(row.setNumber) {
        mutableStateOf(row.weightKg?.let { TrainingCalculators.formatWeight(it) } ?: "")
    }
    var repsText by remember(row.setNumber) {
        mutableStateOf(row.reps?.toString() ?: "")
    }

    LaunchedEffect(row.weightKg) {
        if (row.weightKg != weightText.toDoubleOrNull()) {
            weightText = row.weightKg?.let { TrainingCalculators.formatWeight(it) } ?: ""
        }
    }
    LaunchedEffect(row.reps) {
        if (row.reps != repsText.toIntOrNull()) {
            repsText = row.reps?.toString() ?: ""
        }
    }

    val weightPlaceholder = row.ghostWeightKg?.let { TrainingCalculators.formatWeight(it) } ?: "kg"
    val repsPlaceholder = row.ghostReps.toString()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(30.dp)
                .clip(if (style.isColorOsFluid) IrisTheme.shapes.pill else RoundedCornerShape(10.dp))
                .background(if (style.isColorOsFluid) IrisTheme.colors.surfaceVariant else MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "W${row.warmupIndex}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        CompactNumberPillField(
            value = weightText,
            onValueChange = { input ->
                val clean = input.filter { it.isDigit() || it == '.' }
                weightText = clean
                onUpdate(clean.toDoubleOrNull(), repsText.toIntOrNull(), row.isCompleted)
            },
            placeholder = weightPlaceholder,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            onFocusChange = {},
            modifier = Modifier.weight(1.1f)
        )
        CompactNumberPillField(
            value = repsText,
            onValueChange = { input ->
                val clean = input.filter { it.isDigit() }
                repsText = clean
                onUpdate(weightText.toDoubleOrNull(), clean.toIntOrNull(), row.isCompleted)
            },
            placeholder = repsPlaceholder,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            onFocusChange = {},
            modifier = Modifier.weight(0.9f)
        )
        IrisSetCheckButton(
            checked = row.isCompleted,
            onCheckedChange = { checked ->
                haptics.performHapticFeedback(
                    if (checked) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                )
                val committedWeight = if (checked) {
                    weightText.toDoubleOrNull() ?: row.ghostWeightKg
                } else {
                    weightText.toDoubleOrNull()
                }
                val committedReps = if (checked) {
                    repsText.toIntOrNull() ?: row.ghostReps
                } else {
                    repsText.toIntOrNull()
                }
                if (checked) {
                    if (weightText.isEmpty() && committedWeight != null) {
                        weightText = TrainingCalculators.formatWeight(committedWeight)
                    }
                    if (repsText.isEmpty()) {
                        repsText = committedReps.toString()
                    }
                }
                onUpdate(committedWeight, committedReps, checked)
            }
        )
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (style.isColorOsFluid) IrisTheme.colors.field else MaterialTheme.colorScheme.surfaceContainerHigh)
                .adaptivePress(shape = CircleShape, onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Remove warm-up set",
                tint = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun ExerciseToolsBottomSheet(
    visible: Boolean,
    item: TodayExerciseUiItem?,
    initialWeightKg: Double?,
    focusPlatesFirst: Boolean,
    onUpdateMachineNote: (String) -> Unit,
    onUpdateWeightStep: (Double) -> Unit,
    onUpdateCarriageWeight: (Double) -> Unit,
    onSetSessionSwap: (String) -> Unit,
    onClearSessionSwap: () -> Unit,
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
        val accent = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
        val fieldBg = if (style.isColorOsFluid) IrisTheme.colors.field else MaterialTheme.colorScheme.surfaceContainerHigh
        val elevatedBg = if (style.isColorOsFluid) IrisTheme.colors.surfaceElevated else MaterialTheme.colorScheme.surfaceContainer
        val primaryInk = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
        val secondaryInk = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
        val pillShape = if (style.isColorOsFluid) IrisTheme.shapes.pill else RoundedCornerShape(14.dp)
        val cardShape = if (style.isColorOsFluid) IrisTheme.shapes.small else RoundedCornerShape(14.dp)

        var targetWeightText by remember(exercise.id, initialWeightKg, visible) {
            mutableStateOf(
                initialWeightKg?.takeIf { it > 0.0 }?.let { TrainingCalculators.formatWeight(it) } ?: ""
            )
        }
        var customSwapText by remember(exercise.id, visible) { mutableStateOf("") }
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PlateCalculator.CARRIAGE_PRESETS_KG.forEach { preset ->
                            val selected = kotlin.math.abs(carriageKg - preset) < 0.01
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                                    .clip(pillShape)
                                    .background(if (selected) accent.copy(alpha = 0.22f) else elevatedBg)
                                    .adaptivePress(
                                        shape = pillShape,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onUpdateCarriageWeight(preset)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${PlateCalculator.formatPlateKg(preset)} kg",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) accent else primaryInk,
                                    maxLines = 1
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

        val swapForTodaySection: @Composable () -> Unit = {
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            tint = semantics.supersetIndigo,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Swap for Today (Session Only)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryInk
                        )
                    }
                }

                if (item.activeSwap != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(semantics.supersetIndigoContainer)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Active Substitute",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantics.supersetIndigoOnContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = item.activeSwap.swappedExerciseName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = semantics.supersetIndigoOnContainer
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(pillShape)
                                .background(elevatedBg)
                                .adaptivePress(
                                    shape = pillShape,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onClearSessionSwap()
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Restore,
                                contentDescription = "Revert to Planned",
                                tint = primaryInk,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Revert to Planned",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryInk
                            )
                        }
                    }
                }

                if (item.sameMuscleAlternatives.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item.sameMuscleAlternatives.forEach { alt ->
                            Row(
                                modifier = Modifier
                                    .clip(pillShape)
                                    .background(elevatedBg)
                                    .adaptivePress(
                                        shape = pillShape,
                                        withGlow = true,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSetSessionSwap(alt)
                                        }
                                    )
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = alt,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = primaryInk,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Custom substitute input
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    LabeledPillField(
                        label = "Or type custom substitute",
                        value = customSwapText,
                        onValueChange = { customSwapText = it },
                        placeholder = "e.g. Dumbbell Incline Press",
                        textAlign = TextAlign.Start,
                        modifier = Modifier.weight(1f)
                    )
                    val canSwap = customSwapText.trim().isNotEmpty()
                    Box(
                        modifier = Modifier
                            .height(46.dp)
                            .colorOsInteractiveSurface(
                                shape = pillShape,
                                backgroundColor = if (canSwap) accent else elevatedBg,
                                contourStyle = if (canSwap) ColorOsContourStyle.ACCENT_PRIMARY else ColorOsContourStyle.RECESSED_PILL,
                                motionMode = ColorOsMotionMode.FLOATING_2D,
                                haptic = IrisHaptic.Confirm,
                                withGlow = true,
                                enabled = canSwap,
                                onClick = {
                                    onSetSessionSwap(customSwapText.trim())
                                    customSwapText = ""
                                }
                            )
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Swap",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (canSwap) Color.White else secondaryInk
                        )
                    }
                }
                Text(
                    text = "Keeps your 7-week plan untouched and isolates today's sets from ${exercise.name} PRs & 1RM history.",
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryInk
                )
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = primaryInk
                )
                Text(
                    text = buildString {
                        append(exercise.muscleGroup.displayName)
                        if (item.activeSwap != null) {
                            append(" · Planned: ${exercise.name}")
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
                swapForTodaySection()
                setupAndNotesSection()
            } else {
                setupAndNotesSection()
                plateCalculatorSection()
                swapForTodaySection()
            }
        }
    }
}

@Composable
private fun WorkoutSessionControlBar(
    phase: WorkoutSessionPhase,
    elapsedSeconds: Int,
    completedSets: Int,
    totalSets: Int,
    onStartWorkout: () -> Unit,
    onFinishClick: () -> Unit,
    onOpenCompletedSummary: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current
    val semantics = LocalSemanticColors.current
    val accent = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
    val primaryInk = MaterialTheme.colorScheme.onSurface
    val secondaryInk = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
    val pillBg = if (style.isColorOsFluid) IrisTheme.colors.field else MaterialTheme.colorScheme.surfaceContainerHigh
    val pillShape = if (style.isColorOsFluid) IrisTheme.shapes.pill else RoundedCornerShape(14.dp)

    when (phase) {
        WorkoutSessionPhase.IDLE -> {
            MartinCard(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Workout Session",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryInk,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Ready · $completedSets/$totalSets sets",
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryInk,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(
                        modifier = Modifier
                            .colorOsInteractiveSurface(
                                shape = pillShape,
                                backgroundColor = accent,
                                contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                                motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                haptic = IrisHaptic.Confirm,
                                withGlow = true,
                                onClick = onStartWorkout
                            )
                            .padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Start Workout",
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

        WorkoutSessionPhase.ACTIVE -> {
            val pulseTransition = rememberInfiniteTransition(label = "sessionPulse")
            val dotAlpha by pulseTransition.animateFloat(
                initialValue = 0.35f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 900),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "sessionPulseAlpha"
            )
            MartinCard(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(semantics.optimalGreen.copy(alpha = dotAlpha))
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = WorkoutSessionLifecycle.formatLiveClock(elapsedSeconds),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = primaryInk,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "Live session · $completedSets/$totalSets sets",
                                style = MaterialTheme.typography.labelSmall,
                                color = secondaryInk,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .colorOsInteractiveSurface(
                                    shape = pillShape,
                                    backgroundColor = accent,
                                    contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                                    motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                    haptic = IrisHaptic.Confirm,
                                    withGlow = true,
                                    onClick = onFinishClick
                                )
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Finish",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .colorOsInteractiveSurface(
                                    shape = CircleShape,
                                    backgroundColor = pillBg,
                                    contourStyle = ColorOsContourStyle.RECESSED_PILL,
                                    motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                    haptic = IrisHaptic.Tap,
                                    withGlow = true,
                                    onClick = onOpenMenu
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "Workout session options",
                                tint = primaryInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        WorkoutSessionPhase.COMPLETED -> {
            val emerald = Color(0xFF22C55E)
            MartinCard(
                containerColor = emerald.copy(alpha = if (isDark) 0.22f else 0.13f),
                borderColor = emerald.copy(alpha = if (isDark) 0.50f else 0.35f),
                irisAccentBorderColor = emerald.copy(alpha = if (isDark) 0.50f else 0.35f),
                onClick = onOpenCompletedSummary,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(emerald.copy(alpha = if (isDark) 0.26f else 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "Completed · ${SessionStatsCalculator.formatDurationShort(elapsedSeconds)}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = primaryInk,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$completedSets/$totalSets sets · Tap to review",
                                style = MaterialTheme.typography.labelSmall,
                                color = secondaryInk,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .colorOsInteractiveSurface(
                                shape = CircleShape,
                                backgroundColor = pillBg,
                                contourStyle = ColorOsContourStyle.RECESSED_PILL,
                                motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                haptic = IrisHaptic.Tap,
                                withGlow = true,
                                onClick = onOpenMenu
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "Completed workout options",
                            tint = primaryInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionActionMenuSheet(
    visible: Boolean,
    phase: WorkoutSessionPhase,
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
        val fieldBg = if (style.isColorOsFluid) IrisTheme.colors.field else MaterialTheme.colorScheme.surfaceContainerHigh
        val primaryInk = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
        val secondaryInk = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
        val cardShape = if (style.isColorOsFluid) IrisTheme.shapes.small else RoundedCornerShape(16.dp)
        val accent = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary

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

            if (phase == WorkoutSessionPhase.ACTIVE) {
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
                        text = if (phase == WorkoutSessionPhase.COMPLETED) "Reset Workout" else "Cancel & Clear Workout",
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
        val accent = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
        val fieldBg = if (style.isColorOsFluid) IrisTheme.colors.field else MaterialTheme.colorScheme.surfaceContainerHigh
        val elevatedBg = if (style.isColorOsFluid) IrisTheme.colors.surfaceElevated else MaterialTheme.colorScheme.surfaceContainer
        val primaryInk = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
        val secondaryInk = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
        val cardShape = if (style.isColorOsFluid) IrisTheme.shapes.small else RoundedCornerShape(14.dp)
        val pillShape = if (style.isColorOsFluid) IrisTheme.shapes.pill else RoundedCornerShape(14.dp)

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
                        .clip(CircleShape)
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                ),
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
                                maxLines = 1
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
                        modifier = Modifier.width(68.dp)
                    )

                    DurationStepPill("+1m", 1)
                    DurationStepPill("+5m", 5)
                }
            }

            // Working Tonnage & Sets Completed row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.3f)
                        .clip(cardShape)
                        .background(fieldBg)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Working Tonnage",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryInk
                    )
                    Text(
                        text = tonnageFormatted,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = primaryInk
                    )
                    if (tonnageDelta != null) {
                        val positive = tonnageDelta.deltaKg >= 0.0
                        SemanticBadge(
                            text = tonnageDelta.formatSummary(),
                            containerColor = if (positive) semantics.optimalGreenContainer else semantics.sprintRoseContainer,
                            contentColor = if (positive) semantics.optimalGreenOnContainer else semantics.sprintRoseOnContainer
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .clip(cardShape)
                        .background(fieldBg)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Sets Completed",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryInk
                    )
                    Text(
                        text = "$completedSets/$totalSets",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = primaryInk
                    )
                    Text(
                        text = "Warm-ups excluded",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryInk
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
