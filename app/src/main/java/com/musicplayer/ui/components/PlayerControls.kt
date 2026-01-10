package com.musicplayer.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.musicplayer.data.model.Song
import kotlinx.coroutines.delay

/**
 * Componente del reproductor principal
 * Muestra la canción actual con portada grande, controles y barra de progreso
 * 
 * @param currentSong Canción que se está reproduciendo
 * @param isPlaying Si está reproduciendo o pausado
 * @param currentPosition Posición actual en milisegundos
 * @param onPlayPause Acción para reproducir/pausar
 * @param onNext Acción para siguiente canción
 * @param onPrevious Acción para canción anterior
 * @param onSeek Acción para buscar a una posición
 */
@Composable
fun PlayerControls(
    currentSong: Song?,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    currentPosition: Long,
    duration: Long,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onOpenQueue: () -> Unit, // Callback para abrir la cola
    onSetSleepTimer: (Int) -> Unit, // Callback para el temporizador
    modifier: Modifier = Modifier
) {
    // Estado para el menú del temporizador
    var showTimerMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, bottom = 16.dp, top = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        if (currentSong != null) {
            // ... (Resto del código igual hasta la fila inferior) ...
            Spacer(modifier = Modifier.weight(0.1f))
            
            // Portada del álbum (grande)
            AsyncImage(
                model = currentSong.albumArtUri,
                contentDescription = "Album art",
                modifier = Modifier
                    .size(280.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop
            )
            
            Spacer(modifier = Modifier.weight(0.1f))
            
            // Fila de Título y Favorito
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    // Título de la canción
                    Text(
                        text = currentSong.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    Text(
                        text = currentSong.artist,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Barra de progreso
            ProgressBar(
                currentPosition = currentPosition,
                duration = duration,
                onSeek = onSeek
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Controles de reproducción
            PlaybackControls(
                isPlaying = isPlaying,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onPrevious = onPrevious
            )
            
            Spacer(modifier = Modifier.weight(0.1f))
            
            // Fila inferior de herramientas (Cola, etc.)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Shuffle (Visual por ahora)
                IconButton(onClick = { /* TODO: Implementar Shuffle */ }) {
                    Icon(
                        Icons.Default.Shuffle, 
                        contentDescription = "Aleatorio",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Botón de COLA DE REPRODUCCIÓN
                FilledTonalButton(
                    onClick = onOpenQueue,
                    colors = ButtonDefaults.filledTonalButtonColors(
                         containerColor = MaterialTheme.colorScheme.secondaryContainer,
                         contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Icon(Icons.Default.QueueMusic, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cola")
                }

                // Botón de TEMPORIZADOR (Sleep Timer) con Menú
                Box {
                    IconButton(onClick = { showTimerMenu = true }) {
                        Icon(
                            Icons.Default.Timer, 
                            contentDescription = "Temporizador",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    
                    DropdownMenu(
                        expanded = showTimerMenu,
                        onDismissRequest = { showTimerMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Desactivar") },
                            onClick = { 
                                onSetSleepTimer(0)
                                showTimerMenu = false 
                            },
                            leadingIcon = { Icon(Icons.Default.Close, null) }
                        )
                        Divider()
                        val times = listOf(10, 15, 30, 45, 60, 80, 120)
                        times.forEach { minutes ->
                            DropdownMenuItem(
                                text = { Text("$minutes min") },
                                onClick = { 
                                    onSetSleepTimer(minutes)
                                    showTimerMenu = false 
                                }
                            )
                        }
                    }
                }
            }
        } else {
            // ... (Estado vacío) ...
            Text(
                text = "No hay canción seleccionada",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Barra de progreso con tiempo actual y total
 */
@Composable
private fun ProgressBar(
    currentPosition: Long,
    duration: Long,
    onSeek: (Long) -> Unit
) {
    Column {
        // Slider de progreso
        var sliderPosition by remember { mutableStateOf(currentPosition.toFloat()) }
        var isUserSeeking by remember { mutableStateOf(false) }
        
        // Actualizar slider cuando cambia la posición (solo si el usuario no está buscando)
        LaunchedEffect(currentPosition) {
            if (!isUserSeeking) {
                sliderPosition = currentPosition.toFloat()
            }
        }
        
        Slider(
            value = sliderPosition,
            onValueChange = { 
                isUserSeeking = true
                sliderPosition = it 
            },
            onValueChangeFinished = {
                isUserSeeking = false
                onSeek(sliderPosition.toLong())
            },
            valueRange = 0f..duration.toFloat().coerceAtLeast(1f),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
        
        // Tiempos (actual / total)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatTime(currentPosition),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatTime(duration),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Controles de reproducción (anterior, play/pause, siguiente)
 */
@Composable
private fun PlaybackControls(
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Botón anterior
        IconButton(
            onClick = onPrevious,
            modifier = Modifier.size(64.dp)
        ) {
            Icon(
                imageVector = Icons.Default.SkipPrevious,
                contentDescription = "Previous",
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        
        // Botón play/pause (más grande y con animación)
        val scale by animateFloatAsState(
            targetValue = if (isPlaying) 1f else 1.1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
        
        FilledIconButton(
            onClick = onPlayPause,
            modifier = Modifier
                .size(80.dp)
                .scale(scale),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onPrimary
            )
        }
        
        // Botón siguiente
        IconButton(
            onClick = onNext,
            modifier = Modifier.size(64.dp)
        ) {
            Icon(
                imageVector = Icons.Default.SkipNext,
                contentDescription = "Next",
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

/**
 * Formatea milisegundos a formato MM:SS
 */
private fun formatTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%02d:%02d", minutes, seconds)
}
