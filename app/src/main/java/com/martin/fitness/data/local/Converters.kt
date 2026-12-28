package com.martin.fitness.data.local

import androidx.room.TypeConverter
import com.martin.fitness.domain.CardioSessionType
import com.martin.fitness.domain.LandingSymmetry
import com.martin.fitness.domain.MuscleGroup
import com.martin.fitness.domain.TendonStatus

class Converters {

    @TypeConverter
    fun fromMuscleGroup(value: MuscleGroup): String = value.name

    @TypeConverter
    fun toMuscleGroup(raw: String): MuscleGroup =
        runCatching { MuscleGroup.valueOf(raw) }.getOrDefault(MuscleGroup.CHEST)

    @TypeConverter
    fun fromCardioSessionType(value: CardioSessionType): String = value.name

    @TypeConverter
    fun toCardioSessionType(raw: String): CardioSessionType =
        runCatching { CardioSessionType.valueOf(raw) }.getOrDefault(CardioSessionType.ZONE2)

    @TypeConverter
    fun fromLandingSymmetry(value: LandingSymmetry): String = value.name

    @TypeConverter
    fun toLandingSymmetry(raw: String): LandingSymmetry =
        runCatching { LandingSymmetry.valueOf(raw) }.getOrDefault(LandingSymmetry.CRISP_BUM)

    @TypeConverter
    fun fromTendonStatus(value: TendonStatus): String = value.name

    @TypeConverter
    fun toTendonStatus(raw: String): TendonStatus =
        runCatching { TendonStatus.valueOf(raw) }.getOrDefault(TendonStatus.FRESH)
}
