package com.martin.fitness.ui.screens.today

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.martin.fitness.domain.Estimated1RmCalculator
import com.martin.fitness.domain.SessionStatsCalculator
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.domain.WorkoutSessionLifecycle
import com.martin.fitness.domain.WorkoutSessionPhase
import com.martin.fitness.ui.components.AdaptiveBottomSheet
import com.martin.fitness.ui.components.AdaptiveDialog
import com.martin.fitness.ui.components.ColorOsContourStyle
import com.martin.fitness.ui.components.ColorOsMotionMode
import com.martin.fitness.ui.components.CompactNumberPillField
import com.martin.fitness.ui.components.IrisSetCheckButton
import com.martin.fitness.ui.components.MartinCard
import com.martin.fitness.ui.components.SemanticBadge
import com.martin.fitness.ui.components.colorOsInteractiveSurface
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.LocalSemanticColors
import com.martin.fitness.ui.timer.RestTimerState
import dev.irisui.content.IrisCard
import dev.irisui.content.IrisDivider
import dev.irisui.content.IrisFloatingNextPill
import dev.irisui.content.IrisProgressCounterPill
import dev.irisui.content.IrisProgressState
import dev.irisui.content.IrisProgressStatusBadge
import dev.irisui.content.IrisRollingText
import dev.irisui.core.IrisIcon
import dev.irisui.core.IrisText
import dev.irisui.core.IrisTheme
import dev.irisui.core.OverlayPortal
import dev.irisui.effects.GlassDefaults
import dev.irisui.effects.IrisHaptic
import dev.irisui.effects.buttonRim
import dev.irisui.effects.glass
import dev.irisui.inputs.IrisProgressBar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun FocusedExerciseOverlay(
    splitTitle: String,
    exercises: List<TodayExerciseUiItem>,
    initialIndex: Int,
    isDeloadWeek: Boolean,
    weekTargetRirHint: String = "—",
    sessionPhase: WorkoutSessionPhase,
    sessionStartedAtEpochMs: Long?,
    timerState: RestTimerState,
    onClose: () -> Unit,
    onStartWorkout: () -> Unit,
    onFinishWorkoutClick: () -> Unit,
    onOpenSessionMenu: () -> Unit,
    onUpdateSet: (TodayExerciseUiItem, Int, Double?, Int?, Double?, Boolean, Boolean) -> Unit,
    onUpdateWarmupSet: (TodayExerciseUiItem, Int, Double?, Int?, Boolean) -> Unit,
    onAddWarmupSet: (TodayExerciseUiItem, Boolean) -> Unit,
    onDeleteWarmupSet: (TodayExerciseUiItem, Int) -> Unit,
    onApplyBackOff: (TodayExerciseUiItem) -> Unit,
    onFillLastWeek: (TodayExerciseUiItem) -> Unit,
    onFillDeload: (TodayExerciseUiItem) -> Unit,
    onCycleWeightStep: (TodayExerciseUiItem) -> Unit,
    onResetExerciseSets: (TodayExerciseUiItem) -> Unit,
    onOpenToolsSheet: (TodayExerciseUiItem, Double?, Boolean) -> Unit,
    onOpenSmartSwap: (TodayExerciseUiItem) -> Unit,
    onOpenExerciseDetail: (TodayExerciseUiItem) -> Unit,
    onOpenHistorySheet: (TodayExerciseUiItem) -> Unit,
    onStartManualRestTimer: (TodayExerciseUiItem, Int?) -> Unit,
    onAdjustTimer: (Int) -> Unit,
    onToggleTimerPause: () -> Unit,
    onDismissTimer: () -> Unit
) {
    if (exercises.isEmpty()) return

    val safeInitial = initialIndex.coerceIn(0, exercises.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { exercises.size })
    val chipListState = rememberLazyListState(initialFirstVisibleItemIndex = safeInitial)
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current

    var resetCandidate by remember { mutableStateOf<TodayExerciseUiItem?>(null) }
    var exerciseMenuTarget by remember { mutableStateOf<TodayExerciseUiItem?>(null) }
    var exerciseMenuWeight by remember { mutableStateOf<Double?>(null) }
    var lastExerciseMenuTarget by remember { mutableStateOf<TodayExerciseUiItem?>(null) }
    if (exerciseMenuTarget != null) {
        lastExerciseMenuTarget = exerciseMenuTarget
    }
    var showRestPresetsSheet by remember { mutableStateOf(false) }
    var showJumpSheet by remember { mutableStateOf(false) }
    var nextRemainingPromptIdx by remember { mutableStateOf<Int?>(null) }
    var prevCompletionById by remember {
        mutableStateOf(exercises.associate { it.exercise.id to it.isAllCompleted })
    }

    // Live elapsed workout clock for the compact top bar
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(sessionPhase, sessionStartedAtEpochMs) {
        if (sessionPhase == WorkoutSessionPhase.ACTIVE && sessionStartedAtEpochMs != null) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }
    val elapsedSeconds = if (sessionPhase == WorkoutSessionPhase.ACTIVE && sessionStartedAtEpochMs != null) {
        ((nowMs - sessionStartedAtEpochMs).coerceAtLeast(0L) / 1000L).toInt()
    } else {
        0
    }

    // Safeguard 1: Clear IME focus on page switch & auto-center the top exercise strip without scroll loops.
    LaunchedEffect(pagerState.currentPage) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        nextRemainingPromptIdx = null
        val page = pagerState.currentPage.coerceIn(0, exercises.lastIndex)
        chipListState.animateScrollToItem(index = page, scrollOffset = -48)
    }

    // Detect when the currently visible exercise finishes its final working set and suggest next remaining.
    val completionSignature = exercises.map { it.exercise.id to it.isAllCompleted }
    LaunchedEffect(completionSignature) {
        val currentIdx = pagerState.currentPage.coerceIn(0, exercises.lastIndex)
        val current = exercises.getOrNull(currentIdx)
        val wasComplete = current?.let { prevCompletionById[it.exercise.id] } ?: false
        if (current != null && !wasComplete && current.isAllCompleted) {
            val nextIdx = exercises.indices.firstOrNull { it > currentIdx && !exercises[it].isAllCompleted }
                ?: exercises.indices.firstOrNull { it < currentIdx && !exercises[it].isAllCompleted }
            nextRemainingPromptIdx = nextIdx
        } else if (exercises.all { it.isAllCompleted }) {
            nextRemainingPromptIdx = null
        } else if (nextRemainingPromptIdx != null) {
            val target = exercises.getOrNull(nextRemainingPromptIdx!!)
            if (target == null || target.isAllCompleted) {
                nextRemainingPromptIdx = null
            }
        }
        prevCompletionById = exercises.associate { it.exercise.id to it.isAllCompleted }
    }

    val completedExercisesCount = exercises.count { it.isAllCompleted }
    val workoutProgressState = when {
        completedExercisesCount >= exercises.size -> IrisProgressState.COMPLETED
        completedExercisesCount > 0 || exercises.any { it.completedSetCount > 0 } -> IrisProgressState.IN_PROGRESS
        else -> IrisProgressState.NOT_STARTED
    }

    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val currentExercise = exercises.getOrNull(pagerState.currentPage) ?: exercises.first()
    val overlayMotion = IrisTheme.motion
    val enterProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enterProgress.animateTo(1f, overlayMotion.pageSpec())
    }

    OverlayPortal {
        BackHandler(enabled = true) {
            focusManager.clearFocus(force = true)
            onClose()
        }

        // Safeguard 2: Opaque IrisTheme.colors.background (#000000 in AMOLED), system insets & tap consumption.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = enterProgress.value.coerceIn(0f, 1f)
                    alpha = p
                    translationY = (1f - p) * 44.dp.toPx()
                    val s = 0.975f + 0.025f * p
                    scaleX = s
                    scaleY = s
                }
                .background(IrisTheme.colors.background)
                .pointerInput(Unit) {
                    // Consume any stray background taps so underlying Overview never receives them.
                }
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Subtle top handle pill
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(IrisTheme.colors.contentTertiary)
                    )
                }

                // Compact Top Bar: ← SplitTitle + X/Y done pill | Elapsed + Finish | ... Session Menu
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .colorOsInteractiveSurface(
                                    shape = CircleShape,
                                    backgroundColor = IrisTheme.colors.field,
                                    contourStyle = ColorOsContourStyle.RECESSED_PILL,
                                    motionMode = ColorOsMotionMode.NONE,
                                    haptic = IrisHaptic.Tap,
                                    withGlow = true,
                                    onClick = {
                                        focusManager.clearFocus(force = true)
                                        onClose()
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to $splitTitle overview",
                                tint = IrisTheme.colors.content,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IrisProgressCounterPill(
                            text = "$completedExercisesCount/${exercises.size} done",
                            state = workoutProgressState,
                            showChevron = true,
                            completedColor = LocalSemanticColors.current.optimalGreen,
                            onClick = {
                                focusManager.clearFocus(force = true)
                                showJumpSheet = true
                            }
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (sessionPhase == WorkoutSessionPhase.ACTIVE) {
                            Text(
                                text = WorkoutSessionLifecycle.formatLiveClock(elapsedSeconds),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = IrisTheme.colors.contentSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                            Box(
                                modifier = Modifier
                                    .colorOsInteractiveSurface(
                                        shape = IrisTheme.shapes.pill,
                                        backgroundColor = IrisTheme.colors.accent,
                                        contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                                        motionMode = ColorOsMotionMode.NONE,
                                        haptic = IrisHaptic.Confirm,
                                        withGlow = true,
                                        onClick = onFinishWorkoutClick
                                    )
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Finish",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        } else if (sessionPhase == WorkoutSessionPhase.IDLE) {
                            Box(
                                modifier = Modifier
                                    .colorOsInteractiveSurface(
                                        shape = IrisTheme.shapes.pill,
                                        backgroundColor = IrisTheme.colors.accent,
                                        contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                                        motionMode = ColorOsMotionMode.NONE,
                                        haptic = IrisHaptic.Confirm,
                                        withGlow = true,
                                        onClick = onStartWorkout
                                    )
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Start",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (sessionPhase != WorkoutSessionPhase.IDLE) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .colorOsInteractiveSurface(
                                        shape = CircleShape,
                                        backgroundColor = IrisTheme.colors.field,
                                        contourStyle = ColorOsContourStyle.RECESSED_PILL,
                                        motionMode = ColorOsMotionMode.NONE,
                                        haptic = IrisHaptic.Tap,
                                        withGlow = true,
                                        onClick = {
                                            focusManager.clearFocus(force = true)
                                            onOpenSessionMenu()
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "Session options",
                                    tint = IrisTheme.colors.content,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                // Horizontal Exercise Switcher Pill Strip
                LazyRow(
                    state = chipListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 10.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(exercises, key = { _, ex -> ex.exercise.id }) { idx, ex ->
                        val isSelected = idx == pagerState.currentPage
                        val semantics = LocalSemanticColors.current
                        val isDark = LocalIsDarkTheme.current
                        val chipState = when {
                            ex.isAllCompleted -> IrisProgressState.COMPLETED
                            ex.completedSetCount > 0 -> IrisProgressState.IN_PROGRESS
                            else -> IrisProgressState.NOT_STARTED
                        }
                        val targetBg = when {
                            isSelected -> IrisTheme.colors.accent
                            chipState == IrisProgressState.COMPLETED -> semantics.optimalGreenContainer
                            chipState == IrisProgressState.IN_PROGRESS ->
                                IrisTheme.colors.accent.copy(alpha = if (isDark) 0.20f else 0.13f)
                            else -> IrisTheme.colors.field
                        }
                        val targetFg = when {
                            isSelected -> Color.White
                            chipState == IrisProgressState.COMPLETED -> semantics.optimalGreenOnContainer
                            chipState == IrisProgressState.IN_PROGRESS -> IrisTheme.colors.accentText
                            else -> IrisTheme.colors.contentSecondary
                        }
                        val bg by animateColorAsState(
                            targetValue = targetBg,
                            animationSpec = IrisTheme.motion.fade(),
                            label = "stripChipBg"
                        )
                        val fg by animateColorAsState(
                            targetValue = targetFg,
                            animationSpec = IrisTheme.motion.fade(),
                            label = "stripChipFg"
                        )
                        val chipTitle = remember(ex.displayName) {
                            ex.displayName
                                .replace(Regex("\\s*\\([^)]*\\)"), "")
                                .trim()
                                .ifEmpty { ex.displayName.trim() }
                        }
                        Row(
                            modifier = Modifier
                                .height(34.dp)
                                .colorOsInteractiveSurface(
                                    shape = IrisTheme.shapes.pill,
                                    backgroundColor = bg,
                                    contourStyle = when {
                                        isSelected -> ColorOsContourStyle.ACCENT_PRIMARY
                                        chipState == IrisProgressState.COMPLETED -> ColorOsContourStyle.COMPLETED_EMERALD
                                        chipState == IrisProgressState.IN_PROGRESS -> ColorOsContourStyle.ACCENT_PRIMARY
                                        else -> ColorOsContourStyle.RECESSED_PILL
                                    },
                                    motionMode = ColorOsMotionMode.HORIZONTAL_ROW_SAFE,
                                    haptic = IrisHaptic.Selection,
                                    withGlow = true,
                                    onClick = {
                                        scope.launch {
                                            chipListState.animateScrollToItem(index = idx, scrollOffset = -48)
                                            pagerState.animateScrollToPage(idx)
                                        }
                                    }
                                )
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (chipState == IrisProgressState.IN_PROGRESS) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) Color.White else IrisTheme.colors.accent)
                                )
                            }
                            Text(
                                text = "${idx + 1} · $chipTitle",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected || chipState == IrisProgressState.IN_PROGRESS) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Medium
                                    },
                                    fontFeatureSettings = "tnum"
                                ),
                                color = fg,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (chipState == IrisProgressState.COMPLETED) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Complete",
                                    tint = fg,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else if (ex.exercise.isTopSetAnchor) {
                                Text(
                                    text = "★",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) Color.White else semantics.topSetAmber,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Bidirectional HorizontalPager for 120Hz left/right swiping between lifts
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    beyondViewportPageCount = 1
                ) { pageIndex ->
                    val item = exercises[pageIndex]
                    FocusedExercisePage(
                        item = item,
                        isDeloadWeek = isDeloadWeek,
                        weekTargetRirHint = weekTargetRirHint,
                        onUpdateSet = { setNum, w, r, rir, done, startTimer ->
                            onUpdateSet(item, setNum, w, r, rir, done, startTimer)
                        },
                        onUpdateWarmupSet = { setNum, w, r, done ->
                            onUpdateWarmupSet(item, setNum, w, r, done)
                        },
                        onAddWarmupSet = { seed -> onAddWarmupSet(item, seed) },
                        onDeleteWarmupSet = { setNum -> onDeleteWarmupSet(item, setNum) },
                        onApplyBackOff = { onApplyBackOff(item) },
                        onCycleWeightStep = { onCycleWeightStep(item) },
                        onOpenExerciseDetail = {
                            focusManager.clearFocus(force = true)
                            onOpenExerciseDetail(item)
                        },
                        onOpenExerciseMenu = { weight ->
                            focusManager.clearFocus(force = true)
                            exerciseMenuTarget = item
                            exerciseMenuWeight = weight
                        },
                        onOpenToolsSheet = { weight, openPlates ->
                            onOpenToolsSheet(item, weight, openPlates)
                        },
                        onOpenHistorySheet = { onOpenHistorySheet(item) }
                    )
                }
            }

            // Floating Bottom Stack: optional "Next remaining" smart pill + Rest Timer Control
            if (!isImeVisible) {
                val nextIdx = nextRemainingPromptIdx
                val nextItem = nextIdx?.let { exercises.getOrNull(it) }?.takeIf { !it.isAllCompleted }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedVisibility(
                        visible = nextItem != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        if (nextItem != null) {
                            val cleanName = remember(nextItem.displayName) {
                                nextItem.displayName
                                    .replace(Regex("\\s*\\([^)]*\\)"), "")
                                    .trim()
                            }
                            IrisFloatingNextPill(
                                prefix = "Next remaining:",
                                targetLabel = cleanName,
                                onClick = {
                                    nextRemainingPromptIdx = null
                                    scope.launch { pagerState.animateScrollToPage(nextIdx!!) }
                                },
                                onDismiss = { nextRemainingPromptIdx = null }
                            )
                        }
                    }

                    FocusedFloatingRestControl(
                        timer = timerState,
                        currentExercise = currentExercise,
                        onStartRestTimer = { seconds -> onStartManualRestTimer(currentExercise, seconds) },
                        onOpenRestPresets = {
                            focusManager.clearFocus(force = true)
                            showRestPresetsSheet = true
                        },
                        onAdjustTimer = onAdjustTimer,
                        onTogglePause = onToggleTimerPause,
                        onDismissTimer = onDismissTimer
                    )
                }
            }
        }
    }

    // Hoisted OUTSIDE OverlayPortal so LocalOverlayHost is valid and sheets/dialogs stack cleanly above FocusedExerciseOverlay.
    FocusedExerciseJumpSheet(
        visible = showJumpSheet,
        splitTitle = splitTitle,
        exercises = exercises,
        currentPageIndex = pagerState.currentPage,
        onSelectExercise = { targetIndex ->
            showJumpSheet = false
            nextRemainingPromptIdx = null
            scope.launch { pagerState.animateScrollToPage(targetIndex) }
        },
        onDismiss = { showJumpSheet = false }
    )
    FocusedExerciseActionsSheet(
        visible = exerciseMenuTarget != null,
        item = exerciseMenuTarget ?: lastExerciseMenuTarget,
        isDeloadWeek = isDeloadWeek,
        onOpenFormCuesAndNotes = { target ->
            exerciseMenuTarget = null
            onOpenToolsSheet(target, exerciseMenuWeight, false)
        },
        onOpenPlateCalculator = { target ->
            exerciseMenuTarget = null
            onOpenToolsSheet(target, exerciseMenuWeight, true)
        },
        onOpenSwapExercise = { target ->
            exerciseMenuTarget = null
            onOpenSmartSwap(target)
        },
        onOpenFullHistory = { target ->
            exerciseMenuTarget = null
            onOpenHistorySheet(target)
        },
        onFillDeload = { target ->
            exerciseMenuTarget = null
            onFillDeload(target)
        },
        onFillLastWeek = { target ->
            exerciseMenuTarget = null
            onFillLastWeek(target)
        },
        onRequestResetSets = { target ->
            exerciseMenuTarget = null
            resetCandidate = target
        },
        onDismiss = { exerciseMenuTarget = null }
    )

    FocusedRestPresetsSheet(
        visible = showRestPresetsSheet,
        defaultRestSeconds = currentExercise.exercise.restSeconds,
        onSelectPreset = { seconds ->
            showRestPresetsSheet = false
            onStartManualRestTimer(currentExercise, seconds)
        },
        onDismiss = { showRestPresetsSheet = false }
    )

    // Safeguard 3: Confirmation dialog before Reset Sets
    val pendingReset = resetCandidate
    AdaptiveDialog(
        visible = pendingReset != null,
        onDismissRequest = { resetCandidate = null },
        title = "Reset Sets?",
        message = "Clear all logged working and warm-up sets for ${pendingReset?.displayName.orEmpty()} today?",
        confirmText = "Reset",
        destructive = true,
        onConfirm = {
            pendingReset?.let(onResetExerciseSets)
            resetCandidate = null
        }
    )
}

