package com.martin.fitness.ui.screens.cardio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.martin.fitness.data.local.CardioPlyoLogEntity
import com.martin.fitness.domain.CardioSessionType
import com.martin.fitness.domain.DefaultProgramSeed
import com.martin.fitness.domain.LandingSymmetry
import com.martin.fitness.domain.PlyoContactStatus
import com.martin.fitness.domain.PlyoLandingFeel
import com.martin.fitness.domain.PlyoMode
import com.martin.fitness.domain.PlyoSimplifiedMapper
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.ui.components.AdaptiveSegmentedTabs
import com.martin.fitness.ui.components.AdaptiveSwitch
import com.martin.fitness.ui.components.AdaptiveTabScaffold
import com.martin.fitness.ui.components.ColorOsContourStyle
import com.martin.fitness.ui.components.ColorOsMotionMode
import com.martin.fitness.ui.components.LabeledPillField
import com.martin.fitness.ui.components.MartinCard
import com.martin.fitness.ui.components.SemanticBadge
import com.martin.fitness.ui.components.WeekWaveBanner
import com.martin.fitness.ui.components.colorOsInteractiveSurface
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalSemanticColors
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import dev.irisui.inputs.IrisSlider
import kotlin.math.roundToInt

@Composable
fun CardioPlyoScreen(
    activeWeekForHeader: Int = 1,
    onOpenWeekPicker: () -> Unit = {},
    viewModel: CardioPlyoViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val style = LocalAppStyle.current
    val listState = rememberLazyListState()
    val waveSpec = TrainingCalculators.weekWaveSpec(state.activeWeek.takeIf { it > 0 } ?: activeWeekForHeader)

    AdaptiveTabScaffold(
        title = "Cardio & Plyo",
        subtitle = "Week ${waveSpec.weekNumber} of 7 · ${waveSpec.rirTarget} · ${waveSpec.phaseTitle}",
        listState = listState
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
                item(key = "iris_cardio_header", contentType = "large_title") {
                    Box(modifier = Modifier.clickable(onClick = onOpenWeekPicker)) {
                        largeTitle()
                    }
                }
            } else {
                item(key = "cardio_week_banner", contentType = "week_banner") {
                    WeekWaveBanner(
                        activeWeek = state.activeWeek,
                        onSelectWeek = viewModel::selectWeek
                    )
                }
            }

            items(
                items = state.entries,
                key = { it.id },
                contentType = { it.sessionType.name }
            ) { entry ->
                when (entry.sessionType) {
                    CardioSessionType.SPRINTS -> SprintsLogCard(
                        entry = entry,
                        activeWeek = state.activeWeek,
                        onUpdate = viewModel::updateEntry
                    )
                    CardioSessionType.PLYO_PRIMER -> PlyoPrimerLogCard(
                        entry = entry,
                        activeWeek = state.activeWeek,
                        onUpdate = viewModel::updateEntry
                    )
                    CardioSessionType.ZONE2 -> Zone2LogCard(
                        entry = entry,
                        onUpdate = viewModel::updateEntry
                    )
                }
            }

            item(key = "cardio_bottom_clearance", contentType = "spacer") {
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SprintsLogCard(
    entry: CardioPlyoLogEntity,
    activeWeek: Int,
    onUpdate: (CardioPlyoLogEntity) -> Unit
) {
    val semantics = LocalSemanticColors.current
    val haptics = LocalHapticFeedback.current
    val wave = TrainingCalculators.weekWaveSpec(activeWeek)

    var intervalsText by remember(entry.id, entry.sprintIntervals) { mutableStateOf(entry.sprintIntervals) }
    var durationText by remember(entry.id, entry.durationMinutes) {
        mutableStateOf(entry.durationMinutes?.toString() ?: "")
    }
    val modalities = listOf("Spin / Assault Bike", "Uphill Sprints")

    MartinCard(borderColor = semantics.sprintRose.copy(alpha = 0.65f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                CardioIconTile(
                    icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                    tint = semantics.sprintRose
                )
                Column {
                    Text(
                        text = "Monday · Sprints",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "W2–W5 · Uphill or Spin Bike (full recovery)",
                        style = MaterialTheme.typography.bodySmall,
                        color = IrisTheme.colors.contentSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            AdaptiveSwitch(
                checked = entry.isCompleted,
                onCheckedChange = { checked ->
                    haptics.performHapticFeedback(
                        if (checked) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                    )
                    onUpdate(entry.copy(isCompleted = checked))
                }
            )
        }

        if (wave.skipSprints) {
            Spacer(Modifier.height(8.dp))
            SemanticBadge(
                text = "W$activeWeek ${wave.phaseTitle} · Skip sprints",
                containerColor = semantics.topSetAmberContainer,
                contentColor = semantics.topSetAmberOnContainer
            )
        }

        Spacer(Modifier.height(10.dp))
        AdaptiveSegmentedTabs(
            options = modalities,
            selectedIndex = modalities.indexOf(entry.modality).coerceAtLeast(0),
            onSelectedChange = { idx ->
                modalities.getOrNull(idx)?.let { mod -> onUpdate(entry.copy(modality = mod)) }
            }
        )

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabeledPillField(
                label = "Intervals",
                value = intervalsText,
                onValueChange = {
                    intervalsText = it
                    onUpdate(entry.copy(sprintIntervals = it))
                },
                placeholder = "6–8×10–15s",
                textAlign = TextAlign.Start,
                modifier = Modifier.weight(1.4f)
            )
            LabeledPillField(
                label = "Total Min",
                value = durationText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() }
                    durationText = clean
                    onUpdate(entry.copy(durationMinutes = clean.toIntOrNull()))
                },
                placeholder = "min",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))
        LegFatigueSelector(
            selected = entry.legFatigue,
            onSelect = { onUpdate(entry.copy(legFatigue = it)) },
            onClear = { onUpdate(entry.copy(legFatigue = null)) }
        )
    }
}

@Composable
private fun PlyoPrimerLogCard(
    entry: CardioPlyoLogEntity,
    activeWeek: Int,
    onUpdate: (CardioPlyoLogEntity) -> Unit
) {
    val semantics = LocalSemanticColors.current
    val style = LocalAppStyle.current
    val haptics = LocalHapticFeedback.current
    val wave = TrainingCalculators.weekWaveSpec(activeWeek)
    val contacts = TrainingCalculators.evaluatePlyoContacts(entry.plyoSets, entry.plyoReps)

    val currentMode = PlyoSimplifiedMapper.resolveMode(entry.modality, entry.dropHeightCm)
    val isDepthMode = currentMode == PlyoMode.DEPTH_TO_BOX
    val modeOptions = PlyoMode.entries.map { it.label }
    val modeIndex = PlyoMode.entries.indexOf(currentMode).coerceAtLeast(0)

    val currentFeel = PlyoSimplifiedMapper.resolveLandingFeel(entry.landingSymmetry, entry.tendonStatus)
    val landingFeelOptions = PlyoLandingFeel.entries.map { it.label }
    val landingFeelIndex = PlyoLandingFeel.entries.indexOf(currentFeel).coerceAtLeast(0)
    val isStopSelected = currentFeel == PlyoLandingFeel.STOP_SORE

    var dropText by remember(entry.id, entry.dropHeightCm) {
        mutableStateOf(entry.dropHeightCm?.takeIf { it > 0 }?.toString() ?: "")
    }
    var boxText by remember(entry.id, entry.targetBoxCm) {
        mutableStateOf(entry.targetBoxCm?.toString() ?: "")
    }
    var setsText by remember(entry.id, entry.plyoSets) {
        mutableStateOf(entry.plyoSets?.toString() ?: "")
    }
    var repsText by remember(entry.id, entry.plyoReps) {
        mutableStateOf(entry.plyoReps?.toString() ?: "")
    }

    MartinCard(
        borderColor = if (isStopSelected) {
            semantics.sprintRose
        } else {
            semantics.plyoViolet.copy(alpha = 0.7f)
        }
    ) {
        // Compact Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                CardioIconTile(
                    icon = Icons.Rounded.Bolt,
                    tint = semantics.plyoViolet
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Wednesday · Plyos",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Box Jump or Depth → Box",
                        style = MaterialTheme.typography.bodySmall,
                        color = IrisTheme.colors.contentSecondary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            AdaptiveSwitch(
                checked = entry.isCompleted,
                onCheckedChange = { onUpdate(entry.copy(isCompleted = it)) }
            )
        }

        if (wave.skipPlyo) {
            Spacer(Modifier.height(8.dp))
            SemanticBadge(
                text = "W$activeWeek ${wave.phaseTitle} · Skip plyos",
                containerColor = semantics.topSetAmberContainer,
                contentColor = semantics.topSetAmberOnContainer
            )
        } else if (wave.optionalReducedPlyo) {
            Spacer(Modifier.height(8.dp))
            SemanticBadge(
                text = "W6 Peak · Optional 2×3 crisp primer",
                containerColor = semantics.plyoVioletContainer,
                contentColor = semantics.plyoVioletOnContainer
            )
        }

        // Mode Switch: Box Jump vs Depth → Box
        Spacer(Modifier.height(10.dp))
        AdaptiveSegmentedTabs(
            options = modeOptions,
            selectedIndex = modeIndex,
            onSelectedChange = { idx ->
                val selectedMode = PlyoMode.entries.getOrNull(idx) ?: return@AdaptiveSegmentedTabs
                if (selectedMode == PlyoMode.BOX_JUMP) {
                    dropText = ""
                }
                onUpdate(
                    entry.copy(
                        modality = selectedMode.label,
                        dropHeightCm = PlyoSimplifiedMapper.dropHeightForMode(selectedMode, entry.dropHeightCm)
                    )
                )
            }
        )

        // Clean Numeric Pills (3 in Box Jump mode, 4 in Depth → Box mode)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isDepthMode) {
                LabeledPillField(
                    label = "Drop cm",
                    value = dropText,
                    onValueChange = { raw ->
                        val clean = raw.filter { it.isDigit() }
                        dropText = clean
                        onUpdate(entry.copy(modality = PlyoMode.DEPTH_TO_BOX.label, dropHeightCm = clean.toIntOrNull()))
                    },
                    placeholder = "cm",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            LabeledPillField(
                label = "Box cm",
                value = boxText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() }
                    boxText = clean
                    onUpdate(entry.copy(targetBoxCm = clean.toIntOrNull()))
                },
                placeholder = "cm",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            LabeledPillField(
                label = "Sets",
                value = setsText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() }
                    setsText = clean
                    onUpdate(entry.copy(plyoSets = clean.toIntOrNull()))
                },
                placeholder = "0",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(0.85f)
            )
            LabeledPillField(
                label = "Reps",
                value = repsText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() }
                    repsText = clean
                    onUpdate(entry.copy(plyoReps = clean.toIntOrNull()))
                },
                placeholder = "0",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(0.85f)
            )
        }

        // Compact inline Foot-Contacts status pill
        Spacer(Modifier.height(10.dp))
        val (contactBg, contactFg, contactDot) = when (contacts.status) {
            PlyoContactStatus.DANGER_RED -> Triple(
                semantics.sprintRoseContainer,
                semantics.sprintRoseOnContainer,
                semantics.sprintRose
            )
            PlyoContactStatus.WARNING_AMBER -> Triple(
                semantics.topSetAmberContainer,
                semantics.topSetAmberOnContainer,
                semantics.topSetAmber
            )
            PlyoContactStatus.SAFE -> Triple(
                semantics.optimalGreenContainer,
                semantics.optimalGreenOnContainer,
                semantics.optimalGreen
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SemanticBadge(
                text = "${contacts.totalContacts} / 20 contacts",
                containerColor = contactBg,
                contentColor = contactFg,
                leadingDotColor = contactDot
            )
            if (contacts.status != PlyoContactStatus.SAFE) {
                Text(
                    text = if (contacts.status == PlyoContactStatus.DANGER_RED) "Cap exceeded" else "Above 20 cap",
                    style = MaterialTheme.typography.labelSmall,
                    color = contactDot,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Single clean Landing & Feel status row
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Landing & Feel",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        AdaptiveSegmentedTabs(
            options = landingFeelOptions,
            selectedIndex = landingFeelIndex,
            onSelectedChange = { idx ->
                val feel = PlyoLandingFeel.entries.getOrNull(idx) ?: return@AdaptiveSegmentedTabs
                val (symmetry, tendon) = PlyoSimplifiedMapper.toDbFields(feel)
                haptics.performHapticFeedback(
                    if (feel == PlyoLandingFeel.STOP_SORE) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                )
                onUpdate(entry.copy(landingSymmetry = symmetry, tendonStatus = tendon))
            }
        )

        // Compact 1-line warning pill only when Stop / Sore is active
        if (isStopSelected) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(IrisTheme.shapes.pill)
                    .background(semantics.sprintRose)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = "Stop Plyo",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Stop jumping — move to Seated Leg Curl",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun Zone2LogCard(
    entry: CardioPlyoLogEntity,
    onUpdate: (CardioPlyoLogEntity) -> Unit
) {
    val semantics = LocalSemanticColors.current
    val dayName = DefaultProgramSeed.dayMeta(entry.dayOfWeek).fullDayName
    val sessionLabel = if (entry.dayOfWeek == 4) "Zone 2 #1 — Spin Bike" else "Zone 2 #2 — Spin / Brisk Walk"

    var durationText by remember(entry.id, entry.durationMinutes) {
        mutableStateOf(entry.durationMinutes?.toString() ?: "")
    }
    var hrText by remember(entry.id, entry.avgHrBpm) {
        mutableStateOf(entry.avgHrBpm?.toString() ?: "")
    }
    var wattsText by remember(entry.id, entry.wattsOrResistance) {
        mutableStateOf(entry.wattsOrResistance)
    }

    MartinCard(borderColor = semantics.zone2Cyan.copy(alpha = 0.65f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                CardioIconTile(
                    icon = Icons.Rounded.Favorite,
                    tint = semantics.zone2Cyan
                )
                Column {
                    Text(
                        text = "$dayName — $sessionLabel",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Target: 25–30 min @ 120–135 bpm, strict nasal breathing",
                        style = MaterialTheme.typography.bodySmall,
                        color = IrisTheme.colors.contentSecondary
                    )
                }
            }
            AdaptiveSwitch(
                checked = entry.isCompleted,
                onCheckedChange = { onUpdate(entry.copy(isCompleted = it)) }
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabeledPillField(
                label = "Duration (min)",
                value = durationText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() }
                    durationText = clean
                    onUpdate(entry.copy(durationMinutes = clean.toIntOrNull()))
                },
                placeholder = "min",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            LabeledPillField(
                label = "Avg HR (bpm)",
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
                label = "Watts / Res",
                value = wattsText,
                onValueChange = { raw ->
                    wattsText = raw
                    onUpdate(entry.copy(wattsOrResistance = raw))
                },
                placeholder = "W / Lv",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Strict Nasal Breathing",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Keeps intensity true aerobic Zone 2 without cortisol creep",
                    style = MaterialTheme.typography.bodySmall,
                    color = IrisTheme.colors.contentSecondary
                )
            }
            AdaptiveSwitch(
                checked = entry.strictNasal,
                onCheckedChange = { onUpdate(entry.copy(strictNasal = it)) }
            )
        }

        Spacer(Modifier.height(10.dp))
        LegFatigueSelector(
            selected = entry.legFatigue,
            onSelect = { onUpdate(entry.copy(legFatigue = it)) },
            onClear = { onUpdate(entry.copy(legFatigue = null)) }
        )
    }
}

