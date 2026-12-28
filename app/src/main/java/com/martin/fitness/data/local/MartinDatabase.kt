package com.martin.fitness.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MesocycleEntity::class,
        ExercisePlanEntity::class,
        WorkoutSetLogEntity::class,
        CardioPlyoLogEntity::class,
        BodyRecoveryLogEntity::class,
        PostLegFlushLogEntity::class,
        SessionExerciseSwapEntity::class,
        WorkoutSessionEntity::class,
        BodyweightLogEntity::class,
        SupplementItemEntity::class,
        SupplementLogEntity::class
    ],
    version = 7,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class MartinDatabase : RoomDatabase() {
    abstract fun mesocycleDao(): MesocycleDao
    abstract fun exercisePlanDao(): ExercisePlanDao
    abstract fun workoutSetLogDao(): WorkoutSetLogDao
    abstract fun cardioPlyoLogDao(): CardioPlyoLogDao
    abstract fun bodyRecoveryLogDao(): BodyRecoveryLogDao
    abstract fun postLegFlushLogDao(): PostLegFlushLogDao
    abstract fun sessionExerciseSwapDao(): SessionExerciseSwapDao
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun bodyweightLogDao(): BodyweightLogDao
    abstract fun supplementItemDao(): SupplementItemDao
    abstract fun supplementLogDao(): SupplementLogDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE exercise_plans ADD COLUMN weightStepKg REAL NOT NULL DEFAULT 2.5"
                )
                db.execSQL(
                    "ALTER TABLE exercise_plans ADD COLUMN machineNote TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "UPDATE exercise_plans SET " +
                        "name = '65° Smith Machine Shoulder Press', " +
                        "setupCue = 'Set bench near 65° (one notch below vertical) centered under Smith bar so it tracks just in front of chin/upper chest. Grip slightly wider than shoulders with stacked wrists, elbows angled ~30° forward in the scapular plane, and press smoothly without lumbar arch.', " +
                        "swapAlternativesPipe = 'High-Incline Shoulder Press 65° (Machine)|Seated Dumbbell Shoulder Press 65°|Plate-Loaded Converging Overhead Press' " +
                        "WHERE id = 102 AND name = 'High-Incline Shoulder Press 65° (Machine)'"
                )
                db.execSQL(
                    "UPDATE exercise_plans SET " +
                        "name = 'Dual-Cable Chest Fly', " +
                        "setupCue = 'Set dual pulleys at mid-chest height (seated on upright bench or staggered standing stance). Keep chest proud with a slight fixed elbow bend, sweep inner biceps together across mid-sternum, and pause briefly in the deep lengthened stretch.', " +
                        "swapAlternativesPipe = 'Pec Deck Fly (Machine)|Converging Pec Fly Machine' " +
                        "WHERE id = 103 AND name = 'Pec Deck Fly (Machine)'"
                )
                db.execSQL(
                    "UPDATE exercise_plans SET " +
                        "name = 'Cross-Body Dual-Cable Rear Delt Fly', " +
                        "setupCue = 'Set dual pulleys at shoulder height and grab opposite bare cables/cuffs (left hand right cable, right hand left cable). Step back into tension, keep scapulae quiet (avoid hard pinching), and sweep arms out & back along a ~45° rear-delt line until humerus aligns with torso.', " +
                        "swapAlternativesPipe = 'Reverse Pec Deck Neutral Grip|Chest-Supported Rear Delt Machine Fly' " +
                        "WHERE id = 204 AND name = 'Reverse Pec Deck Neutral Grip'"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE exercise_plans ADD COLUMN carriageWeightKg REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "UPDATE exercise_plans SET carriageWeightKg = 20.0 " +
                        "WHERE LOWER(name) LIKE '%smith%' OR LOWER(name) LIKE '%barbell%'"
                )
                db.execSQL(
                    "ALTER TABLE workout_set_logs ADD COLUMN isWarmup INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS session_exercise_swaps (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "mesocycleId INTEGER NOT NULL, " +
                        "weekNumber INTEGER NOT NULL, " +
                        "dayOfWeek INTEGER NOT NULL, " +
                        "exercisePlanId INTEGER NOT NULL, " +
                        "swappedExerciseName TEXT NOT NULL, " +
                        "notes TEXT NOT NULL DEFAULT ''" +
                        ")"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "index_session_exercise_swaps_mesocycleId_weekNumber_dayOfWeek_exercisePlanId " +
                        "ON session_exercise_swaps (mesocycleId, weekNumber, dayOfWeek, exercisePlanId)"
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS workout_sessions (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "mesocycleId INTEGER NOT NULL, " +
                        "weekNumber INTEGER NOT NULL, " +
                        "dayOfWeek INTEGER NOT NULL, " +
                        "startedAtEpochMs INTEGER, " +
                        "completedAtEpochMs INTEGER, " +
                        "durationSeconds INTEGER, " +
                        "totalTonnageKg REAL NOT NULL DEFAULT 0.0" +
                        ")"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "index_workout_sessions_mesocycleId_weekNumber_dayOfWeek " +
                        "ON workout_sessions (mesocycleId, weekNumber, dayOfWeek)"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS bodyweight_logs (" +
                        "dateIso TEXT NOT NULL PRIMARY KEY, " +
                        "weightKg REAL NOT NULL, " +
                        "recordedAtEpochMs INTEGER NOT NULL" +
                        ")"
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS supplement_items (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "name TEXT NOT NULL, " +
                        "dosage TEXT NOT NULL, " +
                        "slot TEXT NOT NULL, " +
                        "schedule TEXT NOT NULL, " +
                        "customDaysCsv TEXT NOT NULL, " +
                        "contextTag TEXT NOT NULL, " +
                        "pauseOnDeload INTEGER NOT NULL DEFAULT 0, " +
                        "notes TEXT NOT NULL, " +
                        "servingsRemaining INTEGER, " +
                        "lowStockThreshold INTEGER NOT NULL, " +
                        "isEnabled INTEGER NOT NULL DEFAULT 1, " +
                        "sortOrder INTEGER NOT NULL" +
                        ")"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS supplement_logs (" +
                        "dateIso TEXT NOT NULL, " +
                        "supplementId INTEGER NOT NULL, " +
                        "takenAtEpochMs INTEGER NOT NULL, " +
                        "PRIMARY KEY(dateIso, supplementId)" +
                        ")"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_supplement_logs_supplementId " +
                        "ON supplement_logs (supplementId)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_supplement_logs_dateIso " +
                        "ON supplement_logs (dateIso)"
                )
            }
        }
    }
}
