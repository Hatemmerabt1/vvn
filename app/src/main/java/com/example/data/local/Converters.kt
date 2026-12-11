package com.example.data.local

import androidx.room.TypeConverter
import com.example.model.ProgressionType
import com.example.model.SetType

class WorkoutConverters {
    @TypeConverter
    fun fromStringList(value: List<String>): String =
        value.joinToString(separator = "||")

    @TypeConverter
    fun toStringList(value: String): List<String> =
        if (value.isBlank()) emptyList() else value.split("||").filter { it.isNotBlank() }

    @TypeConverter
    fun fromProgressionType(value: ProgressionType): String = value.code

    @TypeConverter
    fun toProgressionType(value: String): ProgressionType = ProgressionType.fromCode(value)

    @TypeConverter
    fun fromSetType(value: SetType): String = value.code

    @TypeConverter
    fun toSetType(value: String): SetType = SetType.fromCode(value)
}
