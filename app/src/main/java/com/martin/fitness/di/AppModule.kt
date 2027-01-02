package com.martin.fitness.di

import android.content.Context
import androidx.room.Room
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.martin.fitness.data.backup.BackupManager
import com.martin.fitness.data.backup.drive.DriveAutoBackupScheduler
import com.martin.fitness.data.backup.drive.DriveBackupManager
import com.martin.fitness.data.backup.drive.DriveBackupPreferences
import com.martin.fitness.data.backup.drive.DriveTokenProvider
import com.martin.fitness.data.backup.drive.GoogleDriveBackupClient
import com.martin.fitness.data.backup.drive.PlayServicesDriveAuthManager
import com.martin.fitness.data.catalog.ExerciseCatalogRepository
import com.martin.fitness.data.local.MartinDatabase
import com.martin.fitness.data.repository.FitnessRepository
import com.martin.fitness.data.update.AppUpdater
import com.martin.fitness.data.update.AutoUpdateNotificationHelper
import com.martin.fitness.data.update.AutoUpdateScheduler
import com.martin.fitness.data.update.UpdatePreferences
import com.martin.fitness.ui.notifications.NotificationPreferences
import com.martin.fitness.ui.notifications.UnfinishedWorkoutReminderScheduler
import com.martin.fitness.ui.screens.today.WarmupChecklistPreferences
import com.martin.fitness.ui.supplements.SupplementAlarmScheduler
import com.martin.fitness.ui.supplements.SupplementReminderPreferences
import com.martin.fitness.ui.theme.ThemePreferences
import com.martin.fitness.ui.timer.AndroidRestTimerAlarmScheduler
import com.martin.fitness.ui.timer.RestTimerController
import com.martin.fitness.ui.timer.RestTimerPersistence
import com.martin.fitness.ui.timer.RestTimerPreferences
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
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
        ).build()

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
        themePreferences: ThemePreferences,
        restTimerController: RestTimerController,
        reminderScheduler: UnfinishedWorkoutReminderScheduler,
        supplementAlarmScheduler: SupplementAlarmScheduler,
        warmupChecklistPreferences: WarmupChecklistPreferences
    ): BackupManager = BackupManager(
        context = context,
        database = database,
        themePreferences = themePreferences,
        restTimerController = restTimerController,
        reminderScheduler = reminderScheduler,
        supplementAlarmScheduler = supplementAlarmScheduler,
        warmupChecklistPreferences = warmupChecklistPreferences
    )

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = GoogleDriveBackupClient.defaultOkHttpClient()

    @Provides
    @Singleton
    fun provideDriveBackupPreferences(
        @ApplicationContext context: Context
    ): DriveBackupPreferences = DriveBackupPreferences(context)

    @Provides
    @Singleton
    fun provideDriveTokenProvider(
        @ApplicationContext context: Context
    ): DriveTokenProvider = PlayServicesDriveAuthManager(context)

    @Provides
    @Singleton
    fun provideGoogleDriveBackupClient(
        okHttpClient: OkHttpClient
    ): GoogleDriveBackupClient = GoogleDriveBackupClient(httpClient = okHttpClient)

    @Provides
    @Singleton
    fun provideDriveAutoBackupScheduler(
        @ApplicationContext context: Context,
        driveBackupPreferences: DriveBackupPreferences
    ): DriveAutoBackupScheduler = DriveAutoBackupScheduler(context, driveBackupPreferences)

    @Provides
    @Singleton
    fun provideDriveBackupManager(
        tokenProvider: DriveTokenProvider,
        driveClient: GoogleDriveBackupClient,
        backupManager: BackupManager,
        driveBackupPreferences: DriveBackupPreferences,
        autoBackupScheduler: DriveAutoBackupScheduler
    ): DriveBackupManager = DriveBackupManager(
        tokenProvider = tokenProvider,
        driveClient = driveClient,
        backupManager = backupManager,
        preferences = driveBackupPreferences,
        autoBackupScheduler = autoBackupScheduler
    )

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
    fun provideRestTimerPersistence(
        @ApplicationContext context: Context
    ): RestTimerPersistence = RestTimerPreferences(context)

    @Provides
    @Singleton
    fun provideRestTimerController(
        @ApplicationContext context: Context,
        notificationPreferences: NotificationPreferences,
        reminderScheduler: UnfinishedWorkoutReminderScheduler,
        restTimerPersistence: RestTimerPersistence
    ): RestTimerController = RestTimerController(
        context = context,
        notificationPreferences = notificationPreferences,
        reminderScheduler = reminderScheduler,
        restTimerPersistence = restTimerPersistence,
        alarmScheduler = AndroidRestTimerAlarmScheduler(context)
    )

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
        repository: FitnessRepository,
        notificationPreferences: NotificationPreferences
    ): SupplementAlarmScheduler = SupplementAlarmScheduler(
        context = context,
        preferences = preferences,
        repository = repository,
        notificationPreferences = notificationPreferences
    )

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
        notificationHelper: AutoUpdateNotificationHelper,
        okHttpClient: OkHttpClient
    ): AppUpdater = AppUpdater(context, updatePreferences, notificationHelper, okHttpClient)
}
