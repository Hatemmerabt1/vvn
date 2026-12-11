package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ExerciseEntity
import com.example.data.local.WorkoutSessionEntity
import com.example.data.local.WorkoutSetEntity
import com.example.engine.WorkoutMathEngine
import com.example.model.MuscleVolumeSummary
import com.example.model.RecoveryState
import com.example.ui.components.MetricStatTile
import com.example.ui.components.RecoveryPill
import com.example.ui.theme.LocalStrengthColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AnalyticsScreen(
    exercises: List<ExerciseEntity>,
    sessions: List<WorkoutSessionEntity>,
    allSets: List<WorkoutSetEntity>,
    muscleSummaries: List<MuscleVolumeSummary>,
    modifier: Modifier = Modifier
) {
    val completedSessions = remember(sessions) {
        sessions.filter { it.endTime != null }.sortedBy { it.startTime }
    }
    var selectedExerciseId by remember(exercises) {
        mutableStateOf(exercises.firstOrNull()?.id ?: "")
    }
    val selectedExercise = exercises.firstOrNull { it.id == selectedExerciseId }

    val totalEffectiveSets = remember(muscleSummaries) {
        muscleSummaries.sumOf { it.primarySets }
    }
    val totalTonnage = remember(completedSessions, allSets) {
        val completedIds = completedSessions.map { it.id }.toSet()
        allSets.filter { it.sessionId in completedIds && it.isCompleted }
            .sumOf { it.weight * it.reps }
    }

    val oneRmPoints = remember(selectedExerciseId, completedSessions, allSets) {
        val dateFormat = SimpleDateFormat("M/d", Locale.US)
        completedSessions.mapNotNull { ses ->
            val peak = allSets
                .filter { it.sessionId == ses.id && it.exerciseId == selectedExerciseId && it.isCompleted && it.estimated1rm > 0.0 }
                .maxOfOrNull { it.estimated1rm }
            if (peak != null && peak > 0.0) {
                dateFormat.format(Date(ses.startTime)) to peak
            } else null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("analytics_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Volume & Recovery",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = "Weighted stimulus (1.0× primary, 0.5× secondary) • Epley 1RM",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricStatTile(
                        label = "Workouts",
                        value = completedSessions.size.toString(),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatTile(
                        label = "7d Eff. Sets",
                        value = WorkoutMathEngine.formatKg(totalEffectiveSets),
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatTile(
                        label = "Tonnage (kg)",
                        value = if (totalTonnage >= 1000) {
                            "${WorkoutMathEngine.formatKg(totalTonnage / 1000.0)}k"
                        } else {
                            WorkoutMathEngine.formatKg(totalTonnage)
                        },
                        accent = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Estimated 1RM Progression Chart
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Estimated 1RM Progression",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Normal & Failure working sets only (excludes warm-ups & drop/myo children)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(exercises, key = { it.id }) { ex ->
                                FilterChip(
                                    selected = ex.id == selectedExerciseId,
                                    onClick = { selectedExerciseId = ex.id },
                                    label = { Text(ex.name) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (oneRmPoints.isEmpty()) {
                            Text(
                                text = "Complete at least one working set for ${selectedExercise?.name ?: "this exercise"} to plot Epley 1RM progress.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 14.dp)
                            )
                        } else {
                            val peakAllTime = oneRmPoints.maxOf { it.second }
                            val latest1Rm = oneRmPoints.last().second
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Latest: ${WorkoutMathEngine.formatKg(latest1Rm)} kg",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Best: ${WorkoutMathEngine.formatKg(peakAllTime)} kg",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            OneRmLineChart(
                                points = oneRmPoints,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = oneRmPoints.first().first,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = oneRmPoints.last().first,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "7-Day Muscle Stimulus & Recovery",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            items(muscleSummaries, key = { it.muscle }) { summary ->
                val strengthColors = LocalStrengthColors.current
                val barColor = when (summary.recoveryState) {
                    RecoveryState.READY -> strengthColors.ready
                    RecoveryState.RECOVERING -> strengthColors.recovering
                    RecoveryState.HIGH_FATIGUE -> strengthColors.fatigue
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = summary.muscle,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                val hoursLabel = summary.hoursSinceLastStimulus?.let { "${it}h ago" } ?: "Fresh"
                                Text(
                                    text = "Primary ${WorkoutMathEngine.formatKg(summary.primarySets)} • Secondary ${WorkoutMathEngine.formatKg(summary.secondarySets)} • $hoursLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            RecoveryPill(state = summary.recoveryState)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { (summary.effectiveWeeklySets / 16.0).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                color = barColor,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            Text(
                                text = "${WorkoutMathEngine.formatKg(summary.effectiveWeeklySets)} sets",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun OneRmLineChart(
    points: List<Pair<String, Double>>,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val dotColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    Canvas(modifier = modifier) {
        val pad = 16f
        val w = size.width - pad * 2
        val h = size.height - pad * 2

        // Reference horizontal guide lines
        for (i in 0..2) {
            val y = pad + (h * i / 2f)
            drawLine(
                color = gridColor,
                start = Offset(pad, y),
                end = Offset(pad + w, y),
                strokeWidth = 1.5f
            )
        }

        val values = points.map { it.second }
        val minVal = (values.minOrNull() ?: 0.0) * 0.92
        val maxVal = ((values.maxOrNull() ?: 1.0) * 1.05).coerceAtLeast(minVal + 5.0)
        val range = (maxVal - minVal).coerceAtLeast(1.0)

        val coords = points.mapIndexed { idx, (_, v) ->
            val x = if (points.size == 1) pad + w / 2f else pad + (w * idx / (points.size - 1).toFloat())
            val norm = ((v - minVal) / range).toFloat()
            val y = pad + h * (1f - norm)
            Offset(x, y)
        }

        if (coords.size > 1) {
            val path = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    lineTo(coords[i].x, coords[i].y)
                }
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )
        }

        coords.forEach { pt ->
            drawCircle(color = dotColor, radius = 9f, center = pt)
            drawCircle(color = lineColor, radius = 5f, center = pt)
        }
    }
}
