package com.meatproxy.habittracker.core.database

import androidx.room.TypeConverter
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.IconType
import com.meatproxy.habittracker.core.domain.model.ScheduleType

class StrideTypeConverters {
    @TypeConverter
    fun fromHabitType(value: HabitType): String = value.name

    @TypeConverter
    fun toHabitType(value: String): HabitType = HabitType.valueOf(value)

    @TypeConverter
    fun fromIconType(value: IconType): String = value.name

    @TypeConverter
    fun toIconType(value: String): IconType = IconType.valueOf(value)

    @TypeConverter
    fun fromScheduleType(value: ScheduleType): String = value.name

    @TypeConverter
    fun toScheduleType(value: String): ScheduleType = ScheduleType.valueOf(value)

    @TypeConverter
    fun fromCompletionStatus(value: CompletionStatus): String = value.name

    @TypeConverter
    fun toCompletionStatus(value: String): CompletionStatus = CompletionStatus.valueOf(value)

    @TypeConverter
    fun fromTargetMode(value: com.meatproxy.habittracker.core.domain.model.TargetMode): String = value.name

    @TypeConverter
    fun toTargetMode(value: String): com.meatproxy.habittracker.core.domain.model.TargetMode =
        runCatching { com.meatproxy.habittracker.core.domain.model.TargetMode.valueOf(value) }
            .getOrDefault(com.meatproxy.habittracker.core.domain.model.TargetMode.AT_LEAST)

    @TypeConverter
    fun fromColorPhaseMode(value: com.meatproxy.habittracker.core.domain.model.ColorPhaseMode): String = value.name

    @TypeConverter
    fun toColorPhaseMode(value: String): com.meatproxy.habittracker.core.domain.model.ColorPhaseMode =
        runCatching { com.meatproxy.habittracker.core.domain.model.ColorPhaseMode.valueOf(value) }
            .getOrDefault(com.meatproxy.habittracker.core.domain.model.ColorPhaseMode.AUTOMATIC)

    @TypeConverter
    fun fromEntityOwnerType(value: com.meatproxy.habittracker.core.domain.model.EntityOwnerType): String =
        value.name

    @TypeConverter
    fun toEntityOwnerType(value: String): com.meatproxy.habittracker.core.domain.model.EntityOwnerType =
        com.meatproxy.habittracker.core.domain.model.EntityOwnerType.valueOf(value)

    @TypeConverter
    fun fromTaskStatus(value: com.meatproxy.habittracker.core.domain.model.TaskStatus): String =
        value.name

    @TypeConverter
    fun toTaskStatus(value: String): com.meatproxy.habittracker.core.domain.model.TaskStatus =
        com.meatproxy.habittracker.core.domain.model.TaskStatus.valueOf(value)

    @TypeConverter
    fun fromRecurrenceAnchor(value: com.meatproxy.habittracker.core.domain.model.RecurrenceAnchor): String =
        value.name

    @TypeConverter
    fun toRecurrenceAnchor(value: String): com.meatproxy.habittracker.core.domain.model.RecurrenceAnchor =
        com.meatproxy.habittracker.core.domain.model.RecurrenceAnchor.valueOf(value)

    @TypeConverter
    fun fromFocusMode(value: com.meatproxy.habittracker.core.domain.model.FocusMode): String =
        value.name

    @TypeConverter
    fun toFocusMode(value: String): com.meatproxy.habittracker.core.domain.model.FocusMode =
        com.meatproxy.habittracker.core.domain.model.FocusMode.valueOf(value)
}
