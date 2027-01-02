package com.martin.fitness.ui.notifications

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import com.martin.fitness.MainActivity
import com.martin.fitness.R
import com.martin.fitness.ui.timer.RestTimerService
import com.martin.fitness.widget.MartinGlanceWidget
import java.util.concurrent.ConcurrentHashMap

/**
 * Tiered Live Update notification builder for Heracles:
 * - **API 37+ seam:** Ready for `NotificationCompat.MetricStyle` once `compileSdk = 37` and
 *   `androidx.core:core:1.19.0+` are adopted (backed by `LiveNotificationSpec.metrics`).
 * - **API 36 (Android 16 / ColorOS 17 Fluid Cloud):** Uses `NotificationCompat.ProgressStyle`
 *   exclusively (zero `RemoteViews`, `colorized = false`, `setRequestPromotedOngoing(true)`,
 *   no `setProgressTrackerIcon` clutter on the track).
 * - **API < 36:** Standard ongoing chronometer + `setProgress(...)` fallback.
 *
 * Keeps `setSmallIcon(...)` strictly monochrome white while providing a distinct, cached
 * `192×192` `setLargeIcon(...)` badge:
 * - Active workout: dark-glass circular progress ring with Iris Blue sweep + centered `"X/Y"`
 *   (or `"H"` monogram when `totalSets == 0` or on redacted lockscreen).
 * - Rest timer: phase-colored circular badge (`#1A8CFF` / `#FF9F0A` / `#30D158`) with a crisp
 *   geometric white `"H"` monogram cached per [RestTimerPhase].
 */
object LiveNotificationTemplateBuilder {

    private const val EXTRA_REQUEST_PROMOTED_ONGOING_KEY = "android.requestPromotedOngoing"
    private const val LARGE_ICON_SIZE_PX = 192

    private const val REQUEST_OPEN_APP = 100
    private const val REQUEST_ADD_15S = 101
    private const val REQUEST_SKIP = 102
    private const val REQUEST_SUB_15S = 104
    private const val REQUEST_DISMISSED = 105
    private const val REQUEST_START_REST = 107

    const val EXTRA_LIVE_PILL_DAY_OF_WEEK = "com.martin.fitness.livepill.EXTRA_DAY_OF_WEEK"

    private const val MAX_WORKOUT_PROGRESS_BADGE_CACHE = 4

