package com.martin.fitness.di

import android.content.Context
import androidx.room.Room
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.martin.fitness.data.backup.BackupManager
import com.martin.fitness.data.catalog.ExerciseCatalogRepository
import com.martin.fitness.data.local.MartinDatabase
import com.martin.fitness.data.repository.FitnessRepository
import com.martin.fitness.data.update.AppUpdater
import com.martin.fitness.data.update.AutoUpdateNotificationHelper
import com.martin.fitness.data.update.AutoUpdateScheduler
import com.martin.fitness.data.update.UpdatePreferences
import com.martin.fitness.ui.notifications.NotificationPreferences
import com.martin.fitness.ui.notifications.UnfinishedWorkoutReminderScheduler
import com.martin.fitness.ui.supplements.SupplementAlarmScheduler
import com.martin.fitness.ui.supplements.SupplementReminderPreferences
import com.martin.fitness.ui.theme.ThemePreferences
import com.martin.fitness.ui.timer.RestTimerController
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideMartinDatabase(@ApplicationContext context: Context): MartinDatabase =
        Room.databaseBuilder(
            context,
            MartinDatabase::class.java,
            "martin_fitness_v2.db"
        ).addMigrations(
            MartinDatabase.MIGRATION_1_2,
            MartinDatabase.MIGRATION_2_3,
            MartinDatabase.MIGRATION_3_4,
            MartinDatabase.MIGRATION_4_5,
            MartinDatabase.MIGRATION_5_6,
            MartinDatabase.MIGRATION_6_7
        )
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    @Singleton
    fun provideThemePreferences(@ApplicationContext context: Context): ThemePreferences =
        ThemePreferences(context)

    @Provides
    @Singleton
    fun provideFitnessRepository(
        @ApplicationContext context: Context,
        database: MartinDatabase
    ): FitnessRepository = FitnessRepository(context, database)

    @Provides
    @Singleton
    fun provideExerciseCatalogRepository(
        @ApplicationContext context: Context
    ): ExerciseCatalogRepository = ExerciseCatalogRepository(context)

    @Provides
    @Singleton
    fun provideCoilImageLoader(
        @ApplicationContext context: Context
    ): ImageLoader = ImageLoader.Builder(context)
        .memoryCache {
            MemoryCache.Builder(context)
                .maxSizePercent(0.18)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(context.cacheDir.resolve("coil_exercise_media"))
                .maxSizeBytes(64L * 1024L * 1024L)
                .build()
        }
        .respectCacheHeaders(false)
        .crossfade(false)
        .build()

    @Provides
    @Singleton
    fun provideBackupManager(
        @ApplicationContext context: Context,
        database: MartinDatabase,
        themePreferences: ThemePreferences
    ): BackupManager = BackupManager(context, database, themePreferences)

    @Provides
    @Singleton
    fun provideNotificationPreferences(@ApplicationContext context: Context): NotificationPreferences =
        NotificationPreferences(context)

    @Provides
    @Singleton
    fun provideUnfinishedWorkoutReminderScheduler(
        @ApplicationContext context: Context,
        notificationPreferences: NotificationPreferences,
        repository: FitnessRepository
    ): UnfinishedWorkoutReminderScheduler =
        UnfinishedWorkoutReminderScheduler(context, notificationPreferences, repository)

    @Provides
    @Singleton
    fun provideRestTimerController(
        @ApplicationContext context: Context,
        notificationPreferences: NotificationPreferences,
        reminderScheduler: UnfinishedWorkoutReminderScheduler
    ): RestTimerController = RestTimerController(context, notificationPreferences, reminderScheduler)

    @Provides
    @Singleton
    fun provideUpdatePreferences(@ApplicationContext context: Context): UpdatePreferences =
        UpdatePreferences(context)

    @Provides
    @Singleton
    fun provideSupplementReminderPreferences(@ApplicationContext context: Context): SupplementReminderPreferences =
        SupplementReminderPreferences(context)

    @Provides
    @Singleton
    fun provideSupplementAlarmScheduler(
        @ApplicationContext context: Context,
        preferences: SupplementReminderPreferences,
        repository: FitnessRepository
    ): SupplementAlarmScheduler = SupplementAlarmScheduler(context, preferences, repository)

    @Provides
    @Singleton
    fun provideAutoUpdateNotificationHelper(
        @ApplicationContext context: Context
    ): AutoUpdateNotificationHelper = AutoUpdateNotificationHelper(context)

    @Provides
    @Singleton
    fun provideAutoUpdateScheduler(
        @ApplicationContext context: Context,
        updatePreferences: UpdatePreferences
    ): AutoUpdateScheduler = AutoUpdateScheduler(context, updatePreferences)

    @Provides
    @Singleton
    fun provideAppUpdater(
        @ApplicationContext context: Context,
        updatePreferences: UpdatePreferences,
        notificationHelper: AutoUpdateNotificationHelper
    ): AppUpdater = AppUpdater(context, updatePreferences, notificationHelper)
}
