package com.musicplayer.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.musicplayer.ui.theme.KodaCyan
import com.musicplayer.ui.theme.KodaEmerald
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.musicplayer.data.db.ListeningStats
import com.musicplayer.data.db.PlayHistoryEntity
import com.musicplayer.data.db.PlaylistSummary
import com.musicplayer.data.model.Song
import com.musicplayer.ui.components.SongItem
import kotlinx.coroutines.flow.Flow

private enum class LibrarySection(val label: String) {
    SONGS("Canciones"),
    FAVORITES("Favoritas"),
    ALBUMS("Álbumes"),
    ARTISTS("Artistas"),
    PLAYLISTS("Playlists"),
    HISTORY("Historial")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    songs: List<Song>,
    currentSong: Song?,
    favoriteIds: Set<String>,
    playlists: List<PlaylistSummary>,
    recentHistory: List<PlayHistoryEntity>,
    listeningStats: ListeningStats,
    observePlaylistSongIds: (Long) -> Flow<List<Long>>,
    onSongClick: (List<Song>, Int) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onUpdatePlaylist: (Long, String, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddSongToPlaylist: (Long, Song) -> Unit,
    onRemoveSongFromPlaylist: (Long, Long) -> Unit,
    onMoveSongInPlaylist: (Long, Int, Int) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSectionName by rememberSaveable { mutableStateOf(LibrarySection.SONGS.name) }
    val selectedSection = LibrarySection.entries.firstOrNull { it.name == selectedSectionName }
        ?: LibrarySection.SONGS

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedAlbum by remember { mutableStateOf<String?>(null) }
    var selectedArtist by remember { mutableStateOf<String?>(null) }
    var selectedPlaylist by remember { mutableStateOf<PlaylistSummary?>(null) }

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingPlaylist by remember { mutableStateOf<PlaylistSummary?>(null) }
    var songForPlaylistPicker by remember { mutableStateOf<Song?>(null) }

    // Drill-down views with BackHandler
    selectedAlbum?.let { albumName ->
        BackHandler { selectedAlbum = null }
        val albumSongs = remember(songs, albumName) { songs.filter { it.album == albumName } }
        DrillDownSongsView(
            title = albumName,
            subtitle = formatSongCount(albumSongs.size),
            songs = albumSongs,
            currentSong = currentSong,
            favoriteIds = favoriteIds,
            onBack = { selectedAlbum = null },
            onSongClick = onSongClick,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onToggleFavorite = onToggleFavorite,
            onPickPlaylist = { songForPlaylistPicker = it }
        )
        PlaylistPickerDialog(
            song = songForPlaylistPicker,
            playlists = playlists,
            onDismiss = { songForPlaylistPicker = null },
            onSelectPlaylist = { pl, s ->
                onAddSongToPlaylist(pl.id, s)
                songForPlaylistPicker = null
            },
            onCreateNew = { showCreateDialog = true }
        )
        PlaylistFormDialog(
            visible = showCreateDialog,
            title = "Nueva playlist",
            initialName = "",
            initialDescription = "",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, desc ->
                onCreatePlaylist(name, desc)
                showCreateDialog = false
            }
        )
        return
    }

