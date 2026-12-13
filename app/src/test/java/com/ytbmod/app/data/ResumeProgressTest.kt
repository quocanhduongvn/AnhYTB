package com.ytbmod.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ResumeProgressTest {

    @Test
    fun normalizeProgress_ignoresFirst5SecondsAndFinishedEnd() {
        val dur10Min = 600_000L
        assertEquals(0L, LocalLibraryRepository.normalizeProgressForSave(3_000L, dur10Min))
        assertEquals(125_000L, LocalLibraryRepository.normalizeProgressForSave(125_000L, dur10Min))
        // >= 96% or <= 10s left -> considered finished, reset to 0
        assertEquals(0L, LocalLibraryRepository.normalizeProgressForSave(592_000L, dur10Min))
        assertEquals(0L, LocalLibraryRepository.normalizeProgressForSave(580_000L, dur10Min))
    }

    @Test
    fun computeResumePosition_rewinds2SecondsForSmoothListening() {
        assertEquals(0L, LocalLibraryRepository.computeResumePositionMs(4_000L, 600L))
        assertEquals(118_000L, LocalLibraryRepository.computeResumePositionMs(120_000L, 600L))
        assertEquals(0L, LocalLibraryRepository.computeResumePositionMs(595_000L, 600L))
    }
}
