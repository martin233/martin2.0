package com.martin.fitness.ui.screens.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.martin.fitness.data.local.CardioPlyoLogEntity
import com.martin.fitness.domain.CardioSessionType
import com.martin.fitness.domain.DayWarmupProtocol
import com.martin.fitness.domain.MuscleGroup
import com.martin.fitness.domain.SessionStatsCalculator
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.domain.WorkoutSessionLifecycle
import com.martin.fitness.domain.WorkoutSessionPhase
import com.martin.fitness.ui.components.ColorOsContourStyle
import com.martin.fitness.ui.components.ColorOsMotionMode
import com.martin.fitness.ui.components.MartinCard
import com.martin.fitness.ui.components.SemanticBadge
import com.martin.fitness.ui.components.colorOsInteractiveSurface
import com.martin.fitness.ui.components.irisTopLitRim
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.LocalSemanticColors
import dev.irisui.content.IrisProgressCounterPill
import dev.irisui.content.IrisProgressState
import dev.irisui.content.IrisProgressStatusBadge
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.irisClickable
import dev.irisui.effects.touchGlow
import dev.irisui.inputs.IrisProgressBar
import kotlinx.coroutines.delay

/**
 * Stage 1 Hero Summary Header:
 * Left column shows exercise/set counts, session status, and the primary ColorOS 17 CTA
 * (`Start Workout` / `Resume Workout` + `Finish` / emerald `Completed · Xm` banner).
 * Right column renders the 120Hz-cached Front & Back [DualMuscleSilhouette].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WorkoutOverviewHeroCard(
    exerciseCount: Int,
    completedSets: Int,
    totalSets: Int,
    muscleGroups: List<MuscleGroup>,
    phase: WorkoutSessionPhase,
    sessionStartedAtEpochMs: Long?,
    completedDurationSeconds: Int?,
    onStartWorkout: () -> Unit,
    onResumeFocused: () -> Unit,
    onFinishClick: () -> Unit,
    onOpenCompletedSummary: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val semantics = LocalSemanticColors.current
    val accent = IrisTheme.colors.accent
    val primaryInk = IrisTheme.colors.content
    val secondaryInk = IrisTheme.colors.contentSecondary
    val fieldBg = IrisTheme.colors.field
    val pillShape = IrisTheme.shapes.pill
    val emerald = Color(0xFF22C55E)

    val isCompleted = phase == WorkoutSessionPhase.COMPLETED
    val containerBg = if (isCompleted) {
        emerald.copy(alpha = if (isDark) 0.16f else 0.10f)
    } else {
        Color.Unspecified
    }

    MartinCard(
        containerColor = containerBg,
        irisAccentBorderColor = if (isCompleted) emerald else Color.Unspecified,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Column: Stats, Status & Primary CTA
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "$exerciseCount exercises · $totalSets sets",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = primaryInk,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )

                    when (phase) {
                        WorkoutSessionPhase.IDLE -> {
                            Text(
                                text = if (completedSets > 0) {
                                    "$completedSets/$totalSets sets logged · Ready"
                                } else {
                                    "Ready · Tap to lift"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = secondaryInk,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        WorkoutSessionPhase.ACTIVE -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(emerald)
                                    )
                                    LiveHeroSessionClockText(
                                        startedAtEpochMs = sessionStartedAtEpochMs,
                                        completedSets = completedSets,
                                        totalSets = totalSets,
                                        color = primaryInk
                                    )
                                }
                                val progressFraction = if (totalSets > 0) {
                                    (completedSets.toFloat() / totalSets.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                IrisProgressBar(
                                    progress = progressFraction,
                                    color = Color(0xFF1A8CFF),
                                    trackColor = if (isDark) {
                                        IrisTheme.colors.trackEmpty.copy(alpha = 0.45f)
                                    } else {
                                        Color.Black.copy(alpha = 0.08f)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }
                        WorkoutSessionPhase.COMPLETED -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Completed",
                                    tint = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D),
                                    modifier = Modifier.size(16.dp)
                                )
                                val completedSec = (completedDurationSeconds ?: 60).coerceAtLeast(60)
                                Text(
                                    text = "Completed · ${SessionStatsCalculator.formatDurationShort(completedSec)}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = primaryInk,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Primary CTA Row
                when (phase) {
                    WorkoutSessionPhase.IDLE -> {
                        Row(
                            modifier = Modifier
                                .height(42.dp)
                                .colorOsInteractiveSurface(
                                    shape = pillShape,
                                    backgroundColor = accent,
                                    contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                                    motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                    haptic = IrisHaptic.Confirm,
                                    withGlow = true,
                                    onClick = onStartWorkout
                                )
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    WorkoutSessionPhase.ACTIVE -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(38.dp)
                                    .colorOsInteractiveSurface(
                                        shape = pillShape,
                                        backgroundColor = accent,
                                        contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                                        motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                        haptic = IrisHaptic.Confirm,
                                        withGlow = true,
                                        onClick = onResumeFocused
                                    )
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Resume",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            val hasLoggedSets = completedSets >= 1
                            val allSetsComplete = totalSets > 0 && completedSets >= totalSets
                            val emeraldBase = Color(0xFF30D158)
                            if (hasLoggedSets) {
                                val finishBg = if (allSetsComplete) {
                                    if (isDark) emeraldBase else Color(0xFF16A34A)
                                } else {
                                    emeraldBase.copy(alpha = if (isDark) 0.18f else 0.14f)
                                }
                                val finishTextColor = if (allSetsComplete) {
                                    Color.White
                                } else {
                                    if (isDark) emeraldBase else Color(0xFF15803D)
                                }
                                Box(
                                    modifier = Modifier
                                        .height(38.dp)
                                        .clip(pillShape)
                                        .background(finishBg)
                                        .irisTopLitRim(
                                            shape = pillShape,
                                            isDark = isDark,
                                            strokeWidth = 1.dp,
                                            topColor = if (allSetsComplete) {
                                                Color.White.copy(alpha = 0.30f)
                                            } else {
                                                emeraldBase.copy(alpha = if (isDark) 0.56f else 0.45f)
                                            },
                                            bottomColor = if (allSetsComplete) {
                                                Color.White.copy(alpha = 0.06f)
                                            } else {
                                                emeraldBase.copy(alpha = if (isDark) 0.22f else 0.18f)
                                            }
                                        )
                                        .touchGlow(strength = 0.16f, radius = 64.dp)
                                        .irisClickable(
                                            onClick = onFinishClick,
                                            haptic = IrisHaptic.Confirm
                                        )
                                        .padding(horizontal = 11.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Finish",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = finishTextColor,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .requiredSize(38.dp)
                                    .colorOsInteractiveSurface(
                                        shape = CircleShape,
                                        backgroundColor = fieldBg,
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
                                    contentDescription = "Session options",
                                    tint = secondaryInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    WorkoutSessionPhase.COMPLETED -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .height(38.dp)
                                    .colorOsInteractiveSurface(
                                        shape = pillShape,
                                        backgroundColor = semantics.optimalGreenContainer,
                                        contourStyle = ColorOsContourStyle.COMPLETED_EMERALD,
                                        motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                        haptic = IrisHaptic.Tap,
                                        withGlow = true,
                                        onClick = onOpenCompletedSummary
                                    )
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$completedSets/$totalSets · Review",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = semantics.optimalGreenOnContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .requiredSize(38.dp)
                                    .colorOsInteractiveSurface(
                                        shape = CircleShape,
                                        backgroundColor = fieldBg,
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
                                    contentDescription = "Session options",
                                    tint = secondaryInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Right Column: Front & Back Muscle Silhouette
            DualMuscleSilhouette(
                muscleGroups = muscleGroups,
                modifier = Modifier.size(width = 104.dp, height = 104.dp)
            )
        }
    }
}

/**
 * Stage 1 Unified Exercise List Card:
 * Single grouped Iris card with subtle indented hairlines listing every exercise for today.
 * Tapping any row launches Stage 2 Focused Single-Exercise Mode at that exercise index.
 */
