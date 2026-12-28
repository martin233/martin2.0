package com.martin.fitness.ui.screens.today

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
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
import com.martin.fitness.domain.PlyoContactStatus
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.ui.components.AdaptiveBottomSheet
import com.martin.fitness.ui.components.AdaptiveCheckbox
import com.martin.fitness.ui.components.AdaptiveSwitch
import com.martin.fitness.ui.components.AdaptiveTabScaffold
import com.martin.fitness.ui.components.CompactNumberPillField
import com.martin.fitness.ui.components.IrisSetCheckButton
import com.martin.fitness.ui.components.MartinCard
import com.martin.fitness.ui.components.SemanticBadge
import com.martin.fitness.ui.components.WeekWaveBanner
import com.martin.fitness.ui.components.adaptivePress
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.LocalSemanticColors
import dev.irisui.content.IrisDivider
import dev.irisui.core.IrisTheme
import dev.irisui.navigation.IrisChip
import dev.irisui.navigation.IrisChipRow

@Composable
fun TodayScreen(
    keepScreenAwake: Boolean,
    onOpenCardioTab: () -> Unit,
    onOpenWeekPicker: () -> Unit = {},
    viewModel: TodayViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val historySheetState by viewModel.historySheetState.collectAsStateWithLifecycle()
    val style = LocalAppStyle.current
    val dayMeta = DefaultProgramSeed.dayMeta(state.selectedDayOfWeek)
    val waveSpec = TrainingCalculators.weekWaveSpec(state.activeWeek)
    val listState = rememberLazyListState()
    val view = LocalView.current

    val pageTitle = "${dayMeta.fullDayName} · ${dayMeta.splitTitle}"
    val totalDaySets = state.exercises.sumOf { it.effectiveSetCount }
    val completedDaySets = state.exercises.sumOf { ex -> ex.sets.count { it.isCompleted } }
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
                    Box(modifier = Modifier.clickable(onClick = onOpenWeekPicker)) {
                        largeTitle()
                    }
                }
            }

            // Day-switcher chips (Mon–Sun) — flush 16.dp start with Iris edge fade-out
            item(key = "day_switcher") {
                if (style.isColorOsFluid) {
                    IrisChipRow(
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        items(DefaultProgramSeed.daySchedules, key = { it.dayOfWeek }) { schedule ->
                            val selected = schedule.dayOfWeek == state.selectedDayOfWeek
                            IrisChip(
                                text = "${schedule.shortLabel} · ${schedule.splitTitle}",
                                selected = selected,
                                onClick = { viewModel.selectDay(schedule.dayOfWeek) }
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DefaultProgramSeed.daySchedules.forEach { schedule ->
                            val selected = schedule.dayOfWeek == state.selectedDayOfWeek
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectDay(schedule.dayOfWeek) },
                                label = {
                                    Text(
                                        text = "${schedule.shortLabel} • ${schedule.splitTitle}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            )
                        }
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
            val isWorkoutComplete = totalDaySets > 0 && completedDaySets >= totalDaySets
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
                            onNextDay = { viewModel.selectDay(nextDay) },
                            onAdvanceWeek = {
                                viewModel.selectWeek(state.activeWeek + 1)
                                viewModel.selectDay(1)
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
                        onApplyBackOff = { viewModel.applyBackOffToRemainingSets(item) },
                        onFillLastWeek = { viewModel.fillExerciseFromLastWeek(item) },
                        onFillDeload = { viewModel.fillExerciseForDeload(item) },
                        onSwapExercise = { alt -> viewModel.swapExercise(item.exercise, alt) },
                        onUpdateWeightStep = { step -> viewModel.updateWeightStep(item.exercise, step) },
                        onUpdateMachineNote = { note -> viewModel.updateMachineNote(item.exercise, note) },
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
    onApplyBackOff: () -> Unit,
    onFillLastWeek: () -> Unit,
    onFillDeload: () -> Unit,
    onSwapExercise: (String) -> Unit,
    onUpdateWeightStep: (Double) -> Unit,
    onUpdateMachineNote: (String) -> Unit,
    onOpenHistory: () -> Unit
) {
    val exercise = item.exercise
    val semantics = LocalSemanticColors.current
    val style = LocalAppStyle.current
    val haptics = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var showCue by remember(exercise.id) { mutableStateOf(false) }
    var focusedSetNumber by remember(exercise.id) { mutableStateOf<Int?>(null) }
    var focusedField by remember(exercise.id) { mutableStateOf(SetInputField.WEIGHT) }
    var manuallyExpanded by remember(exercise.id) { mutableStateOf(false) }
    var prevAllCompleted by remember(exercise.id) { mutableStateOf(item.isAllCompleted) }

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
        "${exercise.restSeconds}–${exercise.topSetRestSeconds}s rest"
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
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append("${item.completedSetCount}/${item.effectiveSetCount}")
                            if (item.bestTodaySummary != null) {
                                append(" · Best: ${item.bestTodaySummary}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = "Expand exercise",
                    tint = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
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
                    .padding(end = 10.dp, top = 1.dp, bottom = 2.dp)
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
                        text = exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
                    )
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (style.isColorOsFluid && exercise.isTopSetAnchor) {
                        SemanticBadge(
                            text = "★ TOP",
                            containerColor = semantics.topSetAmberContainer,
                            contentColor = semantics.topSetAmberOnContainer
                        )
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
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (exercise.machineNote.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.clickable { showCue = true }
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
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(IrisTheme.colors.surfaceVariant)
                            .adaptivePress(shape = CircleShape, withGlow = true, onClick = { showCue = !showCue }),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Setup Cue",
                            tint = if (showCue) IrisTheme.colors.accent else IrisTheme.colors.contentSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = { showCue = !showCue },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Setup Cue",
                            tint = if (showCue) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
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

        // Collapsible setup cue, persistent 1-line machine note & 1-tap swap alternatives
        val swapOptions = remember(exercise.swapAlternativesPipe) {
            exercise.swapAlternativesPipe
                .split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }
        var machineNoteText by remember(exercise.id, exercise.machineNote) {
            mutableStateOf(exercise.machineNote)
        }
        AnimatedVisibility(visible = showCue) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(if (style.isColorOsFluid) 14.dp else 10.dp))
                    .background(if (style.isColorOsFluid) IrisTheme.colors.field else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Setup Cue: ${exercise.setupCue}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
                )

                // Persistent 1-line Machine / Setup Note (saved across weeks)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(if (style.isColorOsFluid) IrisTheme.shapes.small else RoundedCornerShape(10.dp))
                        .background(if (style.isColorOsFluid) IrisTheme.colors.surfaceElevated else MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    BasicTextField(
                        value = machineNoteText,
                        onValueChange = { updated ->
                            machineNoteText = updated
                            onUpdateMachineNote(updated)
                        },
                        singleLine = true,
                        cursorBrush = SolidColor(if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary),
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            color = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (machineNoteText.isEmpty()) {
                                    Text(
                                        text = "Machine note (e.g., Seat #4, pulley #7)...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (style.isColorOsFluid) IrisTheme.colors.contentTertiary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        maxLines = 1
                                    )
                                }
                                inner()
                            }
                        }
                    )
                }

                // Flexible weight increment selector (1.25 / 2.5 / 5 kg)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Weight Step",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WEIGHT_STEP_OPTIONS.forEach { step ->
                            val selected = kotlin.math.abs(weightStepKg - step) < 0.01
                            val pillShape = if (style.isColorOsFluid) IrisTheme.shapes.pill else RoundedCornerShape(12.dp)
                            val accent = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
                            Box(
                                modifier = Modifier
                                    .clip(pillShape)
                                    .background(
                                        if (selected) accent.copy(alpha = 0.18f)
                                        else if (style.isColorOsFluid) IrisTheme.colors.surfaceElevated else MaterialTheme.colorScheme.surfaceContainer
                                    )
                                    .adaptivePress(
                                        shape = pillShape,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onUpdateWeightStep(step)
                                        }
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${TrainingCalculators.formatWeight(step)} kg",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) accent else if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (swapOptions.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Machine busy? Tap to swap:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            swapOptions.forEach { alt ->
                                if (style.isColorOsFluid) {
                                    Row(
                                        modifier = Modifier
                                            .clip(IrisTheme.shapes.pill)
                                            .background(IrisTheme.colors.surfaceElevated)
                                            .adaptivePress(
                                                shape = IrisTheme.shapes.pill,
                                                withGlow = true,
                                                onClick = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onSwapExercise(alt)
                                                }
                                            )
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SwapHoriz,
                                            contentDescription = "Swap to $alt",
                                            tint = IrisTheme.colors.accent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = alt,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IrisTheme.colors.content,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                } else {
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSwapExercise(alt)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.SwapHoriz,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        },
                                        label = {
                                            Text(alt, style = MaterialTheme.typography.labelSmall)
                                        }
                                    )
                                }
                            }
                        }
                    }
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
                        text = "-15% Back-Off Target: ${TrainingCalculators.formatWeight(item.suggestedBackOffKg)} kg",
                        style = MaterialTheme.typography.labelLarge,
                        color = semantics.topSetAmberOnContainer
                    )
                    Text(
                        text = "Rounded to nearest 2.5 kg for Sets 2–${item.effectiveSetCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = semantics.topSetAmberOnContainer.copy(alpha = 0.85f)
                    )
                }
                TextButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onApplyBackOff()
                    }
                ) {
                    Text(
                        text = "Fill Sets",
                        color = semantics.topSetAmberOnContainer,
                        fontWeight = FontWeight.Bold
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
                modifier = Modifier.weight(1.15f)
            )
            Text(
                text = "REPS",
                style = MaterialTheme.typography.labelSmall,
                color = headerColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "RIR",
                style = MaterialTheme.typography.labelSmall,
                color = headerColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(0.85f)
            )
            Spacer(Modifier.width(40.dp))
        }

        // Set Rows
        Column(verticalArrangement = Arrangement.spacedBy(if (style.isColorOsFluid) 10.dp else 8.dp)) {
            item.sets.forEach { setRow ->
                SetInputRow(
                    row = setRow,
                    weightStepKg = weightStepKg,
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
    isRowFocused: Boolean,
    focusedField: SetInputField,
    onFocusField: (SetInputField, Boolean) -> Unit,
    onToggleStepperBar: () -> Unit,
    onCycleWeightStep: () -> Unit,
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

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
    Box(
        modifier = modifier
            .height(28.dp)
            .clip(shape)
            .then(
                if (selected) Modifier.background(accent.copy(alpha = 0.16f))
                else Modifier
            )
            .adaptivePress(shape = shape, withGlow = true, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) accent else if (isIris) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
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
    val semantics = LocalSemanticColors.current
    AdaptiveBottomSheet(
        visible = visible && state != null,
        onDismissRequest = onDismiss,
        showHandle = true
    ) {
        if (state == null) return@AdaptiveBottomSheet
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
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "${state.exercise.muscleGroup.displayName} • ${state.sessions.size} logged session(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        style = MaterialTheme.typography.titleSmall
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
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No logged sets yet for this exercise. Enter Weight and Reps in Today to build your 1RM trend.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Past Logged Sessions",
                        style = MaterialTheme.typography.titleSmall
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
                                    fontWeight = FontWeight.Bold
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
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = "1RM ${TrainingCalculators.formatWeight(set.estimated1Rm)} kg",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
