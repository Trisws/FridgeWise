package com.example.fridgewise.data.db

import androidx.room.TypeConverter
import java.time.LocalDate

/** Stores [LocalDate] as epoch day. Enums use Room's built-in by-name storage. */
class Converters {
    @TypeConverter
    fun fromEpochDay(value: Long?): LocalDate? = value?.let(LocalDate::ofEpochDay)

    @TypeConverter
    fun toEpochDay(date: LocalDate?): Long? = date?.toEpochDay()
}
