package com.martin.fitness.ui.screens.plan

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.martin.fitness.data.local.ExercisePlanEntity
import com.martin.fitness.domain.DefaultProgramSeed
import com.martin.fitness.domain.MuscleGroup
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.domain.WorkoutSessionPhase
import com.martin.fitness.ui.components.AdaptiveDialog
import com.martin.fitness.ui.components.AdaptiveSwitch
import com.martin.fitness.ui.components.AdaptiveTabScaffold
import com.martin.fitness.ui.components.ColorOsContourStyle
import com.martin.fitness.ui.components.ColorOsMotionMode
import com.martin.fitness.ui.components.LabeledPillField
import com.martin.fitness.ui.components.MartinCard
import com.martin.fitness.ui.components.SemanticBadge
import com.martin.fitness.ui.components.colorOsInteractiveSurface
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.LocalSemanticColors
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import dev.irisui.inputs.IrisTextField
import dev.irisui.navigation.IrisChip

@Composable
fun PlanCuesScreen(
    activeWeekForHeader: Int = 1,
    selectedDayOfWeek: Int = 1,
    onSelectDayForToday: (Int) -> Unit = {},
    onOpenWeekPicker: () -> Unit = {},
    viewModel: PlanCuesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val style = LocalAppStyle.current
    val listState = rememberLazyListState()
    val semantics = LocalSemanticColors.current
    val activeWeek = state.mesocycle?.activeWeek ?: activeWeekForHeader
    val waveSpec = TrainingCalculators.weekWaveSpec(activeWeek)

    var selectedDayFilter by remember { mutableStateOf(0) } // 0 = All
    var editingExercise by remember { mutableStateOf<ExercisePlanEntity?>(null) }
    var lastEditingExercise by remember { mutableStateOf<ExercisePlanEntity?>(null) }
    if (editingExercise != null) {
        lastEditingExercise = editingExercise
    }

    val filteredExercises = remember(state.exercises, selectedDayFilter) {
        if (selectedDayFilter == 0) state.exercises
        else state.exercises.filter { it.dayOfWeek == selectedDayFilter }
    }

    AdaptiveTabScaffold(
        title = "Plan & Schedule",
        subtitle = "Week ${waveSpec.weekNumber} of 7 · ${waveSpec.rirTarget} · ${waveSpec.phaseTitle}",
        listState = listState
    ) { scaffoldPadding, largeTitle ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = scaffoldPadding,
            verticalArrangement = Arrangement.spacedBy(style.sectionSpacing)
        ) {
            if (largeTitle != null) {
                item(key = "iris_plan_header") {
                    Box(modifier = Modifier.clickable(onClick = onOpenWeekPicker)) {
                        largeTitle()
                    }
                }
            }

            if (state.statusMessage != null) {
                item(key = "plan_status_banner") {
                    MartinCard(
                        containerColor = semantics.optimalGreenContainer,
                        borderColor = semantics.optimalGreen
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.statusMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = semantics.optimalGreenOnContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = viewModel::clearStatusMessage) {
                                Text("OK", color = semantics.optimalGreenOnContainer)
                            }
                        }
                    }
                }
            }

            // Section 1: Week X 7-Day Schedule Hub
            item(key = "schedule_header") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Week $activeWeek Schedule",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap any day to open it directly in Today.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(state.weekSchedule, key = { "sched_${it.dayOfWeek}" }) { dayUi ->
                PlanDayScheduleCard(
                    day = dayUi,
                    isSelectedDay = dayUi.dayOfWeek == selectedDayOfWeek,
                    onClick = { onSelectDayForToday(dayUi.dayOfWeek) }
                )
            }

            // Section 2: 7-Week Mesocycle Wave Overview
            item(key = "wave_overview") {
                MesocycleWaveOverviewCard(
                    activeWeek = activeWeek,
                    onSelectWeek = viewModel::selectWeek
                )
            }

            // Section 3: Biomechanical Setup Cues & Exercise Editor
            item(key = "cues_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Biomechanical Setup Cues & Editor",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap any exercise for setup cues, or tap edit to customize sets or swap exercises.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (style.isColorOsFluid) {
                            IrisChip(
                                text = "All (${state.exercises.sumOf { it.setsCount }})",
                                selected = selectedDayFilter == 0,
                                onClick = { selectedDayFilter = 0 }
                            )
                            listOf(1, 2, 3, 5, 6).forEach { day ->
                                val meta = DefaultProgramSeed.dayMeta(day)
                                IrisChip(
                                    text = "${meta.shortLabel} · ${meta.splitTitle}",
                                    selected = selectedDayFilter == day,
                                    onClick = { selectedDayFilter = day }
                                )
                            }
                        } else {
                            FilterChip(
                                selected = selectedDayFilter == 0,
                                onClick = { selectedDayFilter = 0 },
                                label = { Text("All (${state.exercises.sumOf { it.setsCount }} sets)") }
                            )
                            listOf(1, 2, 3, 5, 6).forEach { day ->
                                val meta = DefaultProgramSeed.dayMeta(day)
                                FilterChip(
                                    selected = selectedDayFilter == day,
                                    onClick = { selectedDayFilter = day },
                                    label = { Text("${meta.shortLabel} ${meta.splitTitle}") }
                                )
                            }
                        }
                    }
                }
            }

            items(filteredExercises, key = { "plan_${it.id}" }) { exercise ->
                ExerciseCueCard(
                    exercise = exercise,
                    onEditClick = { editingExercise = exercise }
                )
            }
        }
    }

    EditSwapExerciseDialog(
        visible = editingExercise != null,
        exercise = editingExercise ?: lastEditingExercise,
        onDismiss = { editingExercise = null },
        onSave = { updated ->
            viewModel.updateExercise(updated)
            editingExercise = null
        }
    )
}

