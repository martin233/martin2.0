package com.martin.fitness.ui.screens.today

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.martin.fitness.ui.LocalColorOsHeaderController
import com.martin.fitness.ui.components.MartinCard
import com.martin.fitness.ui.components.SemanticBadge
import com.martin.fitness.ui.components.WeekWaveBanner
import com.martin.fitness.ui.components.adaptiveBottomContentPadding
import com.martin.fitness.ui.components.adaptiveTopContentPadding
import com.martin.fitness.ui.theme.ColorOsAdaptiveSetCheck
import com.martin.fitness.ui.theme.ColorOsAdaptiveSwitch
import com.martin.fitness.ui.theme.ColorOsBorderlessNumberField
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalHazeState
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.LocalSemanticColors
import com.martin.fitness.ui.theme.colorOsElasticPress
import com.martin.fitness.ui.theme.contourGlowBrush
import com.martin.fitness.ui.timer.RestTimerState
import dev.chrisbanes.haze.hazeSource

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
    val isDark = LocalIsDarkTheme.current
    val hazeState = LocalHazeState.current
    val dayMeta = DefaultProgramSeed.dayMeta(state.selectedDayOfWeek)
    val waveSpec = TrainingCalculators.weekWaveSpec(state.activeWeek)
    val headerController = LocalColorOsHeaderController.current
    val listState = rememberLazyListState()
    val view = LocalView.current

    val pageTitle = "${dayMeta.fullDayName} — ${dayMeta.splitTitle}"
    val scrolledPastTitle by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 70
        }
    }
    LaunchedEffect(scrolledPastTitle, pageTitle, style.isColorOsFluid) {
        if (style.isColorOsFluid) {
            headerController?.update(scrolledPastTitle, pageTitle)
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

    val listModifier = if (hazeState != null && style.isColorOsFluid) {
        Modifier
            .fillMaxSize()
            .hazeSource(state = hazeState)
    } else {
        Modifier.fillMaxSize()
    }

    LazyColumn(
        state = listState,
        modifier = listModifier,
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = adaptiveTopContentPadding(),
            bottom = adaptiveBottomContentPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(style.sectionSpacing)
    ) {
        // Single merged OPPO ColorOS large title (eliminates Today + Monday double header dead space)
        if (style.isColorOsFluid) {
            item(key = "coloros_day_summary") {
                val totalDaySets = state.exercises.sumOf { it.effectiveSetCount }
                val completedDaySets = state.exercises.sumOf { ex -> ex.sets.count { it.isCompleted } }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenWeekPicker)
                        .padding(top = 4.dp, bottom = 2.dp)
                ) {
                    Text(
                        text = pageTitle,
                        fontSize = 32.sp,
                        lineHeight = 38.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.5).sp,
                        color = if (isDark) Color(0xFFF5F5F7) else Color(0xFF191919),
                        maxLines = 1
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = buildString {
                            append("Week ${state.activeWeek} of 7 · ${waveSpec.rirTarget}")
                            if (totalDaySets > 0) {
                                append(" · $completedDaySets/$totalDaySets sets")
                            }
                            if (waveSpec.isDeload) {
                                append(" · Deload")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF8A8A8E)
                    )
                }
            }
        }

        // Day-switcher chips (Mon–Sun)
        item(key = "day_switcher") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DefaultProgramSeed.daySchedules.forEach { schedule ->
                    val selected = schedule.dayOfWeek == state.selectedDayOfWeek
                    if (style.isColorOsFluid) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (selected) Color(0xFF007AFF)
                                    else MaterialTheme.colorScheme.surfaceContainer
                                )
                                .colorOsElasticPress(
                                    glowColor = if (selected) Color.White else Color(0xFF007AFF),
                                    onClick = { viewModel.selectDay(schedule.dayOfWeek) }
                                )
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "${schedule.shortLabel} · ${schedule.splitTitle}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    } else {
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
                WeekWaveBanner(
                    activeWeek = state.activeWeek,
                    onSelectWeek = viewModel::selectWeek
                )
            }
        }

        // Inline Rest Timer Banner
        if (state.timerState.isActive) {
            item(key = "rest_timer") {
                InlineRestTimerCard(
                    timer = state.timerState,
                    onAdjust = viewModel::adjustTimer,
                    onTogglePause = viewModel::toggleTimerPause,
                    onDismiss = viewModel::dismissTimer
                )
            }
        }

        // Day Header Summary for MATERIAL_YOU & STEALTH_GYM
        if (!style.isColorOsFluid) {
            item(key = "day_header") {
                val totalDaySets = state.exercises.sumOf { it.effectiveSetCount }
                val completedDaySets = state.exercises.sumOf { ex -> ex.sets.count { it.isCompleted } }
                Row(
                    modifier = Modifier.fillMaxWidth(),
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

        // Wednesday Block A Plyo Primer FIRST while fresh
        items(plyoCards, key = { "plyo_${it.id}" }) { plyo ->
            TodayCardioPlyoSummaryCard(
                entry = plyo,
                activeWeek = state.activeWeek,
                onUpdate = viewModel::updateCardioLog,
                onOpenCardioTab = onOpenCardioTab
            )
        }

        // Lifting Exercises
        items(state.exercises, key = { "ex_${it.exercise.id}_${state.activeWeek}" }) { item ->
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
                onOpenHistory = { viewModel.openExerciseHistory(item.exercise) }
            )
        }

        // Post-Leg Flush on Wed & Sat
        if (dayMeta.hasPostLegFlush) {
            item(key = "post_leg_flush_${state.selectedDayOfWeek}_${state.activeWeek}") {
                PostLegFlushCard(
                    treadmillDone = state.postLegFlush?.treadmillDone ?: false,
                    couchStretchDone = state.postLegFlush?.couchStretchDone ?: false,
                    onChange = viewModel::updatePostLegFlush
                )
            }
        }

        // Single-Source Cardio Cards (Mon Sprints, Thu/Sun Zone 2)
        items(nonPlyoCardio, key = { "cardio_${it.id}" }) { entry ->
            TodayCardioPlyoSummaryCard(
                entry = entry,
                activeWeek = state.activeWeek,
                onUpdate = viewModel::updateCardioLog,
                onOpenCardioTab = onOpenCardioTab
            )
        }
    }

    historySheetState?.let { sheetState ->
        ExerciseHistoryBottomSheet(
            state = sheetState,
            onDismiss = viewModel::closeExerciseHistory
        )
    }
}

