package com.martin.fitness.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.color.ColorProvider as DayNightColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.martin.fitness.MainActivity
import com.martin.fitness.R
import com.martin.fitness.data.local.MartinDatabase
import com.martin.fitness.data.repository.FitnessRepository
import com.martin.fitness.domain.SupplementSlot
import com.martin.fitness.ui.supplements.SupplementAlarmScheduler
import com.martin.fitness.ui.theme.DarkMode
import com.martin.fitness.ui.theme.ThemePreferences
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicLong

@EntryPoint
@InstallIn(SingletonComponent::class)
interface MartinWidgetEntryPoint {
    fun database(): MartinDatabase
    fun fitnessRepository(): FitnessRepository
    fun themePreferences(): ThemePreferences
    fun supplementAlarmScheduler(): SupplementAlarmScheduler
}

private enum class WidgetLayoutTier {
    COMPACT,
    STANDARD,
    EXPANDED
}

class MartinGlanceWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, STANDARD_SIZE, EXPANDED_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appContext = context.applicationContext
        val initialSnapshot = loadSnapshot(appContext)
        provideContent {
            val prefs = currentState<Preferences>()
            val activeTab = WidgetTab.fromKey(prefs[KEY_ACTIVE_TAB])
            val refreshToken = prefs[KEY_REFRESH_TOKEN] ?: 0L

            var loadedToken by remember { mutableLongStateOf(refreshToken) }
            var snapshot by remember { mutableStateOf(initialSnapshot) }

            LaunchedEffect(refreshToken) {
                if (refreshToken != loadedToken) {
                    snapshot = loadSnapshot(appContext)
                    loadedToken = refreshToken
                }
            }

            val size = LocalSize.current
            val layoutTier = when {
                size.width < 220.dp -> WidgetLayoutTier.COMPACT
                size.height < 190.dp -> WidgetLayoutTier.STANDARD
                else -> WidgetLayoutTier.EXPANDED
            }
            MartinMultiWidgetContent(
                snapshot = snapshot,
                activeTab = activeTab,
                layoutTier = layoutTier
            )
        }
    }

    private suspend fun loadSnapshot(appContext: Context): MartinWidgetSnapshot =
        withContext(Dispatchers.IO) {
            val today = LocalDate.now()
            val fallback = WidgetSnapshotBuilder.fallback(today)
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    appContext,
                    MartinWidgetEntryPoint::class.java
                )
                val db = entryPoint.database()
                val themeSettings = entryPoint.themePreferences().themeSettingsFlow.first()
                val meso = db.mesocycleDao().getActiveMesocycle()
                    ?: return@withContext fallback.copy(
                        darkMode = themeSettings.darkMode,
                        amoledBlack = themeSettings.amoledBlack
                    )
                val activeWeek = meso.activeWeek.coerceIn(1, 7)
                val todayDow = today.dayOfWeek.value.coerceIn(1, 7)
                val todayIso = today.toString()

                val allActiveExercises = db.exercisePlanDao().getAllActive()
                val dayLogs = db.workoutSetLogDao().getForDay(meso.id, activeWeek, todayDow)
                val daySwaps = db.sessionExerciseSwapDao().getForDay(meso.id, activeWeek, todayDow)
                val weekCardioLogs = db.cardioPlyoLogDao().getForWeek(meso.id, activeWeek)
                val allSupplements = db.supplementItemDao().getAll()
                val takenIdsToday = db.supplementLogDao().getForDate(todayIso)
                    .map { it.supplementId }
                    .toSet()

                WidgetSnapshotBuilder.build(
                    date = today,
                    activeWeek = activeWeek,
                    allActiveExercises = allActiveExercises,
                    daySetLogs = dayLogs,
                    daySwaps = daySwaps,
                    weekCardioLogs = weekCardioLogs,
                    allSupplements = allSupplements,
                    takenSupplementIdsToday = takenIdsToday,
                    darkMode = themeSettings.darkMode,
                    amoledBlack = themeSettings.amoledBlack
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                fallback
            }
        }

    companion object {
        val KEY_ACTIVE_TAB = stringPreferencesKey("active_tab")
        val KEY_REFRESH_TOKEN = longPreferencesKey("refresh_token")

        val PARAM_TAB_KEY = ActionParameters.Key<String>("martin_widget_tab")
        val PARAM_SUPPLEMENT_ID = ActionParameters.Key<Long>("martin_widget_supplement_id")
        val PARAM_ACTION_DATE_ISO = ActionParameters.Key<String>("martin_widget_action_date")

        const val EXTRA_OPEN_TODAY = "com.martin.fitness.widget.EXTRA_OPEN_TODAY"
        const val EXTRA_OPEN_CARDIO = "com.martin.fitness.widget.EXTRA_OPEN_CARDIO"
        const val EXTRA_OPEN_SUPPLEMENTS = "com.martin.fitness.widget.EXTRA_OPEN_SUPPLEMENTS"
        const val EXTRA_FOCUS_EXERCISE_ID = "com.martin.fitness.widget.EXTRA_FOCUS_EXERCISE_ID"

        private val COMPACT_SIZE = DpSize(140.dp, 110.dp)
        private val STANDARD_SIZE = DpSize(250.dp, 120.dp)
        private val EXPANDED_SIZE = DpSize(250.dp, 220.dp)
    }
}

