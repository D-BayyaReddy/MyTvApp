package com.fitness.tv

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable private fun elapsedSeconds(start:Long,bank:Long,active:Boolean):Int{
    var now by remember(start,bank){mutableLongStateOf(SystemClock.elapsedRealtime())}
    LaunchedEffect(start,active){while(start>0 && active){now=SystemClock.elapsedRealtime();delay(150)}}
    return ((bank+if(start>0)(now-start).coerceAtLeast(0) else 0)/1000).toInt()
}
private fun digits(seconds:Int)="%02d:%02d".format(seconds/60,seconds%60)
@Composable fun TimerScreen(active:Boolean){
    val modes=listOf("Stopwatch","Countdown","Rest","Interval","HIIT","Tabata","EMOM","AMRAP")
    var mode by rememberSaveable{mutableStateOf("Stopwatch")}
    var work by rememberSaveable{mutableIntStateOf(60)}
    var rest by rememberSaveable{mutableIntStateOf(10)}
    var rounds by rememberSaveable{mutableIntStateOf(8)}
    var start by rememberSaveable{mutableLongStateOf(0)}
    var bank by rememberSaveable{mutableLongStateOf(0)}
    val elapsed=elapsedSeconds(start,bank,active)
    val phase=timerPhase(mode,elapsed,work,rest,rounds)
    val reset={start=0L;bank=0L}
    if(start==0L && bank==0L) Shelf("Training clock",modes){mode=modes[it];work=when(mode){"Tabata"->20;"HIIT"->30;"AMRAP"->600;else->60}}
    Copy(mode,28,bold=true)
    Copy(digits(phase.seconds),76,if(phase.rest) mist else forgeGold,true)
    Copy(when{phase.done->"Complete";phase.rest->"Recover";else->"Work"}+"    ·    Round "+phase.round)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        if(!phase.done) Action(if(start>0)"Pause" else if(bank>0)"Resume" else "Start"){
            if(start>0){bank+=SystemClock.elapsedRealtime()-start;start=0}else start=SystemClock.elapsedRealtime()
        }
        Action("Reset"){reset()}
    }
    if(start==0L && bank==0L && mode!="Stopwatch"){
        Adjust("Work seconds",work,5,5,3600){work=it}
        if(mode in listOf("Interval","HIIT","Tabata","EMOM")){
            if(mode!="EMOM") Adjust("Rest seconds",rest,5,0,600){rest=it}
            Adjust("Rounds",rounds,1,1,99){rounds=it}
        }
    }
}
@Composable private fun Adjust(label:String,n:Int,step:Int,min:Int,max:Int,change:(Int)->Unit){
    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
        Action("−"){change((n-step).coerceAtLeast(min))};Copy(label+"   "+n);Action("+"){change((n+step).coerceAtMost(max))}
    }
}
@Composable fun Session(p:Program,active:Boolean,leave:()->Unit){
    var index by rememberSaveable{mutableIntStateOf(0)}
    var set by rememberSaveable{mutableIntStateOf(1)}
    var completed by rememberSaveable{mutableIntStateOf(0)}
    var restUntil by rememberSaveable{mutableIntStateOf(0)}
    var start by rememberSaveable{mutableLongStateOf(0)}
    var bank by rememberSaveable{mutableLongStateOf(0)}
    var finished by rememberSaveable{mutableStateOf(false)}
    val elapsed=elapsedSeconds(start,bank,active)
    fun stop(){if(start>0){bank+=SystemClock.elapsedRealtime()-start;start=0}}
    fun finish(){stop();finished=true}
    if(finished){
        Poster("Session summary",p.name,"Completed "+completed+" sets in "+digits(elapsed)+".")
        Action("Browse programs"){leave()};return
    }
    val ex=p.steps[index]
    Poster(p.name,ex.name,ex.cue)
    MovementDemo(ex,active)
    Copy("Movement "+(index+1)+" / "+p.steps.size+"    ·    Set "+set+" / "+p.sets+"    ·    "+digits(elapsed))
    Copy(if(restUntil>elapsed) "Rest   "+digits(restUntil-elapsed) else if(ex.name=="Steady walk" || ex.name=="Farmer carry") "Walk at a comfortable pace" else p.reps,25,forgeGold,true)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Action(if(start>0)"Pause" else if(bank>0)"Resume" else "Start workout"){if(start>0) stop() else start=SystemClock.elapsedRealtime()}
        if(start>0 && restUntil<=elapsed) Action("Complete set"){
            completed++
            if(set<p.sets){set++;restUntil=elapsed+p.rest}else if(index<p.steps.lastIndex){index++;set=1;restUntil=elapsed+p.rest}else finish()
        }
        if(start>0) Action(if(restUntil>elapsed)"Skip rest" else "Start rest"){restUntil=if(restUntil>elapsed)0 else elapsed+p.rest}
    }
    Copy("Up next   ·   "+(p.steps.getOrNull(index+1)?.name ?: "Cool-down"))
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
        if(index>0)Action("Previous"){index--;set=1;restUntil=0}
        if(index<p.steps.lastIndex)Action("Next exercise"){index++;set=1;restUntil=0}
        Action("End workout"){finish()}
    }
}


