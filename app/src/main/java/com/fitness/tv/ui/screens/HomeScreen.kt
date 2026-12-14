package com.fitness.tv.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.*
import org.json.JSONObject
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitness.tv.model.MotivationalVideo
import com.fitness.tv.model.WorkoutAnimation
import com.fitness.tv.ui.components.VideoCard
import com.fitness.tv.ui.components.WorkoutCard
import com.fitness.tv.ui.theme.BackgroundDark
import com.fitness.tv.ui.theme.BrandPrimary
import com.fitness.tv.ui.theme.BrandSecondary
import com.fitness.tv.ui.theme.TextGray
import com.fitness.tv.ui.theme.TextWhite

/**
 * Main Android TV Home Dashboard
 * Displays Daily Motivational Videos (Source X) and Workout Animations (API Y).
 */
@Composable
fun HomeScreen(
    feed: JSONObject,
    modifier: Modifier = Modifier,
    onVideoSelected: (MotivationalVideo) -> Unit = {},
    onWorkoutSelected: (WorkoutAnimation) -> Unit = {}
) {
    val motivationalVideos = remember(feed) {
        val videos = feed.getJSONArray("videos")
        List(videos.length()) { i ->
            val v = videos.getJSONObject(i)
            MotivationalVideo(v.getString("id"), v.getString("title"), v.optString("speakerOrChannel"),
                v.optString("durationText"), v.getString("videoUrl"), v.optString("thumbnailUrl"), v.optString("tag"))
        }
    }
    val workoutAnimations = remember(feed) {
        val exercises = feed.getJSONArray("workouts")
        List(exercises.length()) { i ->
            val w = exercises.getJSONObject(i)
            WorkoutAnimation(w.getString("id"), w.getString("title"), w.optString("targetMuscle"),
                w.optString("durationOrReps"), w.getString("animationUrl"), w.optString("difficulty"))
        }
    }
    val status = if (motivationalVideos.isEmpty() && workoutAnimations.isEmpty()) "No content scheduled" else "Feed synced"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .padding(horizontal = 48.dp, vertical = 24.dp)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(28.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // App Header & TV Banner
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "FITNESS",
                                color = BrandPrimary,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "TV",
                                color = BrandSecondary,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 2.sp
                            )
                        }
                        Text(
                            text = "Daily Motivation & Guided Workout Animations",
                            color = TextGray,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    // Setup Status Pill
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF1B2A38), RoundedCornerShape(8.dp))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = status,
                            color = BrandPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Section 1: Daily Motivational Videos (Source X)
            item {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(20.dp)
                                .background(BrandPrimary, RoundedCornerShape(2.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Daily Motivational Videos",
                            color = TextWhite,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                    ) {
                        items(motivationalVideos) { video ->
                            VideoCard(
                                video = video,
                                onSelect = onVideoSelected
                            )
                        }
                    }
                }
            }

            // Section 2: Workout Animations (API Y)
            item {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(20.dp)
                                .background(BrandSecondary, RoundedCornerShape(2.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Workout Animations & Exercises",
                            color = TextWhite,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                    ) {
                        items(workoutAnimations) { workout ->
                            WorkoutCard(
                                workout = workout,
                                onSelect = onWorkoutSelected
                            )
                        }
                    }
                }
            }
        }
    }
}
