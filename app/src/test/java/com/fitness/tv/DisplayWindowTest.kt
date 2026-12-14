package com.fitness.tv

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class DisplayWindowTest {
    private val mondayNight = DisplayWindow(setOf(DayOfWeek.MONDAY), LocalTime.of(22,0),LocalTime.of(2,0))
    @Test fun overnightWindowBelongsToItsStartingDay() {
        assertTrue(mondayNight.includes(LocalDateTime.parse("2026-12-07T22:00")))
        assertTrue(mondayNight.includes(LocalDateTime.parse("2026-12-08T01:59")))
        assertFalse(mondayNight.includes(LocalDateTime.parse("2026-12-08T02:00")))
        assertFalse(mondayNight.includes(LocalDateTime.parse("2026-12-07T01:00")))
    }
}
