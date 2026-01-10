package com.musicplayer.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musicplayer.utils.LyricLine
import kotlinx.coroutines.launch

/**
 * Componente que muestra las letras sincronizadas con scroll automático
 */
@Composable
fun LyricsView(
    lyrics: List<LyricLine>,
    currentPosition: Long,
    modifier: Modifier = Modifier
) {
    if (lyrics.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No hay letras disponibles\n(Agrega un archivo .lrc en la misma carpeta)",
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    
    // Encontrar el índice de la línea actual
    // Es la última línea cuyo tiempo es menor o igual a la posición actual
    val currentIndex = remember(currentPosition, lyrics) {
        val index = lyrics.indexOfLast { it.timeMs <= currentPosition }
        if (index >= 0) index else 0
    }
    
    // Auto-scroll suave a la línea actual
    LaunchedEffect(currentIndex) {
        if (currentIndex >= 0) {
            // Scrollear para que la línea quede algo centrada (offset visual)
             scope.launch {
                // Scroll simple al item
                listState.animateScrollToItem(
                    index = if (currentIndex > 0) currentIndex - 1 else 0
                )
             }
        }
    }
    
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 120.dp), // Espacio extra arriba/abajo
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        itemsIndexed(lyrics) { index, line ->
            val isActive = index == currentIndex
            
            // Colorear la línea activa
            val alpha = if (isActive) 1.0f else 0.6f
            
            Text(
                text = line.text,
                style = if (isActive) 
                    MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    )
                else 
                    MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 18.sp
                    ),
                color = if (isActive)
                    MaterialTheme.colorScheme.primary
                else
                    MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp, horizontal = 16.dp)
            )
        }
    }
}
