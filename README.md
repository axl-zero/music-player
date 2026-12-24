# Koda — Reproductor de Música para Android (v2.0)

Reproductor de música local para Android construido con **Kotlin**, **Jetpack Compose**, **Material Design 3** y **AndroidX Media3 (ExoPlayer)**. Diseñado con foco en **fluidez**, **bajo peso** y **módulos pesados bajo demanda** (carga perezosa).

> [!NOTE]
> La investigación completa de arquitectura, rendimiento, diseño premium, reconocimiento acústico y plan maestro se encuentra en [`docs/investigacion/`](docs/investigacion/README.md).

## Características actuales (v2.0 — Fase 2)

- **Biblioteca local instantánea**: escaneo automático mediante `MediaStore` con búsqueda en tiempo real y navegación por **Carpetas**.
- **Reproducción en segundo plano**: servicio Media3 (`MusicService`) con notificación multimedia, foco de audio y limpieza segura en `onTaskRemoved`.
- **Controles reales de cola**: **Shuffle** y **Repeat** (`Off` / `All` / `One`) conectados directamente a Media3, temporizador de apagado y favoritos persistentes.
- **Letras sincronizadas**:
  - Carga local de archivos `.lrc` mediante el selector del sistema (SAF).
  - Consulta perezosa a **LRCLIB** solo cuando abres la vista de letras y hay conexión.
- **Ecualizador real y perezoso**: enlazado al `audioSessionId` real de `ExoPlayer` (`AudioSessionHolder`) únicamente al abrir la pantalla del ecualizador.
- **Detección automática de red**: indicador en vivo (`Wi-Fi` / `Datos` / `Offline`) gestionado con `NetworkMonitor`.
- **Interfaz Koda OLED**: tema oscuro/claro, paleta Koda, soporte de color dinámico en Android 12+ y mini reproductor flotante.
- **Identidad visual propia**: ícono adaptativo vectorial **Logo 1 ("Onda Coda")** en XML puro (sin PNG pesados).

## Tamaño y rendimiento

- **Límite de CI**: `<= 50 MB` para el APK de release.
- **Arquitectura ligera**: inicialización mínima en frío (`MainActivity.onCreate`), R8 Full Mode, `shrinkResources` y división por ABI (`arm64-v8a`, `armeabi-v7a`, `universal`).
- **Módulos pesados opcionales**: ecualizador y consultas de letras se activan bajo demanda.
- **APK release actual (Fase 2 medido)**: **`2.42 MB`** por ABI / universal sin firmar (debug: `17.97 MB`).

## Requisitos de compilación (sin Android Studio)

- **JDK 17** (Temurin / OpenJDK 17)
- **Android SDK** (`platforms;android-34`, `build-tools;34.0.0`, `platform-tools`)
- Variable de entorno `ANDROID_HOME` apuntando al SDK

## Comandos principales

```powershell
# Compilar y correr pruebas unitarias
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease --no-daemon

# Instalar APK debug en dispositivo conectado por USB
adb install -r app/build/outputs/apk/universal/debug/app-universal-debug.apk

# Ver logs de Koda en el dispositivo
adb logcat -s AndroidRuntime:E KodaPlayerController:* KodaEqualizer:*
```

## Estructura del proyecto

```text
app/src/main/java/com/musicplayer/
├── MainActivity.kt                  # Punto de entrada, permisos, navegación y MiniPlayer
├── data/
│   ├── MusicRepository.kt           # Escaneo de audio local (MediaStore)
│   ├── FavoritesRepository.kt       # Favoritos persistentes
│   ├── SettingsRepository.kt        # Preferencias de tema
│   ├── lyrics/LrcLibClient.kt       # Cliente HTTP ligero para LRCLIB
│   └── model/                       # Song, Playlist, MusicFolder
├── service/
│   ├── MusicService.kt              # Servicio Media3 + MediaSession
│   └── AudioSessionHolder.kt        # StateFlow con el audioSessionId real
├── ui/
│   ├── theme/                       # Paleta Koda, tipografía y esquema M3
│   ├── components/                  # SongItem, PlayerControls, LyricsView
│   └── screens/                     # SongsList, Folders, Player, Equalizer, Mixes, Settings
└── utils/                           # MusicPlayerController, EqualizerManager, NetworkMonitor, LyricsParser, SmartPlaylistHelper
```

## Hoja de ruta

- **Fase 0 + P0** (Completada): Gradle Wrapper 8.2.1, R8/ABI splits, permisos Android 13/14, Logo 1 Vector XML, tests unitarios base.
- **Fase 2** (En prueba): Rediseño Koda OLED, `AudioSessionHolder`, `LrcLibClient`, Shuffle/Repeat reales, controles pulidos y CI.
- **Fase 3** (Pendiente): Room DB para caché instantánea de biblioteca, playlists persistentes, estadísticas, Crossfade, ReplayGain y `ViewModel`.
- **Fase 4** (Pendiente): Módulo nativo Rust (FFT/waveform) + `RecognitionProvider` estilo Shazam (Chromaprint/AcoustID y proveedor comercial opcional, apagado por defecto).
- **Fase 5** (Pendiente): Baseline Profiles, pruebas UI en Compose y Release firmado `v2.0.0`.
