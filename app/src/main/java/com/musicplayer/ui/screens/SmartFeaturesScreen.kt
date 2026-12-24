package com.musicplayer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiFoodBeverage
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musicplayer.data.model.Song
import com.musicplayer.utils.Mood
import com.musicplayer.utils.SmartPlaylistHelper

@Composable
fun SmartFeaturesScreen(
    allSongs: List<Song>,
    onPlaylistGenerated: (List<Song>) -> Unit
) {
    val scrollState = rememberScrollState()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // Título Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.AutoAwesome, 
                contentDescription = null, 
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Mixes",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = "Genera listas según tu ánimo o tiempo disponible",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // --- SECCIÓN 1: MOOD MODE ---
        Text(
            text = "Escucho según mi ánimo",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(16.dp))
        
        // Tarjetas de Ánimo
        MoodCard(
            title = "Tranquilo",
            subtitle = "Acústico, Piano, Relax",
            icon = Icons.Default.EmojiFoodBeverage,
            colors = listOf(Color(0xFF42A5F5), Color(0xFF1E88E5)),
            onClick = {
                val list = SmartPlaylistHelper.generateMoodPlaylist(allSongs, Mood.CHILL)
                onPlaylistGenerated(list)
            }
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        MoodCard(
            title = "Activo",
            subtitle = "Pop, Dance, Energía",
            icon = Icons.Default.Bolt,
            colors = listOf(Color(0xFFFFA726), Color(0xFFFB8C00)),
            onClick = {
                val list = SmartPlaylistHelper.generateMoodPlaylist(allSongs, Mood.ACTIVE)
                onPlaylistGenerated(list)
            }
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        MoodCard(
            title = "Intenso",
            subtitle = "Rock, Metal, Power",
            icon = Icons.Default.LocalFireDepartment,
            colors = listOf(Color(0xFFEF5350), Color(0xFFE53935)),
            onClick = {
                val list = SmartPlaylistHelper.generateMoodPlaylist(allSongs, Mood.INTENSE)
                onPlaylistGenerated(list)
            }
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        // --- SECCIÓN 2: TIME MODE ---
        Text(
            text = "Tengo poco tiempo",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(16.dp))
        
        TimeCard(allSongs = allSongs, onPlaylistGenerated = onPlaylistGenerated)
        
        Spacer(modifier = Modifier.height(80.dp)) // Espacio final
    }
}

@Composable
fun MoodCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    colors: List<Color>,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(colors))
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(40.dp)
                )
            }
        }
    }
}

@Composable
fun TimeCard(
    allSongs: List<Song>,
    onPlaylistGenerated: (List<Song>) -> Unit
) {
    var sliderValue by remember { mutableStateOf(15f) }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AccessTime, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Tengo ${sliderValue.toInt()} minutos",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Slider(
                value = sliderValue,
                onValueChange = { sliderValue = it },
                valueRange = 5f..60f,
                steps = 10,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                )
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Button(
                onClick = {
                    val list = SmartPlaylistHelper.generateTimeBasedPlaylist(allSongs, sliderValue.toInt())
                    onPlaylistGenerated(list)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Crear Playlist de ${sliderValue.toInt()} min")
            }
        }
    }
}
