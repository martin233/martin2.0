package com.martin.fitness.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.martin.fitness.data.update.AppUpdateRelease
import com.martin.fitness.data.update.DownloadState
import com.martin.fitness.domain.SupplementTopBarDot
import com.martin.fitness.domain.WorkoutSessionLifecycle
import com.martin.fitness.ui.components.IrisTabChrome
import com.martin.fitness.ui.components.LocalIrisTabChrome
import com.martin.fitness.ui.components.MainTab
import com.martin.fitness.ui.components.UpdateAvailableSheet
import com.martin.fitness.ui.components.WeekPickerBottomSheet
import com.martin.fitness.ui.screens.cardio.CardioPlyoScreen
import com.martin.fitness.ui.screens.plan.PlanCuesScreen
import com.martin.fitness.ui.screens.prs.PrsVolumeScreen
import com.martin.fitness.ui.screens.settings.SettingsScreen
import com.martin.fitness.ui.screens.today.TodayScreen
import com.martin.fitness.ui.supplements.SupplementsScreen
import com.martin.fitness.ui.theme.ThemeSettings
import com.martin.fitness.ui.timer.RestTimerState
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import java.time.LocalDate

private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_SUPPLEMENTS = "supplements"

@Composable
fun MartinApp(
    themeSettings: ThemeSettings,
    activeWeek: Int,
    manualDayOverride: Int?,
    supplementTopBarDot: SupplementTopBarDot = SupplementTopBarDot.NONE,
    pendingFinishReview: PendingFinishReviewRequest? = null,
    pendingOpenSupplements: Boolean = false,
    pendingOpenToday: Boolean = false,
    pendingOpenCardio: Boolean = false,
    pendingOpenFocusedWorkout: Boolean = false,
    pendingFocusExerciseId: Long? = null,
    updateDownloadState: DownloadState,
    timerStateFlow: StateFlow<RestTimerState>,
    onSelectDayFromPlan: (Int) -> Unit,
    onResetDayToToday: () -> Unit,
    onConsumePendingFinishReview: () -> Unit = {},
    onConsumePendingOpenSupplements: () -> Unit = {},
    onConsumePendingOpenToday: () -> Unit = {},
    onConsumePendingOpenCardio: () -> Unit = {},
    onConsumePendingOpenFocusedWorkout: () -> Unit = {},
    onConsumePendingFocusExerciseId: () -> Unit = {},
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
    val currentTab = MainTab.entries.firstOrNull { it.route == currentRoute } ?: MainTab.TODAY

    val calendarDayOfWeek = LocalDate.now().dayOfWeek.value.coerceIn(1, 7)
    val resolvedDay = WorkoutSessionLifecycle.resolveWorkoutDay(
        calendarDayOfWeek = calendarDayOfWeek,
        manualOverrideDay = manualDayOverride
    )

    var showWeekSheet by remember { mutableStateOf(false) }
    var isFocusedExerciseOpen by remember { mutableStateOf(false) }

    val navigateToTab: (MainTab) -> Unit = { tab ->
        if (currentRoute == ROUTE_SETTINGS || currentRoute == ROUTE_SUPPLEMENTS) {
            navController.popBackStack()
        }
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

    LaunchedEffect(pendingOpenCardio) {
        if (pendingOpenCardio) {
            navigateToTab(MainTab.CARDIO_PLYO)
            onConsumePendingOpenCardio()
        }
    }

    val tabChrome = remember(
        activeWeek,
        currentTab,
        supplementTopBarDot,
        timerStateFlow,
        isFocusedExerciseOpen,
        onAdjustTimer,
        onToggleTimerPause,
        onDismissTimer
    ) {
        IrisTabChrome(
            activeWeek = activeWeek,
            currentTab = currentTab,
            supplementTopBarDot = supplementTopBarDot,
            onSelectTab = navigateToTab,
            onOpenSupplements = openSupplements,
            onOpenWeekPicker = { showWeekSheet = true },
            onOpenSettings = openSettings,
            timerStateFlow = timerStateFlow,
            suppressFloatingTimer = isFocusedExerciseOpen,
            onAdjustTimer = onAdjustTimer,
            onToggleTimerPause = onToggleTimerPause,
            onDismissTimer = onDismissTimer
        )
    }

    CompositionLocalProvider(LocalIrisTabChrome provides tabChrome) {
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
                    pendingOpenFocusedWorkout = pendingOpenFocusedWorkout,
                    pendingFocusExerciseId = pendingFocusExerciseId,
                    onConsumePendingFinishReview = onConsumePendingFinishReview,
                    onConsumePendingOpenFocusedWorkout = onConsumePendingOpenFocusedWorkout,
                    onConsumePendingFocusExerciseId = onConsumePendingFocusExerciseId,
                    onFocusedModeChange = { isFocusedExerciseOpen = it },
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

    val appContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(updateDownloadState, currentRoute) {
        if (updateDownloadState is DownloadState.Error &&
            updateDownloadState.release == null &&
            currentRoute != ROUTE_SETTINGS
        ) {
            android.widget.Toast.makeText(
                appContext,
                updateDownloadState.message,
                android.widget.Toast.LENGTH_LONG
            ).show()
            onDismissUpdatePrompt()
        }
    }

    UpdateAvailableSheet(
        visible = showUpdateSheet,
        state = updateDownloadState,
        onStartDownload = onStartUpdateDownload,
        onInstallUpdate = onInstallUpdate,
        onDismiss = onDismissUpdatePrompt
    )
}
