package com.fitness.tv

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import android.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class Exercise(val name:String,val muscle:String,val gear:String,val cue:String,val level:String,
    val demoId:String = "", val steps:List<String> = listOf(cue))
data class Program(val name:String,val level:String,val steps:List<Exercise>,val sets:Int,val reps:String,val rest:Int)
interface ExerciseDataSource { val exercises:List<Exercise> }
class Catalog(context:Context):ExerciseDataSource {
    private val data=JSONObject(context.assets.open("catalog.json").bufferedReader().use { it.readText() })
    private fun JSONArray.objects()=List(length()){ getJSONObject(it) }
    override val exercises=data.getJSONArray("exercises").objects().map {
        Exercise(it.getString("name"),it.getString("muscle"),it.getString("gear"),it.getString("cue"),it.getString("level"),
            it.optString("exerciseDbId"), it.optJSONArray("steps")?.let { array ->
                List(array.length()) { i -> array.optString(i).trim() }.filter(String::isNotEmpty)
            }.orEmpty().ifEmpty { listOf(it.getString("cue")) })
    }
    val programs=data.getJSONArray("programs").objects().map { p ->
        val seq=p.getJSONArray("sequence")
        Program(p.getString("name"),p.getString("level"),List(seq.length()){exercises[seq.getInt(it)]},p.getInt("sets"),p.getString("reps"),p.getInt("rest"))
    }
    val tips=data.getJSONObject("tips").let { t -> t.keys().asSequence().associateWith { t.getString(it) } }
}
class Owner(context:Context){
    val prefs=context.getSharedPreferences("gym-display",Context.MODE_PRIVATE)
    fun get(key:String, fallback:String="")=prefs.getString(key,fallback) ?: fallback
    fun put(key:String,value:String){prefs.edit().putString(key,value).apply()}
    private fun digest(pin:String,salt:ByteArray)=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        .generateSecret(PBEKeySpec(pin.toCharArray(),salt,160000,256)).encoded
    fun check(pin:String):Boolean{
        if(!pin.matches(Regex("[0-9]{4,10}"))) return false
        val saved=get("credential")
        if(saved.isEmpty()){
            val salt=ByteArray(16).also { SecureRandom().nextBytes(it) }
            put("credential",listOf(salt,digest(pin,salt)).joinToString("."){Base64.encodeToString(it,Base64.NO_WRAP)})
            return true
        }
        val parts=saved.split(".")
        return MessageDigest.isEqual(Base64.decode(parts.last(),0),digest(pin,Base64.decode(parts.first(),0)))
    }
}
data class ClockPhase(val round:Int,val rest:Boolean,val seconds:Int,val done:Boolean)
fun timerPhase(mode:String,elapsed:Int,work:Int,rest:Int,rounds:Int):ClockPhase {
    if(mode=="Stopwatch") return ClockPhase(1,false,elapsed,false)
    val intervals=mode in listOf("Interval","HIIT","Tabata","EMOM")
    val count=if(intervals) rounds else 1
    val recovery=if(intervals && mode!="EMOM") rest else 0
    val cycle=work+recovery
    if(elapsed>=cycle*count-recovery) return ClockPhase(count,false,0,true)
    val pos=elapsed%cycle
    return ClockPhase(elapsed/cycle+1,pos>=work,(if(pos>=work) cycle else work)-pos,false)
}
