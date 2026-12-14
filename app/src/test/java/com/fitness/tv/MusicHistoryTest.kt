package com.fitness.tv

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class MusicHistoryTest{
    @Test fun canonicalizesShareAndWatchUrls(){
        val list=parseClips("""{"videos":[{"title":"A","url":"https://youtu.be/abcdefghijk?t=3"},{"title":"B","url":"https://www.youtube.com/watch?v=abcdefghijk&list=1"}]}""")
        assertEquals(listOf(Clip("abcdefghijk","A")),list)
    }
    @Test fun acceptsLargeUrlListsInSourceOrder(){
        val urls=(0..149).map{"https://youtu.be/"+it.toString().padStart(11,'0')}
        val json=com.google.gson.Gson().toJson(mapOf("videos" to urls))
        assertEquals(urls.map{it.substringAfterLast("/")},parseClips(json).map{it.id})
    }
    @Test fun rejectsNonYouTubeLinks(){
        assertTrue(runCatching{parseClips("""{"videos":[{"url":"https://example.com/watch?v=abcdefghijk"}]}""")}.isFailure)
    }
    @Test fun emptyAndSinglePlaylists(){
        assertNull(chooseClip(emptyList(),emptyMap()))
        val only=Clip("a","A")
        assertEquals(only,chooseClip(listOf(only),mapOf("a" to Plays(10,10,10))))
    }
    @Test fun viewerSelectionsAndRotationHaveDifferentEffects(){
        val clips=listOf("a","b","c","d").map{Clip(it,it)}
        val counts=mapOf("a" to Plays(0,50,2),"b" to Plays(50,0,3),"d" to Plays(0,0,4))
        val random=Random(123)
        val results=List(5000){chooseClip(clips,counts,random)!!.id}.groupingBy{it}.eachCount()
        assertFalse(results.containsKey("d"))
        assertTrue(results.getValue("a")>results.getValue("c"))
        assertTrue(results.getValue("c")>results.getValue("b"))
    }
}

