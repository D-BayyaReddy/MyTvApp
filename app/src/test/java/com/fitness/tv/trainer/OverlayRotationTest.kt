package com.fitness.tv.trainer

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class OverlayRotationTest {
    private val board = sampleBoard(Instant.parse("2026-12-05T10:00:00Z"))

    @Test fun fairRotationRespectsFrequencyAndDisabledScreens() {
        val r = OverlayRotation()
        r.observe(board)
        assertNull(r.next(board,"Guided Workout",0))
        val first=r.next(board,"Home",0)!!
        assertNull(r.next(board,"Home",59))
        val second=r.next(board,"Live Gym",60)!!
        val third=r.next(board,"Exercise",120)!!
        assertEquals(3,setOf(first.id,second.id,third.id).size)
    }
    @Test fun priorityAndCooldownSurvivePageChanges() {
        val r=OverlayRotation()
        r.observe(board)
        val first=r.next(board,"Home",0)!!
        val other=board.trainers.first { it.id!=first.id }
        val changed=board.copy(trainers=board.trainers.map { if(it==other) it.copy(status=Availability.AWAY) else it })
        r.observe(changed)
        assertEquals(other.id,r.next(changed,"Video",60)?.id)
        val filtered=changed.copy(overlays=OverlayConfig(statuses=listOf(Availability.AWAY.name)))
        assertNull(r.next(filtered,"Home",120))
        assertEquals(other.id,r.next(filtered,"Home",180)?.id)
    }
}