private data class WidgetVisuals(
    @DrawableRes val outerBgRes: Int,
    @DrawableRes val rowActiveBgRes: Int,
    @DrawableRes val rowDoneBgRes: Int,
    @DrawableRes val segmentTrackBgRes: Int,
    @DrawableRes val segmentActiveBgRes: Int,
    @DrawableRes val pillNeutralBgRes: Int,
    @DrawableRes val pillDoneBgRes: Int,
    @DrawableRes val checkUncheckedBgRes: Int,
    @DrawableRes val checkTakenBgRes: Int,
    val primaryInk: ColorProvider,
    val secondaryInk: ColorProvider,
    val mutedDoneInk: ColorProvider,
    val inactiveSegInk: ColorProvider,
    val pillNeutralInk: ColorProvider,
    val accentBlueInk: ColorProvider,
    val emeraldInk: ColorProvider,
    val amberInk: ColorProvider,
    val progressTrackColor: ColorProvider,
    val whiteInk: ColorProvider
)

private fun resolveColorProvider(
    darkMode: DarkMode,
    day: Color,
    night: Color
): ColorProvider = when (darkMode) {
    DarkMode.SYSTEM -> DayNightColorProvider(day = day, night = night)
    DarkMode.DARK -> DayNightColorProvider(day = night, night = night)
    DarkMode.LIGHT -> DayNightColorProvider(day = day, night = day)
}

private fun widgetVisualsFor(
    darkMode: DarkMode,
    amoledBlack: Boolean
): WidgetVisuals {
    fun cp(day: Color, night: Color) = resolveColorProvider(darkMode, day, night)

    val outerBgRes = when (darkMode) {
        DarkMode.SYSTEM -> if (amoledBlack) R.drawable.widget_bg_outer_system_amoled else R.drawable.widget_bg_outer_system
        DarkMode.DARK -> if (amoledBlack) R.drawable.widget_bg_outer_amoled else R.drawable.widget_bg_outer_dark
        DarkMode.LIGHT -> R.drawable.widget_bg_outer_light
    }
    val rowActiveBgRes = when (darkMode) {
        DarkMode.SYSTEM -> R.drawable.widget_bg_row_active_system
        DarkMode.DARK -> R.drawable.widget_bg_row_active_dark
        DarkMode.LIGHT -> R.drawable.widget_bg_row_active_light
    }
    val rowDoneBgRes = when (darkMode) {
        DarkMode.SYSTEM -> R.drawable.widget_bg_row_done_system
        DarkMode.DARK -> R.drawable.widget_bg_row_done_dark
        DarkMode.LIGHT -> R.drawable.widget_bg_row_done_light
    }
    val segmentTrackBgRes = when (darkMode) {
        DarkMode.SYSTEM -> R.drawable.widget_bg_segment_track_system
        DarkMode.DARK -> R.drawable.widget_bg_segment_track_dark
        DarkMode.LIGHT -> R.drawable.widget_bg_segment_track_light
    }
    val pillNeutralBgRes = when (darkMode) {
        DarkMode.SYSTEM -> R.drawable.widget_bg_pill_neutral_system
        DarkMode.DARK -> R.drawable.widget_bg_pill_neutral_dark
        DarkMode.LIGHT -> R.drawable.widget_bg_pill_neutral_light
    }
    val pillDoneBgRes = when (darkMode) {
        DarkMode.SYSTEM -> R.drawable.widget_bg_pill_done_system
        DarkMode.DARK -> R.drawable.widget_bg_pill_done_dark
        DarkMode.LIGHT -> R.drawable.widget_bg_pill_done_light
    }
    val checkUncheckedBgRes = when (darkMode) {
        DarkMode.SYSTEM -> R.drawable.widget_bg_check_unchecked_system
        DarkMode.DARK -> R.drawable.widget_bg_check_unchecked_dark
        DarkMode.LIGHT -> R.drawable.widget_bg_check_unchecked_light
    }
    val checkTakenBgRes = when (darkMode) {
        DarkMode.SYSTEM -> R.drawable.widget_bg_check_taken_system
        DarkMode.DARK -> R.drawable.widget_bg_check_taken_dark
        DarkMode.LIGHT -> R.drawable.widget_bg_check_taken_light
    }

    return WidgetVisuals(
        outerBgRes = outerBgRes,
        rowActiveBgRes = rowActiveBgRes,
        rowDoneBgRes = rowDoneBgRes,
        segmentTrackBgRes = segmentTrackBgRes,
        segmentActiveBgRes = R.drawable.widget_bg_segment_active,
        pillNeutralBgRes = pillNeutralBgRes,
        pillDoneBgRes = pillDoneBgRes,
        checkUncheckedBgRes = checkUncheckedBgRes,
        checkTakenBgRes = checkTakenBgRes,
        primaryInk = cp(day = Color(0xFF111827), night = Color(0xFFF5F5F7)),
        secondaryInk = cp(day = Color(0xFF5E5E63), night = Color(0xFFA1A8B4)),
        mutedDoneInk = cp(day = Color(0xFF8E95A0), night = Color(0xFF8A92A0)),
        inactiveSegInk = cp(day = Color(0xFF5E5E63), night = Color(0xFFA1A8B4)),
        pillNeutralInk = cp(day = Color(0xFF374151), night = Color(0xFFD5DAE3)),
        accentBlueInk = cp(day = Color(0xFF007AFF), night = Color(0xFF1A8CFF)),
        emeraldInk = cp(day = Color(0xFF15803D), night = Color(0xFF34D399)),
        amberInk = cp(day = Color(0xFFD97706), night = Color(0xFFF59E0B)),
        progressTrackColor = cp(day = Color(0xFFE5E7EB), night = Color(0xFF232732)),
        whiteInk = DayNightColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFFFFFFFF))
    )
}

