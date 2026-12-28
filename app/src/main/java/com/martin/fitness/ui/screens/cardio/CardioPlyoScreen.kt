package com.martin.fitness.ui.screens.cardio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.martin.fitness.data.local.CardioPlyoLogEntity
import com.martin.fitness.domain.CardioSessionType
import com.martin.fitness.domain.DefaultProgramSeed
import com.martin.fitness.domain.LandingSymmetry
import com.martin.fitness.domain.PlyoContactStatus
import com.martin.fitness.domain.TendonStatus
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
import dev.irisui.navigation.IrisChip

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
            modifier = Modifier.fillMaxSize(),
            contentPadding = scaffoldPadding,
            verticalArrangement = Arrangement.spacedBy(style.sectionSpacing)
        ) {
            if (largeTitle != null) {
                item(key = "iris_cardio_header") {
                    Box(modifier = Modifier.clickable(onClick = onOpenWeekPicker)) {
                        largeTitle()
                    }
                }
            } else {
                item(key = "cardio_week_banner") {
                    WeekWaveBanner(
                        activeWeek = state.activeWeek,
                        onSelectWeek = viewModel::selectWeek
                    )
                }
            }

            items(state.entries, key = { it.id }) { entry ->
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

            item(key = "cardio_bottom_clearance") {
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
    val template = DefaultProgramSeed.cardioTemplates.firstOrNull {
        it.sessionType == CardioSessionType.SPRINTS
    }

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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.AutoMirrored.Rounded.DirectionsRun, contentDescription = null, tint = semantics.sprintRose)
                Column {
                    Text(
                        text = "Monday — Optional Sprints",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = template?.protocol.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                text = "Week $activeWeek (${wave.phaseTitle}): Skip sprints per mesocycle wave",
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
            onSelect = { onUpdate(entry.copy(legFatigue = it)) }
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
    val haptics = LocalHapticFeedback.current
    val wave = TrainingCalculators.weekWaveSpec(activeWeek)
    val template = DefaultProgramSeed.cardioTemplates.firstOrNull {
        it.sessionType == CardioSessionType.PLYO_PRIMER
    }
    val contacts = TrainingCalculators.evaluatePlyoContacts(entry.plyoSets, entry.plyoReps)

    var dropText by remember(entry.id, entry.dropHeightCm) {
        mutableStateOf(entry.dropHeightCm?.toString() ?: "")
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
        borderColor = if (entry.landingSymmetry == LandingSymmetry.TA_DAM_STOP) {
            semantics.sprintRose
        } else {
            semantics.plyoViolet.copy(alpha = 0.7f)
        }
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
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = semantics.plyoViolet)
                Column {
                    Text(
                        text = "Wednesday — Block A Plyo Primer",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = template?.protocol.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                text = "Week $activeWeek (${wave.phaseTitle}): Skip shock plyometrics",
                containerColor = semantics.topSetAmberContainer,
                contentColor = semantics.topSetAmberOnContainer
            )
        } else if (wave.optionalReducedPlyo) {
            Spacer(Modifier.height(8.dp))
            SemanticBadge(
                text = "Week 6 Peak: Optional 2×3 crisp primer only",
                containerColor = semantics.plyoVioletContainer,
                contentColor = semantics.plyoVioletOnContainer
            )
        }

        // Prominent Red STOP Banner for ta-dam STOP
        if (entry.landingSymmetry == LandingSymmetry.TA_DAM_STOP) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(semantics.sprintRose)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = "Stop Plyo",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text(
                        text = "TERMINATE PLYO BLOCK IMMEDIATELY",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Asymmetric \"ta-dam\" double-landing detected. Stop jumping now to protect tendons & CNS, then proceed directly to Seated Leg Curl.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.95f)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabeledPillField(
                label = "Drop cm",
                value = dropText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() }
                    dropText = clean
                    onUpdate(entry.copy(dropHeightCm = clean.toIntOrNull()))
                },
                placeholder = "cm",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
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
                modifier = Modifier.weight(0.8f)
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
                modifier = Modifier.weight(0.8f)
            )
        }

        // Foot-contact counter & >20 amber / >25 red warning
        Spacer(Modifier.height(10.dp))
        val (contactBg, contactFg) = when (contacts.status) {
            PlyoContactStatus.DANGER_RED -> semantics.sprintRoseContainer to semantics.sprintRoseOnContainer
            PlyoContactStatus.WARNING_AMBER -> semantics.topSetAmberContainer to semantics.topSetAmberOnContainer
            PlyoContactStatus.SAFE -> semantics.optimalGreenContainer to semantics.optimalGreenOnContainer
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(contactBg)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Foot Contacts: ${contacts.totalContacts} / 20 target cap",
                style = MaterialTheme.typography.labelLarge,
                color = contactFg
            )
            if (contacts.warningMessage != null) {
                Text(
                    text = contacts.warningMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = contactFg
                )
            }
        }

        // Landing Symmetry selector
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Landing Symmetry Audit",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        AdaptiveSegmentedTabs(
            options = LandingSymmetry.entries.map { it.displayName },
            selectedIndex = LandingSymmetry.entries.indexOf(entry.landingSymmetry).coerceAtLeast(0),
            onSelectedChange = { idx ->
                val symmetry = LandingSymmetry.entries.getOrNull(idx) ?: return@AdaptiveSegmentedTabs
                haptics.performHapticFeedback(
                    if (symmetry == LandingSymmetry.TA_DAM_STOP) {
                        HapticFeedbackType.LongPress
                    } else {
                        HapticFeedbackType.TextHandleMove
                    }
                )
                onUpdate(entry.copy(landingSymmetry = symmetry))
            }
        )

        // Tendon status selector
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Achilles & Patellar Tendon Status",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        val isIris = LocalAppStyle.current.isColorOsFluid
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TendonStatus.entries.forEach { tendon ->
                val isSelected = entry.tendonStatus == tendon
                if (isIris) {
                    IrisChip(
                        text = tendon.displayName,
                        selected = isSelected,
                        onClick = { onUpdate(entry.copy(tendonStatus = tendon)) }
                    )
                } else {
                    SoftPillChoice(
                        label = tendon.displayName,
                        selected = isSelected,
                        onClick = { onUpdate(entry.copy(tendonStatus = tendon)) }
                    )
                }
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = semantics.zone2Cyan)
                Column {
                    Text(
                        text = "$dayName — $sessionLabel",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Target: 25–30 min @ 120–135 bpm, strict nasal breathing",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
            onSelect = { onUpdate(entry.copy(legFatigue = it)) }
        )
    }
}

@Composable
private fun LegFatigueSelector(
    selected: Int?,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Leg Fatigue (1 = Fresh, 5 = Heavy)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (level in 1..5) {
                SoftPillChoice(
                    label = "$level",
                    selected = selected == level,
                    onClick = { onSelect(level) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SoftPillChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isIris = LocalAppStyle.current.isColorOsFluid
    val shape = if (isIris) IrisTheme.shapes.pill else RoundedCornerShape(14.dp)
    val bg = when {
        selected && isIris -> IrisTheme.colors.accent
        selected -> MaterialTheme.colorScheme.primary
        isIris -> IrisTheme.colors.field
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val fg = when {
        selected && isIris -> IrisTheme.colors.onAccent
        selected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier = modifier
            .height(38.dp)
            .colorOsInteractiveSurface(
                shape = shape,
                backgroundColor = bg,
                contourStyle = if (selected) ColorOsContourStyle.ACCENT_PRIMARY else ColorOsContourStyle.RECESSED_PILL,
                motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                haptic = IrisHaptic.Selection,
                withGlow = true,
                onClick = onClick
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            maxLines = 1
        )
    }
}
