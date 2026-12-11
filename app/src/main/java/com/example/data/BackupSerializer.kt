package com.example.data

import com.example.data.local.ExerciseEntity
import com.example.data.local.RoutineEntity
import com.example.data.local.RoutineExerciseEntity
import com.example.data.local.WorkoutSessionEntity
import com.example.data.local.WorkoutSetEntity
import com.example.engine.WorkoutMathEngine
import com.example.model.ProgressionType
import com.example.model.SetType
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class FullBackupPayload(
    val exercises: List<ExerciseEntity>,
    val routines: List<RoutineEntity>,
    val routineExercises: List<RoutineExerciseEntity>,
    val sessions: List<WorkoutSessionEntity>,
    val sets: List<WorkoutSetEntity>
)

data class CsvImportResult(
    val importedSessions: List<WorkoutSessionEntity>,
    val importedSets: List<WorkoutSetEntity>,
    val createdExercises: List<ExerciseEntity>
)

object BackupSerializer {

    private const val BACKUP_FORMAT_VERSION = 1

    fun toJsonString(payload: FullBackupPayload): String {
        val root = JSONObject().apply {
            put("format_version", BACKUP_FORMAT_VERSION)
            put("exported_at", System.currentTimeMillis())

            put("exercises", JSONArray().apply {
                payload.exercises.forEach { ex ->
                    put(JSONObject().apply {
                        put("id", ex.id)
                        put("name", ex.name)
                        put("primary_muscle", ex.primaryMuscle)
                        put("secondary_muscles", JSONArray(ex.secondaryMuscles))
                        put("equipment", ex.equipment)
                        put("progression_type", ex.progressionType.code)
                        put("rep_range_min", ex.repRangeMin)
                        put("rep_range_max", ex.repRangeMax)
                        put("weight_increment", ex.weightIncrement)
                        put("notes", ex.notes)
                    })
                }
            })

            put("routines", JSONArray().apply {
                payload.routines.forEach { rt ->
                    put(JSONObject().apply {
                        put("id", rt.id)
                        put("title", rt.title)
                        put("order_index", rt.orderIndex)
                    })
                }
            })

            put("routine_exercises", JSONArray().apply {
                payload.routineExercises.forEach { re ->
                    put(JSONObject().apply {
                        put("id", re.id)
                        put("routine_id", re.routineId)
                        put("exercise_id", re.exerciseId)
                        put("order_index", re.orderIndex)
                        put("target_sets", re.targetSets)
                        put("rest_seconds", re.restSeconds)
                        put("superset_group_id", re.supersetGroupId ?: JSONObject.NULL)
                    })
                }
            })

            put("workout_sessions", JSONArray().apply {
                payload.sessions.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("routine_id", s.routineId ?: JSONObject.NULL)
                        put("routine_title_snapshot", s.routineTitleSnapshot)
                        put("start_time", s.startTime)
                        put("end_time", s.endTime ?: JSONObject.NULL)
                        put("body_weight", s.bodyWeight ?: JSONObject.NULL)
                        put("notes", s.notes)
                    })
                }
            })

            put("workout_sets", JSONArray().apply {
                payload.sets.forEach { ws ->
                    put(JSONObject().apply {
                        put("id", ws.id)
                        put("session_id", ws.sessionId)
                        put("exercise_id", ws.exerciseId)
                        put("set_order", ws.setOrder)
                        put("set_type", ws.setType.code)
                        put("parent_set_id", ws.parentSetId ?: JSONObject.NULL)
                        put("weight", ws.weight)
                        put("reps", ws.reps)
                        put("rpe", ws.rpe ?: JSONObject.NULL)
                        put("is_completed", ws.isCompleted)
                        put("effective_volume_score", ws.effectiveVolumeScore)
                        put("estimated_1rm", ws.estimated1rm)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun fromJsonString(jsonText: String): FullBackupPayload {
        val root = JSONObject(jsonText)

        val exercises = buildList {
            val arr = root.optJSONArray("exercises") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val secArr = obj.optJSONArray("secondary_muscles") ?: JSONArray()
                val secList = buildList {
                    for (j in 0 until secArr.length()) {
                        add(secArr.getString(j))
                    }
                }
                add(
                    ExerciseEntity(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        primaryMuscle = obj.getString("primary_muscle"),
                        secondaryMuscles = secList,
                        equipment = obj.optString("equipment", "Barbell"),
                        progressionType = ProgressionType.fromCode(obj.optString("progression_type", "DOUBLE")),
                        repRangeMin = obj.optInt("rep_range_min", 8),
                        repRangeMax = obj.optInt("rep_range_max", 12),
                        weightIncrement = obj.optDouble("weight_increment", 2.5),
                        notes = obj.optString("notes", "")
                    )
                )
            }
        }

        val routines = buildList {
            val arr = root.optJSONArray("routines") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    RoutineEntity(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        orderIndex = obj.optInt("order_index", i)
                    )
                )
            }
        }

        val routineExercises = buildList {
            val arr = root.optJSONArray("routine_exercises") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    RoutineExerciseEntity(
                        id = obj.getString("id"),
                        routineId = obj.getString("routine_id"),
                        exerciseId = obj.getString("exercise_id"),
                        orderIndex = obj.optInt("order_index", i),
                        targetSets = obj.optInt("target_sets", 3),
                        restSeconds = obj.optInt("rest_seconds", 120),
                        supersetGroupId = obj.optNullableString("superset_group_id")
                    )
                )
            }
        }

        val sessions = buildList {
            val arr = root.optJSONArray("workout_sessions") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    WorkoutSessionEntity(
                        id = obj.getString("id"),
                        routineId = obj.optNullableString("routine_id"),
                        routineTitleSnapshot = obj.optString("routine_title_snapshot", "Workout"),
                        startTime = obj.getLong("start_time"),
                        endTime = if (obj.isNull("end_time")) null else obj.getLong("end_time"),
                        bodyWeight = if (obj.isNull("body_weight")) null else obj.getDouble("body_weight"),
                        notes = obj.optString("notes", "")
                    )
                )
            }
        }

        val sets = buildList {
            val arr = root.optJSONArray("workout_sets") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val setType = SetType.fromCode(obj.optString("set_type", "NORMAL"))
                val parentId = obj.optNullableString("parent_set_id")
                val weight = obj.optDouble("weight", 0.0)
                val reps = obj.optInt("reps", 0)
                val isCompleted = obj.optBoolean("is_completed", true)
                val isChild = parentId != null
                val effVol = if (isCompleted) {
                    WorkoutMathEngine.calculateEffectiveVolumeScore(setType, isChild)
                } else {
                    0.0
                }
                val est1rm = if (isCompleted) {
                    WorkoutMathEngine.calculateEstimated1RM(weight, reps, setType, isChild)
                } else {
                    0.0
                }
                add(
                    WorkoutSetEntity(
                        id = obj.getString("id"),
                        sessionId = obj.getString("session_id"),
                        exerciseId = obj.getString("exercise_id"),
                        setOrder = obj.optInt("set_order", i),
                        setType = setType,
                        parentSetId = parentId,
                        weight = weight,
                        reps = reps,
                        rpe = if (obj.isNull("rpe")) null else obj.getDouble("rpe"),
                        isCompleted = isCompleted,
                        effectiveVolumeScore = obj.optDouble("effective_volume_score", effVol),
                        estimated1rm = obj.optDouble("estimated_1rm", est1rm)
                    )
                )
            }
        }

        return FullBackupPayload(
            exercises = exercises,
            routines = routines,
            routineExercises = routineExercises,
            sessions = sessions,
            sets = sets
        )
    }

    fun toCsvString(
        sessions: List<WorkoutSessionEntity>,
        sets: List<WorkoutSetEntity>,
        exercises: Map<String, ExerciseEntity>
    ): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val sessionById = sessions.associateBy { it.id }
        val sb = StringBuilder()
        sb.appendLine("session_id,date,workout_title,exercise_name,primary_muscle,set_order,set_type,parent_set_id,weight_kg,reps,rpe,effective_volume_score,estimated_1rm,session_notes")

        val orderedSets = sets.sortedWith(
            compareByDescending<WorkoutSetEntity> { sessionById[it.sessionId]?.startTime ?: 0L }
                .thenBy { it.setOrder }
        )

        for (ws in orderedSets) {
            val session = sessionById[ws.sessionId] ?: continue
            val ex = exercises[ws.exerciseId]
            val dateStr = dateFormat.format(Date(session.startTime))
            val row = listOf(
                session.id,
                dateStr,
                session.routineTitleSnapshot.ifBlank { "Workout" },
                ex?.name ?: ws.exerciseId,
                ex?.primaryMuscle ?: "Other",
                ws.setOrder.toString(),
                ws.setType.code,
                ws.parentSetId ?: "",
                WorkoutMathEngine.formatKg(ws.weight),
                ws.reps.toString(),
                ws.rpe?.toString() ?: "",
                ws.effectiveVolumeScore.toString(),
                ws.estimated1rm.toString(),
                session.notes
            ).joinToString(",") { escapeCsv(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    fun importFromCsv(
        csvText: String,
        existingExercises: List<ExerciseEntity>
    ): CsvImportResult {
        val lines = csvText.lines().filter { it.isNotBlank() }
        if (lines.size < 2) {
            return CsvImportResult(emptyList(), emptyList(), emptyList())
        }

        val headers = parseCsvLine(lines.first()).map { it.trim().lowercase(Locale.US) }
        fun col(name: String): Int = headers.indexOf(name)

        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val existingByName = existingExercises.associateBy { it.name.lowercase(Locale.US) }.toMutableMap()
        val createdExercises = mutableListOf<ExerciseEntity>()
        val sessionsMap = linkedMapOf<String, WorkoutSessionEntity>()
        val setsList = mutableListOf<WorkoutSetEntity>()

        for (i in 1 until lines.size) {
            val fields = parseCsvLine(lines[i])
            fun get(name: String, default: String = ""): String {
                val idx = col(name)
                return if (idx in fields.indices) fields[idx].trim() else default
            }

            val rawSessionId = get("session_id").ifBlank { "csv_${get("date")}_${get("workout_title")}" }
            val dateStr = get("date")
            val parsedTime = runCatching { dateFormat.parse(dateStr)?.time }.getOrNull() ?: System.currentTimeMillis()
            val title = get("workout_title", "Imported Workout").ifBlank { "Imported Workout" }
            val notes = get("session_notes")

            if (!sessionsMap.containsKey(rawSessionId)) {
                sessionsMap[rawSessionId] = WorkoutSessionEntity(
                    id = rawSessionId,
                    routineId = null,
                    routineTitleSnapshot = title,
                    startTime = parsedTime,
                    endTime = parsedTime + 45 * 60 * 1000L,
                    notes = notes
                )
            }

            val exName = get("exercise_name", "Custom Exercise").ifBlank { "Custom Exercise" }
            val primaryMuscle = get("primary_muscle", "Chest").ifBlank { "Chest" }
            val exercise = existingByName[exName.lowercase(Locale.US)] ?: ExerciseEntity(
                id = "ex_csv_${UUID.randomUUID().toString().take(8)}",
                name = exName,
                primaryMuscle = primaryMuscle,
                secondaryMuscles = emptyList(),
                equipment = "Barbell",
                progressionType = ProgressionType.DOUBLE,
                repRangeMin = 8,
                repRangeMax = 12,
                weightIncrement = 2.5
            ).also {
                existingByName[exName.lowercase(Locale.US)] = it
                createdExercises.add(it)
            }

            val setOrder = get("set_order").toIntOrNull() ?: i
            val setType = SetType.fromCode(get("set_type", "NORMAL"))
            val parentId = get("parent_set_id").ifBlank { null }
            val weight = get("weight_kg").toDoubleOrNull() ?: 0.0
            val reps = get("reps").toIntOrNull() ?: 0
            val rpe = get("rpe").toDoubleOrNull()
            val isChild = parentId != null

            setsList.add(
                WorkoutSetEntity(
                    id = "set_csv_${UUID.randomUUID().toString().take(10)}",
                    sessionId = rawSessionId,
                    exerciseId = exercise.id,
                    setOrder = setOrder,
                    setType = setType,
                    parentSetId = parentId,
                    weight = weight,
                    reps = reps,
                    rpe = rpe,
                    isCompleted = true,
                    effectiveVolumeScore = WorkoutMathEngine.calculateEffectiveVolumeScore(setType, isChild),
                    estimated1rm = WorkoutMathEngine.calculateEstimated1RM(weight, reps, setType, isChild)
                )
            )
        }

        return CsvImportResult(
            importedSessions = sessionsMap.values.toList(),
            importedSets = setsList,
            createdExercises = createdExercises
        )
    }

    private fun escapeCsv(value: String): String {
        return if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString())
        return result
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (isNull(key) || !has(key)) return null
        val s = optString(key, "")
        return s.ifBlank { null }
    }
}
