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
        PostLegFlushLogEntity::class
    ],
    version = 2,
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
    }
}