private fun openTodayIntent(context: Context): Intent =
    Intent(context, MainActivity::class.java).apply {
        data = Uri.parse("martin://widget/today")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_SINGLE_TOP or
            Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(MartinGlanceWidget.EXTRA_OPEN_TODAY, true)
    }

private fun openExerciseIntent(context: Context, exerciseId: Long): Intent =
    Intent(context, MainActivity::class.java).apply {
        data = Uri.parse("martin://widget/exercise/$exerciseId")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_SINGLE_TOP or
            Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(MartinGlanceWidget.EXTRA_FOCUS_EXERCISE_ID, exerciseId)
    }

private fun openCardioIntent(context: Context): Intent =
    Intent(context, MainActivity::class.java).apply {
        data = Uri.parse("martin://widget/cardio")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_SINGLE_TOP or
            Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(MartinGlanceWidget.EXTRA_OPEN_CARDIO, true)
    }

private fun openSupplementsIntent(context: Context): Intent =
    Intent(context, MainActivity::class.java).apply {
        data = Uri.parse("martin://widget/supplements")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_SINGLE_TOP or
            Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(MartinGlanceWidget.EXTRA_OPEN_SUPPLEMENTS, true)
    }

@Composable
private fun MartinMultiWidgetContent(
    snapshot: MartinWidgetSnapshot,
    activeTab: WidgetTab,
    layoutTier: WidgetLayoutTier
) {
    val visuals = widgetVisualsFor(snapshot.darkMode, snapshot.amoledBlack)
    if (layoutTier == WidgetLayoutTier.COMPACT) {
        CompactMultiWidget(
            snapshot = snapshot,
            activeTab = activeTab,
            visuals = visuals
        )
    } else {
        GlassMultiWidget(
            snapshot = snapshot,
            activeTab = activeTab,
            visuals = visuals,
            compactRows = layoutTier == WidgetLayoutTier.STANDARD
        )
    }
}

