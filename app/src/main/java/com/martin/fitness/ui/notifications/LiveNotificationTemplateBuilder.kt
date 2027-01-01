package com.martin.fitness.ui.notifications

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.graphics.drawable.IconCompat
import com.martin.fitness.MainActivity
import com.martin.fitness.R
import com.martin.fitness.ui.timer.RestTimerService
import com.martin.fitness.widget.MartinGlanceWidget
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/**
 * Tiered Live Update notification builder for Martin 2.0:
 * - **API 37+ seam:** Ready for `NotificationCompat.MetricStyle` once `compileSdk = 37` and
 *   `androidx.core:core:1.19.0+` are adopted (backed by `LiveNotificationSpec.metrics`).
 * - **API 36 (Android 16 / ColorOS 17 Fluid Cloud):** Uses `NotificationCompat.ProgressStyle`
 *   exclusively (zero `RemoteViews`, `colorized = false`, `setRequestPromotedOngoing(true)`).
 * - **API < 36:** Standard ongoing chronometer + `setProgress(...)` fallback.
 *
 * Also constructs a fully promotable redacted `setPublicVersion(...)` when
 * `spec.visibility == NotificationCompat.VISIBILITY_PRIVATE`, keeping the lockscreen pill promoted
 * without exposing exercise names, weights, reps, or split details.
 */
object LiveNotificationTemplateBuilder {

    private const val EXTRA_REQUEST_PROMOTED_ONGOING_KEY = "android.requestPromotedOngoing"
    private const val LARGE_ICON_SIZE_PX = 96
    private const val TRACKER_ICON_SIZE_PX = 48

    private const val REQUEST_OPEN_APP = 100
    private const val REQUEST_ADD_15S = 101
    private const val REQUEST_SKIP = 102
    private const val REQUEST_SUB_15S = 104
    private const val REQUEST_DISMISSED = 105
    private const val REQUEST_START_REST = 107

    const val EXTRA_LIVE_PILL_DAY_OF_WEEK = "com.martin.fitness.livepill.EXTRA_DAY_OF_WEEK"

    private val tintedTimerBitmapCache = ConcurrentHashMap<Pair<Int, Int>, Bitmap>()

