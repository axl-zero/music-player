package com.musicplayer.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.musicplayer.data.model.Song
import com.musicplayer.ui.components.LyricsView
import com.musicplayer.ui.components.PlayerControls
import com.musicplayer.ui.components.SongItem
import com.musicplayer.utils.LyricLine
import com.musicplayer.utils.LyricsParser
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Pantalla del reproductor a pantalla completa
 * Incluye pestañas para Letras, acceso al Ecualizador, Favoritos y COLA DE REPRODUCCIÓN
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun PlayerScreen(
    currentSong: Song?,
    playlist: List<Song>, // Nueva lista de reproducción
    isPlaying: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    getCurrentPosition: () -> Long,
    getDuration: () -> Long,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onSongSelected: (Int) -> Unit, // Nuevo callback para seleccionar de la cola
    onSetSleepTimer: (Int) -> Unit, // Nuevo callback para el temporizador
    onBack: () -> Unit,
    onOpenEqualizer: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentPosition by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var showQueue by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()
    
    // Lyrics placeholder - Song definition needs update to support actual lyrics
    val currentLyrics = remember { emptyList<LyricLine>() }

    val pagerState = rememberPagerState(pageCount = { 2 })

    LaunchedEffect(currentSong) {
        if (currentSong != null) {
            currentPosition = getCurrentPosition()
            duration = getDuration()
        }
    }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (true) {
                currentPosition = getCurrentPosition()
                duration = getDuration()
                delay(1000)
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Reproduciendo") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Atrás")
                    }
                },
                actions = {
                    IconButton(onClick = onOpenEqualizer) {
                        Icon(Icons.Default.GraphicEq, "Ecualizador")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .padding(paddingValues)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Pager Indicator
            Row(
                Modifier
                    .wrapContentHeight()
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(pagerState.pageCount) { iteration ->
                    val color = if (pagerState.currentPage == iteration) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    Box(
                        modifier = Modifier
                            .padding(2.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                when (page) {
                    0 -> {
                        // Vista Principal con Controles
                        PlayerControls(
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            isFavorite = isFavorite,
                            onToggleFavorite = onToggleFavorite,
                            currentPosition = currentPosition,
                            duration = duration,
                            onPlayPause = onPlayPause,
                            onNext = onNext,
                            onPrevious = onPrevious,
                            onSeek = onSeek,
                            onOpenQueue = { showQueue = true }, // Abrir cola
                            onSetSleepTimer = onSetSleepTimer, // Pasar temporizador
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    1 -> {
                        // Vista de Letras
                        LyricsView(
                            lyrics = currentLyrics,
                            currentPosition = currentPosition,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
        
        // Modal Sheet para la Cola de Reproducción
        if (showQueue) {
            ModalBottomSheet(
                onDismissRequest = { showQueue = false },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.6f)) { // Ocupa el 60% de la pantalla
                    
                    Text(
                        text = "Cola de Reproducción",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    
                    LazyColumn {
                        itemsIndexed(playlist) { index, song ->
                            val isCurrent = currentSong?.id == song.id
                            SongItem(
                                song = song,
                                isPlaying = isCurrent,
                                onClick = {
                                    onSongSelected(index)
                                    // Cerrar cola opcionalmente, o dejarla abierta
                                    // scope.launch { sheetState.hide() }.invokeOnCompletion { showQueue = false }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TabPageIndicator(selected: Boolean) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.size(6.dp)
    ) {}
}
