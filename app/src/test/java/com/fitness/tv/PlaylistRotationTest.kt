package com.fitness.tv

import java.io.File
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class PlaylistRotationTest {
    private val a=Clip("a","First")
    private val b=Clip("b","Second")
    private val c=Clip("c","Third")
    private val library=PlaylistRotation(listOf(a,b,c))

    @Test fun bundledPlaylistSurvivesRecreationAndAvoidsBoundaryRepeat() {
        val tracks=parseClips(File("src/main/assets/youtube_playlist.json").readText())
        assertEquals(107,tracks.size)
        val history=mutableMapOf<String,Plays>()
        var previous=""
        repeat(2) { round ->
            val seen=mutableSetOf<String>()
            repeat(tracks.size) { index ->
                val rotation=PlaylistRotation(tracks.shuffled(Random(index)))
                val current=rotation.remaining(history, emptyList(), emptySet()).first()
                assertTrue(seen.add(current.id))
                assertNotEquals(previous,current.id)
                previous=current.id
                if(index==0) history.replaceAll { _,p -> p.copy(inRound=false) }
                history[current.id]=Plays(round+1L,0,round*107L+index+1,true)
            }
            assertEquals(tracks.size,seen.size)
        }
    }

    @Test fun leastPlayedFirstAndQueueReservations() {
        val history=mapOf("a" to Plays(5,0,1),"b" to Plays(0,2,2),"c" to Plays(0,0,0))
        assertEquals(listOf(c,a,b),library.remaining(history,emptyList(),emptySet()))
        val alternate=Clip("alt"," FIRST!! ")
        assertEquals("a",library.rotationId(alternate))
        assertEquals(listOf(c),library.remaining(history,listOf(alternate,b),emptySet()))
        assertEquals(listOf(b,a),library.remaining(history,emptyList(),setOf("c"),"a"))
        assertTrue(library.remaining(history,emptyList(),setOf("a","b","c")).isEmpty())
    }

    @Test fun countsAndManualRequestsChangeOrder() {
        val history=mapOf("a" to Plays(8,0,1),"b" to Plays(1,2,2),"c" to Plays(0,1,3,true))
        assertEquals(listOf(b,a),library.remaining(history,emptyList(),emptySet()))
        assertEquals(listOf(a,b),PlaylistRotation(listOf(a,Clip("d","FIRST!"),b))
            .remaining(emptyMap(),emptyList(),emptySet()))
    }
}
