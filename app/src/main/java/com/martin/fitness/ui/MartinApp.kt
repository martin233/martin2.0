package com.martin.fitness.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.martin.fitness.data.update.AppUpdateRelease
import com.martin.fitness.data.update.DownloadState
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.ui.components.AdaptiveBottomBar
import com.martin.fitness.ui.components.FloatingRestTimerOverlay
import com.martin.fitness.ui.components.LocalTopOverlayPadding
import com.martin.fitness.ui.components.MainTab
import com.martin.fitness.ui.components.SemanticBadge
import com.martin.fitness.ui.components.ThemeQuickSwitcherSheet
import com.martin.fitness.ui.components.UpdateAvailableSheet
import com.martin.fitness.ui.components.WeekPickerBottomSheet
import com.martin.fitness.ui.screens.cardio.CardioPlyoScreen
import com.martin.fitness.ui.screens.plan.PlanCuesScreen
import com.martin.fitness.ui.screens.prs.PrsVolumeScreen
import com.martin.fitness.ui.screens.today.TodayScreen
import com.martin.fitness.ui.theme.ColorOsCircularIconButton
import com.martin.fitness.ui.theme.DarkMode
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.LocalHazeState
import com.martin.fitness.ui.theme.LocalIsDarkTheme
import com.martin.fitness.ui.theme.NavBarStyle
import com.martin.fitness.ui.theme.ThemeSettings
import com.martin.fitness.ui.theme.UiStyle
import com.martin.fitness.ui.timer.RestTimerState
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

/**
 * Allows scrollable ColorOS screens to notify the compact floating top utility bar
 * once their inline 32.sp large title has scrolled beneath the top bar.
 */
class ColorOsScrollHeaderController {
    var showCompactTitle by mutableStateOf(false)
    var compactTitle by mutableStateOf("")

    fun update(scrolledPastTitle: Boolean, title: String) {
        showCompactTitle = scrolledPastTitle
        compactTitle = title
    }

    fun reset(defaultTitle: String) {
        showCompactTitle = false
        compactTitle = defaultTitle
    }
}

