package com.fitness.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import java.time.LocalDateTime
import kotlinx.coroutines.delay
import com.fitness.tv.trainer.*

@Composable fun GymApp(cat:Catalog,owner:Owner,interaction:Long,active:Boolean,feed:org.json.JSONObject,ended:(String)->Unit,signOut:()->Unit,openStudio:Boolean=false){
    var page by rememberSaveable { mutableStateOf(if(openStudio) "Music selection" else owner.get("startup","Motivation playlist")) }
    var detail by rememberSaveable { mutableStateOf("") }
    var program by rememberSaveable { mutableIntStateOf(0) }
    var muscle by rememberSaveable { mutableStateOf("") }
    var exit by remember { mutableStateOf(false) }
    val ctx=LocalContext.current
    val connection=remember { TrainerConnection(ctx.applicationContext) }
    DisposableEffect(connection){ onDispose { connection.close() } }
    val rotation=remember(connection.generation){ OverlayRotation() }
    var trainerId by rememberSaveable { mutableStateOf<String?>(null) }
    var board by remember(connection.generation){ mutableStateOf(Board("UTC",java.time.Instant.EPOCH.toString(),emptyList(),false)) }
    var synced by remember(connection.generation){ mutableStateOf(false) }
    var link by remember(connection.generation){ mutableStateOf("Connecting") }
    LaunchedEffect(connection.generation,active){
        synced=false
        if(active) connection.observe { b,label,ok -> board=b;link=label;synced=ok }
    }
    val go:(String)->Unit={page=it;detail="";muscle="";trainerId=null}
    val back:()->Unit={when{trainerId!=null->trainerId=null;detail.isNotEmpty()->detail="";page!="Home"->go("Home");else->exit=true}}
    BackHandler { back() }
    if(exit) AlertDialog(onDismissRequest={exit=false},title={Text("Leave Fit Forge Studio TV?")},confirmButton={Action("Exit"){(ctx as? android.app.Activity)?.finish()}},dismissButton={Action("Stay"){exit=false}})
    LaunchedEffect(page,interaction,active){
        val timeout=owner.get("idle","120").toLong()
        if(active && timeout>0 && page !in listOf("Timers","Settings","Guided Workout","Live Gym","Music selection","Motivation playlist","Member feed")){
            delay(timeout*1000);go("Live Gym")
        }
    }
    if(page=="Member feed"){
        Column(Modifier.fillMaxSize().background(night).verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Action("Dashboard"){go("Home")}
                Action("TV music"){go("Music selection")}
                Action("Sign out",click=signOut)
            }
            Copy("Gym workout guides",25,forgeGold,true)
            val workouts = feed.optJSONArray("workouts")
            if(workouts==null || workouts.length()==0) Copy("No workouts scheduled.")
            else repeat(workouts.length()) { index ->
                val workout=workouts.getJSONObject(index)
                Copy(workout.optString("title"),20,bold=true)
                Copy(listOf("targetMuscle","durationOrReps","difficulty").map {
                    workout.optString(it)
                }.filter { it.isNotBlank() }.joinToString(" / "),16,mist)
                val image=workout.optString("animationUrl")
                if(image.startsWith("https://")) coil.compose.AsyncImage(image,workout.optString("title"),
                    Modifier.fillMaxWidth().height(260.dp).focusable())
            }
        }
        return
    }
    if(page in listOf("Motivation playlist","Music selection") ||
        (page=="Live Gym" && feed.getJSONArray("videos").length()>0)) {
        QueueScreen(feed, ended, signOut) { go("Home") }
        return
    }
    if(page=="Live Gym"){
        CompositionLocalProvider(LocalTrainerConnection provides connection){
            OverlayHost(board,"Live Gym",synced && active,rotation){ Live(cat,owner,active,board.preferences){go("Home")} }
        }
        return
    }
    val openExercise:(Exercise)->Unit={detail=it.name;owner.put("recent",it.name)}
    val first=remember { FocusRequester() }
    val railTarget=remember { page }
    val online=remember { mutableStateOf(true) }
    DisposableEffect(ctx){
        val manager=ctx.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        fun refresh(){online.value=manager.getNetworkCapabilities(manager.activeNetwork)?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)==true}
        val callback=object:android.net.ConnectivityManager.NetworkCallback(){
            override fun onCapabilitiesChanged(network:android.net.Network,caps:android.net.NetworkCapabilities){refresh()}
            override fun onLost(network:android.net.Network){refresh()}
        }
        refresh();manager.registerDefaultNetworkCallback(callback)
        onDispose{manager.unregisterNetworkCallback(callback)}
    }
    LaunchedEffect(page, first) {
        if (page == "Home" || page == railTarget) first.requestFocus()
    }
    val overlayScreen=when { detail.isNotEmpty()->"Exercise";page=="Fitness Hub"->"Education";page=="Announcements"->"Signage";page=="Home"->"Home";else->"" }
    CompositionLocalProvider(LocalTrainerConnection provides connection){
    OverlayHost(board,overlayScreen,synced && active && !exit,rotation){
    Row(Modifier.fillMaxSize().background(night)){
        StudioRail(page, railTarget, first, owner, go)
        key(page,detail){
            if(page=="Trainer Live") {
                TrainerPage(board,link,trainerId,{trainerId=it},{go("Settings")})
            } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start=25.dp,end=25.dp,top=16.dp,bottom=22.dp),verticalArrangement=Arrangement.spacedBy(13.dp)){
                StudioHeader(if (detail.isEmpty()) page else "Exercise guide", online.value, active)
                if(detail.isNotEmpty()){
                    val ex=cat.exercises.first{it.name==detail}
                    Poster(ex.level,ex.name,ex.muscle+"   /   "+ex.gear)
                    MovementDemo(ex,active)
                    InstagramTutorials(ex.name, active)
                    Copy("Coaching notes",16,forgeGold)
                    Copy("Move steadily, breathe throughout and choose a comfortable range. Ask a trainer to check your setup.")

                    Shelf("Related movements",cat.exercises.filter{it.muscle==ex.muscle && it!=ex}.map{it.name}){i->openExercise(cat.exercises.filter{it.muscle==ex.muscle && it!=ex}[i])}
                    Action("Back"){back()}
                } else when(page){
                    "Home"->{
                        val today = remember { LocalDateTime.now() }
                        val featured = today.dayOfYear % cat.programs.size
                        WorkoutHero(
                            program = cat.programs[featured],
                            welcome = owner.get("welcome", "Train at your own pace."),
                            start = { program = featured; go("Guided Workout") },
                            browse = { program = featured; go("Workout Programs") }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StudioCard("Live Gym", "Start the studio display", Icons.Outlined.LiveTv, Modifier.weight(1f)) { go("Live Gym") }
                            StudioCard("Exercises", "Learn each move step by step", Icons.Outlined.FitnessCenter, Modifier.weight(1f)) { go("Exercises") }
                            StudioCard("Timers", "Intervals, rest and stopwatch", Icons.Outlined.Timer, Modifier.weight(1f)) { go("Timers") }
                        }
                        Shelf("Beginner programs",cat.programs.take(6).map{it.name}){program=it;go("Workout Programs")}
                        Shelf("Popular exercises",cat.exercises.take(8).map{it.name}){openExercise(cat.exercises[it])}
                        val groups=cat.exercises.map{it.muscle}.distinct()
                        Shelf("By muscle group",groups){go("Exercises");muscle=groups[it]}
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StudioCard("TV music", "Play the admin queue", Icons.Outlined.PlayCircleOutline, Modifier.weight(1f)) { go("Music selection") }
                            StudioCard("Member feed", "Gym workout guides", Icons.Outlined.VideoLibrary, Modifier.weight(1f)) { go("Member feed") }
                        }
                        TrainerStrip(board,link,{go("Trainer Live")},{go("Trainer Live");trainerId=it})
                        val recent = cat.exercises.find { it.name == owner.get("recent") }
                        if (recent != null) Action("Recently viewed · " + recent.name) { openExercise(recent) }
                        Poster("Tip of the day", "On the gym floor", cat.tips.values.elementAt(today.dayOfYear % cat.tips.size))
                        Copy(owner.get("announcement", "Please return equipment after use."), 15, mist)
                    }
                    "Exercises","Muscle Explorer"->{
                        var query by rememberSaveable{mutableStateOf("")};var gear by rememberSaveable{mutableStateOf("")}
                        Copy(if(page=="Exercises")"Movement library" else "Explore by muscle",32,bold=true)
                        if(page=="Exercises" && query.isBlank() && gear.isBlank() && muscle.isBlank())
                            Shelf("New here? Start with a guided demo",cat.exercises.filter { it.level=="Beginner" && it.demoId.isNotBlank() }.take(5).map { it.name }) { i ->
                                openExercise(cat.exercises.filter { it.level=="Beginner" && it.demoId.isNotBlank() }[i])
                            }
                        if(page=="Muscle Explorer") AnatomyMap(muscle){muscle=it}
                        OutlinedTextField(query,{query=it}, modifier=Modifier.fillMaxWidth(), label={Text("Search exercises")},singleLine=true)
                        val groups=listOf("")+cat.exercises.map{it.muscle}.distinct()
                        Shelf("Muscle  ·  "+muscle.ifBlank{"All"},groups.map{it.ifBlank{"All muscles"}}){muscle=groups[it]}
                        val equipment=listOf("")+cat.exercises.map{it.gear}.distinct()
                        Shelf("Equipment  ·  "+gear.ifBlank{"All"},equipment.map{it.ifBlank{"All equipment"}}){gear=equipment[it]}
                        val results=cat.exercises.filter{it.name.contains(query,true) && (muscle==""||it.muscle==muscle) && (gear==""||it.gear==gear)}.sortedBy{it.name}
                        if(results.isEmpty()) Copy("No matching movements. Try another muscle or equipment filter.")
                        results.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                row.forEach { exercise ->
                                    StudioCard(exercise.name, "${exercise.muscle} · ${exercise.gear} · ${exercise.level}",
                                        Icons.Outlined.FitnessCenter, Modifier.weight(1f)) { openExercise(exercise) }
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                    "Workout Programs"->{
                        val p=cat.programs[program];Poster(p.level,p.name,p.steps.joinToString("  /  "){it.name})
                        Copy("Warm up with easy movement. Complete "+p.sets+" sets per movement, resting "+p.rest+" seconds between sets. Finish with an easy walk.")
                        Action("Start guided workout"){go("Guided Workout")}
                        cat.programs.groupBy{it.level}.forEach{(level,list)->Shelf(level,list.map{it.name}){program=cat.programs.indexOf(list[it])}}
                    }
                    "Guided Workout"->Session(cat.programs[program],active){go("Workout Programs")}
                    "Timers"->TimerScreen(active)
                    "Fitness Hub"->{
                        var topic by rememberSaveable{mutableStateOf(cat.tips.keys.first())}
                        Poster("Floor guide",topic,cat.tips.getValue(topic))
                        cat.tips.keys.forEach{title->Action(title){topic=title}}
                    }
                    "Announcements"->{GymLinks(owner);Poster("On the gym floor",owner.get("gym","Fit Forge Studio TV"),owner.get("announcement","Please return equipment after use."))}
                    "Settings"->{
                        Settings(owner) { PairTrainerDisplay(connection) }
                    }
                }
            }
        }
    }
    }
    }
}
