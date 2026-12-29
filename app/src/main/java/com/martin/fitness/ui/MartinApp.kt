package com.martin.fitness.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.martin.fitness.R
import com.martin.fitness.data.update.AppUpdateRelease
import com.martin.fitness.data.update.DownloadState
import java.io.File
import com.martin.fitness.domain.SupplementTopBarDot
import com.martin.fitness.domain.TrainingCalculators
import com.martin.fitness.domain.WorkoutSessionLifecycle
import com.martin.fitness.ui.components.AdaptiveBottomBar
import com.martin.fitness.ui.components.FloatingRestTimerOverlay
import com.martin.fitness.ui.components.IrisTabChrome
import com.martin.fitness.ui.components.LocalIrisTabChrome
import com.martin.fitness.ui.components.MainTab
import com.martin.fitness.ui.components.SemanticBadge
import com.martin.fitness.ui.components.UpdateAvailableSheet
import com.martin.fitness.ui.components.WeekPickerBottomSheet
import com.martin.fitness.ui.screens.cardio.CardioPlyoScreen
import com.martin.fitness.ui.screens.plan.PlanCuesScreen
import com.martin.fitness.ui.screens.prs.PrsVolumeScreen
import com.martin.fitness.ui.screens.settings.SettingsScreen
import com.martin.fitness.ui.screens.today.TodayScreen
import com.martin.fitness.ui.supplements.SupplementsScreen
import com.martin.fitness.ui.theme.LocalAppStyle
import com.martin.fitness.ui.theme.ThemeSettings
import com.martin.fitness.ui.timer.RestTimerState
import java.time.LocalDate

