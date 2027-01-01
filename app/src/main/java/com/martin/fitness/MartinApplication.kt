package com.martin.fitness

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.martin.fitness.data.update.AppForegroundTracker
import com.martin.fitness.data.update.AutoUpdateScheduler
import dagger.hilt.android.HiltAndroidApp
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
    lateinit var coilImageLoader: dagger.Lazy<ImageLoader>

    override fun newImageLoader(): ImageLoader = coilImageLoader.get()

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(AppForegroundTracker)
        appScope.launch {
            autoUpdateScheduler.syncSchedule(replaceExisting = false)
        }
    }
}
