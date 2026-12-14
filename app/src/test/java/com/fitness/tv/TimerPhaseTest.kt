package com.fitness.tv

import org.junit.Assert.assertEquals
import org.junit.Test

class TimerPhaseTest {
    @Test fun lastRoundEndsWithoutTrailingRest() {
        assertEquals(ClockPhase(1, true, 10, false), timerPhase("Tabata", 20, 20, 10, 2))
        assertEquals(ClockPhase(2, false, 20, false), timerPhase("Tabata", 30, 20, 10, 2))
        assertEquals(ClockPhase(2, false, 0, true), timerPhase("Tabata", 50, 20, 10, 2))
    }
    @Test fun emomStartsEachRoundImmediately() {
        assertEquals(ClockPhase(2, false, 60, false), timerPhase("EMOM", 60, 60, 15, 3))
    }
    @Test fun countdownIgnoresIntervalSettings() {
        assertEquals(ClockPhase(1, false, 0, true), timerPhase("Countdown", 61, 60, 10, 8))
    }
    @Test fun stopwatchContinuesBeyondWorkDuration() {
        assertEquals(ClockPhase(1, false, 90, false), timerPhase("Stopwatch", 90, 60, 10, 8))
    }
}