@Composable
private fun PlanDayScheduleCard(
    day: PlanDayScheduleUi,
    isSelectedDay: Boolean,
    onClick: () -> Unit
) {
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current
    val semantics = LocalSemanticColors.current
    val emerald = Color(0xFF22C55E)

    val isDone = !day.isRestDay && (day.sessionPhase == WorkoutSessionPhase.COMPLETED || (day.totalSets > 0 && day.completedSets >= day.totalSets))
    val isActive = !day.isRestDay && day.sessionPhase == WorkoutSessionPhase.ACTIVE && !isDone

    val containerBg = when {
        isDone && style.isColorOsFluid -> emerald.copy(alpha = if (isDark) 0.22f else 0.13f)
        isDone -> semantics.optimalGreenContainer.copy(alpha = 0.45f)
        else -> Color.Unspecified
    }
    val irisAccentBorder = if (isDone) emerald.copy(alpha = if (isDark) 0.45f else 0.32f) else Color.Unspecified

    MartinCard(
        containerColor = containerBg,
        irisAccentBorderColor = irisAccentBorder,
        borderColor = when {
            isDone -> emerald.copy(alpha = 0.65f)
            isSelectedDay -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${day.fullDayName} · ${day.splitTitle}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (day.isCalendarToday) {
                        SemanticBadge(
                            text = "Today",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Text(
                    text = day.muscleFocusSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when {
                    day.isRestDay -> {
                        SemanticBadge(
                            text = if (day.zone2Completed) "Z2 · Done" else "Rest Day",
                            containerColor = if (day.zone2Completed) semantics.optimalGreenContainer else semantics.zone2CyanContainer,
                            contentColor = if (day.zone2Completed) semantics.optimalGreenOnContainer else semantics.zone2CyanOnContainer
                        )
                    }
                    isDone -> {
                        SemanticBadge(
                            text = "${day.completedSets}/${day.totalSets} · Done",
                            containerColor = semantics.optimalGreenContainer,
                            contentColor = semantics.optimalGreenOnContainer
                        )
                    }
                    isActive -> {
                        SemanticBadge(
                            text = "${day.completedSets}/${day.totalSets} · Active",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            leadingDotColor = MaterialTheme.colorScheme.primary
                        )
                    }
                    else -> {
                        SemanticBadge(
                            text = "${day.completedSets}/${day.totalSets} sets",
                            containerColor = if (style.isColorOsFluid) IrisTheme.colors.field else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open ${day.fullDayName}",
                    tint = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun MesocycleWaveOverviewCard(
    activeWeek: Int,
    onSelectWeek: (Int) -> Unit
) {
    val style = LocalAppStyle.current
    val semantics = LocalSemanticColors.current
    val currentSpec = TrainingCalculators.weekWaveSpec(activeWeek)

    MartinCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "7-Week Mesocycle Wave",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = currentSpec.guidance,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            SemanticBadge(
                text = "W$activeWeek · ${currentSpec.rirTarget}",
                containerColor = if (currentSpec.isDeload) semantics.zone2CyanContainer else MaterialTheme.colorScheme.primaryContainer,
                contentColor = if (currentSpec.isDeload) semantics.zone2CyanOnContainer else MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (week in 1..7) {
                val spec = TrainingCalculators.weekWaveSpec(week)
                val selected = week == activeWeek
                val rowShape = if (style.isColorOsFluid) IrisTheme.shapes.small else RoundedCornerShape(12.dp)
                val rowBg = when {
                    selected && style.isColorOsFluid -> IrisTheme.colors.accent.copy(alpha = 0.16f)
                    selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    style.isColorOsFluid -> IrisTheme.colors.field
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .colorOsInteractiveSurface(
                            shape = rowShape,
                            backgroundColor = rowBg,
                            contourStyle = if (selected) ColorOsContourStyle.ACCENT_PRIMARY else ColorOsContourStyle.RECESSED_PILL,
                            motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                            haptic = IrisHaptic.Selection,
                            withGlow = true,
                            onClick = { onSelectWeek(week) }
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "W$week · ${spec.phaseTitle}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = buildString {
                            append(spec.rirTarget)
                            if (spec.partialsActive) append(" · Partials")
                            if (spec.isDeload) append(" · -15% / -40% sets")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseCueCard(
    exercise: ExercisePlanEntity,
    onEditClick: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    var expanded by remember(exercise.id) { mutableStateOf(false) }
    val dayMeta = DefaultProgramSeed.dayMeta(exercise.dayOfWeek)

    MartinCard(
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${if (exercise.isTopSetAnchor) "★ " else ""}${exercise.name}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${dayMeta.shortLabel} ${dayMeta.splitTitle} • ${exercise.muscleGroup.displayName} • ${exercise.setsCount} sets (${exercise.repRangeLabel})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onEditClick) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit or Swap Exercise")
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = "Toggle Setup Cue",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(10.dp)
                ) {
                    Text(
                        text = exercise.setupCue,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (exercise.isTopSetAnchor) {
                        SemanticBadge(
                            text = "★ Anchor",
                            containerColor = semantics.topSetAmberContainer,
                            contentColor = semantics.topSetAmberOnContainer
                        )
                    }
                    if (exercise.isLengthenedPartialsEligible) {
                        SemanticBadge(
                            text = "Partials W5–6",
                            containerColor = semantics.plyoVioletContainer,
                            contentColor = semantics.plyoVioletOnContainer
                        )
                    }
                    SemanticBadge(
                        text = "Rest ${exercise.restSeconds}s",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun EditSwapExerciseDialog(
    visible: Boolean,
    exercise: ExercisePlanEntity?,
    onDismiss: () -> Unit,
    onSave: (ExercisePlanEntity) -> Unit
) {
    if (exercise == null) return
    var name by remember(exercise.id) { mutableStateOf(exercise.name) }
    var setsText by remember(exercise.id) { mutableStateOf(exercise.setsCount.toString()) }
    var repRange by remember(exercise.id) { mutableStateOf(exercise.repRangeLabel) }
    var restText by remember(exercise.id) { mutableStateOf(exercise.restSeconds.toString()) }
    var cue by remember(exercise.id) { mutableStateOf(exercise.setupCue) }
    var muscle by remember(exercise.id) { mutableStateOf(exercise.muscleGroup) }
    var isAnchor by remember(exercise.id) { mutableStateOf(exercise.isTopSetAnchor) }
    var isPartials by remember(exercise.id) { mutableStateOf(exercise.isLengthenedPartialsEligible) }
    val alternatives = remember(exercise) { exercise.swapAlternativesList() }

    AdaptiveDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = "Edit / Swap Exercise",
        confirmText = "Save",
        onConfirm = {
            val sets = (setsText.toIntOrNull() ?: exercise.setsCount).coerceIn(1, 10)
            val rest = (restText.toIntOrNull() ?: exercise.restSeconds).coerceIn(0, 600)
            onSave(
                exercise.copy(
                    name = name.trim().ifEmpty { exercise.name },
                    setsCount = sets,
                    repRangeLabel = repRange.trim().ifEmpty { exercise.repRangeLabel },
                    restSeconds = rest,
                    muscleGroup = muscle,
                    isTopSetAnchor = isAnchor,
                    isLengthenedPartialsEligible = isPartials,
                    setupCue = cue.trim().ifEmpty { exercise.setupCue }
                )
            )
        },
        content = {
            val style = LocalAppStyle.current
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (alternatives.isNotEmpty()) {
                    Text("1-Tap Machine / Cable Swaps", style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        alternatives.forEach { alt ->
                            if (style.isColorOsFluid) {
                                IrisChip(
                                    text = alt,
                                    selected = name == alt,
                                    onClick = { name = alt }
                                )
                            } else {
                                FilterChip(
                                    selected = name == alt,
                                    onClick = { name = alt },
                                    label = { Text(alt) }
                                )
                            }
                        }
                    }
                }

                if (style.isColorOsFluid) {
                    LabeledPillField(
                        label = "Exercise Name",
                        value = name,
                        onValueChange = { name = it },
                        textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LabeledPillField(
                            label = "Sets",
                            value = setsText,
                            onValueChange = { setsText = it.filter { c -> c.isDigit() } },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        LabeledPillField(
                            label = "Rest (s)",
                            value = restText,
                            onValueChange = { restText = it.filter { c -> c.isDigit() } },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    LabeledPillField(
                        label = "Rep Range",
                        value = repRange,
                        onValueChange = { repRange = it },
                        textAlign = androidx.compose.ui.text.style.TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Exercise Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = setsText,
                            onValueChange = { setsText = it.filter { c -> c.isDigit() } },
                            label = { Text("Sets") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = restText,
                            onValueChange = { restText = it.filter { c -> c.isDigit() } },
                            label = { Text("Rest (s)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = repRange,
                        onValueChange = { repRange = it },
                        label = { Text("Rep Range") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text("Muscle Group", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MuscleGroup.entries.forEach { group ->
                        if (style.isColorOsFluid) {
                            IrisChip(
                                text = group.displayName,
                                selected = muscle == group,
                                onClick = { muscle = group }
                            )
                        } else {
                            FilterChip(
                                selected = muscle == group,
                                onClick = { muscle = group },
                                label = { Text(group.displayName) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "★ Top-Set Anchor (-15% Back-Off)",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    AdaptiveSwitch(checked = isAnchor, onCheckedChange = { isAnchor = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Lengthened Partials (W5–6)",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    AdaptiveSwitch(checked = isPartials, onCheckedChange = { isPartials = it })
                }

                if (style.isColorOsFluid) {
                    IrisTextField(
                        value = cue,
                        onValueChange = { cue = it },
                        label = "Biomechanical Setup Cue",
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = cue,
                        onValueChange = { cue = it },
                        label = { Text("Biomechanical Setup Cue") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    )
}
