package com.fitness.tv.model

/**
 * Data model for daily motivational videos from Source X.
 */
data class MotivationalVideo(
    val id: String,
    val title: String,
    val speakerOrChannel: String,
    val durationText: String,
    val videoUrl: String,
    val thumbnailUrl: String,
    val tag: String = "Motivation"
)
