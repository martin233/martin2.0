package com.martin.fitness.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import com.martin.fitness.ui.components.IrisTabChrome
import com.martin.fitness.ui.components.LocalIrisTabChrome
import com.martin.fitness.ui.components.MainTab
import com.martin.fitness.ui.components.SemanticBadge
import com.martin.fitness.ui.components.ThemeQuickSwitcherSheet
import com.martin.fitness.ui.components.UpdateAvailableSheet
import com.martin.fitness.ui.components.WeekPickerBottomSheet
import com.martin.fitness.ui.screens.cardio.CardioPlyoScreen
import com.martin.fitness.ui.screens.plan.PlanCuesScreen
import com.martin.fitness.ui.screens.prs.PrsVolumeScreen
import com.martin.fitness.ui.screens.today.TodayScreen
import com.martin.fitness.ui.theme.DarkMode
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.ThemeSettings
import com.martin.fitness.ui.theme.UiStyle
import com.martin.fitness.ui.timer.RestTimerState

@OptIn(ExperimentalMaterial3Api::class)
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
    val waveSpec = TrainingCalculators.weekWaveSpec(activeWeek)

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

    val tabChrome = IrisTabChrome(
        activeWeek = activeWeek,
        currentTab = currentTab,
        onSelectTab = navigateToTab,
        onOpenWeekPicker = { showWeekSheet = true },
        onOpenThemeSwitcher = { showThemeSheet = true },
        timerState = timerState,
        onAdjustTimer = onAdjustTimer,
        onToggleTimerPause = onToggleTimerPause,
        onDismissTimer = onDismissTimer
    )

    CompositionLocalProvider(LocalIrisTabChrome provides tabChrome) {
        if (style.isColorOsFluid) {
            // Native Iris UI Kit root — never nested inside a Material 3 Scaffold.
            // Each tab uses AdaptiveTabScaffold -> IrisLargeTitleScaffold with live backdrop blur.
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
                    AdaptiveBottomBar(
                        currentTab = currentTab,
                        onSelectTab = navigateToTab
                    )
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
                            .padding(bottom = innerPadding.calculateBottomPadding())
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
                                bottom = innerPadding.calculateBottomPadding() + 10.dp
                            )
                    )
                }
            }
        }
    }

    WeekPickerBottomSheet(
        visible = showWeekSheet,
        activeWeek = activeWeek,
        onSelectWeek = onSelectWeek,
        onDismiss = { showWeekSheet = false }
    )

    ThemeQuickSwitcherSheet(
        visible = showThemeSheet,
        settings = themeSettings,
        onSelectStyle = onSelectUiStyle,
        onSelectDarkMode = onSelectDarkMode,
        onToggleAmoled = onToggleAmoled,
        onDismiss = { showThemeSheet = false }
    )

    val showUpdateSheet = updateDownloadState is DownloadState.Available ||
        updateDownloadState is DownloadState.Downloading ||
        updateDownloadState is DownloadState.ReadyToInstall

    UpdateAvailableSheet(
        visible = showUpdateSheet,
        state = updateDownloadState,
        onStartDownload = onStartUpdateDownload,
        onDismiss = onDismissUpdatePrompt
    )
}