@Composable
private fun CompactMultiWidget(
    snapshot: MartinWidgetSnapshot,
    activeTab: WidgetTab,
    visuals: WidgetVisuals
) {
    val context = LocalContext.current
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(visuals.outerBgRes))
            .padding(10.dp)
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            // Compact segmented toggle (`Work | Supps`)
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .background(ImageProvider(visuals.segmentTrackBgRes))
                    .padding(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompactSegmentTab(
                    label = "Work",
                    selected = activeTab == WidgetTab.WORKOUT,
                    tab = WidgetTab.WORKOUT,
                    visuals = visuals,
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                )
                Spacer(GlanceModifier.width(2.dp))
                CompactSegmentTab(
                    label = "Supps",
                    selected = activeTab == WidgetTab.SUPPLEMENTS,
                    tab = WidgetTab.SUPPLEMENTS,
                    visuals = visuals,
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                )
            }

            Spacer(GlanceModifier.height(8.dp))

            if (activeTab == WidgetTab.WORKOUT) {
                val shortSplit = snapshot.dayTitle.substringAfter("· ", snapshot.dayTitle)
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .clickable(actionStartActivity(openTodayIntent(context))),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = shortSplit,
                        style = TextStyle(
                            color = visuals.primaryInk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Spacer(GlanceModifier.width(4.dp))
                    Text(
                        text = if (snapshot.isRestDay) {
                            "Rest"
                        } else {
                            "${snapshot.completedSets}/${snapshot.totalSets}"
                        },
                        style = TextStyle(
                            color = if (snapshot.isWorkoutDone) visuals.emeraldInk else visuals.secondaryInk,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }

                if (!snapshot.isRestDay && snapshot.totalSets > 0) {
                    Spacer(GlanceModifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = snapshot.workoutProgress,
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .cornerRadius(2.dp),
                        color = if (snapshot.isWorkoutDone) visuals.emeraldInk else visuals.accentBlueInk,
                        backgroundColor = visuals.progressTrackColor
                    )
                }

                Spacer(GlanceModifier.defaultWeight())

                if (snapshot.isRestDay) {
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(
                                ImageProvider(
                                    if (snapshot.zone2DoneToday) visuals.rowDoneBgRes else visuals.rowActiveBgRes
                                )
                            )
                            .clickable(actionStartActivity(openCardioIntent(context)))
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (snapshot.zone2DoneToday) {
                                "✓ Zone 2 · ${snapshot.weeklyZone2Minutes}m"
                            } else {
                                "Zone 2 · ${snapshot.weeklyZone2Minutes}m"
                            },
                            style = TextStyle(
                                color = if (snapshot.zone2DoneToday) visuals.emeraldInk else visuals.primaryInk,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    }
                } else {
                    val nextExercise = snapshot.nextActionableExercise()
                    val tileAction = if (!snapshot.isWorkoutDone && nextExercise != null) {
                        actionStartActivity(openExerciseIntent(context, nextExercise.exerciseId))
                    } else {
                        actionStartActivity(openTodayIntent(context))
                    }
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(
                                ImageProvider(
                                    if (snapshot.isWorkoutDone) visuals.rowDoneBgRes else visuals.rowActiveBgRes
                                )
                            )
                            .clickable(tileAction)
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!snapshot.isWorkoutDone && nextExercise?.isAnchor == true) {
                            Text(
                                text = "★",
                                style = TextStyle(
                                    color = visuals.amberInk,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                            Spacer(GlanceModifier.width(4.dp))
                        }
                        val label = when {
                            snapshot.isWorkoutDone -> "✓ Workout done"
                            nextExercise == null -> "Open workout"
                            else -> nextExercise.displayName
                        }
                        Text(
                            text = label,
                            style = TextStyle(
                                color = if (snapshot.isWorkoutDone) visuals.emeraldInk else visuals.primaryInk,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1,
                            modifier = GlanceModifier.defaultWeight()
                        )
                        if (!snapshot.isWorkoutDone && nextExercise != null) {
                            Spacer(GlanceModifier.width(4.dp))
                            Text(
                                text = "${nextExercise.completedSets}/${nextExercise.targetSets}",
                                style = TextStyle(
                                    color = visuals.secondaryInk,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .clickable(actionStartActivity(openSupplementsIntent(context))),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Daily Stack",
                        style = TextStyle(
                            color = visuals.primaryInk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Spacer(GlanceModifier.width(4.dp))
                    Text(
                        text = snapshot.suppsStatusPill,
                        style = TextStyle(
                            color = if (snapshot.isAllSuppsTaken) visuals.emeraldInk else visuals.secondaryInk,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }

                if (snapshot.totalDueSuppsCount > 0) {
                    Spacer(GlanceModifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = snapshot.suppsProgress,
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .cornerRadius(2.dp),
                        color = if (snapshot.isAllSuppsTaken) visuals.emeraldInk else visuals.accentBlueInk,
                        backgroundColor = visuals.progressTrackColor
                    )
                }

                Spacer(GlanceModifier.defaultWeight())

                val nextSupp = snapshot.nextActionableSupplement()
                if (nextSupp != null) {
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(ImageProvider(visuals.rowActiveBgRes))
                            .clickable(
                                actionRunCallback<ToggleSupplementWidgetAction>(
                                    actionParametersOf(
                                        MartinGlanceWidget.PARAM_SUPPLEMENT_ID to nextSupp.supplementId,
                                        MartinGlanceWidget.PARAM_ACTION_DATE_ISO to snapshot.dateIso
                                    )
                                )
                            )
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .size(16.dp)
                                .background(ImageProvider(visuals.checkUncheckedBgRes))
                        ) {}
                        Spacer(GlanceModifier.width(7.dp))
                        Text(
                            text = nextSupp.name,
                            style = TextStyle(
                                color = visuals.primaryInk,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1,
                            modifier = GlanceModifier.defaultWeight()
                        )
                    }
                } else {
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(
                                ImageProvider(
                                    if (snapshot.isAllSuppsTaken) visuals.rowDoneBgRes else visuals.rowActiveBgRes
                                )
                            )
                            .clickable(actionStartActivity(openSupplementsIntent(context)))
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (snapshot.isAllSuppsTaken) "✓ All taken" else "No stack due",
                            style = TextStyle(
                                color = if (snapshot.isAllSuppsTaken) visuals.emeraldInk else visuals.secondaryInk,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactSegmentTab(
    label: String,
    selected: Boolean,
    tab: WidgetTab,
    visuals: WidgetVisuals,
    modifier: GlanceModifier = GlanceModifier
) {
    val boxMod = if (selected) {
        modifier.background(ImageProvider(visuals.segmentActiveBgRes))
    } else {
        modifier
    }
    Box(
        modifier = boxMod
            .clickable(
                actionRunCallback<SwitchWidgetTabAction>(
                    actionParametersOf(MartinGlanceWidget.PARAM_TAB_KEY to tab.key)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = if (selected) visuals.whiteInk else visuals.inactiveSegInk,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}

/**
 * ColorOS 17 / Iris Glass Multi-Widget for `STANDARD (4×2)` and `EXPANDED (4×3+)` sizes.
 * Features a translucent hairline-bordered glass container, a single clean header bar
 * (`[Workout | Supps]` capsule + status pill), subtle split/progress context strip,
 * and spacious 2-line neutral cards.
 */
@Composable
private fun GlassMultiWidget(
    snapshot: MartinWidgetSnapshot,
    activeTab: WidgetTab,
    visuals: WidgetVisuals,
    compactRows: Boolean
) {
    val context = LocalContext.current
    val outerPad = if (compactRows) 12.dp else 14.dp
    val sectionGap = if (compactRows) 8.dp else 10.dp

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(visuals.outerBgRes))
            .padding(outerPad)
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            // Single Clean Header Bar: [Workout | Supps] capsule + Right Status Pill
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = GlanceModifier
                        .height(34.dp)
                        .background(ImageProvider(visuals.segmentTrackBgRes))
                        .padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassSegmentTab(
                        label = "Workout",
                        selected = activeTab == WidgetTab.WORKOUT,
                        tab = WidgetTab.WORKOUT,
                        visuals = visuals
                    )
                    Spacer(GlanceModifier.width(2.dp))
                    GlassSegmentTab(
                        label = "Supps",
                        selected = activeTab == WidgetTab.SUPPLEMENTS,
                        tab = WidgetTab.SUPPLEMENTS,
                        visuals = visuals
                    )
                }

                Spacer(GlanceModifier.defaultWeight())

                val isComplete = if (activeTab == WidgetTab.WORKOUT) {
                    snapshot.isWorkoutDone
                } else {
                    snapshot.isAllSuppsTaken
                }
                val statusLabel = if (activeTab == WidgetTab.WORKOUT) {
                    snapshot.workoutStatusPill
                } else {
                    snapshot.suppsStatusPill
                }
                val statusIntent = if (activeTab == WidgetTab.WORKOUT) {
                    openTodayIntent(context)
                } else {
                    openSupplementsIntent(context)
                }

                Box(
                    modifier = GlanceModifier
                        .height(30.dp)
                        .background(
                            ImageProvider(
                                if (isComplete) visuals.pillDoneBgRes else visuals.pillNeutralBgRes
                            )
                        )
                        .clickable(actionStartActivity(statusIntent))
                        .padding(horizontal = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = statusLabel,
                        style = TextStyle(
                            color = if (isComplete) visuals.emeraldInk else visuals.pillNeutralInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(GlanceModifier.height(sectionGap))

            // Subtle Context Strip: Split / Stack title + compact rounded pill progress bar
            val contextTitle = if (activeTab == WidgetTab.WORKOUT) {
                snapshot.dayTitle
            } else {
                "Daily Stack"
            }
            val contextIntent = if (activeTab == WidgetTab.WORKOUT) {
                openTodayIntent(context)
            } else {
                openSupplementsIntent(context)
            }
            val showProgressPill = if (activeTab == WidgetTab.WORKOUT) {
                !snapshot.isRestDay && snapshot.totalSets > 0
            } else {
                snapshot.totalDueSuppsCount > 0
            }
            val progressValue = if (activeTab == WidgetTab.WORKOUT) {
                snapshot.workoutProgress
            } else {
                snapshot.suppsProgress
            }
            val progressDone = if (activeTab == WidgetTab.WORKOUT) {
                snapshot.isWorkoutDone
            } else {
                snapshot.isAllSuppsTaken
            }

            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .clickable(actionStartActivity(contextIntent))
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = contextTitle,
                    style = TextStyle(
                        color = visuals.primaryInk,
                        fontSize = if (compactRows) 14.sp else 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                if (showProgressPill) {
                    Spacer(GlanceModifier.width(12.dp))
                    LinearProgressIndicator(
                        progress = progressValue,
                        modifier = GlanceModifier
                            .width(if (compactRows) 58.dp else 70.dp)
                            .height(4.dp)
                            .cornerRadius(2.dp),
                        color = if (progressDone) visuals.emeraldInk else visuals.accentBlueInk,
                        backgroundColor = visuals.progressTrackColor
                    )
                }
            }

            Spacer(GlanceModifier.height(sectionGap))

            if (activeTab == WidgetTab.WORKOUT) {
                WorkoutCardsArea(
                    snapshot = snapshot,
                    visuals = visuals,
                    compactRows = compactRows,
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight()
                )
            } else {
                SupplementCardsArea(
                    snapshot = snapshot,
                    visuals = visuals,
                    compactRows = compactRows,
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight()
                )
            }
        }
    }
}

@Composable
private fun GlassSegmentTab(
    label: String,
    selected: Boolean,
    tab: WidgetTab,
    visuals: WidgetVisuals
) {
    val boxMod = if (selected) {
        GlanceModifier
            .fillMaxHeight()
            .background(ImageProvider(visuals.segmentActiveBgRes))
    } else {
        GlanceModifier.fillMaxHeight()
    }
    Box(
        modifier = boxMod
            .clickable(
                actionRunCallback<SwitchWidgetTabAction>(
                    actionParametersOf(MartinGlanceWidget.PARAM_TAB_KEY to tab.key)
                )
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = if (selected) visuals.whiteInk else visuals.inactiveSegInk,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun WorkoutCardsArea(
    snapshot: MartinWidgetSnapshot,
    visuals: WidgetVisuals,
    compactRows: Boolean,
    modifier: GlanceModifier = GlanceModifier
) {
    val context = LocalContext.current
    val rowPadV = if (compactRows) 8.dp else 10.dp

    if (snapshot.isRestDay) {
        Row(
            modifier = modifier
                .background(
                    ImageProvider(
                        if (snapshot.zone2DoneToday) visuals.rowDoneBgRes else visuals.rowActiveBgRes
                    )
                )
                .clickable(actionStartActivity(openCardioIntent(context)))
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "Zone 2 Aerobic Recovery",
                    style = TextStyle(
                        color = if (snapshot.zone2DoneToday) visuals.mutedDoneInk else visuals.primaryInk,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
                Spacer(GlanceModifier.height(2.dp))
                Text(
                    text = "Weekly Zone 2 · ${snapshot.weeklyZone2Minutes} min",
                    style = TextStyle(
                        color = visuals.secondaryInk,
                        fontSize = 11.5.sp
                    ),
                    maxLines = 1
                )
            }
            Spacer(GlanceModifier.width(10.dp))
            if (snapshot.zone2DoneToday) {
                Box(
                    modifier = GlanceModifier
                        .size(24.dp)
                        .background(ImageProvider(visuals.checkTakenBgRes)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✓",
                        style = TextStyle(
                            color = visuals.emeraldInk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            } else {
                Box(
                    modifier = GlanceModifier
                        .background(ImageProvider(visuals.pillNeutralBgRes))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Log",
                        style = TextStyle(
                            color = visuals.pillNeutralInk,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    } else {
        LazyColumn(modifier = modifier) {
            items(
                items = snapshot.exercises,
                itemId = { it.exerciseId }
            ) { row ->
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                ) {
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(
                                ImageProvider(
                                    if (row.isCompleted) visuals.rowDoneBgRes else visuals.rowActiveBgRes
                                )
                            )
                            .clickable(actionStartActivity(openExerciseIntent(context, row.exerciseId)))
                            .padding(horizontal = 12.dp, vertical = rowPadV),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Row(
                                modifier = GlanceModifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (row.isAnchor) {
                                    Text(
                                        text = "★",
                                        style = TextStyle(
                                            color = if (row.isCompleted) visuals.mutedDoneInk else visuals.amberInk,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1
                                    )
                                    Spacer(GlanceModifier.width(5.dp))
                                }
                                Text(
                                    text = row.displayName,
                                    style = TextStyle(
                                        color = if (row.isCompleted) visuals.mutedDoneInk else visuals.primaryInk,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    modifier = GlanceModifier.defaultWeight()
                                )
                            }
                            Spacer(GlanceModifier.height(2.dp))
                            val subtitle = when {
                                row.isSwapped && row.completedSets == 0 ->
                                    "Swapped · ${row.targetSets} sets"
                                row.isSwapped ->
                                    "Swapped · ${row.completedSets} / ${row.targetSets} sets"
                                else ->
                                    "${row.completedSets} / ${row.targetSets} sets"
                            }
                            Text(
                                text = subtitle,
                                style = TextStyle(
                                    color = visuals.secondaryInk,
                                    fontSize = 11.5.sp
                                ),
                                maxLines = 1
                            )
                        }

                        Spacer(GlanceModifier.width(10.dp))

                        if (row.isCompleted) {
                            Box(
                                modifier = GlanceModifier
                                    .size(24.dp)
                                    .background(ImageProvider(visuals.checkTakenBgRes)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "✓",
                                    style = TextStyle(
                                        color = visuals.emeraldInk,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                            }
                        } else {
                            Box(
                                modifier = GlanceModifier
                                    .background(ImageProvider(visuals.pillNeutralBgRes))
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${row.completedSets}/${row.targetSets}",
                                    style = TextStyle(
                                        color = if (row.completedSets > 0) {
                                            visuals.accentBlueInk
                                        } else {
                                            visuals.secondaryInk
                                        },
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SupplementCardsArea(
    snapshot: MartinWidgetSnapshot,
    visuals: WidgetVisuals,
    compactRows: Boolean,
    modifier: GlanceModifier = GlanceModifier
) {
    val context = LocalContext.current
    val rowPadV = if (compactRows) 8.dp else 10.dp

    if (snapshot.supplements.isEmpty()) {
        Box(
            modifier = modifier
                .background(ImageProvider(visuals.rowActiveBgRes))
                .clickable(actionStartActivity(openSupplementsIntent(context)))
                .padding(horizontal = 12.dp, vertical = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Column(modifier = GlanceModifier.fillMaxWidth()) {
                Text(
                    text = "No supplements due today",
                    style = TextStyle(
                        color = visuals.primaryInk,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
                Spacer(GlanceModifier.height(2.dp))
                Text(
                    text = "Tap to customize your stack",
                    style = TextStyle(
                        color = visuals.secondaryInk,
                        fontSize = 11.5.sp
                    ),
                    maxLines = 1
                )
            }
        }
    } else {
        LazyColumn(modifier = modifier) {
            items(
                items = snapshot.supplements,
                itemId = { it.supplementId }
            ) { row ->
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                ) {
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(
                                ImageProvider(
                                    if (row.isTaken) visuals.rowDoneBgRes else visuals.rowActiveBgRes
                                )
                            )
                            .clickable(
                                actionRunCallback<ToggleSupplementWidgetAction>(
                                    actionParametersOf(
                                        MartinGlanceWidget.PARAM_SUPPLEMENT_ID to row.supplementId,
                                        MartinGlanceWidget.PARAM_ACTION_DATE_ISO to snapshot.dateIso
                                    )
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = rowPadV),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .size(24.dp)
                                .background(
                                    ImageProvider(
                                        if (row.isTaken) {
                                            visuals.checkTakenBgRes
                                        } else {
                                            visuals.checkUncheckedBgRes
                                        }
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (row.isTaken) {
                                Text(
                                    text = "✓",
                                    style = TextStyle(
                                        color = visuals.emeraldInk,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(GlanceModifier.width(12.dp))

                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = row.name,
                                style = TextStyle(
                                    color = if (row.isTaken) visuals.mutedDoneInk else visuals.primaryInk,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 1
                            )
                            Spacer(GlanceModifier.height(2.dp))
                            val metaLine = if (row.dosage.isNotBlank()) {
                                "${row.slotLabel} · ${row.dosage}"
                            } else {
                                row.slotLabel
                            }
                            Text(
                                text = metaLine,
                                style = TextStyle(
                                    color = visuals.secondaryInk,
                                    fontSize = 11.5.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

class SwitchWidgetTabAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val targetTab = WidgetTab.fromKey(parameters[MartinGlanceWidget.PARAM_TAB_KEY])
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[MartinGlanceWidget.KEY_ACTIVE_TAB] = targetTab.key
            prefs[MartinGlanceWidget.KEY_REFRESH_TOKEN] = MartinWidgetUpdater.nextRefreshToken()
        }
        try {
            MartinGlanceWidget().update(context, glanceId)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            // Ignore transient launcher widget update errors
        }
    }
}

class ToggleSupplementWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val supplementId = parameters[MartinGlanceWidget.PARAM_SUPPLEMENT_ID] ?: return
        val actionDateIso = parameters[MartinGlanceWidget.PARAM_ACTION_DATE_ISO]
        val appContext = context.applicationContext
        val today = LocalDate.now()
        val todayIso = today.toString()

        withContext(Dispatchers.IO) {
            if (WidgetSnapshotBuilder.isStaleDateAction(actionDateIso, todayIso)) {
                MartinWidgetUpdater.refreshImmediate(appContext)
                return@withContext
            }

            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    appContext,
                    MartinWidgetEntryPoint::class.java
                )
                val repo = entryPoint.fitnessRepository()
                val nowTaken = repo.toggleSupplementTaken(
                    dateIso = todayIso,
                    supplementId = supplementId,
                    refreshWidget = false
                )
                if (nowTaken) {
                    val item = entryPoint.database().supplementItemDao().findById(supplementId)
                    if (item != null) {
                        val slot = SupplementSlot.fromKey(item.slot)
                        val remaining = repo.findSupplementSlotReminderSnapshot(slot = slot, date = today)
                        if (remaining.untakenDueItems.isEmpty()) {
                            entryPoint.supplementAlarmScheduler().cancelSlotNotificationAndFollowUp(slot)
                        }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Keep widget responsive even if DB transaction fails
            }
            MartinWidgetUpdater.refreshImmediate(appContext)
        }
    }
}

class MartinGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MartinGlanceWidget()

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_BOOT_COMPLETED
        ) {
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    MartinWidgetUpdater.refreshImmediate(appContext)
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }
        super.onReceive(context, intent)
    }
}

object MartinWidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private val refreshSequence = AtomicLong(System.currentTimeMillis())
    private var pendingJob: Job? = null

    fun nextRefreshToken(): Long = refreshSequence.incrementAndGet()

    /**
     * Debounces rapid consecutive writes (e.g., batch set updates or theme tweaks) into a single
     * Glance refresh pass after 250ms.
     */
    fun refresh(context: Context) {
        val appContext = context.applicationContext
        synchronized(lock) {
            pendingJob?.cancel()
            pendingJob = scope.launch {
                delay(250L)
                updateAllInstances(appContext)
            }
        }
    }

    /**
     * Cancels any queued debounced refresh and immediately updates all widget instances.
     * Bumps `KEY_REFRESH_TOKEN` per widget so active Glance `AppWidgetSession`s reload Room state
     * without waiting for session timeout.
     */
    suspend fun refreshImmediate(context: Context) {
        val appContext = context.applicationContext
        synchronized(lock) {
            pendingJob?.cancel()
            pendingJob = null
        }
        updateAllInstances(appContext)
    }

    private suspend fun updateAllInstances(appContext: Context) {
        try {
            val manager = GlanceAppWidgetManager(appContext)
            val glanceIds = manager.getGlanceIds(MartinGlanceWidget::class.java)
            if (glanceIds.isEmpty()) return
            val token = nextRefreshToken()
            val widget = MartinGlanceWidget()
            glanceIds.forEach { glanceId ->
                updateAppWidgetState(appContext, glanceId) { prefs ->
                    prefs[MartinGlanceWidget.KEY_REFRESH_TOKEN] = token
                }
                widget.update(appContext, glanceId)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            // Ignore transient launcher / widget host errors
        }
    }
}
