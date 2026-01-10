package com.musicplayer

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.musicplayer.data.MusicRepository
import com.musicplayer.data.model.MusicFolder
import com.musicplayer.data.model.Song
import com.musicplayer.service.MusicService
import com.musicplayer.ui.screens.EqualizerScreen
import com.musicplayer.ui.screens.FoldersScreen
import com.musicplayer.ui.screens.PlayerScreen
import com.musicplayer.ui.screens.SongsListScreen
import com.musicplayer.ui.theme.MusicPlayerTheme
import com.musicplayer.utils.EqualizerManager
import com.musicplayer.utils.MusicPlayerController
import kotlinx.coroutines.launch

/**
 * Actividad principal de la aplicación
 */
class MainActivity : ComponentActivity() {

    private lateinit var musicRepository: MusicRepository
    private lateinit var playerController: MusicPlayerController
    private lateinit var equalizerManager: EqualizerManager
    private lateinit var favoritesRepository: com.musicplayer.data.FavoritesRepository
    private lateinit var settingsRepository: com.musicplayer.data.SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Inicializar repositorios
        musicRepository = MusicRepository(this)
        favoritesRepository = com.musicplayer.data.FavoritesRepository(this)
        settingsRepository = com.musicplayer.data.SettingsRepository(this)
        
        playerController = MusicPlayerController(this)
        playerController.initialize()

        // Inicializar Ecualizador
        equalizerManager = EqualizerManager(priority = 0, audioSessionId = 0)

        // Iniciar servicio de música
        startMusicService()

