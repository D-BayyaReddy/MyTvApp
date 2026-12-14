package com.fitness.tv.trainer

import android.content.Context
import android.os.SystemClock
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.room.Room
import com.fitness.tv.Action
import com.fitness.tv.Copy
import com.fitness.tv.BuildConfig
import com.google.gson.Gson
import com.google.gson.JsonParser
import kotlinx.coroutines.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URI
import java.time.Instant
import java.util.concurrent.TimeUnit

interface TrainerDisplaySource {
    suspend fun observe(update: (Board, String, Boolean) -> Unit)
}
private val gson = Gson()
private val emptyBoard = Board("UTC", Instant.EPOCH.toString(), emptyList(), false)

class TrainerConnection(context: Context) : TrainerDisplaySource {
    private val prefs = context.getSharedPreferences("trainer_device", Context.MODE_PRIVATE)
    private val cache = Room.databaseBuilder(context.applicationContext,DisplayCache::class.java,"trainer-display.db").build()
    private val client = OkHttpClient.Builder().readTimeout(35,TimeUnit.SECONDS).followRedirects(false).build()
    var generation by mutableIntStateOf(0)
        private set
    private val lock = Any()
    fun close() { client.dispatcher.cancelAll(); cache.close() }
    fun photo(path: String): okhttp3.Request = request(path).build()
    private fun request(path: String) = Request.Builder().url(prefs.getString("url","")!! + path)
        .header("Authorization","Bearer " + prefs.getString("token",""))
    suspend fun pair(endpoint: String, code: String) {
        val uri = URI(endpoint.trim().trimEnd('/'))
        require(uri.host != null && uri.rawUserInfo == null && uri.rawQuery == null && uri.rawFragment == null &&
            uri.rawPath.isNullOrEmpty() && (uri.scheme=="https" || BuildConfig.DEBUG && uri.scheme=="http" && uri.host=="10.0.2.2")) { "Enter an HTTPS server address" }
        withContext(Dispatchers.IO) {
            val body = gson.toJson(mapOf("code" to code.trim())).toRequestBody("application/json".toMediaType())
            client.newCall(Request.Builder().url("$uri/api/pair").post(body).build()).execute().use {
                require(it.isSuccessful) { "Pairing failed. Check the code and its expiry." }
                val token = JsonParser.parseString(it.body!!.string()).asJsonObject.get("token").asString
                synchronized(lock) {
                    cache.store().clear()
                    check(prefs.edit().putString("url",uri.toString()).putString("token",token).commit())
                }
            }
        }
        generation++
    }
    override suspend fun observe(update: (Board,String,Boolean)->Unit) {
        val identity = prefs.getString("token",null)
        if (identity == null) {
            if(BuildConfig.DEBUG) update(sampleBoard(),"Demonstration • Sample trainers",true)
            else update(emptyBoard,"Pair this display in owner settings",false)
            return
        }
        var board = emptyBoard
        fun parse(raw: String): Board {
            val json = JsonParser.parseString(raw).asJsonObject
            val config = gson.toJsonTree(OverlayConfig()).asJsonObject
            json.getAsJsonObject("overlays")?.entrySet()?.forEach { (k,v) -> config.add(k,v) }
            json.add("overlays",config)
            return gson.fromJson(json,Board::class.java)
        }
        var revision = -1L
        val saved = withContext(Dispatchers.IO) { cache.store().read() }
        if (saved != null) board = parse(saved)
        fun stale() = if (board.updated==Instant.EPOCH.toString()) "Waiting for trainer service" else "Possibly outdated • Last synced " + board.updated.substringBefore('.').replace('T',' ') + " UTC"
        update(board,stale(),false)
        var retry = 1000L
        while (currentCoroutineContext().isActive) {
            try {
                val raw = withContext(Dispatchers.IO) {
                    client.newCall(request("/api/display?since=$revision").build()).execute().use { response ->
                        if (response.code in listOf(401,403)) throw SecurityException()
                        check(response.isSuccessful)
                        response.body!!.string()
                    }
                }
                board = parse(raw)
                revision = JsonParser.parseString(raw).asJsonObject.get("revision").asLong
                withContext(Dispatchers.IO) {
                    synchronized(lock) {
                        if (prefs.getString("token",null)==identity) cache.store().save(DisplayCache.Snapshot().also { it.payload=raw })
                    }
                }
                update(board,if (board.demo) "Connected demo • Sample records" else "Live",true)
                retry = 1000L
            } catch (e: CancellationException) { throw e }
            catch (_: SecurityException) {
                withContext(Dispatchers.IO) { synchronized(lock) { if (prefs.getString("token",null)==identity) cache.store().clear() } }
                update(emptyBoard,"Device access expired • Pair again",false)
                return
            } catch (_: Exception) {
                update(board,stale(),false)
                revision = -1
                delay(retry)
                retry = (retry*2).coerceAtMost(15000)
            }
        }
    }
}

val LocalTrainerConnection = staticCompositionLocalOf<TrainerConnection?> { null }
@Composable fun PairTrainerDisplay(connection: TrainerConnection) {
    var url by remember { mutableStateOf(if(BuildConfig.DEBUG) "http://10.0.2.2:8765" else "https://") }
    var code by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    Copy("Trainer Live pairing",22,bold=true)
    OutlinedTextField(url,{url=it},label={Text("Trainer Connect server")},singleLine=true)
    OutlinedTextField(code,{code=it},label={Text("One-time TV code")},singleLine=true)
    Action("Pair display") { scope.launch {
        result = "Connecting…"
        try { connection.pair(url,code); code=""; result="Display paired" }
        catch (e:Exception) { result=e.message ?: "Could not pair display" }
    } }
    if(result.isNotBlank()) Copy(result)
}
@Composable fun OverlayHost(board: Board, screen: String, enabled: Boolean, rotation: OverlayRotation, content: @Composable () -> Unit) {
    val latest by rememberUpdatedState(board)
    var shown by remember(screen) { mutableStateOf<String?>(null) }
    LaunchedEffect(board) { rotation.observe(board) }
    LaunchedEffect(screen,enabled) {
        shown=null
        if(!enabled || screen.isEmpty()) return@LaunchedEffect
        delay(latest.overlays.interval.coerceAtLeast(15)*1000L)
        while(true) {
            val t=rotation.next(latest,screen,SystemClock.elapsedRealtime()/1000)
            if(t!=null) {
                shown=t.id
                delay(latest.overlays.duration.coerceIn(3,30)*1000L)
                shown=null
            }
            delay(1000)
        }
    }
    Box(Modifier.fillMaxSize()) {
        val band = enabled && screen in board.overlays.screens && screen in listOf("Video","Live Gym","Exercise","Education","Signage")
        Box(Modifier.fillMaxSize().padding(bottom=if(band) 78.dp else 0.dp)) { content() }
        val trainer=board.trainers.find { it.id==shown && it.status.name in board.overlays.statuses }
        var lastVisible by remember(screen) { mutableStateOf<Trainer?>(null) }
        SideEffect { if(trainer!=null) lastVisible=trainer }
        AnimatedVisibility(enabled && screen in board.overlays.screens && trainer!=null,
            Modifier.align(if(board.overlays.position=="right") Alignment.BottomEnd else Alignment.BottomStart)
                .padding(horizontal=32.dp,vertical=6.dp),enter=fadeIn()+slideInVertically { it/2 },exit=fadeOut()) {
            val visible = trainer ?: lastVisible?.let { previous -> board.trainers.find { it.id==previous.id } }
            if(visible!=null) TrainerStatusOverlay(board,visible)
        }
    }
}

