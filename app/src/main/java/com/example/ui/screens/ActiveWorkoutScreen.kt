package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.ExerciseEntity
import com.example.data.local.RoutineExerciseEntity
import com.example.data.local.WorkoutSessionEntity
import com.example.data.local.WorkoutSetEntity
import com.example.engine.WorkoutMathEngine
import com.example.model.SetType
import com.example.ui.RestTimerState
import com.example.ui.components.PlateCalculatorSheet
import com.example.ui.components.ProgressionBadge
import com.example.ui.components.SetTypeBadge
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalStrengthColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveWorkoutScreen(
    session: WorkoutSessionEntity?,
    sessionSets: List<WorkoutSetEntity>,
    exercises: List<ExerciseEntity>,
    routineExercises: List<RoutineExerciseEntity>,
    elapsedSeconds: Long,
    restTimer: RestTimerState,
    getPreviousSets: (String) -> List<WorkoutSetEntity>,
    onBackMinimize: () -> Unit,
    onFinishWorkout: () -> Unit,
    onDiscardWorkout: () -> Unit,
    onUpdateSessionMeta: (String, Double?) -> Unit,
    onAddExercise: (String) -> Unit,
    onRemoveExercise: (String) -> Unit,
    onAddSet: (String, SetType, String?) -> Unit,
    onUpdateSet: (WorkoutSetEntity, Boolean, Int) -> Unit,
    onDeleteSet: (String) -> Unit,
    onStartRest: (Int, String) -> Unit,
    onAdjustRest: (Int) -> Unit,
    onSkipRest: () -> Unit
) {
    BackHandler { onBackMinimize() }

    if (session == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("No active workout session", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onBackMinimize) { Text("Back to Workouts") }
            }
        }
        return
    }

    val exercisesById = remember(exercises) { exercises.associateBy { it.id } }
    val routineRestMap = remember(routineExercises, session.routineId) {
        routineExercises
            .filter { it.routineId == session.routineId }
            .associate { it.exerciseId to it.restSeconds }
    }

    val exerciseOrder = remember(sessionSets) {
        sessionSets.sortedBy { it.setOrder }.map { it.exerciseId }.distinct()
    }

    var showPlateCalc by remember { mutableStateOf(false) }
    var plateCalcDefaultWeight by remember { mutableStateOf(60.0) }
    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }

    val totalEffectiveVolume = remember(sessionSets) {
        sessionSets.filter { it.isCompleted }.sumOf { it.effectiveVolumeScore }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBackMinimize,
                        modifier = Modifier.testTag("workout_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Minimize workout")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = session.routineTitleSnapshot.ifBlank { "Workout" },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatDuration(elapsedSeconds),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "• ${WorkoutMathEngine.formatKg(totalEffectiveVolume)} eff. sets",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            plateCalcDefaultWeight = sessionSets.lastOrNull { it.weight > 0 }?.weight ?: 60.0
                            showPlateCalc = true
                        },
                        modifier = Modifier.testTag("plate_calculator_button")
                    ) {
                        Icon(Icons.Filled.Calculate, contentDescription = "Plate Calculator")
                    }
                    Button(
                        onClick = { showFinishDialog = true },
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("finish_workout_button"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Finish", fontWeight = FontWeight.Bold)
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                // Rest Timer Banner
                RestTimerBanner(
                    restTimer = restTimer,
                    onStartQuick = { secs -> onStartRest(secs, "Rest Timer") },
                    onAdjust = onAdjustRest,
                    onSkip = onSkipRest
                )

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (exerciseOrder.isEmpty()) {
                        item {
                            EmptyCardPlaceholder(
                                title = "Empty workout ready",
                                subtitle = "Tap + Add Exercise below to begin logging sets."
                            )
                        }
                    }

                    items(exerciseOrder, key = { it }) { exerciseId ->
                        val exercise = exercisesById[exerciseId]
                        val setsForExercise = sessionSets
                            .filter { it.exerciseId == exerciseId }
                            .sortedBy { it.setOrder }
                        val prevSets = remember(exerciseId) { getPreviousSets(exerciseId) }
                        val defaultRest = routineRestMap[exerciseId] ?: 120

                        if (exercise != null) {
                            ActiveExerciseCard(
                                exercise = exercise,
                                sets = setsForExercise,
                                previousSets = prevSets,
                                defaultRestSeconds = defaultRest,
                                onAddSet = { setType, parentId ->
                                    onAddSet(exercise.id, setType, parentId)
                                },
                                onUpdateSet = { updated, completedNow ->
                                    onUpdateSet(updated, completedNow, defaultRest)
                                },
                                onDeleteSet = onDeleteSet,
                                onRemoveExercise = { onRemoveExercise(exercise.id) },
                                onOpenPlateCalc = { w ->
                                    plateCalcDefaultWeight = w.coerceAtLeast(20.0)
                                    showPlateCalc = true
                                }
                            )
                        }
                    }

                    item {
                        FilledTonalButton(
                            onClick = { showAddExerciseDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("workout_add_exercise_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Exercise", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }

    if (showPlateCalc) {
        PlateCalculatorSheet(
            initialWeightKg = plateCalcDefaultWeight,
            onDismiss = { showPlateCalc = false }
        )
    }

    if (showAddExerciseDialog) {
        AlertDialog(
            onDismissRequest = { showAddExerciseDialog = false },
            title = { Text("Add Exercise to Workout") },
            text = {
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(exercises, key = { it.id }) { ex ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onAddExercise(ex.id)
                                    showAddExerciseDialog = false
                                },
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(ex.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${ex.primaryMuscle} • ${ex.equipment}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddExerciseDialog = false }) { Text("Close") }
            }
        )
    }

    if (showFinishDialog) {
        FinishWorkoutDialog(
            initialNotes = session.notes,
            initialBodyWeight = session.bodyWeight,
            completedSetsCount = sessionSets.count { it.isCompleted },
            effectiveSets = totalEffectiveVolume,
            onDismiss = { showFinishDialog = false },
            onSaveAndFinish = { notes, bw ->
                onUpdateSessionMeta(notes, bw)
                showFinishDialog = false
                onFinishWorkout()
            },
            onDiscard = {
                showFinishDialog = false
                onDiscardWorkout()
            }
        )
    }
}

@Composable
private fun RestTimerBanner(
    restTimer: RestTimerState,
    onStartQuick: (Int) -> Unit,
    onAdjust: (Int) -> Unit,
    onSkip: () -> Unit
) {
    val strengthColors = LocalStrengthColors.current
    Surface(
        color = when {
            restTimer.justFinished -> strengthColors.readyContainer
            restTimer.isActive -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rest_timer_banner")
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            if (restTimer.isActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = restTimer.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatDuration(restTimer.remainingSeconds.toLong()),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { onAdjust(-15) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("rest_minus_15")
                        ) { Text("-15s") }
                        OutlinedButton(
                            onClick = { onAdjust(15) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("rest_plus_15")
                        ) { Text("+15s") }
                        FilledTonalButton(
                            onClick = onSkip,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("rest_skip_button")
                        ) { Text("Skip") }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                val progress = if (restTimer.totalSeconds > 0) {
                    restTimer.remainingSeconds.toFloat() / restTimer.totalSeconds.toFloat()
                } else 0f
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (restTimer.justFinished) "Rest complete — next set!" else "Quick Rest",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (restTimer.justFinished) strengthColors.ready else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(15 to "15s Myo", 60 to "60s", 90 to "90s", 120 to "2m").forEach { (secs, lbl) ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onStartQuick(secs) },
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = lbl,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveExerciseCard(
    exercise: ExerciseEntity,
    sets: List<WorkoutSetEntity>,
    previousSets: List<WorkoutSetEntity>,
    defaultRestSeconds: Int,
    onAddSet: (SetType, String?) -> Unit,
    onUpdateSet: (WorkoutSetEntity, Boolean) -> Unit,
    onDeleteSet: (String) -> Unit,
    onRemoveExercise: () -> Unit,
    onOpenPlateCalc: (Double) -> Unit
) {
    val advice = remember(exercise, previousSets) {
        WorkoutMathEngine.evaluateProgression(exercise, previousSets, targetSetCount = 3)
    }
    val exEffectiveSets = sets.filter { it.isCompleted }.sumOf { it.effectiveVolumeScore }
    val exPeak1Rm = sets.filter { it.isCompleted }.maxOfOrNull { it.estimated1rm } ?: 0.0

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_exercise_card_${exercise.id}"),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProgressionBadge(exercise.progressionType)
                        Text(
                            text = "${exercise.repRangeMin}–${exercise.repRangeMax} reps",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (exEffectiveSets > 0.0) {
                            Text(
                                text = "• ${WorkoutMathEngine.formatKg(exEffectiveSets)} eff",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (exPeak1Rm > 0.0) {
                            Text(
                                text = "• 1RM ${WorkoutMathEngine.formatKg(exPeak1Rm)}kg",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
                IconButton(onClick = onRemoveExercise) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Remove exercise",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (exercise.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = exercise.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${advice.headline}: ${advice.detail}",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (advice.shouldIncreaseWeight) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.secondary
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Column headers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("SET", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(44.dp))
                Text("PREV", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text("KG", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(74.dp), textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.width(6.dp))
                Text("REPS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(64.dp), textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.width(6.dp))
                Text("DONE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(48.dp), textAlign = TextAlign.Center)
            }

            Spacer(modifier = Modifier.height(6.dp))

            var workingIndex = 0
            val prevWorking = previousSets.filter { it.setType != SetType.WARMUP && it.parentSetId == null }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                sets.forEachIndexed { idx, set ->
                    val isChild = set.parentSetId != null
                    if (!isChild && set.setType != SetType.WARMUP) {
                        workingIndex++
                    }
                    val prevLabel = if (!isChild && set.setType != SetType.WARMUP) {
                        val p = prevWorking.getOrNull(workingIndex - 1)
                        if (p != null) "${WorkoutMathEngine.formatKg(p.weight)}×${p.reps}" else "—"
                    } else {
                        if (isChild) "+${WorkoutMathEngine.formatKg(set.setType.childEffectiveValue)} vol" else "Warm"
                    }

                    SetInputRow(
                        set = set,
                        indexLabel = if (workingIndex > 0) workingIndex.toString() else (idx + 1).toString(),
                        previousLabel = prevLabel,
                        onUpdateSet = onUpdateSet,
                        onDeleteSet = { onDeleteSet(set.id) },
                        onOpenPlateCalc = { onOpenPlateCalc(set.weight) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val lastParentSetId = sets.lastOrNull { it.parentSetId == null && it.setType != SetType.WARMUP }?.id
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onAddSet(SetType.NORMAL, null) },
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("add_normal_set_${exercise.id}"),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Text("+ Set", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = { onAddSet(SetType.DROP_SET, lastParentSetId) },
                    enabled = lastParentSetId != null,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("add_drop_set_${exercise.id}"),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Text("+ Drop", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = { onAddSet(SetType.MYO_REP, lastParentSetId) },
                    enabled = lastParentSetId != null,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("add_myo_set_${exercise.id}"),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Text("+ Myo-Rep", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun SetInputRow(
    set: WorkoutSetEntity,
    indexLabel: String,
    previousLabel: String,
    onUpdateSet: (WorkoutSetEntity, Boolean) -> Unit,
    onDeleteSet: () -> Unit,
    onOpenPlateCalc: () -> Unit
) {
    val isChild = set.parentSetId != null
    var weightText by remember(set.id) { mutableStateOf(if (set.weight > 0) WorkoutMathEngine.formatKg(set.weight) else "") }
    var repsText by remember(set.id) { mutableStateOf(if (set.reps > 0) set.reps.toString() else "") }
    var showTypeMenu by remember { mutableStateOf(false) }

    // Keep text synchronized if external updates modify set weight/reps
    LaunchedEffect(set.weight) {
        val currentNum = weightText.toDoubleOrNull() ?: 0.0
        if (kotlin.math.abs(currentNum - set.weight) > 0.01) {
            weightText = if (set.weight > 0) WorkoutMathEngine.formatKg(set.weight) else ""
        }
    }
    LaunchedEffect(set.reps) {
        val currentReps = repsText.toIntOrNull() ?: 0
        if (currentReps != set.reps) {
            repsText = if (set.reps > 0) set.reps.toString() else ""
        }
    }

    val rowBg = if (set.isCompleted) {
        LocalStrengthColors.current.readyContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(rowBg)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            SetTypeBadge(
                setType = set.setType,
                indexLabel = indexLabel,
                isChildSet = isChild,
                modifier = Modifier
                    .clickable { showTypeMenu = true }
                    .testTag("set_badge_${set.id}")
            )
            DropdownMenu(
                expanded = showTypeMenu,
                onDismissRequest = { showTypeMenu = false }
            ) {
                if (!isChild) {
                    SetType.entries.forEach { st ->
                        DropdownMenuItem(
                            text = { Text("${st.badgeLabel} — ${st.displayName}") },
                            onClick = {
                                showTypeMenu = false
                                onUpdateSet(set.copy(setType = st), false)
                            }
                        )
                    }
                }
                DropdownMenuItem(
                    text = { Text("Load on Barbell (Plates)") },
                    onClick = {
                        showTypeMenu = false
                        onOpenPlateCalc()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete Set", color = MaterialTheme.colorScheme.error) },
                    onClick = {
                        showTypeMenu = false
                        onDeleteSet()
                    }
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Text(
            text = previousLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )

        // Weight input
        CompactNumericBox(
            value = weightText,
            placeholder = "0",
            isDecimal = true,
            onValueChange = { raw ->
                weightText = raw
                val parsed = raw.toDoubleOrNull() ?: 0.0
                onUpdateSet(set.copy(weight = parsed), false)
            },
            modifier = Modifier
                .width(74.dp)
                .testTag("set_weight_${set.id}")
        )

        Spacer(modifier = Modifier.width(6.dp))

        // Reps input
        CompactNumericBox(
            value = repsText,
            placeholder = "0",
            isDecimal = false,
            onValueChange = { raw ->
                val digits = raw.filter(Char::isDigit)
                repsText = digits
                val parsed = digits.toIntOrNull() ?: 0
                onUpdateSet(set.copy(reps = parsed), false)
            },
            modifier = Modifier
                .width(64.dp)
                .testTag("set_reps_${set.id}")
        )

        Spacer(modifier = Modifier.width(6.dp))

        val doneBg = if (set.isCompleted) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
        val doneFg = if (set.isCompleted) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(doneBg)
                .clickable {
                    val newDone = !set.isCompleted
                    val w = weightText.toDoubleOrNull() ?: set.weight
                    val r = repsText.toIntOrNull() ?: set.reps
                    onUpdateSet(set.copy(weight = w, reps = r, isCompleted = newDone), newDone)
                }
                .testTag("set_done_${set.id}"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = if (set.isCompleted) "Mark set incomplete" else "Complete set",
                tint = doneFg
            )
        }
    }
}

@Composable
private fun CompactNumericBox(
    value: String,
    placeholder: String,
    isDecimal: Boolean,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (isDecimal) KeyboardType.Decimal else KeyboardType.Number
            ),
            textStyle = MaterialTheme.typography.titleMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
        )
    }
}

@Composable
private fun FinishWorkoutDialog(
    initialNotes: String,
    initialBodyWeight: Double?,
    completedSetsCount: Int,
    effectiveSets: Double,
    onDismiss: () -> Unit,
    onSaveAndFinish: (String, Double?) -> Unit,
    onDiscard: () -> Unit
) {
    var notes by remember { mutableStateOf(initialNotes) }
    var bwText by remember { mutableStateOf(initialBodyWeight?.let { WorkoutMathEngine.formatKg(it) } ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Finish Workout?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "$completedSetsCount completed sets • ${WorkoutMathEngine.formatKg(effectiveSets)} effective sets",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = bwText,
                    onValueChange = { bwText = it },
                    label = { Text("Body Weight (kg, optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Session Notes (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveAndFinish(notes.trim(), bwText.toDoubleOrNull()) },
                modifier = Modifier.testTag("confirm_finish_workout")
            ) {
                Text("Save Workout")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = onDiscard,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Discard")
                }
                TextButton(onClick = onDismiss) {
                    Text("Keep Lifting")
                }
            }
        }
    )
}