    fun build(context: Context, spec: LiveNotificationSpec): Notification {
        val contentPendingIntent = buildOpenPendingIntent(context, spec)
        val deletePendingIntent = buildReceiverPendingIntent(
            context = context,
            requestCode = REQUEST_DISMISSED,
            action = LivePillActionReceiver.ACTION_USER_DISMISSED
        )

        val builder = createBasePromotableBuilder(
            context = context,
            spec = spec,
            title = spec.title,
            subText = spec.subText,
            contentText = spec.contentText,
            visibility = spec.visibility,
            isPublicVersion = false,
            contentPendingIntent = contentPendingIntent,
            deletePendingIntent = deletePendingIntent
        )

        // When user enables Lockscreen Privacy (`showLockscreenDetails == false`), attach a fully
        // promotable redacted public version so Fluid Cloud / Android 16 lockscreen pills keep working
        // with generic labels and zero exercise/weight/split leaks.
        if (spec.visibility == NotificationCompat.VISIBILITY_PRIVATE) {
            val publicVersion = createBasePromotableBuilder(
                context = context,
                spec = spec,
                title = spec.publicRedactedTitle,
                subText = spec.publicRedactedSubText,
                contentText = spec.publicRedactedContentText,
                visibility = NotificationCompat.VISIBILITY_PUBLIC,
                isPublicVersion = true,
                contentPendingIntent = contentPendingIntent,
                deletePendingIntent = deletePendingIntent
            ).build()
            builder.setPublicVersion(publicVersion)
        }

        // Attach up to 3 quick actions (internal BroadcastReceiver for background-safe control;
        // Focused Mode activity PendingIntent for Open).
        spec.actions.take(3).forEach { liveAction ->
            when (liveAction) {
                LiveNotificationAction.SUB_15S -> {
                    builder.addAction(
                        0,
                        "-15s",
                        buildReceiverPendingIntent(context, REQUEST_SUB_15S, LivePillActionReceiver.ACTION_SUB_15S)
                    )
                }
                LiveNotificationAction.ADD_15S -> {
                    builder.addAction(
                        0,
                        "+15s",
                        buildReceiverPendingIntent(context, REQUEST_ADD_15S, LivePillActionReceiver.ACTION_ADD_15S)
                    )
                }
                LiveNotificationAction.SKIP -> {
                    builder.addAction(
                        0,
                        "Skip",
                        buildReceiverPendingIntent(context, REQUEST_SKIP, LivePillActionReceiver.ACTION_SKIP)
                    )
                }
                LiveNotificationAction.START_REST -> {
                    val startRestIntent = Intent(context, LivePillActionReceiver::class.java).apply {
                        action = LivePillActionReceiver.ACTION_START_REST
                        putExtra(LivePillActionReceiver.EXTRA_FALLBACK_REST_SECONDS, spec.defaultRestSeconds)
                        putExtra(LivePillActionReceiver.EXTRA_FALLBACK_TITLE, spec.title)
                    }
                    val startRestPi = PendingIntent.getBroadcast(
                        context,
                        REQUEST_START_REST,
                        startRestIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    builder.addAction(0, "Start Rest", startRestPi)
                }
                LiveNotificationAction.OPEN -> {
                    builder.addAction(0, "Open", contentPendingIntent)
                }
            }
        }

        return builder.build()
    }

    private fun createBasePromotableBuilder(
        context: Context,
        spec: LiveNotificationSpec,
        title: String,
        subText: String?,
        contentText: String,
        visibility: Int,
        isPublicVersion: Boolean,
        contentPendingIntent: PendingIntent,
        deletePendingIntent: PendingIntent
    ): NotificationCompat.Builder {
        val smallIconRes = when (spec.icon) {
            LiveNotificationIcon.WORKOUT_DUMBBELL -> R.drawable.ic_stat_workout
            LiveNotificationIcon.REST_STOPWATCH -> R.drawable.ic_stat_timer
        }

        val builder = NotificationCompat.Builder(context, RestTimerService.LIVE_CHANNEL_ID)
            .setSmallIcon(smallIconRes)
            .setColor(spec.accentColorArgb)
            .setColorized(false)
            // Promotion invariant: NEVER call setColorized(true) or setGroupSummary(true) or use RemoteViews
            .setContentTitle(title)
            .setContentText(contentText)
            .setOngoing(spec.ongoing)
            .setRequestPromotedOngoing(spec.requestPromotedOngoing)
            .addExtras(
                Bundle().apply {
                    putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING_KEY, spec.requestPromotedOngoing)
                }
            )
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(visibility)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentPendingIntent)
            .setDeleteIntent(deletePendingIntent)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

        if (spec.icon == LiveNotificationIcon.REST_STOPWATCH) {
            renderTintedTimerBadgeBitmap(
                context = context,
                sizePx = LARGE_ICON_SIZE_PX,
                badgeColorArgb = spec.accentColorArgb
            )?.let { largeIconBitmap ->
                builder.setLargeIcon(largeIconBitmap)
            }
        }

        if (!subText.isNullOrBlank()) {
            builder.setSubText(subText)
        }

        applyTieredStyle(context, builder, spec, isPublicVersion)

        val effectiveUsesChronometer = spec.usesChronometer && spec.showWhen && spec.whenEpochMs > 0L
        if (spec.showWhen && spec.whenEpochMs > 0L) {
            builder
                .setShowWhen(true)
                .setWhen(spec.whenEpochMs)
                .setUsesChronometer(effectiveUsesChronometer)
                .setChronometerCountDown(spec.chronometerCountDown)
        } else {
            builder
                .setShowWhen(false)
                .setUsesChronometer(false)
        }

        // Chip precedence: only attach shortCriticalText (< 7 chars) when chronometer is NOT ticking,
        // so live countdown/elapsed clocks always own the status bar & lockscreen chip.
        val safeCritical = LiveNotificationContentCalculator.sanitizeShortCriticalText(
            raw = spec.shortCriticalText,
            usesChronometer = effectiveUsesChronometer
        )
        if (safeCritical != null) {
            builder.setShortCriticalText(safeCritical)
        }

