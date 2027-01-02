package com.martin.fitness.ui.screens.today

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Restore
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.martin.fitness.domain.CatalogEquipment
import com.martin.fitness.domain.CatalogExercise
import com.martin.fitness.domain.SmartSwapRanker
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.ui.components.AdaptiveBottomSheet
import com.martin.fitness.ui.components.ColorOsContourStyle
import com.martin.fitness.ui.components.ColorOsMotionMode
import com.martin.fitness.ui.components.colorOsInteractiveSurface
import dev.irisui.content.IrisCard
import dev.irisui.content.IrisDivider
import dev.irisui.content.IrisTagPill
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import dev.irisui.inputs.IrisSearchBar
import dev.irisui.inputs.IrisTextField
import dev.irisui.navigation.IrisChip
import dev.irisui.navigation.IrisChipRow

private val SWAP_EQUIPMENT_FILTERS: List<CatalogEquipment?> = listOf(
    null,
    CatalogEquipment.MACHINE,
    CatalogEquipment.SMITH,
    CatalogEquipment.CABLE,
    CatalogEquipment.DUMBBELL,
    CatalogEquipment.BARBELL,
    CatalogEquipment.BODYWEIGHT
)

/**
 * Iris UI-first Smart Swap bottom sheet (hoisted outside OverlayPortal so LocalOverlayHost is valid).
 *
 * Features:
 * - Instant local search across RepDB `name` + `aliases` via `IrisSearchBar`
 * - Equipment filter chips (`All`, `Machine`, `Smith`, `Cable`, `Dumbbell`, `Barbell`, `BW`) via `IrisChipRow`
 * - Ranked "Best Matches" section (movementPattern + primary muscle + seed alternatives)
 * - Crisp AMOLED-clean typography rows with `IrisTagPill` tags (zero white-background thumbnails)
 * - Per-row `ⓘ` info button opening `ExerciseDetailSheet` while preserving search & filter state
 * - Custom exercise fallback & 1-tap "Revert to Planned" when swapped
 */
