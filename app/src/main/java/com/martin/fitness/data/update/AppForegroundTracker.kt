package com.martin.fitness.data.update

import android.app.Activity
import android.app.Application
import android.os.Bundle
import java.util.concurrent.atomic.AtomicInteger

/**
 * Lightweight process-wide foreground tracker using ActivityLifecycleCallbacks
 * so UpdateInstallReceiver knows whether it is safe to launch confirmation UI directly
 * or should post a high-priority notification instead.
 */
object AppForegroundTracker : Application.ActivityLifecycleCallbacks {

    private val startedCount = AtomicInteger(0)

    val isForeground: Boolean
        get() = startedCount.get() > 0

    override fun onActivityStarted(activity: Activity) {
        startedCount.incrementAndGet()
    }

    override fun onActivityStopped(activity: Activity) {
        val next = startedCount.decrementAndGet()
        if (next < 0) {
            startedCount.set(0)
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
