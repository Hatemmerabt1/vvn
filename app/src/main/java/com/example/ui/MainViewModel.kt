package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WorkoutRepository
import com.example.data.local.AppDatabase
import com.example.data.local.ExerciseEntity
import com.example.data.local.RoutineEntity
import com.example.data.local.RoutineExerciseEntity
import com.example.data.local.WorkoutSessionEntity
import com.example.data.local.WorkoutSetEntity
import com.example.engine.WorkoutMathEngine
import com.example.model.AppThemeMode
import com.example.model.MuscleVolumeSummary
import com.example.model.ProgressionAdvice
import com.example.model.SetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class RestTimerState(
    val isActive: Boolean = false,
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 90,
    val label: String = "Rest",
    val justFinished: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("strength_log_prefs", Context.MODE_PRIVATE)
    private val dao = AppDatabase.getInstance(application).workoutDao()
    private val repository = WorkoutRepository(dao)

    private val _themeMode = MutableStateFlow(
        AppThemeMode.entries.firstOrNull { it.name == prefs.getString("theme_mode", AppThemeMode.DARK.name) }
            ?: AppThemeMode.DARK
    )
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    val exercises: StateFlow<List<ExerciseEntity>> = repository.exercises
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val routines: StateFlow<List<RoutineEntity>> = repository.routines
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val routineExercises: StateFlow<List<RoutineExerciseEntity>> = repository.routineExercises
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<WorkoutSessionEntity>> = repository.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSession: StateFlow<WorkoutSessionEntity?> = repository.activeSession
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allSets: StateFlow<List<WorkoutSetEntity>> = repository.allSets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSessionSets: StateFlow<List<WorkoutSetEntity>> = activeSession
        .flatMapLatest { session ->
            if (session == null) flowOf(emptyList()) else repository.observeSessionSets(session.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val muscleSummaries: StateFlow<List<MuscleVolumeSummary>> = combine(
        exercises,
        sessions,
        allSets
    ) { exList, sessionList, setList ->
        val exMap = exList.associateBy { it.id }
        val completedSessions = sessionList.filter { it.endTime != null }.associateBy { it.id }
        val timed = setList.mapNotNull { ws ->
            val ses = completedSessions[ws.sessionId] ?: return@mapNotNull null
            WorkoutMathEngine.TimedWorkoutSet(ws, ses.endTime ?: ses.startTime)
        }
        WorkoutMathEngine.calculateWeeklyMuscleSummaries(exMap, timed)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _elapsedSeconds = MutableStateFlow(0L)
    val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

    private val _restTimer = MutableStateFlow(RestTimerState())
    val restTimer: StateFlow<RestTimerState> = _restTimer.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _openWorkoutEvent = MutableStateFlow(false)
    val openWorkoutEvent: StateFlow<Boolean> = _openWorkoutEvent.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        startTickerLoops()
    }

    private fun startTickerLoops() {
        viewModelScope.launch {
            while (true) {
                val active = activeSession.value
                _elapsedSeconds.value = if (active != null) {
                    ((System.currentTimeMillis() - active.startTime) / 1000L).coerceAtLeast(0L)
                } else {
                    0L
                }

                val timer = _restTimer.value
                if (timer.isActive && timer.remainingSeconds > 0) {
                    val next = timer.remainingSeconds - 1
                    if (next == 0) {
                        _restTimer.value = timer.copy(
                            isActive = false,
                            remainingSeconds = 0,
                            justFinished = true
                        )
                        triggerTimerHaptic()
                    } else {
                        _restTimer.value = timer.copy(remainingSeconds = next)
                    }
                }
                delay(1000L)
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString("theme_mode", mode.name).apply()
    }

    fun consumeOpenWorkoutEvent() {
        _openWorkoutEvent.value = false
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun startWorkoutFromRoutine(routine: RoutineEntity) {
        viewModelScope.launch {
            if (activeSession.value != null) {
                _openWorkoutEvent.value = true
                return@launch
            }
            repository.startSessionFromRoutine(routine)
            _openWorkoutEvent.value = true
        }
    }

    fun startEmptyWorkout() {
        viewModelScope.launch {
            if (activeSession.value != null) {
                _openWorkoutEvent.value = true
                return@launch
            }
            repository.startEmptySession()
            _openWorkoutEvent.value = true
        }
    }

    fun finishActiveWorkout(onFinished: () -> Unit) {
        val session = activeSession.value ?: return
        viewModelScope.launch {
            repository.finishSession(session.id)
            _restTimer.value = RestTimerState()
            onFinished()
        }
    }

    fun discardActiveWorkout(onDiscarded: () -> Unit) {
        val session = activeSession.value ?: return
        viewModelScope.launch {
            repository.discardSession(session.id)
            _restTimer.value = RestTimerState()
            onDiscarded()
        }
    }

    fun updateActiveSessionMeta(notes: String, bodyWeight: Double?) {
        val session = activeSession.value ?: return
        viewModelScope.launch {
            repository.updateSessionMeta(session.id, notes, bodyWeight)
        }
    }

    fun addExerciseToActiveSession(exerciseId: String) {
        val session = activeSession.value ?: return
        viewModelScope.launch {
            repository.addExerciseToSession(session.id, exerciseId)
        }
    }

    fun removeExerciseFromActiveSession(exerciseId: String) {
        val session = activeSession.value ?: return
        viewModelScope.launch {
            repository.removeExerciseFromSession(session.id, exerciseId)
        }
    }

    fun addSet(exerciseId: String, setType: SetType, parentSetId: String? = null) {
        val session = activeSession.value ?: return
        viewModelScope.launch {
            repository.addSet(session.id, exerciseId, setType, parentSetId)
        }
    }

    fun updateSet(set: WorkoutSetEntity, triggerRestOnComplete: Boolean = false, defaultRestSeconds: Int = 90) {
        viewModelScope.launch {
            repository.updateSet(set)
            if (triggerRestOnComplete && set.isCompleted && set.setType != SetType.WARMUP) {
                val restSecs = when {
                    set.setType == SetType.MYO_REP -> 12
                    set.setType == SetType.DROP_SET && set.parentSetId != null -> 15
                    else -> defaultRestSeconds
                }
                val label = if (set.setType == SetType.MYO_REP) "Myo-Rep Mini Rest" else "Rest Timer"
                startRestTimer(restSecs, label)
            }
        }
    }

    fun deleteSet(setId: String) {
        viewModelScope.launch {
            repository.deleteSet(setId)
        }
    }

    fun startRestTimer(seconds: Int, label: String = "Rest Timer") {
        val clamped = seconds.coerceIn(5, 600)
        _restTimer.value = RestTimerState(
            isActive = true,
            remainingSeconds = clamped,
            totalSeconds = clamped,
            label = label,
            justFinished = false
        )
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        _restTimer.update { current ->
            val updatedRemaining = (current.remainingSeconds + deltaSeconds).coerceIn(5, 600)
            val updatedTotal = maxOf(current.totalSeconds, updatedRemaining)
            current.copy(
                isActive = true,
                remainingSeconds = updatedRemaining,
                totalSeconds = updatedTotal,
                justFinished = false
            )
        }
    }

    fun skipRestTimer() {
        _restTimer.value = RestTimerState()
    }

    fun saveExercise(exercise: ExerciseEntity) {
        viewModelScope.launch {
            repository.saveExercise(exercise)
            _statusMessage.value = "Saved ${exercise.name}"
        }
    }

    fun deleteExercise(exerciseId: String) {
        viewModelScope.launch {
            repository.deleteExercise(exerciseId)
        }
    }

    fun saveRoutine(
        routineId: String?,
        title: String,
        items: List<WorkoutRepository.RoutineExerciseDraft>
    ) {
        viewModelScope.launch {
            repository.saveRoutine(routineId, title, items)
            _statusMessage.value = "Saved routine \"$title\""
        }
    }

    fun deleteRoutine(routineId: String) {
        viewModelScope.launch {
            repository.deleteRoutine(routineId)
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            repository.discardSession(sessionId)
        }
    }

    suspend fun getProgressionAdviceForExercise(exercise: ExerciseEntity, targetSets: Int): ProgressionAdvice {
        val lastSets = repository.getLatestSessionSetsForExercise(exercise.id)
        return WorkoutMathEngine.evaluateProgression(exercise, lastSets, targetSets)
    }

    fun getPreviousSetsForExercise(exerciseId: String): List<WorkoutSetEntity> {
        val completedSessions = sessions.value.filter { it.endTime != null }.sortedByDescending { it.startTime }
        val all = allSets.value
        for (ses in completedSessions) {
            val matching = all.filter { it.sessionId == ses.id && it.exerciseId == exerciseId && it.isCompleted }
            if (matching.isNotEmpty()) {
                return matching.sortedBy { it.setOrder }
            }
        }
        return emptyList()
    }

    fun exportJsonToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = withContext(Dispatchers.IO) { repository.exportBackupJson() }
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open destination file")
                }
            }.onSuccess {
                _statusMessage.value = "Full JSON backup exported."
            }.onFailure { err ->
                _statusMessage.value = "JSON export failed: ${err.localizedMessage}"
            }
        }
    }

    fun importJsonFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val content = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader().readText()
                    } ?: error("Cannot read selected file")
                }
                withContext(Dispatchers.IO) { repository.importBackupJson(content) }
            }.onSuccess { summary ->
                _statusMessage.value = "Restored ${summary.exercisesCount} exercises, ${summary.routinesCount} routines, ${summary.sessionsCount} sessions."
            }.onFailure { err ->
                _statusMessage.value = "JSON import failed: ${err.localizedMessage}"
            }
        }
    }

    fun exportCsvToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val csv = withContext(Dispatchers.IO) { repository.exportLogsCsv() }
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open destination file")
                }
            }.onSuccess {
                _statusMessage.value = "Workout logs CSV exported."
            }.onFailure { err ->
                _statusMessage.value = "CSV export failed: ${err.localizedMessage}"
            }
        }
    }

    fun importCsvFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val content = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader().readText()
                    } ?: error("Cannot read selected CSV")
                }
                withContext(Dispatchers.IO) { repository.importLogsCsv(content) }
            }.onSuccess { summary ->
                _statusMessage.value = "Imported ${summary.sessionsCount} sessions and ${summary.setsCount} sets from CSV."
            }.onFailure { err ->
                _statusMessage.value = "CSV import failed: ${err.localizedMessage}"
            }
        }
    }

    private fun triggerTimerHaptic() {
        runCatching {
            val ctx = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                mgr.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 180, 90, 180), -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(250)
            }
        }
    }
}
