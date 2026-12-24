package com.musicplayer.ui.screens

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.musicplayer.data.LyricsNetworkPolicy
import com.musicplayer.data.recognition.RecognitionBackend
import com.musicplayer.utils.NetworkStatus

/**
 * Pantalla de configuración de Koda con controles 100% reales y persistentes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    isDarkTheme: Boolean,
    dynamicColor: Boolean,
    minDurationSeconds: Int,
    crossfadeSeconds: Int,
    lyricsNetworkPolicy: LyricsNetworkPolicy,
    recognitionBackend: RecognitionBackend,
    activeApiKey: String,
    networkStatus: NetworkStatus,
    songCount: Int,
    folderCount: Int,
    cacheSizeLabel: String,
    onToggleTheme: () -> Unit,
    onToggleDynamicColor: () -> Unit,
    onSetMinDurationSeconds: (Int) -> Unit,
    onSetCrossfadeSeconds: (Int) -> Unit,
    onSetLyricsNetworkPolicy: (LyricsNetworkPolicy) -> Unit,
    onSetRecognitionBackend: (RecognitionBackend) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onOpenRadar: () -> Unit,
    onRescanLibrary: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onClearImageCache: () -> Unit
) {
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val scrollState = rememberScrollState()
    var apiKeyDraft by remember(recognitionBackend, activeApiKey) { mutableStateOf(activeApiKey) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Encabezado
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Ajustes",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // === APARIENCIA ===
        SectionLabel("Apariencia")
        SettingsCard {
            SettingsToggleRow(
                icon = if (isDarkTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                title = "Modo oscuro (OLED)",
                subtitle = if (isDarkTheme) "Obsidiana activa para ahorrar batería" else "Tema claro activo",
                checked = isDarkTheme,
                onCheckedChange = { onToggleTheme() }
            )
            SettingsDivider()
            SettingsToggleRow(
                icon = Icons.Default.Palette,
                title = "Colores dinámicos",
                subtitle = if (supportsDynamicColor) {
                    if (dynamicColor) "Material You activo" else "Usando paleta firma Koda"
                } else {
                    "Disponible en Android 12 o superior"
                },
                checked = dynamicColor && supportsDynamicColor,
                enabled = supportsDynamicColor,
                onCheckedChange = { onToggleDynamicColor() }
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // === AUDIO Y BIBLIOTECA ===
        SectionLabel("Audio y biblioteca")
        SettingsCard {
            SettingsActionRow(
                icon = Icons.Default.GraphicEq,
                title = "Ecualizador",
                subtitle = "Bandas reales enlazadas a la sesión de Koda",
                onClick = onOpenEqualizer
            )
            SettingsDivider()
            SettingsActionRow(
                icon = Icons.Default.Refresh,
                title = "Reescanear biblioteca",
                subtitle = "${if (songCount == 1) "1 canción" else "$songCount canciones"} · ${if (folderCount == 1) "1 carpeta" else "$folderCount carpetas"}",
                onClick = onRescanLibrary
            )
            SettingsDivider()
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LibraryMusic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Duración mínima de pista",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (minDurationSeconds == 0) {
                                "Mostrando todos los audios de música"
                            } else {
                                "Ocultar audios menores a $minDurationSeconds s"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0, 15, 30, 45, 60).forEach { seconds ->
                        FilterChip(
                            selected = minDurationSeconds == seconds,
                            onClick = { onSetMinDurationSeconds(seconds) },
                            label = { Text(if (seconds == 0) "Todo" else "${seconds}s") }
                        )
                    }
                }
            }
            SettingsDivider()
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Crossfade (transición suave)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (crossfadeSeconds == 0) {
                        "Desactivado (cambio directo entre pistas)"
                    } else {
                        "Fundido de entrada y salida de ${crossfadeSeconds}s"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0, 2, 4, 6, 8).forEach { seconds ->
                        FilterChip(
                            selected = crossfadeSeconds == seconds,
                            onClick = { onSetCrossfadeSeconds(seconds) },
                            label = { Text(if (seconds == 0) "Off" else "${seconds}s") }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // === RADAR MUSICAL (ESTILO SHAZAM, LAZY) ===
        SectionLabel("Radar Musical (estilo Shazam)")
        SettingsCard {
            SettingsActionRow(
                icon = Icons.Default.Mic,
                title = "Abrir Radar Musical",
                subtitle = "El micrófono solo se activa cuando tú lo pulsas",
                onClick = onOpenRadar
            )
            SettingsDivider()
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Proveedor de reconocimiento",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = recognitionBackend.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecognitionBackend.entries.forEach { backend ->
                        FilterChip(
                            selected = recognitionBackend == backend,
                            onClick = { onSetRecognitionBackend(backend) },
                            label = { Text(backend.label) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = apiKeyDraft,
                    onValueChange = { apiKeyDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    label = {
                        Text(
                            if (recognitionBackend == RecognitionBackend.COMMERCIAL_AUDD) {
                                "API key de AudD (local en tu celular)"
                            } else {
                                "Clave de AcoustID (opcional, futura integración NDK)"
                            }
                        )
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { onSaveApiKey(apiKeyDraft) },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Guardar clave")
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // === RED Y LETRAS (AHORRO DE DATOS) ===
        SectionLabel("Datos y letras (LRCLIB)")
        SettingsCard {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.Lyrics,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Búsqueda automática",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = lyricsNetworkPolicy.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LyricsNetworkPolicy.entries.forEach { policy ->
                        FilterChip(
                            selected = lyricsNetworkPolicy == policy,
                            onClick = { onSetLyricsNetworkPolicy(policy) },
                            label = { Text(policy.label) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Wifi,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Red detectada: " + when {
                                !networkStatus.isConnected -> "Sin conexión"
                                networkStatus.isWifi -> "Wi-Fi"
                                else -> "Datos móviles"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // === ALMACENAMIENTO ===
        SectionLabel("Almacenamiento")
        SettingsCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Caché de portadas",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Uso actual: $cacheSizeLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(onClick = onClearImageCache) {
                    Text("Limpiar")
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // === ACERCA DE ===
        SectionLabel("Acerca de")
        SettingsCard {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Koda v2.0.0",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Kotlin · Jetpack Compose · Media3 ExoPlayer",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Arquitectura ligera con módulos pesados bajo demanda. Próximas etapas: caché Room DB, playlists, historial, estadísticas locales, crossfade y reconocimiento acústico (estilo Shazam).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsDivider() {
    Divider(
        modifier = Modifier.padding(horizontal = 14.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