@Composable
fun SmartSwapSheet(
    visible: Boolean,
    item: TodayExerciseUiItem?,
    catalog: List<CatalogExercise>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedEquipment: CatalogEquipment?,
    onSelectedEquipmentChange: (CatalogEquipment?) -> Unit,
    onSelectSwap: (String) -> Unit,
    onRevertSwap: () -> Unit,
    onInspectExercise: (CatalogExercise) -> Unit,
    onDismiss: () -> Unit
) {
    AdaptiveBottomSheet(
        visible = visible && item != null,
        onDismissRequest = onDismiss,
        showHandle = true
    ) {
        val target = item ?: return@AdaptiveBottomSheet
        val exercise = target.exercise
        val colors = IrisTheme.colors
        val pillShape = IrisTheme.shapes.pill
        var customText by remember(exercise.id) { mutableStateOf("") }

        val sourceCatalog = remember(exercise.id, exercise.name, catalog) {
            SmartSwapRanker.resolveExercise(
                name = exercise.name,
                fallbackPrimaryMuscle = exercise.muscleGroup,
                catalog = catalog
            )
        }

        val bestMatches = remember(
            sourceCatalog?.id,
            exercise.name,
            exercise.muscleGroup,
            selectedEquipment,
            catalog
        ) {
            SmartSwapRanker.rankBestMatches(
                source = sourceCatalog,
                plannedName = exercise.name,
                plannedMuscle = exercise.muscleGroup,
                seedSwapAlternatives = exercise.swapAlternativesList(),
                equipmentFilter = selectedEquipment,
                catalog = catalog,
                limit = 8
            )
        }

        val searchResults = remember(searchQuery, selectedEquipment, exercise.muscleGroup, catalog) {
            if (searchQuery.isBlank()) emptyList()
            else SmartSwapRanker.searchCatalog(
                query = searchQuery,
                equipmentFilter = selectedEquipment,
                preferredMuscle = exercise.muscleGroup,
                catalog = catalog,
                limit = 30
            )
        }

        val displayList = if (searchQuery.isNotBlank()) searchResults else bestMatches
        val cardRadius = 18.dp
        val singleRowShape = RoundedCornerShape(cardRadius)
        val topRowShape = RoundedCornerShape(topStart = cardRadius, topEnd = cardRadius)
        val bottomRowShape = RoundedCornerShape(bottomStart = cardRadius, bottomEnd = cardRadius)

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 24.dp)
        ) {
            item(key = "swap_header", contentType = "swap_header") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Header + optional Revert pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Swap Exercise",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.content
                            )
                            Text(
                                text = "For today · ${TrainingCalculators.cleanExerciseDisplayName(exercise.name)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.contentSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (target.activeSwap != null) {
                            Row(
                                modifier = Modifier
                                    .colorOsInteractiveSurface(
                                        shape = pillShape,
                                        backgroundColor = colors.accent.copy(alpha = if (colors.isDark) 0.18f else 0.12f),
                                        contourStyle = ColorOsContourStyle.ACCENT_PRIMARY,
                                        motionMode = ColorOsMotionMode.FLOATING_2D,
                                        haptic = IrisHaptic.Selection,
                                        withGlow = true,
                                        onClick = onRevertSwap
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restore,
                                    contentDescription = "Revert to planned",
                                    tint = colors.accentText,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Revert",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.accentText,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Native Iris Search Bar
                    IrisSearchBar(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        placeholder = "Search ${catalog.size} exercises or aliases…",
                        showCancel = true
                    )

                    // Native Iris Equipment Filter Chips
                    IrisChipRow(contentPadding = PaddingValues(horizontal = 0.dp)) {
                        SWAP_EQUIPMENT_FILTERS.forEach { equip ->
                            item(key = equip?.name ?: "ALL", contentType = "equip_chip") {
                                IrisChip(
                                    text = equip?.chipLabel ?: "All",
                                    selected = selectedEquipment == equip,
                                    onClick = { onSelectedEquipmentChange(equip) }
                                )
                            }
                        }
                    }

                    // Section Title
                    Text(
                        text = when {
                            searchQuery.isNotBlank() -> "Matches (${displayList.size})"
                            selectedEquipment != null -> "Best ${selectedEquipment.displayName} Matches (${displayList.size})"
                            else -> "Best Matches (${displayList.size})"
                        },
                        style = IrisTheme.typography.sectionHeader,
                        color = colors.contentSecondary,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
            }

            if (displayList.isEmpty()) {
                item(key = "swap_empty", contentType = "swap_empty") {
                    IrisCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Text(
                            text = "No catalog matches found. Try another filter or enter a custom lift below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.contentSecondary
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = displayList,
                    key = { _, candidate -> candidate.id },
                    contentType = { _, _ -> "swap_row" }
                ) { idx, candidate ->
                    val isFirst = idx == 0
                    val isLast = idx == displayList.lastIndex
                    val rowShape = when {
                        isFirst && isLast -> singleRowShape
                        isFirst -> topRowShape
                        isLast -> bottomRowShape
                        else -> RectangleShape
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .background(colors.surface)
                            .padding(
                                top = if (isFirst) 4.dp else 0.dp,
                                bottom = if (isLast) 4.dp else 0.dp
                            )
                    ) {
                        if (!isFirst) {
                            IrisDivider(start = 14.dp, end = 14.dp)
                        }
                        SmartSwapCatalogRow(
                            candidate = candidate,
                            isActiveSwap = target.activeSwap?.swappedExerciseName.equals(candidate.name, ignoreCase = true),
                            onSelect = { onSelectSwap(candidate.name) },
                            onInspect = { onInspectExercise(candidate) }
                        )
                    }
                }
            }

            item(key = "swap_custom_footer", contentType = "swap_custom_footer") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Custom Fallback Input
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Custom Exercise (Today Only)",
                        style = IrisTheme.typography.sectionHeader,
                        color = colors.contentSecondary,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IrisTextField(
                            value = customText,
                            onValueChange = { customText = it },
                            placeholder = "e.g., Pendulum Squat, Seal Row…",
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    val trimmed = customText.trim()
                                    if (trimmed.isNotEmpty()) {
                                        onSelectSwap(trimmed)
                                        customText = ""
                                    }
                                }
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        val canSwapCustom = customText.trim().isNotEmpty()
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .colorOsInteractiveSurface(
                                    shape = IrisTheme.shapes.small,
                                    backgroundColor = if (canSwapCustom) colors.accent else colors.field,
                                    contourStyle = if (canSwapCustom) ColorOsContourStyle.ACCENT_PRIMARY else ColorOsContourStyle.RECESSED_PILL,
                                    motionMode = ColorOsMotionMode.FLOATING_2D,
                                    haptic = IrisHaptic.Confirm,
                                    withGlow = true,
                                    enabled = canSwapCustom,
                                    onClick = {
                                        val trimmed = customText.trim()
                                        if (trimmed.isNotEmpty()) {
                                            onSelectSwap(trimmed)
                                            customText = ""
                                        }
                                    }
                                )
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Swap",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (canSwapCustom) Color.White else colors.contentTertiary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Text(
                        text = "Keeps your 7-week plan, sets/reps, and anchor slot intact for today.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.contentSecondary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SmartSwapCatalogRow(
    candidate: CatalogExercise,
    isActiveSwap: Boolean,
    onSelect: () -> Unit,
    onInspect: () -> Unit
) {
    val colors = IrisTheme.colors
    val rowBg = if (isActiveSwap) {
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
                haptic = IrisHaptic.Confirm,
                withGlow = true,
                onClick = onSelect
            )
            .padding(start = 14.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = candidate.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isActiveSwap) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isActiveSwap) colors.accentText else colors.content,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IrisTagPill(
                    text = candidate.equipment.displayName,
                    emphasized = true
                )
                candidate.primaryMuscle?.let { primary ->
                    IrisTagPill(text = primary.displayName)
                }
                if (candidate.isUnilateral) {
                    IrisTagPill(text = "Unilateral")
                }
            }
        }

        // Trailing Info (ⓘ) button opens ExerciseDetailSheet without losing Swap filter state
        Box(
            modifier = Modifier
                .size(36.dp)
                .colorOsInteractiveSurface(
                    shape = CircleShape,
                    backgroundColor = colors.field,
                    contourStyle = ColorOsContourStyle.RECESSED_PILL,
                    motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                    haptic = IrisHaptic.Tap,
                    withGlow = true,
                    onClick = onInspect
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = "How-to for ${candidate.name}",
                tint = colors.contentSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