val LocalColorOsHeaderController = staticCompositionLocalOf<ColorOsScrollHeaderController?> { null }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalHazeMaterialsApi::class)
@Composable
fun MartinApp(
    themeSettings: ThemeSettings,
    activeWeek: Int,
    updateDownloadState: DownloadState,
    timerState: RestTimerState,
    onAdjustTimer: (Int) -> Unit,
    onToggleTimerPause: () -> Unit,
    onDismissTimer: () -> Unit,
    onSelectWeek: (Int) -> Unit,
    onSelectUiStyle: (UiStyle) -> Unit,
    onSelectDarkMode: (DarkMode) -> Unit,
    onToggleAmoled: (Boolean) -> Unit,
    onStartUpdateDownload: (AppUpdateRelease) -> Unit,
    onDismissUpdatePrompt: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: MainTab.TODAY.route
    val currentTab = MainTab.entries.firstOrNull { it.route == currentRoute } ?: MainTab.TODAY
    val style = LocalAppStyle.current
    val isDark = LocalIsDarkTheme.current
    val waveSpec = TrainingCalculators.weekWaveSpec(activeWeek)

    val hazeState = remember { HazeState() }
    val headerController = remember { ColorOsScrollHeaderController() }
    var showThemeSheet by remember { mutableStateOf(false) }
    var showWeekSheet by remember { mutableStateOf(false) }

    val navigateToTab: (MainTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isColorOs = style.isColorOsFluid
    val isFloatingBar = style.navBarStyle == NavBarStyle.FLOATING_PILL

    LaunchedEffect(currentTab) {
        headerController.reset(currentTab.label)
    }

    CompositionLocalProvider(
        LocalHazeState provides hazeState,
        LocalColorOsHeaderController provides headerController
    ) {
        if (isColorOs) {
            val headerBg = MaterialTheme.colorScheme.background
            val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            // Top utility bar = statusBar + 8.dp top gap + 42.dp circular buttons + 6.dp breathing room
            val topUtilityClearance = statusBarTop + 56.dp
            val compactTitleAlpha by animateFloatAsState(
                targetValue = if (headerController.showCompactTitle) 1f else 0f,
                animationSpec = tween(durationMillis = 180),
                label = "colorOsCompactTitleAlpha"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(headerBg)
            ) {
                // Full-bleed scrolling screens start tightly below the 42.dp circular utility buttons
                // and scroll smoothly behind both the frosted top bar and floating dock.
                CompositionLocalProvider(LocalTopOverlayPadding provides topUtilityClearance) {
                    NavHost(
                        navController = navController,
                        startDestination = MainTab.TODAY.route,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(MainTab.TODAY.route) {
                            TodayScreen(
                                keepScreenAwake = themeSettings.keepScreenAwake,
                                onOpenCardioTab = { navigateToTab(MainTab.CARDIO_PLYO) },
                                onOpenWeekPicker = { showWeekSheet = true }
                            )
                        }
                        composable(MainTab.CARDIO_PLYO.route) {
                            CardioPlyoScreen(
                                activeWeekForHeader = activeWeek,
                                onOpenWeekPicker = { showWeekSheet = true }
                            )
                        }
                        composable(MainTab.PRS_VOLUME.route) {
                            PrsVolumeScreen(
                                activeWeekForHeader = activeWeek,
                                onOpenWeekPicker = { showWeekSheet = true }
                            )
                        }
                        composable(MainTab.PLAN_CUES.route) {
                            PlanCuesScreen(
                                activeWeekForHeader = activeWeek,
                                onOpenWeekPicker = { showWeekSheet = true }
                            )
                        }
                    }
                }

                // Compact OPPO ColorOS Top Utility Bar (42.dp circular buttons 8.dp below status bar)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .hazeEffect(
                            state = hazeState,
                            style = HazeMaterials.ultraThin(headerBg)
                        ) {
                            progressive = HazeProgressive.verticalGradient(
                                startIntensity = 1f,
                                endIntensity = 0f
                            )
                        }
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    headerBg.copy(alpha = if (isDark) 0.84f else 0.90f),
                                    headerBg.copy(alpha = if (isDark) 0.44f else 0.50f),
                                    Color.Transparent
                                )
                            )
                        )
                        .statusBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = headerController.compactTitle.ifBlank { currentTab.label },
                            fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) Color(0xFFF5F5F7) else Color(0xFF191919),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                                .graphicsLayer { alpha = compactTitleAlpha }
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ColorOsCircularIconButton(
                                onClick = { showWeekSheet = true },
                                size = 42.dp
                            ) {
                                Text(
                                    text = "W$activeWeek",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isDark) Color.White else Color(0xFF191919),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            ColorOsCircularIconButton(
                                onClick = { showThemeSheet = true },
                                size = 42.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Palette,
                                    contentDescription = "Appearance",
                                    tint = if (isDark) Color.White else Color(0xFF191919),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Sticky ColorOS 17 Live Alert Rest Timer docked cleanly above the floating bottom dock
                FloatingRestTimerOverlay(
                    timer = timerState,
                    onAdjust = onAdjustTimer,
                    onTogglePause = onToggleTimerPause,
                    onDismiss = onDismissTimer,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, bottom = 86.dp)
                )

                // Native ColorOS Floating Bottom Dock + Progressive Scrim
                AdaptiveBottomBar(
                    currentTab = currentTab,
                    onSelectTab = navigateToTab,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        } else {
            // MATERIAL_YOU and STEALTH_GYM remain untouched
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Martin 2.0",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.width(8.dp))
                                SemanticBadge(
                                    text = "W$activeWeek • ${waveSpec.rirTarget}",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = { showThemeSheet = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = "Quick Theme Switcher",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!isFloatingBar) {
                        AdaptiveBottomBar(
                            currentTab = currentTab,
                            onSelectTab = navigateToTab
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding())
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = MainTab.TODAY.route,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = if (isFloatingBar) 0.dp else innerPadding.calculateBottomPadding())
                    ) {
                        composable(MainTab.TODAY.route) {
                            TodayScreen(
                                keepScreenAwake = themeSettings.keepScreenAwake,
                                onOpenCardioTab = { navigateToTab(MainTab.CARDIO_PLYO) },
                                onOpenWeekPicker = { showWeekSheet = true }
                            )
                        }
                        composable(MainTab.CARDIO_PLYO.route) {
                            CardioPlyoScreen(
                                activeWeekForHeader = activeWeek,
                                onOpenWeekPicker = { showWeekSheet = true }
                            )
                        }
                        composable(MainTab.PRS_VOLUME.route) {
                            PrsVolumeScreen(
                                activeWeekForHeader = activeWeek,
                                onOpenWeekPicker = { showWeekSheet = true }
                            )
                        }
                        composable(MainTab.PLAN_CUES.route) {
                            PlanCuesScreen(
                                activeWeekForHeader = activeWeek,
                                onOpenWeekPicker = { showWeekSheet = true }
                            )
                        }
                    }

                    FloatingRestTimerOverlay(
                        timer = timerState,
                        onAdjust = onAdjustTimer,
                        onTogglePause = onToggleTimerPause,
                        onDismiss = onDismissTimer,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                bottom = if (isFloatingBar) 86.dp else innerPadding.calculateBottomPadding() + 10.dp
                            )
                    )

                    if (isFloatingBar) {
                        AdaptiveBottomBar(
                            currentTab = currentTab,
                            onSelectTab = navigateToTab,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }

    if (showWeekSheet) {
        WeekPickerBottomSheet(
            activeWeek = activeWeek,
            onSelectWeek = onSelectWeek,
            onDismiss = { showWeekSheet = false }
        )
    }

    if (showThemeSheet) {
        ThemeQuickSwitcherSheet(
            settings = themeSettings,
            onSelectStyle = onSelectUiStyle,
            onSelectDarkMode = onSelectDarkMode,
            onToggleAmoled = onToggleAmoled,
            onDismiss = { showThemeSheet = false }
        )
    }

    if (
        updateDownloadState is DownloadState.Available ||
        updateDownloadState is DownloadState.Downloading ||
        updateDownloadState is DownloadState.ReadyToInstall
    ) {
        UpdateAvailableSheet(
            state = updateDownloadState,
            onStartDownload = onStartUpdateDownload,
            onDismiss = onDismissUpdatePrompt
        )
    }
}
