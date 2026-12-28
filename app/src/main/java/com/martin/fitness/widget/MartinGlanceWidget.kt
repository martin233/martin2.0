package com.martin.fitness.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.martin.fitness.MainActivity
import com.martin.fitness.data.local.MartinDatabase
import com.martin.fitness.domain.CardioSessionType
import com.martin.fitness.domain.DefaultProgramSeed
import com.martin.fitness.domain.TrainingCalculators
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

@EntryPoint
@InstallIn(SingletonComponent::class)
interface MartinWidgetEntryPoint {
    fun database(): MartinDatabase
}

data class MartinWidgetSnapshot(
    val dayTitle: String,
    val weekPill: String,
    val completedSets: Int,
    val totalSets: Int,
    val weeklyZone2Minutes: Int
)

class MartinGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = loadSnapshot(context.applicationContext)
        provideContent {
            MartinWidgetContent(snapshot)
        }
    }

    private suspend fun loadSnapshot(appContext: Context): MartinWidgetSnapshot =
        withContext(Dispatchers.IO) {
            val todayDow = LocalDate.now().dayOfWeek.value.coerceIn(1, 7)
            val dayMeta = DefaultProgramSeed.dayMeta(todayDow)
            val fallback = MartinWidgetSnapshot(
                dayTitle = "${dayMeta.fullDayName} · ${dayMeta.splitTitle}",
                weekPill = "W1 · 3 RIR",
                completedSets = 0,
                totalSets = DefaultProgramSeed.exercises
                    .filter { it.dayOfWeek == todayDow }
                    .sumOf { it.setsCount },
                weeklyZone2Minutes = 0
            )
            runCatching {
                val entryPoint = EntryPointAccessors.fromApplication(
                    appContext,
                    MartinWidgetEntryPoint::class.java
                )
                val db = entryPoint.database()
                val meso = db.mesocycleDao().getActiveMesocycle() ?: return@runCatching fallback
                val activeWeek = meso.activeWeek.coerceIn(1, 7)
                val wave = TrainingCalculators.weekWaveSpec(activeWeek)

                val dayExercises = db.exercisePlanDao().getAll()
                    .filter { it.isActive && it.dayOfWeek == todayDow }
                val totalSets = dayExercises.sumOf { ex ->
                    TrainingCalculators.effectiveSetsForWeek(ex.setsCount, activeWeek)
                }

                val dayLogs = db.workoutSetLogDao().getAll().filter {
                    it.mesocycleId == meso.id &&
                        it.weekNumber == activeWeek &&
                        it.dayOfWeek == todayDow &&
                        !it.isWarmup &&
                        it.setNumber > 0 &&
                        it.isCompleted
                }
                val completedSets = dayLogs.size.coerceAtMost(totalSets)

                val zone2Min = db.cardioPlyoLogDao().getAll()
                    .filter {
                        it.mesocycleId == meso.id &&
                            it.weekNumber == activeWeek &&
                            it.sessionType == CardioSessionType.ZONE2 &&
                            it.isCompleted
                    }
                    .sumOf { it.durationMinutes ?: 0 }

                MartinWidgetSnapshot(
                    dayTitle = "${dayMeta.fullDayName} · ${dayMeta.splitTitle}",
                    weekPill = "W$activeWeek · ${wave.rirTarget}",
                    completedSets = completedSets,
                    totalSets = totalSets,
                    weeklyZone2Minutes = zone2Min
                )
            }.getOrElse { fallback }
        }
}

@Composable
private fun MartinWidgetContent(snapshot: MartinWidgetSnapshot) {
    val cardBg = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF14161A))
    val primaryInk = ColorProvider(day = Color(0xFF191919), night = Color(0xFFF5F5F7))
    val secondaryInk = ColorProvider(day = Color(0xFF6E6E73), night = Color(0xFF8A8A8E))
    val pillBg = ColorProvider(day = Color(0xFFE5F1FF), night = Color(0xFF0A2A52))
    val pillFg = ColorProvider(day = Color(0xFF007AFF), night = Color(0xFF5C9DFF))
    val trackColor = ColorProvider(day = Color(0xFFE5E5EA), night = Color(0xFF252830))

    val isDone = snapshot.totalSets > 0 && snapshot.completedSets >= snapshot.totalSets
    val barColor = if (isDone) {
        ColorProvider(day = Color(0xFF16A34A), night = Color(0xFF22C55E))
    } else {
        ColorProvider(day = Color(0xFF007AFF), night = Color(0xFF1A8CFF))
    }
    val progress = if (snapshot.totalSets > 0) {
        (snapshot.completedSets.toFloat() / snapshot.totalSets.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(cardBg)
            .clickable(actionStartActivity<MainActivity>())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Column(
            modifier = GlanceModifier.fillMaxWidth()
        ) {
            // Row 1: Today's scheduled workout title + W# · RIR pill
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = snapshot.dayTitle,
                    style = TextStyle(
                        color = primaryInk,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                Spacer(GlanceModifier.width(8.dp))
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(12.dp)
                        .background(pillBg)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = snapshot.weekPill,
                        style = TextStyle(
                            color = pillFg,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(GlanceModifier.height(10.dp))

            // Row 2: Working set progress + slim progress bar + weekly Zone 2 minutes
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (snapshot.totalSets > 0) {
                        "${snapshot.completedSets} / ${snapshot.totalSets} sets"
                    } else {
                        "Recovery Day"
                    },
                    style = TextStyle(
                        color = secondaryInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                Text(
                    text = "Z2: ${snapshot.weeklyZone2Minutes} min",
                    style = TextStyle(
                        color = secondaryInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
            }

            if (snapshot.totalSets > 0) {
                Spacer(GlanceModifier.height(6.dp))
                LinearProgressIndicator(
                    progress = progress,
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .cornerRadius(3.dp),
                    color = barColor,
                    backgroundColor = trackColor
                )
            }
        }
    }
}

class MartinGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MartinGlanceWidget()
}

object MartinWidgetUpdater {
    suspend fun refresh(context: Context) {
        runCatching {
            MartinGlanceWidget().updateAll(context.applicationContext)
        }
    }
}
