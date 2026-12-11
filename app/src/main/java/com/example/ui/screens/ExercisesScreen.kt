package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ExerciseEntity
import com.example.data.local.WorkoutSetEntity
import com.example.engine.WorkoutMathEngine
import com.example.model.MuscleCatalog
import com.example.model.ProgressionAdvice
import com.example.model.ProgressionType
import com.example.ui.components.ProgressionBadge
import java.util.UUID

@Composable
fun ExercisesScreen(
    exercises: List<ExerciseEntity>,
    allSets: List<WorkoutSetEntity>,
    onSaveExercise: (ExerciseEntity) -> Unit,
    onDeleteExercise: (String) -> Unit,
    loadProgressionAdvice: suspend (ExerciseEntity, Int) -> ProgressionAdvice,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedMuscle by remember { mutableStateOf("All") }
    var editingExercise by remember { mutableStateOf<ExerciseEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var inspectingExercise by remember { mutableStateOf<ExerciseEntity?>(null) }

    val muscleFilters = remember(exercises) {
        listOf("All") + exercises.map { it.primaryMuscle }.distinct().sorted()
    }

    val filtered = remember(exercises, searchQuery, selectedMuscle) {
        exercises.filter { ex ->
            val matchesQuery = searchQuery.isBlank() ||
                ex.name.contains(searchQuery, ignoreCase = true) ||
                ex.primaryMuscle.contains(searchQuery, ignoreCase = true) ||
                ex.equipment.contains(searchQuery, ignoreCase = true)
            val matchesMuscle = selectedMuscle == "All" || ex.primaryMuscle == selectedMuscle
            matchesQuery && matchesMuscle
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Exercise Library",
                style = MaterialTheme.typography.headlineLarge
            )
            Text(
                text = "${exercises.size} movements with progression & muscle weights",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Search movement, muscle, equipment...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exercise_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(muscleFilters) { muscle ->
                    FilterChip(
                        selected = selectedMuscle == muscle,
                        onClick = { selectedMuscle = muscle },
                        label = { Text(muscle) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { exercise ->
                    val peak1Rm = remember(allSets, exercise.id) {
                        allSets.filter { it.exerciseId == exercise.id && it.isCompleted }
                            .maxOfOrNull { it.estimated1rm } ?: 0.0
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { inspectingExercise = exercise }
                            .testTag("exercise_card_${exercise.id}"),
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = exercise.name,
                                        style = MaterialTheme.typography.titleMedium,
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
                                        text = "${exercise.repRangeMin}–${exercise.repRangeMax} reps • +${WorkoutMathEngine.formatKg(exercise.weightIncrement)} kg",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                val secText = if (exercise.secondaryMuscles.isEmpty()) {
                                    ""
                                } else {
                                    "  •  0.5× ${exercise.secondaryMuscles.joinToString(", ")}"
                                }
                                Text(
                                    text = "1.0× ${exercise.primaryMuscle}$secText • ${exercise.equipment}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (peak1Rm > 0.0) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Peak Est. 1RM: ${WorkoutMathEngine.formatKg(peak1Rm)} kg",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = {
                                    editingExercise = exercise
                                    showEditor = true
                                }) {
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = "Edit exercise",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteExercise(exercise.id) }) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete exercise",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingExercise = null
                showEditor = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_exercise_fab"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Create exercise")
        }
    }

    if (showEditor) {
        ExerciseEditorSheet(
            exercise = editingExercise,
            onDismiss = { showEditor = false },
            onSave = { updated ->
                onSaveExercise(updated)
                showEditor = false
            }
        )
    }

    inspectingExercise?.let { ex ->
        ExerciseInsightDialog(
            exercise = ex,
            allSets = allSets,
            loadProgressionAdvice = loadProgressionAdvice,
            onDismiss = { inspectingExercise = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ExerciseEditorSheet(
    exercise: ExerciseEntity?,
    onDismiss: () -> Unit,
    onSave: (ExerciseEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(exercise?.name ?: "") }
    var primaryMuscle by remember { mutableStateOf(exercise?.primaryMuscle ?: "Chest") }
    val secondaryMuscles = remember {
        mutableStateListOf<String>().apply {
            addAll(exercise?.secondaryMuscles.orEmpty())
        }
    }
    var equipment by remember { mutableStateOf(exercise?.equipment ?: "Barbell") }
    var progressionType by remember { mutableStateOf(exercise?.progressionType ?: ProgressionType.DOUBLE) }
    var minRepsText by remember { mutableStateOf((exercise?.repRangeMin ?: 8).toString()) }
    var maxRepsText by remember { mutableStateOf((exercise?.repRangeMax ?: 12).toString()) }
    var incrementText by remember { mutableStateOf(WorkoutMathEngine.formatKg(exercise?.weightIncrement ?: 2.5)) }
    var notes by remember { mutableStateOf(exercise?.notes ?: "") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (exercise == null) "New Exercise" else "Edit Exercise",
                style = MaterialTheme.typography.headlineMedium
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Exercise Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exercise_name_input")
            )

            Text("Progression Model", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProgressionType.entries.forEach { type ->
                    FilterChip(
                        selected = progressionType == type,
                        onClick = { progressionType = type },
                        label = { Text(type.shortBadge) }
                    )
                }
            }
            Text(
                text = progressionType.ruleSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = minRepsText,
                    onValueChange = { minRepsText = it.filter(Char::isDigit) },
                    label = { Text("Min Reps") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = maxRepsText,
                    onValueChange = { maxRepsText = it.filter(Char::isDigit) },
                    label = { Text("Max Reps") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = incrementText,
                    onValueChange = { incrementText = it },
                    label = { Text("+kg Step") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Equipment", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MuscleCatalog.equipmentList.forEach { eq ->
                    FilterChip(
                        selected = equipment == eq,
                        onClick = { equipment = eq },
                        label = { Text(eq) }
                    )
                }
            }

            Text("Primary Muscle (1.0× volume)", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MuscleCatalog.allMuscles.forEach { m ->
                    FilterChip(
                        selected = primaryMuscle == m,
                        onClick = {
                            primaryMuscle = m
                            secondaryMuscles.remove(m)
                        },
                        label = { Text(m) }
                    )
                }
            }

            Text("Secondary Muscles (0.5× volume)", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MuscleCatalog.allMuscles.filter { it != primaryMuscle }.forEach { m ->
                    val selected = secondaryMuscles.contains(m)
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (selected) secondaryMuscles.remove(m) else secondaryMuscles.add(m)
                        },
                        label = { Text(m) }
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Form / Execution Notes") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) { Text("Cancel") }
                Button(
                    onClick = {
                        val minR = minRepsText.toIntOrNull()?.coerceIn(1, 50) ?: 8
                        val maxR = maxRepsText.toIntOrNull()?.coerceIn(minR, 60) ?: 12
                        val inc = incrementText.toDoubleOrNull()?.coerceIn(0.25, 25.0) ?: 2.5
                        onSave(
                            ExerciseEntity(
                                id = exercise?.id ?: "ex_${UUID.randomUUID().toString().take(8)}",
                                name = name.trim(),
                                primaryMuscle = primaryMuscle,
                                secondaryMuscles = secondaryMuscles.toList(),
                                equipment = equipment,
                                progressionType = progressionType,
                                repRangeMin = minR,
                                repRangeMax = maxR,
                                weightIncrement = inc,
                                notes = notes.trim()
                            )
                        )
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_exercise_button")
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ExerciseInsightDialog(
    exercise: ExerciseEntity,
    allSets: List<WorkoutSetEntity>,
    loadProgressionAdvice: suspend (ExerciseEntity, Int) -> ProgressionAdvice,
    onDismiss: () -> Unit
) {
    var advice by remember(exercise.id) { mutableStateOf<ProgressionAdvice?>(null) }
    LaunchedEffect(exercise.id) {
        advice = loadProgressionAdvice(exercise, 3)
    }

    val historySets = remember(allSets, exercise.id) {
        allSets.filter { it.exerciseId == exercise.id && it.isCompleted }
    }
    val best1Rm = historySets.maxOfOrNull { it.estimated1rm } ?: 0.0
    val bestWeight = historySets.maxOfOrNull { it.weight } ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(exercise.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProgressionBadge(exercise.progressionType)
                    Text(
                        "${exercise.repRangeMin}–${exercise.repRangeMax} reps • +${WorkoutMathEngine.formatKg(exercise.weightIncrement)} kg",
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                advice?.let { adv ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Next Session: ${adv.headline}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = adv.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                if (historySets.isNotEmpty()) {
                    Text(
                        text = "Peak Epley 1RM: ${WorkoutMathEngine.formatKg(best1Rm)} kg  •  Heaviest Load: ${WorkoutMathEngine.formatKg(bestWeight)} kg",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                if (exercise.notes.isNotBlank()) {
                    Text(
                        text = "Notes: ${exercise.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
