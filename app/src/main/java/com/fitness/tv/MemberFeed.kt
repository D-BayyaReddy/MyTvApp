package com.fitness.tv

import android.content.Context
import java.util.UUID
import java.util.concurrent.TimeUnit
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

internal object GymFlowClient {
    private val client = OkHttpClient.Builder().followRedirects(false).callTimeout(7, TimeUnit.SECONDS).build()

    private suspend fun send(request: Request): JSONObject = withContext(Dispatchers.IO) {
        client.newCall(request).execute().use { response ->
            if (response.code in 400..499) throw AccessDenied(response.code)
            if (!response.isSuccessful) throw IOException("Fit Forge Studio returned HTTP ${response.code}")
            JSONObject(response.body!!.string())
        }
    }

    suspend fun login(username: String, password: String): JSONObject {
        val body = JSONObject().put("username", username.trim()).put("password", password).put("purpose","tv")
        return send(Request.Builder().url("${BuildConfig.GYM_FLOW_API}/auth/login")
            .post(body.toString().toRequestBody("application/json".toMediaType())).build())
    }

    class AccessDenied(val code:Int): IOException()

    suspend fun feed(token: String, gym: String, device: String, ended:String?): JSONObject {
        fun request() = Request.Builder().url("${BuildConfig.GYM_FLOW_API}/tv/feed")
            .header("Authorization", "Bearer $token").header("X-Gym-UUID", gym)
            .header("X-TV-Device-ID", device).header("Cache-Control","no-store")
        if (ended != null) {
            val body = JSONObject().put("action","ended").put("queueId",ended)
            send(request().post(body.toString().toRequestBody("application/json".toMediaType())).build())
        }
        val result = send(request().build())
        require(result.getString("gym_uuid") == gym)
        val videos = result.getJSONArray("videos")
        result.getBoolean("playing")
        repeat(videos.length()) {
            val video = videos.getJSONObject(it)
            require(Regex("[a-zA-Z0-9_-]{11}").matches(video.getString("id")))
            video.getString("queueId")
        }
        return result
    }
}

@Composable
fun MemberFeed(active: Boolean, leave: () -> Unit,
               content: @Composable (JSONObject, (String)->Unit, ()->Unit)->Unit) {
    val context = LocalContext.current
    var localMusic by remember { mutableStateOf(Owner(context).get("startup","Motivation playlist") in
        listOf("Motivation playlist","Music selection")) }
    val device = remember {
        val prefs = context.getSharedPreferences("tv_pairing", Context.MODE_PRIVATE)
        prefs.getString("installation",null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString("installation",it).apply()
        }
    }
    var pending by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var session by remember { mutableStateOf<JSONObject?>(null) }
    var gymId by remember { mutableStateOf("") }
    var feed by remember { mutableStateOf<JSONObject?>(null) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val gyms = session?.getJSONArray("memberships")

    fun signOut() {
        session = null
        feed = null
        pending = null
        gymId = ""
        message = ""
    }
    LaunchedEffect(gymId, active, pending) {
        if (!active || gymId.isEmpty()) {
            feed = null
            return@LaunchedEffect
        }
        while (isActive) {
            try {
                feed = GymFlowClient.feed(session!!.getString("token"), gymId, device, pending)
                message = ""
                pending = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: GymFlowClient.AccessDenied) {
                signOut()
                message = when(e.code) {
                    409 -> "Another TV is paired. Check platform settings."
                    401 -> "Session expired. Sign in again."
                    else -> "TV paused. Check gym membership and TV access."
                }
                return@LaunchedEffect
            } catch (e: Exception) {
                feed = null
                message = "TV paused. Reconnecting to the gym..."
            }
            delay(5000)
        }
    }
    if (!active) return
    if (localMusic && session == null) {
        BackHandler { localMusic = false }
        QueueScreen(null, {}, null) { localMusic = false }
        return
    }
    val current = feed
    if (current != null && gymId.isNotEmpty()) {
        key(gymId) {
            Column(Modifier.fillMaxSize().background(night)) {
                TrainerStripFromApi(current)
                Box(Modifier.weight(1f)) {
                    content(current, { pending = it }, ::signOut)
                }
            }
        }
        return
    }
    BackHandler { if (session != null) signOut() else leave() }
    Column(Modifier.fillMaxSize().background(night).padding(24.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Action(if (session == null) "Back" else "Sign out", click = { if(session != null) signOut() else leave() })
            if (session == null && !busy) Action("Studio playlist") { localMusic = true }
            if (gymId.isNotEmpty()) Action("Change gym") { gymId = ""; pending = null; message = "" }
            if (message.isNotBlank()) Copy(message, 16, mist)
        }
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Copy("Fit Forge Studio TV", 26, forgeGold, true)
            if (gyms == null) {
                OutlinedTextField(username, { username = it }, label = { Text("Username") }, singleLine = true)
                OutlinedTextField(password, { password = it }, label = { Text("Password") },
                    singleLine = true, visualTransformation = PasswordVisualTransformation())
                Action(if (busy) "Signing in…" else "Sign in") {
                    if (!busy && username.isNotBlank() && password.isNotBlank()) {
                        busy = true
                        message = ""
                        scope.launch {
                            try {
                                val result = GymFlowClient.login(username, password)
                                val choices = result.getJSONArray("memberships")
                                if (choices.length() == 0) message = "No active membership"
                                else {
                                    session = result
                                    if (choices.length() == 1) gymId = choices.getJSONObject(0).getString("gym_uuid")
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                message = "Sign-in failed. Check credentials and connection."
                            } finally {
                                password = ""
                                busy = false
                            }
                        }
                    }
                }
            } else if (gymId.isEmpty()) {
                Copy("Choose your gym")
                repeat(gyms.length()) { index ->
                    val gym = gyms.getJSONObject(index)
                    Action(gym.getString("gym_name")) { gymId = gym.getString("gym_uuid"); message = "" }
                }
            } else Copy("Loading feed…")
        }
    }
}

