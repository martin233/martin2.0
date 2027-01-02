package com.martin.fitness.ui.screens.prs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.martin.fitness.data.local.BodyRecoveryLogEntity
import com.martin.fitness.data.local.BodyweightLogEntity
import com.martin.fitness.domain.MuscleVolumeAuditItem
import com.martin.fitness.domain.RelativeStrengthCalculator
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.domain.VolumeStatus
import com.martin.fitness.ui.components.AdaptiveProgressBar
import com.martin.fitness.ui.components.AdaptiveSegmentedTabs
import com.martin.fitness.ui.components.AdaptiveTabScaffold
import com.martin.fitness.ui.components.ColorOsContourStyle
import com.martin.fitness.ui.components.ColorOsMotionMode
import com.martin.fitness.ui.components.LabeledPillField
import com.martin.fitness.ui.components.MartinCard
import com.martin.fitness.ui.components.SemanticBadge
import com.martin.fitness.ui.components.colorOsContour
import com.martin.fitness.ui.components.colorOsInteractiveSurface
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.LocalSemanticColors
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import java.util.Locale

private val AnchorLinePalette = listOf(
    Color(0xFFD97706), // Amber
    Color(0xFF0A84FF), // Blue
    Color(0xFF7C3AED), // Violet
    Color(0xFF10B981), // Emerald
    Color(0xFFDC2626)  // Rose
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrsVolumeScreen(
    activeWeekForHeader: Int = 1,
    onOpenWeekPicker: () -> Unit = {},
    viewModel: PrsVolumeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val style = LocalAppStyle.current
    val listState = rememberLazyListState()
    val semantics = LocalSemanticColors.current
    val waveSpec = TrainingCalculators.weekWaveSpec(state.mesocycle?.activeWeek ?: activeWeekForHeader)

    AdaptiveTabScaffold(
        title = "PRs & Volume",
        subtitle = "Week ${waveSpec.weekNumber} of 7 · ${state.volumeAudit.totalWeeklySets} weekly sets · 5 ★ anchors",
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
                item(key = "iris_prs_header", contentType = "large_title") {
                    Box(modifier = Modifier.clickable(onClick = onOpenWeekPicker)) {
                        largeTitle()
                    }
                }
            }
        // Section 1: 5-Anchor Epley 1RM Dashboard
        item(key = "epley_dashboard", contentType = "epley_dashboard") {
            MartinCard {
                Text(
                    text = "5-Anchor Epley 1RM Dashboard",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Auto-computed from Set 1 of all 5 ★ anchors across W1–W7 (Weight × (1 + Reps/30)).",
                    style = MaterialTheme.typography.bodySmall,
                    color = IrisTheme.colors.contentSecondary
                )

                Spacer(Modifier.height(14.dp))
                AnchorMultiLineChart(
                    anchors = state.anchors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                )

                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.anchors.forEachIndexed { index, anchor ->
                        val color = AnchorLinePalette[index % AnchorLinePalette.size]
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Text(
                                text = anchor.shortName,
                                style = MaterialTheme.typography.labelSmall,
                                color = IrisTheme.colors.contentSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Spacer(Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.anchors.forEachIndexed { index, anchor ->
                        val color = AnchorLinePalette[index % AnchorLinePalette.size]
                        AnchorSummaryRow(anchor = anchor, lineColor = color)
                    }
                }
            }
        }

        // Section 1.5: Bodyweight & Relative Strength Card
        item(key = "bodyweight_relative_strength", contentType = "bodyweight_card") {
            BodyweightRelativeStrengthCard(
                logs = state.bodyweightLogs,
                latestWeightKg = state.latestBodyweightKg,
                sevenDayDeltaKg = state.bodyweightSevenDayDeltaKg,
                onLogWeight = viewModel::logTodayBodyweight
            )
        }

        // Section 2: 15-Muscle Weekly Set Audit (Planned vs Completed W-X toggle)
        item(key = "volume_audit", contentType = "volume_audit") {
            var showCompletedVolume by remember { mutableStateOf(false) }
            val audit = if (showCompletedVolume) state.completedVolumeAudit else state.volumeAudit
            val optimalCount = audit.perMuscle.count { it.status == VolumeStatus.OPTIMAL }
            MartinCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "15-Muscle Weekly Set Audit",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (showCompletedVolume) {
                                "Actual completed sets logged in Week ${state.activeWeek} vs optimal bounds"
                            } else {
                                "Live sum from your active split vs optimal Min/Max bounds"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = IrisTheme.colors.contentSecondary
                        )
                    }
                    SemanticBadge(
                        text = "${audit.totalWeeklySets} sets • $optimalCount/15",
                        containerColor = if (audit.allOptimal) semantics.optimalGreenContainer else semantics.topSetAmberContainer,
                        contentColor = if (audit.allOptimal) semantics.optimalGreenOnContainer else semantics.topSetAmberOnContainer
                    )
                }

                Spacer(Modifier.height(10.dp))
                AdaptiveSegmentedTabs(
                    options = listOf("Planned Split", "Completed (W${state.activeWeek})"),
                    selectedIndex = if (showCompletedVolume) 1 else 0,
                    onSelectedChange = { idx -> showCompletedVolume = idx == 1 }
                )

                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    audit.perMuscle.forEach { muscleAudit ->
                        MuscleVolumeRow(item = muscleAudit)
                    }
                }
            }
        }

        // Section 3: 12-Week Body & Recovery Log Header
        item(key = "body_header", contentType = "section_header") {
            Column {
                Text(
                    text = "12-Week Body & Recovery Log",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Skip-proof weekly & total Δ weight (blank weeks are skipped cleanly) + auto-summed weekly Zone 2 minutes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = IrisTheme.colors.contentSecondary
                )
            }
        }

        items(
            items = state.bodyLogs,
            key = { "body_${it.entity.id}" },
            contentType = { "body_recovery_card" }
        ) { row ->
            BodyRecoveryWeekCard(
                row = row,
                onUpdate = viewModel::updateBodyLog
            )
        }
    }
    }
}