@Composable
private fun FocusedExercisePage(
    item: TodayExerciseUiItem,
    isDeloadWeek: Boolean,
    weekTargetRirHint: String,
    onUpdateSet: (Int, Double?, Int?, Double?, Boolean, Boolean) -> Unit,
    onUpdateWarmupSet: (Int, Double?, Int?, Boolean) -> Unit,
    onAddWarmupSet: (Boolean) -> Unit,
    onDeleteWarmupSet: (Int) -> Unit,
    onApplyBackOff: () -> Unit,
    onCycleWeightStep: () -> Unit,
    onOpenExerciseDetail: () -> Unit,
    onOpenExerciseMenu: (Double?) -> Unit,
    onOpenToolsSheet: (Double?, Boolean) -> Unit,
    onOpenHistorySheet: () -> Unit
) {
    val exercise = item.exercise
    val isDark = LocalIsDarkTheme.current
    val semantics = LocalSemanticColors.current
    val haptics = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val weightStepKg = exercise.weightStepKg.takeIf { it > 0.0 } ?: 2.5
    var warmupsExpanded by remember(exercise.id) { mutableStateOf(item.warmupSets.isNotEmpty()) }

    // Default active set = first incomplete set (or Set 1 if all are complete)
    val firstIncompleteSetNum = item.sets.firstOrNull { !it.isCompleted }?.setNumber
    var activeSetNumber by remember(exercise.id) {
        mutableIntStateOf(firstIncompleteSetNum ?: (item.sets.firstOrNull()?.setNumber ?: 1))
    }
    var focusedField by remember(exercise.id) { mutableStateOf(FocusedSetField.WEIGHT) }

    val activeRow = item.sets.firstOrNull { it.setNumber == activeSetNumber }
    val currentWeightForPlates = activeRow?.weightKg
        ?: activeRow?.ghostWeightKg
        ?: item.sets.firstOrNull()?.weightKg
        ?: item.sets.firstOrNull()?.ghostWeightKg

    val restLabel = if (exercise.topSetRestSeconds != null) {
        "${exercise.restSeconds}–${exercise.topSetRestSeconds}s"
    } else {
        "${exercise.restSeconds}s"
    }
    val repSchemeText = if (
        exercise.repRangeLabel.contains('×') ||
        exercise.repRangeLabel.contains('x', ignoreCase = true)
    ) {
        exercise.repRangeLabel
    } else {
        "${item.effectiveSetCount}×${exercise.repRangeLabel}"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Focused Exercise Header
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.displayName,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 21.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = IrisTheme.colors.content
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = buildString {
                            append("${exercise.muscleGroup.displayName} · $repSchemeText · $restLabel")
                            if (exercise.tempoOrNote?.contains("pause", ignoreCase = true) == true) {
                                append(" · 2s pause")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = IrisTheme.colors.contentSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Compact circular ⓘ (1-tap How-To) + ... (exercise actions) buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .colorOsInteractiveSurface(
                                shape = CircleShape,
                                backgroundColor = IrisTheme.colors.field,
                                contourStyle = ColorOsContourStyle.RECESSED_PILL,
                                motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                haptic = IrisHaptic.Tap,
                                withGlow = true,
                                onClick = onOpenExerciseDetail
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "How-to and form guide",
                            tint = IrisTheme.colors.content,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .colorOsInteractiveSurface(
                                shape = CircleShape,
                                backgroundColor = IrisTheme.colors.field,
                                contourStyle = ColorOsContourStyle.RECESSED_PILL,
                                motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                haptic = IrisHaptic.Tap,
                                withGlow = true,
                                onClick = { onOpenExerciseMenu(currentWeightForPlates) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "Exercise menu",
                            tint = IrisTheme.colors.content,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Status / Warm-up / Machine Note Chips Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Interactive Warm-up Toggle Pill
                Row(
                    modifier = Modifier
                        .colorOsInteractiveSurface(
                            shape = IrisTheme.shapes.pill,
                            backgroundColor = IrisTheme.colors.field,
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
                        tint = IrisTheme.colors.contentSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = when {
                            item.warmupSets.isEmpty() -> "Warm-up"
                            item.warmupSets.size == 1 -> "1 warm-up set"
                            else -> "${item.warmupSets.size} warm-up sets"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = IrisTheme.colors.contentSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (warmupsExpanded && item.warmupSets.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .colorOsInteractiveSurface(
                                shape = IrisTheme.shapes.pill,
                                backgroundColor = IrisTheme.colors.accent.copy(alpha = 0.14f),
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
                            color = IrisTheme.colors.accent,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                if (exercise.isTopSetAnchor) {
                    SemanticBadge(
                        text = "★ TOP",
                        containerColor = semantics.topSetAmberContainer,
                        contentColor = semantics.topSetAmberOnContainer
                    )
                }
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

            if (exercise.machineNote.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.clickable { onOpenToolsSheet(currentWeightForPlates, false) }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Machine note",
                        tint = IrisTheme.colors.accent,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = exercise.machineNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = IrisTheme.colors.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Expandable Warm-Up Rows (smooth animateContentSize)
        Column(modifier = Modifier.fillMaxWidth().animateContentSize()) {
            if (warmupsExpanded && item.warmupSets.isNotEmpty()) {
                MartinCard(contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item.warmupSets.forEach { wRow ->
                            FocusedWarmupRow(
                                row = wRow,
                                onUpdate = { w, r, done -> onUpdateWarmupSet(wRow.setNumber, w, r, done) },
                                onDelete = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDeleteWarmupSet(wRow.setNumber)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Back-Off Target Callout Card (preserving non-breaking space & translucent amber Fill Sets pill)
        if (exercise.isTopSetAnchor && item.suggestedBackOffKg != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(semantics.topSetAmberContainer)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Back-Off Target: ${TrainingCalculators.formatWeight(item.suggestedBackOffKg)}\u00A0kg",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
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
                        .buttonRim(CircleShape, strength = 0.22f)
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

        // 2. Focused Set Table (# | KG | REPS | RIR | 1RM | ✓)
        MartinCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)) {
            // Table Column Header (matched 8.dp horizontal padding & centered 1RM alignment)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#",
                    style = MaterialTheme.typography.labelSmall,
                    color = IrisTheme.colors.contentTertiary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(22.dp)
                )
                Text(
                    text = "KG",
                    style = MaterialTheme.typography.labelSmall,
                    color = IrisTheme.colors.contentTertiary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(1.18f)
                )
                Text(
                    text = "REPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = IrisTheme.colors.contentTertiary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(1.12f)
                )
                Text(
                    text = "RIR",
                    style = MaterialTheme.typography.labelSmall,
                    color = IrisTheme.colors.contentTertiary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(0.68f)
                )
                Text(
                    text = "1RM",
                    style = MaterialTheme.typography.labelSmall,
                    color = IrisTheme.colors.contentTertiary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(44.dp)
                )
                Spacer(Modifier.width(44.dp))
            }

            Spacer(Modifier.height(6.dp))

            Column(
                modifier = Modifier.animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item.sets.forEach { row ->
                    val isActive = row.setNumber == activeSetNumber
                    if (isActive) {
                        FocusedActiveSetPill(
                            row = row,
                            weightStepKg = weightStepKg,
                            weekTargetRirHint = weekTargetRirHint,
                            focusedField = focusedField,
                            onFocusField = { focusedField = it },
                            onUpdate = { w, r, rir, done, startTimer ->
                                val newlyCompleted = done && !row.isCompleted
                                onUpdateSet(row.setNumber, w, r, rir, done, startTimer)
                                if (newlyCompleted) {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                    val nextIncomplete = item.sets.firstOrNull {
                                        it.setNumber > row.setNumber && !it.isCompleted
                                    } ?: item.sets.firstOrNull {
                                        it.setNumber != row.setNumber && !it.isCompleted
                                    }
                                    if (nextIncomplete != null) {
                                        activeSetNumber = nextIncomplete.setNumber
                                        focusedField = FocusedSetField.WEIGHT
                                    }
                                }
                            },
                            onCycleWeightStep = onCycleWeightStep,
                            onOpenPlateCalculator = { w -> onOpenToolsSheet(w, true) }
                        )
                    } else if (row.isCompleted) {
                        FocusedCompletedSetRow(
                            row = row,
                            onClick = {
                                activeSetNumber = row.setNumber
                                focusedField = FocusedSetField.WEIGHT
                            }
                        )
                    } else {
                        FocusedUpcomingSetRow(
                            row = row,
                            onClick = {
                                activeSetNumber = row.setNumber
                                focusedField = FocusedSetField.WEIGHT
                            }
                        )
                    }
                }
            }
        }

        // 3. Inline Last-Session History Card
        FocusedLastSessionCard(
            history = item.lastSessionHistory,
            onOpenFullHistory = onOpenHistorySheet
        )
    }
}

private enum class FocusedSetField { WEIGHT, REPS, RIR }

@Composable
private fun FocusedActiveSetPill(
    row: TodaySetUiRow,
    weightStepKg: Double,
    weekTargetRirHint: String,
    focusedField: FocusedSetField,
    onFocusField: (FocusedSetField) -> Unit,
    onUpdate: (Double?, Int?, Double?, Boolean, Boolean) -> Unit,
    onCycleWeightStep: () -> Unit,
    onOpenPlateCalculator: (Double?) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val semantics = LocalSemanticColors.current
    val haptics = LocalHapticFeedback.current
    val accent = IrisTheme.colors.accent

    var weightText by remember(row.setNumber, row.weightKg) {
        mutableStateOf(row.weightKg?.let { TrainingCalculators.formatWeight(it) } ?: "")
    }
    var repsText by remember(row.setNumber, row.reps) {
        mutableStateOf(row.reps?.toString() ?: "")
    }
    var rirText by remember(row.setNumber, row.rir) {
        mutableStateOf(row.rir?.let { TrainingCalculators.formatWeight(it) } ?: "")
    }

    val weightPlaceholder = row.ghostWeightKg?.let { TrainingCalculators.formatWeight(it) } ?: "kg"
    val repsPlaceholder = row.ghostReps?.toString() ?: row.targetRepRange.substringBefore(" ")
    val live1RmText = Estimated1RmCalculator.format(
        weightKg = weightText.toDoubleOrNull() ?: row.ghostWeightKg,
        reps = repsText.toIntOrNull() ?: row.ghostReps
    )
    val isGhost1Rm = weightText.toDoubleOrNull() == null || repsText.toIntOrNull() == null
    val stepLabel = TrainingCalculators.formatWeight(weightStepKg)

    val stepWeightBy: (Double) -> Unit = { delta ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val current = weightText.toDoubleOrNull() ?: row.ghostWeightKg ?: 0.0
        val updated = (current + delta).coerceAtLeast(0.0)
        val formatted = TrainingCalculators.formatWeight(updated)
        weightText = formatted
        onUpdate(updated, repsText.toIntOrNull(), rirText.toDoubleOrNull(), row.isCompleted, false)
    }

    val stepRepsBy: (Int) -> Unit = { delta ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val current = repsText.toIntOrNull() ?: row.ghostReps ?: 0
        val updated = (current + delta).coerceAtLeast(0)
        repsText = updated.toString()
        onUpdate(weightText.toDoubleOrNull(), updated, rirText.toDoubleOrNull(), row.isCompleted, false)
    }

    val applyQuickRir: (Int) -> Unit = { value ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        rirText = value.toString()
        onUpdate(weightText.toDoubleOrNull(), repsText.toIntOrNull(), value.toDouble(), row.isCompleted, false)
    }

    val onToggleCompleted: (Boolean) -> Unit = { checked ->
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
            if (repsText.isEmpty() && committedReps != null) {
                repsText = committedReps.toString()
            }
        }
        // Safeguard 3: only trigger rest timer when transitioning unchecked -> checked
        onUpdate(committedWeight, committedReps, rirText.toDoubleOrNull(), checked, checked && !row.isCompleted)
    }

    val activeShape = RoundedCornerShape(18.dp)
    val activeBg = accent.copy(alpha = if (isDark) 0.14f else 0.08f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(activeShape)
            .background(activeBg)
            .buttonRim(activeShape, strength = if (isDark) 0.24f else 0.18f)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Active Set Row: # | KG | REPS | RIR | 1RM | ✓
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(22.dp)
                    .height(22.dp)
                    .clip(CircleShape)
                    .background(if (row.isTopSet) semantics.topSetAmber else accent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${row.setNumber}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false
                )
            }

            CompactNumberPillField(
                value = weightText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() || it == '.' }
                    weightText = clean
                    onUpdate(clean.toDoubleOrNull(), repsText.toIntOrNull(), rirText.toDoubleOrNull(), row.isCompleted, false)
                },
                placeholder = weightPlaceholder,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                onFocusChange = { if (it) onFocusField(FocusedSetField.WEIGHT) },
                highlighted = focusedField == FocusedSetField.WEIGHT,
                horizontalPadding = 5.dp,
                modifier = Modifier.weight(1.18f)
            )

            CompactNumberPillField(
                value = repsText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() }
                    repsText = clean
                    onUpdate(weightText.toDoubleOrNull(), clean.toIntOrNull(), rirText.toDoubleOrNull(), row.isCompleted, false)
                },
                placeholder = repsPlaceholder,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                onFocusChange = { if (it) onFocusField(FocusedSetField.REPS) },
                highlighted = focusedField == FocusedSetField.REPS,
                horizontalPadding = 4.dp,
                placeholderFontSize = 14.sp,
                modifier = Modifier.weight(1.12f)
            )

            CompactNumberPillField(
                value = rirText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() || it == '.' }
                    rirText = clean
                    onUpdate(weightText.toDoubleOrNull(), repsText.toIntOrNull(), clean.toDoubleOrNull(), row.isCompleted, false)
                },
                placeholder = weekTargetRirHint,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                onFocusChange = { if (it) onFocusField(FocusedSetField.RIR) },
                highlighted = focusedField == FocusedSetField.RIR,
                horizontalPadding = 4.dp,
                placeholderFontSize = 14.sp,
                modifier = Modifier.weight(0.68f)
            )

            IrisRollingText(
                text = live1RmText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isGhost1Rm) FontWeight.Medium else FontWeight.Bold
                ),
                color = if (isGhost1Rm) IrisTheme.colors.contentTertiary else IrisTheme.colors.content,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(44.dp)
            )

            IrisSetCheckButton(
                checked = row.isCompleted,
                onCheckedChange = onToggleCompleted
            )
        }

        // Contextual Quick-Stepper / 0..4 RIR Bar
        if (focusedField == FocusedSetField.RIR) {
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
                listOf(0, 1, 2, 3, 4).forEach { rirOpt ->
                    val selected = rirText.toDoubleOrNull() == rirOpt.toDouble()
                    FocusedStepChip(
                        label = "$rirOpt",
                        selected = selected,
                        onClick = { applyQuickRir(rirOpt) },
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
                FocusedStepChip(
                    label = "±$stepLabel",
                    selected = true,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCycleWeightStep()
                    },
                    modifier = Modifier.weight(0.9f)
                )
                FocusedStepChip(
                    label = "−$stepLabel",
                    onClick = { stepWeightBy(-weightStepKg) },
                    modifier = Modifier.weight(1f)
                )
                FocusedStepChip(
                    label = "+$stepLabel",
                    onClick = { stepWeightBy(weightStepKg) },
                    modifier = Modifier.weight(1f)
                )
                FocusedStepChip(
                    label = "−1r",
                    onClick = { stepRepsBy(-1) },
                    modifier = Modifier.weight(0.8f)
                )
                FocusedStepChip(
                    label = "+1r",
                    onClick = { stepRepsBy(1) },
                    modifier = Modifier.weight(0.8f)
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .colorOsInteractiveSurface(
                            shape = RoundedCornerShape(10.dp),
                            backgroundColor = accent.copy(alpha = 0.16f),
                            contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                            motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                            haptic = IrisHaptic.Tap,
                            withGlow = true,
                            onClick = {
                                onOpenPlateCalculator(weightText.toDoubleOrNull() ?: row.ghostWeightKg)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FitnessCenter,
                        contentDescription = "Plate Calculator",
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FocusedStepChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false
) {
    val accent = IrisTheme.colors.accent
    Box(
        modifier = modifier
            .height(30.dp)
            .colorOsInteractiveSurface(
                shape = RoundedCornerShape(10.dp),
                backgroundColor = if (selected) accent.copy(alpha = 0.18f) else Color.Transparent,
                contourStyle = if (selected) ColorOsContourStyle.ACCENT_PRIMARY else ColorOsContourStyle.RECESSED_PILL,
                motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                haptic = IrisHaptic.Tick,
                withGlow = true,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = if (selected) accent else IrisTheme.colors.content,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun FocusedCompletedSetRow(
    row: TodaySetUiRow,
    onClick: () -> Unit
) {
    val semantics = LocalSemanticColors.current
    val e1Rm = Estimated1RmCalculator.format(row.weightKg, row.reps)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${row.setNumber}",
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = if (row.isTopSet) semantics.topSetAmber else IrisTheme.colors.contentSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(22.dp)
        )
        Text(
            text = row.weightKg?.let { TrainingCalculators.formatWeight(it) } ?: "—",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = IrisTheme.colors.content,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1.18f)
        )
        Text(
            text = row.reps?.toString() ?: "—",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = IrisTheme.colors.content,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1.12f)
        )
        Text(
            text = row.rir?.let { TrainingCalculators.formatWeight(it) } ?: "—",
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = IrisTheme.colors.contentSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(0.68f)
        )
        Text(
            text = e1Rm,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = IrisTheme.colors.content,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(44.dp)
        )
        Box(
            modifier = Modifier.width(44.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(semantics.optimalGreen),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Completed",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun FocusedUpcomingSetRow(
    row: TodaySetUiRow,
    onClick: () -> Unit
) {
    val displayWeight = row.weightKg ?: row.ghostWeightKg
    val displayReps = row.reps ?: row.ghostReps
    val e1Rm = Estimated1RmCalculator.format(displayWeight, displayReps)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${row.setNumber}",
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = IrisTheme.colors.contentTertiary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(22.dp)
        )
        Text(
            text = displayWeight?.let { TrainingCalculators.formatWeight(it) } ?: "—",
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = IrisTheme.colors.contentSecondary.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1.18f)
        )
        Text(
            text = displayReps?.toString() ?: row.targetRepRange,
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = IrisTheme.colors.contentSecondary.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1.12f)
        )
        Text(
            text = row.rir?.let { TrainingCalculators.formatWeight(it) } ?: "—",
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = IrisTheme.colors.contentTertiary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(0.68f)
        )
        Text(
            text = e1Rm,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = IrisTheme.colors.contentTertiary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(44.dp)
        )
        Box(
            modifier = Modifier.width(44.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(IrisTheme.colors.field),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Tap to focus set",
                    tint = IrisTheme.colors.contentTertiary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun FocusedWarmupRow(
    row: TodayWarmupUiRow,
    onUpdate: (Double?, Int?, Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var weightText by remember(row.setNumber, row.weightKg) {
        mutableStateOf(row.weightKg?.let { TrainingCalculators.formatWeight(it) } ?: "")
    }
    var repsText by remember(row.setNumber, row.reps) {
        mutableStateOf(row.reps?.toString() ?: "")
    }
    val weightPh = row.ghostWeightKg?.let { TrainingCalculators.formatWeight(it) } ?: "kg"
    val repsPh = row.ghostReps.toString()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(32.dp)
                .height(28.dp)
                .clip(IrisTheme.shapes.pill)
                .background(IrisTheme.colors.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "W${row.warmupIndex}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = IrisTheme.colors.contentSecondary,
                maxLines = 1,
                softWrap = false
            )
        }
        CompactNumberPillField(
            value = weightText,
            onValueChange = { raw ->
                val clean = raw.filter { it.isDigit() || it == '.' }
                weightText = clean
                onUpdate(clean.toDoubleOrNull(), repsText.toIntOrNull(), row.isCompleted)
            },
            placeholder = weightPh,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            onFocusChange = {},
            modifier = Modifier.weight(1.1f)
        )
        CompactNumberPillField(
            value = repsText,
            onValueChange = { raw ->
                val clean = raw.filter { it.isDigit() }
                repsText = clean
                onUpdate(weightText.toDoubleOrNull(), clean.toIntOrNull(), row.isCompleted)
            },
            placeholder = repsPh,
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
                val cw = if (checked) weightText.toDoubleOrNull() ?: row.ghostWeightKg else weightText.toDoubleOrNull()
                val cr = if (checked) repsText.toIntOrNull() ?: row.ghostReps else repsText.toIntOrNull()
                if (checked) {
                    if (weightText.isEmpty() && cw != null) weightText = TrainingCalculators.formatWeight(cw)
                    if (repsText.isEmpty() && cr != null) repsText = cr.toString()
                }
                onUpdate(cw, cr, checked)
            }
        )
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(IrisTheme.colors.field)
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Remove warm-up",
                tint = IrisTheme.colors.contentSecondary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun FocusedLastSessionCard(
    history: PriorExerciseSessionUi?,
    onOpenFullHistory: () -> Unit
) {
    MartinCard(
        contentPadding = PaddingValues(16.dp),
        onClick = onOpenFullHistory
    ) {
        if (history == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "No previous session logged yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = IrisTheme.colors.contentSecondary
                )
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = "History",
                    tint = IrisTheme.colors.contentTertiary,
                    modifier = Modifier.size(16.dp)
                )
            }
            return@MartinCard
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Last Session",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = IrisTheme.colors.content,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = "${history.dateLabel} · ${history.splitTitle}",
                style = MaterialTheme.typography.labelSmall,
                color = IrisTheme.colors.contentSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (history.warmups.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            val warmupSummary = history.warmups.joinToString("  ·  ") { w ->
                val wt = w.weightKg?.let { "${TrainingCalculators.formatWeight(it)} kg" } ?: "—"
                val rp = w.reps?.let { "$it reps" } ?: "—"
                "WU${w.warmupIndex} · $wt · $rp"
            }
            Text(
                text = warmupSummary,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = IrisTheme.colors.contentSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(10.dp))
        IrisDivider()
        Spacer(Modifier.height(8.dp))

        // Column header: # | KG | REPS | RIR | 1RM
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("#", style = MaterialTheme.typography.labelSmall, color = IrisTheme.colors.contentTertiary, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))
            Text("KG", style = MaterialTheme.typography.labelSmall, color = IrisTheme.colors.contentTertiary, textAlign = TextAlign.Center, modifier = Modifier.weight(1.1f))
            Text("REPS", style = MaterialTheme.typography.labelSmall, color = IrisTheme.colors.contentTertiary, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            Text("RIR", style = MaterialTheme.typography.labelSmall, color = IrisTheme.colors.contentTertiary, textAlign = TextAlign.Center, modifier = Modifier.weight(0.8f))
            Text("1RM", style = MaterialTheme.typography.labelSmall, color = IrisTheme.colors.contentTertiary, textAlign = TextAlign.End, modifier = Modifier.width(48.dp))
        }

        Spacer(Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            history.workingSets.forEach { set ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${set.setNumber}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = IrisTheme.colors.contentSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(24.dp)
                    )
                    Text(
                        text = set.weightKg?.let { TrainingCalculators.formatWeight(it) } ?: "—",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                        color = IrisTheme.colors.content,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1.1f)
                    )
                    Text(
                        text = set.reps?.toString() ?: "—",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                        color = IrisTheme.colors.content,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = set.rir?.let { TrainingCalculators.formatWeight(it) } ?: "—",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = IrisTheme.colors.contentSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(0.8f)
                    )
                    Text(
                        text = set.estimated1RmLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                        color = IrisTheme.colors.contentSecondary,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.width(48.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FocusedFloatingRestControl(
    timer: RestTimerState,
    currentExercise: TodayExerciseUiItem,
    onStartRestTimer: (Int?) -> Unit,
    onOpenRestPresets: () -> Unit,
    onAdjustTimer: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onDismissTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = IrisTheme.colors
    val semantics = LocalSemanticColors.current
    val pillShape = IrisTheme.shapes.pill

    val isDone = timer.isActive && (timer.finishedAlert || timer.remainingSeconds == 0)
    val accent = if (isDone) semantics.optimalGreen else colors.accent
    val mins = timer.remainingSeconds / 60
    val secs = timer.remainingSeconds % 60
    val formatted = String.format(Locale.US, "%d:%02d", mins, secs)

    Box(
        modifier = modifier
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .glass(pillShape, GlassDefaults.bottomBar())
            .clip(pillShape)
            .buttonRim(pillShape, strength = 0.24f)
    ) {
        if (!timer.isActive) {
            // Idle: compact frosted squircle/pill with 1-tap default rest + quick preset menu
            Row(
                modifier = Modifier
                    .height(50.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .height(38.dp)
                        .colorOsInteractiveSurface(
                            shape = pillShape,
                            backgroundColor = colors.content.copy(alpha = 0.08f),
                            contourStyle = ColorOsContourStyle.RECESSED_PILL,
                            motionMode = ColorOsMotionMode.FLOATING_2D,
                            haptic = IrisHaptic.Tap,
                            withGlow = true,
                            onClick = { onStartRestTimer(null) }
                        )
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IrisIcon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = "Start rest timer",
                        tint = colors.accent,
                        size = 18.dp
                    )
                    IrisText(
                        text = "${currentExercise.exercise.restSeconds}s",
                        style = IrisTheme.typography.label.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.content,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .colorOsInteractiveSurface(
                            shape = CircleShape,
                            backgroundColor = Color.Transparent,
                            contourStyle = ColorOsContourStyle.NONE,
                            motionMode = ColorOsMotionMode.FLOATING_2D,
                            haptic = IrisHaptic.Tap,
                            withGlow = true,
                            onClick = onOpenRestPresets
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "Rest timer presets",
                        tint = colors.contentSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else {
            // Active / Done: morphs smoothly into live countdown pill synced with RestTimerController
            Box {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        IrisIcon(
                            imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.Timer,
                            contentDescription = "Rest timer",
                            tint = accent,
                            size = 18.dp
                        )
                        IrisText(
                            text = if (isDone) "Rest Done" else formatted,
                            style = IrisTheme.typography.title.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (isDone) accent else colors.content,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!isDone) {
                            FocusedTimerActionPill("-15s") { onAdjustTimer(-15) }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .colorOsInteractiveSurface(
                                        shape = CircleShape,
                                        backgroundColor = accent.copy(alpha = 0.22f),
                                        contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                                        motionMode = ColorOsMotionMode.FLOATING_2D,
                                        haptic = IrisHaptic.Tap,
                                        withGlow = true,
                                        onClick = onTogglePause
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                IrisIcon(
                                    imageVector = if (timer.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = if (timer.isPaused) "Resume" else "Pause",
                                    tint = accent,
                                    size = 16.dp
                                )
                            }
                        }
                        FocusedTimerActionPill("+15s") { onAdjustTimer(15) }
                        FocusedTimerActionPill(if (isDone) "Done" else "Skip") { onDismissTimer() }
                    }
                }

                IrisProgressBar(
                    progress = if (isDone) 1f else timer.progress,
                    color = accent,
                    trackColor = colors.trackEmpty.copy(alpha = 0.35f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(3.dp)
                )
            }
        }
    }
}

@Composable
private fun FocusedTimerActionPill(
    label: String,
    onClick: () -> Unit
) {
    val colors = IrisTheme.colors
    Box(
        modifier = Modifier
            .height(30.dp)
            .colorOsInteractiveSurface(
                shape = IrisTheme.shapes.pill,
                backgroundColor = colors.content.copy(alpha = 0.08f),
                contourStyle = ColorOsContourStyle.RECESSED_PILL,
                motionMode = ColorOsMotionMode.FLOATING_2D,
                haptic = IrisHaptic.Tap,
                withGlow = true,
                onClick = onClick
            )
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        IrisText(
            text = label,
            style = IrisTheme.typography.label.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = colors.content,
            maxLines = 1,
            softWrap = false
        )
    }
}


@Composable
private fun FocusedExerciseActionsSheet(
    visible: Boolean,
    item: TodayExerciseUiItem?,
    isDeloadWeek: Boolean,
    onOpenFormCuesAndNotes: (TodayExerciseUiItem) -> Unit,
    onOpenPlateCalculator: (TodayExerciseUiItem) -> Unit,
    onOpenSwapExercise: (TodayExerciseUiItem) -> Unit,
    onOpenFullHistory: (TodayExerciseUiItem) -> Unit,
    onFillDeload: (TodayExerciseUiItem) -> Unit,
    onFillLastWeek: (TodayExerciseUiItem) -> Unit,
    onRequestResetSets: (TodayExerciseUiItem) -> Unit,
    onDismiss: () -> Unit
) {
    AdaptiveBottomSheet(
        visible = visible && item != null,
        onDismissRequest = onDismiss,
        showHandle = true
    ) {
        val target = item ?: return@AdaptiveBottomSheet
        val colors = IrisTheme.colors
        val exercise = target.exercise
        val setupCue = exercise.setupCue.trim()
        val machineNote = exercise.machineNote.trim()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = target.displayName.ifBlank { exercise.name },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.content,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(exercise.muscleGroup.displayName)
                        if (target.activeSwap != null) {
                            append(" · Swapped today")
                        } else if (machineNote.isNotEmpty()) {
                            append(" · $machineNote")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.contentSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FocusedSheetActionRow(
                icon = Icons.Rounded.SwapHoriz,
                title = if (target.activeSwap != null) "Change / Revert Swap" else "Smart Swap Exercise",
                subtitle = "Best matches, search & equipment",
                onClick = { onOpenSwapExercise(target) }
            )

            FocusedSheetActionRow(
                icon = Icons.Rounded.FitnessCenter,
                title = "Plate Calculator",
                subtitle = "Per-side plates & bar/carriage weight",
                onClick = { onOpenPlateCalculator(target) }
            )

            FocusedSheetActionRow(
                icon = Icons.Rounded.Tune,
                title = "Machine Note & Step",
                subtitle = setupCue.ifEmpty { "Seat note, weight step & bar carriage" },
                onClick = { onOpenFormCuesAndNotes(target) }
            )

            FocusedSheetActionRow(
                icon = Icons.Rounded.History,
                title = "Full History",
                subtitle = "Past sessions, PRs & 1RM trend",
                onClick = { onOpenFullHistory(target) }
            )

            if (isDeloadWeek && target.hasFillableDeloadSets) {
                FocusedSheetActionRow(
                    icon = Icons.Rounded.Bolt,
                    title = "Fill Deload (-15%)",
                    subtitle = "Pre-fill working sets at deload load",
                    onClick = { onFillDeload(target) }
                )
            } else if (target.hasFillableLastWeekSets) {
                FocusedSheetActionRow(
                    icon = Icons.Rounded.History,
                    title = "Fill Last Week",
                    subtitle = "Copy previous week weights & reps",
                    onClick = { onFillLastWeek(target) }
                )
            }

            FocusedSheetActionRow(
                icon = Icons.Rounded.RestartAlt,
                title = "Reset Sets",
                subtitle = "Clear all logged sets for today",
                destructive = true,
                onClick = { onRequestResetSets(target) }
            )
        }
    }
}

@Composable
private fun FocusedRestPresetsSheet(
    visible: Boolean,
    defaultRestSeconds: Int,
    onSelectPreset: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AdaptiveBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        showHandle = true
    ) {
        val colors = IrisTheme.colors
        val presets = listOf(60, 90, 120, 150, 180)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Rest Timer",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.content
                )
                Text(
                    text = "Default for this lift: ${defaultRestSeconds}s",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.contentSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { sec ->
                    val isDefault = sec == defaultRestSeconds
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .colorOsInteractiveSurface(
                                shape = IrisTheme.shapes.small,
                                backgroundColor = if (isDefault) colors.accent else colors.field,
                                contourStyle = if (isDefault) ColorOsContourStyle.ACCENT_PRIMARY else ColorOsContourStyle.RECESSED_PILL,
                                motionMode = ColorOsMotionMode.FLOATING_2D,
                                haptic = IrisHaptic.Tap,
                                withGlow = true,
                                onClick = { onSelectPreset(sec) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${sec}s",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (isDefault) Color.White else colors.content,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusedSheetActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    val colors = IrisTheme.colors
    val tint = if (destructive) colors.destructive else colors.content
    val bg = if (destructive) {
        colors.destructive.copy(alpha = if (colors.isDark) 0.14f else 0.08f)
    } else {
        colors.field
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .colorOsInteractiveSurface(
                shape = IrisTheme.shapes.small,
                backgroundColor = bg,
                contourStyle = ColorOsContourStyle.RECESSED_PILL,
                motionMode = ColorOsMotionMode.FLOATING_2D,
                haptic = IrisHaptic.Tap,
                withGlow = true,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (destructive) colors.destructive else colors.accent,
            modifier = Modifier.size(20.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (destructive) colors.destructive.copy(alpha = 0.78f) else colors.contentSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}


@Composable
private fun FocusedExerciseJumpSheet(
    visible: Boolean,
    splitTitle: String,
    exercises: List<TodayExerciseUiItem>,
    currentPageIndex: Int,
    onSelectExercise: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AdaptiveBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        showHandle = true
    ) {
        val colors = IrisTheme.colors
        val semantics = LocalSemanticColors.current
        val indexed = exercises.mapIndexed { idx, item -> idx to item }
        val remaining = indexed.filter { (_, item) -> !item.isAllCompleted }
        val completed = indexed.filter { (_, item) -> item.isAllCompleted }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "$splitTitle Exercises",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.content
                )
                Text(
                    text = "${completed.size} of ${exercises.size} completed · Tap any lift to jump",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.contentSecondary
                )
            }

            if (remaining.isNotEmpty()) {
                Text(
                    text = "Remaining (${remaining.size})",
                    style = IrisTheme.typography.sectionHeader,
                    color = colors.contentSecondary,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                )
                IrisCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    remaining.forEachIndexed { pos, (originalIdx, item) ->
                        if (pos > 0) {
                            IrisDivider(start = 64.dp, end = 14.dp)
                        }
                        FocusedJumpRow(
                            originalIndex = originalIdx,
                            item = item,
                            isCurrentPage = originalIdx == currentPageIndex,
                            completedColor = semantics.optimalGreen,
                            anchorBg = semantics.topSetAmberContainer,
                            anchorFg = semantics.topSetAmberOnContainer,
                            onClick = { onSelectExercise(originalIdx) }
                        )
                    }
                }
            }

            if (completed.isNotEmpty()) {
                Text(
                    text = "Completed (${completed.size})",
                    style = IrisTheme.typography.sectionHeader,
                    color = colors.contentSecondary,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
                IrisCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    completed.forEachIndexed { pos, (originalIdx, item) ->
                        if (pos > 0) {
                            IrisDivider(start = 64.dp, end = 14.dp)
                        }
                        FocusedJumpRow(
                            originalIndex = originalIdx,
                            item = item,
                            isCurrentPage = originalIdx == currentPageIndex,
                            completedColor = semantics.optimalGreen,
                            anchorBg = semantics.topSetAmberContainer,
                            anchorFg = semantics.topSetAmberOnContainer,
                            onClick = { onSelectExercise(originalIdx) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusedJumpRow(
    originalIndex: Int,
    item: TodayExerciseUiItem,
    isCurrentPage: Boolean,
    completedColor: Color,
    anchorBg: Color,
    anchorFg: Color,
    onClick: () -> Unit
) {
    val colors = IrisTheme.colors
    val progressState = when {
        item.isAllCompleted -> IrisProgressState.COMPLETED
        item.completedSetCount > 0 -> IrisProgressState.IN_PROGRESS
        else -> IrisProgressState.NOT_STARTED
    }
    val rowBg = if (isCurrentPage) {
        colors.accent.copy(alpha = if (colors.isDark) 0.14f else 0.08f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .colorOsInteractiveSurface(
                shape = RoundedCornerShape(14.dp),
                backgroundColor = rowBg,
                contourStyle = ColorOsContourStyle.NONE,
                motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                haptic = IrisHaptic.Selection,
                withGlow = true,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IrisProgressStatusBadge(
            state = progressState,
            label = if (item.exercise.isTopSetAnchor) "★" else "${originalIndex + 1}",
            size = 36.dp,
            completedColor = completedColor,
            notStartedContainerColor = if (item.exercise.isTopSetAnchor) anchorBg else colors.field,
            notStartedContentColor = if (item.exercise.isTopSetAnchor) anchorFg else colors.contentSecondary
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer {
                    alpha = if (progressState == IrisProgressState.COMPLETED) 0.56f else 1f
                },
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = item.displayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isCurrentPage) FontWeight.Bold else FontWeight.SemiBold,
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = buildString {
                    append(item.exercise.muscleGroup.displayName)
                    if (isCurrentPage) append(" · Viewing")
                    else if (progressState == IrisProgressState.IN_PROGRESS) append(" · In progress")
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (isCurrentPage) colors.accentText else colors.contentSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IrisProgressCounterPill(
            text = if (progressState == IrisProgressState.COMPLETED) {
                "${item.completedSetCount}/${item.effectiveSetCount} ✓"
            } else {
                "${item.completedSetCount}/${item.effectiveSetCount}"
            },
            state = progressState,
            completedColor = completedColor
        )
    }
}
