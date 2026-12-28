package com.martin.fitness.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.runtime.CompositionLocalProvider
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
import com.martin.fitness.ui.theme.contourGlowBrush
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
    val icon: ImageVector
) {
    TODAY("today", "Today", "Today", Icons.Rounded.FitnessCenter),
    CARDIO_PLYO("cardio_plyo", "Cardio & Plyo", "Cardio", Icons.Rounded.Bolt),
    PRS_VOLUME("prs_volume", "PRs & Volume", "PRs", Icons.Rounded.AutoGraph),
    PLAN_CUES("plan_cues", "Plan & Cues", "Plan", Icons.Rounded.Tune)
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

    val border = when {
        style.isColorOsFluid -> {
            val accent = if (borderColor != MaterialTheme.colorScheme.outlineVariant) {
                borderColor
            } else {
                Color.Unspecified
            }
            BorderStroke(
                width = 1.dp,
                brush = contourGlowBrush(isDark = isDark, accentColor = accent)
            )
        }
        style.cardBorderWidth > 0.dp -> BorderStroke(style.cardBorderWidth, borderColor)
        else -> null
    }

    val cardModifier = if (style.isColorOsFluid && !isDark) {
        modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.05f),
                spotColor = Color.Black.copy(alpha = 0.06f)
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
            .padding(horizontal = 10.dp, vertical = 4.dp),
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
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current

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
        contentPadding = PaddingValues(if (style.isColorOsFluid) 18.dp else 14.dp)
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
                if (style.isColorOsFluid) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .border(
                                width = 0.8.dp,
                                brush = contourGlowBrush(
                                    isDark = isDark,
                                    accentColor = if (selected) MaterialTheme.colorScheme.primary else Color.Unspecified
                                ),
                                shape = CircleShape
                            )
                            .colorOsElasticPress(
                                glowColor = if (selected) Color.White else MaterialTheme.colorScheme.primary,
                                onClick = { onSelectWeek(w) }
                            )
                            .padding(horizontal = 13.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                } else {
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
                    icon = { Icon(tab.icon, contentDescription = tab.label) },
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
 * OPPO ColorOS 17 "Living Flow" Global Floating Island Navigation Bar:
 * - Progressive vertical blur scrim beneath the island so scrolling cards softly melt behind it.
 * - Real-time frosted glass capsule via Haze (`hazeEffect` with high blur radius).
 * - Contour Glow 1.dp gradient rim brighter on top-left and fading toward bottom-right.
 * - Animated sliding inner glass capsule with spring(dampingRatio = 0.72f, stiffness = 380f).
 * - Horizontal swipe gesture across the island to switch tabs smoothly.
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
    val capsuleShape = RoundedCornerShape(34.dp)

    val islandStyle = HazeStyle(
        backgroundColor = if (isDark) Color(0xFF14161B) else Color(0xFFF6F8FC),
        tints = listOf(
            HazeTint(
                color = if (isDark) Color(0xFF181B22).copy(alpha = 0.58f)
                else Color.White.copy(alpha = 0.68f)
            )
        ),
        blurRadius = 28.dp,
        noiseFactor = 0.08f
    )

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

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Bottom Progressive Blur Scrim dissolving scrolling content behind the island
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .then(progressiveScrimModifier)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            scrimSurface.copy(alpha = if (isDark) 0.52f else 0.42f)
                        )
                    )
                )
        )

        var accumulatedDrag by remember { mutableFloatStateOf(0f) }

        val islandGlassModifier = if (hazeState != null) {
            Modifier.hazeEffect(state = hazeState, style = islandStyle)
        } else {
            Modifier.background(
                if (isDark) Color(0xFF181B22).copy(alpha = 0.92f)
                else Color.White.copy(alpha = 0.92f)
            )
        }

        // Translucent Frosted Glass Floating Island Capsule
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 10.dp)
                .shadow(
                    elevation = if (isDark) 18.dp else 14.dp,
                    shape = capsuleShape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.14f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.18f)
                )
                .clip(capsuleShape)
                .then(islandGlassModifier)
                .border(
                    width = 1.dp,
                    brush = contourGlowBrush(isDark = isDark, intensity = 1.2f),
                    shape = capsuleShape
                )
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
                .padding(6.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                val tabWidth = maxWidth / tabs.size
                val pillOffset by animateDpAsState(
                    targetValue = tabWidth * selectedIndex,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
                    label = "floatingIslandActiveCapsule"
                )
                val innerCapsuleShape = RoundedCornerShape(28.dp)

                // Sliding Inner Glass Capsule behind the active tab
                Box(
                    modifier = Modifier
                        .offset(x = pillOffset)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .clip(innerCapsuleShape)
                        .background(
                            if (isDark) Color.White.copy(alpha = 0.13f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        )
                        .border(
                            width = 0.8.dp,
                            brush = contourGlowBrush(
                                isDark = isDark,
                                accentColor = if (isDark) Color.Unspecified else MaterialTheme.colorScheme.primary,
                                intensity = 0.9f
                            ),
                            shape = innerCapsuleShape
                        )
                )

                // Foreground Tab Items
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val selected = tab == currentTab
                        val contentColor = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(innerCapsuleShape)
                                .colorOsElasticPress(
                                    glowColor = MaterialTheme.colorScheme.primary,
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
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = contentColor,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tab.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = contentColor,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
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
                        imageVector = tab.icon,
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
    val isDark = LocalIsDarkTheme.current
    val sheetShape = RoundedCornerShape(
        topStart = if (style.isColorOsFluid) 28.dp else 20.dp,
        topEnd = if (style.isColorOsFluid) 28.dp else 20.dp
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = sheetShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (style.isColorOsFluid) {
                        Modifier.border(
                            width = 1.dp,
                            brush = contourGlowBrush(isDark = isDark),
                            shape = sheetShape
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Quick Theme Switcher",
                style = MaterialTheme.typography.titleLarge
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
                            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.surfaceContainer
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
                    .background(MaterialTheme.colorScheme.surfaceContainer)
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
        UiStyle.COLOR_OS_FLUID -> listOf(Color(0xFF0A84FF), Color(0xFF10B981), Color(0xFF0A0B0E))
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
                    .border(0.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            )
        }
    }
}
