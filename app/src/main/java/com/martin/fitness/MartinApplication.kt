package com.martin.fitness

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.martin.fitness.data.backup.drive.DriveAutoBackupScheduler
import com.martin.fitness.data.update.AppForegroundTracker
import com.martin.fitness.data.update.AutoUpdateScheduler
import com.martin.fitness.ui.timer.RestTimerController
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class MartinApplication : Application(), ImageLoaderFactory {

    @Inject
    lateinit var autoUpdateScheduler: AutoUpdateScheduler

    @Inject
    lateinit var driveAutoBackupScheduler: DriveAutoBackupScheduler

    @Inject
    lateinit var restTimerController: RestTimerController

    @Inject
    lateinit var coilImageLoader: dagger.Lazy<ImageLoader>

    override fun newImageLoader(): ImageLoader = coilImageLoader.get()

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(AppForegroundTracker)
        restTimerController.rehydrateFromPersistence()
        appScope.launch {
            try {
                autoUpdateScheduler.syncSchedule(replaceExisting = false)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Keep Drive scheduler independent of update scheduler errors
            }
            try {
                driveAutoBackupScheduler.syncSchedule(replaceExisting = false)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Non-fatal startup sync failure
            }
        }
    }
}
