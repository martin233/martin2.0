package com.martin.fitness.ui.screens.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.martin.fitness.data.local.CardioPlyoLogEntity
import com.martin.fitness.domain.CardioSessionType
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
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.LocalSemanticColors
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic

/**
 * Stage 1 Hero Summary Header:
 * Left column shows exercise/set counts, session status, and the primary ColorOS 17 CTA
 * (`Start Workout` / `Resume Workout` + `Finish` / emerald `Completed · Xm` banner).
 * Right column renders the 120Hz-cached Front & Back [DualMuscleSilhouette].
 */
@Composable
internal fun WorkoutOverviewHeroCard(
    exerciseCount: Int,
    completedSets: Int,
    totalSets: Int,
    muscleGroups: List<MuscleGroup>,
    phase: WorkoutSessionPhase,
    elapsedSeconds: Int,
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
                                Text(
                                    text = "${WorkoutSessionLifecycle.formatLiveClock(elapsedSeconds)} · $completedSets/$totalSets sets",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = primaryInk,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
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
                                Text(
                                    text = "Completed · ${SessionStatsCalculator.formatDurationShort(elapsedSeconds)}",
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                            Box(
                                modifier = Modifier
                                    .height(38.dp)
                                    .colorOsInteractiveSurface(
                                        shape = pillShape,
                                        backgroundColor = fieldBg,
                                        contourStyle = ColorOsContourStyle.RECESSED_PILL,
                                        motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                        haptic = IrisHaptic.Tap,
                                        withGlow = true,
                                        onClick = onFinishClick
                                    )
                                    .padding(horizontal = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Finish",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryInk,
                                    maxLines = 1,
                                    softWrap = false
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
                                    text = "$completedSets/$totalSets sets · Tap to review",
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
    primerEntries: List<CardioPlyoLogEntity> = emptyList(),
    activeWeek: Int = 1,
    onOpenCardioTab: () -> Unit = {},
    onSelectExercise: (Int) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val semantics = LocalSemanticColors.current
    val wave = TrainingCalculators.weekWaveSpec(activeWeek)
    val hairlineColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.06f)

    MartinCard(contentPadding = PaddingValues(vertical = 4.dp)) {
        // Integrated Primer Rows (Wednesday Plyo Primer / Monday Optional Sprints) at top of the list
        primerEntries.forEachIndexed { primerIdx, entry ->
            if (primerIdx > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 64.dp, end = 16.dp),
                    thickness = 0.6.dp,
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
                    .colorOsInteractiveSurface(
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = Color.Transparent,
                        contourStyle = ColorOsContourStyle.NONE,
                        motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                        haptic = IrisHaptic.Tap,
                        withGlow = true,
                        onClick = onOpenCardioTab
                    )
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (entry.isCompleted) Icons.Rounded.Check else Icons.Rounded.Bolt,
                        contentDescription = title,
                        tint = badgeFg,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = IrisTheme.colors.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = IrisTheme.colors.contentSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        exercises.forEachIndexed { index, item ->
            if (index > 0 || primerEntries.isNotEmpty()) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = 64.dp, end = 16.dp),
                    thickness = 0.6.dp,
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .colorOsInteractiveSurface(
                        shape = RoundedCornerShape(16.dp),
                        backgroundColor = Color.Transparent,
                        contourStyle = ColorOsContourStyle.NONE,
                        motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                        haptic = IrisHaptic.Tap,
                        withGlow = true,
                        onClick = { onSelectExercise(index) }
                    )
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Leading squircle badge: emerald ✓ when complete, subtle amber star/dot for ★ TOP anchors, else index
                val badgeBg = when {
                    item.isAllCompleted -> semantics.optimalGreen
                    exercise.isTopSetAnchor -> semantics.topSetAmberContainer
                    else -> IrisTheme.colors.field
                }
                val badgeFg = when {
                    item.isAllCompleted -> Color.White
                    exercise.isTopSetAnchor -> semantics.topSetAmberOnContainer
                    else -> IrisTheme.colors.contentSecondary
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.isAllCompleted) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Completed",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    } else {
                        Text(
                            text = if (exercise.isTopSetAnchor) "★" else "${index + 1}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = badgeFg,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Center: Title + compact protocol subtitle + optional progression/swap pill
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.displayName,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = IrisTheme.colors.content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${exercise.muscleGroup.displayName} · $repSchemeText · $restLabel",
                        style = MaterialTheme.typography.bodySmall,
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

                // Trailing progress + chevron
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (item.isAllCompleted) {
                            "${item.completedSetCount}/${item.effectiveSetCount} ✓"
                        } else {
                            "${item.completedSetCount}/${item.effectiveSetCount}"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (item.isAllCompleted) semantics.optimalGreen else IrisTheme.colors.contentSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Open ${item.displayName}",
                        tint = IrisTheme.colors.contentTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
