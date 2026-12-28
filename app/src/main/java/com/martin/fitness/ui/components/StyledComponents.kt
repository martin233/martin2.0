package com.martin.fitness.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.ui.theme.ColorOsAdaptiveSwitch
import com.martin.fitness.ui.theme.DarkMode
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalHazeState
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.LocalSemanticColors
import com.martin.fitness.ui.theme.NavBarStyle
import com.martin.fitness.ui.theme.ThemeSettings
import com.martin.fitness.ui.theme.UiStyle
import com.martin.fitness.ui.theme.colorOsElasticPress
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

enum class MainTab(
    val route: String,
    val label: String,
    val shortLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY(
        route = "today",
        label = "Today",
        shortLabel = "Today",
        selectedIcon = Icons.AutoMirrored.Filled.FactCheck,
        unselectedIcon = Icons.AutoMirrored.Outlined.FactCheck
    ),
    CARDIO_PLYO(
        route = "cardio_plyo",
        label = "Cardio & Plyo",
        shortLabel = "Cardio",
        selectedIcon = Icons.Filled.LocalFireDepartment,
        unselectedIcon = Icons.Outlined.LocalFireDepartment
    ),
    PRS_VOLUME(
        route = "prs_volume",
        label = "PRs & Volume",
        shortLabel = "PRs",
        selectedIcon = Icons.Filled.Leaderboard,
        unselectedIcon = Icons.Outlined.Leaderboard
    ),
    PLAN_CUES(
        route = "plan_cues",
        label = "Plan & Cues",
        shortLabel = "Plan",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )
}

val LocalTopOverlayPadding = staticCompositionLocalOf { 8.dp }

@Composable
fun MartinCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    contentPadding: PaddingValues? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(style.cardCornerRadius)

    // COLOR_OS_FLUID uses pure borderless cards (0.dp border) so hierarchy comes from surface contrast & whitespace
    val border = if (!style.isColorOsFluid && style.cardBorderWidth > 0.dp) {
        BorderStroke(style.cardBorderWidth, borderColor)
    } else {
        null
    }

    val cardModifier = if (style.isColorOsFluid && !isDark) {
        modifier
            .fillMaxWidth()
            .shadow(
                elevation = 4.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.03f),
                spotColor = Color.Black.copy(alpha = 0.04f)
            )
    } else {
        modifier.fillMaxWidth()
    }

    Card(
        modifier = cardModifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = border,
        elevation = CardDefaults.cardElevation(defaultElevation = style.cardTonalElevation)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding ?: PaddingValues(style.cardPadding)),
            content = content
        )
    }
}

