package com.musicplayer.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.musicplayer.data.lyrics.LrcLibClient
import com.musicplayer.data.model.Song
import com.musicplayer.ui.components.LyricsView
import com.musicplayer.ui.components.PlayerControls
import com.musicplayer.ui.components.SongItem
import com.musicplayer.utils.LyricLine
import com.musicplayer.utils.LyricsParser
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun PlayerScreen(
    currentSong: Song?,
    playlist: List<Song>,
    isPlaying: Boolean,
    isFavorite: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    isOnline: Boolean,
    allowAutoLyricsFetch: Boolean,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    getCurrentPosition: () -> Long,
    getDuration: () -> Long,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onSongSelected: (Int) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onBack: () -> Unit,
    onOpenEqualizer: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var currentPosition by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var showQueue by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lyricsParser = remember { LyricsParser() }

    // Letras lazy por canción (no consulta red hasta abrir pestaña de Letras)
    var currentLyrics by remember(currentSong?.id) { mutableStateOf<List<LyricLine>>(emptyList()) }
    var lyricsSource by remember(currentSong?.id) { mutableStateOf<String?>(null) }
    var isLoadingLyrics by remember(currentSong?.id) { mutableStateOf(false) }
    var attemptedOnline by remember(currentSong?.id) { mutableStateOf(false) }

    val pagerState = rememberPagerState(pageCount = { 2 })

    // Selector SAF de archivo .lrc local
    val lrcPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isLoadingLyrics = true
                val parsed = context.contentResolver.openInputStream(uri)?.use { stream ->
                    lyricsParser.parseLrcStream(stream)
                }.orEmpty()
                currentLyrics = parsed
                lyricsSource = if (parsed.isNotEmpty()) "Archivo .lrc local" else "Archivo inválido"
                isLoadingLyrics = false
            }
        }
    }

    val fetchOnlineLyrics: () -> Unit = {
        val song = currentSong
        if (song != null && isOnline && !isLoadingLyrics) {
            scope.launch {
                isLoadingLyrics = true
                attemptedOnline = true
                val res = LrcLibClient.fetchSyncedLyrics(song.title, song.artist, song.duration)
                if (res != null) {
                    currentLyrics = res.lines
                    lyricsSource = res.source
                } else {
                    currentLyrics = emptyList()
                    lyricsSource = "Sin coincidencias en LRCLIB"
                }
                isLoadingLyrics = false
            }
        }
    }

    // Carga automática de letras solo cuando se abre Letras, hay red y la política lo permite
    LaunchedEffect(pagerState.currentPage, currentSong?.id, isOnline, allowAutoLyricsFetch) {
        if (pagerState.currentPage == 1 && currentSong != null && currentLyrics.isEmpty() && isOnline && allowAutoLyricsFetch && !attemptedOnline) {
            fetchOnlineLyrics()
        }
    }

    LaunchedEffect(currentSong) {
        if (currentSong != null) {
            currentPosition = getCurrentPosition()
            duration = getDuration()
        }
    }

    LaunchedEffect(isPlaying, currentSong?.id) {
        while (true) {
            currentPosition = getCurrentPosition()
            duration = getDuration()
            delay(if (isPlaying) 400L else 1000L)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = if (pagerState.currentPage == 0) "Reproduciendo" else "Letras",
                        style = MaterialTheme.typography.titleMedium
                    )
                },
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
                    containerColor = MaterialTheme.colorScheme.background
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
            // Indicador de página
            Row(
                Modifier
                    .wrapContentHeight()
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(pagerState.pageCount) { iteration ->
                    val isCurrent = pagerState.currentPage == iteration
                    val color = if (isCurrent) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    }
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(width = if (isCurrent) 20.dp else 6.dp, height = 6.dp)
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
                    0 -> PlayerControls(
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        isFavorite = isFavorite,
                        shuffleEnabled = shuffleEnabled,
                        repeatMode = repeatMode,
                        onToggleFavorite = onToggleFavorite,
                        onToggleShuffle = onToggleShuffle,
                        onCycleRepeat = onCycleRepeat,
                        currentPosition = currentPosition,
                        duration = duration,
                        onPlayPause = onPlayPause,
                        onNext = onNext,
                        onPrevious = onPrevious,
                        onSeek = { target ->
                            onSeek(target)
                            currentPosition = target
                        },
                        onOpenQueue = { showQueue = true },
                        onSetSleepTimer = onSetSleepTimer,
                        modifier = Modifier.fillMaxSize()
                    )

                    1 -> LyricsView(
                        lyrics = currentLyrics,
                        currentPosition = currentPosition,
                        sourceLabel = lyricsSource,
                        isLoading = isLoadingLyrics,
                        isOnline = isOnline,
                        onPickLocalLrc = { lrcPickerLauncher.launch(arrayOf("*/*")) },
                        onRetryOnline = fetchOnlineLyrics,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        if (showQueue) {
            ModalBottomSheet(
                onDismissRequest = { showQueue = false },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.62f)
                ) {
                    Text(
                        text = "Cola de reproducción (${playlist.size})",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    LazyColumn {
                        itemsIndexed(
                            items = playlist,
                            key = { idx, song -> "${idx}_${song.id}" }
                        ) { index, song ->
                            val isCurrent = currentSong?.id == song.id
                            SongItem(
                                song = song,
                                isPlaying = isCurrent,
                                onClick = { onSongSelected(index) }
                            )
                        }
                    }
                }
            }
        }
    }
}
