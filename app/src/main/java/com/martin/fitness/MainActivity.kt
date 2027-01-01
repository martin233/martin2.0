package com.martin.fitness

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.martin.fitness.data.update.AutoUpdateNotificationHelper
import com.martin.fitness.ui.MainViewModel
import com.martin.fitness.ui.MartinApp
import com.martin.fitness.ui.notifications.LiveNotificationTemplateBuilder
import com.martin.fitness.ui.notifications.UnfinishedWorkoutReminderScheduler
import com.martin.fitness.ui.supplements.SupplementAlarmScheduler
import com.martin.fitness.ui.theme.MartinTheme
import com.martin.fitness.ui.timer.RestTimerController
import com.martin.fitness.widget.MartinGlanceWidget
import com.martin.fitness.widget.MartinWidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var restTimerController: RestTimerController

    private val mainViewModel: MainViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            restTimerController.onNotificationPermissionGranted()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        handleLaunchIntent(intent)

        setContent {
            val themeSettings by mainViewModel.themeSettings.collectAsStateWithLifecycle()
            val activeWeek by mainViewModel.activeWeek.collectAsStateWithLifecycle()
            val manualDayOverride by mainViewModel.manualDayOverride.collectAsStateWithLifecycle()
            val pendingFinishReview by mainViewModel.pendingFinishReview.collectAsStateWithLifecycle()
            val pendingOpenSupplements by mainViewModel.pendingOpenSupplements.collectAsStateWithLifecycle()
            val pendingOpenToday by mainViewModel.pendingOpenToday.collectAsStateWithLifecycle()
            val pendingOpenCardio by mainViewModel.pendingOpenCardio.collectAsStateWithLifecycle()
            val pendingOpenFocusedWorkout by mainViewModel.pendingOpenFocusedWorkout.collectAsStateWithLifecycle()
            val pendingFocusExerciseId by mainViewModel.pendingFocusExerciseId.collectAsStateWithLifecycle()
            val supplementTopBarDot by mainViewModel.supplementTopBarDot.collectAsStateWithLifecycle()
            val updateDownloadState by mainViewModel.downloadState.collectAsStateWithLifecycle()
            val timerState by mainViewModel.timerState.collectAsStateWithLifecycle()

            MartinTheme(settings = themeSettings) {
                MartinApp(
                    themeSettings = themeSettings,
                    activeWeek = activeWeek,
                    manualDayOverride = manualDayOverride,
                    supplementTopBarDot = supplementTopBarDot,
                    pendingFinishReview = pendingFinishReview,
                    pendingOpenSupplements = pendingOpenSupplements,
                    pendingOpenToday = pendingOpenToday,
                    pendingOpenCardio = pendingOpenCardio,
                    pendingOpenFocusedWorkout = pendingOpenFocusedWorkout,
                    pendingFocusExerciseId = pendingFocusExerciseId,
                    updateDownloadState = updateDownloadState,
                    timerState = timerState,
                    onSelectDayFromPlan = mainViewModel::selectDayOverride,
                    onResetDayToToday = mainViewModel::resetDayToToday,
                    onConsumePendingFinishReview = mainViewModel::consumePendingFinishReview,
                    onConsumePendingOpenSupplements = mainViewModel::consumePendingOpenSupplements,
                    onConsumePendingOpenToday = mainViewModel::consumePendingOpenToday,
                    onConsumePendingOpenCardio = mainViewModel::consumePendingOpenCardio,
                    onConsumePendingOpenFocusedWorkout = mainViewModel::consumePendingOpenFocusedWorkout,
                    onConsumePendingFocusExerciseId = mainViewModel::consumePendingFocusExerciseId,
                    onAdjustTimer = mainViewModel::adjustTimer,
                    onToggleTimerPause = mainViewModel::toggleTimerPause,
                    onDismissTimer = mainViewModel::dismissTimer,
                    onSelectWeek = mainViewModel::selectActiveWeek,
                    onStartUpdateDownload = mainViewModel::startUpdateDownload,
                    onInstallUpdate = mainViewModel::installUpdate,
                    onDismissUpdatePrompt = mainViewModel::dismissUpdatePrompt
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        // Safeguard 4: Cancel both notification AND pending 45m follow-up alarm for the tapped slot
        intent.getStringExtra(SupplementAlarmScheduler.EXTRA_CANCEL_SUPPLEMENT_SLOT_KEY)?.let { slotKey ->
            intent.removeExtra(SupplementAlarmScheduler.EXTRA_CANCEL_SUPPLEMENT_SLOT_KEY)
            mainViewModel.cancelSupplementSlotNotificationAndFollowUp(slotKey)
        }
        if (intent.getBooleanExtra(AutoUpdateNotificationHelper.EXTRA_OPEN_UPDATE_SHEET, false)) {
            intent.removeExtra(AutoUpdateNotificationHelper.EXTRA_OPEN_UPDATE_SHEET)
            mainViewModel.handleOpenUpdateSheetIntent()
            return
        }
        if (intent.getBooleanExtra(SupplementAlarmScheduler.EXTRA_START_WORKOUT_FROM_NOTIFICATION, false)) {
            intent.removeExtra(SupplementAlarmScheduler.EXTRA_START_WORKOUT_FROM_NOTIFICATION)
            mainViewModel.handleStartWorkoutFromNotification()
            return
        }
        if (intent.hasExtra(MartinGlanceWidget.EXTRA_FOCUS_EXERCISE_ID)) {
            val targetExerciseId = intent.getLongExtra(MartinGlanceWidget.EXTRA_FOCUS_EXERCISE_ID, -1L)
            val targetDay = intent.getIntExtra(LiveNotificationTemplateBuilder.EXTRA_LIVE_PILL_DAY_OF_WEEK, -1)
                .takeIf { it in 1..7 }
            intent.removeExtra(MartinGlanceWidget.EXTRA_FOCUS_EXERCISE_ID)
            intent.removeExtra(LiveNotificationTemplateBuilder.EXTRA_LIVE_PILL_DAY_OF_WEEK)
            if (targetExerciseId > 0L) {
                mainViewModel.handleFocusExerciseIntent(targetExerciseId, targetDayOfWeek = targetDay)
            } else {
                mainViewModel.handleOpenTodayIntent()
            }
            return
        }
        if (intent.getBooleanExtra(MartinGlanceWidget.EXTRA_OPEN_CARDIO, false)) {
            intent.removeExtra(MartinGlanceWidget.EXTRA_OPEN_CARDIO)
            mainViewModel.handleOpenCardioIntent()
            return
        }
        if (intent.getBooleanExtra(MartinGlanceWidget.EXTRA_OPEN_SUPPLEMENTS, false)) {
            intent.removeExtra(MartinGlanceWidget.EXTRA_OPEN_SUPPLEMENTS)
            mainViewModel.handleOpenSupplementsIntent()
            return
        }
        if (intent.getBooleanExtra(MartinGlanceWidget.EXTRA_OPEN_TODAY, false)) {
            intent.removeExtra(MartinGlanceWidget.EXTRA_OPEN_TODAY)
            mainViewModel.handleOpenTodayIntent()
            return
        }
        if (intent.getBooleanExtra(SupplementAlarmScheduler.EXTRA_OPEN_TODAY_FROM_NOTIFICATION, false)) {
            intent.removeExtra(SupplementAlarmScheduler.EXTRA_OPEN_TODAY_FROM_NOTIFICATION)
            mainViewModel.handleOpenTodayIntent()
            return
        }
        if (intent.getBooleanExtra(SupplementAlarmScheduler.EXTRA_OPEN_SUPPLEMENTS, false)) {
            intent.removeExtra(SupplementAlarmScheduler.EXTRA_OPEN_SUPPLEMENTS)
            mainViewModel.handleOpenSupplementsIntent()
            return
        }
        if (!intent.getBooleanExtra(UnfinishedWorkoutReminderScheduler.EXTRA_OPEN_FINISH_REVIEW, false)) return
        val fromReminder = intent.getBooleanExtra(
            UnfinishedWorkoutReminderScheduler.EXTRA_FROM_INACTIVITY_REMINDER,
            true
        )
        val suggestedMin = if (fromReminder && intent.hasExtra(UnfinishedWorkoutReminderScheduler.EXTRA_SUGGESTED_DURATION_MIN)) {
            intent.getIntExtra(UnfinishedWorkoutReminderScheduler.EXTRA_SUGGESTED_DURATION_MIN, 30)
        } else {
            null
        }
        val day = intent.getIntExtra(
            UnfinishedWorkoutReminderScheduler.EXTRA_REMINDER_DAY_OF_WEEK,
            java.time.LocalDate.now().dayOfWeek.value
        )
        val week = intent.getIntExtra(UnfinishedWorkoutReminderScheduler.EXTRA_REMINDER_WEEK, 1)
        // Clear extra so configuration changes don't re-trigger the finish sheet
        intent.removeExtra(UnfinishedWorkoutReminderScheduler.EXTRA_OPEN_FINISH_REVIEW)
        mainViewModel.handleReminderFinishIntent(
            weekNumber = week,
            dayOfWeek = day,
            suggestedDurationMinutes = suggestedMin,
            fromInactivityReminder = fromReminder
        )
    }

    override fun onResume() {
        super.onResume()
        restTimerController.syncWithClock()
        MartinWidgetUpdater.refresh(applicationContext)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
