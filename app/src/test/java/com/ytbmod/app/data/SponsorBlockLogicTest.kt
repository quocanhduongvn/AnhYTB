package com.ytbmod.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SponsorBlockLogicTest {

    @Test
    fun parseSegmentsJson_parsesValidSegmentsAndFiltersShortOnes() {
        val repo = SponsorBlockRepository()
        val sample = """
            [
              {"segment":[30.5, 65.0],"category":"sponsor","UUID":"u1"},
              {"segment":[10.0, 10.4],"category":"intro","UUID":"too_short"},
              {"segment":[120.0, 140.0],"category":"selfpromo","UUID":"u2"}
            ]
        """.trimIndent()

        val parsed = repo.parseSegmentsJson(sample)
        assertEquals(2, parsed.size)
        assertEquals("u1", parsed[0].uuid)
        assertEquals(30_500L, parsed[0].startMs)
        assertEquals(65_000L, parsed[0].endMs)
        assertEquals("u2", parsed[1].uuid)
    }

    @Test
    fun findSegmentToSkip_triggersOnceAndDoesNotLoopWhenRewound() {
        val segs = listOf(
            SponsorSegment(uuid = "u1", startMs = 30_000L, endMs = 60_000L, category = "sponsor")
        )
        val skipped = mutableSetOf<String>()

        assertNull(SponsorBlockRepository.findSegmentToSkip(20_000L, segs, skipped))

        val hit = SponsorBlockRepository.findSegmentToSkip(31_000L, segs, skipped)
        assertNotNull(hit)
        assertEquals("u1", hit?.uuid)

        // Sau khi đánh dấu đã skip, nếu người dùng tua lùi lại xem sẽ không bị nhảy lại
        skipped.add("u1")
        assertNull(SponsorBlockRepository.findSegmentToSkip(35_000L, segs, skipped))
    }
}
