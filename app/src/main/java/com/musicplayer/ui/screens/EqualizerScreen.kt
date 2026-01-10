package com.musicplayer.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.musicplayer.utils.EqualizerManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(
    equalizerManager: EqualizerManager,
    onBack: () -> Unit
) {
    val bandLevels by equalizerManager.bandLevels.collectAsState()
    val presets = listOf("Flat", "Rock", "Pop", "Jazz", "Classical", "Bass Boost")
    var selectedPreset by remember { mutableStateOf("Flat") }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ecualizador") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Selector de Presets
            Text(
                text = "Presets",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp)
            )
            
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(presets) { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = {
                            selectedPreset = preset
                            equalizerManager.applyPreset(preset)
                        },
                        label = { Text(preset) }
                    )
                }
            }
            
            Divider(modifier = Modifier.padding(vertical = 16.dp))
            
            // Sliders manuales
            Text(
                text = "Personalizado",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(equalizerManager.numberOfBands.toInt()) { index ->
                    val band = index.toShort()
                    val frequency = equalizerManager.getCenterFreq(band)
                    val level = bandLevels[band] ?: 0
                    
                    // Aseguramos que el rango sea válido para el Slider (evitar crash si min > max)
                    val min = equalizerManager.bandLevelRange[0].toFloat()
                    val max = equalizerManager.bandLevelRange[1].toFloat()
                    
                    if (max > min) {
                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (frequency >= 1000) "${frequency/1000} kHz" else "$frequency Hz",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "${level / 100} dB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            
                            Slider(
                                value = level.toFloat().coerceIn(min, max),
                                onValueChange = { newValue ->
                                    equalizerManager.setBandLevel(band, newValue.toInt().toShort())
                                    selectedPreset = "Custom"
                                },
                                valueRange = min..max
                            )
                        }
                    }
                }
            }
        }
    }
}
