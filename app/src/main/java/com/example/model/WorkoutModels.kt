package com.example.model

enum class SetType(
    val code: String,
    val displayName: String,
    val badgeLabel: String,
    val baseEffectiveValue: Double,
    val childEffectiveValue: Double,
    val recoveryFatigueMultiplier: Double,
    val countsTowardVolume: Boolean,
    val countsToward1Rm: Boolean,
    val countsToward1RmOnChild: Boolean
) {
    WARMUP(
        code = "WARMUP",
        displayName = "Warm-up",
        badgeLabel = "W",
        baseEffectiveValue = 0.0,
        childEffectiveValue = 0.0,
        recoveryFatigueMultiplier = 0.0,
        countsTowardVolume = false,
        countsToward1Rm = false,
        countsToward1RmOnChild = false
    ),
    NORMAL(
        code = "NORMAL",
        displayName = "Normal",
        badgeLabel = "N",
        baseEffectiveValue = 1.0,
        childEffectiveValue = 1.0,
        recoveryFatigueMultiplier = 1.0,
        countsTowardVolume = true,
        countsToward1Rm = true,
        countsToward1RmOnChild = true
    ),
    FAILURE(
        code = "FAILURE",
        displayName = "Failure",
        badgeLabel = "F",
        baseEffectiveValue = 1.15,
        childEffectiveValue = 1.15,
        recoveryFatigueMultiplier = 1.15,
        countsTowardVolume = true,
        countsToward1Rm = true,
        countsToward1RmOnChild = true
    ),
    DROP_SET(
        code = "DROP_SET",
        displayName = "Drop Set",
        badgeLabel = "D",
        baseEffectiveValue = 1.0,
        childEffectiveValue = 0.5,
        recoveryFatigueMultiplier = 1.0,
        countsTowardVolume = true,
        countsToward1Rm = false,
        countsToward1RmOnChild = false
    ),
    MYO_REP(
        code = "MYO_REP",
        displayName = "Myo-Rep",
        badgeLabel = "M",
        baseEffectiveValue = 1.0,
        childEffectiveValue = 0.35,
        recoveryFatigueMultiplier = 1.0,
        countsTowardVolume = true,
        countsToward1Rm = false,
        countsToward1RmOnChild = false
    );

    companion object {
        fun fromCode(code: String): SetType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: NORMAL
    }
}

enum class ProgressionType(
    val code: String,
    val displayName: String,
    val shortBadge: String,
    val ruleSummary: String
) {
    LINEAR(
        code = "LINEAR",
        displayName = "Linear Progression",
        shortBadge = "LINEAR",
        ruleSummary = "If all target sets hit target reps, add weight next session."
    ),
    DOUBLE(
        code = "DOUBLE",
        displayName = "Double Progression",
        shortBadge = "DOUBLE",
        ruleSummary = "Stay at weight until all sets hit max reps, then increase weight and reset to min reps."
    ),
    MYO_DROP(
        code = "MYO_DROP",
        displayName = "Density (Myo / Drop)",
        shortBadge = "DENSITY",
        ruleSummary = "Add reps, mini-sets, or drop steps while tracking heaviest working set for 1RM."
    ),
    MANUAL(
        code = "MANUAL",
        displayName = "Manual / Hold",
        shortBadge = "MANUAL",
        ruleSummary = "Keep prior session weight & reps as reference without automatic increases."
    );

    companion object {
        fun fromCode(code: String): ProgressionType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: DOUBLE
    }
}

enum class RecoveryState(val label: String) {
    READY("Ready"),
    RECOVERING("Recovering"),
    HIGH_FATIGUE("High Fatigue")
}

data class ProgressionAdvice(
    val shouldIncreaseWeight: Boolean,
    val suggestedWeightKg: Double?,
    val suggestedTargetReps: Int?,
    val headline: String,
    val detail: String
)

data class MuscleVolumeSummary(
    val muscle: String,
    val effectiveWeeklySets: Double,
    val primarySets: Double,
    val secondarySets: Double,
    val fatigueScore: Double,
    val recoveryState: RecoveryState,
    val hoursSinceLastStimulus: Int?
)

data class PlateCount(
    val plateKg: Double,
    val countPerSide: Int
)

data class PlateBreakdown(
    val targetWeightKg: Double,
    val barWeightKg: Double,
    val perSidePlates: List<PlateCount>,
    val achievedWeightKg: Double,
    val remainderKg: Double
)

enum class AppThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

object MuscleCatalog {
    val allMuscles = listOf(
        "Chest",
        "Upper Back / Lats",
        "Lats",
        "Front Delts",
        "Side Delts",
        "Rear Delts",
        "Traps",
        "Biceps",
        "Triceps",
        "Forearms",
        "Quads",
        "Hamstrings",
        "Glutes",
        "Calves",
        "Core"
    )

    val equipmentList = listOf(
        "Barbell",
        "Dumbbell",
        "Machine",
        "Cable",
        "Bodyweight",
        "Smith Machine",
        "Kettlebell"
    )
}
