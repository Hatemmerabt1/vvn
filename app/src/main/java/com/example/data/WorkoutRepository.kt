package com.example.data

import com.example.data.local.ExerciseEntity
import com.example.data.local.RoutineEntity
import com.example.data.local.RoutineExerciseEntity
import com.example.data.local.SeedData
import com.example.data.local.WorkoutDao
import com.example.data.local.WorkoutSessionEntity
import com.example.data.local.WorkoutSetEntity
import com.example.engine.WorkoutMathEngine
import com.example.model.ProgressionType
import com.example.model.SetType
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class WorkoutRepository(private val dao: WorkoutDao) {

    val exercises: Flow<List<ExerciseEntity>> = dao.observeExercises()
    val routines: Flow<List<RoutineEntity>> = dao.observeRoutines()
    val routineExercises: Flow<List<RoutineExerciseEntity>> = dao.observeAllRoutineExercises()
    val sessions: Flow<List<WorkoutSessionEntity>> = dao.observeSessions()
    val activeSession: Flow<WorkoutSessionEntity?> = dao.observeActiveSession()
    val allSets: Flow<List<WorkoutSetEntity>> = dao.observeAllSets()

    fun observeSessionSets(sessionId: String): Flow<List<WorkoutSetEntity>> =
        dao.observeSetsForSession(sessionId)

    suspend fun ensureSeeded() {
        if (dao.getExerciseCount() == 0) {
            dao.insertExercises(SeedData.exercises)
            dao.insertRoutines(SeedData.routines)
            dao.insertRoutineExercises(SeedData.routineExercises)
        }
    }

    suspend fun saveExercise(exercise: ExerciseEntity) {
        dao.insertExercise(exercise)
    }

    suspend fun deleteExercise(exerciseId: String) {
        dao.deleteExerciseById(exerciseId)
    }

    suspend fun saveRoutine(
        routineId: String?,
        title: String,
        items: List<RoutineExerciseDraft>
    ) {
        val existingRoutines = dao.getAllRoutinesOnce()
        val finalId = routineId ?: "rt_${UUID.randomUUID().toString().take(8)}"
        val orderIdx = existingRoutines.firstOrNull { it.id == finalId }?.orderIndex
            ?: existingRoutines.size

        val entity = RoutineEntity(
            id = finalId,
            title = title.trim().ifBlank { "Custom Routine" },
            orderIndex = orderIdx
        )

        val routineExerciseEntities = items.mapIndexed { idx, draft ->
            RoutineExerciseEntity(
                id = draft.id ?: "re_${UUID.randomUUID().toString().take(8)}",
                routineId = finalId,
                exerciseId = draft.exerciseId,
                orderIndex = idx,
                targetSets = draft.targetSets.coerceIn(1, 12),
                restSeconds = draft.restSeconds.coerceIn(15, 600),
                supersetGroupId = draft.supersetGroupId
            )
        }

        dao.replaceRoutineWithExercises(entity, routineExerciseEntities)
    }

    suspend fun deleteRoutine(routineId: String) {
        dao.deleteRoutineById(routineId)
    }

    suspend fun startSessionFromRoutine(routine: RoutineEntity): String {
        val sessionId = "ses_${UUID.randomUUID().toString().take(8)}"
        val now = System.currentTimeMillis()
        dao.insertSession(
            WorkoutSessionEntity(
                id = sessionId,
                routineId = routine.id,
                routineTitleSnapshot = routine.title,
                startTime = now,
                endTime = null,
                notes = ""
            )
        )

        val templateItems = dao.getRoutineExercisesOnce(routine.id)
        val exercisesById = dao.getAllExercisesOnce().associateBy { it.id }
        val generatedSets = mutableListOf<WorkoutSetEntity>()
        var orderCounter = 0

        for (item in templateItems) {
            val ex = exercisesById[item.exerciseId] ?: continue
            val lastSets = getLatestSessionSetsForExercise(ex.id)
            val advice = WorkoutMathEngine.evaluateProgression(ex, lastSets, item.targetSets)
            val defaultWeight = advice.suggestedWeightKg
                ?: lastSets.firstOrNull { it.setType != SetType.WARMUP }?.weight
                ?: 0.0
            val defaultReps = advice.suggestedTargetReps ?: ex.repRangeMin

            repeat(item.targetSets) { setIdx ->
                val prevForSlot = lastSets.filter { it.parentSetId == null && it.setType != SetType.WARMUP }
                    .getOrNull(setIdx)
                val slotWeight = if (advice.shouldIncreaseWeight) {
                    advice.suggestedWeightKg ?: defaultWeight
                } else {
                    prevForSlot?.weight ?: defaultWeight
                }
                val slotReps = if (advice.shouldIncreaseWeight) {
                    ex.repRangeMin
                } else {
                    prevForSlot?.reps ?: defaultReps
                }

                generatedSets.add(
                    WorkoutSetEntity(
                        id = "set_${UUID.randomUUID().toString().take(10)}",
                        sessionId = sessionId,
                        exerciseId = ex.id,
                        setOrder = orderCounter++,
                        setType = SetType.NORMAL,
                        parentSetId = null,
                        weight = slotWeight,
                        reps = slotReps,
                        rpe = null,
                        isCompleted = false,
                        effectiveVolumeScore = 0.0,
                        estimated1rm = 0.0
                    )
                )
            }
        }

        if (generatedSets.isNotEmpty()) {
            dao.insertSets(generatedSets)
        }
        return sessionId
    }

    suspend fun startEmptySession(title: String = "Freestyle Workout"): String {
        val sessionId = "ses_${UUID.randomUUID().toString().take(8)}"
        dao.insertSession(
            WorkoutSessionEntity(
                id = sessionId,
                routineId = null,
                routineTitleSnapshot = title,
                startTime = System.currentTimeMillis(),
                endTime = null,
                notes = ""
            )
        )
        return sessionId
    }

    suspend fun addExerciseToSession(sessionId: String, exerciseId: String) {
        val existingSets = dao.getSetsForSessionOnce(sessionId)
        val nextOrder = (existingSets.maxOfOrNull { it.setOrder } ?: -1) + 1
        val ex = dao.getAllExercisesOnce().firstOrNull { it.id == exerciseId } ?: return
        val lastSets = getLatestSessionSetsForExercise(exerciseId)
        val advice = WorkoutMathEngine.evaluateProgression(ex, lastSets, 3)
        val defaultWeight = advice.suggestedWeightKg
            ?: lastSets.firstOrNull { it.setType != SetType.WARMUP }?.weight
            ?: 0.0
        val defaultReps = advice.suggestedTargetReps ?: ex.repRangeMin

        val newSets = (0 until 3).map { idx ->
            WorkoutSetEntity(
                id = "set_${UUID.randomUUID().toString().take(10)}",
                sessionId = sessionId,
                exerciseId = exerciseId,
                setOrder = nextOrder + idx,
                setType = SetType.NORMAL,
                parentSetId = null,
                weight = defaultWeight,
                reps = defaultReps,
                rpe = null,
                isCompleted = false,
                effectiveVolumeScore = 0.0,
                estimated1rm = 0.0
            )
        }
        dao.insertSets(newSets)
    }

    suspend fun removeExerciseFromSession(sessionId: String, exerciseId: String) {
        dao.deleteExerciseFromSession(sessionId, exerciseId)
    }

    suspend fun addSet(
        sessionId: String,
        exerciseId: String,
        setType: SetType,
        parentSetId: String? = null
    ) {
        val sessionSets = dao.getSetsForSessionOnce(sessionId)
        val exerciseSets = sessionSets.filter { it.exerciseId == exerciseId }
        val baseSet = if (parentSetId != null) {
            exerciseSets.firstOrNull { it.id == parentSetId }
        } else {
            exerciseSets.lastOrNull()
        }

        val suggestedWeight = when {
            setType == SetType.DROP_SET && parentSetId != null && baseSet != null ->
                WorkoutMathEngine.roundToTwoDecimals((baseSet.weight * 0.8).coerceAtLeast(0.0))
            baseSet != null -> baseSet.weight
            else -> 0.0
        }
        val suggestedReps = when {
            setType == SetType.MYO_REP && parentSetId != null -> 4
            baseSet != null -> baseSet.reps
            else -> 8
        }

        // Compute insertion order: right after parent + its existing children if child set, else at end of exercise
        val insertOrder = if (parentSetId != null) {
            val siblings = exerciseSets.filter { it.id == parentSetId || it.parentSetId == parentSetId }
            (siblings.maxOfOrNull { it.setOrder } ?: (exerciseSets.maxOfOrNull { it.setOrder } ?: 0)) + 1
        } else {
            (exerciseSets.maxOfOrNull { it.setOrder } ?: (sessionSets.maxOfOrNull { it.setOrder } ?: -1)) + 1
        }

        // Shift subsequent sets in the session to preserve crisp ordering
        val toShift = sessionSets.filter { it.setOrder >= insertOrder }.map {
            it.copy(setOrder = it.setOrder + 1)
        }
        if (toShift.isNotEmpty()) {
            dao.insertSets(toShift)
        }

        // If adding a child Drop Set or Myo-Rep, convert parent type if parent was NORMAL so UI groups clearly
        if (parentSetId != null && baseSet != null && baseSet.parentSetId == null && baseSet.setType == SetType.NORMAL) {
            val updatedParent = recalcSetMetrics(baseSet.copy(setType = setType))
            dao.updateSet(updatedParent)
        }

        dao.insertSet(
            WorkoutSetEntity(
                id = "set_${UUID.randomUUID().toString().take(10)}",
                sessionId = sessionId,
                exerciseId = exerciseId,
                setOrder = insertOrder,
                setType = setType,
                parentSetId = parentSetId,
                weight = suggestedWeight,
                reps = suggestedReps,
                rpe = null,
                isCompleted = false,
                effectiveVolumeScore = 0.0,
                estimated1rm = 0.0
            )
        )
    }

    suspend fun updateSet(updated: WorkoutSetEntity) {
        dao.updateSet(recalcSetMetrics(updated))
    }

    suspend fun deleteSet(setId: String) {
        dao.deleteSetAndChildren(setId)
    }

    suspend fun updateSessionMeta(sessionId: String, notes: String, bodyWeight: Double?) {
        val current = dao.getSessionById(sessionId) ?: return
        dao.updateSession(current.copy(notes = notes, bodyWeight = bodyWeight))
    }

    suspend fun finishSession(sessionId: String) {
        val current = dao.getSessionById(sessionId) ?: return
        dao.updateSession(current.copy(endTime = System.currentTimeMillis()))
    }

    suspend fun discardSession(sessionId: String) {
        dao.deleteSessionById(sessionId)
    }

    suspend fun getLatestSessionSetsForExercise(exerciseId: String): List<WorkoutSetEntity> {
        val history = dao.getCompletedSetsForExerciseHistory(exerciseId)
        val latestSessionId = history.firstOrNull()?.sessionId ?: return emptyList()
        return history.filter { it.sessionId == latestSessionId }
    }

    suspend fun exportBackupJson(): String {
        val payload = FullBackupPayload(
            exercises = dao.getAllExercisesOnce(),
            routines = dao.getAllRoutinesOnce(),
            routineExercises = dao.getAllRoutineExercisesOnce(),
            sessions = dao.getAllSessionsOnce(),
            sets = dao.getAllSetsOnce()
        )
        return BackupSerializer.toJsonString(payload)
    }

    suspend fun importBackupJson(jsonText: String): ImportSummary {
        val payload = BackupSerializer.fromJsonString(jsonText)
        dao.replaceAllData(
            exercises = payload.exercises,
            routines = payload.routines,
            routineExercises = payload.routineExercises,
            sessions = payload.sessions,
            sets = payload.sets
        )
        return ImportSummary(
            exercisesCount = payload.exercises.size,
            routinesCount = payload.routines.size,
            sessionsCount = payload.sessions.size,
            setsCount = payload.sets.size
        )
    }

    suspend fun exportLogsCsv(): String {
        val sessions = dao.getAllSessionsOnce().filter { it.endTime != null }
        val sets = dao.getAllSetsOnce().filter { it.isCompleted }
        val exercises = dao.getAllExercisesOnce().associateBy { it.id }
        return BackupSerializer.toCsvString(sessions, sets, exercises)
    }

    suspend fun importLogsCsv(csvText: String): ImportSummary {
        val existing = dao.getAllExercisesOnce()
        val parsed = BackupSerializer.importFromCsv(csvText, existing)
        if (parsed.createdExercises.isNotEmpty()) {
            dao.insertExercises(parsed.createdExercises)
        }
        if (parsed.importedSessions.isNotEmpty()) {
            dao.insertSessions(parsed.importedSessions)
        }
        if (parsed.importedSets.isNotEmpty()) {
            dao.insertSets(parsed.importedSets)
        }
        return ImportSummary(
            exercisesCount = parsed.createdExercises.size,
            routinesCount = 0,
            sessionsCount = parsed.importedSessions.size,
            setsCount = parsed.importedSets.size
        )
    }

    private fun recalcSetMetrics(set: WorkoutSetEntity): WorkoutSetEntity {
        val isChild = set.parentSetId != null
        val effVol = if (set.isCompleted) {
            WorkoutMathEngine.calculateEffectiveVolumeScore(set.setType, isChild)
        } else {
            0.0
        }
        val est1rm = if (set.isCompleted) {
            WorkoutMathEngine.calculateEstimated1RM(set.weight, set.reps, set.setType, isChild)
        } else {
            0.0
        }
        return set.copy(
            effectiveVolumeScore = effVol,
            estimated1rm = est1rm
        )
    }

    data class RoutineExerciseDraft(
        val id: String? = null,
        val exerciseId: String,
        val targetSets: Int,
        val restSeconds: Int,
        val supersetGroupId: String? = null
    )

    data class ImportSummary(
        val exercisesCount: Int,
        val routinesCount: Int,
        val sessionsCount: Int,
        val setsCount: Int
    )
}
