package com.fitnesstracker.app.data.local

import com.fitnesstracker.app.domain.model.Equipment
import com.fitnesstracker.app.domain.model.MuscleGroup

data class SeedExercise(
    val name: String,
    val muscleGroup: MuscleGroup,
    val equipment: Equipment
)

/**
 * 80 curated strength exercises covering every MuscleGroup and Equipment type.
 */
object SeedExercises {
    val all: List<SeedExercise> = listOf(
        // Chest (9)
        SeedExercise("Barbell Bench Press", MuscleGroup.CHEST, Equipment.BARBELL),
        SeedExercise("Incline Barbell Bench Press", MuscleGroup.CHEST, Equipment.BARBELL),
        SeedExercise("Decline Barbell Bench Press", MuscleGroup.CHEST, Equipment.BARBELL),
        SeedExercise("Dumbbell Bench Press", MuscleGroup.CHEST, Equipment.DUMBBELL),
        SeedExercise("Incline Dumbbell Press", MuscleGroup.CHEST, Equipment.DUMBBELL),
        SeedExercise("Dumbbell Fly", MuscleGroup.CHEST, Equipment.DUMBBELL),
        SeedExercise("Cable Chest Fly", MuscleGroup.CHEST, Equipment.CABLE),
        SeedExercise("Machine Chest Press", MuscleGroup.CHEST, Equipment.MACHINE),
        SeedExercise("Push-Up", MuscleGroup.CHEST, Equipment.BODYWEIGHT),

        // Back (10)
        SeedExercise("Barbell Deadlift", MuscleGroup.BACK, Equipment.BARBELL),
        SeedExercise("Bent-Over Barbell Row", MuscleGroup.BACK, Equipment.BARBELL),
        SeedExercise("Pendlay Row", MuscleGroup.BACK, Equipment.BARBELL),
        SeedExercise("Pull-Up", MuscleGroup.BACK, Equipment.BODYWEIGHT),
        SeedExercise("Chin-Up", MuscleGroup.BACK, Equipment.BODYWEIGHT),
        SeedExercise("Lat Pulldown", MuscleGroup.BACK, Equipment.CABLE),
        SeedExercise("Seated Cable Row", MuscleGroup.BACK, Equipment.CABLE),
        SeedExercise("Single-Arm Dumbbell Row", MuscleGroup.BACK, Equipment.DUMBBELL),
        SeedExercise("Chest-Supported Row", MuscleGroup.BACK, Equipment.MACHINE),
        SeedExercise("Face Pull", MuscleGroup.BACK, Equipment.CABLE),

        // Shoulders (9)
        SeedExercise("Overhead Press", MuscleGroup.SHOULDERS, Equipment.BARBELL),
        SeedExercise("Seated Dumbbell Shoulder Press", MuscleGroup.SHOULDERS, Equipment.DUMBBELL),
        SeedExercise("Arnold Press", MuscleGroup.SHOULDERS, Equipment.DUMBBELL),
        SeedExercise("Dumbbell Lateral Raise", MuscleGroup.SHOULDERS, Equipment.DUMBBELL),
        SeedExercise("Cable Lateral Raise", MuscleGroup.SHOULDERS, Equipment.CABLE),
        SeedExercise("Rear Delt Fly", MuscleGroup.SHOULDERS, Equipment.DUMBBELL),
        SeedExercise("Reverse Pec Deck", MuscleGroup.SHOULDERS, Equipment.MACHINE),
        SeedExercise("Upright Row", MuscleGroup.SHOULDERS, Equipment.BARBELL),
        SeedExercise("Band Pull-Apart", MuscleGroup.SHOULDERS, Equipment.BAND),

        // Biceps (7)
        SeedExercise("Barbell Curl", MuscleGroup.BICEPS, Equipment.BARBELL),
        SeedExercise("EZ-Bar Curl", MuscleGroup.BICEPS, Equipment.BARBELL),
        SeedExercise("Dumbbell Curl", MuscleGroup.BICEPS, Equipment.DUMBBELL),
        SeedExercise("Hammer Curl", MuscleGroup.BICEPS, Equipment.DUMBBELL),
        SeedExercise("Incline Dumbbell Curl", MuscleGroup.BICEPS, Equipment.DUMBBELL),
        SeedExercise("Preacher Curl", MuscleGroup.BICEPS, Equipment.MACHINE),
        SeedExercise("Cable Curl", MuscleGroup.BICEPS, Equipment.CABLE),

        // Triceps (7)
        SeedExercise("Close-Grip Bench Press", MuscleGroup.TRICEPS, Equipment.BARBELL),
        SeedExercise("Dip", MuscleGroup.TRICEPS, Equipment.BODYWEIGHT),
        SeedExercise("Tricep Pushdown", MuscleGroup.TRICEPS, Equipment.CABLE),
        SeedExercise("Rope Overhead Tricep Extension", MuscleGroup.TRICEPS, Equipment.CABLE),
        SeedExercise("Skull Crusher", MuscleGroup.TRICEPS, Equipment.BARBELL),
        SeedExercise("Dumbbell Overhead Extension", MuscleGroup.TRICEPS, Equipment.DUMBBELL),
        SeedExercise("Cable Kickback", MuscleGroup.TRICEPS, Equipment.CABLE),

        // Quads (9)
        SeedExercise("Barbell Back Squat", MuscleGroup.QUADS, Equipment.BARBELL),
        SeedExercise("Front Squat", MuscleGroup.QUADS, Equipment.BARBELL),
        SeedExercise("Goblet Squat", MuscleGroup.QUADS, Equipment.KETTLEBELL),
        SeedExercise("Leg Press", MuscleGroup.QUADS, Equipment.MACHINE),
        SeedExercise("Hack Squat", MuscleGroup.QUADS, Equipment.MACHINE),
        SeedExercise("Leg Extension", MuscleGroup.QUADS, Equipment.MACHINE),
        SeedExercise("Bulgarian Split Squat", MuscleGroup.QUADS, Equipment.DUMBBELL),
        SeedExercise("Walking Lunge", MuscleGroup.QUADS, Equipment.DUMBBELL),
        SeedExercise("Step-Up", MuscleGroup.QUADS, Equipment.DUMBBELL),

        // Hamstrings (6)
        SeedExercise("Romanian Deadlift", MuscleGroup.HAMSTRINGS, Equipment.BARBELL),
        SeedExercise("Dumbbell Romanian Deadlift", MuscleGroup.HAMSTRINGS, Equipment.DUMBBELL),
        SeedExercise("Stiff-Leg Deadlift", MuscleGroup.HAMSTRINGS, Equipment.BARBELL),
        SeedExercise("Lying Leg Curl", MuscleGroup.HAMSTRINGS, Equipment.MACHINE),
        SeedExercise("Seated Leg Curl", MuscleGroup.HAMSTRINGS, Equipment.MACHINE),
        SeedExercise("Nordic Hamstring Curl", MuscleGroup.HAMSTRINGS, Equipment.BODYWEIGHT),

        // Glutes (6)
        SeedExercise("Barbell Hip Thrust", MuscleGroup.GLUTES, Equipment.BARBELL),
        SeedExercise("Glute Bridge", MuscleGroup.GLUTES, Equipment.BODYWEIGHT),
        SeedExercise("Cable Pull-Through", MuscleGroup.GLUTES, Equipment.CABLE),
        SeedExercise("Kettlebell Swing", MuscleGroup.GLUTES, Equipment.KETTLEBELL),
        SeedExercise("Sumo Deadlift", MuscleGroup.GLUTES, Equipment.BARBELL),
        SeedExercise("Banded Glute Kickback", MuscleGroup.GLUTES, Equipment.BAND),

        // Calves (4)
        SeedExercise("Standing Calf Raise", MuscleGroup.CALVES, Equipment.MACHINE),
        SeedExercise("Seated Calf Raise", MuscleGroup.CALVES, Equipment.MACHINE),
        SeedExercise("Donkey Calf Raise", MuscleGroup.CALVES, Equipment.MACHINE),
        SeedExercise("Single-Leg Calf Raise", MuscleGroup.CALVES, Equipment.BODYWEIGHT),

        // Core (8)
        SeedExercise("Plank", MuscleGroup.CORE, Equipment.BODYWEIGHT),
        SeedExercise("Hanging Leg Raise", MuscleGroup.CORE, Equipment.BODYWEIGHT),
        SeedExercise("Cable Crunch", MuscleGroup.CORE, Equipment.CABLE),
        SeedExercise("Ab Wheel Rollout", MuscleGroup.CORE, Equipment.OTHER),
        SeedExercise("Russian Twist", MuscleGroup.CORE, Equipment.KETTLEBELL),
        SeedExercise("Side Plank", MuscleGroup.CORE, Equipment.BODYWEIGHT),
        SeedExercise("Dead Bug", MuscleGroup.CORE, Equipment.BODYWEIGHT),
        SeedExercise("Pallof Press", MuscleGroup.CORE, Equipment.BAND),

        // Full Body (5)
        SeedExercise("Power Clean", MuscleGroup.FULL_BODY, Equipment.BARBELL),
        SeedExercise("Thruster", MuscleGroup.FULL_BODY, Equipment.BARBELL),
        SeedExercise("Kettlebell Turkish Get-Up", MuscleGroup.FULL_BODY, Equipment.KETTLEBELL),
        SeedExercise("Farmer's Carry", MuscleGroup.FULL_BODY, Equipment.DUMBBELL),
        SeedExercise("Battle Ropes", MuscleGroup.FULL_BODY, Equipment.OTHER)
    )
}
