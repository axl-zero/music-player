# 🎛️ Guía de Implementación: Ecualizador y Letras

Esta guía te enseña cómo agregar las funcionalidades avanzadas al reproductor.

---

## 🔊 PARTE 1: ECUALIZADOR

### ¿Qué es un Ecualizador?
Un ecualizador permite ajustar diferentes frecuencias de audio:
- **Graves** (Bass): 60-250 Hz - Sonidos profundos
- **Medios**: 250-4000 Hz - Voces e instrumentos
- **Agudos** (Treble): 4000-16000 Hz - Sonidos brillantes

### Paso 1: Agregar Permiso
Edita `AndroidManifest.xml` y agrega:

```xml
<uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS" />
```

### Paso 2: Crear Clase del Ecualizador

Crea: `app/src/main/java/com/musicplayer/utils/EqualizerManager.kt`

```kotlin
package com.musicplayer.utils

import android.media.audiofx.Equalizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Maneja el ecualizador de audio
 */
class EqualizerManager(audioSessionId: Int) {
    
    private val equalizer = Equalizer(0, audioSessionId)
    
    // Número de bandas (frecuencias ajustables)
    val numberOfBands = equalizer.numberOfBands.toInt()
    
    // Rango de ajuste (en mili-decibeles)
    val bandLevelRange = equalizer.bandLevelRange
    
    // Estados de cada banda
    private val _bandLevels = MutableStateFlow<Map<Short, Short>>(emptyMap())
    val bandLevels: StateFlow<Map<Short, Short>> = _bandLevels
    
    init {
        equalizer.enabled = true
        loadDefaultLevels()
    }
    
    /**
     * Carga niveles por defecto (plano)
     */
    private fun loadDefaultLevels() {
        val levels = mutableMapOf<Short, Short>()
        for (i in 0 until numberOfBands) {
            levels[i.toShort()] = 0
        }
        _bandLevels.value = levels
    }
    
    /**
     * Ajusta una banda específica
     * @param band Número de banda (0 a numberOfBands-1)
     * @param level Nivel en mili-decibeles
     */
    fun setBandLevel(band: Short, level: Short) {
        equalizer.setBandLevel(band, level)
        val newLevels = _bandLevels.value.toMutableMap()
        newLevels[band] = level
        _bandLevels.value = newLevels
    }
    
    /**
     * Obtiene la frecuencia central de una banda
     */
    fun getCenterFreq(band: Short): Int {
        return equalizer.getCenterFreq(band) / 1000 // Convertir a Hz
    }
    
    /**
     * Presets predefinidos
     */
    fun applyPreset(presetName: String) {
        when (presetName) {
            "Normal" -> applyNormalPreset()
            "Rock" -> applyRockPreset()
            "Pop" -> applyPopPreset()
            "Jazz" -> applyJazzPreset()
            "Classical" -> applyClassicalPreset()
            "Bass Boost" -> applyBassBoostPreset()
        }
    }
    
    private fun applyNormalPreset() {
        for (i in 0 until numberOfBands) {
            setBandLevel(i.toShort(), 0)
        }
    }
    
    private fun applyRockPreset() {
        // Ejemplo: Aumentar graves y agudos
        if (numberOfBands >= 5) {
            setBandLevel(0, 500)  // Graves
            setBandLevel(1, 300)
            setBandLevel(2, 0)    // Medios
            setBandLevel(3, 300)
            setBandLevel(4, 500)  // Agudos
        }
    }
    
    private fun applyPopPreset() {
        if (numberOfBands >= 5) {
            setBandLevel(0, 200)
            setBandLevel(1, 400)
            setBandLevel(2, 500)
            setBandLevel(3, 400)
            setBandLevel(4, 200)
        }
    }
    
    private fun applyJazzPreset() {
        if (numberOfBands >= 5) {
            setBandLevel(0, 400)
            setBandLevel(1, 300)
            setBandLevel(2, 0)
            setBandLevel(3, 300)
            setBandLevel(4, 400)
        }
    }
    
    private fun applyClassicalPreset() {
        if (numberOfBands >= 5) {
            setBandLevel(0, 500)
            setBandLevel(1, 400)
            setBandLevel(2, 300)
            setBandLevel(3, 400)
            setBandLevel(4, 500)
        }
    }
    
    private fun applyBassBoostPreset() {
        if (numberOfBands >= 5) {
            setBandLevel(0, 800)
            setBandLevel(1, 600)
            setBandLevel(2, 0)
            setBandLevel(3, 0)
            setBandLevel(4, 0)
        }
    }
    
    /**
     * Libera recursos
     */
    fun release() {
        equalizer.release()
    }
}
```

### Paso 3: Crear UI del Ecualizador

Crea: `app/src/main/java/com/musicplayer/ui/screens/EqualizerScreen.kt`

```kotlin
package com.musicplayer.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
    val presets = listOf("Normal", "Rock", "Pop", "Jazz", "Classical", "Bass Boost")
    var selectedPreset by remember { mutableStateOf("Normal") }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ecualizador") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // Selector de presets
            item {
                Text(
                    text = "Presets",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.take(3).forEach { preset ->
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
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.drop(3).forEach { preset ->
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
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Text(
                    text = "Ajuste Manual",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }
            
            // Sliders para cada banda
            items(equalizerManager.numberOfBands) { index ->
                val band = index.toShort()
                val frequency = equalizerManager.getCenterFreq(band)
                val level = bandLevels[band] ?: 0
                
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = "${frequency} Hz",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    
                    Slider(
                        value = level.toFloat(),
                        onValueChange = { newValue ->
                            equalizerManager.setBandLevel(band, newValue.toInt().toShort())
                            selectedPreset = "Custom"
                        },
                        valueRange = equalizerManager.bandLevelRange[0].toFloat()..
                                    equalizerManager.bandLevelRange[1].toFloat(),
                        steps = 20
                    )
                    
                    Text(
                        text = "${level / 100} dB",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}
```

