package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.WorkoutRepository.RoutineExerciseDraft
import com.example.data.local.ExerciseEntity
import com.example.data.local.RoutineEntity
import com.example.data.local.RoutineExerciseEntity
import com.example.data.local.WorkoutSessionEntity
import com.example.data.local.WorkoutSetEntity
import com.example.engine.WorkoutMathEngine
import com.example.model.MuscleVolumeSummary
import com.example.model.RecoveryState
import com.example.ui.components.MetricStatTile
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalStrengthColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinesScreen(
    routines: List<RoutineEntity>,
    routineExercises: List<RoutineExerciseEntity>,
    exercises: List<ExerciseEntity>,
    sessions: List<WorkoutSessionEntity>,
    allSets: List<WorkoutSetEntity>,
    activeSession: WorkoutSessionEntity?,
    elapsedSeconds: Long,
    muscleSummaries: List<MuscleVolumeSummary>,
    onStartRoutine: (RoutineEntity) -> Unit,
    onStartEmptyWorkout: () -> Unit,
    onResumeActiveWorkout: () -> Unit,
    onSaveRoutine: (String?, String, List<RoutineExerciseDraft>) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val exerciseMap = remember(exercises) { exercises.associateBy { it.id } }
    val completedSessions = remember(sessions) { sessions.filter { it.endTime != null } }
    val weeklyEffectiveSets = remember(muscleSummaries) {
        muscleSummaries.sumOf { it.primarySets }
    }
    val readyMusclesCount = remember(muscleSummaries) {
        muscleSummaries.count { it.recoveryState == RecoveryState.READY }
    }

    var editingRoutine by remember { mutableStateOf<RoutineEntity?>(null) }
    var showRoutineEditor by remember { mutableStateOf(false) }
    var selectedHistorySession by remember { mutableStateOf<WorkoutSessionEntity?>(null) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        primaryColor.copy(alpha = 0.18f),
                                        primaryColor.copy(alpha = 0f)
                                    ),
                                    center = Offset(size.width * 0.9f, size.height * 0.15f),
                                    radius = size.width * 0.65f
                                )
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        secondaryColor.copy(alpha = 0.12f),
                                        secondaryColor.copy(alpha = 0f)
                                    ),
                                    center = Offset(size.width * 0.1f, size.height * 0.9f),
                                    radius = size.width * 0.55f
                                )
                            )
                        }
                        .padding(18.dp)
                ) {
                    Text(
                        text = "STRENGTH & HYPERTROPHY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Train with precision",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricStatTile(
                            label = "7d Effective Sets",
                            value = WorkoutMathEngine.formatKg(weeklyEffectiveSets),
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricStatTile(
                            label = "Ready Muscles",
                            value = "$readyMusclesCount/${muscleSummaries.size.coerceAtLeast(1)}",
                            accent = LocalStrengthColors.current.ready,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (activeSession != null) {
                        Button(
                            onClick = onResumeActiveWorkout,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("resume_active_workout_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Resume ${activeSession.routineTitleSnapshot} • ${formatDuration(elapsedSeconds)}",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onStartEmptyWorkout,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("quick_start_workout_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Quick Start", fontWeight = FontWeight.Bold)
                            }
                            FilledTonalButton(
                                onClick = {
                                    editingRoutine = null
                                    showRoutineEditor = true
                                },
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("new_routine_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Routine")
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Routines",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${routines.size} templates",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (routines.isEmpty()) {
                item {
                    EmptyCardPlaceholder(
                        title = "No routines yet",
                        subtitle = "Tap + Routine to build a split with custom rest timers and supersets."
                    )
                }
            } else {
                items(routines, key = { it.id }) { routine ->
                    val itemsForRoutine = routineExercises
                        .filter { it.routineId == routine.id }
                        .sortedBy { it.orderIndex }
                    val totalSets = itemsForRoutine.sumOf { it.targetSets }
                    val exerciseNames = itemsForRoutine.mapNotNull { exerciseMap[it.exerciseId]?.name }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("routine_card_${routine.id}"),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(18.dp),
                        tonalElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = routine.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${itemsForRoutine.size} exercises • $totalSets target sets",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingRoutine = routine
                                            showRoutineEditor = true
                                        },
                                        modifier = Modifier.testTag("edit_routine_${routine.id}")
                                    ) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = "Edit routine",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteRoutine(routine.id) },
                                        modifier = Modifier.testTag("delete_routine_${routine.id}")
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete routine",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (exerciseNames.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = exerciseNames.joinToString("  •  "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { onStartRoutine(routine) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("start_routine_${routine.id}"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (activeSession != null) "Resume Active Session" else "Start Workout",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Sessions",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${completedSessions.size} logged",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (completedSessions.isEmpty()) {
                item {
                    EmptyCardPlaceholder(
                        title = "No completed workouts yet",
                        subtitle = "Start a routine or Quick Start session above to record your first lift and unlock progression & volume tracking."
                    )
                }
            } else {
                items(completedSessions.take(10), key = { it.id }) { session ->
                    val sesSets = allSets.filter { it.sessionId == session.id && it.isCompleted }
                    val effectiveVol = sesSets.sumOf { it.effectiveVolumeScore }
                    val totalTonnage = sesSets.sumOf { it.weight * it.reps }
                    val durationSecs = ((session.endTime ?: session.startTime) - session.startTime) / 1000L
                    val dateLabel = remember(session.startTime) {
                        SimpleDateFormat("EEE, MMM d • HH:mm", Locale.US).format(Date(session.startTime))
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { selectedHistorySession = session }
                            .testTag("history_session_${session.id}"),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.routineTitleSnapshot.ifBlank { "Workout" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$dateLabel  •  ${formatDuration(durationSecs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "${WorkoutMathEngine.formatKg(effectiveVol)} eff. sets",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${WorkoutMathEngine.formatKg(totalTonnage)} kg volume",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteSession(session.id) }) {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete workout",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showRoutineEditor) {
        RoutineEditorSheet(
            routine = editingRoutine,
            existingItems = editingRoutine?.let { rt ->
                routineExercises.filter { it.routineId == rt.id }.sortedBy { it.orderIndex }
            }.orEmpty(),
            allExercises = exercises,
            onDismiss = { showRoutineEditor = false },
            onSave = { title, drafts ->
                onSaveRoutine(editingRoutine?.id, title, drafts)
                showRoutineEditor = false
            }
        )
    }

    selectedHistorySession?.let { session ->
        val sesSets = allSets.filter { it.sessionId == session.id && it.isCompleted }.sortedBy { it.setOrder }
        SessionDetailDialog(
            session = session,
            sets = sesSets,
            exercisesById = exerciseMap,
            onDismiss = { selectedHistorySession = null }
        )
    }
}

@Composable
fun EmptyCardPlaceholder(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                RoundedCornerShape(18.dp)
            ),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.FitnessCenter,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoutineEditorSheet(
    routine: RoutineEntity?,
    existingItems: List<RoutineExerciseEntity>,
    allExercises: List<ExerciseEntity>,
    onDismiss: () -> Unit,
    onSave: (String, List<RoutineExerciseDraft>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(routine?.title ?: "") }
    val drafts = remember {
        mutableStateListOf<RoutineExerciseDraft>().apply {
            existingItems.forEach {
                add(
                    RoutineExerciseDraft(
                        id = it.id,
                        exerciseId = it.exerciseId,
                        targetSets = it.targetSets,
                        restSeconds = it.restSeconds,
                        supersetGroupId = it.supersetGroupId
                    )
                )
            }
        }
    }
    var showExercisePicker by remember { mutableStateOf(false) }
    val exerciseMap = remember(allExercises) { allExercises.associateBy { it.id } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (routine == null) "New Routine" else "Edit Routine",
                style = MaterialTheme.typography.headlineMedium
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Routine Title") },
                placeholder = { Text("e.g., Push Hypertrophy") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("routine_title_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Exercises (${drafts.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                FilledTonalButton(
                    onClick = { showExercisePicker = true },
                    modifier = Modifier.testTag("routine_add_exercise_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Exercise")
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(drafts.size) { index ->
                    val draft = drafts[index]
                    val ex = exerciseMap[draft.exerciseId]
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ex?.name ?: draft.exerciseId,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Row {
                                    if (index > 0) {
                                        IconButton(onClick = {
                                            val item = drafts.removeAt(index)
                                            drafts.add(index - 1, item)
                                        }) {
                                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up")
                                        }
                                    }
                                    if (index < drafts.lastIndex) {
                                        IconButton(onClick = {
                                            val item = drafts.removeAt(index)
                                            drafts.add(index + 1, item)
                                        }) {
                                            Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down")
                                        }
                                    }
                                    IconButton(onClick = { drafts.removeAt(index) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove")
                                    }
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Sets:", style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(
                                    onClick = {
                                        drafts[index] = draft.copy(targetSets = (draft.targetSets - 1).coerceAtLeast(1))
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) { Text("-") }
                                Text(
                                    text = "${draft.targetSets}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                OutlinedButton(
                                    onClick = {
                                        drafts[index] = draft.copy(targetSets = (draft.targetSets + 1).coerceAtMost(10))
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) { Text("+") }

                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    Icons.Filled.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                TextButton(onClick = {
                                    val nextRest = when (draft.restSeconds) {
                                        60 -> 90
                                        90 -> 120
                                        120 -> 150
                                        150 -> 180
                                        else -> 60
                                    }
                                    drafts[index] = draft.copy(restSeconds = nextRest)
                                }) {
                                    Text("${draft.restSeconds}s")
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) { Text("Cancel") }
                Button(
                    onClick = { onSave(title.ifBlank { "Custom Routine" }, drafts.toList()) },
                    enabled = drafts.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_routine_button")
                ) { Text("Save Routine", fontWeight = FontWeight.Bold) }
            }
        }
    }

    if (showExercisePicker) {
        AlertDialog(
            onDismissRequest = { showExercisePicker = false },
            title = { Text("Pick Exercise") },
            text = {
                LazyColumn(
                    modifier = Modifier.height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(allExercises, key = { it.id }) { ex ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    drafts.add(
                                        RoutineExerciseDraft(
                                            exerciseId = ex.id,
                                            targetSets = 3,
                                            restSeconds = 120
                                        )
                                    )
                                    showExercisePicker = false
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
                TextButton(onClick = { showExercisePicker = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SessionDetailDialog(
    session: WorkoutSessionEntity,
    sets: List<WorkoutSetEntity>,
    exercisesById: Map<String, ExerciseEntity>,
    onDismiss: () -> Unit
) {
    val grouped = sets.groupBy { it.exerciseId }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(session.routineTitleSnapshot.ifBlank { "Workout Summary" })
        },
        text = {
            LazyColumn(
                modifier = Modifier.height(320.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                grouped.forEach { (exId, exSets) ->
                    item(key = exId) {
                        val exName = exercisesById[exId]?.name ?: exId
                        val best1Rm = exSets.maxOfOrNull { it.estimated1rm } ?: 0.0
                        val effVol = exSets.sumOf { it.effectiveVolumeScore }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(exName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Eff. Sets: ${WorkoutMathEngine.formatKg(effVol)} • Peak 1RM: ${WorkoutMathEngine.formatKg(best1Rm)} kg",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                exSets.forEachIndexed { idx, ws ->
                                    Text(
                                        text = "${idx + 1}. [${ws.setType.badgeLabel}] ${WorkoutMathEngine.formatKg(ws.weight)} kg × ${ws.reps}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}