        return builder
    }

    /**
     * Tiered style application:
     * - API 37+ seam (`applyMetricStyleIfSupported`) ready for `NotificationCompat.MetricStyle`
     *   once `compileSdk = 37` and `androidx.core:core:1.19.0+` are enabled.
     * - API 36: explicit `NotificationCompat.ProgressStyle` (do NOT also call `builder.setProgress`).
     * - API < 36: standard ongoing `builder.setProgress`.
     */
    private fun applyTieredStyle(
        context: Context,
        builder: NotificationCompat.Builder,
        spec: LiveNotificationSpec,
        isPublicVersion: Boolean
    ) {
        if (applyMetricStyleIfSupported(builder, spec, isPublicVersion)) return

        val safeMax = spec.progressMax.coerceAtLeast(1)
        val clampedProgress = spec.progressValue.coerceIn(0, safeMax)
        if (Build.VERSION.SDK_INT >= 36) {
            val segment = NotificationCompat.ProgressStyle.Segment(safeMax)
                .setColor(spec.accentColorArgb)
            val progressStyle = NotificationCompat.ProgressStyle()
                .setProgressSegments(listOf(segment))
                .setProgress(clampedProgress)
                .setStyledByProgress(true)
            if (spec.icon == LiveNotificationIcon.REST_STOPWATCH) {
                renderTintedTimerBadgeBitmap(
                    context = context,
                    sizePx = TRACKER_ICON_SIZE_PX,
                    badgeColorArgb = spec.accentColorArgb
                )?.let { trackerBitmap ->
                    progressStyle.setProgressTrackerIcon(IconCompat.createWithBitmap(trackerBitmap))
                }
            }
            builder.setStyle(progressStyle)
        } else {
            builder.setProgress(safeMax, clampedProgress, false)
        }
    }

    /**
     * Renders and caches a crisp full-color circular timer badge (vibrant phase disc + subtle
     * specular top rim + pure white `ic_stat_timer` vector) for `setLargeIcon(...)` and API 36+
     * `ProgressStyle.setProgressTrackerIcon(...)`. Keeps `setSmallIcon(...)` monochrome white.
     */
    internal fun renderTintedTimerBadgeBitmap(
        context: Context,
        sizePx: Int,
        badgeColorArgb: Int
    ): Bitmap? {
        if (sizePx <= 0) return null
        val key = sizePx to badgeColorArgb
        tintedTimerBitmapCache[key]?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        val rendered = runCatching {
            val drawable = ContextCompat.getDrawable(context, R.drawable.ic_stat_timer)?.mutate()
                ?: return@runCatching null
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val radius = sizePx / 2f

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = badgeColorArgb
            }
            canvas.drawCircle(radius, radius, radius, bgPaint)

            val rimStroke = (sizePx * 0.032f).coerceAtLeast(1f)
            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = rimStroke
                color = Color.argb(56, 255, 255, 255)
            }
            canvas.drawCircle(radius, radius, radius - rimStroke / 2f, rimPaint)

            val inset = (sizePx * 0.22f).roundToInt()
            DrawableCompat.setTint(drawable, Color.WHITE)
            drawable.setBounds(inset, inset, sizePx - inset, sizePx - inset)
            drawable.draw(canvas)
            bitmap
        }.getOrNull() ?: return null

        tintedTimerBitmapCache[key] = rendered
        return rendered
    }

    /**
     * Reserved API 37+ `NotificationCompat.MetricStyle` hook (Option A: `compileSdk = 36` /
     * `core-ktx:1.17.0` does not compile `MetricStyle` yet, so API 37 falls through cleanly to
     * `NotificationCompat.ProgressStyle` until the SDK + Core 1.19.0+ upgrade is opted into).
     * When enabled, `isPublicVersion == true` MUST omit sensitive metrics (e.g. set counts) and
     * include only generic timer/elapsed metrics.
     */
    @Suppress("UNUSED_PARAMETER")
    private fun applyMetricStyleIfSupported(
        builder: NotificationCompat.Builder,
        spec: LiveNotificationSpec,
        isPublicVersion: Boolean
    ): Boolean = false

    private fun buildOpenPendingIntent(
        context: Context,
        spec: LiveNotificationSpec
    ): PendingIntent {
        val targetExerciseId = spec.nextExerciseId?.takeIf { it > 0L }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            // Constant URI so FLAG_UPDATE_CURRENT replaces one PendingIntent in-place instead of accumulating
            data = Uri.parse("martin://livepill/open")
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (spec.dayOfWeek in 1..7) {
                putExtra(EXTRA_LIVE_PILL_DAY_OF_WEEK, spec.dayOfWeek)
            }
            if (targetExerciseId != null) {
                putExtra(MartinGlanceWidget.EXTRA_FOCUS_EXERCISE_ID, targetExerciseId)
            } else {
                putExtra(MartinGlanceWidget.EXTRA_OPEN_TODAY, true)
            }
        }
        return PendingIntent.getActivity(
            context,
            REQUEST_OPEN_APP,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildReceiverPendingIntent(
        context: Context,
        requestCode: Int,
        action: String
    ): PendingIntent {
        val intent = Intent(context, LivePillActionReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
