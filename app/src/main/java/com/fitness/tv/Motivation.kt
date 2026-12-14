package com.fitness.tv

import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.*
import java.util.UUID

@Composable fun PlaylistImport(owner:Owner){
    val ctx=LocalContext.current
    val scope=rememberCoroutineScope()
    var status by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)scope.launch{
            busy=true
            try{
                val count=withContext(Dispatchers.IO){
                    val json=ctx.contentResolver.openInputStream(uri)!!.bufferedReader().use{reader->
                        val buffer=CharArray(262145)
                        var length=0
                        while(length<buffer.size){
                            val n=reader.read(buffer,length,buffer.size-length)
                            if(n<0)break
                            length+=n
                        }
                        require(length<buffer.size){"Playlist is too large"}
                        String(buffer,0,length)
                    }
                    val clips=parseClips(json)
                    owner.put("youtubePlaylist",json)
                    clips.size
                }
                status="Imported "+count+" videos"
            }catch(e:Exception){status="Import failed. Check the videos array and HTTPS YouTube links."}
            finally{busy=false}
        }
    }
    Action("Import YouTube playlist JSON"){if(!busy)runCatching{picker.launch(arrayOf("application/json","text/*","application/octet-stream"))}.onFailure{status="This TV has no document picker"}}
    if(status.isNotEmpty())Copy(status)
    var showCounts by remember{mutableStateOf(false)}
    Action(if(showCounts)"Hide play counts" else "View play counts"){showCounts=!showCounts}
    if(showCounts){
        var rows by remember{mutableStateOf(emptyList<String>())}
        LaunchedEffect(status){
            rows=withContext(Dispatchers.IO){
                val plays=MusicHistory.get(ctx).snapshot()
                playlist(ctx,owner).map{clip->
                    val p=plays[clip.id] ?: Plays()
                    clip.title+"    ·    Automatic "+p.automatic+"    ·    Viewer-selected "+p.chosen
                }
            }
        }
        if(rows.isEmpty())Copy("No videos in the playlist.")
        rows.forEach{Copy(it,16)}
    }
}

