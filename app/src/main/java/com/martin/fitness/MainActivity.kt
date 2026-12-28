package com.martin.fitness

import android.Manifest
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
import com.martin.fitness.ui.MainViewModel
import com.martin.fitness.ui.MartinApp
import com.martin.fitness.ui.theme.MartinTheme
import com.martin.fitness.ui.timer.RestTimerController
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

        setContent {
            val themeSettings by mainViewModel.themeSettings.collectAsStateWithLifecycle()
            val activeWeek by mainViewModel.activeWeek.collectAsStateWithLifecycle()
            val manualDayOverride by mainViewModel.manualDayOverride.collectAsStateWithLifecycle()
            val updateDownloadState by mainViewModel.downloadState.collectAsStateWithLifecycle()
            val timerState by mainViewModel.timerState.collectAsStateWithLifecycle()

            MartinTheme(settings = themeSettings) {
                MartinApp(
                    themeSettings = themeSettings,
                    activeWeek = activeWeek,
                    manualDayOverride = manualDayOverride,
                    updateDownloadState = updateDownloadState,
                    timerState = timerState,
                    onSelectDayFromPlan = mainViewModel::selectDayOverride,
                    onResetDayToToday = mainViewModel::resetDayToToday,
                    onAdjustTimer = mainViewModel::adjustTimer,
                    onToggleTimerPause = mainViewModel::toggleTimerPause,
                    onDismissTimer = mainViewModel::dismissTimer,
                    onSelectWeek = mainViewModel::selectActiveWeek,
                    onStartUpdateDownload = mainViewModel::startUpdateDownload,
                    onDismissUpdatePrompt = mainViewModel::dismissUpdatePrompt
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        restTimerController.syncWithClock()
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
