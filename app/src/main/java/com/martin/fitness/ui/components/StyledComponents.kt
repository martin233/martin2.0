package com.martin.fitness.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.martin.fitness.domain.SupplementTopBarDot
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.ui.theme.DarkMode
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.LocalSemanticColors
import com.martin.fitness.ui.theme.NavBarStyle
import com.martin.fitness.ui.theme.ThemeSettings
import com.martin.fitness.ui.theme.UiStyle
import com.martin.fitness.ui.timer.RestTimerState
import dev.irisui.content.IrisCard
import dev.irisui.core.IrisTheme
import dev.irisui.navigation.IrisBottomNavPill
import dev.irisui.navigation.IrisLargeTitleScaffold
import dev.irisui.navigation.LargeTitleScope
import dev.irisui.navigation.NavItem
import dev.irisui.navigation.titleScrollOffset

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
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth
    )
}

@Immutable
data class IrisTabChrome(
    val activeWeek: Int,
    val currentTab: MainTab,
    val supplementTopBarDot: SupplementTopBarDot = SupplementTopBarDot.NONE,
    val onSelectTab: (MainTab) -> Unit,
    val onOpenSupplements: () -> Unit,
    val onOpenWeekPicker: () -> Unit,
    val onOpenSettings: () -> Unit,
    val timerState: RestTimerState,
    val onAdjustTimer: (Int) -> Unit,
    val onToggleTimerPause: () -> Unit,
    val onDismissTimer: () -> Unit
)

val LocalIrisTabChrome = staticCompositionLocalOf<IrisTabChrome?> { null }

/**
 * Shared tab scaffold boundary:
 * - COLOR_OS_FLUID: native `IrisLargeTitleScaffold` with collapsing LargeTitle,
 *   progressive top-bar blur, unified circular glass `W#` + palette actions,
 *   floating glass `FloatingRestTimerOverlay`, and `IrisBottomNavPill`.
 * - MATERIAL_YOU / STEALTH_GYM: passes through inside the untouched Material 3 `Scaffold`.
 */
@Composable
fun AdaptiveTabScaffold(
    title: String,
    subtitle: String?,
    listState: LazyListState,
    edgeToEdgeHorizontal: Boolean = false,
    content: @Composable (PaddingValues, (@Composable () -> Unit)?) -> Unit
) {
    val style = LocalAppStyle.current
    val chrome = LocalIrisTabChrome.current

    if (style.isColorOsFluid && chrome != null) {
        val navItems = remember {
            MainTab.entries.map { tab ->
                NavItem(
                    label = tab.shortLabel,
                    icon = tab.unselectedIcon,
                    selectedIcon = tab.selectedIcon
                )
            }
        }
        val selectedIndex = MainTab.entries.indexOf(chrome.currentTab).coerceAtLeast(0)
        val extraTimerBottom = if (chrome.timerState.isActive) 92.dp else 20.dp

        IrisLargeTitleScaffold(
            title = title,
            subtitle = subtitle,
            scrollOffset = listState.titleScrollOffset(),
            actions = {
                IrisGlassSupplementsButton(
                    dotState = chrome.supplementTopBarDot,
                    onClick = chrome.onOpenSupplements
                )
                IrisGlassWeekButton(
                    activeWeek = chrome.activeWeek,
                    onClick = chrome.onOpenWeekPicker
                )
                IrisGlassSettingsButton(
                    onClick = chrome.onOpenSettings
                )
            },
            bottomBar = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FloatingRestTimerOverlay(
                        timer = chrome.timerState,
                        onAdjust = chrome.onAdjustTimer,
                        onTogglePause = chrome.onToggleTimerPause,
                        onDismiss = chrome.onDismissTimer
                    )
                    IrisBottomNavPill(
                        items = navItems,
                        selectedIndex = selectedIndex,
                        onSelectedChange = { index ->
                            MainTab.entries.getOrNull(index)?.let(chrome.onSelectTab)
                        }
                    )
                }
            }
        ) { scaffoldPadding ->
            val horizontalPad = if (edgeToEdgeHorizontal) 0.dp else 16.dp
            val mergedPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                top = scaffoldPadding.calculateTopPadding(),
                bottom = scaffoldPadding.calculateBottomPadding() + extraTimerBottom
            )
            val largeTitleSlot: @Composable () -> Unit = {
                LargeTitle(horizontalPadding = if (edgeToEdgeHorizontal) 16.dp else 0.dp)
            }
            content(mergedPadding, largeTitleSlot)
        }
    } else {
        val extraTimerBottom = if (chrome?.timerState?.isActive == true) 84.dp else 12.dp
        val horizontalPad = if (edgeToEdgeHorizontal) 0.dp else 16.dp
        val m3Padding = PaddingValues(
            start = horizontalPad,
            end = horizontalPad,
            top = 8.dp,
            bottom = adaptiveBottomContentPadding() + extraTimerBottom
        )
        Box(modifier = Modifier.fillMaxSize()) {
            content(m3Padding, null)
        }
    }
}

