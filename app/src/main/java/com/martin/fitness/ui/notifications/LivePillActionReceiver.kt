package com.martin.fitness.ui.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.martin.fitness.ui.timer.RestTimerController
import com.martin.fitness.ui.timer.RestTimerService
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface LivePillActionEntryPoint {
    fun restTimerController(): RestTimerController
    fun reminderScheduler(): UnfinishedWorkoutReminderScheduler
}

/**
 * Internal (`android:exported="false"`) broadcast receiver handling Live Pill quick actions
 * (`-15s`, `+15s`, `Skip`, `Start Rest`) and swipe-away `deleteIntent` dismissals safely from
 * the background without calling `startService()` / `startForegroundService()`.
 */
class LivePillActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appContext = context.applicationContext
        val entryPoint = runCatching {
            EntryPointAccessors.fromApplication(
                appContext,
                LivePillActionEntryPoint::class.java
            )
        }.getOrNull() ?: return
        val controller = entryPoint.restTimerController()

        when (action) {
            ACTION_SUB_15S -> {
                if (!controller.state.value.isActive && !controller.isTestPillActive()) {
                    RestTimerService.clearNotificationOnly(appContext)
                    return
                }
                controller.adjust(-15, fromBackgroundAction = true)
            }

            ACTION_ADD_15S -> {
                if (!controller.state.value.isActive && !controller.isTestPillActive()) {
                    RestTimerService.clearNotificationOnly(appContext)
                    return
                }
                controller.adjust(15, fromBackgroundAction = true)
            }

            ACTION_SKIP -> controller.onSkipActionFromNotification(fromBackgroundAction = true)

            ACTION_START_REST -> {
                val fallbackRestSec = intent.getIntExtra(EXTRA_FALLBACK_REST_SECONDS, 90)
                val fallbackTitle = intent.getStringExtra(EXTRA_FALLBACK_TITLE).orEmpty()
                val started = controller.startRestFromActiveWorkoutPill(
                    fromBackgroundAction = true,
                    fallbackRestSeconds = fallbackRestSec,
                    fallbackExerciseName = fallbackTitle
                )
                if (started) {
                    val pendingResult = goAsync()
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        try {
                            entryPoint.reminderScheduler().onWorkoutActivityAnchor()
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }

            ACTION_USER_DISMISSED -> controller.onUserDismissedNotification()
        }
    }

    companion object {
        const val ACTION_SUB_15S = "com.martin.fitness.livepill.ACTION_SUB_15S"
        const val ACTION_ADD_15S = "com.martin.fitness.livepill.ACTION_ADD_15S"
        const val ACTION_SKIP = "com.martin.fitness.livepill.ACTION_SKIP"
        const val ACTION_START_REST = "com.martin.fitness.livepill.ACTION_START_REST"
        const val ACTION_USER_DISMISSED = "com.martin.fitness.livepill.ACTION_USER_DISMISSED"

        const val EXTRA_FALLBACK_REST_SECONDS = "com.martin.fitness.livepill.EXTRA_FALLBACK_REST_SECONDS"
        const val EXTRA_FALLBACK_TITLE = "com.martin.fitness.livepill.EXTRA_FALLBACK_TITLE"
    }
}
