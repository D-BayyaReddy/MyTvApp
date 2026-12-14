package com.fitness.tv

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

private data class Region(val name:String,val x:Int,val y:Int,val width:Int,val height:Int,val description:String)
private val frontRegions=listOf(
    Region("Chest",13,57,24,17,"Across the upper chest. These muscles help move the upper arms forward and inward."),
    Region("Shoulders",31,50,13,17,"The deltoids wrap around the shoulder and help lift the arms."),
    Region("Biceps",37,71,10,21,"On the front of the upper arm. The biceps help bend the elbow."),
    Region("Forearms",43,95,9,24,"Between elbow and wrist. These muscles support wrist motion and grip."),
    Region("Abdominals",6,84,10,29,"Along the front of the trunk. The abdominal muscles help control the spine."),
    Region("Quadriceps",14,135,16,40,"The muscles at the front of the thigh help straighten the knee."))
private val backRegions=listOf(
    Region("Trapezius",9,48,16,16,"Across the upper back and neck. These muscles help move the shoulder blades."),
    Region("Back",16,69,18,30,"Muscles around the spine and shoulder blades support the trunk and pulling movements."),
    Region("Triceps",37,70,10,21,"On the back of the upper arm. The triceps straighten the elbow."),
    Region("Glutes",13,109,20,19,"At the back of the hips. These muscles help extend and stabilize the hip."),
    Region("Hamstrings",14,136,15,34,"Along the back of the thigh. The hamstrings bend the knee and extend the hip."),
    Region("Calves",17,173,12,24,"Along the back of the lower leg. These muscles help lift the heel."))

@Composable fun AnatomyMap(selected:String,select:(String)->Unit){
    var back by rememberSaveable { mutableStateOf(backRegions.any{it.name==selected}) }
    val regions=if(back) backRegions else frontRegions
    val region=regions.firstOrNull{it.name==selected}
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(18.dp)){
        Canvas(Modifier.width(148.dp).height(205.dp).background(slate)){
            val unit=size.height/204
            fun at(x:Int,y:Int)=Offset(size.width/2+x*unit,y*unit)
            val body=Color(0xff63706d)
            fun segment(x:Int,y:Int,toX:Int,toY:Int,width:Int){
                drawLine(body,at(x,y),at(toX,toY),width*unit,StrokeCap.Round)
            }
            drawCircle(body,13*unit,at(0,21))
            segment(0,29,0,49,15)
            val torso=Path().apply{
                val points=listOf(-30 to 46,30 to 46,24 to 73,18 to 92,22 to 110,0 to 121,-22 to 110,-18 to 92,-24 to 73)
                points.forEachIndexed{i,(x,y)->val p=at(x,y);if(i==0)moveTo(p.x,p.y) else lineTo(p.x,p.y)};close()
            }
            drawPath(torso,body)
            for(sign in listOf(-1,1)){
                segment(30*sign,52,40*sign,83,15);segment(40*sign,83,47*sign,113,11)
                segment(13*sign,113,15*sign,153,21);segment(15*sign,154,18*sign,192,14)
                for(r in regions){
                    val corner=at(sign*r.x,r.y)-Offset(r.width*unit/2,r.height*unit/2)
                    drawOval(if(r==region)forgeGold else Color(0xff94a39b),corner,Size(r.width*unit,r.height*unit))
                }
            }
        }
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Copy(if(back)"Posterior view" else "Anterior view",17,forgeGold,true)
            Copy(region?.name ?: "Muscle groups",25,bold=true)
            Copy(region?.description ?: "Select a muscle below to highlight its location and filter the exercise library.")
            Action(if(back)"Show front" else "Show back"){back=!back;select((if(back)backRegions else frontRegions).first().name)}
        }
    }
    Shelf("Select a region",regions.map{it.name}){select(regions[it].name)}
}

