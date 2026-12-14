package com.fitness.tv

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

@Composable
internal fun TrainerStripFromApi(feed: JSONObject) {
    val calls = feed.optJSONArray("front_desk_calls") ?: JSONArray()
    val notices = feed.optJSONArray("trainer_statuses") ?: JSONArray()
    if (calls.length() + notices.length() == 0) return
    var elapsed by remember(feed) { mutableLongStateOf(0L) }
    LaunchedEffect(feed) {
        val received = SystemClock.elapsedRealtime()
        while (true) {
            delay(500)
            elapsed = SystemClock.elapsedRealtime() - received
        }
    }
    val lines = buildList {
        repeat(calls.length()) {
            add(calls.getJSONObject(it).optString("trainer") + " - Please attend the front desk now")
        }
        repeat(notices.length()) {
            val row = notices.getJSONObject(it)
            val seconds = row.optDouble("remaining_seconds",Double.NaN) - elapsed / 1000.0
            if (seconds <= 0) return@repeat
            val reason = row.optString("reason").takeIf { it.isNotBlank() }
            val timer = if (seconds.isFinite()) {
                val total = kotlin.math.ceil(seconds).toInt()
                "Back in %02d:%02d".format(total / 60, total % 60)
            } else null
            add(listOfNotNull(row.optString("trainer") + " is on " + row.optString("status"), reason, timer).joinToString(" - "))
        }
    }
    if (lines.isNotEmpty()) {
        Column(Modifier.fillMaxWidth().heightIn(max=100.dp).background(slate)
            .verticalScroll(rememberScrollState()).padding(horizontal=20.dp,vertical=7.dp)) {
            Copy(lines.joinToString("     /     "),16,forgeGold,true)
        }
    }
}

@Composable
internal fun QueueScreen(feed: JSONObject?, ended:(String)->Unit, signOut:(()->Unit)?, home:()->Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val history = remember { MusicHistory.get(context) }
    val videos = feed?.getJSONArray("videos")
    val requests = remember(feed) {
        List(videos?.length() ?: 0) { i ->
            val row = videos!!.getJSONObject(i)
            Clip(row.getString("id"), row.optString("title").ifBlank { "Gym request" })
        }
    }
    val remote = requests.firstOrNull()
    val queueId = videos?.optJSONObject(0)?.getString("queueId")
    val failed = remember { mutableStateListOf<String>() }
    var skipped by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    val rotation by produceState<PlaylistRotation?>(null) {
        value = withContext(Dispatchers.IO) {
            PlaylistRotation(playlist(context, Owner(context)).shuffled())
        }
    }
    // Preserve the player and ranking across five-second API refreshes.
    key(queueId, attempt, rotation) {
        val library = rotation
        val counts by produceState<Map<String,Plays>?>(null) {
            value = withContext(Dispatchers.IO) { history.snapshot() }
        }
        val plays = counts
        if(library == null || plays == null) {
            Copy("Loading playlist…",18,mist)
        } else {
            val local = remember(requests) {
                library.remaining(plays, requests, failed.toSet(), skipped)
            }
            Row(Modifier.fillMaxSize().background(night).padding(18.dp),
                horizontalArrangement=Arrangement.spacedBy(18.dp)) {
                Column(Modifier.weight(3f),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                        horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        Copy(if(remote == null) "Studio playlist" else "Gym queue",20,forgeGold,true)
                        Spacer(Modifier.weight(1f))
                        Action(if(feed == null) "Connect gym" else "Dashboard",click=home)
                        if(signOut != null) Action("Sign out",click=signOut)
                    }
                    val clip = remote ?: local.firstOrNull()
                    if(clip == null) {
                        Copy("No videos available",22,bold=true)
                        Action("Retry playlist") { failed.clear(); attempt++ }
                    } else {
                        val token = remember { queueId ?: UUID.randomUUID().toString() }
                        val playing = remote == null || feed!!.getBoolean("playing")
                        var done by remember { mutableStateOf(false) }
                        var requestFailed by remember { mutableStateOf(false) }
                        fun advance(error: Boolean) {
                            if(done) return
                            done = true
                            if(queueId != null) {
                                // A network timeout must not remove a gym request.
                                if(error) requestFailed=true else ended(queueId)
                            } else {
                                if(error) failed.add(clip.id)
                                skipped = clip.id
                                attempt++
                            }
                        }
                        EmbeddedClip(clip, Modifier.fillMaxWidth().weight(1f), {
                            history.record(clip.id, remote != null, token,
                                newRound = remote == null && plays[clip.id]?.inRound == true,
                                rotationId = library.rotationId(clip))
                        }, { advance(it) }, if(remote == null) null else playing) {
                            if(local.size > 1) Action("Next video") { advance(false) }
                        }
                        if(requestFailed) {
                            Copy("Request unavailable. Retry here or skip from the gym dashboard.",15,forgeGold)
                            Action("Retry request") { attempt++ }
                        } else {
                            Copy((if(playing) "Now playing  /  " else "Paused  /  ") + clip.title,16,bold=true)
                        }
                    }
                }
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Copy("Up next",18,forgeGold,true)
                    QueuePreview((requests + local).drop(1))
                }
            }
        }
    }
}

@Composable private fun QueuePreview(clips:List<Clip>) {
    LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        items(clips.size) { index ->
            val next = clips[index]
            Column(Modifier.focusable()) {
                AsyncImage("https://i.ytimg.com/vi/"+next.id+"/hqdefault.jpg",next.title,
                    Modifier.fillMaxWidth().aspectRatio(16f/9f),contentScale=ContentScale.Crop)
                Copy((index+1).toString()+". "+next.title,14)
            }
        }
    }
}