@Composable
private fun AnchorMultiLineChart(
    anchors: List<AnchorProgressionUi>,
    modifier: Modifier = Modifier
) {
    val allPoints = anchors.flatMap { it.weeklyEpley1Rm.values }
    val gridColor = IrisTheme.colors.divider
    val labelColor = IrisTheme.colors.contentSecondary
    val emptyBg = IrisTheme.colors.field

    if (allPoints.isEmpty()) {
        Box(
            modifier = modifier
                .clip(IrisTheme.shapes.small)
                .background(emptyBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Log Set 1 on any ★ anchor in Today to plot W1–W7 Epley 1RM trends.",
                style = MaterialTheme.typography.bodySmall,
                color = labelColor,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    val minVal = ((allPoints.minOrNull() ?: 0.0) * 0.92).coerceAtLeast(0.0)
    val maxVal = ((allPoints.maxOrNull() ?: 100.0) * 1.06).coerceAtLeast(minVal + 10.0)
    val range = (maxVal - minVal).coerceAtLeast(1.0)

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.width(42.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${maxVal.toInt()} kg",
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${((maxVal + minVal) / 2.0).toInt()} kg",
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${minVal.toInt()} kg",
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .padding(vertical = 8.dp, horizontal = 6.dp)
                    .drawWithCache {
                        val width = size.width
                        val height = size.height
                        val gridStrokePx = 1.dp.toPx()
                        val lineStroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        val dotRadiusPx = 4.dp.toPx()
                        val resolvedGridColor = gridColor.copy(alpha = 0.55f)
                        val series = anchors.mapIndexedNotNull { index, anchor ->
                            val sorted = anchor.weeklyEpley1Rm.entries.sortedBy { it.key }
                            if (sorted.isEmpty()) return@mapIndexedNotNull null
                            val lineColor = AnchorLinePalette[index % AnchorLinePalette.size]
                            val path = Path()
                            val coords = sorted.map { (week, value) ->
                                val x = ((week - 1).toFloat() / 6f) * width
                                val normalized = ((value - minVal) / range).toFloat().coerceIn(0f, 1f)
                                val y = height - (normalized * height)
                                Offset(x, y)
                            }
                            coords.forEachIndexed { idx, pt ->
                                if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                            }
                            Triple(lineColor, path, coords)
                        }
                        onDrawBehind {
                            for (i in 0..2) {
                                val y = height * (i / 2f)
                                drawLine(
                                    color = resolvedGridColor,
                                    start = Offset(0f, y),
                                    end = Offset(width, y),
                                    strokeWidth = gridStrokePx
                                )
                            }
                            series.forEach { (lineColor, path, coords) ->
                                if (coords.size >= 2) {
                                    drawPath(path = path, color = lineColor, style = lineStroke)
                                }
                                coords.forEach { pt ->
                                    drawCircle(color = lineColor, radius = dotRadiusPx, center = pt)
                                }
                            }
                        }
                    }
            )
        }

        // X-axis W1..W7 labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 42.dp, end = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            for (w in 1..7) {
                Text(
                    text = "W$w",
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnchorSummaryRow(
    anchor: AnchorProgressionUi,
    lineColor: Color
) {
    val semantics = LocalSemanticColors.current
    val isDark = LocalIsDarkTheme.current
    val rowBg = IrisTheme.colors.field
    val rowShape = IrisTheme.shapes.small
    val hasBadges = anchor.relativeStrengthRatio != null || (anchor.gainKg != null && anchor.gainPercent != null)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(rowBg)
            .colorOsContour(
                shape = rowShape,
                style = ColorOsContourStyle.RECESSED_PILL,
                isDark = isDark
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(lineColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = anchor.shortName,
                    style = MaterialTheme.typography.labelLarge,
                    color = IrisTheme.colors.content,
                    softWrap = false,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (anchor.baseline1Rm != null && anchor.peak1Rm != null) {
                        "${TrainingCalculators.formatWeight(anchor.baseline1Rm)} → ${TrainingCalculators.formatWeight(anchor.peak1Rm)} kg"
                    } else {
                        "No top sets logged yet"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = IrisTheme.colors.contentSecondary,
                    softWrap = false,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (hasBadges) {
            FlowRow(
                modifier = Modifier.padding(start = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (anchor.relativeStrengthRatio != null) {
                    SemanticBadge(
                        text = RelativeStrengthCalculator.formatRatio(anchor.relativeStrengthRatio),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                if (anchor.gainKg != null && anchor.gainPercent != null) {
                    val positive = anchor.gainKg >= 0.0
                    val sign = if (positive) "+" else ""
                    val gainText = String.format(
                        Locale.US,
                        "%s%.1f kg (%s%.1f%%)",
                        sign,
                        anchor.gainKg,
                        sign,
                        anchor.gainPercent
                    )
                    SemanticBadge(
                        text = gainText,
                        containerColor = if (positive) semantics.optimalGreenContainer else semantics.sprintRoseContainer,
                        contentColor = if (positive) semantics.optimalGreenOnContainer else semantics.sprintRoseOnContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun MuscleVolumeRow(item: MuscleVolumeAuditItem) {
    val semantics = LocalSemanticColors.current
    val (barColor, badgeBg, badgeFg, statusLabel) = when (item.status) {
        VolumeStatus.LOW -> Quad4(
            semantics.topSetAmber,
            semantics.topSetAmberContainer,
            semantics.topSetAmberOnContainer,
            "Low"
        )
        VolumeStatus.OPTIMAL -> Quad4(
            semantics.optimalGreen,
            semantics.optimalGreenContainer,
            semantics.optimalGreenOnContainer,
            "Optimal"
        )
        VolumeStatus.HIGH -> Quad4(
            semantics.sprintRose,
            semantics.sprintRoseContainer,
            semantics.sprintRoseOnContainer,
            "High"
        )
    }

    val fillRatio = (item.sets.toFloat() / item.maxSets.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.muscleGroup.displayName,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${item.sets} sets (${item.minSets}–${item.maxSets})",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = IrisTheme.colors.contentSecondary,
                    maxLines = 1,
                    softWrap = false
                )
                SemanticBadge(
                    text = statusLabel,
                    containerColor = badgeBg,
                    contentColor = badgeFg
                )
            }
        }
        AdaptiveProgressBar(
            progress = fillRatio,
            color = barColor
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BodyRecoveryWeekCard(
    row: BodyRecoveryWeekUi,
    onUpdate: (BodyRecoveryLogEntity) -> Unit
) {
    val entity = row.entity
    val semantics = LocalSemanticColors.current
    val focusManager = LocalFocusManager.current

    // Keyed strictly by entity.id; sync from Room only while unfocused so mid-keystroke decimals survive.
    var weightText by remember(entity.id) {
        mutableStateOf(entity.fastedWeightKg?.let { TrainingCalculators.formatWeight(it) } ?: "")
    }
    var waistText by remember(entity.id) {
        mutableStateOf(entity.waistCm?.let { TrainingCalculators.formatWeight(it) } ?: "")
    }
    var chestText by remember(entity.id) {
        mutableStateOf(entity.chestCm?.let { TrainingCalculators.formatWeight(it) } ?: "")
    }
    var armText by remember(entity.id) {
        mutableStateOf(entity.armCm?.let { TrainingCalculators.formatWeight(it) } ?: "")
    }
    var sleepText by remember(entity.id) {
        mutableStateOf(entity.avgSleepHours?.let { TrainingCalculators.formatWeight(it) } ?: "")
    }

    var weightFocused by remember(entity.id) { mutableStateOf(false) }
    var sleepFocused by remember(entity.id) { mutableStateOf(false) }
    var waistFocused by remember(entity.id) { mutableStateOf(false) }
    var chestFocused by remember(entity.id) { mutableStateOf(false) }
    var armFocused by remember(entity.id) { mutableStateOf(false) }

    LaunchedEffect(entity.id, entity.fastedWeightKg, weightFocused) {
        if (!weightFocused) {
            val formatted = entity.fastedWeightKg?.let { TrainingCalculators.formatWeight(it) } ?: ""
            if (weightText != formatted) weightText = formatted
        }
    }
    LaunchedEffect(entity.id, entity.avgSleepHours, sleepFocused) {
        if (!sleepFocused) {
            val formatted = entity.avgSleepHours?.let { TrainingCalculators.formatWeight(it) } ?: ""
            if (sleepText != formatted) sleepText = formatted
        }
    }
    LaunchedEffect(entity.id, entity.waistCm, waistFocused) {
        if (!waistFocused) {
            val formatted = entity.waistCm?.let { TrainingCalculators.formatWeight(it) } ?: ""
            if (waistText != formatted) waistText = formatted
        }
    }
    LaunchedEffect(entity.id, entity.chestCm, chestFocused) {
        if (!chestFocused) {
            val formatted = entity.chestCm?.let { TrainingCalculators.formatWeight(it) } ?: ""
            if (chestText != formatted) chestText = formatted
        }
    }
    LaunchedEffect(entity.id, entity.armCm, armFocused) {
        if (!armFocused) {
            val formatted = entity.armCm?.let { TrainingCalculators.formatWeight(it) } ?: ""
            if (armText != formatted) armText = formatted
        }
    }

    val flushBodyRecovery: () -> Unit = {
        onUpdate(
            entity.copy(
                fastedWeightKg = weightText.toDoubleOrNull(),
                avgSleepHours = sleepText.toDoubleOrNull(),
                waistCm = waistText.toDoubleOrNull(),
                chestCm = chestText.toDoubleOrNull(),
                armCm = armText.toDoubleOrNull()
            )
        )
    }

    MartinCard(contentPadding = PaddingValues(14.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Week ${entity.weekNumber}",
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = IrisTheme.colors.content
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (row.weeklyDeltaKg != null) {
                    SemanticBadge(
                        text = "ΔW: ${TrainingCalculators.formatDelta(row.weeklyDeltaKg)}",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                if (row.totalDeltaKg != null) {
                    SemanticBadge(
                        text = "Tot: ${TrainingCalculators.formatDelta(row.totalDeltaKg)}",
                        containerColor = semantics.optimalGreenContainer,
                        contentColor = semantics.optimalGreenOnContainer
                    )
                }
                SemanticBadge(
                    text = "Z2: ${row.weeklyZone2Minutes}m",
                    containerColor = semantics.zone2CyanContainer,
                    contentColor = semantics.zone2CyanOnContainer
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabeledPillField(
                label = "Weight (kg)",
                value = weightText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() || it == '.' }
                    weightText = clean
                    onUpdate(entity.copy(fastedWeightKg = clean.toDoubleOrNull()))
                },
                placeholder = "kg",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    flushBodyRecovery()
                    focusManager.clearFocus()
                }),
                onFocusChange = { focused ->
                    weightFocused = focused
                    if (!focused) flushBodyRecovery()
                },
                modifier = Modifier.weight(1.2f)
            )
            LabeledPillField(
                label = "Sleep (h)",
                value = sleepText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() || it == '.' }
                    sleepText = clean
                    onUpdate(entity.copy(avgSleepHours = clean.toDoubleOrNull()))
                },
                placeholder = "h",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    flushBodyRecovery()
                    focusManager.clearFocus()
                }),
                onFocusChange = { focused ->
                    sleepFocused = focused
                    if (!focused) flushBodyRecovery()
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LabeledPillField(
                label = "Waist (cm)",
                value = waistText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() || it == '.' }
                    waistText = clean
                    onUpdate(entity.copy(waistCm = clean.toDoubleOrNull()))
                },
                placeholder = "cm",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    flushBodyRecovery()
                    focusManager.clearFocus()
                }),
                onFocusChange = { focused ->
                    waistFocused = focused
                    if (!focused) flushBodyRecovery()
                },
                modifier = Modifier.weight(1f)
            )
            LabeledPillField(
                label = "Chest (cm)",
                value = chestText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() || it == '.' }
                    chestText = clean
                    onUpdate(entity.copy(chestCm = clean.toDoubleOrNull()))
                },
                placeholder = "cm",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    flushBodyRecovery()
                    focusManager.clearFocus()
                }),
                onFocusChange = { focused ->
                    chestFocused = focused
                    if (!focused) flushBodyRecovery()
                },
                modifier = Modifier.weight(1f)
            )
            LabeledPillField(
                label = "Arm (cm)",
                value = armText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() || it == '.' }
                    armText = clean
                    onUpdate(entity.copy(armCm = clean.toDoubleOrNull()))
                },
                placeholder = "cm",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    flushBodyRecovery()
                    focusManager.clearFocus()
                }),
                onFocusChange = { focused ->
                    armFocused = focused
                    if (!focused) flushBodyRecovery()
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BodyweightRelativeStrengthCard(
    logs: List<BodyweightLogEntity>,
    latestWeightKg: Double?,
    sevenDayDeltaKg: Double?,
    onLogWeight: (Double) -> Unit
) {
    val semantics = LocalSemanticColors.current
    val accent = IrisTheme.colors.accent
    val pillShape = IrisTheme.shapes.pill

    var bwInput by remember(latestWeightKg) {
        mutableStateOf(latestWeightKg?.let { TrainingCalculators.formatWeight(it) } ?: "")
    }

    MartinCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Bodyweight & Relative Strength",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "1RM ÷ BW strength ratios on your 5 ★ anchors.",
                    style = MaterialTheme.typography.bodySmall,
                    color = IrisTheme.colors.contentSecondary
                )
            }
            if (sevenDayDeltaKg != null) {
                val deltaText = "${TrainingCalculators.formatDelta(sevenDayDeltaKg)} vs 7d"
                SemanticBadge(
                    text = deltaText,
                    containerColor = semantics.zone2CyanContainer,
                    contentColor = semantics.zone2CyanOnContainer
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            LabeledPillField(
                label = "Today's Bodyweight (kg)",
                value = bwInput,
                onValueChange = { raw -> bwInput = raw.filter { it.isDigit() || it == '.' } },
                placeholder = latestWeightKg?.let { "${TrainingCalculators.formatWeight(it)} kg" } ?: "e.g. 82.5",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            val parsed = bwInput.toDoubleOrNull()
            val canLog = parsed != null && parsed > 0.0
            Box(
                modifier = Modifier
                    .height(46.dp)
                    .colorOsInteractiveSurface(
                        shape = pillShape,
                        backgroundColor = if (canLog) accent else IrisTheme.colors.field,
                        contourStyle = if (canLog) ColorOsContourStyle.ACCENT_PRIMARY else ColorOsContourStyle.RECESSED_PILL,
                        motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                        haptic = IrisHaptic.Confirm,
                        withGlow = true,
                        enabled = canLog,
                        onClick = {
                            if (parsed != null && parsed > 0.0) {
                                onLogWeight(parsed)
                            }
                        }
                    )
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Log",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (canLog) Color.White else IrisTheme.colors.contentSecondary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        if (logs.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            BodyweightTrendSparkline(
                logs = logs.takeLast(14),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            )
        }
    }
}

@Composable
private fun BodyweightTrendSparkline(
    logs: List<BodyweightLogEntity>,
    modifier: Modifier = Modifier
) {
    val lineColor = LocalSemanticColors.current.zone2Cyan
    val gridColor = IrisTheme.colors.divider
    val labelColor = IrisTheme.colors.contentSecondary
    val bg = IrisTheme.colors.field

    val minVal = ((logs.minOfOrNull { it.weightKg } ?: 0.0) - 0.8).coerceAtLeast(0.0)
    val maxVal = ((logs.maxOfOrNull { it.weightKg } ?: 100.0) + 0.8).coerceAtLeast(minVal + 1.0)
    val range = (maxVal - minVal).coerceAtLeast(0.5)

    Column(
        modifier = modifier
            .clip(IrisTheme.shapes.small)
            .background(bg)
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Latest: ${TrainingCalculators.formatWeight(logs.last().weightKg)} kg",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${logs.size} entry${if (logs.size == 1) "" else "s"}",
                style = MaterialTheme.typography.labelSmall,
                color = labelColor
            )
        }
        Spacer(Modifier.height(4.dp))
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
                    val lineStroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    val dotRadiusPx = 3.5.dp.toPx()
                    val coords = logs.mapIndexed { idx, pt ->
                        val x = if (logs.size == 1) w / 2f else (idx.toFloat() / (logs.size - 1).toFloat()) * w
                        val norm = ((pt.weightKg - minVal) / range).toFloat().coerceIn(0f, 1f)
                        Offset(x, h - norm * h)
                    }
                    val path = Path().apply {
                        if (coords.size >= 2) {
                            coords.forEachIndexed { i, pt ->
                                if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                            }
                        }
                    }
                    onDrawBehind {
                        drawLine(
                            color = resolvedGridColor,
                            start = Offset(0f, h),
                            end = Offset(w, h),
                            strokeWidth = gridStrokePx
                        )
                        if (coords.size >= 2) {
                            drawPath(path = path, color = lineColor, style = lineStroke)
                        }
                        coords.forEach { pt ->
                            drawCircle(color = lineColor, radius = dotRadiusPx, center = pt)
                        }
                    }
                }
        )
    }
}

private data class Quad4<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
