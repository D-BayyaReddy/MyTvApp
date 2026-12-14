@file:Suppress("DEPRECATION")
package com.fitness.tv

import android.graphics.Movie
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private val client = OkHttpClient.Builder().callTimeout(12, TimeUnit.SECONDS).build()

private fun fetch(url: String, limit: Long): ByteArray {
    require(url.startsWith("https://"))
    return client.newCall(Request.Builder().url(url).build()).execute().use {
        check(it.isSuccessful && it.request.isHttps)
        val body = checkNotNull(it.body)
        check(!body.source().request(limit + 1))
        body.bytes()
    }
}

private fun loadDemo(id: String): Movie {
    val info = JSONObject(String(fetch(BuildConfig.EXERCISE_API + "/exercises/$id", 128000)))
        .getJSONObject("data")
    check(info.getString("exerciseId") == id)
    val gif = fetch(info.getString("gifUrl"), 8000000)
    return checkNotNull(Movie.decodeByteArray(gif, 0, gif.size)).also {
        check(it.duration() > 0 && it.width() > 0 && it.height() > 0)
    }
}

// Use a frame clock so pause and replay also work on API 26 TVs.
@Composable private fun DemoLoop(movie: Movie, playing: Boolean) {
    var elapsed by remember(movie) { mutableLongStateOf(0L) }
    LaunchedEffect(movie, playing) {
        if (playing) {
            var last = withFrameMillis { it }
            while (true) withFrameMillis { time ->
                elapsed = (elapsed + time - last) % movie.duration()
                last = time
            }
        }
    }
    Canvas(Modifier.fillMaxSize().padding(6.dp)) {
        val scale = minOf(size.width / movie.width(), size.height / movie.height())
        val canvas = drawContext.canvas.nativeCanvas
        canvas.save()
        canvas.translate((size.width - movie.width()*scale)/2, (size.height - movie.height()*scale)/2)
        canvas.scale(scale, scale)
        movie.setTime(elapsed.toInt())
        movie.draw(canvas, 0f, 0f)
        canvas.restore()
    }
}

@Composable fun MovementDemo(exercise: Exercise, active: Boolean) = key(exercise.name) {
    var step by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(true) }
    var replay by remember { mutableIntStateOf(0) }
    var retry by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    var movie by remember { mutableStateOf<Movie?>(null) }
    val available = exercise.demoId.isNotBlank() && BuildConfig.EXERCISE_API.isNotBlank()
    LaunchedEffect(retry) {
        if (available) {
            failed = false
            movie = withContext(Dispatchers.IO) { runCatching { loadDemo(exercise.demoId) }.getOrNull() }
            failed = movie == null
        }
    }
    val steps = exercise.steps
    Row(Modifier.fillMaxWidth().background(slate, RoundedCornerShape(16.dp)).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
        if (available) Box(Modifier.size(210.dp).background(if (movie == null) night else Color.White,
            RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            val loaded = movie
            if (loaded != null) key(replay) { DemoLoop(loaded, active && playing) }
            else if (failed) Action("Retry GIF") { retry++ }
            else Copy("Loading demo…", 15, mist)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Copy("STEP ${step+1} OF ${steps.size}", 14, forgeGold, true)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                steps.indices.forEach { i ->
                    Spacer(Modifier.weight(1f).height(4.dp).background(if (i <= step) forgeGold else night))
                }
            }
            Copy(steps[step], 22, bold = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Action(if (step == steps.lastIndex) "Start again" else "Next step", primary = true) {
                    step = (step+1) % steps.size
                }
                if (step > 0) Action("Previous") { step-- }
                if (movie != null) {
                    Action(if (playing) "Pause GIF" else "Play GIF") { playing = !playing }
                    Action("Replay") { replay++; playing = true }
                }
            }
            Copy(when {
                failed -> "GIF unavailable · Follow the steps at your own pace."
                movie != null -> "Full movement  ·  ExerciseDB by AscendAPI"
                else -> "Take your time. Repeat each step as often as you like."
            }, 14, mist)
        }
    }
}