@Composable
private fun InlineRestTimerCard(
    timer: RestTimerState,
    onAdjust: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onDismiss: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    val style = LocalAppStyle.current
    val mins = timer.remainingSeconds / 60
    val secs = timer.remainingSeconds % 60
    val formatted = String.format(java.util.Locale.US, "%d:%02d", mins, secs)

    if (style.isColorOsFluid) {
        // ColorOS 17 Live Alert-style dark glossy capsule with luminous progress glow
        val capsuleShape = RoundedCornerShape(30.dp)
        val glowAccent = if (timer.finishedAlert) semantics.optimalGreen else MaterialTheme.colorScheme.primary
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = capsuleShape,
                    ambientColor = glowAccent.copy(alpha = 0.25f),
                    spotColor = glowAccent.copy(alpha = 0.35f)
                )
                .clip(capsuleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF171A21), Color(0xFF0C0E12))
                    )
                )
                .border(
                    width = 1.dp,
                    brush = contourGlowBrush(isDark = true, accentColor = glowAccent, intensity = 1.25f),
                    shape = capsuleShape
                )
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                .background(glowAccent.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (timer.finishedAlert) Icons.Rounded.CheckCircle else Icons.Rounded.Timer,
                                contentDescription = "Rest timer",
                                tint = glowAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (timer.finishedAlert) "Rest Complete" else formatted,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = timer.exerciseName.ifBlank { "Live Rest Alert" },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFA6B0C0),
                                maxLines = 1
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .colorOsElasticPress(glowColor = Color.White, onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Dismiss timer",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Luminous progress glow bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    val fraction = if (timer.finishedAlert) 1f else timer.progress
                    if (fraction > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(glowAccent.copy(alpha = 0.7f), glowAccent, Color.White.copy(alpha = 0.9f))
                                    )
                                )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiveAlertActionPill(
                        label = "-15s",
                        accent = glowAccent,
                        onClick = { onAdjust(-15) },
                        modifier = Modifier.weight(1f)
                    )
                    LiveAlertActionPill(
                        label = if (timer.isPaused) "Resume" else "Pause",
                        accent = glowAccent,
                        filled = true,
                        onClick = onTogglePause,
                        modifier = Modifier.weight(1.2f)
                    )
                    LiveAlertActionPill(
                        label = "+15s",
                        accent = glowAccent,
                        onClick = { onAdjust(15) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        return
    }

    MartinCard(
        containerColor = if (timer.finishedAlert) {
            semantics.optimalGreenContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        },
        borderColor = if (timer.finishedAlert) semantics.optimalGreen else MaterialTheme.colorScheme.primary
    ) {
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
                Icon(
                    imageVector = if (timer.finishedAlert) Icons.Rounded.CheckCircle else Icons.Rounded.Timer,
                    contentDescription = "Rest timer",
                    tint = if (timer.finishedAlert) semantics.optimalGreen else MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = if (timer.finishedAlert) "Rest Complete — Next Set!" else "Rest Timer • $formatted",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = timer.exerciseName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss timer")
            }
        }

        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { timer.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { onAdjust(-15) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("-15s")
            }
            FilledTonalButton(
                onClick = onTogglePause,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (timer.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(if (timer.isPaused) "Resume" else "Pause")
            }
            OutlinedButton(
                onClick = { onAdjust(15) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text("+15s")
            }
        }
    }
}

@Composable
private fun LiveAlertActionPill(
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(if (filled) accent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.09f))
            .border(
                width = 0.8.dp,
                brush = contourGlowBrush(isDark = true, accentColor = if (filled) accent else Color.Unspecified),
                shape = CircleShape
            )
            .colorOsElasticPress(glowColor = accent, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun TodayExerciseCard(
    item: TodayExerciseUiItem,
    isDeloadWeek: Boolean,
    onUpdateSet: (Int, Double?, Int?, Double?, Boolean, Boolean) -> Unit,
    onApplyBackOff: () -> Unit,
    onFillLastWeek: () -> Unit,
    onOpenHistory: () -> Unit
) {
    val exercise = item.exercise
    val semantics = LocalSemanticColors.current
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current
    val haptics = LocalHapticFeedback.current
    var showCue by remember(exercise.id) { mutableStateOf(false) }
    var focusedSetNumber by remember(exercise.id) { mutableStateOf<Int?>(null) }

    val restLabel = if (exercise.topSetRestSeconds != null) {
        "${exercise.restSeconds}–${exercise.topSetRestSeconds}s rest"
    } else {
        "${exercise.restSeconds}s rest"
    }

    MartinCard(
        borderColor = when {
            exercise.isTopSetAnchor -> semantics.topSetAmber.copy(alpha = 0.65f)
            exercise.supersetGroup != null -> semantics.supersetIndigo.copy(alpha = 0.6f)
            else -> MaterialTheme.colorScheme.outlineVariant
        }
    ) {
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
                    .padding(end = 6.dp, top = 2.dp, bottom = 2.dp)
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
                        color = if (style.isColorOsFluid) {
                            if (isDark) Color.White else Color(0xFF191919)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (style.isColorOsFluid && exercise.isTopSetAnchor) {
                        SemanticBadge(
                            text = "★ TOP",
                            containerColor = semantics.topSetAmberContainer,
                            contentColor = semantics.topSetAmberOnContainer
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (style.isColorOsFluid) {
                        buildString {
                            append("${exercise.muscleGroup.displayName} · $restLabel")
                            if (exercise.tempoOrNote?.contains("pause", ignoreCase = true) == true) {
                                append(" · 2s pause")
                            }
                        }
                    } else {
                        "${exercise.muscleGroup.displayName} • ${exercise.repRangeLabel} • Rest ${
                            if (exercise.topSetRestSeconds != null) "${exercise.restSeconds}–${exercise.topSetRestSeconds}s"
                            else "${exercise.restSeconds}s"
                        } • Tap for history"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (style.isColorOsFluid) Color(0xFF8A8A8E) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (item.hasFillableLastWeekSets) {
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
                            .background(if (isDark) Color(0xFF252830) else Color(0xFFF2F2F4))
                            .colorOsElasticPress(onClick = { showCue = !showCue }),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Setup Cue",
                            tint = when {
                                showCue -> Color(0xFF007AFF)
                                isDark -> Color(0xFF9A9FA8)
                                else -> Color(0xFF666666)
                            },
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

        // Collapsible setup cue
        AnimatedVisibility(visible = showCue) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(10.dp)
            ) {
                Text(
                    text = "Setup Cue: ${exercise.setupCue}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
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
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Spacer(Modifier.height(8.dp))

        // Set Rows
        Column(verticalArrangement = Arrangement.spacedBy(if (style.isColorOsFluid) 10.dp else 8.dp)) {
            item.sets.forEach { setRow ->
                SetInputRow(
                    row = setRow,
                    isRowFocused = focusedSetNumber == setRow.setNumber,
                    onFocusRow = { focused ->
                        if (focused) {
                            focusedSetNumber = setRow.setNumber
                        } else if (focusedSetNumber == setRow.setNumber) {
                            // Keep bar visible while switching between kg/reps/rir fields in the same row
                        }
                    },
                    onToggleStepperBar = {
                        focusedSetNumber = if (focusedSetNumber == setRow.setNumber) null else setRow.setNumber
                    },
                    onUpdate = { weight, reps, rir, completed, triggerTimer ->
                        onUpdateSet(setRow.setNumber, weight, reps, rir, completed, triggerTimer)
                    }
                )
            }
        }
    }
}

@Composable
private fun SetInputRow(
    row: TodaySetUiRow,
    isRowFocused: Boolean,
    onFocusRow: (Boolean) -> Unit,
    onToggleStepperBar: () -> Unit,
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
        row.suggestedBackOffKg != null -> "${TrainingCalculators.formatWeight(row.suggestedBackOffKg)} kg"
        row.suggestedDeloadKg != null -> "~${TrainingCalculators.formatWeight(row.suggestedDeloadKg)} kg"
        else -> "kg"
    }

    val stepWeightBy: (Double) -> Unit = { delta ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val seed = weightText.toDoubleOrNull() ?: row.suggestedBackOffKg ?: row.previousWeekWeightKg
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
        val seed = repsText.toIntOrNull() ?: row.previousWeekReps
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
                    color = if (row.isTopSet) semantics.topSetAmber else MaterialTheme.colorScheme.onSurfaceVariant,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (style.isColorOsFluid) {
            // Native ColorOS borderless soft-grey pill inputs + circular check button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ColorOsBorderlessNumberField(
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
                    onFocusChange = onFocusRow,
                    modifier = Modifier.weight(1.25f)
                )
                ColorOsBorderlessNumberField(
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
                    placeholder = "Reps",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    onFocusChange = onFocusRow,
                    modifier = Modifier.weight(1f)
                )
                ColorOsBorderlessNumberField(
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
                    onFocusChange = onFocusRow,
                    modifier = Modifier.weight(0.85f)
                )
                ColorOsAdaptiveSetCheck(
                    checked = row.isCompleted,
                    onCheckedChange = { checked ->
                        haptics.performHapticFeedback(
                            if (checked) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                        )
                        onUpdate(
                            weightText.toDoubleOrNull(),
                            repsText.toIntOrNull(),
                            rirText.toDoubleOrNull(),
                            checked,
                            checked
                        )
                    }
                )
            }

            // Calm, scannable card: compact segmented quick-stepper bar appears cleanly for the focused set row
            AnimatedVisibility(visible = isRowFocused) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SegmentedStepItem(
                        label = "-2.5 kg",
                        onClick = { stepWeightBy(-2.5) },
                        modifier = Modifier.weight(1f)
                    )
                    SegmentedStepItem(
                        label = "+2.5 kg",
                        onClick = { stepWeightBy(2.5) },
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(16.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                    SegmentedStepItem(
                        label = "-1 rep",
                        onClick = { stepRepsBy(-1) },
                        modifier = Modifier.weight(0.9f)
                    )
                    SegmentedStepItem(
                        label = "+1 rep",
                        onClick = { stepRepsBy(1) },
                        modifier = Modifier.weight(0.9f)
                    )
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
                    placeholder = { Text("Reps", style = MaterialTheme.typography.bodySmall) },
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
                ColorOsAdaptiveSetCheck(
                    checked = row.isCompleted,
                    onCheckedChange = { checked ->
                        haptics.performHapticFeedback(
                            if (checked) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                        )
                        onUpdate(
                            weightText.toDoubleOrNull(),
                            repsText.toIntOrNull(),
                            rirText.toDoubleOrNull(),
                            checked,
                            checked
                        )
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickStepperPill(
                    label = "-2.5 kg",
                    onClick = { stepWeightBy(-2.5) },
                    modifier = Modifier.weight(1f)
                )
                QuickStepperPill(
                    label = "+2.5 kg",
                    onClick = { stepWeightBy(2.5) },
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
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(10.dp))
            .colorOsElasticPress(onClick = onClick),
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
private fun QuickStepperPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current
    val shape = if (style.isColorOsFluid) CircleShape else RoundedCornerShape(style.chipCornerRadius)
    Box(
        modifier = modifier
            .height(if (style.isColorOsFluid) 34.dp else 30.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .then(
                if (style.isColorOsFluid) {
                    Modifier.border(0.9.dp, contourGlowBrush(isDark = isDark), shape)
                } else {
                    Modifier.border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                }
            )
            .colorOsElasticPress(onClick = onClick),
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
            Checkbox(
                checked = treadmillDone,
                onCheckedChange = { onChange(it, couchStretchDone) }
            )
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
            Checkbox(
                checked = couchStretchDone,
                onCheckedChange = { onChange(treadmillDone, it) }
            )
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
            Checkbox(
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
                ColorOsAdaptiveSwitch(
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseHistoryBottomSheet(
    state: ExerciseHistorySheetState,
    onDismiss: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current
    val sheetShape = RoundedCornerShape(
        topStart = if (style.isColorOsFluid) 28.dp else 20.dp,
        topEnd = if (style.isColorOsFluid) 28.dp else 20.dp
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = sheetShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (style.isColorOsFluid) {
                        Modifier.border(1.dp, contourGlowBrush(isDark = isDark), sheetShape)
                    } else {
                        Modifier
                    }
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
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