@Composable
fun MartinCard(
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    irisAccentBorderColor: Color = Color.Unspecified,
    contentPadding: PaddingValues? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current
    if (style.isColorOsFluid) {
        val resolvedBg = if (containerColor == Color.Unspecified) {
            IrisTheme.colors.surface
        } else {
            containerColor
        }
        val contourStyle = if (irisAccentBorderColor != Color.Unspecified) {
            ColorOsContourStyle.COMPLETED_EMERALD
        } else {
            ColorOsContourStyle.PRIMARY_CARD
        }
        if (onClick != null) {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .colorOsInteractiveSurface(
                        shape = IrisTheme.shapes.card,
                        backgroundColor = resolvedBg,
                        contourStyle = contourStyle,
                        motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                        haptic = dev.irisui.effects.IrisHaptic.Tap,
                        withGlow = true,
                        glowStrength = 0.12f,
                        glowRadius = 120.dp,
                        onClick = onClick
                    )
                    .padding(contentPadding ?: PaddingValues(style.cardPadding)),
                content = content
            )
        } else {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(IrisTheme.shapes.card)
                    .background(resolvedBg)
                    .colorOsContour(
                        shape = IrisTheme.shapes.card,
                        style = contourStyle,
                        isDark = isDark
                    )
                    .padding(contentPadding ?: PaddingValues(style.cardPadding)),
                content = content
            )
        }
        return
    }

    val shape = RoundedCornerShape(style.cardCornerRadius)
    val resolvedBg = if (containerColor == Color.Unspecified) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        containerColor
    }
    val border = if (style.cardBorderWidth > 0.dp) {
        BorderStroke(style.cardBorderWidth, borderColor)
    } else {
        null
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = resolvedBg),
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
    val shape = if (style.isColorOsFluid) IrisTheme.shapes.pill else RoundedCornerShape(style.chipCornerRadius)
    Row(
        modifier = modifier
            .clip(shape)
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
            softWrap = false,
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

@Composable
fun WeekPickerBottomSheet(
    visible: Boolean,
    activeWeek: Int,
    onSelectWeek: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalAppStyle.current
    val semantics = LocalSemanticColors.current

    AdaptiveBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        showHandle = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Mesocycle Week",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "7-Week RIR Wave progression & partials schedule",
                style = MaterialTheme.typography.bodySmall,
                color = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))

            for (w in 1..7) {
                val spec = TrainingCalculators.weekWaveSpec(w)
                val selected = w == activeWeek
                val rowBg = if (selected) {
                    if (style.isColorOsFluid) IrisTheme.colors.surfaceVariant else MaterialTheme.colorScheme.surfaceContainerHigh
                } else {
                    Color.Transparent
                }
                val rowShape = if (style.isColorOsFluid) IrisTheme.shapes.small else RoundedCornerShape(16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(rowBg)
                        .adaptivePress(
                            shape = rowShape,
                            onClick = {
                                onSelectWeek(w)
                                onDismiss()
                            }
                        )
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
                                color = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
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
                            color = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                    if (selected) {
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected week",
                            tint = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary,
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
fun AdaptiveBottomBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalAppStyle.current
    when (style.navBarStyle) {
        NavBarStyle.FLOATING_PILL -> {
            // In COLOR_OS_FLUID, IrisBottomNavPill is rendered directly by AdaptiveTabScaffold.
        }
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

@Composable
fun ThemeQuickSwitcherSheet(
    visible: Boolean,
    settings: ThemeSettings,
    onSelectStyle: (UiStyle) -> Unit,
    onSelectDarkMode: (DarkMode) -> Unit,
    onToggleAmoled: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val style = LocalAppStyle.current
    val primaryText = if (style.isColorOsFluid) IrisTheme.colors.content else MaterialTheme.colorScheme.onSurface
    val secondaryText = if (style.isColorOsFluid) IrisTheme.colors.contentSecondary else MaterialTheme.colorScheme.onSurfaceVariant

    AdaptiveBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        showHandle = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Appearance",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = primaryText
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UiStyle.entries.forEach { preset ->
                    val selected = settings.uiStyle == preset
                    val accent = if (style.isColorOsFluid) IrisTheme.colors.accent else MaterialTheme.colorScheme.primary
                    val borderColor = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
                    val cardShape = if (style.isColorOsFluid) IrisTheme.shapes.small else RoundedCornerShape(16.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(cardShape)
                            .border(if (selected) 2.dp else 0.75.dp, borderColor, cardShape)
                            .background(
                                if (selected) accent.copy(alpha = 0.14f)
                                else if (style.isColorOsFluid) IrisTheme.colors.surfaceElevated else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .adaptivePress(shape = cardShape, onClick = { onSelectStyle(preset) })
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
                                    tint = accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = preset.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = primaryText,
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
                    color = secondaryText
                )
                AdaptiveSegmentedTabs(
                    options = DarkMode.entries.map { it.displayName },
                    selectedIndex = DarkMode.entries.indexOf(settings.darkMode).coerceAtLeast(0),
                    onSelectedChange = { idx ->
                        DarkMode.entries.getOrNull(idx)?.let(onSelectDarkMode)
                    }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(if (style.isColorOsFluid) IrisTheme.shapes.card else RoundedCornerShape(18.dp))
                    .background(if (style.isColorOsFluid) IrisTheme.colors.surfaceElevated else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AMOLED Pure Black",
                        style = MaterialTheme.typography.titleSmall,
                        color = primaryText
                    )
                    Text(
                        text = "Forces #000000 background & #121214 cards in Dark Mode",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryText
                    )
                }
                AdaptiveSwitch(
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
