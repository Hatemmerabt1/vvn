package com.example.engine

import com.example.data.local.ExerciseEntity
import com.example.data.local.WorkoutSetEntity
import com.example.model.MuscleVolumeSummary
import com.example.model.PlateBreakdown
import com.example.model.PlateCount
import com.example.model.ProgressionAdvice
import com.example.model.ProgressionType
import com.example.model.RecoveryState
import com.example.model.SetType
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round

object WorkoutMathEngine {

    private const val ONE_WEEK_MILLIS = 7L * 24L * 60L * 60L * 1000L
    private const val ONE_HOUR_MILLIS = 60L * 60L * 1000L

    private val standardPlatesKg = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)

    fun calculateEffectiveVolumeScore(setType: SetType, isChildSet: Boolean): Double {
        return when (setType) {
            SetType.WARMUP -> 0.0
            SetType.NORMAL -> 1.0
            SetType.FAILURE -> 1.15
            SetType.DROP_SET -> if (isChildSet) 0.5 else 1.0
            SetType.MYO_REP -> if (isChildSet) 0.35 else 1.0
        }
    }

    /**
     * Epley formula: weight * (1 + (reps / 30.0))
     * Applies only to NORMAL and FAILURE sets, excluding child drop sets and child myo-rep mini-sets.
     */
    fun calculateEstimated1RM(
        weight: Double,
        reps: Int,
        setType: SetType,
        isChildSet: Boolean
    ): Double {
        if (weight <= 0.0 || reps <= 0) return 0.0
        if (isChildSet && (setType == SetType.DROP_SET || setType == SetType.MYO_REP)) return 0.0
        if (!setType.countsToward1Rm) return 0.0

        val raw = if (reps == 1) weight else weight * (1.0 + (reps / 30.0))
        return roundToOneDecimal(raw)
    }

    fun evaluateProgression(
        exercise: ExerciseEntity,
        previousSessionSets: List<WorkoutSetEntity>,
        targetSetCount: Int = 3
    ): ProgressionAdvice {
        val workingSets = previousSessionSets.filter {
            it.isCompleted && it.setType != SetType.WARMUP && it.parentSetId == null
        }

        if (workingSets.isEmpty()) {
            return ProgressionAdvice(
                shouldIncreaseWeight = false,
                suggestedWeightKg = null,
                suggestedTargetReps = exercise.repRangeMin,
                headline = "Baseline Session",
                detail = "Target ${exercise.repRangeMin}–${exercise.repRangeMax} reps across $targetSetCount working sets."
            )
        }

        val referenceWeight = workingSets.maxOf { it.weight }
        val minRepsDone = workingSets.minOf { it.reps }
        val maxRepsDone = workingSets.maxOf { it.reps }
        val completedCount = workingSets.size
        val nextWeight = roundToTwoDecimals(referenceWeight + exercise.weightIncrement)

        return when (exercise.progressionType) {
            ProgressionType.LINEAR -> {
                val allHitTarget = completedCount >= targetSetCount &&
                    workingSets.all { it.reps >= exercise.repRangeMin }
                if (allHitTarget) {
                    ProgressionAdvice(
                        shouldIncreaseWeight = true,
                        suggestedWeightKg = nextWeight,
                        suggestedTargetReps = exercise.repRangeMin,
                        headline = "Add +${formatKg(exercise.weightIncrement)} kg",
                        detail = "All $completedCount sets hit ${exercise.repRangeMin}+ reps at ${formatKg(referenceWeight)} kg → Aim ${formatKg(nextWeight)} kg × ${exercise.repRangeMin}."
                    )
                } else {
                    ProgressionAdvice(
                        shouldIncreaseWeight = false,
                        suggestedWeightKg = referenceWeight,
                        suggestedTargetReps = exercise.repRangeMin,
                        headline = "Hold ${formatKg(referenceWeight)} kg",
                        detail = "Hit ${exercise.repRangeMin} reps on all $targetSetCount sets before adding ${formatKg(exercise.weightIncrement)} kg."
                    )
                }
            }

            ProgressionType.DOUBLE -> {
                val allHitCeiling = completedCount >= targetSetCount &&
                    workingSets.all { it.reps >= exercise.repRangeMax }
                if (allHitCeiling) {
                    ProgressionAdvice(
                        shouldIncreaseWeight = true,
                        suggestedWeightKg = nextWeight,
                        suggestedTargetReps = exercise.repRangeMin,
                        headline = "Level Up +${formatKg(exercise.weightIncrement)} kg",
                        detail = "All sets hit ${exercise.repRangeMax} reps! Increase to ${formatKg(nextWeight)} kg and reset to ${exercise.repRangeMin} reps."
                    )
                } else {
                    val nextRepTarget = (minRepsDone + 1).coerceAtMost(exercise.repRangeMax)
                    ProgressionAdvice(
                        shouldIncreaseWeight = false,
                        suggestedWeightKg = referenceWeight,
                        suggestedTargetReps = nextRepTarget,
                        headline = "Stay ${formatKg(referenceWeight)} kg",
                        detail = "Last range $minRepsDone–$maxRepsDone reps. Push sets toward ${exercise.repRangeMax} reps."
                    )
                }
            }

            ProgressionType.MYO_DROP -> {
                val childCount = previousSessionSets.count { it.isCompleted && it.parentSetId != null }
                ProgressionAdvice(
                    shouldIncreaseWeight = false,
                    suggestedWeightKg = referenceWeight,
                    suggestedTargetReps = maxRepsDone,
                    headline = "Build Density",
                    detail = "Last top set ${formatKg(referenceWeight)} kg × $maxRepsDone (+$childCount mini/drop). Add 1–2 reps or an extra drop/mini-set."
                )
            }

            ProgressionType.MANUAL -> {
                ProgressionAdvice(
                    shouldIncreaseWeight = false,
                    suggestedWeightKg = referenceWeight,
                    suggestedTargetReps = maxRepsDone,
                    headline = "Reference ${formatKg(referenceWeight)} kg",
                    detail = "Manual progression active. Last best: ${formatKg(referenceWeight)} kg × $maxRepsDone."
                )
            }
        }
    }

    data class TimedWorkoutSet(
        val set: WorkoutSetEntity,
        val sessionTimestampMillis: Long
    )

    fun calculateWeeklyMuscleSummaries(
        exercises: Map<String, ExerciseEntity>,
        timedSets: List<TimedWorkoutSet>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<MuscleVolumeSummary> {
        val weekCutoff = nowMillis - ONE_WEEK_MILLIS
        val primaryTotals = mutableMapOf<String, Double>()
        val secondaryTotals = mutableMapOf<String, Double>()
        val fatigueScores = mutableMapOf<String, Double>()
        val latestStimulus = mutableMapOf<String, Long>()

        val allMuscles = linkedSetOf<String>()
        exercises.values.forEach { ex ->
            allMuscles.add(ex.primaryMuscle)
            allMuscles.addAll(ex.secondaryMuscles)
        }

        for (entry in timedSets) {
            val set = entry.set
            if (!set.isCompleted || set.effectiveVolumeScore <= 0.0) continue
            if (entry.sessionTimestampMillis < weekCutoff) continue
            val ex = exercises[set.exerciseId] ?: continue

            val hoursAgo = max(0.0, (nowMillis - entry.sessionTimestampMillis).toDouble() / ONE_HOUR_MILLIS)
            // Exponential recovery decay (~36h half-life for hypertrophy fatigue)
            val recencyFactor = when {
                hoursAgo <= 24.0 -> 1.0
                hoursAgo <= 48.0 -> 0.65
                hoursAgo <= 72.0 -> 0.35
                else -> 0.15
            }
            val fatigueMult = if (set.setType == SetType.FAILURE) 1.15 else 1.0
            val baseEffective = set.effectiveVolumeScore

            // Primary muscle (1.0x)
            primaryTotals[ex.primaryMuscle] = (primaryTotals[ex.primaryMuscle] ?: 0.0) + baseEffective
            fatigueScores[ex.primaryMuscle] = (fatigueScores[ex.primaryMuscle] ?: 0.0) +
                (baseEffective * fatigueMult * recencyFactor)
            val prevPrimaryTime = latestStimulus[ex.primaryMuscle] ?: 0L
            if (entry.sessionTimestampMillis > prevPrimaryTime) {
                latestStimulus[ex.primaryMuscle] = entry.sessionTimestampMillis
            }

            // Secondary muscles (0.5x)
            for (sec in ex.secondaryMuscles) {
                val secVol = baseEffective * 0.5
                secondaryTotals[sec] = (secondaryTotals[sec] ?: 0.0) + secVol
                fatigueScores[sec] = (fatigueScores[sec] ?: 0.0) +
                    (secVol * fatigueMult * recencyFactor)
                val prevSecTime = latestStimulus[sec] ?: 0L
                if (entry.sessionTimestampMillis > prevSecTime) {
                    latestStimulus[sec] = entry.sessionTimestampMillis
                }
            }
        }

        return allMuscles.map { muscle ->
            val primary = roundToTwoDecimals(primaryTotals[muscle] ?: 0.0)
            val secondary = roundToTwoDecimals(secondaryTotals[muscle] ?: 0.0)
            val total = roundToTwoDecimals(primary + secondary)
            val fatigue = roundToTwoDecimals(fatigueScores[muscle] ?: 0.0)
            val lastTs = latestStimulus[muscle]
            val hoursSince = lastTs?.let { ((nowMillis - it) / ONE_HOUR_MILLIS).toInt().coerceAtLeast(0) }

            val state = when {
                fatigue >= 6.5 || (fatigue >= 4.5 && (hoursSince ?: 999) < 24) -> RecoveryState.HIGH_FATIGUE
                fatigue >= 2.0 && (hoursSince ?: 999) < 48 -> RecoveryState.RECOVERING
                else -> RecoveryState.READY
            }

            MuscleVolumeSummary(
                muscle = muscle,
                effectiveWeeklySets = total,
                primarySets = primary,
                secondarySets = secondary,
                fatigueScore = fatigue,
                recoveryState = state,
                hoursSinceLastStimulus = hoursSince
            )
        }.sortedWith(compareByDescending<MuscleVolumeSummary> { it.effectiveWeeklySets }.thenBy { it.muscle })
    }

    fun calculateBarbellPlates(
        targetWeightKg: Double,
        barWeightKg: Double = 20.0
    ): PlateBreakdown {
        if (targetWeightKg <= barWeightKg) {
            return PlateBreakdown(
                targetWeightKg = targetWeightKg,
                barWeightKg = barWeightKg,
                perSidePlates = emptyList(),
                achievedWeightKg = barWeightKg,
                remainderKg = 0.0
            )
        }

        var remainingPerSide = (targetWeightKg - barWeightKg) / 2.0
        val counts = mutableListOf<PlateCount>()

        for (plate in standardPlatesKg) {
            val count = ((remainingPerSide + 1e-6) / plate).toInt()
            if (count > 0) {
                counts.add(PlateCount(plateKg = plate, countPerSide = count))
                remainingPerSide -= count * plate
            }
        }

        val loadedPerSide = counts.sumOf { it.plateKg * it.countPerSide }
        val achieved = roundToTwoDecimals(barWeightKg + loadedPerSide * 2.0)
        val remainder = roundToTwoDecimals(abs(targetWeightKg - achieved))

        return PlateBreakdown(
            targetWeightKg = targetWeightKg,
            barWeightKg = barWeightKg,
            perSidePlates = counts,
            achievedWeightKg = achieved,
            remainderKg = remainder
        )
    }

    fun formatKg(value: Double): String {
        val rounded = roundToTwoDecimals(value)
        return if (rounded % 1.0 == 0.0) {
            rounded.toInt().toString()
        } else if ((rounded * 10.0) % 1.0 == 0.0) {
            String.format(java.util.Locale.US, "%.1f", rounded)
        } else {
            String.format(java.util.Locale.US, "%.2f", rounded)
        }
    }

    fun roundToOneDecimal(value: Double): Double = round(value * 10.0 + 1e-9) / 10.0

    fun roundToTwoDecimals(value: Double): Double = round(value * 100.0 + 1e-9) / 100.0
}
