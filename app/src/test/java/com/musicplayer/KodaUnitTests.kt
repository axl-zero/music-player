package com.musicplayer

import android.net.Uri
import com.musicplayer.data.model.Song
import com.musicplayer.data.recognition.AcoustIdProvider
import com.musicplayer.data.recognition.AudioSample
import com.musicplayer.data.recognition.RecognitionResult
import com.musicplayer.service.MusicService
import com.musicplayer.utils.LyricsParser
import com.musicplayer.utils.Mood
import com.musicplayer.utils.SmartPlaylistHelper
import com.musicplayer.widget.KodaWidgetProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun audioSample_rmsNormalizedAndWavHeaderAreValid() {
        val silent = AudioSample(ShortArray(1600) { 0 }, sampleRateHz = 16_000)
        assertEquals(0f, silent.rmsNormalized(), 0.001f)

        val loud = AudioSample(ShortArray(1600) { 10_000 }, sampleRateHz = 16_000)
        assertTrue(loud.rmsNormalized() > 0.5f)

        val wav = loud.toWavBytes()
        assertEquals(44 + 1600 * 2, wav.size)
        assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
    }

    @Test
    fun recognition_acoustIdReportsHonestConfigurationState() = runBlocking {
        val provider = AcoustIdProvider()
        val sample = AudioSample(ShortArray(16_000) { 100 }, sampleRateHz = 16_000)
        val result = provider.identify(sample, apiKey = "")
        assertTrue(result is RecognitionResult.NeedsConfiguration)
    }

    @Test
    fun widgetProvider_validatesOnlySupportedPlaybackActions() {
        assertTrue(KodaWidgetProvider.isSupportedWidgetAction(KodaWidgetProvider.ACTION_PLAY_PAUSE))
        assertTrue(KodaWidgetProvider.isSupportedWidgetAction(KodaWidgetProvider.ACTION_NEXT))
        assertTrue(KodaWidgetProvider.isSupportedWidgetAction(KodaWidgetProvider.ACTION_PREV))
        assertFalse(KodaWidgetProvider.isSupportedWidgetAction("android.appwidget.action.APPWIDGET_UPDATE"))
        assertFalse(KodaWidgetProvider.isSupportedWidgetAction(null))
        assertFalse(KodaWidgetProvider.isSupportedWidgetAction(""))
    }

    @Test
    fun musicService_resolvesColdStartAndWrapAroundWidgetIndexes() {
        val ids = listOf(10L, 20L, 30L)
        assertEquals(1, MusicService.resolveColdStartIndex(ids, lastSongId = 20L))
        assertEquals(0, MusicService.resolveColdStartIndex(ids, lastSongId = 999L))
        assertEquals(-1, MusicService.resolveColdStartIndex(emptyList(), lastSongId = 20L))

        assertEquals(1, MusicService.resolveWidgetTargetIndex(1, ids.size, KodaWidgetProvider.ACTION_PLAY_PAUSE))
        assertEquals(2, MusicService.resolveWidgetTargetIndex(1, ids.size, KodaWidgetProvider.ACTION_NEXT))
        assertEquals(0, MusicService.resolveWidgetTargetIndex(2, ids.size, KodaWidgetProvider.ACTION_NEXT))
        assertEquals(0, MusicService.resolveWidgetTargetIndex(1, ids.size, KodaWidgetProvider.ACTION_PREV))
        assertEquals(2, MusicService.resolveWidgetTargetIndex(0, ids.size, KodaWidgetProvider.ACTION_PREV))
    }
}
