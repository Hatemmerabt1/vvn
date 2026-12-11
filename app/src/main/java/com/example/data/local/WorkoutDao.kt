package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    // Exercises
    @Query("SELECT * FROM Exercises ORDER BY name ASC")
    fun observeExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM Exercises ORDER BY name ASC")
    suspend fun getAllExercisesOnce(): List<ExerciseEntity>

    @Query("SELECT COUNT(*) FROM Exercises")
    suspend fun getExerciseCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: ExerciseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<ExerciseEntity>)

    @Query("DELETE FROM Exercises WHERE id = :exerciseId")
    suspend fun deleteExerciseById(exerciseId: String)

    // Routines
    @Query("SELECT * FROM Routines ORDER BY order_index ASC, title ASC")
    fun observeRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM Routines ORDER BY order_index ASC, title ASC")
    suspend fun getAllRoutinesOnce(): List<RoutineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: RoutineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutines(routines: List<RoutineEntity>)

    @Query("DELETE FROM Routines WHERE id = :routineId")
    suspend fun deleteRoutineById(routineId: String)

    // Routine Exercises
    @Query("SELECT * FROM Routine_Exercises ORDER BY order_index ASC")
    fun observeAllRoutineExercises(): Flow<List<RoutineExerciseEntity>>

    @Query("SELECT * FROM Routine_Exercises WHERE routine_id = :routineId ORDER BY order_index ASC")
    suspend fun getRoutineExercisesOnce(routineId: String): List<RoutineExerciseEntity>

    @Query("SELECT * FROM Routine_Exercises ORDER BY order_index ASC")
    suspend fun getAllRoutineExercisesOnce(): List<RoutineExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineExercises(items: List<RoutineExerciseEntity>)

    @Query("DELETE FROM Routine_Exercises WHERE routine_id = :routineId")
    suspend fun deleteRoutineExercisesForRoutine(routineId: String)

    @Transaction
    suspend fun replaceRoutineWithExercises(
        routine: RoutineEntity,
        items: List<RoutineExerciseEntity>
    ) {
        insertRoutine(routine)
        deleteRoutineExercisesForRoutine(routine.id)
        if (items.isNotEmpty()) {
            insertRoutineExercises(items)
        }
    }

    // Sessions
    @Query("SELECT * FROM Workout_Sessions ORDER BY start_time DESC")
    fun observeSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM Workout_Sessions WHERE end_time IS NULL ORDER BY start_time DESC LIMIT 1")
    fun observeActiveSession(): Flow<WorkoutSessionEntity?>

    @Query("SELECT * FROM Workout_Sessions ORDER BY start_time DESC")
    suspend fun getAllSessionsOnce(): List<WorkoutSessionEntity>

    @Query("SELECT * FROM Workout_Sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: String): WorkoutSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<WorkoutSessionEntity>)

    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Query("DELETE FROM Workout_Sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: String)

    // Sets
    @Query("SELECT * FROM Workout_Sets ORDER BY set_order ASC")
    fun observeAllSets(): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM Workout_Sets WHERE session_id = :sessionId ORDER BY set_order ASC")
    fun observeSetsForSession(sessionId: String): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM Workout_Sets WHERE session_id = :sessionId ORDER BY set_order ASC")
    suspend fun getSetsForSessionOnce(sessionId: String): List<WorkoutSetEntity>

    @Query("SELECT * FROM Workout_Sets ORDER BY set_order ASC")
    suspend fun getAllSetsOnce(): List<WorkoutSetEntity>

    @Query(
        """
        SELECT ws.* FROM Workout_Sets ws
        INNER JOIN Workout_Sessions s ON ws.session_id = s.id
        WHERE ws.exercise_id = :exerciseId
          AND s.end_time IS NOT NULL
          AND ws.is_completed = 1
        ORDER BY s.start_time DESC, ws.set_order ASC
        """
    )
    suspend fun getCompletedSetsForExerciseHistory(exerciseId: String): List<WorkoutSetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSet(set: WorkoutSetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<WorkoutSetEntity>)

    @Update
    suspend fun updateSet(set: WorkoutSetEntity)

    @Query("DELETE FROM Workout_Sets WHERE id = :setId OR parent_set_id = :setId")
    suspend fun deleteSetAndChildren(setId: String)

    @Query("DELETE FROM Workout_Sets WHERE session_id = :sessionId AND exercise_id = :exerciseId")
    suspend fun deleteExerciseFromSession(sessionId: String, exerciseId: String)

    @Transaction
    suspend fun replaceAllData(
        exercises: List<ExerciseEntity>,
        routines: List<RoutineEntity>,
        routineExercises: List<RoutineExerciseEntity>,
        sessions: List<WorkoutSessionEntity>,
        sets: List<WorkoutSetEntity>
    ) {
        clearAllSets()
        clearAllSessions()
        clearAllRoutineExercises()
        clearAllRoutines()
        clearAllExercises()
        insertExercises(exercises)
        insertRoutines(routines)
        insertRoutineExercises(routineExercises)
        insertSessions(sessions)
        insertSets(sets)
    }

    @Query("DELETE FROM Workout_Sets")
    suspend fun clearAllSets()

    @Query("DELETE FROM Workout_Sessions")
    suspend fun clearAllSessions()

    @Query("DELETE FROM Routine_Exercises")
    suspend fun clearAllRoutineExercises()

    @Query("DELETE FROM Routines")
    suspend fun clearAllRoutines()

    @Query("DELETE FROM Exercises")
    suspend fun clearAllExercises()
}