@Composable fun Motivation(owner:Owner,active:Boolean,autoSlot:Boolean,continuous:Boolean=false,onExit:()->Unit){
    val ctx=LocalContext.current
    val clips=remember{runCatching{playlist(ctx,owner)}.getOrDefault(emptyList())}
    val db=remember{MusicHistory.get(ctx)}
    var id by rememberSaveable{mutableStateOf("")}
    var token by rememberSaveable{mutableStateOf("")}
    var manual by rememberSaveable{mutableStateOf(false)}
    var status by remember{mutableStateOf("")}
    var history by remember{mutableStateOf(emptyMap<String,Plays>())}
    val failedIds=remember{mutableStateListOf<String>()}
    fun start(clip:Clip,chosen:Boolean){
        id=clip.id;manual=chosen;token=UUID.randomUUID().toString();status=""
    }
    LaunchedEffect(token,id){
        history=withContext(Dispatchers.IO){db.snapshot()}
        if(autoSlot && id.isEmpty()){
            val next=if(continuous && token.isEmpty())clips.firstOrNull() else chooseClip(clips.filter{it.id !in failedIds},history)
            if(next==null)onExit() else start(next,false)
        }
    }
    val clip=clips.find{it.id==id}
    Column(Modifier.fillMaxSize().background(night).padding(horizontal = 24.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (clip == null) {
            if (autoSlot) {
                Copy("Loading playlist…", 18, mist)
            } else {
                StudioHeader("Motivation", online = true, active = active)
                Poster("Studio playlist", "YouTube motivation",
                    if (clips.isEmpty()) "Import a playlist in owner settings." else "${clips.size} videos")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val first = remember { FocusRequester() }
                    LaunchedEffect(first) { first.requestFocus() }
                    if (clips.isNotEmpty()) Action("Play recommendation", Modifier.focusRequester(first),
                        primary = true, icon = Icons.Outlined.PlayArrow) {
                        chooseClip(clips, history)?.let { start(it, false) }
                    }
                    Action("Dashboard", if (clips.isEmpty()) Modifier.focusRequester(first) else Modifier,
                        icon = Icons.Outlined.Home, click = onExit)
                }
                Shelf("Choose a video", clips.map { it.title }) { start(clips[it], true) }
                if (status.isNotBlank()) Copy(status, 16, mist)
            }
        }else key(token){
            val finish:(Boolean)->Unit={failed->
                if(continuous){
                    if(failed) failedIds.add(clip.id)
                    id=""
                }else if(autoSlot)onExit() else {id="";status=if(failed)"Video unavailable. Choose another video." else ""}
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Text(clip.title, Modifier.weight(1f), fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(12.dp))
                Copy("YouTube", 14, mist)
            }
            if (active) {
                EmbeddedClip(clip, Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(10.dp)),
                    { db.record(clip.id, manual, token) }, finish) {
                    if (continuous) {
                        if (clips.count { it.id !in failedIds } > 1) {
                            Action("Next video", icon = Icons.Outlined.SkipNext) {
                                val alternatives = clips.filter { it.id != clip.id && it.id !in failedIds }
                                chooseClip(alternatives, history)?.let { start(it, false) }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Action("Dashboard", icon = Icons.Outlined.Home, click = onExit)
                    } else {
                        Spacer(Modifier.weight(1f))
                        Action(if (autoSlot) "Continue Live Gym" else "Back to playlist") { finish(false) }
                    }
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}
@Composable internal fun EmbeddedClip(clip:Clip,modifier:Modifier,onStarted:()->Unit,onFinish:(Boolean)->Unit, remotePlaying:Boolean?=null, actions: @Composable RowScope.() -> Unit){
    val ctx=LocalContext.current
    val html=remember(clip.id){ctx.assets.open("youtube_player.html").bufferedReader().use{it.readText()}.replace("VIDEO_ID",clip.id).replace("INITIAL_PLAY", (remotePlaying != false).toString())}
    var view by remember{mutableStateOf<WebView?>(null)}
    var paused by remember{mutableStateOf(false)}
    val started by rememberUpdatedState(onStarted)
    val finish by rememberUpdatedState(onFinish)
    AndroidView(modifier=modifier,factory={context->
        WebView(context).apply{
            settings.javaScriptEnabled=true
            settings.allowFileAccess=false
            settings.allowContentAccess=false
            settings.mediaPlaybackRequiresUserGesture=false
            webViewClient=object:WebViewClient(){
                override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest)=request.isForMainFrame
            }
            loadDataWithBaseURL("https://"+context.packageName+"/",html,"text/html","utf-8",null)
            view=this
        }
    },onRelease={it.stopLoading();it.destroy()})
    val requested by rememberUpdatedState(remotePlaying)
    LaunchedEffect(view){
        val web=view ?: return@LaunchedEffect
        var counted=false
        var waiting=0
        var applied:Boolean?=null
        while(isActive){
            delay(500)
            if (requested != null && applied != requested) {
                val desired = requested == true
                val result = suspendCancellableCoroutine<String> { continuation ->
                    web.evaluateJavascript("window.setPlaying && window.setPlaying($desired)") {
                        if (continuation.isActive) continuation.resumeWith(Result.success(it))
                    }
                }
                if (result == "true") applied = desired
            }
            if (requested == false) continue
            val flags=suspendCancellableCoroutine<String>{continuation->
                web.evaluateJavascript("(window.started?1:0)+(window.finished?2:0)+(window.failed?4:0)"){if(continuation.isActive)continuation.resumeWith(Result.success(it))}
            }.toIntOrNull() ?: 0
            if(flags and 1 !=0 && !counted){counted=true;started()}
            if(flags and 6 !=0 || (!counted && !paused && ++waiting>=60)){
                finish(flags and 4 !=0 || !counted);break
            }
        }
    }
    if (remotePlaying != null) return
    val focus = remember { FocusRequester() }
    LaunchedEffect(focus) { focus.requestFocus() }
    PlaybackBar {
        Action(if (paused) "Resume" else "Pause", Modifier.focusRequester(focus), primary = true,
            icon = if (paused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause) {
            paused = !paused
            view?.evaluateJavascript("window.setPlaying && window.setPlaying(${!paused})", null)
        }
        actions()
    }
}

