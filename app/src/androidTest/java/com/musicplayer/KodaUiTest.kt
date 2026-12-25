package com.musicplayer

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import com.musicplayer.data.LyricsNetworkPolicy
import com.musicplayer.data.db.ListeningStats
import com.musicplayer.data.recognition.RecognitionBackend
import com.musicplayer.ui.screens.LibraryScreen
import com.musicplayer.ui.screens.SettingsScreen
import com.musicplayer.ui.theme.MusicPlayerTheme
import com.musicplayer.utils.NetworkStatus
import com.musicplayer.widget.KodaWidgetProvider
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test

/**
 * Pruebas UI instrumentadas en Compose para validar pantallas críticas de Koda.
 */
class KodaUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun libraryScreen_switchesToPlaylistsAndHistoryTabs() {
        composeRule.setContent {
            MusicPlayerTheme(darkTheme = true) {
                LibraryScreen(
                    songs = emptyList(),
                    currentSong = null,
                    favoriteIds = emptySet(),
                    playlists = emptyList(),
                    recentHistory = emptyList(),
                    listeningStats = ListeningStats(),
                    observePlaylistSongIds = { emptyFlow() },
                    onSongClick = { _, _ -> },
                    onPlayNext = {},
                    onAddToQueue = {},
                    onToggleFavorite = {},
                    onCreatePlaylist = { _, _ -> },
                    onUpdatePlaylist = { _, _, _ -> },
                    onDeletePlaylist = {},
                    onAddSongToPlaylist = { _, _ -> },
                    onRemoveSongFromPlaylist = { _, _ -> },
                    onMoveSongInPlaylist = { _, _, _ -> },
                    onClearHistory = {}
                )
            }
        }

        composeRule.onNodeWithText("Biblioteca").assertIsDisplayed()
        composeRule.onNodeWithText("Playlists").performScrollTo().performClick()
        composeRule.onNodeWithText("Nueva playlist").assertIsDisplayed()
        composeRule.onNodeWithText("Historial").performScrollTo().performClick()
        composeRule.onNodeWithText("Estadísticas locales").assertIsDisplayed()
    }

    @Test
    fun settingsScreen_rendersKeySections() {
        composeRule.setContent {
            MusicPlayerTheme(darkTheme = true) {
                SettingsScreen(
                    isDarkTheme = true,
                    dynamicColor = false,
                    minDurationSeconds = 45,
                    crossfadeSeconds = 0,
                    lyricsNetworkPolicy = LyricsNetworkPolicy.WIFI_ONLY,
                    recognitionBackend = RecognitionBackend.ACOUSTID_OPEN,
                    activeApiKey = "",
                    networkStatus = NetworkStatus(isConnected = true, isWifi = true),
                    songCount = 3,
                    folderCount = 1,
                    cacheSizeLabel = "0 KB",
                    onToggleTheme = {},
                    onToggleDynamicColor = {},
                    onSetMinDurationSeconds = {},
                    onSetCrossfadeSeconds = {},
                    onSetLyricsNetworkPolicy = {},
                    onSetRecognitionBackend = {},
                    onSaveApiKey = {},
                    onOpenRadar = {},
                    onRescanLibrary = {},
                    onOpenEqualizer = {},
                    onClearImageCache = {}
                )
            }
        }

        composeRule.onNodeWithText("Ajustes").assertIsDisplayed()
        composeRule.onNodeWithText("Modo oscuro (OLED)").assertIsDisplayed()
        composeRule.onNodeWithText("Ecualizador").assertIsDisplayed()
    }

    @Test
    fun widgetActionPendingIntent_startsMusicServiceSafelyWithoutCrash() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val playPendingIntent = KodaWidgetProvider.buildActionPendingIntent(
            context = context,
            action = KodaWidgetProvider.ACTION_PLAY_PAUSE,
            requestCode = 2
        )
        assertNotNull(playPendingIntent)

        // Dispara exactamente el mismo PendingIntent del botón Play/Pause del widget (FGS en API 26+)
        playPendingIntent.send()
        Thread.sleep(1_500L)

        // También valida Next y Pause sin provocar RemoteServiceException ni IllegalStateException
        KodaWidgetProvider.buildActionPendingIntent(
            context = context,
            action = KodaWidgetProvider.ACTION_NEXT,
            requestCode = 3
        ).send()
        Thread.sleep(500L)

        playPendingIntent.send()
        Thread.sleep(500L)
    }
}
