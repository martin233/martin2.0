package com.martin.fitness.ui.supplements

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.martin.fitness.data.local.SupplementItemEntity
import com.martin.fitness.domain.SupplementAdherenceCalculator
import com.martin.fitness.domain.SupplementContextTag
import com.martin.fitness.domain.SupplementDueStatus
import com.martin.fitness.domain.SupplementSchedule
import com.martin.fitness.domain.SupplementSlot
import com.martin.fitness.ui.components.AdaptiveBottomSheet
import com.martin.fitness.ui.components.AdaptiveDialog
import com.martin.fitness.ui.components.AdaptiveSegmentedTabs
import com.martin.fitness.ui.components.AdaptiveSwitch
import com.martin.fitness.ui.components.ColorOsContourStyle
import com.martin.fitness.ui.components.ColorOsMotionMode
import com.martin.fitness.ui.components.IrisGlassAddButton
import com.martin.fitness.ui.components.LabeledPillField
import com.martin.fitness.ui.components.MartinCard
import com.martin.fitness.ui.components.SemanticBadge
import com.martin.fitness.ui.components.colorOsInteractiveSurface
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.LocalSemanticColors
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import dev.irisui.navigation.IrisBackButton
import dev.irisui.navigation.IrisLargeTitleScaffold
import dev.irisui.navigation.IrisTopBarDefaults
import dev.irisui.navigation.titleScrollOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SupplementsScreen(
    onBack: () -> Unit,
    viewModel: SupplementsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current
    val semantics = LocalSemanticColors.current
    val listState = rememberLazyListState()

    val primaryInk = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
    val secondaryInk = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
    val accent = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
    val fieldBg = if (style.isColorOsFluid) IrisTheme.colors.field else MaterialTheme.colorScheme.surfaceContainerHigh
    val pillShape = if (style.isColorOsFluid) IrisTheme.shapes.pill else RoundedCornerShape(14.dp)

    var showEditorSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<SupplementItemEntity?>(null) }
    var editingSlotReminder by remember { mutableStateOf<SupplementSlot?>(null) }
    var lastEditingSlotReminder by remember { mutableStateOf(SupplementSlot.MORNING) }
    if (editingSlotReminder != null) {
        lastEditingSlotReminder = editingSlotReminder!!
    }
    var deleteCandidate by remember { mutableStateOf<SupplementItemEntity?>(null) }
    var pausedExpanded by remember { mutableStateOf(false) }

    val dateLabel = remember(state.selectedDate) {
        state.selectedDate.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
    }

    val listContent: @Composable (PaddingValues, (@Composable () -> Unit)?) -> Unit = { padding, largeTitle ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (largeTitle != null) {
                item(key = "supp_large_title") {
                    largeTitle()
                }
            }

            // Yesterday / Today Backfill Switcher
            item(key = "supp_day_switcher") {
                AdaptiveSegmentedTabs(
                    options = listOf("Yesterday", "Today"),
                    selectedIndex = if (state.selectedDayOffset == -1) 0 else 1,
                    onSelectedChange = { idx ->
                        viewModel.selectDayOffset(if (idx == 0) -1 else 0)
                    }
                )
            }

            // Compact Adherence, 7-Day Streak & Low Stock Card
            item(key = "supp_adherence_card") {
                val summary = state.dailySummary
                val emerald = Color(0xFF22C55E)
                MartinCard(
                    containerColor = if (summary.isComplete) {
                        emerald.copy(alpha = if (isDark) 0.16f else 0.10f)
                    } else {
                        Color.Unspecified
                    },
                    borderColor = if (summary.isComplete) {
                        emerald.copy(alpha = if (isDark) 0.45f else 0.30f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    irisAccentBorderColor = if (summary.isComplete) emerald else Color.Unspecified
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${summary.takenRequiredCount} / ${summary.totalRequiredCount} taken",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = primaryInk,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = buildString {
                                    append(dateLabel)
                                    append(if (state.isSelectedDateTrainingDay) " · Training day" else " · Rest day")
                                    if (state.isDeloadWeek) append(" · Deload")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = secondaryInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        SemanticBadge(
                            text = "${state.currentStreakDays}d streak",
                            containerColor = if (state.currentStreakDays > 0) {
                                semantics.topSetAmberContainer
                            } else {
                                fieldBg
                            },
                            contentColor = if (state.currentStreakDays > 0) {
                                semantics.topSetAmberOnContainer
                            } else {
                                secondaryInk
                            },
                            leadingDotColor = if (state.currentStreakDays > 0) semantics.topSetAmber else null
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // 7-Day Adherence Strip (M T W T F S S)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        state.sevenDayStrip.forEach { day ->
                            val isPartial = !day.isComplete && day.takenRequiredCount > 0
                            val dotBg = when {
                                day.isComplete -> semantics.optimalGreen
                                isPartial -> accent.copy(alpha = 0.28f)
                                else -> fieldBg
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(dotBg)
                                        .then(
                                            if (day.isToday && !day.isComplete) {
                                                Modifier.border(1.5.dp, accent, CircleShape)
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (day.isComplete) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Complete",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else if (isPartial) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                    }
                                }
                                Text(
                                    text = day.dayInitial,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium,
                                    color = if (day.isToday) primaryInk else secondaryInk,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Low Stock Banner (only when any tracked supplement is low)
                    if (summary.lowStockItems.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            summary.lowStockItems.forEach { lowItem ->
                                SemanticBadge(
                                    text = "Low · ${lowItem.name} (${lowItem.servingsRemaining ?: 0} left)",
                                    containerColor = semantics.topSetAmberContainer,
                                    contentColor = semantics.topSetAmberOnContainer,
                                    leadingDotColor = semantics.topSetAmber
                                )
                            }
                        }
                    }
                }
            }

            // Empty stack fallback (only if user deleted/paused every item)
            if (state.slotGroups.isEmpty()) {
                item(key = "supp_empty_state") {
                    MartinCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No active supplements",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryInk
                            )
                            Text(
                                text = "Tap + in the top right to add your daily stack.",
                                style = MaterialTheme.typography.bodySmall,
                                color = secondaryInk,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Grouped Time-Slot Stack Cards (only non-empty slots rendered)
            items(state.slotGroups, key = { "slot_${it.slot.key}" }) { group ->
                SupplementSlotCard(
                    group = group,
                    onToggleItem = { viewModel.toggleSupplementTaken(it) },
                    onEditItem = {
                        editingItem = it
                        showEditorSheet = true
                    },
                    onTakeAll = { viewModel.takeAllInSlot(group) },
                    onEditReminder = { editingSlotReminder = group.slot }
                )
            }

            // Collapsible Paused (N) section so disabling the only item in a slot never hides it permanently
            if (state.pausedItems.isNotEmpty()) {
                item(key = "supp_paused_section") {
                    val chevronRotation by animateFloatAsState(
                        targetValue = if (pausedExpanded) 180f else 0f,
                        label = "pausedChevron"
                    )
                    MartinCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .colorOsInteractiveSurface(
                                    shape = RoundedCornerShape(14.dp),
                                    backgroundColor = Color.Transparent,
                                    contourStyle = ColorOsContourStyle.NONE,
                                    motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                    haptic = IrisHaptic.Tap,
                                    withGlow = true,
                                    onClick = { pausedExpanded = !pausedExpanded }
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PauseCircleOutline,
                                contentDescription = null,
                                tint = secondaryInk,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Paused (${state.pausedItems.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryInk,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                softWrap = false
                            )
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = if (pausedExpanded) "Collapse" else "Expand",
                                tint = secondaryInk,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(chevronRotation)
                            )
                        }

                        AnimatedVisibility(visible = pausedExpanded) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                state.pausedItems.forEach { pausedItem ->
                                    SupplementHairlineDivider()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .colorOsInteractiveSurface(
                                                shape = RoundedCornerShape(14.dp),
                                                backgroundColor = Color.Transparent,
                                                contourStyle = ColorOsContourStyle.NONE,
                                                motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                                haptic = IrisHaptic.Tap,
                                                withGlow = true,
                                                onClick = {
                                                    editingItem = pausedItem
                                                    showEditorSheet = true
                                                }
                                            )
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pausedItem.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = primaryInk.copy(alpha = 0.72f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${SupplementSlot.fromKey(pausedItem.slot).displayName} · ${pausedItem.dosage}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = secondaryInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        SemanticBadge(
                                            text = "Edit",
                                            containerColor = fieldBg,
                                            contentColor = secondaryInk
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

    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTopInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    if (style.isColorOsFluid) {
        val pageBg = IrisTheme.colors.background
        IrisLargeTitleScaffold(
            title = "Supplements",
            subtitle = "Daily Stack, Refills & Streaks",
            scrollOffset = listState.titleScrollOffset(),
            navigationIcon = {
                IrisBackButton(onClick = onBack)
            },
            actions = {
                IrisGlassAddButton(
                    onClick = {
                        editingItem = null
                        showEditorSheet = true
                    }
                )
            },
            bottomBar = null
        ) { scaffoldPadding ->
            val merged = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = scaffoldPadding.calculateTopPadding() + 8.dp,
                bottom = maxOf(scaffoldPadding.calculateBottomPadding(), navBottomInset) + 36.dp
            )
            Box(modifier = Modifier.fillMaxSize()) {
                listContent(merged) {
                    LargeTitle(horizontalPadding = 0.dp)
                }

                // Soft collapsed top-bar clearance scrim strictly BEHIND `← Supplements`
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(statusTopInset + IrisTopBarDefaults.Height + 16.dp)
                        .background(
                            Brush.verticalGradient(
                                0.0f to pageBg,
                                0.72f to pageBg.copy(alpha = 0.92f),
                                1.0f to Color.Transparent
                            )
                        )
                )

                // Soft bottom gesture-bar scrim
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(navBottomInset + 28.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    pageBg.copy(alpha = 0.85f),
                                    pageBg
                                )
                            )
                        )
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            listContent(
                PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 76.dp),
                null
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .size(52.dp)
                    .colorOsInteractiveSurface(
                        shape = pillShape,
                        backgroundColor = accent,
                        contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                        motionMode = ColorOsMotionMode.FLOATING_2D,
                        haptic = IrisHaptic.Confirm,
                        withGlow = true,
                        onClick = {
                            editingItem = null
                            showEditorSheet = true
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add supplement", tint = Color.White)
            }
        }
    }

    // Add / Edit Supplement Bottom Sheet
    SupplementEditorSheet(
        visible = showEditorSheet,
        existing = editingItem,
        onSave = { name, dosage, slot, schedule, customDays, contextTag, pauseOnDeload, notes, servings, lowThresh, enabled ->
            viewModel.saveSupplement(
                existing = editingItem,
                name = name,
                dosage = dosage,
                slot = slot,
                schedule = schedule,
                customDays = customDays,
                contextTag = contextTag,
                pauseOnDeload = pauseOnDeload,
                notes = notes,
                servingsRemaining = servings,
                lowStockThreshold = lowThresh,
                isEnabled = enabled
            )
            showEditorSheet = false
            editingItem = null
        },
        onRequestDelete = { candidate ->
            showEditorSheet = false
            deleteCandidate = candidate
        },
        onDismiss = {
            showEditorSheet = false
        }
    )

    // Slot Reminder Time & Toggle Sheet
    SlotReminderSheet(
        visible = editingSlotReminder != null,
        slot = lastEditingSlotReminder,
        config = state.reminderSettings.configFor(lastEditingSlotReminder),
        followUpEnabled = state.reminderSettings.followUpNudgeEnabled,
        onSave = { enabled, hour, minute, followUp ->
            viewModel.updateSlotReminder(lastEditingSlotReminder, enabled, hour, minute)
            viewModel.setFollowUpNudgeEnabled(followUp)
            editingSlotReminder = null
        },
        onDismiss = { editingSlotReminder = null }
    )

    // Delete Confirmation Dialog
    AdaptiveDialog(
        visible = deleteCandidate != null,
        onDismissRequest = { deleteCandidate = null },
        title = "Delete Supplement?",
        message = "Remove ${deleteCandidate?.name.orEmpty()} and its intake logs from your stack?",
        confirmText = "Delete",
        destructive = true,
        onConfirm = {
            deleteCandidate?.let { viewModel.deleteSupplement(it.id) }
            deleteCandidate = null
        }
    )
}

@Composable
private fun SupplementSlotCard(
    group: SupplementSlotGroupUi,
    onToggleItem: (SupplementItemEntity) -> Unit,
    onEditItem: (SupplementItemEntity) -> Unit,
    onTakeAll: () -> Unit,
    onEditReminder: () -> Unit
) {
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current
    val semantics = LocalSemanticColors.current
    val primaryInk = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
    val secondaryInk = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
    val accent = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
    val fieldBg = if (style.isColorOsFluid) IrisTheme.colors.field else MaterialTheme.colorScheme.surfaceContainerHigh
    val pillShape = if (style.isColorOsFluid) IrisTheme.shapes.pill else RoundedCornerShape(14.dp)

    val (slotIcon, slotTint) = slotVisualFor(group.slot, accent, semantics)
    val reminderLabel = when {
        !group.reminderConfig.enabled -> "Off"
        group.slot == SupplementSlot.POST_WORKOUT -> "${group.reminderConfig.formatTime24h()} · Auto"
        else -> group.reminderConfig.formatTime24h()
    }

    MartinCard(contentPadding = PaddingValues(vertical = 6.dp)) {
        // Card Header: Slot icon + title, reminder chip, and 1-tap Take All / Taken pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(slotTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = slotIcon,
                    contentDescription = null,
                    tint = slotTint,
                    modifier = Modifier.size(19.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.slot.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = primaryInk,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .colorOsInteractiveSurface(
                            shape = pillShape,
                            backgroundColor = fieldBg,
                            contourStyle = ColorOsContourStyle.RECESSED_PILL,
                            motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                            haptic = IrisHaptic.Tap,
                            withGlow = true,
                            onClick = onEditReminder
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (group.reminderConfig.enabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                        contentDescription = "Edit reminder",
                        tint = if (group.reminderConfig.enabled) accent else secondaryInk,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = reminderLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (group.reminderConfig.enabled) primaryInk else secondaryInk,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // 1-Tap Take All / ✓ Taken Pill
            val allDone = group.allRequiredTaken
            val ctaBg = if (allDone) {
                semantics.optimalGreenContainer
            } else {
                accent
            }
            val ctaFg = if (allDone) {
                semantics.optimalGreenOnContainer
            } else {
                Color.White
            }
            Row(
                modifier = Modifier
                    .height(34.dp)
                    .colorOsInteractiveSurface(
                        shape = pillShape,
                        backgroundColor = ctaBg,
                        contourStyle = if (allDone) ColorOsContourStyle.COMPLETED_EMERALD else ColorOsContourStyle.ACCENT_PRIMARY,
                        motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                        haptic = IrisHaptic.Confirm,
                        withGlow = !allDone,
                        enabled = !allDone,
                        onClick = onTakeAll
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (allDone) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = ctaFg,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = if (allDone) "Taken" else "Take All",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = ctaFg,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Supplement Rows
        group.rows.forEach { row ->
            SupplementHairlineDivider()
            val item = row.item
            val isOptionalOrPaused = row.dueStatus != SupplementDueStatus.REQUIRED
            val contentAlpha = if (isOptionalOrPaused && !row.isTaken) 0.62f else 1f
            val contextTag = SupplementContextTag.fromKey(item.contextTag)
            val schedule = SupplementSchedule.fromKey(item.schedule)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .colorOsInteractiveSurface(
                        shape = RoundedCornerShape(14.dp),
                        backgroundColor = Color.Transparent,
                        contourStyle = ColorOsContourStyle.NONE,
                        motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                        haptic = IrisHaptic.Tap,
                        withGlow = true,
                        onClick = { onEditItem(item) }
                    )
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Individual Check Circle
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .colorOsInteractiveSurface(
                            shape = CircleShape,
                            backgroundColor = if (row.isTaken) semantics.optimalGreen else fieldBg,
                            contourStyle = if (row.isTaken) ColorOsContourStyle.COMPLETED_EMERALD else ColorOsContourStyle.RECESSED_PILL,
                            motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                            haptic = IrisHaptic.Selection,
                            withGlow = true,
                            onClick = { onToggleItem(item) }
                        )
                        .then(
                            if (!row.isTaken) {
                                Modifier.border(
                                    width = 1.dp,
                                    color = if (isDark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.16f),
                                    shape = CircleShape
                                )
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (row.isTaken) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Taken",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .alpha(contentAlpha),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                textDecoration = if (row.isTaken) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = primaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (item.dosage.isNotBlank()) {
                            SemanticBadge(
                                text = item.dosage,
                                containerColor = fieldBg,
                                contentColor = secondaryInk
                            )
                        }
                    }

                    // Context / Schedule / Rest-Day / Deload / Servings chips
                    val statusTag: Pair<String, Boolean>? = when (row.dueStatus) {
                        SupplementDueStatus.OPTIONAL_REST_DAY -> "Rest day · optional" to false
                        SupplementDueStatus.PAUSED_DELOAD -> "Deload pause" to false
                        SupplementDueStatus.NOT_SCHEDULED_TODAY -> "Off schedule" to false
                        else -> if (schedule != SupplementSchedule.DAILY) schedule.shortBadge to false else null
                    }
                    val hasChips = contextTag != SupplementContextTag.NONE || statusTag != null || item.servingsRemaining != null
                    if (hasChips) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (contextTag != SupplementContextTag.NONE) {
                                SemanticBadge(
                                    text = contextTag.displayName,
                                    containerColor = accent.copy(alpha = 0.14f),
                                    contentColor = accent
                                )
                            }
                            if (statusTag != null) {
                                SemanticBadge(
                                    text = statusTag.first,
                                    containerColor = fieldBg,
                                    contentColor = secondaryInk
                                )
                            }
                            if (item.servingsRemaining != null) {
                                SemanticBadge(
                                    text = "${item.servingsRemaining} left",
                                    containerColor = if (row.isLowStock) semantics.topSetAmberContainer else fieldBg,
                                    contentColor = if (row.isLowStock) semantics.topSetAmberOnContainer else secondaryInk
                                )
                            }
                        }
                    }

                    if (item.notes.isNotBlank()) {
                        Text(
                            text = item.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SupplementHairlineDivider() {
    val isDark = LocalIsDarkTheme.current
    val hairlineColor = if (LocalAppStyle.current.isColorOsFluid) {
        if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.06f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }
    HorizontalDivider(
        modifier = Modifier.padding(start = 64.dp, end = 16.dp),
        thickness = 0.6.dp,
        color = hairlineColor
    )
}

@Composable
private fun slotVisualFor(
    slot: SupplementSlot,
    accent: Color,
    semantics: com.martin.fitness.ui.theme.SemanticColors
): Pair<ImageVector, Color> = when (slot) {
    SupplementSlot.MORNING -> Icons.Rounded.WbSunny to semantics.topSetAmber
    SupplementSlot.LUNCH -> Icons.Rounded.Restaurant to semantics.optimalGreen
    SupplementSlot.PRE_WORKOUT -> Icons.Rounded.Bolt to semantics.sprintRose
    SupplementSlot.POST_WORKOUT -> Icons.Rounded.FitnessCenter to accent
    SupplementSlot.EVENING -> Icons.Rounded.WbTwilight to semantics.zone2Cyan
    SupplementSlot.NIGHT -> Icons.Rounded.Bedtime to semantics.plyoViolet
}

@Composable
private fun SupplementEditorSheet(
    visible: Boolean,
    existing: SupplementItemEntity?,
    onSave: (
        name: String,
        dosage: String,
        slot: SupplementSlot,
        schedule: SupplementSchedule,
        customDays: Set<Int>,
        contextTag: SupplementContextTag,
        pauseOnDeload: Boolean,
        notes: String,
        servingsRemaining: Int?,
        lowStockThreshold: Int,
        isEnabled: Boolean
    ) -> Unit,
    onRequestDelete: (SupplementItemEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalAppStyle.current
    val semantics = LocalSemanticColors.current

    var name by remember(visible, existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var dosage by remember(visible, existing?.id) { mutableStateOf(existing?.dosage.orEmpty()) }
    var slot by remember(visible, existing?.id) {
        mutableStateOf(existing?.let { SupplementSlot.fromKey(it.slot) } ?: SupplementSlot.MORNING)
    }
    var schedule by remember(visible, existing?.id) {
        mutableStateOf(existing?.let { SupplementSchedule.fromKey(it.schedule) } ?: SupplementSchedule.DAILY)
    }
    var customDays by remember(visible, existing?.id) {
        mutableStateOf(
            existing?.let { SupplementAdherenceCalculator.parseCustomDays(it.customDaysCsv) }
                ?.takeIf { it.isNotEmpty() } ?: setOf(1, 3, 5)
        )
    }
    var contextTag by remember(visible, existing?.id) {
        mutableStateOf(existing?.let { SupplementContextTag.fromKey(it.contextTag) } ?: SupplementContextTag.NONE)
    }
    var pauseOnDeload by remember(visible, existing?.id) { mutableStateOf(existing?.pauseOnDeload ?: false) }
    var notes by remember(visible, existing?.id) { mutableStateOf(existing?.notes.orEmpty()) }
    var servingsText by remember(visible, existing?.id) {
        mutableStateOf(existing?.servingsRemaining?.toString().orEmpty())
    }
    var lowThresholdText by remember(visible, existing?.id) {
        mutableStateOf((existing?.lowStockThreshold ?: 7).toString())
    }
    var isEnabled by remember(visible, existing?.id) { mutableStateOf(existing?.isEnabled ?: true) }

    AdaptiveBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        showHandle = true
    ) {
        val primaryInk = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
        val secondaryInk = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
        val accent = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
        val fieldBg = if (style.isColorOsFluid) IrisTheme.colors.field else MaterialTheme.colorScheme.surfaceContainerHigh
        val pillShape = if (style.isColorOsFluid) IrisTheme.shapes.pill else RoundedCornerShape(14.dp)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) "Add Supplement" else "Edit Supplement",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = primaryInk
                )
                if (existing != null) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .colorOsInteractiveSurface(
                                shape = CircleShape,
                                backgroundColor = semantics.sprintRoseContainer,
                                contourStyle = ColorOsContourStyle.RECESSED_PILL,
                                motionMode = ColorOsMotionMode.FLOATING_2D,
                                haptic = IrisHaptic.Tick,
                                withGlow = true,
                                onClick = { onRequestDelete(existing) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete supplement",
                            tint = semantics.sprintRose,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledPillField(
                    label = "Name",
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "e.g. Creatine",
                    textAlign = TextAlign.Start,
                    modifier = Modifier.weight(1.5f)
                )
                LabeledPillField(
                    label = "Dosage",
                    value = dosage,
                    onValueChange = { dosage = it },
                    placeholder = "5 g",
                    textAlign = TextAlign.Start,
                    modifier = Modifier.weight(1f)
                )
            }

            // Time Slot Selector (all 6 slots)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Time Slot", style = MaterialTheme.typography.labelLarge, color = primaryInk)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SupplementSlot.entries.forEach { candidate ->
                        val selected = candidate == slot
                        SheetOptionPill(
                            label = candidate.displayName,
                            selected = selected,
                            onClick = { slot = candidate }
                        )
                    }
                }
            }

            // Schedule Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Schedule", style = MaterialTheme.typography.labelLarge, color = primaryInk)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SupplementSchedule.entries.forEach { candidate ->
                        SheetOptionPill(
                            label = candidate.displayName,
                            selected = candidate == schedule,
                            onClick = { schedule = candidate }
                        )
                    }
                }
                if (schedule == SupplementSchedule.CUSTOM_DAYS) {
                    val dayLabels = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        dayLabels.forEach { (dow, letter) ->
                            val selected = dow in customDays
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .colorOsInteractiveSurface(
                                        shape = pillShape,
                                        backgroundColor = if (selected) accent else fieldBg,
                                        contourStyle = if (selected) ColorOsContourStyle.ACCENT_PRIMARY else ColorOsContourStyle.RECESSED_PILL,
                                        motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                        haptic = IrisHaptic.Selection,
                                        withGlow = true,
                                        onClick = {
                                            customDays = if (selected && customDays.size > 1) {
                                                customDays - dow
                                            } else {
                                                customDays + dow
                                            }
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = letter,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color.White else primaryInk,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // Context Tag Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Context Tag", style = MaterialTheme.typography.labelLarge, color = primaryInk)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SupplementContextTag.entries.forEach { candidate ->
                        SheetOptionPill(
                            label = candidate.displayName,
                            selected = candidate == contextTag,
                            onClick = { contextTag = candidate }
                        )
                    }
                }
            }

            // Notes
            LabeledPillField(
                label = "Note (Optional)",
                value = notes,
                onValueChange = { notes = it },
                placeholder = "e.g. Half scoop late afternoon",
                textAlign = TextAlign.Start
            )

            // Servings & Quick Refill Chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabeledPillField(
                        label = "Servings Left (Optional)",
                        value = servingsText,
                        onValueChange = { servingsText = it.filter { ch -> ch.isDigit() }.take(4) },
                        placeholder = "Off",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1.2f)
                    )
                    LabeledPillField(
                        label = "Low Stock Alert",
                        value = lowThresholdText,
                        onValueChange = { lowThresholdText = it.filter { ch -> ch.isDigit() }.take(2) },
                        placeholder = "7",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(30, 60, 90).forEach { refill ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .colorOsInteractiveSurface(
                                    shape = pillShape,
                                    backgroundColor = fieldBg,
                                    contourStyle = ColorOsContourStyle.RECESSED_PILL,
                                    motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                                    haptic = IrisHaptic.Tick,
                                    withGlow = true,
                                    onClick = {
                                        val current = servingsText.toIntOrNull() ?: 0
                                        servingsText = (current + refill).toString()
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+$refill",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = accent,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Pause on Deload (W7) & Active switches
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pause on Deload (W7)", style = MaterialTheme.typography.titleSmall, color = primaryInk)
                    Text("Auto-skips in Week 7 deload", style = MaterialTheme.typography.bodySmall, color = secondaryInk)
                }
                AdaptiveSwitch(checked = pauseOnDeload, onCheckedChange = { pauseOnDeload = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Active in Stack", style = MaterialTheme.typography.titleSmall, color = primaryInk)
                    Text("Disabled items move to Paused", style = MaterialTheme.typography.bodySmall, color = secondaryInk)
                }
                AdaptiveSwitch(checked = isEnabled, onCheckedChange = { isEnabled = it })
            }

            // Save / Cancel Buttons
            val canSave = name.trim().isNotEmpty()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.85f)
                        .height(48.dp)
                        .colorOsInteractiveSurface(
                            shape = pillShape,
                            backgroundColor = fieldBg,
                            contourStyle = ColorOsContourStyle.RECESSED_PILL,
                            motionMode = ColorOsMotionMode.FLOATING_2D,
                            haptic = IrisHaptic.Tap,
                            withGlow = true,
                            onClick = onDismiss
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = primaryInk, maxLines = 1, softWrap = false)
                }
                Box(
                    modifier = Modifier
                        .weight(1.35f)
                        .height(48.dp)
                        .colorOsInteractiveSurface(
                            shape = pillShape,
                            backgroundColor = if (canSave) accent else fieldBg,
                            contourStyle = if (canSave) ColorOsContourStyle.ACCENT_PRIMARY else ColorOsContourStyle.RECESSED_PILL,
                            motionMode = ColorOsMotionMode.FLOATING_2D,
                            haptic = IrisHaptic.Confirm,
                            withGlow = canSave,
                            enabled = canSave,
                            onClick = {
                                onSave(
                                    name,
                                    dosage,
                                    slot,
                                    schedule,
                                    customDays,
                                    contextTag,
                                    pauseOnDeload,
                                    notes,
                                    servingsText.toIntOrNull(),
                                    (lowThresholdText.toIntOrNull() ?: 7).coerceIn(1, 90),
                                    isEnabled
                                )
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (existing == null) "Add to Stack" else "Save Changes",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (canSave) Color.White else secondaryInk,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun SlotReminderSheet(
    visible: Boolean,
    slot: SupplementSlot,
    config: SlotReminderConfig,
    followUpEnabled: Boolean,
    onSave: (enabled: Boolean, hour: Int, minute: Int, followUp: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalAppStyle.current
    var enabled by remember(visible, slot) { mutableStateOf(config.enabled) }
    var hour by remember(visible, slot) { mutableIntStateOf(config.hour) }
    var minute by remember(visible, slot) { mutableIntStateOf(config.minute) }
    var followUp by remember(visible, slot) { mutableStateOf(followUpEnabled) }

    AdaptiveBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        showHandle = true
    ) {
        val primaryInk = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
        val secondaryInk = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
        val accent = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
        val fieldBg = if (style.isColorOsFluid) IrisTheme.colors.field else MaterialTheme.colorScheme.surfaceContainerHigh
        val pillShape = if (style.isColorOsFluid) IrisTheme.shapes.pill else RoundedCornerShape(14.dp)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${slot.displayName} Reminder",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = primaryInk
                )
                Text(
                    text = if (slot == SupplementSlot.POST_WORKOUT) {
                        "Fires automatically on Save & End Workout + fallback time"
                    } else {
                        "Skipped silently if this slot is already taken or off-schedule"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryInk
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Daily Reminder", style = MaterialTheme.typography.titleSmall, color = primaryInk)
                    Text("AlarmManager ping with Take All & Snooze 30m", style = MaterialTheme.typography.bodySmall, color = secondaryInk)
                }
                AdaptiveSwitch(checked = enabled, onCheckedChange = { enabled = it })
            }

            if (enabled) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(fieldBg)
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", hour, minute),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = primaryInk
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        @Composable
                        fun TimeStepPill(label: String, onClick: () -> Unit) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .colorOsInteractiveSurface(
                                        shape = pillShape,
                                        backgroundColor = if (style.isColorOsFluid) IrisTheme.colors.surfaceElevated else MaterialTheme.colorScheme.surfaceContainer,
                                        contourStyle = ColorOsContourStyle.RECESSED_PILL,
                                        motionMode = ColorOsMotionMode.FLOATING_2D,
                                        haptic = IrisHaptic.Tick,
                                        withGlow = true,
                                        onClick = onClick
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = primaryInk,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        TimeStepPill("-1h") { hour = (hour + 23) % 24 }
                        TimeStepPill("-15m") {
                            val total = ((hour * 60 + minute - 15) + 1440) % 1440
                            hour = total / 60
                            minute = total % 60
                        }
                        TimeStepPill("+15m") {
                            val total = (hour * 60 + minute + 15) % 1440
                            hour = total / 60
                            minute = total % 60
                        }
                        TimeStepPill("+1h") { hour = (hour + 1) % 24 }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("45m Quiet Follow-Up", style = MaterialTheme.typography.titleSmall, color = primaryInk)
                    Text("One gentle nudge if a reminder is left untouched", style = MaterialTheme.typography.bodySmall, color = secondaryInk)
                }
                AdaptiveSwitch(checked = followUp, onCheckedChange = { followUp = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.85f)
                        .height(48.dp)
                        .colorOsInteractiveSurface(
                            shape = pillShape,
                            backgroundColor = fieldBg,
                            contourStyle = ColorOsContourStyle.RECESSED_PILL,
                            motionMode = ColorOsMotionMode.FLOATING_2D,
                            haptic = IrisHaptic.Tap,
                            withGlow = true,
                            onClick = onDismiss
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = primaryInk, maxLines = 1, softWrap = false)
                }
                Box(
                    modifier = Modifier
                        .weight(1.35f)
                        .height(48.dp)
                        .colorOsInteractiveSurface(
                            shape = pillShape,
                            backgroundColor = accent,
                            contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                            motionMode = ColorOsMotionMode.FLOATING_2D,
                            haptic = IrisHaptic.Confirm,
                            withGlow = true,
                            onClick = { onSave(enabled, hour, minute, followUp) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Save Reminder", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun SheetOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val style = LocalAppStyle.current
    val primaryInk = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
    val accent = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
    val fieldBg = if (style.isColorOsFluid) IrisTheme.colors.field else MaterialTheme.colorScheme.surfaceContainerHigh
    val pillShape = if (style.isColorOsFluid) IrisTheme.shapes.pill else RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .height(36.dp)
            .colorOsInteractiveSurface(
                shape = pillShape,
                backgroundColor = if (selected) accent else fieldBg,
                contourStyle = if (selected) ColorOsContourStyle.ACCENT_PRIMARY else ColorOsContourStyle.RECESSED_PILL,
                motionMode = ColorOsMotionMode.HORIZONTAL_ROW_SAFE,
                haptic = IrisHaptic.Selection,
                withGlow = true,
                onClick = onClick
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else primaryInk,
            maxLines = 1,
            softWrap = false
        )
    }
}
