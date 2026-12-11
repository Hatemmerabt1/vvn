package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.ProgressionType
import com.example.model.SetType

@Entity(tableName = "Exercises")
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "primary_muscle") val primaryMuscle: String,
    @ColumnInfo(name = "secondary_muscles") val secondaryMuscles: List<String>,
    val equipment: String,
    @ColumnInfo(name = "progression_type") val progressionType: ProgressionType,
    @ColumnInfo(name = "rep_range_min") val repRangeMin: Int,
    @ColumnInfo(name = "rep_range_max") val repRangeMax: Int,
    @ColumnInfo(name = "weight_increment") val weightIncrement: Double,
    val notes: String = ""
)

@Entity(tableName = "Routines")
data class RoutineEntity(
    @PrimaryKey val id: String,
    val title: String,
    @ColumnInfo(name = "order_index") val orderIndex: Int
)

@Entity(
    tableName = "Routine_Exercises",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routine_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["routine_id"]),
        Index(value = ["exercise_id"])
    ]
)
data class RoutineExerciseEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "routine_id") val routineId: String,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    @ColumnInfo(name = "order_index") val orderIndex: Int,
    @ColumnInfo(name = "target_sets") val targetSets: Int,
    @ColumnInfo(name = "rest_seconds") val restSeconds: Int,
    @ColumnInfo(name = "superset_group_id") val supersetGroupId: String? = null
)

@Entity(tableName = "Workout_Sessions")
data class WorkoutSessionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "routine_id") val routineId: String?,
    @ColumnInfo(name = "routine_title_snapshot") val routineTitleSnapshot: String = "",
    @ColumnInfo(name = "start_time") val startTime: Long,
    @ColumnInfo(name = "end_time") val endTime: Long? = null,
    @ColumnInfo(name = "body_weight") val bodyWeight: Double? = null,
    val notes: String = ""
)

@Entity(
    tableName = "Workout_Sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["session_id"]),
        Index(value = ["exercise_id"])
    ]
)
data class WorkoutSetEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "session_id") val sessionId: String,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    @ColumnInfo(name = "set_order") val setOrder: Int,
    @ColumnInfo(name = "set_type") val setType: SetType,
    @ColumnInfo(name = "parent_set_id") val parentSetId: String? = null,
    val weight: Double,
    val reps: Int,
    val rpe: Double? = null,
    @ColumnInfo(name = "is_completed") val isCompleted: Boolean = false,
    @ColumnInfo(name = "effective_volume_score") val effectiveVolumeScore: Double = 0.0,
    @ColumnInfo(name = "estimated_1rm") val estimated1rm: Double = 0.0
)
