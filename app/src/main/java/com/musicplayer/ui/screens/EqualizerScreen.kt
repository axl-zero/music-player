package com.musicplayer.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.musicplayer.utils.EqualizerManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(
    equalizerManager: EqualizerManager,
    audioSessionId: Int,
    onBack: () -> Unit
) {
    val bandLevels by equalizerManager.bandLevels.collectAsState()
    val isAvailable by equalizerManager.isAvailable.collectAsState()
    val errorMessage by equalizerManager.errorMessage.collectAsState()
    val presets = listOf("Flat", "Rock", "Pop", "Jazz", "Classical", "Bass Boost")
    var selectedPreset by remember { mutableStateOf("Flat") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ecualizador") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Atrás")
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
            // Estado honesto de enlace a ExoPlayer.audioSessionId
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (isAvailable) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ) {
                Text(
                    text = if (isAvailable) {
                        "Enlazado a la sesión de audio #$audioSessionId (solo afecta a Koda)"
                    } else {
                        errorMessage ?: "Reproduce una canción para activar el ecualizador real."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isAvailable) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(14.dp)
                )
            }

            Text(
                text = "Presets",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(presets) { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        enabled = isAvailable,
                        onClick = {
                            selectedPreset = preset
                            equalizerManager.applyPreset(preset)
                        },
                        label = { Text(preset) }
                    )
                }
            }

            Divider(modifier = Modifier.padding(vertical = 10.dp))

            Text(
                text = "Bandas de frecuencia",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(equalizerManager.numberOfBands.toInt()) { index ->
                    val band = index.toShort()
                    val frequency = equalizerManager.getCenterFreq(band)
                    val level = bandLevels[band] ?: 0
                    val min = equalizerManager.bandLevelRange[0].toFloat()
                    val max = equalizerManager.bandLevelRange[1].toFloat()

                    if (max > min) {
                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (frequency >= 1000) "${frequency / 1000} kHz" else "$frequency Hz",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "${level / 100} dB",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Slider(
                                value = level.toFloat().coerceIn(min, max),
                                enabled = isAvailable,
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