        setContent {
            // Leer estado del tema
            val isDarkTheme by settingsRepository.isDarkTheme.collectAsState()
            
            // Aplicar tema dinámicamente
            MusicPlayerTheme(darkTheme = isDarkTheme) {
                MusicPlayerApp(
                    musicRepository = musicRepository,
                    favoritesRepository = favoritesRepository,
                    settingsRepository = settingsRepository,
                    playerController = playerController,
                    equalizerManager = equalizerManager
                )
            }
        }
    }
    
    // Inicia el servicio de música
    private fun startMusicService() {
        val intent = Intent(this, MusicService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    override fun onDestroy() {
        playerController.release()
        equalizerManager.release()
        super.onDestroy()
    }
}

/**
 * Composable principal de la aplicación
 */
@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MusicPlayerApp(
    musicRepository: MusicRepository,
    favoritesRepository: com.musicplayer.data.FavoritesRepository,
    settingsRepository: com.musicplayer.data.SettingsRepository,
    playerController: MusicPlayerController,
    equalizerManager: EqualizerManager
) {
    // Estados básicos
    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var folders by remember { mutableStateOf<List<MusicFolder>>(emptyList()) }
    var selectedTab by remember { mutableStateOf(0) }
    
    // Estado de la lista de reproducción actual (Cola)
    var currentPlaylist by remember { mutableStateOf<List<Song>>(emptyList()) }

    // Navegación
    var showPlayerScreen by remember { mutableStateOf(false) }
    var showEqualizerScreen by remember { mutableStateOf(false) }
    var showSettingsScreen by remember { mutableStateOf(false) }

    // Estado Settings y Permisos
    val isDarkTheme by settingsRepository.isDarkTheme.collectAsState()
    var hasPermission by remember { mutableStateOf(false) }

    // Estados del reproductor
    val currentSong by playerController.currentSong.collectAsState()
    val isPlaying by playerController.isPlaying.collectAsState()
    
    // Estado de favoritos
    val favoriteIds by favoritesRepository.favoriteIds.collectAsState()

    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current // Contexto para Toasts
    
    val permissions = mutableListOf<String>()

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        permissions.add(Manifest.permission.READ_MEDIA_AUDIO)
        permissions.add(Manifest.permission.POST_NOTIFICATIONS)
    } else {
        permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    val permissionsState = rememberMultiplePermissionsState(permissions) { granted ->
        val isStorageGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            granted[Manifest.permission.READ_MEDIA_AUDIO] == true
        } else {
            granted[Manifest.permission.READ_EXTERNAL_STORAGE] == true
        }

        hasPermission = isStorageGranted
        if (hasPermission) {
            scope.launch {
                val loadedSongs = musicRepository.getAllSongs()
                songs = loadedSongs
                folders = musicRepository.getMusicFolders(loadedSongs)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!permissionsState.allPermissionsGranted) {
            permissionsState.launchMultiplePermissionRequest()
        } else {
            hasPermission = true
            songs = musicRepository.getAllSongs()
            folders = musicRepository.getMusicFolders()
        }
    }

    if (!hasPermission) {
        PermissionScreen(onRequestPermission = { permissionsState.launchMultiplePermissionRequest() })
    } else if (showSettingsScreen) {
        com.musicplayer.ui.screens.SettingsScreen(
            isDarkTheme = isDarkTheme,
            onToggleTheme = { settingsRepository.toggleTheme() },
            onBack = { showSettingsScreen = false }
        )
    } else if (showEqualizerScreen) {
        EqualizerScreen(
            equalizerManager = equalizerManager,
            onBack = { showEqualizerScreen = false }
        )
    } else if (showPlayerScreen) {
        // Pantalla del reproductor (Ahora recibe la playlist)
        PlayerScreen(
            currentSong = currentSong,
            playlist = currentPlaylist, // Pasamos la lista actual
            isPlaying = isPlaying,
            isFavorite = currentSong?.let { favoriteIds.contains(it.id.toString()) } == true,
            onToggleFavorite = {
                currentSong?.let { favoritesRepository.toggleFavorite(it.id) }
            },
            getCurrentPosition = { playerController.getCurrentPosition() },
            getDuration = { playerController.getDuration() },
            onPlayPause = { playerController.playPause() },
            onNext = { playerController.skipToNext() },
            onPrevious = { playerController.skipToPrevious() },
            onSeek = { playerController.seekTo(it) },
            onSongSelected = { index ->
                playerController.setPlaylist(currentPlaylist, index)
            },
            onSetSleepTimer = { minutes ->
                playerController.setSleepTimer(minutes)
                if (minutes > 0) {
                    android.widget.Toast.makeText(context, "Música se detendrá en $minutes min", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    android.widget.Toast.makeText(context, "Temporizador cancelado", android.widget.Toast.LENGTH_SHORT).show()
                }
            },
            onBack = { showPlayerScreen = false },
            onOpenEqualizer = { showEqualizerScreen = true }
        )
    } else {
        // Pantalla Principal
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Music Player") },
                    actions = {
                        IconButton(onClick = { showSettingsScreen = true }) {
                            Icon(Icons.Default.Settings, contentDescription = "Configuración")
                        }
                        IconButton(onClick = { showEqualizerScreen = true }) {
                            Icon(Icons.Default.GraphicEq, contentDescription = "Ecualizador")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            bottomBar = {
                Column {
                    val song = currentSong
                    if (song != null) {
                        MiniPlayer(
                            song = song,
                            isPlaying = isPlaying,
                            onPlayPause = { playerController.playPause() },
                            onClick = { showPlayerScreen = true }
                        )
                    }
                    NavigationBar {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Default.MusicNote, "Canciones") },
                            label = { Text("Canciones") }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Default.Folder, "Carpetas") },
                            label = { Text("Carpetas") }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Default.AutoAwesome, "Smart AI") },
                            label = { Text("Smart AI") }
                        )
                    }
                }
            }
        ) { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues)) {
                when (selectedTab) {
                    0 -> SongsListScreen(
                        songs = songs,
                        currentSong = currentSong,
                        onSongClick = { playlist, index ->
                            currentPlaylist = playlist // Guardamos la playlist actual
                            playerController.setPlaylist(playlist, index)
                        }
                    )
                    1 -> FoldersScreen(
                        folders = folders,
                        currentSong = currentSong,
                        onSongClick = { folderSongs, index ->
                            currentPlaylist = folderSongs // Guardamos la playlist actual
                            playerController.setPlaylist(folderSongs, index)
                        }
                    )
                    2 -> com.musicplayer.ui.screens.SmartFeaturesScreen(
                        allSongs = songs,
                        onPlaylistGenerated = { playlist ->
                            if (playlist.isNotEmpty()) {
                                currentPlaylist = playlist // Guardamos la playlist actual
                                playerController.setPlaylist(playlist, 0)
                                showPlayerScreen = true
                            }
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
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Permiso necesario",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Necesitamos acceso a tu música para poder reproducirla",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onRequestPermission,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Conceder permiso")
            }
        }
    }
}

@Composable
fun MiniPlayer(
    song: Song,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            IconButton(onClick = onPlayPause) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
