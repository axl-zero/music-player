package com.musicplayer

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import coil.ImageLoader
import coil.annotation.ExperimentalCoilApi
import coil.compose.AsyncImage
import coil.imageLoader
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.musicplayer.data.FavoritesRepository
import com.musicplayer.data.LyricsNetworkPolicy
import com.musicplayer.data.MusicRepository
import com.musicplayer.data.SettingsRepository
import com.musicplayer.data.db.LibraryDatabaseRepository
import com.musicplayer.data.db.ListeningStats
import com.musicplayer.data.model.MusicFolder
import com.musicplayer.data.model.Song
import com.musicplayer.data.recognition.RecognitionBackend
import com.musicplayer.service.AudioSessionHolder
import com.musicplayer.ui.screens.EqualizerScreen
import com.musicplayer.ui.screens.FoldersScreen
import com.musicplayer.ui.screens.LibraryScreen
import com.musicplayer.ui.screens.PlayerScreen
import com.musicplayer.ui.screens.RadarScreen
import com.musicplayer.ui.screens.SettingsScreen
import com.musicplayer.ui.screens.SmartFeaturesScreen
import com.musicplayer.ui.theme.MusicPlayerTheme
import com.musicplayer.utils.EqualizerManager
import com.musicplayer.utils.MusicPlayerController
import com.musicplayer.utils.NetworkMonitor
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var musicRepository: MusicRepository
    private lateinit var libraryDbRepository: LibraryDatabaseRepository
    private lateinit var playerController: MusicPlayerController
    private lateinit var equalizerManager: EqualizerManager
    private lateinit var favoritesRepository: FavoritesRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var networkMonitor: NetworkMonitor

    override fun onCreate(savedInstanceState: Bundle?) {
        // Cambia al tema sólido OLED tras mostrar el splash instantáneo
        setTheme(R.style.Theme_Koda_Main)
        super.onCreate(savedInstanceState)

        // Inicialización mínima en frío (funciones pesadas permanecen lazy)
        musicRepository = MusicRepository(this)
        libraryDbRepository = LibraryDatabaseRepository(this)
        favoritesRepository = FavoritesRepository(this)
        settingsRepository = SettingsRepository(this)
        networkMonitor = NetworkMonitor(this)
        equalizerManager = EqualizerManager() // Lazy: no toca audioSession global 0

        playerController = MusicPlayerController(this).also { controller ->
            controller.onSongPlayed = { song ->
                lifecycleScope.launch { libraryDbRepository.recordPlay(song) }
            }
        }

        setContent {
            val isDarkTheme by settingsRepository.isDarkTheme.collectAsState()
            val dynamicColor by settingsRepository.dynamicColor.collectAsState()
            MusicPlayerTheme(darkTheme = isDarkTheme, dynamicColor = dynamicColor) {
                KodaApp(
                    musicRepository = musicRepository,
                    libraryDbRepository = libraryDbRepository,
                    favoritesRepository = favoritesRepository,
                    settingsRepository = settingsRepository,
                    playerController = playerController,
                    equalizerManager = equalizerManager,
                    networkMonitor = networkMonitor
                )
            }
        }

        // Aplazar enlace con MusicService para no retrasar el primer fotograma
        window.decorView.post { playerController.initialize() }
    }

    override fun onStart() {
        super.onStart()
        networkMonitor.start()
    }

    override fun onStop() {
        // Persistir última canción y posición (O07)
        playerController.currentSong.value?.let { song ->
            settingsRepository.saveLastPlayback(song.id, playerController.getCurrentPosition())
        }
        networkMonitor.stop()
        super.onStop()
    }

    override fun onDestroy() {
        playerController.release()
        equalizerManager.release()
        super.onDestroy()
    }
}

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class, ExperimentalCoilApi::class)
@Composable
fun KodaApp(
    musicRepository: MusicRepository,
    libraryDbRepository: LibraryDatabaseRepository,
    favoritesRepository: FavoritesRepository,
    settingsRepository: SettingsRepository,
    playerController: MusicPlayerController,
    equalizerManager: EqualizerManager,
    networkMonitor: NetworkMonitor
) {
    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var folders by remember { mutableStateOf<List<MusicFolder>>(emptyList()) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var currentPlaylist by remember { mutableStateOf<List<Song>>(emptyList()) }

    var showPlayerScreen by rememberSaveable { mutableStateOf(false) }
    var showEqualizerScreen by rememberSaveable { mutableStateOf(false) }
    var showRadarScreen by rememberSaveable { mutableStateOf(false) }

    val isDarkTheme by settingsRepository.isDarkTheme.collectAsState()
    val dynamicColor by settingsRepository.dynamicColor.collectAsState()
    val minDurationSeconds by settingsRepository.minDurationSeconds.collectAsState()
    val crossfadeSeconds by settingsRepository.crossfadeSeconds.collectAsState()
    val lyricsNetworkPolicy by settingsRepository.lyricsNetworkPolicy.collectAsState()
    val recognitionBackend by settingsRepository.recognitionBackend.collectAsState()
    val audDApiKey by settingsRepository.audDApiKey.collectAsState()
    val acoustIdApiKey by settingsRepository.acoustIdApiKey.collectAsState()
    val activeApiKey = if (recognitionBackend == RecognitionBackend.COMMERCIAL_AUDD) audDApiKey else acoustIdApiKey

    LaunchedEffect(crossfadeSeconds) {
        playerController.setCrossfadeSeconds(crossfadeSeconds)
    }
    var hasPermission by remember { mutableStateOf(false) }
    var cacheSizeLabel by remember { mutableStateOf("0 KB") }

    val currentSong by playerController.currentSong.collectAsState()
    val isPlaying by playerController.isPlaying.collectAsState()
    val shuffleEnabled by playerController.shuffleEnabled.collectAsState()
    val repeatMode by playerController.repeatMode.collectAsState()
    val controllerPlaylist by playerController.playlist.collectAsState()
    val audioSessionId by AudioSessionHolder.sessionId.collectAsState()
    val networkStatus by networkMonitor.status.collectAsState()
    val favoriteIds by favoritesRepository.favoriteIds.collectAsState()
    val playlists by libraryDbRepository.playlistSummaries.collectAsState(initial = emptyList())
    val recentHistory by libraryDbRepository.recentHistory.collectAsState(initial = emptyList())
    val listeningStats by libraryDbRepository.listeningStats.collectAsState(initial = ListeningStats())

    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val allowAutoLyricsFetch = when (lyricsNetworkPolicy) {
        LyricsNetworkPolicy.WIFI_ONLY -> networkStatus.isConnected && networkStatus.isWifi
        LyricsNetworkPolicy.WIFI_AND_MOBILE -> networkStatus.isConnected
        LyricsNetworkPolicy.OFFLINE_ONLY -> false
    }

    val refreshCacheLabel: () -> Unit = {
        val loader: ImageLoader = context.imageLoader
        val bytes = (loader.memoryCache?.size?.toLong() ?: 0L) +
            (loader.diskCache?.size ?: 0L)
        cacheSizeLabel = when {
            bytes >= 1024L * 1024L -> String.format("%.1f MB", bytes / (1024f * 1024f))
            bytes >= 1024L -> "${bytes / 1024L} KB"
            else -> "0 KB"
        }
    }

    val reloadLibrary: (Int, Boolean) -> Unit = { minSec, showToast ->
        scope.launch {
            // Carga instantánea desde caché Room si aún está vacía la lista en memoria
            if (songs.isEmpty() && !showToast) {
                val cached = libraryDbRepository.getCachedSongs()
                if (cached.isNotEmpty()) {
                    songs = cached
                    folders = musicRepository.getMusicFolders(cached)
                    val lastId = settingsRepository.getLastSongId()
                    val lastSong = cached.firstOrNull { it.id == lastId }
                    if (lastSong != null) {
                        playerController.restoreLastTrack(lastSong, settingsRepository.getLastPositionMs())
                    }
                }
            }

            // Sincronización real desde MediaStore -> Room DB
            val loadedSongs = musicRepository.getAllSongs(minDurationMs = minSec * 1000L)
            songs = loadedSongs
            folders = musicRepository.getMusicFolders(loadedSongs)
            libraryDbRepository.syncSongs(loadedSongs)

            val lastId = settingsRepository.getLastSongId()
            if (playerController.currentSong.value == null && lastId > 0L) {
                loadedSongs.firstOrNull { it.id == lastId }?.let { lastSong ->
                    playerController.restoreLastTrack(lastSong, settingsRepository.getLastPositionMs())
                }
            }

            if (showToast) {
                val msg = if (loadedSongs.size == 1) "Biblioteca actualizada: 1 canción" else "Biblioteca actualizada: ${loadedSongs.size} canciones"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab == 3) {
            refreshCacheLabel()
        }
    }

    // Enlace perezoso del ecualizador cuando el usuario abre la pantalla EQ y hay sesión real
    LaunchedEffect(showEqualizerScreen, audioSessionId) {
        if (showEqualizerScreen && audioSessionId > 0) {
            equalizerManager.attachToSession(audioSessionId)
        }
    }

    val permissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    val permissionsState = rememberMultiplePermissionsState(permissions) { granted ->
        val isStorageGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            granted[Manifest.permission.READ_MEDIA_AUDIO] == true
        } else {
            granted[Manifest.permission.READ_EXTERNAL_STORAGE] == true
        }
        hasPermission = isStorageGranted
        if (hasPermission) {
            reloadLibrary(minDurationSeconds, false)
        }
    }

    LaunchedEffect(Unit) {
        val storageAlreadyGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionsState.permissions.find { it.permission == Manifest.permission.READ_MEDIA_AUDIO }
                ?.status == com.google.accompanist.permissions.PermissionStatus.Granted
        } else {
            permissionsState.allPermissionsGranted
        }

        if (storageAlreadyGranted) {
            hasPermission = true
            reloadLibrary(minDurationSeconds, false)
        } else {
            permissionsState.launchMultiplePermissionRequest()
        }
    }

    when {
        !hasPermission -> PermissionScreen(
            onRequestPermission = { permissionsState.launchMultiplePermissionRequest() }
        )

        showEqualizerScreen -> {
            BackHandler { showEqualizerScreen = false }
            EqualizerScreen(
                equalizerManager = equalizerManager,
                audioSessionId = audioSessionId,
                onBack = { showEqualizerScreen = false }
            )
        }

        showRadarScreen -> RadarScreen(
            activeBackend = recognitionBackend,
            apiKey = activeApiKey,
            networkStatus = networkStatus,
            onBack = { showRadarScreen = false },
            onOpenSettings = {
                showRadarScreen = false
                selectedTab = 3
            }
        )

        showPlayerScreen -> PlayerScreen(
            currentSong = currentSong,
            playlist = if (controllerPlaylist.isNotEmpty()) controllerPlaylist else currentPlaylist,
            isPlaying = isPlaying,
            isFavorite = currentSong?.let { favoriteIds.contains(it.id.toString()) } == true,
            shuffleEnabled = shuffleEnabled,
            repeatMode = repeatMode,
            isOnline = networkStatus.isConnected,
            allowAutoLyricsFetch = allowAutoLyricsFetch,
            onToggleFavorite = { currentSong?.let { favoritesRepository.toggleFavorite(it.id) } },
            onToggleShuffle = { playerController.toggleShuffle() },
            onCycleRepeat = { playerController.cycleRepeatMode() },
            getCurrentPosition = { playerController.getCurrentPosition() },
            getDuration = { playerController.getDuration() },
            onPlayPause = { playerController.playPause() },
            onNext = { playerController.skipToNext() },
            onPrevious = { playerController.skipToPrevious() },
            onSeek = { playerController.seekTo(it) },
            onSongSelected = { index -> playerController.playSong(index) },
            onSetSleepTimer = { minutes ->
                playerController.setSleepTimer(minutes)
                val msg = if (minutes > 0) "Música se detendrá en $minutes min" else "Temporizador cancelado"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            },
            onBack = { showPlayerScreen = false },
            onOpenEqualizer = { showEqualizerScreen = true }
        )

        else -> Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Koda", fontWeight = FontWeight.ExtraBold)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (networkStatus.isConnected) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            ) {
                                Text(
                                    text = when {
                                        !networkStatus.isConnected -> "Offline"
                                        networkStatus.isWifi -> "Wi-Fi"
                                        else -> "Datos"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (networkStatus.isConnected) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { showRadarScreen = true }) {
                            Icon(Icons.Default.Mic, contentDescription = "Radar Musical")
                        }
                        IconButton(onClick = { showEqualizerScreen = true }) {
                            Icon(Icons.Default.GraphicEq, contentDescription = "Ecualizador")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                Column {
                    val song = currentSong
                    if (song != null) {
                        var miniProgress by remember(song.id) { mutableFloatStateOf(0f) }
                        LaunchedEffect(song.id, isPlaying) {
                            while (true) {
                                val dur = playerController.getDuration()
                                val pos = playerController.getCurrentPosition()
                                miniProgress = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
                                delay(if (isPlaying) 500L else 1200L)
                            }
                        }
                        MiniPlayer(
                            song = song,
                            progress = miniProgress,
                            isPlaying = isPlaying,
                            isFavorite = favoriteIds.contains(song.id.toString()),
                            onToggleFavorite = { favoritesRepository.toggleFavorite(song.id) },
                            onPlayPause = { playerController.playPause() },
                            onNext = { playerController.skipToNext() },
                            onClick = { showPlayerScreen = true }
                        )
                    }
                    val navColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Default.MusicNote, "Canciones") },
                            label = { Text("Canciones") },
                            colors = navColors
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Default.Folder, "Carpetas") },
                            label = { Text("Carpetas") },
                            colors = navColors
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Default.AutoAwesome, "Mixes") },
                            label = { Text("Mixes") },
                            colors = navColors
                        )
                        NavigationBarItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            icon = { Icon(Icons.Default.Settings, "Ajustes") },
                            label = { Text("Ajustes") },
                            colors = navColors
                        )
                    }
                }
            }
        ) { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues)) {
                when (selectedTab) {
                    0 -> LibraryScreen(
                        songs = songs,
                        currentSong = currentSong,
                        favoriteIds = favoriteIds,
                        playlists = playlists,
                        recentHistory = recentHistory,
                        listeningStats = listeningStats,
                        observePlaylistSongIds = { id -> libraryDbRepository.observePlaylistSongIds(id) },
                        onSongClick = { playlist, index ->
                            currentPlaylist = playlist
                            playerController.setPlaylist(playlist, index)
                        },
                        onPlayNext = { song ->
                            playerController.playNext(song)
                            Toast.makeText(context, "A continuación: ${song.title}", Toast.LENGTH_SHORT).show()
                        },
                        onAddToQueue = { song ->
                            playerController.addToQueue(song)
                            Toast.makeText(context, "Añadida a la cola: ${song.title}", Toast.LENGTH_SHORT).show()
                        },
                        onToggleFavorite = { song -> favoritesRepository.toggleFavorite(song.id) },
                        onCreatePlaylist = { name, desc ->
                            scope.launch {
                                libraryDbRepository.createPlaylist(name, desc)
                                Toast.makeText(context, "Playlist \"$name\" creada", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onUpdatePlaylist = { id, name, desc ->
                            scope.launch {
                                libraryDbRepository.updatePlaylist(id, name, desc)
                                Toast.makeText(context, "Playlist actualizada", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onDeletePlaylist = { id ->
                            scope.launch {
                                libraryDbRepository.deletePlaylist(id)
                                Toast.makeText(context, "Playlist eliminada", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onAddSongToPlaylist = { playlistId, song ->
                            scope.launch {
                                val added = libraryDbRepository.addSongToPlaylist(playlistId, song.id)
                                val msg = if (added) "Añadida a la playlist" else "Ya estaba en la playlist"
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        onRemoveSongFromPlaylist = { playlistId, songId ->
                            scope.launch { libraryDbRepository.removeSongFromPlaylist(playlistId, songId) }
                        },
                        onMoveSongInPlaylist = { playlistId, fromIdx, toIdx ->
                            scope.launch { libraryDbRepository.moveSongInPlaylist(playlistId, fromIdx, toIdx) }
                        },
                        onClearHistory = {
                            scope.launch {
                                libraryDbRepository.clearHistory()
                                Toast.makeText(context, "Historial limpiado", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )

                    1 -> FoldersScreen(
                        folders = folders,
                        currentSong = currentSong,
                        onSongClick = { folderSongs, index ->
                            currentPlaylist = folderSongs
                            playerController.setPlaylist(folderSongs, index)
                        }
                    )

                    2 -> SmartFeaturesScreen(
                        allSongs = songs,
                        onPlaylistGenerated = { playlist ->
                            if (playlist.isNotEmpty()) {
                                currentPlaylist = playlist
                                playerController.setPlaylist(playlist, 0)
                                showPlayerScreen = true
                            }
                        }
                    )

                    3 -> SettingsScreen(
                        isDarkTheme = isDarkTheme,
                        dynamicColor = dynamicColor,
                        minDurationSeconds = minDurationSeconds,
                        crossfadeSeconds = crossfadeSeconds,
                        lyricsNetworkPolicy = lyricsNetworkPolicy,
                        recognitionBackend = recognitionBackend,
                        activeApiKey = activeApiKey,
                        networkStatus = networkStatus,
                        songCount = songs.size,
                        folderCount = folders.size,
                        cacheSizeLabel = cacheSizeLabel,
                        onToggleTheme = { settingsRepository.toggleTheme() },
                        onToggleDynamicColor = { settingsRepository.toggleDynamicColor() },
                        onSetMinDurationSeconds = { seconds ->
                            settingsRepository.setMinDurationSeconds(seconds)
                            reloadLibrary(seconds, true)
                        },
                        onSetCrossfadeSeconds = { seconds ->
                            settingsRepository.setCrossfadeSeconds(seconds)
                            val msg = if (seconds == 0) "Crossfade desactivado" else "Crossfade: ${seconds}s"
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        },
                        onSetLyricsNetworkPolicy = { policy ->
                            settingsRepository.setLyricsNetworkPolicy(policy)
                        },
                        onSetRecognitionBackend = { backend ->
                            settingsRepository.setRecognitionBackend(backend)
                        },
                        onSaveApiKey = { key ->
                            if (recognitionBackend == RecognitionBackend.COMMERCIAL_AUDD) {
                                settingsRepository.setAudDApiKey(key)
                            } else {
                                settingsRepository.setAcoustIdApiKey(key)
                            }
                            Toast.makeText(context, "Clave guardada localmente", Toast.LENGTH_SHORT).show()
                        },
                        onOpenRadar = { showRadarScreen = true },
                        onRescanLibrary = { reloadLibrary(minDurationSeconds, true) },
                        onOpenEqualizer = { showEqualizerScreen = true },
                        onClearImageCache = {
                            context.imageLoader.memoryCache?.clear()
                            context.imageLoader.diskCache?.clear()
                            refreshCacheLabel()
                            Toast.makeText(context, "Caché de portadas limpiada", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun PermissionScreen(onRequestPermission: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Bienvenido a Koda",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Necesitamos acceso a tu biblioteca local para reproducir tu música al instante.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onRequestPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Conceder permiso")
            }
        }
    }
}

@Composable
fun MiniPlayer(
    song: Song,
    progress: Float,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 6.dp,
        shadowElevation = 6.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(20.dp)
                    )
                    AsyncImage(
                        model = song.albumArtUri,
                        contentDescription = song.title,
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (isFavorite) "Quitar de favoritos" else "Favorito",
                        tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onPlayPause, modifier = Modifier.size(42.dp)) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Siguiente",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Línea de progreso en tiempo real (refs 170951 / 170958)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(2.5.dp)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}
