package com.martin.fitness.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        MesocycleEntity::class,
        ExercisePlanEntity::class,
        WorkoutSetLogEntity::class,
        CardioPlyoLogEntity::class,
        BodyRecoveryLogEntity::class,
        PostLegFlushLogEntity::class
    ],
    version = 1,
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
}
