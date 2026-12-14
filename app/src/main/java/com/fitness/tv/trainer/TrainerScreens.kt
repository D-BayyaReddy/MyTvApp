package com.fitness.tv.trainer

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage

private val ink = Color(0xffedf4f8)
private val muted = Color(0xffb1c1ce)
private val panel = Color(0xff172735)
@Composable private fun Caption(s: String) = Text(s, color = muted, fontSize = 14.sp)
@Composable private fun Heading(s: String) = Text(s, color = ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
@Composable private fun Badge(t: Trainer) = Text("${t.status.icon}  ${t.status.label}", color = Color(t.status.tint), fontWeight = FontWeight.Bold)
@Composable private fun Portrait(t: Trainer) {
    Box(Modifier.size(52.dp).clip(CircleShape).background(Color(0xff304655)), contentAlignment = Alignment.Center) {
        Text(t.name.take(1), color = ink, fontSize = 23.sp)
        val connection = LocalTrainerConnection.current
        if (t.photo?.startsWith("/photos/")==true && connection!=null) {
            val request = connection.photo(t.photo)
            val image = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                .data(request.url.toString()).headers(request.headers)
                .diskCachePolicy(coil.request.CachePolicy.DISABLED).build()
            AsyncImage(image, t.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}
@Composable fun TrainerStrip(board: Board, connection: String, open: () -> Unit, select: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Heading("Trainer availability")
            Spacer(Modifier.width(18.dp))
            Button(onClick = open) { Text("Trainer Live") }
        }
        Caption("$connection  •  ${board.trainers.count { it.status == Availability.AVAILABLE }} available   /   ${board.trainers.count { it.current != null }} in session   /   ${board.trainers.count { it.status == Availability.ON_BREAK }} on break")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(board.trainers, key = { it.id }) { t ->
                OutlinedButton(onClick = { select(t.id) }) {
                    Portrait(t)
                    Spacer(Modifier.width(10.dp))
                    Column { Text(t.name, color = ink); Badge(t) }
                }
            }
        }
    }
}
@Composable fun TrainerPage(board: Board, connection: String, selected: String?, select: (String) -> Unit, setup: () -> Unit) {
    val trainers = board.trainers
    val detail = trainers.firstOrNull { it.id == selected }
    LazyColumn(Modifier.fillMaxSize().background(Color(0xff0c1722)).padding(horizontal = 40.dp),
        contentPadding = PaddingValues(vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Heading(detail?.name ?: "Trainer Live")
                Spacer(Modifier.weight(1f))
                Button(onClick = setup) { Text("Display settings") }
            }
            Caption("$connection   •   ${board.timezone}")
        }
        if (detail == null && selected != null) item { Caption("Trainer unavailable. Please contact reception.") }
        else if (detail == null) {
            item {
                Caption("${trainers.size} registered   •   ${trainers.count { it.shifts.isNotEmpty() }} scheduled   •   ${trainers.count { it.present }} present   •   ${trainers.count { it.status == Availability.ABSENT }} absent")
                Caption("${trainers.count { it.status == Availability.AVAILABLE }} available   •   ${trainers.count { it.status == Availability.IN_SESSION }} in session   •   ${trainers.count { it.status == Availability.ON_BREAK }} on break")
                Caption("Today's sessions   ${trainers.sumOf { board.today(it).size }} scheduled   /   ${trainers.sumOf { board.completed(it) }} completed   /   ${trainers.count { it.current != null }} active   /   ${trainers.sumOf { board.remaining(it) }} remaining")
            }
            if (trainers.isEmpty()) item { Caption("No trainers to display") }
            items(trainers, key = { it.id }) { t ->
                Surface(onClick = { select(t.id) }, color = panel, shape = RoundedCornerShape(14.dp)) { TrainerInfo(board,t) }
            }
        } else {
            item { TrainerInfo(board,detail) }
            detail.certifications?.let { item { Caption("Verified certifications   $it") } }
            if (detail.status != Availability.AVAILABLE) item {
                val other = trainers.firstOrNull { it.status == Availability.AVAILABLE }
                if (other == null) Caption("Please contact reception for assistance.")
                else OutlinedButton(onClick = { select(other.id) }) { Text("Available trainer   ·   ${other.name}") }
            }
            item { Heading("Today's schedule") }
            val schedule = board.today(detail)
            item { Caption("Next scheduled session   ${board.time(schedule.firstOrNull { it.state == SessionState.SCHEDULED && java.time.Instant.parse(it.start) >= java.time.Instant.parse(board.updated) }?.start)}") }
            if (schedule.isEmpty()) item { Caption("No sessions scheduled today") }
            items(schedule) { s ->
                Caption("${board.time(s.start)} – ${board.time(s.end)}     ${s.label}     ${s.state.name.lowercase().replace('_',' ')}")
            }
        }
    }
}
@Composable private fun TrainerInfo(board: Board, t: Trainer) {
    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Portrait(t)
        Column(Modifier.weight(1f)) {
            Text(t.name, color = ink, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
            Caption(listOfNotNull(t.designation,t.speciality,t.zone).filter { it.isNotBlank() }.joinToString("   ·   "))
            Caption("Shift   ${t.shifts.joinToString(" / ").ifBlank { "Unscheduled" }}")
            Caption("${board.today(t).size} scheduled   /   ${board.completed(t)} completed   /   ${board.remaining(t)} remaining")
        }
        Column {
            Badge(t)
            t.current?.let { s ->
                val number = board.today(t).indexOf(s) + 1
                Caption("${if (number > 0) "#$number   " else ""}${s.label}")
                Caption("Started ${board.time(s.actual)}   •   Est. finish ${board.time(s.estimate)}")
            }
            Caption("Expected availability   ${board.time(t.expected ?: t.current?.estimate)}")
            t.message?.let { Caption(it) }
            Caption("Updated   ${board.time(t.updated)}")
        }
    }
}
@Composable fun TrainerStatusOverlay(board: Board, trainer: Trainer) {
    Surface(color = Color(0xff172735), shape = RoundedCornerShape(12.dp)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Portrait(trainer)
            Column {
                Text((if (board.demo) "Demo   ·   " else "") + trainer.name, color = ink, fontWeight = FontWeight.Bold)
                Badge(trainer)
            }
            Column {
                trainer.current?.let { Caption(it.label) }
                val estimate = trainer.expected ?: trainer.current?.estimate
                if (estimate != null) Caption("Expected availability   ${board.time(estimate)}")
                else Caption("Updated   ${board.time(trainer.updated)}")
            }
        }
    }
}

