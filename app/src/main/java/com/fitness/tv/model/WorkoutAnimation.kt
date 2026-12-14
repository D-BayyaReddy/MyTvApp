package com.fitness.tv.model

/**
 * Data model for workout exercises and animations from API Y.
 */
data class WorkoutAnimation(
    val id: String,
    val title: String,
    val targetMuscle: String,
    val durationOrReps: String,
    val animationUrl: String,
    val difficulty: String = "Intermediate"
)
