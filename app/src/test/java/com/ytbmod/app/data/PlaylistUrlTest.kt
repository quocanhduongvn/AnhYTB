package com.ytbmod.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaylistUrlTest {

    @Test
    fun extractPlaylistUrl_detectsStandardAndMobilePlaylistLinks() {
        assertEquals(
            "https://www.youtube.com/playlist?list=PL12345_abc-XYZ",
            YouTubeRepository.extractPlaylistUrl("Xem ngay https://www.youtube.com/playlist?list=PL12345_abc-XYZ nhé")
        )
        assertEquals(
            "https://m.youtube.com/playlist?list=PL99999",
            YouTubeRepository.extractPlaylistUrl("m.youtube.com/playlist?list=PL99999")
        )
        assertNull(YouTubeRepository.extractPlaylistUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
    }
}
