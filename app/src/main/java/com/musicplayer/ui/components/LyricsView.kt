package com.musicplayer.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musicplayer.utils.LyricLine

/**
 * Vista de letras editorial inspirada en las referencias (refs 170835 / 170910 / 170926):
 * - Tipografía alineada a la izquierda con verso activo grande y nítido
 * - Botón "Aa" para alternar tamaño (normal / grande)
 * - Fondo degradado sutil tipo tarjeta editorial
 * - Usa `when` (nunca `return@Column`) para compatibilidad total con Compose 1.5.4
 */
@Composable
fun LyricsView(
    lyrics: List<LyricLine>,
    currentPosition: Long,
    sourceLabel: String?,
    isLoading: Boolean,
    isOnline: Boolean,
    onPickLocalLrc: () -> Unit,
    onRetryOnline: () -> Unit,
    modifier: Modifier = Modifier
) {
    var largeText by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        // Barra superior compacta: fuente, botón Aa y selector .lrc
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = sourceLabel ?: if (isOnline) "Red disponible (LRCLIB)" else "Sin conexión",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { largeText = !largeText },
                    shape = CircleShape,
                    color = if (largeText) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "Aa",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (largeText) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                OutlinedButton(
                    onClick = onPickLocalLrc,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cargar .lrc", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        when {
            isLoading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Buscando letras sincronizadas...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            lyrics.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (!isOnline) {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    Text(
                        text = if (isOnline) {
                            "No se encontraron letras para esta canción.\nPuedes cargar un archivo .lrc local."
                        } else {
                            "Sin conexión a Internet.\nConéctate a Wi-Fi/datos para buscar en LRCLIB o carga un .lrc local."
                        },
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    if (isOnline) {
                        FilledTonalButton(onClick = onRetryOnline) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Buscar en LRCLIB")
                        }
                    }
                }
            }

            else -> {
                val listState = rememberLazyListState()
                val currentIndex = remember(currentPosition, lyrics) {
                    val idx = lyrics.indexOfLast { it.timeMs <= currentPosition }
                    if (idx >= 0) idx else 0
                }

                LaunchedEffect(currentIndex) {
                    listState.animateScrollToItem(index = (currentIndex - 1).coerceAtLeast(0))
                }

                val activeSp = if (largeText) 30.sp else 25.sp
                val activeLineSp = if (largeText) 38.sp else 32.sp
                val inactiveSp = if (largeText) 21.sp else 18.sp
                val inactiveLineSp = if (largeText) 28.sp else 25.sp

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 48.dp, bottom = 120.dp, start = 24.dp, end = 24.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    itemsIndexed(lyrics, key = { index, line -> "${index}_${line.timeMs}" }) { index, line ->
                        val isActive = index == currentIndex
                        val targetAlpha by animateFloatAsState(
                            targetValue = if (isActive) 1f else 0.42f,
                            label = "lyric_alpha"
                        )
                        val targetScale by animateFloatAsState(
                            targetValue = if (isActive) 1.01f else 0.98f,
                            label = "lyric_scale"
                        )

                        Text(
                            text = line.text,
                            style = if (isActive) {
                                MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = activeSp,
                                    lineHeight = activeLineSp
                                )
                            } else {
                                MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = inactiveSp,
                                    lineHeight = inactiveLineSp
                                )
                            },
                            color = if (isActive) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Start,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp)
                                .alpha(targetAlpha)
                                .scale(targetScale)
                        )
                    }
                }
            }
        }
    }
}
