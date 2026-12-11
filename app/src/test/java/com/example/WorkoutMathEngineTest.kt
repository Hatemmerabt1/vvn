package com.example

import com.example.data.local.SeedData
import com.example.data.local.WorkoutSetEntity
import com.example.engine.WorkoutMathEngine
import com.example.model.RecoveryState
import com.example.model.SetType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutMathEngineTest {

    @Test
    fun effectiveVolumeScores_matchBlueprintFormulas() {
        assertEquals(0.0, WorkoutMathEngine.calculateEffectiveVolumeScore(SetType.WARMUP, false), 0.001)
        assertEquals(1.0, WorkoutMathEngine.calculateEffectiveVolumeScore(SetType.NORMAL, false), 0.001)
        assertEquals(1.15, WorkoutMathEngine.calculateEffectiveVolumeScore(SetType.FAILURE, false), 0.001)
        assertEquals(1.0, WorkoutMathEngine.calculateEffectiveVolumeScore(SetType.DROP_SET, false), 0.001)
        assertEquals(0.5, WorkoutMathEngine.calculateEffectiveVolumeScore(SetType.DROP_SET, true), 0.001)
        assertEquals(1.0, WorkoutMathEngine.calculateEffectiveVolumeScore(SetType.MYO_REP, false), 0.001)
        assertEquals(0.35, WorkoutMathEngine.calculateEffectiveVolumeScore(SetType.MYO_REP, true), 0.001)
    }

    @Test
    fun estimated1Rm_appliesEpleyOnlyToWorkingNonChildSets() {
        assertEquals(116.7, WorkoutMathEngine.calculateEstimated1RM(100.0, 5, SetType.NORMAL, false), 0.1)
        assertEquals(106.7, WorkoutMathEngine.calculateEstimated1RM(80.0, 10, SetType.FAILURE, false), 0.1)
        assertEquals(0.0, WorkoutMathEngine.calculateEstimated1RM(60.0, 12, SetType.WARMUP, false), 0.001)
        assertEquals(0.0, WorkoutMathEngine.calculateEstimated1RM(50.0, 10, SetType.DROP_SET, true), 0.001)
        assertEquals(0.0, WorkoutMathEngine.calculateEstimated1RM(40.0, 5, SetType.MYO_REP, true), 0.001)
    }

    @Test
    fun doubleProgression_increasesWeightOnlyWhenAllSetsHitMaxReps() {
        val inclineBench = SeedData.exercises.first { it.id == "ex_incline_bench" } // 6-10, +2.5

        val notReadySets = listOf(10, 10, 8).mapIndexed { i, reps ->
            WorkoutSetEntity(
                id = "s$i", sessionId = "ses1", exerciseId = inclineBench.id, setOrder = i,
                setType = SetType.NORMAL, weight = 80.0, reps = reps, isCompleted = true,
                effectiveVolumeScore = 1.0, estimated1rm = 100.0
            )
        }
        val holdAdvice = WorkoutMathEngine.evaluateProgression(inclineBench, notReadySets, targetSetCount = 3)
        assertFalse(holdAdvice.shouldIncreaseWeight)
        assertEquals(80.0, holdAdvice.suggestedWeightKg ?: 0.0, 0.01)

        val readySets = listOf(10, 10, 10).mapIndexed { i, reps ->
            WorkoutSetEntity(
                id = "r$i", sessionId = "ses2", exerciseId = inclineBench.id, setOrder = i,
                setType = SetType.NORMAL, weight = 80.0, reps = reps, isCompleted = true,
                effectiveVolumeScore = 1.0, estimated1rm = 106.7
            )
        }
        val levelUpAdvice = WorkoutMathEngine.evaluateProgression(inclineBench, readySets, targetSetCount = 3)
        assertTrue(levelUpAdvice.shouldIncreaseWeight)
        assertEquals(82.5, levelUpAdvice.suggestedWeightKg ?: 0.0, 0.01)
        assertEquals(6, levelUpAdvice.suggestedTargetReps)
    }

    @Test
    fun weeklyMuscleVolume_weightsPrimaryAndSecondaryCorrectly() {
        val exMap = SeedData.exercises.associateBy { it.id }
        val now = 1_700_000_000_000L
        val sets = listOf(
            WorkoutMathEngine.TimedWorkoutSet(
                set = WorkoutSetEntity(
                    id = "s1", sessionId = "ses1", exerciseId = "ex_incline_bench", setOrder = 0,
                    setType = SetType.FAILURE, weight = 80.0, reps = 8, isCompleted = true,
                    effectiveVolumeScore = 1.15, estimated1rm = 101.3
                ),
                sessionTimestampMillis = now - 2 * 60 * 60 * 1000L
            )
        )

        val summaries = WorkoutMathEngine.calculateWeeklyMuscleSummaries(exMap, sets, now)
        val chest = summaries.first { it.muscle == "Chest" }
        val triceps = summaries.first { it.muscle == "Triceps" }

        assertEquals(1.15, chest.effectiveWeeklySets, 0.01)
        assertEquals(0.58, triceps.effectiveWeeklySets, 0.01)
        assertEquals(RecoveryState.READY, triceps.recoveryState)
    }

    @Test
    fun barbellPlateCalculator_computesOptimalPerSideLoad() {
        val result = WorkoutMathEngine.calculateBarbellPlates(100.0, 20.0)
        assertEquals(100.0, result.achievedWeightKg, 0.01)
        assertEquals(0.0, result.remainderKg, 0.01)
        assertEquals(25.0, result.perSidePlates[0].plateKg, 0.01)
        assertEquals(1, result.perSidePlates[0].countPerSide)
        assertEquals(15.0, result.perSidePlates[1].plateKg, 0.01)
        assertEquals(1, result.perSidePlates[1].countPerSide)
    }
}