    selectedArtist?.let { artistName ->
        BackHandler { selectedArtist = null }
        val artistSongs = remember(songs, artistName) { songs.filter { it.artist == artistName } }
        DrillDownSongsView(
            title = artistName,
            subtitle = formatSongCount(artistSongs.size),
            songs = artistSongs,
            currentSong = currentSong,
            favoriteIds = favoriteIds,
            onBack = { selectedArtist = null },
            onSongClick = onSongClick,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onToggleFavorite = onToggleFavorite,
            onPickPlaylist = { songForPlaylistPicker = it }
        )
        PlaylistPickerDialog(
            song = songForPlaylistPicker,
            playlists = playlists,
            onDismiss = { songForPlaylistPicker = null },
            onSelectPlaylist = { pl, s ->
                onAddSongToPlaylist(pl.id, s)
                songForPlaylistPicker = null
            },
            onCreateNew = { showCreateDialog = true }
        )
        PlaylistFormDialog(
            visible = showCreateDialog,
            title = "Nueva playlist",
            initialName = "",
            initialDescription = "",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, desc ->
                onCreatePlaylist(name, desc)
                showCreateDialog = false
            }
        )
        return
    }

    selectedPlaylist?.let { summary ->
        val freshSummary = playlists.firstOrNull { it.id == summary.id } ?: summary
        BackHandler { selectedPlaylist = null }
        val orderedIds by observePlaylistSongIds(freshSummary.id).collectAsState(initial = emptyList())
        val songsById = remember(songs) { songs.associateBy { it.id } }
        val playlistSongs = remember(orderedIds, songsById) {
            orderedIds.mapNotNull { songsById[it] }
        }
        PlaylistDetailView(
            summary = freshSummary,
            songs = playlistSongs,
            currentSong = currentSong,
            onBack = { selectedPlaylist = null },
            onPlayAll = { if (playlistSongs.isNotEmpty()) onSongClick(playlistSongs, 0) },
            onSongClick = { idx -> onSongClick(playlistSongs, idx) },
            onMoveUp = { idx -> onMoveSongInPlaylist(freshSummary.id, idx, idx - 1) },
            onMoveDown = { idx -> onMoveSongInPlaylist(freshSummary.id, idx, idx + 1) },
            onRemoveSong = { songId -> onRemoveSongFromPlaylist(freshSummary.id, songId) },
            onEdit = { editingPlaylist = freshSummary },
            onDelete = {
                onDeletePlaylist(freshSummary.id)
                selectedPlaylist = null
            }
        )
        PlaylistFormDialog(
            visible = editingPlaylist != null,
            title = "Editar playlist",
            initialName = editingPlaylist?.name.orEmpty(),
            initialDescription = editingPlaylist?.description.orEmpty(),
            onDismiss = { editingPlaylist = null },
            onConfirm = { name, desc ->
                editingPlaylist?.let { onUpdatePlaylist(it.id, name, desc) }
                editingPlaylist = null
            }
        )
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header OLED
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Biblioteca",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = formatSongCount(songs.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (selectedSection == LibrarySection.PLAYLISTS) {
                        IconButton(onClick = { showCreateDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Nueva playlist",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Segmented filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LibrarySection.entries.forEach { section ->
                        FilterChip(
                            selected = selectedSection == section,
                            onClick = { selectedSectionName = section.name },
                            label = { Text(section.label) }
                        )
                    }
                }

                if (selectedSection == LibrarySection.SONGS || selectedSection == LibrarySection.FAVORITES) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Buscar en biblioteca...", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Limpiar")
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }
            }
        }

        // Body per section
        when (selectedSection) {
            LibrarySection.SONGS, LibrarySection.FAVORITES -> {
                val baseList = remember(songs, favoriteIds, selectedSection) {
                    if (selectedSection == LibrarySection.FAVORITES) {
                        songs.filter { favoriteIds.contains(it.id.toString()) }
                    } else {
                        songs
                    }
                }
                val filtered = remember(baseList, searchQuery) {
                    if (searchQuery.isBlank()) baseList
                    else baseList.filter {
                        it.title.contains(searchQuery, ignoreCase = true) ||
                            it.artist.contains(searchQuery, ignoreCase = true) ||
                            it.album.contains(searchQuery, ignoreCase = true)
                    }
                }

                if (filtered.isEmpty()) {
                    EmptyStateBox(
                        icon = if (selectedSection == LibrarySection.FAVORITES) Icons.Default.FavoriteBorder else Icons.Default.MusicNote,
                        message = when {
                            selectedSection == LibrarySection.FAVORITES && searchQuery.isBlank() ->
                                "Aún no tienes canciones favoritas."
                            searchQuery.isNotBlank() ->
                                "Sin resultados para \"$searchQuery\"."
                            else -> "No se encontró música en el dispositivo."
                        }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        itemsIndexed(filtered, key = { _, song -> song.id }) { index, song ->
                            SongItemWithMenu(
                                song = song,
                                isPlaying = currentSong?.id == song.id,
                                isFavorite = favoriteIds.contains(song.id.toString()),
                                onClick = { onSongClick(filtered, index) },
                                onPlayNext = { onPlayNext(song) },
                                onAddToQueue = { onAddToQueue(song) },
                                onToggleFavorite = { onToggleFavorite(song) },
                                onAddToPlaylist = { songForPlaylistPicker = song }
                            )
                            Divider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }

            LibrarySection.ALBUMS -> {
                val albums = remember(songs) {
                    songs.groupBy { it.album.ifBlank { "Álbum desconocido" } }
                        .entries.sortedBy { it.key.lowercase() }
                }
                if (albums.isEmpty()) {
                    EmptyStateBox(Icons.Default.Album, "No hay álbumes para mostrar.")
                } else {
                    // Grilla 2 columnas estilo Apple Music (ref 170741)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        gridItems(albums, key = { it.key }) { (album, albumSongs) ->
                            val lead = albumSongs.firstOrNull()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedAlbum = album }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(
                                                    MaterialTheme.colorScheme.surfaceVariant,
                                                    MaterialTheme.colorScheme.primaryContainer
                                                )
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Album,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                        modifier = Modifier.size(48.dp)
                                    )
                                    AsyncImage(
                                        model = lead?.albumArtUri,
                                        contentDescription = album,
                                        modifier = Modifier.matchParentSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = album,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${lead?.artist.orEmpty()} · ${formatSongCount(albumSongs.size)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            LibrarySection.ARTISTS -> {
                val artists = remember(songs) {
                    songs.groupBy { it.artist.ifBlank { "Artista desconocido" } }
                        .entries.sortedBy { it.key.lowercase() }
                }
                if (artists.isEmpty()) {
                    EmptyStateBox(Icons.Default.Person, "No hay artistas para mostrar.")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(artists, key = { it.key }) { (artist, artistSongs) ->
                            GroupRow(
                                icon = Icons.Default.Person,
                                title = artist,
                                subtitle = formatSongCount(artistSongs.size),
                                onClick = { selectedArtist = artist }
                            )
                            Divider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }

            LibrarySection.PLAYLISTS -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Tarjeta fija "+ Nueva playlist" estilo refs 170944 / 170951
                    item {
                        Surface(
                            onClick = { showCreateDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            Brush.linearGradient(colors = listOf(KodaEmerald, KodaCyan))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = "Nueva playlist",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Crea una colección personalizada",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (playlists.isEmpty()) {
                        item {
                            Text(
                                text = "Aún no tienes playlists. Toca «Nueva playlist» para empezar.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 20.dp, horizontal = 4.dp)
                            )
                        }
                    } else {
                        items(playlists, key = { it.id }) { pl ->
                            Surface(
                                onClick = { selectedPlaylist = pl },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.QueueMusic,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pl.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = buildString {
                                                append(formatSongCount(pl.songCount))
                                                if (pl.description.isNotBlank()) append(" · ${pl.description}")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LibrarySection.HISTORY -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        StatsSummaryCard(
                            stats = listeningStats,
                            hasHistory = recentHistory.isNotEmpty(),
                            onClearHistory = onClearHistory
                        )
                    }

                    if (recentHistory.isEmpty()) {
                        item {
                            Text(
                                text = "Reproduce una canción para comenzar tu historial y estadísticas.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        }
                    } else {
                        item {
                            Text(
                                text = "Recientes",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        items(recentHistory, key = { it.id }) { entry ->
                            val matchedSong = songs.firstOrNull { it.id == entry.songId }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = matchedSong != null) {
                                        if (matchedSong != null) {
                                            val idx = songs.indexOfFirst { it.id == matchedSong.id }
                                            if (idx >= 0) onSongClick(songs, idx)
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = entry.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = formatRelativeTime(entry.playedAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    PlaylistFormDialog(
        visible = showCreateDialog,
        title = "Nueva playlist",
        initialName = "",
        initialDescription = "",
        onDismiss = { showCreateDialog = false },
        onConfirm = { name, desc ->
            onCreatePlaylist(name, desc)
            showCreateDialog = false
        }
    )

    PlaylistPickerDialog(
        song = songForPlaylistPicker,
        playlists = playlists,
        onDismiss = { songForPlaylistPicker = null },
        onSelectPlaylist = { pl, s ->
            onAddSongToPlaylist(pl.id, s)
            songForPlaylistPicker = null
        },
        onCreateNew = { showCreateDialog = true }
    )
}

@Composable
private fun SongItemWithMenu(
    song: Song,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    SongItem(
        song = song,
        onClick = onClick,
        isPlaying = isPlaying,
        trailingContent = {
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Más opciones",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Reproducir a continuación") },
                        leadingIcon = { Icon(Icons.Default.PlayArrow, null) },
                        onClick = {
                            menuExpanded = false
                            onPlayNext()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Añadir a la cola") },
                        leadingIcon = { Icon(Icons.Default.QueueMusic, null) },
                        onClick = {
                            menuExpanded = false
                            onAddToQueue()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Añadir a playlist") },
                        leadingIcon = { Icon(Icons.Default.PlaylistAdd, null) },
                        onClick = {
                            menuExpanded = false
                            onAddToPlaylist()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isFavorite) "Quitar de favoritos" else "Añadir a favoritos") },
                        leadingIcon = {
                            Icon(
                                if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                null
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleFavorite()
                        }
                    )
                }
            }
        }
    )
}

@Composable
private fun GroupRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DrillDownSongsView(
    title: String,
    subtitle: String,
    songs: List<Song>,
    currentSong: Song?,
    favoriteIds: Set<String>,
    onBack: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onPickPlaylist: (Song) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            itemsIndexed(songs, key = { _, song -> song.id }) { idx, song ->
                SongItemWithMenu(
                    song = song,
                    isPlaying = currentSong?.id == song.id,
                    isFavorite = favoriteIds.contains(song.id.toString()),
                    onClick = { onSongClick(songs, idx) },
                    onPlayNext = { onPlayNext(song) },
                    onAddToQueue = { onAddToQueue(song) },
                    onToggleFavorite = { onToggleFavorite(song) },
                    onAddToPlaylist = { onPickPlaylist(song) }
                )
                Divider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }
    }
}

@Composable
private fun PlaylistDetailView(
    summary: PlaylistSummary,
    songs: List<Song>,
    currentSong: Song?,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onSongClick: (Int) -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onRemoveSong: (Long) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = formatSongCount(songs.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                }
            }
        }

        if (songs.isNotEmpty()) {
            // Botones gemelos Play + Shuffle estilo ref 170755
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPlayAll,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reproducir")
                }
                FilledTonalButton(
                    onClick = { onSongClick((0 until songs.size).random()) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Shuffle, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Aleatorio")
                }
            }
        }

        if (songs.isEmpty()) {
            EmptyStateBox(
                icon = Icons.Default.QueueMusic,
                message = "Playlist vacía. Usa el menú ⋮ en Canciones para agregar pistas."
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                itemsIndexed(songs, key = { _, song -> song.id }) { idx, song ->
                    SongItem(
                        song = song,
                        isPlaying = currentSong?.id == song.id,
                        onClick = { onSongClick(idx) },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onMoveUp(idx) },
                                    enabled = idx > 0,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.ArrowUpward, "Subir", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onMoveDown(idx) },
                                    enabled = idx < songs.lastIndex,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.ArrowDownward, "Bajar", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onRemoveSong(song.id) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.Close, "Quitar", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    )
                    Divider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsSummaryCard(
    stats: ListeningStats,
    hasHistory: Boolean,
    onClearHistory: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Estadísticas locales",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (hasHistory) {
                    TextButton(onClick = onClearHistory) {
                        Text("Limpiar")
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatPill("Reproducciones", stats.totalPlays.toString())
                StatPill("Últimos 30 días", stats.playsLast30Days.toString())
                StatPill("Tiempo", formatTotalMinutes(stats.totalDurationMs))
            }
            if (stats.topArtists.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Artistas más escuchados",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                stats.topArtists.take(3).forEachIndexed { idx, artist ->
                    Text(
                        text = "${idx + 1}. ${artist.artist} (${artist.plays})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PlaylistFormDialog(
    visible: Boolean,
    title: String,
    initialName: String,
    initialDescription: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    if (!visible) return
    var name by remember(initialName) { mutableStateOf(initialName) }
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción (opcional)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, description) },
                enabled = name.isNotBlank()
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun PlaylistPickerDialog(
    song: Song?,
    playlists: List<PlaylistSummary>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (PlaylistSummary, Song) -> Unit,
    onCreateNew: () -> Unit
) {
    if (song == null) return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Añadir a playlist") },
        text = {
            if (playlists.isEmpty()) {
                Text("Aún no tienes playlists. Crea una para guardar \"${song.title}\".")
            } else {
                Column {
                    playlists.forEach { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectPlaylist(pl, song) }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.QueueMusic, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("${pl.name} (${pl.songCount})")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onCreateNew()
            }) { Text("Nueva playlist") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
private fun EmptyStateBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(56.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatSongCount(count: Int): String =
    if (count == 1) "1 canción" else "$count canciones"

private fun formatTotalMinutes(durationMs: Long): String {
    val totalMin = durationMs / 60_000L
    return if (totalMin >= 60L) {
        val h = totalMin / 60L
        val m = totalMin % 60L
        "${h}h ${m}m"
    } else {
        "${totalMin} min"
    }
}

private fun formatRelativeTime(timestampMs: Long): String {
    val diffMin = ((System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)) / 60_000L
    return when {
        diffMin < 1L -> "ahora"
        diffMin < 60L -> "hace ${diffMin}m"
        diffMin < 1440L -> "hace ${diffMin / 60L}h"
        else -> "hace ${diffMin / 1440L}d"
    }
}