@Composable
fun SemanticBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    leadingDotColor: Color? = null
) {
    val style = LocalAppStyle.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(style.chipCornerRadius))
            .background(containerColor)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (leadingDotColor != null) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(leadingDotColor)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun WeekWaveBanner(
    activeWeek: Int,
    onSelectWeek: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val spec = TrainingCalculators.weekWaveSpec(activeWeek)
    val semantics = LocalSemanticColors.current

    val accentColor = when {
        spec.isDeload -> semantics.zone2Cyan
        spec.partialsActive -> semantics.topSetAmber
        spec.weekNumber == 1 -> semantics.optimalGreen
        else -> MaterialTheme.colorScheme.primary
    }
    val badgeBg = when {
        spec.isDeload -> semantics.zone2CyanContainer
        spec.partialsActive -> semantics.topSetAmberContainer
        spec.weekNumber == 1 -> semantics.optimalGreenContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val badgeFg = when {
        spec.isDeload -> semantics.zone2CyanOnContainer
        spec.partialsActive -> semantics.topSetAmberOnContainer
        spec.weekNumber == 1 -> semantics.optimalGreenOnContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    MartinCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Week ${spec.weekNumber} of 7 • ${spec.phaseTitle}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = spec.guidance,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            SemanticBadge(
                text = spec.rirTarget,
                containerColor = badgeBg,
                contentColor = badgeFg,
                leadingDotColor = accentColor
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (w in 1..7) {
                val selected = w == activeWeek
                val label = when (w) {
                    5, 6 -> "W$w ★"
                    7 -> "W7 DL"
                    else -> "W$w"
                }
                FilterChip(
                    selected = selected,
                    onClick = { onSelectWeek(w) },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                )
            }
        }
    }
}

/**
 * Clean Modal Bottom Sheet for selecting active mesocycle week (W1–W7)
 * triggered from the minimal ColorOS header subtitle or circular week action button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeekPickerBottomSheet(
    activeWeek: Int,
    onSelectWeek: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalAppStyle.current
    val semantics = LocalSemanticColors.current
    val sheetShape = RoundedCornerShape(
        topStart = if (style.isColorOsFluid) 28.dp else 20.dp,
        topEnd = if (style.isColorOsFluid) 28.dp else 20.dp
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = sheetShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Mesocycle Week",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "7-Week RIR Wave progression & partials schedule",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))

            for (w in 1..7) {
                val spec = TrainingCalculators.weekWaveSpec(w)
                val selected = w == activeWeek
                val rowBg = if (selected) {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                } else {
                    Color.Transparent
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(rowBg)
                        .colorOsElasticPress(onClick = {
                            onSelectWeek(w)
                            onDismiss()
                        })
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Week $w · ${spec.phaseTitle}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (spec.partialsActive) {
                                SemanticBadge(
                                    text = "Partials +4–5",
                                    containerColor = semantics.plyoVioletContainer,
                                    contentColor = semantics.plyoVioletOnContainer
                                )
                            } else if (spec.isDeload) {
                                SemanticBadge(
                                    text = "Deload",
                                    containerColor = semantics.zone2CyanContainer,
                                    contentColor = semantics.zone2CyanOnContainer
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${spec.rirTarget} · ${spec.guidance}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                    if (selected) {
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected week",
                            tint = Color(0xFF007AFF),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun adaptiveBottomContentPadding(): Dp {
    val style = LocalAppStyle.current
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return if (style.navBarStyle == NavBarStyle.FLOATING_PILL) {
        style.bottomContentPadding + navInset
    } else {
        style.bottomContentPadding
    }
}

@Composable
fun adaptiveTopContentPadding(): Dp {
    val style = LocalAppStyle.current
    return if (style.isColorOsFluid) {
        LocalTopOverlayPadding.current
    } else {
        8.dp
    }
}

@Composable
fun AdaptiveBottomBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalAppStyle.current
    when (style.navBarStyle) {
        NavBarStyle.FLOATING_PILL -> ColorOsFloatingIslandBottomBar(
            currentTab = currentTab,
            onSelectTab = onSelectTab,
            modifier = modifier
        )
        NavBarStyle.MATERIAL_STANDARD -> NavigationBar(
            modifier = modifier,
            windowInsets = NavigationBarDefaults.windowInsets,
            tonalElevation = 3.dp
        ) {
            MainTab.entries.forEach { tab ->
                val selected = tab == currentTab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label
                        )
                    },
                    label = {
                        Text(
                            text = tab.shortLabel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
        NavBarStyle.STEALTH_COMPACT -> StealthCompactBottomBar(
            currentTab = currentTab,
            onSelectTab = onSelectTab,
            modifier = modifier
        )
    }
}

/**
 * Native OPPO ColorOS Floating Bottom Dock:
 * - Pure white #FFFFFF pill in light mode (frosted #1C1E22 in dark mode) with soft ambient shadow
 *   and at most a 0.5.dp whisper hairline.
 * - Zero blue selection bubble behind the active tab.
 * - Active tab uses filled icon + crisp primary text (#111111 light / #FFFFFF dark);
 *   inactive tabs use outlined icons + muted grey (#6E737D light / #8A909B dark).
 * - Progressive vertical blur scrim beneath the dock + horizontal swipe gesture across tabs.
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
private fun ColorOsFloatingIslandBottomBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val hazeState = LocalHazeState.current
    val isDark = LocalIsDarkTheme.current
    val haptics = LocalHapticFeedback.current
    val tabs = MainTab.entries
    val selectedIndex = tabs.indexOf(currentTab).coerceAtLeast(0)
    val dockShape = RoundedCornerShape(32.dp)

    val scrimSurface = MaterialTheme.colorScheme.background
    val progressiveScrimModifier = if (hazeState != null) {
        Modifier.hazeEffect(
            state = hazeState,
            style = HazeMaterials.ultraThin(scrimSurface)
        ) {
            progressive = HazeProgressive.verticalGradient(
                startIntensity = 0f,
                endIntensity = 1f
            )
        }
    } else {
        Modifier.background(
            Brush.verticalGradient(
                colors = listOf(Color.Transparent, scrimSurface.copy(alpha = 0.85f))
            )
        )
    }

    val darkDockGlassStyle = HazeStyle(
        backgroundColor = Color(0xFF1C1E22),
        tints = listOf(HazeTint(color = Color(0xFF1C1E22).copy(alpha = 0.82f))),
        blurRadius = 26.dp,
        noiseFactor = 0.04f
    )

    val dockSurfaceModifier = if (isDark) {
        if (hazeState != null) {
            Modifier.hazeEffect(state = hazeState, style = darkDockGlassStyle)
        } else {
            Modifier.background(Color(0xFF1C1E22).copy(alpha = 0.96f))
        }
    } else {
        Modifier.background(Color.White)
    }

    val hairlineColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Soft progressive blur scrim dissolving cards passing behind the dock
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(98.dp)
                .then(progressiveScrimModifier)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            scrimSurface.copy(alpha = if (isDark) 0.50f else 0.45f)
                        )
                    )
                )
        )

        var accumulatedDrag by remember { mutableFloatStateOf(0f) }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .height(62.dp)
                .shadow(
                    elevation = 12.dp,
                    shape = dockShape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.36f else 0.08f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.44f else 0.11f)
                )
                .clip(dockShape)
                .then(dockSurfaceModifier)
                .border(width = 0.5.dp, color = hairlineColor, shape = dockShape)
                .pointerInput(selectedIndex) {
                    detectHorizontalDragGestures(
                        onDragStart = { accumulatedDrag = 0f },
                        onDragEnd = { accumulatedDrag = 0f },
                        onDragCancel = { accumulatedDrag = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            accumulatedDrag += dragAmount
                            val threshold = 64f
                            if (accumulatedDrag > threshold) {
                                val next = (selectedIndex + 1).coerceAtMost(tabs.lastIndex)
                                if (next != selectedIndex) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tabs[next])
                                }
                                accumulatedDrag = 0f
                            } else if (accumulatedDrag < -threshold) {
                                val prev = (selectedIndex - 1).coerceAtLeast(0)
                                if (prev != selectedIndex) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tabs[prev])
                                }
                                accumulatedDrag = 0f
                            }
                        }
                    )
                }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val activeTint = if (isDark) Color.White else Color(0xFF111111)
            val inactiveTint = if (isDark) Color(0xFF8A8A8E) else Color(0xFF6E6E73)

            tabs.forEach { tab ->
                val selected = tab == currentTab
                val tint = if (selected) activeTint else inactiveTint
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(24.dp))
                        .colorOsElasticPress(
                            glowColor = activeTint,
                            onClick = {
                                if (!selected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tab)
                                }
                            }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun StealthCompactBottomBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val selected = tab == currentTab
                val activeColor = MaterialTheme.colorScheme.secondary
                val contentColor = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                            else Color.Transparent
                        )
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = tab.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeQuickSwitcherSheet(
    settings: ThemeSettings,
    onSelectStyle: (UiStyle) -> Unit,
    onSelectDarkMode: (DarkMode) -> Unit,
    onToggleAmoled: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalAppStyle.current
    val sheetShape = RoundedCornerShape(
        topStart = if (style.isColorOsFluid) 28.dp else 20.dp,
        topEnd = if (style.isColorOsFluid) 28.dp else 20.dp
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = sheetShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Appearance",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UiStyle.entries.forEach { preset ->
                    val selected = settings.uiStyle == preset
                    val borderColor = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(if (selected) 2.dp else 0.75.dp, borderColor, RoundedCornerShape(16.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .colorOsElasticPress(onClick = { onSelectStyle(preset) })
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ThemeSwatches(preset)
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = preset.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Color Mode",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    DarkMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index, DarkMode.entries.size),
                            selected = settings.darkMode == mode,
                            onClick = { onSelectDarkMode(mode) }
                        ) {
                            Text(mode.displayName)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AMOLED Pure Black",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Forces #000000 background & #121214 cards in Dark Mode",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ColorOsAdaptiveSwitch(
                    checked = settings.amoledBlack,
                    onCheckedChange = onToggleAmoled
                )
            }
        }
    }
}

@Composable
fun ThemeSwatches(preset: UiStyle) {
    val colors = when (preset) {
        UiStyle.COLOR_OS_FLUID -> listOf(Color(0xFF007AFF), Color(0xFFFFFFFF), Color(0xFF191B1F))
        UiStyle.MATERIAL_YOU -> listOf(Color(0xFF6750A4), Color(0xFFA8C7FA), Color(0xFF1E2128))
        UiStyle.STEALTH_GYM -> listOf(Color(0xFF145346), Color(0xFF1E293B), Color(0xFF0F172A))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        colors.forEach { color ->
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(0.5.dp, Color.Gray.copy(alpha = 0.3f), CircleShape)
            )
        }
    }
}
