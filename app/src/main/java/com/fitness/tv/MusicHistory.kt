package com.fitness.tv

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.google.gson.JsonParser
import java.net.URI
import java.util.concurrent.Executors
import kotlin.math.ln
import kotlin.random.Random

data class Clip(val id:String,val title:String)
data class Plays(val automatic:Long=0,val chosen:Long=0,val last:Long=0,val inRound:Boolean=false)
private val videoId=Regex("[A-Za-z0-9_-]{11}")

fun parseClips(json:String):List<Clip>{
    val rows=JsonParser.parseString(json).asJsonObject.getAsJsonArray("videos")
        ?: error("Missing videos array")
    require(rows.size()<=500){"Maximum 500 entries"}
    return rows.mapIndexed { index,item ->
        val row=if(item.isJsonObject)item.asJsonObject else null
        val uri=URI((row?.get("url") ?: item).asString.trim())
        val id=when(uri.host?.lowercase()){
            "youtu.be" -> uri.path.removePrefix("/")
            "www.youtube.com","youtube.com","m.youtube.com","music.youtube.com" -> when {
                uri.path=="/watch" -> uri.rawQuery.orEmpty().split("&").find{it.startsWith("v=")}?.substringAfter("=")
                uri.path.startsWith("/shorts/") -> uri.path.removePrefix("/shorts/")
                else -> null
            }
            else -> null
        }
        require(uri.scheme=="https" && uri.userInfo==null && id!=null && videoId.matches(id)){"Invalid YouTube URL in row "+(index+1)}
        Clip(id,row?.get("title")?.asString?.trim()?.takeIf{it.isNotEmpty()}?.take(120) ?: "Motivation "+(index+1))
    }.distinctBy{it.id}
}

fun chooseClip(clips:List<Clip>,history:Map<String,Plays>,random:Random=Random.Default):Clip?{
    if(clips.size<2)return clips.firstOrNull()
    val recent=clips.filter{(history[it.id]?.last ?: 0)>0}.maxByOrNull{history.getValue(it.id).last}
    val pool=clips.filter{it!=recent}
    val weights=pool.map{
        val plays=history[it.id] ?: Plays()
        (1.0+ln(1.0+plays.chosen))/(1.0+ln(1.0+plays.automatic))
    }
    var ticket=random.nextDouble()*weights.sum()
    for(i in pool.indices){
        ticket-=weights[i]
        if(ticket<0)return pool[i]
    }
    return pool.last()
}

class MusicHistory internal constructor(context:Context,name:String="music-history.db"):SQLiteOpenHelper(context,name,null,2){
    companion object{
        @Volatile private var instance:MusicHistory?=null
        fun get(ctx:Context)=instance ?: synchronized(this){instance ?: MusicHistory(ctx.applicationContext).also{instance=it}}
    }
    private val worker=Executors.newSingleThreadExecutor()
    override fun close(){
        worker.shutdown()
        super.close()
    }
    override fun onCreate(db:SQLiteDatabase){
        db.execSQL("CREATE TABLE plays(id TEXT PRIMARY KEY, automatic INTEGER NOT NULL DEFAULT 0, chosen INTEGER NOT NULL DEFAULT 0, last INTEGER NOT NULL DEFAULT 0, token TEXT, in_round INTEGER NOT NULL DEFAULT 0)")
    }
    override fun onUpgrade(db:SQLiteDatabase,old:Int,new:Int){
        if(old<2) db.execSQL("ALTER TABLE plays ADD COLUMN in_round INTEGER NOT NULL DEFAULT 0")
    }
    fun record(id:String,chosen:Boolean,token:String,newRound:Boolean=false,rotationId:String=id){
        worker.execute {
            val db=writableDatabase
            db.beginTransaction()
            try{
                db.execSQL("INSERT OR IGNORE INTO plays(id) VALUES (?)",arrayOf(id))
                val column=if(chosen)"chosen" else "automatic"
                val changed=db.compileStatement("UPDATE plays SET $column=$column+1,last=?,token=? WHERE id=? AND (token IS NULL OR token<>?)").use {
                    it.bindLong(1,System.currentTimeMillis())
                    it.bindString(2,token)
                    it.bindString(3,id)
                    it.bindString(4,token)
                    it.executeUpdateDelete()
                }
                if(changed==1){
                    if(newRound) db.execSQL("UPDATE plays SET in_round=0 WHERE in_round=1")
                    if(rotationId!=id) db.execSQL("INSERT OR IGNORE INTO plays(id) VALUES (?)",arrayOf(rotationId))
                    db.execSQL("UPDATE plays SET in_round=1,last=(SELECT last FROM plays WHERE id=?) WHERE id=?",arrayOf(id,rotationId))
                }
                db.setTransactionSuccessful()
            }finally{db.endTransaction()}
        }
    }
    fun snapshot():Map<String,Plays> = worker.submit<Map<String,Plays>>{
        buildMap{
            readableDatabase.rawQuery("SELECT id,automatic,chosen,last,in_round FROM plays",null).use { c->
                while(c.moveToNext()) put(c.getString(0),Plays(c.getLong(1),c.getLong(2),c.getLong(3),c.getInt(4)!=0))
            }
        }
    }.get()
}

fun playlist(ctx:Context,owner:Owner):List<Clip>{
    val json=owner.get("youtubePlaylist").ifBlank{ctx.assets.open("youtube_playlist.json").bufferedReader().use{it.readText()}}
    return parseClips(json)
}




