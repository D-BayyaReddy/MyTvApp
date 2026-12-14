package com.fitness.tv

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable fun Settings(owner:Owner, trainerSettings:@Composable ()->Unit={}){
    var unlocked by remember{mutableStateOf(false)}
    var pin by remember{mutableStateOf("")}
    var status by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    if(!unlocked){
        Copy(if(owner.get("credential").isEmpty()) "Set owner PIN" else "Owner access",32,bold=true)
        Copy("Enter 4–10 digits using the on-screen keyboard.")
        OutlinedTextField(pin,{pin=it.filter(Char::isDigit).take(10)},singleLine=true,visualTransformation=PasswordVisualTransformation(),label={Text("Owner PIN")})
        Action("Continue"){if(!busy){busy=true;val entered=pin;scope.launch{unlocked=withContext(Dispatchers.Default){owner.check(entered)};pin="";status=if(unlocked)"" else "Check your PIN";delay(1000);busy=false}}}
        Copy(status);return
    }
    Copy("Display settings",32,bold=true)
    trainerSettings()
    Copy("Manage YouTube videos in TV music on the admin dashboard.", 15, mist)
    DestinationEditor(owner)
    listOf(Triple("gym","Gym name","Fit Forge Studio TV"),Triple("welcome","Welcome message","Train at your own pace."),Triple("announcement","Floor announcement","Please return equipment after use.")).forEach{(key,label,fallback)->
        var value by remember{mutableStateOf(owner.get(key,fallback))}
        OutlinedTextField(value,{value=it.take(240)},label={Text(label)},singleLine=true)
        if(key=="announcement") Poster("Preview",owner.get("gym","Fit Forge Studio TV"),value)
        Action("Save "+label.lowercase()){owner.put(key,value.trim().ifBlank{fallback});status=label+" saved"}
    }
    Choice(owner,"idle","Idle timeout (seconds)",listOf("0","30","60","120","300","600"),"120")
    Choice(owner,"startup","Startup destination",listOf("Motivation playlist","Home","Live Gym"),"Motivation playlist")
    Choice(owner,"duration","Slide duration (seconds)",listOf("5","10","20","30","60"),"10")
    Choice(owner,"overlay","Clock and title",listOf("On","Off"),"On")
    Choice(owner,"order","Playlist order",listOf("Sequential","Shuffle"),"Sequential")
    Choice(owner,"slot","Direct video schedule",listOf("All day","Morning","Afternoon","Evening","Custom window"),"All day")
    var days by remember{mutableStateOf(DisplayWindow.read(owner).days)}
    Shelf("Custom schedule days",java.time.DayOfWeek.values().map{(if(it in days)"✓ " else "")+it.name.take(3)}){i->
        val day=java.time.DayOfWeek.values()[i]
        days=if(day in days)days-day else days+day
        owner.put("days",days.joinToString(","){it.value.toString()})
    }
    listOf("from" to "06:00","to" to "22:00").forEach{(key,default)->
        var value by remember{mutableStateOf(owner.get(key,default))}
        OutlinedTextField(value,{value=it.take(5)},singleLine=true,label={Text("Custom "+key+" (HH:mm)")})
        Action("Save "+key){if(runCatching{java.time.LocalTime.parse(value)}.isSuccess){owner.put(key,value);status="Time saved"}else status="Use a 24-hour time such as 08:30"}
    }
    var sources by remember{mutableStateOf(owner.get("media").lines().filter{it.isNotBlank()})}
    fun save(list:List<String>){sources=list.distinct();owner.put("media",sources.joinToString("\n"))}
    val ctx=LocalContext.current
    var logo by remember{mutableStateOf(owner.get("logo"))}
    val logoPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null) runCatching{
            ctx.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
            logo=uri.toString();owner.put("logo",logo)
        }.onFailure{status="Cannot retain access to this image"}
    }
    Action("Choose gym logo"){runCatching{logoPicker.launch(arrayOf("image/*"))}.onFailure{status="No file picker available on this TV"}}
    if(logo.isNotBlank()){
        coil.compose.AsyncImage(logo,"Gym logo",Modifier.size(70.dp))
        Action("Remove logo"){logo="";owner.put("logo","")}
    }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null){
        runCatching {ctx.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);save(sources+uri.toString())}.onFailure{status="Cannot retain access to this video"}
    }}
    Action("Add local video"){runCatching{picker.launch(arrayOf("video/*"))}.onFailure{status="No file picker available on this TV"}}
    var url by remember{mutableStateOf("")}
    OutlinedTextField(url,{url=it},label={Text("Licensed direct video HTTPS URL")},singleLine=true)
    Action("Add video"){val uri=Uri.parse(url.trim());if(uri.scheme=="https" && !uri.host.isNullOrBlank()){save(sources+uri.toString());url="";status="Video added"}else status="Enter a direct HTTPS media address"}
    sources.forEachIndexed{i,s->Copy("Video "+(i+1)+"   ·   "+(Uri.parse(s).lastPathSegment?:"Local video"));Row{
        if(i>0) Action("Move earlier"){val a=sources.toMutableList();java.util.Collections.swap(a,i,i-1);save(a)}
        Action("Remove"){save(sources-s)}
    }}
    Copy(status);Action("Lock settings"){unlocked=false;status=""}
}
@Composable private fun Choice(owner:Owner,key:String,title:String,options:List<String>,default:String){
    var v by remember{mutableStateOf(owner.get(key,default))}
    Shelf(title+"   ·   "+(if(key=="idle" && v=="0")"Disabled" else v),options){v=options[it];owner.put(key,v)}
}
@Composable fun Live(cat:Catalog,owner:Owner,active:Boolean,preferences:Map<String,Boolean> = emptyMap(),home:()->Unit){
    var index by remember{mutableIntStateOf(0)}
    var paused by remember{mutableStateOf(false)}
    var muted by remember{mutableStateOf(false)}
    var controls by remember{mutableStateOf(false)}
    var now by remember{mutableStateOf(LocalDateTime.now())}
    LaunchedEffect(active){while(active){now=LocalDateTime.now();delay(10000)}}
    val slot=when(now.hour){in 5..11->"Morning";in 12..16->"Afternoon";else->"Evening"}
    val schedule=remember{DisplayWindow.read(owner)}
    val selection=owner.get("slot","All day")
    val eligible=selection in listOf("All day",slot) || (selection=="Custom window" && schedule.includes(now))
    val videos=remember(eligible,preferences){if(eligible && preferences["videos"]!=false)owner.get("media").lines().filter{it.isNotBlank()} else emptyList()}
    val slides=remember(preferences){listOf("Floor announcement" to owner.get("announcement","Return equipment after your session."))+
        (if(preferences["education"]!=false) cat.tips.toList() else emptyList())}
    val count=slides.size+videos.size
    val current=Math.floorMod(index,count)
    fun next(){index=if(count>1 && owner.get("order")=="Shuffle")(current+(1 until count).random())%count else (current+1)%count}
    val video=videos.getOrNull(current-slides.size)
    val ctx=LocalContext.current
    val player=remember(video,active){if(video!=null && active)ExoPlayer.Builder(ctx).build() else null}
    val nextAction by rememberUpdatedState { next() }
    DisposableEffect(player){
        if(player!=null){player.addListener(object:Player.Listener{
            override fun onPlaybackStateChanged(state:Int){if(state==Player.STATE_ENDED)nextAction()}
            override fun onPlayerError(error:PlaybackException){nextAction()}
        });player.setMediaItem(MediaItem.fromUri(video!!));player.prepare()}
        onDispose{player?.release()}
    }
    SideEffect{player?.playWhenReady=!paused;player?.volume=if(muted)0f else 1f}
    LaunchedEffect(current,paused,active,video){if(!paused && active && video==null){delay(owner.get("duration","10").toLong()*1000);next()}}
    Box(Modifier.fillMaxSize().background(night)){
        if(player!=null) AndroidView(factory={PlayerView(it).apply{useController=false;isFocusable=false}},update={it.player=player},modifier=Modifier.fillMaxSize())
        else Column(Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal=48.dp).padding(bottom=60.dp)){
            val slide=slides.getOrNull(current)
            if(slide!=null)Poster(owner.get("gym","Fit Forge Studio TV")+"   /   Live",slide.first,slide.second)
        }
        if (owner.get("overlay","On") == "On") {
            Column(Modifier.align(Alignment.TopStart).padding(24.dp).background(night)
                .padding(horizontal = 12.dp, vertical = 8.dp)) {
                Copy(owner.get("gym", "Fit Forge Studio TV"), 17, bold = true)
                Copy(now.format(DateTimeFormatter.ofPattern("EEE d MMM  ·  HH:mm")), 13, mist)
            }
        }
        if (owner.get("logo").isNotBlank()) {
            coil.compose.AsyncImage(owner.get("logo"), "Gym logo", Modifier.align(Alignment.TopEnd).padding(24.dp).size(54.dp))
        }
        val focus = remember { FocusRequester() }
        LaunchedEffect(focus) { focus.requestFocus() }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(20.dp)) {
            PlaybackBar {
                Action(if (controls) "Hide controls" else "Controls", Modifier.focusRequester(focus)) { controls = !controls }
                if (controls) {
                    Action(if (paused) "Play" else "Pause", primary = true) { paused = !paused }
                    Action("Previous") { index = Math.floorMod(current - 1, count) }
                    Action("Next") { next() }
                    if (video != null) Action(if (muted) "Unmute" else "Mute") { muted = !muted }
                }
                Spacer(Modifier.weight(1f))
                Action("Dashboard", click = home)
            }
        }
    }
}
