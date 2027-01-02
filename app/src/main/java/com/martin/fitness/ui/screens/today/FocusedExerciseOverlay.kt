package com.martin.fitness.ui.screens.today

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.martin.fitness.domain.Estimated1RmCalculator
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.domain.WorkoutSessionLifecycle
import com.martin.fitness.domain.WorkoutSessionPhase
import com.martin.fitness.ui.components.AdaptiveBottomSheet
import com.martin.fitness.ui.components.AdaptiveDialog
import com.martin.fitness.ui.components.ColorOsContourStyle
import com.martin.fitness.ui.components.ColorOsMotionMode
import com.martin.fitness.ui.components.CompactNumberPillField
import com.martin.fitness.ui.components.IrisRestTimerPill
import com.martin.fitness.ui.components.IrisSetCheckButton
import com.martin.fitness.ui.components.LightModeFrostedGlassBrush
import com.martin.fitness.ui.components.MartinCard
import com.martin.fitness.ui.components.SemanticBadge
import com.martin.fitness.ui.components.colorOsInteractiveSurface
import com.martin.fitness.ui.components.irisDoubleGlassRim
import com.martin.fitness.ui.components.irisTopLitRim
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
import dev.irisui.effects.LocalBackdrop
import dev.irisui.effects.LocalColorOSHaptics
import dev.irisui.effects.ProgressiveBlur
import dev.irisui.effects.ProgressiveBlurDirection
import dev.irisui.effects.backdropSource
import dev.irisui.effects.irisClickable
import dev.irisui.effects.glass
import dev.irisui.effects.rememberBackdrop
import dev.irisui.effects.touchGlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusedExerciseOverlay(
    splitTitle: String,
    exercises: List<TodayExerciseUiItem>,
    initialIndex: Int,
    focusNavigationNonce: Int = 0,
    isDeloadWeek: Boolean,
    weekTargetRirHint: String = "—",
    sessionPhase: WorkoutSessionPhase,
    sessionStartedAtEpochMs: Long?,
    timerStateFlow: StateFlow<RestTimerState>,
    onClose: () -> Unit,
    @Suppress("UNUSED_PARAMETER")
    onStartWorkout: () -> Unit,
    onFinishWorkoutClick: () -> Unit,
    onOpenSessionMenu: () -> Unit,
    onUpdateSet: (TodayExerciseUiItem, Int, Double?, Int?, Double?, Boolean?, Boolean) -> Unit,
    onUpdateWarmupSet: (TodayExerciseUiItem, Int, Double?, Int?, Boolean?) -> Unit,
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

    val isTimerActive by remember(timerStateFlow) {
        timerStateFlow.map { it.isActive }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    // Warm-start deep-link / widget / Today-row jump sync (re-triggers cleanly via monotonic nonce).
    LaunchedEffect(safeInitial, focusNavigationNonce) {
        if (focusNavigationNonce > 0 && pagerState.currentPage != safeInitial) {
            pagerState.scrollToPage(safeInitial)
        }
    }

    // Safeguard 1: Clear IME focus on page switch & auto-scroll the top exercise strip
    // keeping scrollOffset <= 0 so the active chip's left edge never clips off the viewport.
    LaunchedEffect(pagerState.currentPage, exercises.size) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        nextRemainingPromptIdx = null
        val page = pagerState.currentPage.coerceIn(0, exercises.lastIndex)
        if (page == 0) {
            chipListState.animateScrollToItem(index = 0, scrollOffset = 0)
        } else {
            val layout = chipListState.layoutInfo
            val viewportWidth = (layout.viewportEndOffset - layout.viewportStartOffset).coerceAtLeast(0)
            val itemWidth = layout.visibleItemsInfo.firstOrNull { it.index == page }?.size
            val scrollOffset = if (itemWidth != null && viewportWidth > itemWidth) {
                -((viewportWidth - itemWidth) / 2).coerceAtLeast(0)
            } else {
                0
            }
            chipListState.animateScrollToItem(index = page, scrollOffset = scrollOffset.coerceAtMost(0))
        }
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
    val totalLoggedSets = exercises.sumOf { it.completedSetCount }
    val totalPlannedSets = exercises.sumOf { it.effectiveSetCount }
    val allPlannedSetsComplete = totalPlannedSets > 0 && totalLoggedSets >= totalPlannedSets
    val showFinishPill = totalLoggedSets >= 1 && sessionPhase != WorkoutSessionPhase.IDLE

    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val currentExercise = exercises.getOrNull(pagerState.currentPage) ?: exercises.first()
    val overlayMotion = IrisTheme.motion
    val isDark = LocalIsDarkTheme.current
    val focusedBackdrop = rememberBackdrop()
    val enterProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enterProgress.animateTo(1f, overlayMotion.pageSpec())
    }

    OverlayPortal {
        BackHandler(enabled = true) {
            focusManager.clearFocus(force = true)
            onClose()
        }

        // Opaque IrisTheme.colors.background (#000000 in AMOLED), full-bleed edge-to-edge layout & tap consumption.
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
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    // Absorb stray background taps so underlying Overview never receives them.
                }
        ) {
            // Layer 1: Full-bleed scrollable exercise content captured by focusedBackdrop so
            // sets, warm-ups, and history visibly blur behind BOTH top and bottom floating glass chrome.
            // 1-second timer/clock leaf composables sit strictly OUTSIDE this backdropSource.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .backdropSource(focusedBackdrop)
                    .background(IrisTheme.colors.background)
            ) {
                HorizontalPager(
                    state = pagerState,
                    key = { page -> exercises[page].exercise.id },
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1
                ) { pageIndex ->
                    val item = exercises[pageIndex]
                    FocusedExercisePage(
                        item = item,
                        isDeloadWeek = isDeloadWeek,
                        weekTargetRirHint = weekTargetRirHint,
                        topContentPadding = statusTop + 120.dp,
                        bottomContentPadding = navBottom + (if (nextRemainingPromptIdx != null || isTimerActive) 164.dp else 112.dp),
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

            // Layer 2: Scoped LocalBackdrop chrome — blurs strictly Focused Mode's own scrolling content.
            CompositionLocalProvider(LocalBackdrop provides focusedBackdrop) {
                // Top-edge ProgressiveBlur so scrolled sets dissolve softly behind status bar & top chrome
                ProgressiveBlur(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(statusTop + 124.dp),
                    maxBlur = 18.dp,
                    tintAlpha = 0.90f,
                    direction = ProgressiveBlurDirection.Top
                )

                // Floating Top Bar + Exercise Switcher Pill Strip
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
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

                    // Adaptive ColorOS 17 Luminous Glass Top Bar:
                    // Left: 40.dp live-blur glass minimize chevron (⌄)
                    // Center: Merged live-blur double-rim status pill ([timer] 02:58 · 0/7 done ›)
                    // Right: Adaptive Emerald glass Finish pill (at >= 1 set) + 40.dp live-blur glass (...)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Left: 40.dp Live Glass Minimize Circle (⌄)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .glass(CircleShape, GlassDefaults.toolbarButton())
                                .clip(CircleShape)
                                .touchGlow(strength = 0.16f, radius = 84.dp)
                                .irisDoubleGlassRim(CircleShape, isDark = isDark)
                                .irisClickable(
                                    onClick = {
                                        focusManager.clearFocus(force = true)
                                        onClose()
                                    },
                                    haptic = IrisHaptic.Tap
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Minimize $splitTitle workout",
                                tint = IrisTheme.colors.content,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // Center: Merged Live Glass Status Pill
                        val pillShape = IrisTheme.shapes.pill
                        val progressSuffix = if (showFinishPill) {
                            "$completedExercisesCount/${exercises.size}"
                        } else {
                            "$completedExercisesCount/${exercises.size} done"
                        }
                        val statusAccent = if (allPlannedSetsComplete || sessionPhase == WorkoutSessionPhase.COMPLETED) {
                            Color(0xFF30D158)
                        } else {
                            Color(0xFF1A8CFF)
                        }

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(40.dp)
                                    .glass(pillShape, GlassDefaults.bottomBar())
                                    .clip(pillShape)
                                    .touchGlow(strength = 0.16f, radius = 84.dp)
                                    .irisDoubleGlassRim(pillShape, isDark = isDark)
                                    .irisClickable(
                                        onClick = {
                                            focusManager.clearFocus(force = true)
                                            showJumpSheet = true
                                        },
                                        haptic = IrisHaptic.Tap
                                    )
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (sessionPhase == WorkoutSessionPhase.ACTIVE) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = statusAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(statusAccent)
                                    )
                                }
                                FocusedLiveStatusText(
                                    sessionPhase = sessionPhase,
                                    startedAtEpochMs = sessionStartedAtEpochMs,
                                    progressSuffix = progressSuffix
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Open exercise list",
                                    tint = IrisTheme.colors.contentSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Right: Adaptive Emerald Glass Finish Pill (>= 1 set) + 40.dp Live Glass (...)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val emeraldBase = Color(0xFF30D158)
                            val finishBg by animateColorAsState(
                                targetValue = when {
                                    allPlannedSetsComplete -> if (isDark) emeraldBase else Color(0xFF16A34A)
                                    else -> emeraldBase.copy(alpha = if (isDark) 0.22f else 0.16f)
                                },
                                animationSpec = IrisTheme.motion.fade(),
                                label = "finishPillBg"
                            )
                            val finishTextColor by animateColorAsState(
                                targetValue = when {
                                    allPlannedSetsComplete -> Color.White
                                    else -> if (isDark) emeraldBase else Color(0xFF15803D)
                                },
                                animationSpec = IrisTheme.motion.fade(),
                                label = "finishPillFg"
                            )

                            AnimatedVisibility(
                                visible = showFinishPill,
                                enter = fadeIn(animationSpec = IrisTheme.motion.fade()) +
                                    expandHorizontally(expandFrom = Alignment.End),
                                exit = fadeOut(animationSpec = IrisTheme.motion.fade()) +
                                    shrinkHorizontally(shrinkTowards = Alignment.End)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .height(40.dp)
                                        .then(
                                            if (allPlannedSetsComplete) {
                                                Modifier
                                            } else {
                                                Modifier.glass(pillShape, GlassDefaults.toolbarButton())
                                            }
                                        )
                                        .clip(pillShape)
                                        .background(finishBg)
                                        .irisTopLitRim(
                                            shape = pillShape,
                                            isDark = isDark,
                                            strokeWidth = 1.dp,
                                            topColor = if (allPlannedSetsComplete) {
                                                Color.White.copy(alpha = 0.30f)
                                            } else {
                                                emeraldBase.copy(alpha = if (isDark) 0.56f else 0.45f)
                                            },
                                            bottomColor = if (allPlannedSetsComplete) {
                                                Color.White.copy(alpha = 0.06f)
                                            } else {
                                                emeraldBase.copy(alpha = if (isDark) 0.22f else 0.18f)
                                            }
                                        )
                                        .touchGlow(strength = 0.18f, radius = 72.dp)
                                        .irisClickable(
                                            onClick = onFinishWorkoutClick,
                                            haptic = IrisHaptic.Confirm
                                        )
                                        .padding(horizontal = 13.dp),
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
                                    .size(40.dp)
                                    .glass(CircleShape, GlassDefaults.toolbarButton())
                                    .clip(CircleShape)
                                    .touchGlow(strength = 0.16f, radius = 84.dp)
                                    .irisDoubleGlassRim(CircleShape, isDark = isDark)
                                    .irisClickable(
                                        onClick = {
                                            focusManager.clearFocus(force = true)
                                            onOpenSessionMenu()
                                        },
                                        haptic = IrisHaptic.Tap
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "Session options",
                                    tint = IrisTheme.colors.content,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Horizontal Exercise Switcher Pill Strip
                    val activeChipGradient = remember {
                        Brush.verticalGradient(listOf(Color(0xFF269BFF), Color(0xFF1478E8)))
                    }
                    val inactiveChipGlassBg = if (isDark) {
                        Color(0xFF1C1C1E).copy(alpha = 0.62f)
                    } else {
                        Color.White.copy(alpha = 0.46f)
                    }
                    LazyRow(
                        state = chipListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 10.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = exercises,
                            key = { _, ex -> ex.exercise.id },
                            contentType = { _, _ -> "exercise_chip" }
                        ) { idx, ex ->
                            val isSelected = idx == pagerState.currentPage
                            val semantics = LocalSemanticColors.current
                            val chipState = when {
                                ex.isAllCompleted -> IrisProgressState.COMPLETED
                                ex.completedSetCount > 0 -> IrisProgressState.IN_PROGRESS
                                else -> IrisProgressState.NOT_STARTED
                            }
                            val targetBg = when {
                                isSelected -> Color.Transparent
                                chipState == IrisProgressState.COMPLETED -> semantics.optimalGreenContainer
                                chipState == IrisProgressState.IN_PROGRESS ->
                                    IrisTheme.colors.accent.copy(alpha = if (isDark) 0.22f else 0.14f)
                                else -> inactiveChipGlassBg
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
                            val chipShape = IrisTheme.shapes.pill
                            Row(
                                modifier = Modifier
                                    .height(36.dp)
                                    .then(
                                        if (isSelected) {
                                            Modifier
                                                .clip(chipShape)
                                                .background(activeChipGradient)
                                                .irisTopLitRim(
                                                    shape = chipShape,
                                                    isDark = true,
                                                    strokeWidth = 1.dp,
                                                    topColor = Color.White.copy(alpha = 0.38f),
                                                    bottomColor = Color.White.copy(alpha = 0.06f)
                                                )
                                                .touchGlow(strength = 0.18f, radius = 76.dp)
                                                .irisClickable(
                                                    onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                                                    haptic = IrisHaptic.Selection
                                                )
                                        } else {
                                            Modifier.colorOsInteractiveSurface(
                                                shape = chipShape,
                                                backgroundColor = bg,
                                                contourStyle = when (chipState) {
                                                    IrisProgressState.COMPLETED -> ColorOsContourStyle.COMPLETED_EMERALD
                                                    IrisProgressState.IN_PROGRESS -> ColorOsContourStyle.ACCENT_PRIMARY
                                                    IrisProgressState.NOT_STARTED -> ColorOsContourStyle.GLASS_SPECULAR
                                                },
                                                motionMode = ColorOsMotionMode.HORIZONTAL_ROW_SAFE,
                                                haptic = IrisHaptic.Selection,
                                                withGlow = true,
                                                onClick = {
                                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                                }
                                            )
                                        }
                                    )
                                    .padding(horizontal = 13.dp),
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
                                        color = if (isSelected) Color(0xFFFFD60A) else semantics.topSetAmber,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom-edge ProgressiveBlur + Floating Stack ("Next Up" + Rest Timer Control)
                if (!isImeVisible) {
                    ProgressiveBlur(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(navBottom + 88.dp),
                        maxBlur = 16.dp,
                        tintAlpha = 0.86f,
                        direction = ProgressiveBlurDirection.Bottom
                    )
                    val nextIdx = nextRemainingPromptIdx
                    val nextItem = nextIdx?.let { exercises.getOrNull(it) }?.takeIf { !it.isAllCompleted }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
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
                                val nextTitle = remember(nextItem.displayName) {
                                    TrainingCalculators.cleanExerciseDisplayName(nextItem.displayName)
                                }
                                IrisFloatingNextPill(
                                    prefix = "NEXT UP",
                                    targetLabel = nextTitle,
                                    onClick = {
                                        nextRemainingPromptIdx = null
                                        scope.launch { pagerState.animateScrollToPage(nextIdx!!) }
                                    },
                                    onDismiss = { nextRemainingPromptIdx = null }
                                )
                            }
                        }

                        FocusedFloatingRestControl(
                            timerStateFlow = timerStateFlow,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusedExercisePage(
    item: TodayExerciseUiItem,
    isDeloadWeek: Boolean,
    weekTargetRirHint: String,
    topContentPadding: Dp,
    bottomContentPadding: Dp,
    onUpdateSet: (Int, Double?, Int?, Double?, Boolean?, Boolean) -> Unit,
    onUpdateWarmupSet: (Int, Double?, Int?, Boolean?) -> Unit,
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
    var activeSetNumber by rememberSaveable(exercise.id) {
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
            .padding(top = topContentPadding, bottom = bottomContentPadding),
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
                    val splitTitle = remember(item.displayName) {
                        TrainingCalculators.splitTrailingEquipmentTag(item.displayName)
                    }
                    val primaryInk = IrisTheme.colors.content
                    val styledTitle = remember(splitTitle, primaryInk) {
                        buildAnnotatedString {
                            append(splitTitle.baseName)
                            if (splitTitle.equipmentSuffix != null) {
                                append(" ")
                                withStyle(
                                    SpanStyle(
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        letterSpacing = 0.sp,
                                        color = primaryInk.copy(alpha = 0.55f)
                                    )
                                ) {
                                    append(splitTitle.equipmentSuffix)
                                }
                            }
                        }
                    }
                    Text(
                        text = styledTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 21.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.4).sp
                        ),
                        color = primaryInk
                    )
                    Spacer(Modifier.height(3.dp))
                    val specTail = remember(repSchemeText, restLabel, exercise.tempoOrNote) {
                        buildString {
                            append(" · $repSchemeText · $restLabel")
                            if (exercise.tempoOrNote?.contains("pause", ignoreCase = true) == true) {
                                append(" · 2s pause")
                            }
                        }
                    }
                    val styledPrescription = remember(exercise.muscleGroup.displayName, specTail, primaryInk) {
                        buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    color = primaryInk.copy(alpha = 0.85f),
                                    fontWeight = FontWeight.Medium
                                )
                            ) {
                                append(exercise.muscleGroup.displayName)
                            }
                            withStyle(
                                SpanStyle(
                                    color = primaryInk.copy(alpha = 0.58f),
                                    fontWeight = FontWeight.Normal,
                                    fontFeatureSettings = "tnum"
                                )
                            ) {
                                append(specTail)
                            }
                        }
                    }
                    Text(
                        text = styledPrescription,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Compact circular ⓘ (1-tap How-To) + ... (exercise actions) frosted glass buttons
                val darkHeaderCircleBg = Color(0xFF1C1C1E).copy(alpha = 0.90f)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .then(
                                if (isDark) {
                                    Modifier.colorOsInteractiveSurface(
                                        shape = CircleShape,
                                        backgroundColor = darkHeaderCircleBg,
                                        contourStyle = ColorOsContourStyle.GLASS_SPECULAR,
                                        motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                        haptic = IrisHaptic.Tap,
                                        withGlow = true,
                                        onClick = onOpenExerciseDetail
                                    )
                                } else {
                                    Modifier
                                        .clip(CircleShape)
                                        .background(LightModeFrostedGlassBrush)
                                        .touchGlow(strength = 0.16f, radius = 84.dp)
                                        .irisDoubleGlassRim(CircleShape, isDark = false)
                                        .irisClickable(
                                            onClick = onOpenExerciseDetail,
                                            haptic = IrisHaptic.Tap
                                        )
                                }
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
                            .size(40.dp)
                            .then(
                                if (isDark) {
                                    Modifier.colorOsInteractiveSurface(
                                        shape = CircleShape,
                                        backgroundColor = darkHeaderCircleBg,
                                        contourStyle = ColorOsContourStyle.GLASS_SPECULAR,
                                        motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                        haptic = IrisHaptic.Tap,
                                        withGlow = true,
                                        onClick = { onOpenExerciseMenu(currentWeightForPlates) }
                                    )
                                } else {
                                    Modifier
                                        .clip(CircleShape)
                                        .background(LightModeFrostedGlassBrush)
                                        .touchGlow(strength = 0.16f, radius = 84.dp)
                                        .irisDoubleGlassRim(CircleShape, isDark = false)
                                        .irisClickable(
                                            onClick = { onOpenExerciseMenu(currentWeightForPlates) },
                                            haptic = IrisHaptic.Tap
                                        )
                                }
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

            // Status / Warm-up / Machine Note Frosted Glass Pills Row (wraps cleanly on 360dp / large fontScale)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                // Interactive Warm-up Frosted Glass Pill (subtle Iris Blue rim)
                val warmupPillShape = IrisTheme.shapes.pill
                val irisBlue = Color(0xFF1A8CFF)
                Row(
                    modifier = Modifier
                        .clip(warmupPillShape)
                        .background(irisBlue.copy(alpha = if (isDark) 0.13f else 0.08f))
                        .irisTopLitRim(
                            shape = warmupPillShape,
                            isDark = isDark,
                            strokeWidth = 1.dp,
                            topColor = irisBlue.copy(alpha = if (isDark) 0.42f else 0.32f),
                            bottomColor = irisBlue.copy(alpha = if (isDark) 0.14f else 0.12f)
                        )
                        .touchGlow(strength = 0.14f, radius = 64.dp)
                        .irisClickable(
                            onClick = {
                                if (item.warmupSets.isEmpty()) {
                                    warmupsExpanded = true
                                    onAddWarmupSet(true)
                                } else {
                                    warmupsExpanded = !warmupsExpanded
                                }
                            },
                            haptic = IrisHaptic.Tap
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = IrisTheme.colors.accentText,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = when {
                            item.warmupSets.isEmpty() -> "Warm-up"
                            item.warmupSets.size == 1 -> "1 warm-up set"
                            else -> "${item.warmupSets.size} warm-up sets"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = IrisTheme.colors.accentText,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (warmupsExpanded && item.warmupSets.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(warmupPillShape)
                            .background(irisBlue.copy(alpha = if (isDark) 0.18f else 0.11f))
                            .irisTopLitRim(
                                shape = warmupPillShape,
                                isDark = isDark,
                                strokeWidth = 1.dp,
                                topColor = irisBlue.copy(alpha = if (isDark) 0.48f else 0.36f),
                                bottomColor = irisBlue.copy(alpha = if (isDark) 0.16f else 0.12f)
                            )
                            .irisClickable(
                                onClick = { onAddWarmupSet(false) },
                                haptic = IrisHaptic.Tap
                            )
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "+ Add W",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = IrisTheme.colors.accentText,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                if (exercise.isTopSetAnchor) {
                    val topSetAmber = Color(0xFFFF9F0A)
                    Box(
                        modifier = Modifier
                            .clip(warmupPillShape)
                            .background(topSetAmber.copy(alpha = if (isDark) 0.15f else 0.11f))
                            .irisTopLitRim(
                                shape = warmupPillShape,
                                isDark = isDark,
                                strokeWidth = 1.dp,
                                topColor = topSetAmber.copy(alpha = if (isDark) 0.46f else 0.36f),
                                bottomColor = topSetAmber.copy(alpha = if (isDark) 0.16f else 0.14f)
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "★ TOP SET",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = semantics.topSetAmberOnContainer,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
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

            // Expandable Warm-Up Rows kept inside the header group so collapsing adds zero phantom spacing
            AnimatedVisibility(
                visible = warmupsExpanded && item.warmupSets.isNotEmpty(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                MartinCard(
                    irisGlassRim = true,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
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

        // Back-Off Target Callout Banner (amber/bronze glass wash + #FF9F0A hairline rim + bordered glass Fill Sets pill)
        if (exercise.isTopSetAnchor && item.suggestedBackOffKg != null) {
            val backOffShape = RoundedCornerShape(18.dp)
            val amberAccent = Color(0xFFFF9F0A)
            val backOffBrush = remember(isDark) {
                Brush.verticalGradient(
                    listOf(
                        amberAccent.copy(alpha = if (isDark) 0.20f else 0.14f),
                        Color(0xFFB45309).copy(alpha = if (isDark) 0.11f else 0.08f)
                    )
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(backOffShape)
                    .background(backOffBrush)
                    .irisTopLitRim(
                        shape = backOffShape,
                        isDark = isDark,
                        strokeWidth = 1.dp,
                        topColor = amberAccent.copy(alpha = 0.34f),
                        bottomColor = amberAccent.copy(alpha = 0.22f)
                    )
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Back-Off Target: ${TrainingCalculators.formatWeight(item.suggestedBackOffKg)}\u00A0kg",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = semantics.topSetAmberOnContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val backOffStepKg = exercise.weightStepKg.takeIf { it > 0.0 } ?: 2.5
                    Text(
                        text = "Nearest ${TrainingCalculators.formatWeight(backOffStepKg)} kg · Sets 2–${item.effectiveSetCount}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = semantics.topSetAmberOnContainer.copy(alpha = 0.85f),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(10.dp))
                val backOffFocusManager = LocalFocusManager.current
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(amberAccent.copy(alpha = if (isDark) 0.24f else 0.16f))
                        .irisTopLitRim(
                            shape = CircleShape,
                            isDark = isDark,
                            strokeWidth = 1.dp,
                            topColor = amberAccent.copy(alpha = if (isDark) 0.56f else 0.44f),
                            bottomColor = amberAccent.copy(alpha = if (isDark) 0.22f else 0.18f)
                        )
                        .touchGlow(strength = 0.16f, radius = 64.dp)
                        .irisClickable(
                            onClick = {
                                backOffFocusManager.clearFocus(force = true)
                                onApplyBackOff()
                            },
                            haptic = IrisHaptic.Confirm
                        )
                        .padding(horizontal = 13.dp, vertical = 7.dp),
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
        MartinCard(
            irisGlassRim = true,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
        ) {
            // Table Column Header (exact shared horizontal inset & rail specs across all row states)
            val tableHeaderStyle = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SET_ROW_HORIZONTAL_INSET, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(SET_COL_SPACING),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#",
                    style = tableHeaderStyle,
                    color = IrisTheme.colors.contentTertiary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(COL_NUM_WIDTH)
                )
                Text(
                    text = "KG",
                    style = tableHeaderStyle,
                    color = IrisTheme.colors.contentTertiary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(COL_KG_WEIGHT)
                )
                Text(
                    text = "REPS",
                    style = tableHeaderStyle,
                    color = IrisTheme.colors.contentTertiary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(COL_REPS_WEIGHT)
                )
                Text(
                    text = "RIR",
                    style = tableHeaderStyle,
                    color = IrisTheme.colors.contentTertiary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(COL_RIR_WEIGHT)
                )
                Text(
                    text = "1RM",
                    style = tableHeaderStyle,
                    color = IrisTheme.colors.contentTertiary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.width(COL_1RM_WIDTH)
                )
                Spacer(Modifier.width(COL_CHECK_WIDTH))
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
                                val newlyCompleted = done == true && !row.isCompleted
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

// Shared vertical rail geometry ensuring strict 1:1 column alignment across table header,
// expanded active pill, completed set rows, and pending set rows.
private val SET_ROW_HORIZONTAL_INSET = 8.dp
private val SET_COL_SPACING = 6.dp
private val COL_NUM_WIDTH = 22.dp
private const val COL_KG_WEIGHT = 1.18f
private const val COL_REPS_WEIGHT = 1.12f
private const val COL_RIR_WEIGHT = 0.70f
private val COL_1RM_WIDTH = 44.dp
private val COL_CHECK_WIDTH = 40.dp
private val SET_CHECK_SHAPE = RoundedCornerShape(12.dp)

@Composable
private fun FocusedActiveSetPill(
    row: TodaySetUiRow,
    weightStepKg: Double,
    weekTargetRirHint: String,
    focusedField: FocusedSetField,
    onFocusField: (FocusedSetField) -> Unit,
    onUpdate: (Double?, Int?, Double?, Boolean?, Boolean) -> Unit,
    onCycleWeightStep: () -> Unit,
    onOpenPlateCalculator: (Double?) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val semantics = LocalSemanticColors.current
    val irisHaptics = LocalColorOSHaptics.current
    val focusManager = LocalFocusManager.current
    val accent = IrisTheme.colors.accent

    // Keyed strictly by row.setNumber so Room echoes never clobber mid-keystroke text (e.g. "82.").
    var weightText by remember(row.setNumber) {
        mutableStateOf(row.weightKg?.let { TrainingCalculators.formatWeight(it) } ?: "")
    }
    var repsText by remember(row.setNumber) {
        mutableStateOf(row.reps?.toString() ?: "")
    }
    var rirText by remember(row.setNumber) {
        mutableStateOf(row.rir?.let { TrainingCalculators.formatWeight(it) } ?: "")
    }
    var weightHasFocus by remember(row.setNumber) { mutableStateOf(false) }
    var repsHasFocus by remember(row.setNumber) { mutableStateOf(false) }
    var rirHasFocus by remember(row.setNumber) { mutableStateOf(false) }
    // Suppresses redundant trailing focus-loss flush triggered synchronously by clearFocus() on check-off.
    var suppressNextFocusFlush by remember(row.setNumber) { mutableStateOf(false) }

    LaunchedEffect(row.setNumber, row.weightKg, weightHasFocus) {
        if (!weightHasFocus) {
            val formatted = row.weightKg?.let { TrainingCalculators.formatWeight(it) } ?: ""
            if (weightText != formatted) weightText = formatted
        }
    }
    LaunchedEffect(row.setNumber, row.reps, repsHasFocus) {
        if (!repsHasFocus) {
            val formatted = row.reps?.toString() ?: ""
            if (repsText != formatted) repsText = formatted
        }
    }
    LaunchedEffect(row.setNumber, row.rir, rirHasFocus) {
        if (!rirHasFocus) {
            val formatted = row.rir?.let { TrainingCalculators.formatWeight(it) } ?: ""
            if (rirText != formatted) rirText = formatted
        }
    }

    // Field-only write (isCompleted = null): preserves persisted completion in DB and never reverts a checked set.
    val flushDraftFields: () -> Unit = {
        if (suppressNextFocusFlush) {
            suppressNextFocusFlush = false
        } else {
            onUpdate(weightText.toDoubleOrNull(), repsText.toIntOrNull(), rirText.toDoubleOrNull(), null, false)
        }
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
        val current = weightText.toDoubleOrNull() ?: row.ghostWeightKg ?: 0.0
        val updated = (current + delta).coerceAtLeast(0.0)
        val formatted = TrainingCalculators.formatWeight(updated)
        weightText = formatted
        onUpdate(updated, repsText.toIntOrNull(), rirText.toDoubleOrNull(), null, false)
    }

    val stepRepsBy: (Int) -> Unit = { delta ->
        val current = repsText.toIntOrNull() ?: row.ghostReps ?: 0
        val updated = (current + delta).coerceAtLeast(0)
        repsText = updated.toString()
        onUpdate(weightText.toDoubleOrNull(), updated, rirText.toDoubleOrNull(), null, false)
    }

    val applyQuickRir: (Int) -> Unit = { value ->
        rirText = value.toString()
        onUpdate(weightText.toDoubleOrNull(), repsText.toIntOrNull(), value.toDouble(), null, false)
    }

    val onToggleCompleted: (Boolean) -> Unit = toggle@{ checked ->
        val parsedWeight = weightText.toDoubleOrNull()
        val parsedReps = repsText.toIntOrNull()
        val parsedRir = rirText.toDoubleOrNull()
        val committedWeight = if (checked) {
            parsedWeight ?: row.ghostWeightKg
        } else {
            parsedWeight
        }
        val committedReps = if (checked) {
            parsedReps ?: row.ghostReps
        } else {
            parsedReps
        }
        if (checked) {
            val invalidReps = committedReps == null || committedReps <= 0
            val invalidWeight = committedWeight != null && committedWeight < 0.0
            if (invalidReps || invalidWeight) {
                irisHaptics.perform(IrisHaptic.Reject)
                return@toggle
            }
            if (weightText.isEmpty() && committedWeight != null) {
                weightText = TrainingCalculators.formatWeight(committedWeight)
            }
            if (repsText.isEmpty() && committedReps != null) {
                repsText = committedReps.toString()
            }
        }
        // Single atomic commit: suppress the synchronous blur flush fired by clearFocus()/advance
        suppressNextFocusFlush = weightHasFocus || repsHasFocus || rirHasFocus
        // Safeguard 3: only trigger rest timer when transitioning unchecked -> checked
        onUpdate(committedWeight, committedReps, parsedRir, checked, checked && !row.isCompleted)
    }

    val activeShape = RoundedCornerShape(18.dp)
    val activeBg = accent.copy(alpha = if (isDark) 0.14f else 0.08f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(activeShape)
            .background(activeBg)
            .irisTopLitRim(
                shape = activeShape,
                isDark = isDark,
                strokeWidth = 1.dp,
                topColor = accent.copy(alpha = if (isDark) 0.34f else 0.24f),
                bottomColor = accent.copy(alpha = if (isDark) 0.10f else 0.08f)
            )
            .padding(horizontal = SET_ROW_HORIZONTAL_INSET, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // Active Set Row: # | KG | REPS | RIR | 1RM | ✓ (strictly locked to shared column rails)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SET_COL_SPACING),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(COL_NUM_WIDTH)
                    .height(COL_NUM_WIDTH)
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
                    onUpdate(clean.toDoubleOrNull(), repsText.toIntOrNull(), rirText.toDoubleOrNull(), null, false)
                },
                placeholder = weightPlaceholder,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    flushDraftFields()
                    focusManager.clearFocus()
                }),
                onFocusChange = { focused ->
                    weightHasFocus = focused
                    if (focused) {
                        suppressNextFocusFlush = false
                        onFocusField(FocusedSetField.WEIGHT)
                    } else {
                        flushDraftFields()
                    }
                },
                highlighted = focusedField == FocusedSetField.WEIGHT,
                inlineSuffix = "kg",
                horizontalPadding = 5.dp,
                modifier = Modifier.weight(COL_KG_WEIGHT)
            )

            CompactNumberPillField(
                value = repsText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() }
                    repsText = clean
                    onUpdate(weightText.toDoubleOrNull(), clean.toIntOrNull(), rirText.toDoubleOrNull(), null, false)
                },
                placeholder = repsPlaceholder,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    flushDraftFields()
                    focusManager.clearFocus()
                }),
                onFocusChange = { focused ->
                    repsHasFocus = focused
                    if (focused) {
                        suppressNextFocusFlush = false
                        onFocusField(FocusedSetField.REPS)
                    } else {
                        flushDraftFields()
                    }
                },
                highlighted = focusedField == FocusedSetField.REPS,
                horizontalPadding = 4.dp,
                placeholderFontSize = 14.sp,
                modifier = Modifier.weight(COL_REPS_WEIGHT)
            )

            CompactNumberPillField(
                value = rirText,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() || it == '.' }
                    rirText = clean
                    onUpdate(weightText.toDoubleOrNull(), repsText.toIntOrNull(), clean.toDoubleOrNull(), null, false)
                },
                placeholder = weekTargetRirHint,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    flushDraftFields()
                    focusManager.clearFocus()
                }),
                onFocusChange = { focused ->
                    rirHasFocus = focused
                    if (focused) {
                        suppressNextFocusFlush = false
                        onFocusField(FocusedSetField.RIR)
                    } else {
                        flushDraftFields()
                    }
                },
                highlighted = focusedField == FocusedSetField.RIR,
                horizontalPadding = 2.dp,
                placeholderFontSize = 14.sp,
                modifier = Modifier.weight(COL_RIR_WEIGHT)
            )

            IrisRollingText(
                text = live1RmText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isGhost1Rm) FontWeight.Medium else FontWeight.Bold
                ),
                color = if (isGhost1Rm) IrisTheme.colors.contentTertiary else IrisTheme.colors.content,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(COL_1RM_WIDTH)
            )

            Box(
                modifier = Modifier.width(COL_CHECK_WIDTH),
                contentAlignment = Alignment.Center
            ) {
                IrisSetCheckButton(
                    checked = row.isCompleted,
                    onCheckedChange = onToggleCompleted,
                    emphasizedActive = true,
                    buttonSize = 38.dp,
                    shape = SET_CHECK_SHAPE
                )
            }
        }

        // Contextual Quick-Stepper / 0..4 RIR Frosted Pill Bar
        if (focusedField == FocusedSetField.RIR) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FocusedStepChip(
                    label = "±$stepLabel",
                    selected = true,
                    onClick = onCycleWeightStep,
                    modifier = Modifier.weight(0.95f)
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
                    modifier = Modifier.weight(0.82f)
                )
                FocusedStepChip(
                    label = "+1r",
                    onClick = { stepRepsBy(1) },
                    modifier = Modifier.weight(0.82f)
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .colorOsInteractiveSurface(
                            shape = CircleShape,
                            backgroundColor = accent.copy(alpha = if (isDark) 0.22f else 0.14f),
                            contourStyle = ColorOsContourStyle.GLASS_SPECULAR,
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
                        tint = IrisTheme.colors.accentText,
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
    val isDark = LocalIsDarkTheme.current
    val accent = IrisTheme.colors.accent
    val pillBg = when {
        selected -> accent.copy(alpha = if (isDark) 0.22f else 0.14f)
        isDark -> Color(0xFF1C1C1E).copy(alpha = 0.92f)
        else -> IrisTheme.colors.surface.copy(alpha = 0.92f)
    }
    Box(
        modifier = modifier
            .height(34.dp)
            .colorOsInteractiveSurface(
                shape = CircleShape,
                backgroundColor = pillBg,
                contourStyle = ColorOsContourStyle.GLASS_SPECULAR,
                motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                haptic = IrisHaptic.Tick,
                withGlow = true,
                onClick = onClick
            )
            .padding(horizontal = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = if (selected) IrisTheme.colors.accentText else IrisTheme.colors.content,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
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
            .padding(horizontal = SET_ROW_HORIZONTAL_INSET, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(SET_COL_SPACING),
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
            modifier = Modifier.width(COL_NUM_WIDTH)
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
            modifier = Modifier.weight(COL_KG_WEIGHT)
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
            modifier = Modifier.weight(COL_REPS_WEIGHT)
        )
        Text(
            text = row.rir?.let { TrainingCalculators.formatWeight(it) } ?: "—",
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = IrisTheme.colors.contentSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(COL_RIR_WEIGHT)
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
            modifier = Modifier.width(COL_1RM_WIDTH)
        )
        Box(
            modifier = Modifier.width(COL_CHECK_WIDTH),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(SET_CHECK_SHAPE)
                    .background(semantics.optimalGreen),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Completed",
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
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
    val isDark = LocalIsDarkTheme.current
    val displayWeight = row.weightKg ?: row.ghostWeightKg
    val displayReps = row.reps ?: row.ghostReps
    val e1Rm = Estimated1RmCalculator.format(displayWeight, displayReps)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = SET_ROW_HORIZONTAL_INSET, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(SET_COL_SPACING),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${row.setNumber}",
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = IrisTheme.colors.contentTertiary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(COL_NUM_WIDTH)
        )
        Text(
            text = displayWeight?.let { TrainingCalculators.formatWeight(it) } ?: "—",
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = IrisTheme.colors.contentSecondary.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(COL_KG_WEIGHT)
        )
        Text(
            text = displayReps?.toString() ?: row.targetRepRange,
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = IrisTheme.colors.contentSecondary.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(COL_REPS_WEIGHT)
        )
        Text(
            text = row.rir?.let { TrainingCalculators.formatWeight(it) } ?: "—",
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = IrisTheme.colors.contentTertiary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(COL_RIR_WEIGHT)
        )
        Text(
            text = e1Rm,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = IrisTheme.colors.contentTertiary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(COL_1RM_WIDTH)
        )
        Box(
            modifier = Modifier.width(COL_CHECK_WIDTH),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(SET_CHECK_SHAPE)
                    .background(IrisTheme.colors.field)
                    .irisTopLitRim(shape = SET_CHECK_SHAPE, isDark = isDark),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Tap to focus set",
                    tint = IrisTheme.colors.contentTertiary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun FocusedWarmupRow(
    row: TodayWarmupUiRow,
    onUpdate: (Double?, Int?, Boolean?) -> Unit,
    onDelete: () -> Unit
) {
    val irisHaptics = LocalColorOSHaptics.current
    val focusManager = LocalFocusManager.current
    var weightText by remember(row.setNumber) {
        mutableStateOf(row.weightKg?.let { TrainingCalculators.formatWeight(it) } ?: "")
    }
    var repsText by remember(row.setNumber) {
        mutableStateOf(row.reps?.toString() ?: "")
    }
    var weightHasFocus by remember(row.setNumber) { mutableStateOf(false) }
    var repsHasFocus by remember(row.setNumber) { mutableStateOf(false) }
    var suppressNextFocusFlush by remember(row.setNumber) { mutableStateOf(false) }

    LaunchedEffect(row.setNumber, row.weightKg, weightHasFocus) {
        if (!weightHasFocus) {
            val formatted = row.weightKg?.let { TrainingCalculators.formatWeight(it) } ?: ""
            if (weightText != formatted) weightText = formatted
        }
    }
    LaunchedEffect(row.setNumber, row.reps, repsHasFocus) {
        if (!repsHasFocus) {
            val formatted = row.reps?.toString() ?: ""
            if (repsText != formatted) repsText = formatted
        }
    }

    val flushWarmupDraft: () -> Unit = {
        if (suppressNextFocusFlush) {
            suppressNextFocusFlush = false
        } else {
            onUpdate(weightText.toDoubleOrNull(), repsText.toIntOrNull(), null)
        }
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
                onUpdate(clean.toDoubleOrNull(), repsText.toIntOrNull(), null)
            },
            placeholder = weightPh,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                flushWarmupDraft()
                focusManager.clearFocus()
            }),
            onFocusChange = { focused ->
                weightHasFocus = focused
                if (focused) {
                    suppressNextFocusFlush = false
                } else {
                    flushWarmupDraft()
                }
            },
            modifier = Modifier.weight(1.1f)
        )
        CompactNumberPillField(
            value = repsText,
            onValueChange = { raw ->
                val clean = raw.filter { it.isDigit() }
                repsText = clean
                onUpdate(weightText.toDoubleOrNull(), clean.toIntOrNull(), null)
            },
            placeholder = repsPh,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                flushWarmupDraft()
                focusManager.clearFocus()
            }),
            onFocusChange = { focused ->
                repsHasFocus = focused
                if (focused) {
                    suppressNextFocusFlush = false
                } else {
                    flushWarmupDraft()
                }
            },
            modifier = Modifier.weight(0.9f)
        )
        IrisSetCheckButton(
            checked = row.isCompleted,
            onCheckedChange = toggle@{ checked ->
                val parsedW = weightText.toDoubleOrNull()
                val parsedR = repsText.toIntOrNull()
                val cw = if (checked) parsedW ?: row.ghostWeightKg else parsedW
                val cr = if (checked) parsedR ?: row.ghostReps else parsedR
                if (checked) {
                    if (cr == null || cr <= 0 || (cw != null && cw < 0.0)) {
                        irisHaptics.perform(IrisHaptic.Reject)
                        return@toggle
                    }
                    if (weightText.isEmpty() && cw != null) weightText = TrainingCalculators.formatWeight(cw)
                    if (repsText.isEmpty()) repsText = cr.toString()
                }
                suppressNextFocusFlush = weightHasFocus || repsHasFocus
                onUpdate(cw, cr, checked)
                if (checked) {
                    focusManager.clearFocus()
                }
            }
        )
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .irisClickable(onClick = onDelete, haptic = IrisHaptic.Tap),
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
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove warm-up",
                    tint = IrisTheme.colors.contentSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun FocusedLastSessionCard(
    history: PriorExerciseSessionUi?,
    onOpenFullHistory: () -> Unit
) {
    MartinCard(
        irisGlassRim = true,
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
        val historyHeaderStyle = MaterialTheme.typography.labelSmall.copy(
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("#", style = historyHeaderStyle, color = IrisTheme.colors.contentTertiary, textAlign = TextAlign.Center, modifier = Modifier.width(24.dp))
            Text("KG", style = historyHeaderStyle, color = IrisTheme.colors.contentTertiary, textAlign = TextAlign.Center, modifier = Modifier.weight(1.1f))
            Text("REPS", style = historyHeaderStyle, color = IrisTheme.colors.contentTertiary, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            Text("RIR", style = historyHeaderStyle, color = IrisTheme.colors.contentTertiary, textAlign = TextAlign.Center, modifier = Modifier.weight(0.8f))
            Text("1RM", style = historyHeaderStyle, color = IrisTheme.colors.contentTertiary, textAlign = TextAlign.End, modifier = Modifier.width(48.dp))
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
private fun FocusedLiveStatusText(
    sessionPhase: WorkoutSessionPhase,
    startedAtEpochMs: Long?,
    progressSuffix: String
) {
    var nowMs by remember(sessionPhase, startedAtEpochMs) {
        mutableLongStateOf(System.currentTimeMillis())
    }
    LaunchedEffect(sessionPhase, startedAtEpochMs) {
        if (sessionPhase == WorkoutSessionPhase.ACTIVE && startedAtEpochMs != null) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }
    val statusLabel = when (sessionPhase) {
        WorkoutSessionPhase.ACTIVE -> {
            val elapsedSec = if (startedAtEpochMs != null) {
                ((nowMs - startedAtEpochMs).coerceAtLeast(0L) / 1_000L).toInt()
            } else {
                0
            }
            "${WorkoutSessionLifecycle.formatLiveClock(elapsedSec)} · $progressSuffix"
        }
        WorkoutSessionPhase.IDLE -> "00:00 · $progressSuffix"
        WorkoutSessionPhase.COMPLETED -> progressSuffix
    }
    Text(
        text = statusLabel,
        style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum"
        ),
        color = IrisTheme.colors.content,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun FocusedFloatingRestControl(
    timerStateFlow: StateFlow<RestTimerState>,
    currentExercise: TodayExerciseUiItem,
    onStartRestTimer: (Int?) -> Unit,
    onOpenRestPresets: () -> Unit,
    onAdjustTimer: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onDismissTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timer by timerStateFlow.collectAsStateWithLifecycle()
    val colors = IrisTheme.colors
    val pillShape = IrisTheme.shapes.pill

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
            .irisDoubleGlassRim(pillShape, isDark = colors.isDark)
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
                        text = "${currentExercise.exercise.restSeconds.coerceAtLeast(15)}s",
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
            // Active / Done: shares the unified IrisRestTimerPill component with global tabs
            IrisRestTimerPill(
                timer = timer,
                onAdjust = onAdjustTimer,
                onTogglePause = onTogglePause,
                onDismiss = onDismissTimer,
                wrapInGlass = false
            )
        }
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
                    text = TrainingCalculators.cleanExerciseDisplayName(target.displayName.ifBlank { exercise.name }),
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