    private val workoutProgressBadgeCache = object : LinkedHashMap<Pair<Int, Int>, Bitmap>(
        MAX_WORKOUT_PROGRESS_BADGE_CACHE + 1,
        0.75f,
        true
    ) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Pair<Int, Int>, Bitmap>?): Boolean =
            size > MAX_WORKOUT_PROGRESS_BADGE_CACHE
    }
    private val restMonogramBadgeCache = ConcurrentHashMap<RestTimerPhase, Bitmap>()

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
        // with generic labels and zero exercise/weight/split/set-count leaks.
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

        resolveLargeIconBitmap(spec, isPublicVersion)?.let { largeIconBitmap ->
            builder.setLargeIcon(largeIconBitmap)
        }

        if (!subText.isNullOrBlank()) {
            builder.setSubText(subText)
        }

        applyTieredStyle(builder, spec, isPublicVersion)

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

    private fun resolveLargeIconBitmap(
        spec: LiveNotificationSpec,
        isPublicVersion: Boolean
    ): Bitmap? = when (spec.icon) {
        LiveNotificationIcon.WORKOUT_DUMBBELL -> {
            // Never leak set counts in redacted public lockscreen notifications
            val completed = if (isPublicVersion) 0 else spec.completedWorkingSets
            val total = if (isPublicVersion) 0 else spec.totalWorkingSets
            renderWorkoutProgressRingBadge(completedSets = completed, totalSets = total)
        }
        LiveNotificationIcon.REST_STOPWATCH -> {
            val phase = spec.restPhase ?: RestTimerPhase.RECOVERING
            renderRestMonogramBadge(phase = phase)
        }
    }

    /**
     * Renders and caches a `192×192` dark-glass circular badge with an Iris Blue (`#1A8CFF`)
     * progress ring and centered tabular `"X/Y"` text (or geometric `"H"` monogram when
     * `totalSets == 0`). Cached by `(completedSets, totalSets)` so it only redraws on set changes.
     */
    internal fun renderWorkoutProgressRingBadge(
        completedSets: Int,
        totalSets: Int
    ): Bitmap? {
        val safeTotal = totalSets.coerceAtLeast(0)
        val safeCompleted = if (safeTotal > 0) completedSets.coerceIn(0, safeTotal) else 0
        val key = safeCompleted to safeTotal
        synchronized(workoutProgressBadgeCache) {
            workoutProgressBadgeCache[key]?.let { cached ->
                if (!cached.isRecycled) return cached
            }
        }
        val rendered = runCatching {
            val size = LARGE_ICON_SIZE_PX
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val center = size / 2f

            // Dark-glass circular disc
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color.rgb(22, 25, 31) // #16191F
            }
            canvas.drawCircle(center, center, center, bgPaint)

            // Subtle outer specular rim
            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = Color.argb(38, 255, 255, 255)
            }
            canvas.drawCircle(center, center, center - 1.5f, rimPaint)

            // Progress track & Iris Blue arc
            val ringStroke = 14f
            val ringInset = 18f
            val arcRect = RectF(ringInset, ringInset, size - ringInset, size - ringInset)

            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = ringStroke
                color = Color.argb(36, 255, 255, 255)
            }
            canvas.drawArc(arcRect, 0f, 360f, false, trackPaint)

            if (safeTotal > 0) {
                val fraction = (safeCompleted.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
                if (fraction > 0f) {
                    val sweepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = ringStroke
                        strokeCap = Paint.Cap.ROUND
                        color = LiveNotificationContentCalculator.COLOR_ACTIVE_WORKOUT_BLUE
                    }
                    canvas.drawArc(arcRect, -90f, 360f * fraction, false, sweepPaint)
                }

                val label = "$safeCompleted/$safeTotal"
                val textSizePx = when {
                    label.length <= 3 -> 56f
                    label.length == 4 -> 50f
                    else -> 43f
                }
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textAlign = Paint.Align.CENTER
                    textSize = textSizePx
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    fontFeatureSettings = "tnum"
                }
                val metrics = textPaint.fontMetrics
                val baseline = center - (metrics.ascent + metrics.descent) / 2f
                canvas.drawText(label, center, baseline, textPaint)
            } else {
                // Idle / 0-total / redacted lockscreen fallback: clean geometric "H" monogram
                val accentArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = ringStroke
                    color = Color.argb(90, 26, 140, 255)
                }
                canvas.drawArc(arcRect, 0f, 360f, false, accentArcPaint)
                drawGeometricHMonogram(canvas, size = size.toFloat(), scale = 0.40f)
            }
            bitmap
        }.getOrNull() ?: return null

        synchronized(workoutProgressBadgeCache) {
            workoutProgressBadgeCache[key] = rendered
        }
        return rendered
    }

    /**
     * Renders and caches a `192×192` phase-colored circular badge (`#1A8CFF` / `#FF9F0A` /
     * `#30D158` / `#8E8E93`) with a bold geometric white `"H"` monogram centered inside.
     * Cached strictly per [RestTimerPhase] (at most 4 bitmaps total, zero per-tick allocation).
     */
    internal fun renderRestMonogramBadge(phase: RestTimerPhase): Bitmap? {
        restMonogramBadgeCache[phase]?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        val rendered = runCatching {
            val size = LARGE_ICON_SIZE_PX
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val center = size / 2f

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = phase.colorArgb
            }
            canvas.drawCircle(center, center, center, bgPaint)

            val rimStroke = 5f
            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = rimStroke
                color = Color.argb(60, 255, 255, 255)
            }
            canvas.drawCircle(center, center, center - rimStroke / 2f, rimPaint)

            drawGeometricHMonogram(canvas, size = size.toFloat(), scale = 0.48f)
            bitmap
        }.getOrNull() ?: return null

        restMonogramBadgeCache[phase] = rendered
        return rendered
    }

    /**
     * Draws a balanced, crisp geometric white "H" monogram centered on [canvas] with rounded caps
     * so it renders identically across every Android OEM without font-metric drift.
     */
    private fun drawGeometricHMonogram(
        canvas: Canvas,
        size: Float,
        scale: Float
    ) {
        val glyphH = size * scale
        val glyphW = glyphH * 0.80f
        val stroke = glyphH * 0.21f
        val corner = stroke * 0.24f
        val left = (size - glyphW) / 2f
        val top = (size - glyphH) / 2f
        val right = left + glyphW
        val bottom = top + glyphH

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.WHITE
        }

        // Left pillar
        canvas.drawRoundRect(RectF(left, top, left + stroke, bottom), corner, corner, paint)
        // Right pillar
        canvas.drawRoundRect(RectF(right - stroke, top, right, bottom), corner, corner, paint)
        // Centered crossbar
        val barH = stroke * 0.90f
        val barTop = (size - barH) / 2f
        canvas.drawRoundRect(
            RectF(left + stroke * 0.5f, barTop, right - stroke * 0.5f, barTop + barH),
            corner,
            corner,
            paint
        )
    }

    /**
     * Tiered style application:
     * - API 37+ seam (`applyMetricStyleIfSupported`) ready for `NotificationCompat.MetricStyle`
     *   once `compileSdk = 37` and `androidx.core:core:1.19.0+` are enabled.
     * - API 36: sleek colored `NotificationCompat.ProgressStyle` (omits `setProgressTrackerIcon`
     *   so the bar stays uncluttered with zero duplicate icon).
     * - API < 36: standard ongoing `builder.setProgress`.
     */
    private fun applyTieredStyle(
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
            builder.setStyle(progressStyle)
        } else {
            builder.setProgress(safeMax, clampedProgress, false)
        }
    }

    /**
     * Reserved API 37+ `NotificationCompat.MetricStyle` hook (Option A: `compileSdk = 36` /
     * `core-ktx:1.17.0` does not compile `MetricStyle` yet, so API 37 falls through cleanly to
     * `NotificationCompat.ProgressStyle` until the SDK + Core 1.19.0+ upgrade is opted into).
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