### Paso 4: Integrar en MainActivity

En `MainActivity.kt`, agrega:

```kotlin
// En la clase MainActivity
private lateinit var equalizerManager: EqualizerManager

// En onCreate, después de inicializar playerController
equalizerManager = EqualizerManager(/* audioSessionId del player */)

// Agregar botón en el TopAppBar para abrir ecualizador
```

---

## 🎤 PARTE 2: LETRAS DE CANCIONES

### Opción 1: Letras Locales (Archivos .lrc)

#### ¿Qué es un archivo .lrc?
Es un archivo de texto con letras sincronizadas:

```
[00:12.00]Primera línea de la canción
[00:17.20]Segunda línea
[00:21.10]Tercera línea
```

#### Paso 1: Crear Parser de LRC

Crea: `app/src/main/java/com/musicplayer/utils/LyricsParser.kt`

```kotlin
package com.musicplayer.utils

import java.io.File

data class LyricLine(
    val timeMs: Long,
    val text: String
)

class LyricsParser {
    
    /**
     * Lee un archivo .lrc y retorna las líneas con tiempos
     */
    fun parseLrcFile(file: File): List<LyricLine> {
        if (!file.exists()) return emptyList()
        
        val lines = mutableListOf<LyricLine>()
        
        file.readLines().forEach { line ->
            // Formato: [mm:ss.xx]Texto
            val regex = """\[(\d{2}):(\d{2})\.(\d{2})\](.*)""".toRegex()
            val match = regex.find(line)
            
            if (match != null) {
                val (minutes, seconds, centiseconds, text) = match.destructured
                val timeMs = (minutes.toLong() * 60 * 1000) +
                            (seconds.toLong() * 1000) +
                            (centiseconds.toLong() * 10)
                
                lines.add(LyricLine(timeMs, text.trim()))
            }
        }
        
        return lines.sortedBy { it.timeMs }
    }
    
    /**
     * Busca archivo .lrc para una canción
     * Debe estar en la misma carpeta con el mismo nombre
     */
    fun findLrcFile(songPath: String): File? {
        val lrcPath = songPath.substringBeforeLast(".") + ".lrc"
        val file = File(lrcPath)
        return if (file.exists()) file else null
    }
}
```

#### Paso 2: Crear UI de Letras

Crea: `app/src/main/java/com/musicplayer/ui/components/LyricsView.kt`

```kotlin
package com.musicplayer.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.musicplayer.utils.LyricLine
import kotlinx.coroutines.launch

@Composable
fun LyricsView(
    lyrics: List<LyricLine>,
    currentPosition: Long,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    
    // Encontrar línea actual
    val currentIndex = lyrics.indexOfLast { it.timeMs <= currentPosition }
    
    // Auto-scroll a la línea actual
    LaunchedEffect(currentIndex) {
        if (currentIndex >= 0) {
            scope.launch {
                listState.animateScrollToItem(currentIndex)
            }
        }
    }
    
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 200.dp)
    ) {
        itemsIndexed(lyrics) { index, line ->
            val isActive = index == currentIndex
            
            Text(
                text = line.text,
                style = if (isActive) 
                    MaterialTheme.typography.titleLarge 
                else 
                    MaterialTheme.typography.bodyLarge,
                color = if (isActive)
                    MaterialTheme.colorScheme.primary
                else
                    MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )
        }
    }
}
```

#### Paso 3: Agregar Tab de Letras en PlayerScreen

Modifica `PlayerScreen.kt`:

```kotlin
// Agregar TabRow con "Reproductor" y "Letras"
var selectedTab by remember { mutableStateOf(0) }

TabRow(selectedTabIndex = selectedTab) {
    Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = { Text("Reproductor") }
    )
    Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = { Text("Letras") }
    )
}

// Mostrar contenido según tab
when (selectedTab) {
    0 -> PlayerControls(...)
    1 -> LyricsView(lyrics, currentPosition)
}
```

---

## 🎯 Resumen de Implementación

### Para Ecualizador:
1. ✅ Agregar permiso `MODIFY_AUDIO_SETTINGS`
2. ✅ Crear `EqualizerManager.kt`
3. ✅ Crear `EqualizerScreen.kt`
4. ✅ Integrar en navegación principal
5. ✅ Conectar con audioSessionId del ExoPlayer

### Para Letras:
1. ✅ Crear `LyricsParser.kt`
2. ✅ Crear `LyricsView.kt`
3. ✅ Agregar tab en `PlayerScreen`
4. ✅ Cargar archivo .lrc al reproducir canción
5. ✅ Sincronizar con posición actual

---

## 📝 Notas Importantes

### Ecualizador:
- Los valores están en **mili-decibeles** (mB)
- Rango típico: -1500 a +1500 mB
- Guardar preferencias en DataStore para persistencia

### Letras:
- Archivos .lrc deben tener el mismo nombre que la canción
- Formato de tiempo: `[mm:ss.xx]`
- Si no hay .lrc, mostrar mensaje "Letras no disponibles"

---

## 🚀 Próximos Pasos

1. **Implementa el Ecualizador** siguiendo esta guía
2. **Prueba los presets** y ajusta los valores
3. **Agrega letras** a tus canciones favoritas
4. **Mejora la UI** con tus propias ideas

¡Buena suerte! 🎵
