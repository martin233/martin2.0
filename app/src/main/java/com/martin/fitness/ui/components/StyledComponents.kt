package com.martin.fitness.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.martin.fitness.domain.SupplementTopBarDot
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.LocalSemanticColors
import com.martin.fitness.ui.timer.RestTimerState
import dev.irisui.navigation.IrisChip
import dev.irisui.core.IrisTheme
import dev.irisui.effects.IrisHaptic
import dev.irisui.navigation.IrisBottomNavPill
import dev.irisui.navigation.IrisLargeTitleScaffold
import dev.irisui.navigation.NavItem
import dev.irisui.navigation.titleScrollOffset
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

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
    val timerStateFlow: StateFlow<RestTimerState>,
    val suppressFloatingTimer: Boolean = false,
    val onAdjustTimer: (Int) -> Unit,
    val onToggleTimerPause: () -> Unit,
    val onDismissTimer: () -> Unit
)

val LocalIrisTabChrome = staticCompositionLocalOf<IrisTabChrome?> { null }

/**
 * Shared ColorOS 17 / Iris tab scaffold with collapsing LargeTitle, progressive top-bar blur,
 * circular glass `[ 💊 ] [ W# ] [ ⚙️ ]` actions, `FloatingRestTimerOverlay`, and `IrisBottomNavPill`.
 */
@Composable
fun AdaptiveTabScaffold(
    title: String,
    subtitle: String?,
    listState: LazyListState,
    edgeToEdgeHorizontal: Boolean = false,
    content: @Composable (PaddingValues, (@Composable () -> Unit)?) -> Unit
) {
    val chrome = LocalIrisTabChrome.current ?: return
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
    val isTimerActive by remember(chrome.timerStateFlow) {
        chrome.timerStateFlow.map { it.isActive }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)
    val showGlobalTimer = isTimerActive && !chrome.suppressFloatingTimer
    val extraTimerBottom by animateDpAsState(
        targetValue = if (showGlobalTimer) 96.dp else 20.dp,
        label = "tabTimerBottomClearance"
    )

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
                if (!chrome.suppressFloatingTimer) {
                    FloatingRestTimerOverlay(
                        timerStateFlow = chrome.timerStateFlow,
                        onAdjust = chrome.onAdjustTimer,
                        onTogglePause = chrome.onToggleTimerPause,
                        onDismiss = chrome.onDismissTimer
                    )
                }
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
}

@Composable
fun MartinCard(
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    borderColor: Color = Color.Unspecified,
    irisAccentBorderColor: Color = Color.Unspecified,
    irisGlassRim: Boolean = false,
    contentPadding: PaddingValues? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current
    val resolvedBg = if (containerColor == Color.Unspecified) {
        IrisTheme.colors.surface
    } else {
        containerColor
    }
    val defaultOutline = MaterialTheme.colorScheme.outlineVariant
    val customBorder = when {
        irisAccentBorderColor != Color.Unspecified -> irisAccentBorderColor
        borderColor != Color.Unspecified && borderColor != defaultOutline -> borderColor
        else -> Color.Unspecified
    }
    val contourStyle = when {
        customBorder != Color.Unspecified -> ColorOsContourStyle.PRIMARY_CARD
        irisGlassRim -> ColorOsContourStyle.GLASS_SPECULAR
        else -> ColorOsContourStyle.PRIMARY_CARD
    }
    val cardShape = IrisTheme.shapes.card
    if (onClick != null) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .colorOsInteractiveSurface(
                    shape = cardShape,
                    backgroundColor = resolvedBg,
                    contourStyle = contourStyle,
                    motionMode = ColorOsMotionMode.VERTICAL_LIST_SAFE,
                    haptic = IrisHaptic.Tap,
                    withGlow = true,
                    glowStrength = 0.12f,
                    glowRadius = 120.dp,
                    customBorderColor = customBorder,
                    onClick = onClick
                )
                .padding(contentPadding ?: PaddingValues(style.cardPadding)),
            content = content
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(resolvedBg)
                .colorOsContour(
                    shape = cardShape,
                    style = contourStyle,
                    isDark = isDark,
                    customBorderColor = customBorder
                )
                .padding(contentPadding ?: PaddingValues(style.cardPadding)),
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
    Row(
        modifier = modifier
            .clip(IrisTheme.shapes.pill)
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
        else -> IrisTheme.colors.accent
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
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    color = IrisTheme.colors.content
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = spec.guidance,
                    style = MaterialTheme.typography.bodySmall,
                    color = IrisTheme.colors.contentSecondary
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
                IrisChip(
                    text = label,
                    selected = selected,
                    onClick = { onSelectWeek(w) }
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
    val semantics = LocalSemanticColors.current

    AdaptiveBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        showHandle = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Mesocycle Week",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = IrisTheme.colors.content
            )
            Text(
                text = "7-Week RIR Wave progression & partials schedule",
                style = MaterialTheme.typography.bodySmall,
                color = IrisTheme.colors.contentSecondary
            )
            Spacer(Modifier.height(4.dp))

            for (w in 1..7) {
                val spec = TrainingCalculators.weekWaveSpec(w)
                val selected = w == activeWeek
                val rowBg = if (selected) IrisTheme.colors.surfaceVariant else Color.Transparent
                val rowShape = IrisTheme.shapes.small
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
                                color = IrisTheme.colors.content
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
                            color = IrisTheme.colors.contentSecondary,
                            maxLines = 2
                        )
                    }
                    if (selected) {
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected week",
                            tint = IrisTheme.colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
