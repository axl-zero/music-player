package com.musicplayer

import android.net.Uri
import com.musicplayer.data.model.Song
import com.musicplayer.utils.LyricsParser
import com.musicplayer.utils.Mood
import com.musicplayer.utils.SmartPlaylistHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock

class KodaUnitTests {

    private fun fakeSong(id: Long, title: String, artist: String = "Artista", durationMs: Long = 180_000L): Song {
        return Song(
            id = id,
            title = title,
            artist = artist,
            album = "Album",
            duration = durationMs,
            uri = mock(Uri::class.java),
            albumArtUri = null,
            path = "/music/$title.mp3",
            folderPath = "/music"
        )
    }

    @Test
    fun lyricsParser_parsesAndSortsValidLrcLines() {
        val raw = """
            [00:12.50]Segunda línea
            [00:05.00]Primera línea
            [01:02.125]Tercera línea
            [00:08]Sin decimales
            [00:15.00]
            Texto inválido sin marca
        """.trimIndent()

        val parsed = LyricsParser.parseLrcContent(raw)
        assertEquals(4, parsed.size)
        assertEquals(5_000L, parsed[0].timeMs)
        assertEquals("Primera línea", parsed[0].text)
        assertEquals(8_000L, parsed[1].timeMs)
        assertEquals(12_500L, parsed[2].timeMs)
        assertEquals(62_125L, parsed[3].timeMs)
    }

    @Test
    fun smartPlaylist_moodDoesNotDiluteWhenEnoughMatchesExist() {
        val chillSongs = (1..10).map { fakeSong(it.toLong(), "Chill Piano $it") }
        val metalSongs = (11..20).map { fakeSong(it.toLong(), "Heavy Metal $it") }

        val mix = SmartPlaylistHelper.generateMoodPlaylist(chillSongs + metalSongs, Mood.CHILL, minSize = 8)
        assertEquals(10, mix.size)
        assertTrue(mix.all { it.title.contains("Chill") })
    }

    @Test
    fun smartPlaylist_timeBasedRespectsTargetWindow() {
        val songs = (1..12).map { fakeSong(it.toLong(), "Track $it", durationMs = 180_000L) } // 3 min cada una
        val mix = SmartPlaylistHelper.generateTimeBasedPlaylist(songs, targetMinutes = 10)
        val totalMs = mix.sumOf { it.duration }
        assertTrue("Duración inesperada: $totalMs", totalMs in 540_000L..630_000L)
    }

    @Test
    fun smartPlaylist_handlesEmptyLibrarySafely() {
        assertTrue(SmartPlaylistHelper.generateTimeBasedPlaylist(emptyList(), 15).isEmpty())
        assertTrue(SmartPlaylistHelper.generateMoodPlaylist(emptyList(), Mood.ACTIVE).isEmpty())
    }

    @Test
    fun song_formatsDurationCorrectly() {
        val s = fakeSong(1L, "Test", durationMs = 215_000L)
        assertEquals("03:35", s.getFormattedDuration())
    }
}