@Composable
private fun CardioIconTile(
    icon: ImageVector,
    tint: Color
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun LegFatigueSelector(
    selected: Int?,
    onSelect: (Int) -> Unit,
    onClear: () -> Unit
) {
    val colors = IrisTheme.colors
    var sliderValue by remember(selected) {
        mutableFloatStateOf((selected ?: 1).coerceIn(1, 5).toFloat())
    }
    var isAdjusting by remember(selected) { mutableStateOf(false) }
    val displayLevel = if (isAdjusting) sliderValue.roundToInt().coerceIn(1, 5) else selected
    val levelLabel = when (displayLevel) {
        1 -> "1 / 5 · Fresh"
        2 -> "2 / 5 · Light"
        3 -> "3 / 5 · Moderate"
        4 -> "4 / 5 · Tired"
        5 -> "5 / 5 · Heavy"
        else -> "Not set"
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Leg Fatigue",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.content
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = levelLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (displayLevel != null) colors.accentText else colors.contentSecondary,
                    maxLines = 1,
                    softWrap = false
                )
                if (selected != null) {
                    Box(
                        modifier = Modifier
                            .colorOsInteractiveSurface(
                                shape = IrisTheme.shapes.pill,
                                backgroundColor = colors.field,
                                contourStyle = ColorOsContourStyle.RECESSED_PILL,
                                motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                haptic = IrisHaptic.Tap,
                                withGlow = true,
                                onClick = onClear
                            )
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.contentSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        IrisSlider(
            value = sliderValue,
            onValueChange = { raw ->
                isAdjusting = true
                sliderValue = raw.roundToInt().coerceIn(1, 5).toFloat()
            },
            onValueChangeFinished = {
                // Commits once on release (only when gesture actually committed, never on cancelled vertical scroll)
                val snapped = sliderValue.roundToInt().coerceIn(1, 5)
                isAdjusting = false
                if (selected != snapped) {
                    onSelect(snapped)
                }
            },
            valueRange = 1f..5f,
            steps = 3,
            showMarks = true,
            hapticFeedback = true,
            activeTrackColor = if (displayLevel != null) colors.accent else colors.contentTertiary.copy(alpha = 0.45f)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "1 · Fresh",
                style = MaterialTheme.typography.labelSmall,
                color = colors.contentSecondary
            )
            Text(
                text = "5 · Heavy",
                style = MaterialTheme.typography.labelSmall,
                color = colors.contentSecondary
            )
        }
    }
}
