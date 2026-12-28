package com.martin.fitness.ui.screens.cardio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.martin.fitness.data.local.CardioPlyoLogEntity
import com.martin.fitness.domain.CardioSessionType
import com.martin.fitness.domain.DefaultProgramSeed
import com.martin.fitness.domain.LandingSymmetry
import com.martin.fitness.domain.PlyoContactStatus
import com.martin.fitness.domain.TendonStatus
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.ui.LocalColorOsHeaderController
import com.martin.fitness.ui.components.MartinCard
import com.martin.fitness.ui.components.SemanticBadge
import com.martin.fitness.ui.components.WeekWaveBanner
import com.martin.fitness.ui.components.adaptiveBottomContentPadding
import com.martin.fitness.ui.components.adaptiveTopContentPadding
import com.martin.fitness.ui.theme.ColorOsAdaptiveSetCheck
import com.martin.fitness.ui.theme.ColorOsAdaptiveSwitch
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalHazeState
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.LocalSemanticColors
import com.martin.fitness.ui.theme.colorOsElasticPress
import dev.chrisbanes.haze.hazeSource

@Composable
fun CardioPlyoScreen(
    activeWeekForHeader: Int = 1,
    onOpenWeekPicker: () -> Unit = {},
    viewModel: CardioPlyoViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current
    val hazeState = LocalHazeState.current
    val headerController = LocalColorOsHeaderController.current
    val listState = rememberLazyListState()
    val waveSpec = TrainingCalculators.weekWaveSpec(state.activeWeek.takeIf { it > 0 } ?: activeWeekForHeader)

    val scrolledPastTitle by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 70
        }
    }
    LaunchedEffect(scrolledPastTitle, style.isColorOsFluid) {
        if (style.isColorOsFluid) {
            headerController?.update(scrolledPastTitle, "Cardio & Plyo")
        }
    }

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
        if (style.isColorOsFluid) {
            item(key = "coloros_cardio_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenWeekPicker)
                        .padding(top = 4.dp, bottom = 2.dp)
                ) {
                    Text(
                        text = "Cardio & Plyo",
                        fontSize = 32.sp,
                        lineHeight = 38.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.5).sp,
                        color = if (isDark) Color(0xFFF5F5F7) else Color(0xFF191919)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Week ${waveSpec.weekNumber} of 7 · ${waveSpec.rirTarget} · ${waveSpec.phaseTitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF8A8A8E)
                    )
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
                    Text("Monday — Optional Sprints", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = template?.protocol.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            ColorOsAdaptiveSetCheck(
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            modalities.forEach { mod ->
                FilterChip(
                    selected = entry.modality == mod,
                    onClick = { onUpdate(entry.copy(modality = mod)) },
                    label = { Text(mod) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = intervalsText,
                onValueChange = {
                    intervalsText = it
                    onUpdate(entry.copy(sprintIntervals = it))
                },
                label = { Text("Intervals") },
                placeholder = { Text("6–8×10–15s") },
                singleLine = true,
                modifier = Modifier.weight(1.4f)
            )
            OutlinedTextField(
                value = durationText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() }
                    durationText = clean
                    onUpdate(entry.copy(durationMinutes = clean.toIntOrNull()))
                },
                label = { Text("Total Min") },
                singleLine = true,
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
                    Text("Wednesday — Block A Plyo Primer", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = template?.protocol.orEmpty(),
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
            OutlinedTextField(
                value = dropText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() }
                    dropText = clean
                    onUpdate(entry.copy(dropHeightCm = clean.toIntOrNull()))
                },
                label = { Text("Drop cm") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = boxText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() }
                    boxText = clean
                    onUpdate(entry.copy(targetBoxCm = clean.toIntOrNull()))
                },
                label = { Text("Box cm") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = setsText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() }
                    setsText = clean
                    onUpdate(entry.copy(plyoSets = clean.toIntOrNull()))
                },
                label = { Text("Sets") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(0.8f)
            )
            OutlinedTextField(
                value = repsText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() }
                    repsText = clean
                    onUpdate(entry.copy(plyoReps = clean.toIntOrNull()))
                },
                label = { Text("Reps") },
                singleLine = true,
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
            style = MaterialTheme.typography.labelLarge
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LandingSymmetry.entries.forEach { symmetry ->
                val selected = entry.landingSymmetry == symmetry
                val (bg, fg, border) = when {
                    selected && symmetry == LandingSymmetry.TA_DAM_STOP -> Triple(
                        semantics.sprintRose,
                        Color.White,
                        semantics.sprintRose
                    )
                    selected && symmetry == LandingSymmetry.SLIGHT_DRIFT -> Triple(
                        semantics.topSetAmberContainer,
                        semantics.topSetAmberOnContainer,
                        semantics.topSetAmber
                    )
                    selected -> Triple(
                        semantics.optimalGreenContainer,
                        semantics.optimalGreenOnContainer,
                        semantics.optimalGreen
                    )
                    else -> Triple(
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.onSurfaceVariant,
                        MaterialTheme.colorScheme.outlineVariant
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bg)
                        .border(if (selected) 1.5.dp else 1.dp, border, RoundedCornerShape(10.dp))
                        .colorOsElasticPress(
                            glowColor = if (symmetry == LandingSymmetry.TA_DAM_STOP) semantics.sprintRose else MaterialTheme.colorScheme.primary,
                            onClick = {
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
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = symmetry.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = fg,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Tendon status selector
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Achilles & Patellar Tendon Status",
            style = MaterialTheme.typography.labelLarge
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TendonStatus.entries.forEach { tendon ->
                FilterChip(
                    selected = entry.tendonStatus == tendon,
                    onClick = { onUpdate(entry.copy(tendonStatus = tendon)) },
                    label = { Text(tendon.displayName) }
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = semantics.zone2Cyan)
                Column {
                    Text("$dayName — $sessionLabel", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Target: 25–30 min @ 120–135 bpm, strict nasal breathing",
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

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = durationText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() }
                    durationText = clean
                    onUpdate(entry.copy(durationMinutes = clean.toIntOrNull()))
                },
                label = { Text("Duration (min)") },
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
                label = { Text("Avg HR (bpm)") },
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
                label = { Text("Watts / Res") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Strict Nasal Breathing", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Keeps intensity true aerobic Zone 2 without cortisol creep",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ColorOsAdaptiveSwitch(
                checked = entry.strictNasal,
                onCheckedChange = { onUpdate(entry.copy(strictNasal = it)) }
            )
        }

        Spacer(Modifier.height(8.dp))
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
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Leg Fatigue (1 = Fresh, 5 = Heavy)",
            style = MaterialTheme.typography.labelLarge
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (level in 1..5) {
                FilterChip(
                    selected = selected == level,
                    onClick = { onSelect(level) },
                    label = { Text("$level") }
                )
            }
        }
    }
}
