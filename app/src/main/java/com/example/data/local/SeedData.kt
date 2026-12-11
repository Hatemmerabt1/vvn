package com.example.data.local

import com.example.model.ProgressionType

object SeedData {
    val exercises: List<ExerciseEntity> = listOf(
        ExerciseEntity(
            id = "ex_incline_bench",
            name = "Incline Bench Press",
            primaryMuscle = "Chest",
            secondaryMuscles = listOf("Front Delts", "Triceps"),
            equipment = "Barbell",
            progressionType = ProgressionType.DOUBLE,
            repRangeMin = 6,
            repRangeMax = 10,
            weightIncrement = 2.5,
            notes = "30° bench angle, controlled 2s eccentric"
        ),
        ExerciseEntity(
            id = "ex_tbar_row",
            name = "Chest-Supported T-Bar Row",
            primaryMuscle = "Upper Back / Lats",
            secondaryMuscles = listOf("Rear Delts", "Biceps"),
            equipment = "Machine",
            progressionType = ProgressionType.DOUBLE,
            repRangeMin = 8,
            repRangeMax = 12,
            weightIncrement = 2.5,
            notes = "Full protraction at bottom, drive elbows back"
        ),
        ExerciseEntity(
            id = "ex_lat_pulldown",
            name = "Lat Pulldown",
            primaryMuscle = "Lats",
            secondaryMuscles = listOf("Biceps", "Rear Delts"),
            equipment = "Cable",
            progressionType = ProgressionType.LINEAR,
            repRangeMin = 8,
            repRangeMax = 12,
            weightIncrement = 2.5,
            notes = "Depress scapulae before pulling to upper chest"
        ),
        ExerciseEntity(
            id = "ex_hack_squat",
            name = "Hack Squat",
            primaryMuscle = "Quads",
            secondaryMuscles = listOf("Glutes", "Hamstrings"),
            equipment = "Machine",
            progressionType = ProgressionType.DOUBLE,
            repRangeMin = 8,
            repRangeMax = 12,
            weightIncrement = 5.0,
            notes = "Deep knee flexion, pause briefly in bottom"
        ),
        ExerciseEntity(
            id = "ex_lying_leg_curl",
            name = "Lying Leg Curl",
            primaryMuscle = "Hamstrings",
            secondaryMuscles = listOf("Calves"),
            equipment = "Machine",
            progressionType = ProgressionType.MYO_DROP,
            repRangeMin = 10,
            repRangeMax = 15,
            weightIncrement = 2.5,
            notes = "Keep hips pinned to pad; great for myo-reps or drops"
        ),
        ExerciseEntity(
            id = "ex_lateral_raise",
            name = "Lateral Raise",
            primaryMuscle = "Side Delts",
            secondaryMuscles = listOf("Traps"),
            equipment = "Dumbbell",
            progressionType = ProgressionType.DOUBLE,
            repRangeMin = 12,
            repRangeMax = 20,
            weightIncrement = 1.0,
            notes = "Lead with elbows in scapular plane"
        ),
        ExerciseEntity(
            id = "ex_triceps_ext",
            name = "Triceps Cable Extension",
            primaryMuscle = "Triceps",
            secondaryMuscles = emptyList(),
            equipment = "Cable",
            progressionType = ProgressionType.MYO_DROP,
            repRangeMin = 12,
            repRangeMax = 15,
            weightIncrement = 2.5,
            notes = "Lock upper arm at sides, full lockout"
        ),
        ExerciseEntity(
            id = "ex_incline_curl",
            name = "Incline Dumbbell Curl",
            primaryMuscle = "Biceps",
            secondaryMuscles = listOf("Forearms"),
            equipment = "Dumbbell",
            progressionType = ProgressionType.DOUBLE,
            repRangeMin = 10,
            repRangeMax = 14,
            weightIncrement = 1.0,
            notes = "Full stretch at bottom, avoid swinging shoulders"
        )
    )

    val routines: List<RoutineEntity> = listOf(
        RoutineEntity(id = "rt_upper_hypertrophy", title = "Upper Strength & Hypertrophy", orderIndex = 0),
        RoutineEntity(id = "rt_lower_power", title = "Lower Power & Myo-Burn", orderIndex = 1),
        RoutineEntity(id = "rt_pull_arms", title = "Pull & Arms Focus", orderIndex = 2)
    )

    val routineExercises: List<RoutineExerciseEntity> = listOf(
        // Upper Strength & Hypertrophy
        RoutineExerciseEntity("re_1", "rt_upper_hypertrophy", "ex_incline_bench", 0, 3, 150, null),
        RoutineExerciseEntity("re_2", "rt_upper_hypertrophy", "ex_tbar_row", 1, 3, 120, null),
        RoutineExerciseEntity("re_3", "rt_upper_hypertrophy", "ex_lateral_raise", 2, 3, 75, "ss_arms_1"),
        RoutineExerciseEntity("re_4", "rt_upper_hypertrophy", "ex_incline_curl", 3, 3, 75, "ss_arms_1"),
        RoutineExerciseEntity("re_5", "rt_upper_hypertrophy", "ex_triceps_ext", 4, 3, 60, null),
        // Lower Power & Myo-Burn
        RoutineExerciseEntity("re_6", "rt_lower_power", "ex_hack_squat", 0, 3, 180, null),
        RoutineExerciseEntity("re_7", "rt_lower_power", "ex_lying_leg_curl", 1, 3, 90, null),
        // Pull & Arms Focus
        RoutineExerciseEntity("re_8", "rt_pull_arms", "ex_lat_pulldown", 0, 3, 120, null),
        RoutineExerciseEntity("re_9", "rt_pull_arms", "ex_tbar_row", 1, 3, 120, null),
        RoutineExerciseEntity("re_10", "rt_pull_arms", "ex_incline_curl", 2, 3, 75, null)
    )
}