private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_SUPPLEMENTS = "supplements"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MartinApp(
    themeSettings: ThemeSettings,
    activeWeek: Int,
    manualDayOverride: Int?,
    supplementTopBarDot: SupplementTopBarDot = SupplementTopBarDot.NONE,
    pendingFinishReview: PendingFinishReviewRequest? = null,
    pendingOpenSupplements: Boolean = false,
    pendingOpenToday: Boolean = false,
    updateDownloadState: DownloadState,
    timerState: RestTimerState,
    onSelectDayFromPlan: (Int) -> Unit,
    onResetDayToToday: () -> Unit,
    onConsumePendingFinishReview: () -> Unit = {},
    onConsumePendingOpenSupplements: () -> Unit = {},
    onConsumePendingOpenToday: () -> Unit = {},
    onAdjustTimer: (Int) -> Unit,
    onToggleTimerPause: () -> Unit,
    onDismissTimer: () -> Unit,
    onSelectWeek: (Int) -> Unit,
    onStartUpdateDownload: (AppUpdateRelease) -> Unit,
    onInstallUpdate: (AppUpdateRelease, File) -> Unit,
    onDismissUpdatePrompt: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: MainTab.TODAY.route
    val isSettingsOpen = currentRoute == ROUTE_SETTINGS
    val isSupplementsOpen = currentRoute == ROUTE_SUPPLEMENTS
    val isSubScreenOpen = isSettingsOpen || isSupplementsOpen
    val currentTab = MainTab.entries.firstOrNull { it.route == currentRoute } ?: MainTab.TODAY
    val style = LocalAppStyle.current
    val waveSpec = TrainingCalculators.weekWaveSpec(activeWeek)

    val calendarDayOfWeek = LocalDate.now().dayOfWeek.value.coerceIn(1, 7)
    val resolvedDay = WorkoutSessionLifecycle.resolveWorkoutDay(
        calendarDayOfWeek = calendarDayOfWeek,
        manualOverrideDay = manualDayOverride
    )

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

    val openSettings: () -> Unit = {
        navController.navigate(ROUTE_SETTINGS) {
            launchSingleTop = true
        }
    }

    val openSupplements: () -> Unit = {
        navController.navigate(ROUTE_SUPPLEMENTS) {
            launchSingleTop = true
        }
    }

    val selectDayAndOpenToday: (Int) -> Unit = { day ->
        onSelectDayFromPlan(day)
        navigateToTab(MainTab.TODAY)
    }

    LaunchedEffect(pendingFinishReview) {
        if (pendingFinishReview != null) {
            navigateToTab(MainTab.TODAY)
        }
    }

    LaunchedEffect(pendingOpenSupplements) {
        if (pendingOpenSupplements) {
            openSupplements()
            onConsumePendingOpenSupplements()
        }
    }

    LaunchedEffect(pendingOpenToday) {
        if (pendingOpenToday) {
            navigateToTab(MainTab.TODAY)
            onConsumePendingOpenToday()
        }
    }

    val tabChrome = IrisTabChrome(
        activeWeek = activeWeek,
        currentTab = currentTab,
        supplementTopBarDot = supplementTopBarDot,
        onSelectTab = navigateToTab,
        onOpenSupplements = openSupplements,
        onOpenWeekPicker = { showWeekSheet = true },
        onOpenSettings = openSettings,
        timerState = timerState,
        onAdjustTimer = onAdjustTimer,
        onToggleTimerPause = onToggleTimerPause,
        onDismissTimer = onDismissTimer
    )

    CompositionLocalProvider(LocalIrisTabChrome provides tabChrome) {
        if (style.isColorOsFluid) {
            NavHost(
                navController = navController,
                startDestination = MainTab.TODAY.route,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(MainTab.TODAY.route) {
                    TodayScreen(
                        selectedDayOfWeek = resolvedDay.effectiveDayOfWeek,
                        isManualDayOverride = resolvedDay.isManualOverride,
                        keepScreenAwake = themeSettings.keepScreenAwake,
                        pendingFinishReview = pendingFinishReview,
                        onConsumePendingFinishReview = onConsumePendingFinishReview,
                        onResetDayToToday = onResetDayToToday,
                        onSelectDay = selectDayAndOpenToday,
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
                        selectedDayOfWeek = resolvedDay.effectiveDayOfWeek,
                        onSelectDayForToday = selectDayAndOpenToday,
                        onOpenWeekPicker = { showWeekSheet = true }
                    )
                }
                composable(ROUTE_SETTINGS) {
                    SettingsScreen(onBack = { navController.popBackStack() })
                }
                composable(ROUTE_SUPPLEMENTS) {
                    SupplementsScreen(onBack = { navController.popBackStack() })
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        navigationIcon = {
                            if (isSubScreenOpen) {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back"
                                    )
                                }
                            }
                        },
                        title = {
                            if (isSettingsOpen) {
                                Text(
                                    text = "Settings",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            } else if (isSupplementsOpen) {
                                Text(
                                    text = "Supplements",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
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
                            }
                        },
                        actions = {
                            if (!isSubScreenOpen) {
                                IconButton(onClick = openSupplements) {
                                    Box {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_pill),
                                            contentDescription = "Supplements",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        if (supplementTopBarDot != SupplementTopBarDot.NONE) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (supplementTopBarDot == SupplementTopBarDot.AMBER_ALERT) {
                                                            Color(0xFFFFB800)
                                                        } else {
                                                            Color(0xFF0A84FF)
                                                        }
                                                    )
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = openSettings) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "Settings",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!isSubScreenOpen) {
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
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    ) {
                        composable(MainTab.TODAY.route) {
                            TodayScreen(
                                selectedDayOfWeek = resolvedDay.effectiveDayOfWeek,
                                isManualDayOverride = resolvedDay.isManualOverride,
                                keepScreenAwake = themeSettings.keepScreenAwake,
                                pendingFinishReview = pendingFinishReview,
                                onConsumePendingFinishReview = onConsumePendingFinishReview,
                                onResetDayToToday = onResetDayToToday,
                                onSelectDay = selectDayAndOpenToday,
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
                                selectedDayOfWeek = resolvedDay.effectiveDayOfWeek,
                                onSelectDayForToday = selectDayAndOpenToday,
                                onOpenWeekPicker = { showWeekSheet = true }
                            )
                        }
                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(onBack = { navController.popBackStack() })
                        }
                        composable(ROUTE_SUPPLEMENTS) {
                            SupplementsScreen(onBack = { navController.popBackStack() })
                        }
                    }

                    if (!isSubScreenOpen) {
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
    }

    WeekPickerBottomSheet(
        visible = showWeekSheet,
        activeWeek = activeWeek,
        onSelectWeek = onSelectWeek,
        onDismiss = { showWeekSheet = false }
    )

    val showUpdateSheet = updateDownloadState is DownloadState.Available ||
        updateDownloadState is DownloadState.Downloading ||
        updateDownloadState is DownloadState.ReadyToInstall ||
        updateDownloadState is DownloadState.Installing ||
        (updateDownloadState is DownloadState.Error && updateDownloadState.release != null)

    UpdateAvailableSheet(
        visible = showUpdateSheet,
        state = updateDownloadState,
        onStartDownload = onStartUpdateDownload,
        onInstallUpdate = onInstallUpdate,
        onDismiss = onDismissUpdatePrompt
    )
}
