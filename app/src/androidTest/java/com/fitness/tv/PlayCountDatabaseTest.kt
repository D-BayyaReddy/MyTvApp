package com.fitness.tv

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID

class PlayCountDatabaseTest {
    @Test fun upgradePreservesCountsAndRotationAcrossRestarts() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val name="rotation-"+UUID.randomUUID()+".db"
        try {
            context.openOrCreateDatabase(name,0,null).use { db ->
                db.execSQL("CREATE TABLE plays(id TEXT PRIMARY KEY, automatic INTEGER NOT NULL DEFAULT 0, chosen INTEGER NOT NULL DEFAULT 0, last INTEGER NOT NULL DEFAULT 0, token TEXT)")
                db.execSQL("INSERT INTO plays VALUES ('a',3,2,100,'old')")
                db.version=1
            }
            MusicHistory(context,name).use { db ->
                assertEquals(Plays(3,2,100),db.snapshot()["a"])
                db.record("a",false,"first")
                db.record("alternate",true,"request",rotationId="b")
                assertEquals(4L,db.snapshot().getValue("a").automatic)
            }
            MusicHistory(context,name).use { db ->
                val counts=db.snapshot()
                assertEquals(true,counts.getValue("a").inRound)
                assertEquals(true,counts.getValue("b").inRound)
                assertEquals(1L,counts.getValue("alternate").chosen)
                db.record("b",false,"second",newRound=true)
                db.record("a",false,"third")
                db.record("b",false,"second",newRound=true)
                assertEquals(true,db.snapshot().getValue("a").inRound)
                assertEquals(1L,db.snapshot().getValue("b").automatic)
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun sameSessionCountsOnceAndDistinctDecisionsRemainSeparate() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val dbName="test-play-count-"+UUID.randomUUID()+".db"
        val history=MusicHistory(context,dbName)
        val video=UUID.randomUUID().toString()
        history.record(video,false,"rotation-one")
        history.record(video,false,"rotation-one")
        history.record(video,true,"viewer-one")
        history.record(video,true,"viewer-one")
        history.record(video,true,"viewer-two")
        val counts=history.snapshot().getValue(video)
        assertEquals(1L,counts.automatic)
        assertEquals(2L,counts.chosen)
        history.close()
        val reopened=MusicHistory(context,dbName)
        try { assertEquals(counts,reopened.snapshot().getValue(video)) }
        finally { reopened.close();context.deleteDatabase(dbName) }
    }
}

