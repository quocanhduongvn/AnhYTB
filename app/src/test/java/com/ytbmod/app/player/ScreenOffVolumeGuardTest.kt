package com.ytbmod.app.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenOffVolumeGuardTest {

    @Test
    fun singlePress_triggersExactlyOnceEvenWithDelayedXiaomiEchoAndDuplicateObserver() {
        val guard = ScreenOffVolumeGuard()
        guard.syncBaseline(10)

        // 1. User presses Remote shutter (VOL+): 10 -> 11 at t=1000
        val d1 = guard.onVolumeObserved(newVol = 11, maxVol = 15, nowMs = 1000L, doubleTapRequired = false)
        assertTrue(d1 is ScreenOffVolumeGuard.Decision.TriggerSeek)
        assertEquals(true, (d1 as ScreenOffVolumeGuard.Decision.TriggerSeek).isVolumeUp)
        assertEquals(10, d1.restoreToVolume)

        // 2. Duplicate ContentObserver fires immediately with 11 at t=1020 -> must ignore!
        val dup = guard.onVolumeObserved(newVol = 11, maxVol = 15, nowMs = 1020L, doubleTapRequired = false)
        assertEquals(ScreenOffVolumeGuard.Decision.Ignore, dup)

        // 3. Delayed Xiaomi echo for our setStreamVolume(10) arrives VERY late at t=2500 (> 900ms) -> MUST IGNORE, no infinite loop!
        val lateEcho = guard.onVolumeObserved(newVol = 10, maxVol = 15, nowMs = 2500L, doubleTapRequired = false)
        assertEquals(ScreenOffVolumeGuard.Decision.Ignore, lateEcho)

        // 4. Another echo with 10 -> still ignored!
        val lateEcho2 = guard.onVolumeObserved(newVol = 10, maxVol = 15, nowMs = 2600L, doubleTapRequired = false)
        assertEquals(ScreenOffVolumeGuard.Decision.Ignore, lateEcho2)

        // 5. User intentionally presses VOL+ again at t=3500 -> triggers cleanly once!
        val d2 = guard.onVolumeObserved(newVol = 11, maxVol = 15, nowMs = 3500L, doubleTapRequired = false)
        assertTrue(d2 is ScreenOffVolumeGuard.Decision.TriggerSeek)
        assertEquals(10, (d2 as ScreenOffVolumeGuard.Decision.TriggerSeek).restoreToVolume)
    }

    @Test
    fun selfHeadroomAdjust_doesNotTriggerFalseSeek() {
        val guard = ScreenOffVolumeGuard()
        guard.syncBaseline(15)
        // App drops max vol 15 -> 14 on SCREEN_OFF
        guard.markSelfVolumeAdjust(targetVolume = 14, nowMs = 1000L)

        // Delayed echo of 14 arrives at t=2200 -> ignored!
        assertEquals(
            ScreenOffVolumeGuard.Decision.Ignore,
            guard.onVolumeObserved(newVol = 14, maxVol = 15, nowMs = 2200L, doubleTapRequired = false)
        )

        // Now user presses shutter (14 -> 15) at t=3000 -> triggers seek forward and restores to 14!
        val d = guard.onVolumeObserved(newVol = 15, maxVol = 15, nowMs = 3000L, doubleTapRequired = false)
        assertTrue(d is ScreenOffVolumeGuard.Decision.TriggerSeek)
        assertEquals(true, (d as ScreenOffVolumeGuard.Decision.TriggerSeek).isVolumeUp)
        assertEquals(14, d.restoreToVolume)
    }
}