@Composable
internal fun WorkoutOverviewExerciseListCard(
    exercises: List<TodayExerciseUiItem>,
    warmupProtocol: DayWarmupProtocol? = null,
    checkedWarmupDrillIds: Set<String> = emptySet(),
    onToggleWarmupDrill: (String) -> Unit = {},
    primerEntries: List<CardioPlyoLogEntity> = emptyList(),
    activeWeek: Int = 1,
    onOpenCardioTab: () -> Unit = {},
    onSelectExercise: (Int) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val semantics = LocalSemanticColors.current
    val wave = TrainingCalculators.weekWaveSpec(activeWeek)
    val hairlineColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.06f)
    var warmupExpanded by remember(warmupProtocol?.title) { mutableStateOf(false) }

    MartinCard(contentPadding = PaddingValues(vertical = 4.dp)) {
        // Collapsible Day-Specific Warm-Up Checklist at top of the list (collapsed by default)
        if (warmupProtocol != null) {
            val doneCount = warmupProtocol.drills.count { it.id in checkedWarmupDrillIds }
            val totalCount = warmupProtocol.drills.size
            val allDone = totalCount > 0 && doneCount >= totalCount
            val warmAmber = semantics.topSetAmber
            val badgeBg = if (allDone) {
                semantics.optimalGreen
            } else {
                warmAmber.copy(alpha = if (isDark) 0.18f else 0.13f)
            }
            val badgeFg = if (allDone) Color.White else warmAmber

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 76.dp)
                    .colorOsInteractiveSurface(
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = Color.Transparent,
                        contourStyle = ColorOsContourStyle.NONE,
                        motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                        haptic = IrisHaptic.Tap,
                        withGlow = true,
                        onClick = { warmupExpanded = !warmupExpanded }
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (allDone) Icons.Rounded.Check else Icons.Rounded.Whatshot,
                        contentDescription = warmupProtocol.title,
                        tint = badgeFg,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = warmupProtocol.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = IrisTheme.colors.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = warmupProtocol.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            lineHeight = 17.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = IrisTheme.colors.contentSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(10.dp))

                Box(
                    modifier = Modifier.widthIn(min = 52.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (allDone) "Done" else "$doneCount/$totalCount",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (allDone) semantics.optimalGreen else IrisTheme.colors.contentSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = if (warmupExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (warmupExpanded) "Collapse warm-up" else "Expand warm-up",
                            tint = IrisTheme.colors.contentTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = warmupExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    warmupProtocol.drills.forEach { drill ->
                        val isChecked = drill.id in checkedWarmupDrillIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .colorOsInteractiveSurface(
                                    shape = RoundedCornerShape(12.dp),
                                    backgroundColor = if (isChecked) {
                                        semantics.optimalGreen.copy(alpha = if (isDark) 0.12f else 0.08f)
                                    } else {
                                        IrisTheme.colors.field.copy(alpha = if (isDark) 0.55f else 0.7f)
                                    },
                                    contourStyle = ColorOsContourStyle.NONE,
                                    motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                    haptic = IrisHaptic.Selection,
                                    withGlow = true,
                                    onClick = { onToggleWarmupDrill(drill.id) }
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(
                                        if (isChecked) semantics.optimalGreen
                                        else IrisTheme.colors.surfaceElevated
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isChecked) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Checked",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            Text(
                                text = drill.name,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isChecked) FontWeight.Normal else FontWeight.Medium,
                                    textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (isChecked) IrisTheme.colors.contentSecondary else IrisTheme.colors.content,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            Text(
                                text = drill.prescription,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isChecked) semantics.optimalGreen else IrisTheme.colors.contentSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Integrated Primer Rows (Wednesday Plyo Primer / Monday Optional Sprints) at top of the list
        primerEntries.forEachIndexed { primerIdx, entry ->
            if (primerIdx > 0 || warmupProtocol != null) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 62.dp, end = 14.dp),
                    thickness = 0.5.dp,
                    color = hairlineColor
                )
            }
            val isPlyo = entry.sessionType == CardioSessionType.PLYO_PRIMER
            val isSkipped = if (isPlyo) wave.skipPlyo else wave.skipSprints
            val title = if (isPlyo) "Plyo Primer" else "Optional Sprints"
            val subtitle = if (isPlyo) {
                "Box Jump / Depth → Box"
            } else {
                "Uphill or Spin Bike (full recovery)"
            }
            val trailingStatus = when {
                entry.isCompleted -> "Done"
                isSkipped -> "W$activeWeek · Skip"
                isPlyo -> {
                    val contacts = TrainingCalculators.evaluatePlyoContacts(entry.plyoSets, entry.plyoReps)
                    "${contacts.totalContacts}/20"
                }
                else -> "Optional"
            }
            val badgeBg = when {
                entry.isCompleted -> semantics.optimalGreen
                isPlyo -> semantics.plyoVioletContainer
                else -> semantics.sprintRoseContainer
            }
            val badgeFg = when {
                entry.isCompleted -> Color.White
                isPlyo -> semantics.plyoVioletOnContainer
                else -> semantics.sprintRoseOnContainer
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 76.dp)
                    .colorOsInteractiveSurface(
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = Color.Transparent,
                        contourStyle = ColorOsContourStyle.NONE,
                        motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                        haptic = IrisHaptic.Tap,
                        withGlow = true,
                        onClick = onOpenCardioTab
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (entry.isCompleted) Icons.Rounded.Check else Icons.Rounded.Bolt,
                        contentDescription = title,
                        tint = badgeFg,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = IrisTheme.colors.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            lineHeight = 17.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = IrisTheme.colors.contentSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(10.dp))

                Box(
                    modifier = Modifier.widthIn(min = 52.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = trailingStatus,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (entry.isCompleted) semantics.optimalGreen else IrisTheme.colors.contentSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Open Cardio & Plyo",
                            tint = IrisTheme.colors.contentTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        exercises.forEachIndexed { index, item ->
            if (index > 0 || primerEntries.isNotEmpty() || warmupProtocol != null) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 62.dp, end = 14.dp),
                    thickness = 0.5.dp,
                    color = hairlineColor
                )
            }
            val exercise = item.exercise
            val restLabel = if (exercise.topSetRestSeconds != null) {
                "${exercise.restSeconds}–${exercise.topSetRestSeconds}s"
            } else {
                "${exercise.restSeconds}s"
            }
            val rawScheme = if (
                exercise.repRangeLabel.contains('×') ||
                exercise.repRangeLabel.contains('x', ignoreCase = true)
            ) {
                exercise.repRangeLabel
            } else {
                "${item.effectiveSetCount}×${exercise.repRangeLabel}"
            }
            val repSchemeText = rawScheme.replace(" Back-Off", "")

            val progressState = when {
                item.isAllCompleted -> IrisProgressState.COMPLETED
                item.completedSetCount > 0 -> IrisProgressState.IN_PROGRESS
                else -> IrisProgressState.NOT_STARTED
            }
            val rowContentAlpha by animateFloatAsState(
                targetValue = if (progressState == IrisProgressState.COMPLETED) 0.56f else 1f,
                animationSpec = IrisTheme.motion.soft,
                label = "overviewRowAlpha"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 76.dp)
                    .colorOsInteractiveSurface(
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = Color.Transparent,
                        contourStyle = ColorOsContourStyle.NONE,
                        motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                        haptic = IrisHaptic.Tap,
                        withGlow = true,
                        onClick = { onSelectExercise(index) }
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Compact 36.dp 3-state Iris leading squircle badge
                IrisProgressStatusBadge(
                    state = progressState,
                    label = if (exercise.isTopSetAnchor) "★" else "${index + 1}",
                    size = 36.dp,
                    completedColor = semantics.optimalGreen,
                    notStartedContainerColor = if (exercise.isTopSetAnchor) {
                        semantics.topSetAmberContainer
                    } else {
                        IrisTheme.colors.field
                    },
                    notStartedContentColor = if (exercise.isTopSetAnchor) {
                        semantics.topSetAmberOnContainer
                    } else {
                        IrisTheme.colors.contentSecondary
                    },
                    inProgressContainerColor = if (exercise.isTopSetAnchor) {
                        semantics.topSetAmberContainer
                    } else {
                        Color.Unspecified
                    },
                    inProgressContentColor = if (exercise.isTopSetAnchor) {
                        semantics.topSetAmberOnContainer
                    } else {
                        Color.Unspecified
                    },
                    inProgressRingColor = if (exercise.isTopSetAnchor) {
                        semantics.topSetAmber
                    } else {
                        Color.Unspecified
                    }
                )

                Spacer(Modifier.width(12.dp))

                // Center: Auto-fitting single-line title + compact 2-line tabular prescription subtitle
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            alpha = rowContentAlpha
                        },
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    AutoFitOverviewExerciseTitle(
                        displayName = item.displayName,
                        primaryColor = IrisTheme.colors.content
                    )
                    Text(
                        text = "${exercise.muscleGroup.displayName} · $repSchemeText · $restLabel",
                        style = MaterialTheme.typography.bodySmall.copy(
                            lineHeight = 17.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = IrisTheme.colors.contentSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.activeSwap != null || item.progressionRecommendation != null) {
                        Spacer(Modifier.height(2.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (item.activeSwap != null) {
                                SemanticBadge(
                                    text = "Swapped",
                                    containerColor = semantics.supersetIndigoContainer,
                                    contentColor = semantics.supersetIndigoOnContainer
                                )
                            }
                            if (item.progressionRecommendation != null) {
                                SemanticBadge(
                                    text = "+${TrainingCalculators.formatWeight(item.progressionRecommendation.bumpKg)} kg next",
                                    containerColor = semantics.optimalGreenContainer,
                                    contentColor = semantics.optimalGreenOnContainer
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.width(10.dp))

                // Consistent compact right-aligned progress slot (no redundant trailing chevron)
                Box(
                    modifier = Modifier.widthIn(min = 52.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    IrisProgressCounterPill(
                        text = if (progressState == IrisProgressState.COMPLETED) {
                            "${item.completedSetCount}/${item.effectiveSetCount} ✓"
                        } else {
                            "${item.completedSetCount}/${item.effectiveSetCount}"
                        },
                        state = progressState,
                        completedColor = semantics.optimalGreen
                    )
                }
            }
        }
    }
}

/**
 * Single-line full-name fitting title for Today overview rows:
 * - Styles trailing parenthetical equipment tags (`(Machine)`, `(Cable)`, `(Dumbbell)`, `(Smith)`)
 *   at a muted proportional weight/size matching Focused Mode.
 * - Starts at `15.5.sp` (`FontWeight.SemiBold`, `letterSpacing = -0.3.sp`) and gently steps down
 *   in `0.5.sp` increments down to `13.sp` when needed so long lift names fit completely on 1 line,
 *   falling back cleanly to `maxLines = 2` only if a name still overflows at `13.sp`.
 */
@Composable
private fun LiveHeroSessionClockText(
    startedAtEpochMs: Long?,
    completedSets: Int,
    totalSets: Int,
    color: Color
) {
    var nowMs by remember(startedAtEpochMs) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAtEpochMs) {
        if (startedAtEpochMs != null) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }
    val elapsedSec = if (startedAtEpochMs != null) {
        ((nowMs - startedAtEpochMs).coerceAtLeast(0L) / 1_000L).toInt()
    } else {
        0
    }
    Text(
        text = "${WorkoutSessionLifecycle.formatLiveClock(elapsedSec)} · $completedSets/$totalSets sets",
        style = MaterialTheme.typography.bodySmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum"
        ),
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * Single-line exercise title in Stage 1 Overview:
 * - Renders trailing parenthetical equipment tags (`(Machine)`, `(Cable)`, etc.) slightly smaller and muted.
 * - Uses single-pass Foundation `TextAutoSize.StepBased` (`15.5.sp` -> `12.5.sp`) so long titles fit cleanly
 *   on one line with uniform row heights and zero multi-pass `onTextLayout` recompositions.
 */
@Composable
private fun AutoFitOverviewExerciseTitle(
    displayName: String,
    primaryColor: Color,
    modifier: Modifier = Modifier
) {
    val splitTitle = remember(displayName) {
        TrainingCalculators.splitTrailingEquipmentTag(displayName)
    }
    val styledTitle = remember(splitTitle, primaryColor) {
        buildAnnotatedString {
            append(splitTitle.baseName)
            if (splitTitle.equipmentSuffix != null) {
                append(" ")
                withStyle(
                    SpanStyle(
                        fontSize = 0.78.em,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.sp,
                        color = primaryColor.copy(alpha = 0.55f)
                    )
                ) {
                    append(splitTitle.equipmentSuffix)
                }
            }
        }
    }
    val baseStyle = MaterialTheme.typography.titleSmall.copy(
        fontSize = 15.5.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp,
        color = primaryColor
    )

    BasicText(
        text = styledTitle,
        style = baseStyle,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(
            minFontSize = 12.5.sp,
            maxFontSize = 15.5.sp,
            stepSize = 0.5.sp
        ),
        modifier = modifier
    )
}
