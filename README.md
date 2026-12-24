# Koda — Reproductor de Música para Android (v2.0.0)

Reproductor de música local para Android construido con **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Room DB** y **AndroidX Media3 (ExoPlayer)**. Diseñado para ser **rápido**, **ligero** y con **módulos pesados bajo demanda** (carga perezosa).

> Documentación técnica e ideas del producto:
> - [`docs/investigacion/README.md`](docs/investigacion/README.md) — auditoría, benchmark, arquitectura y diseño.
> - [`docs/investigacion/07-vision-y-backlog-del-producto.md`](docs/investigacion/07-vision-y-backlog-del-producto.md) — visión completa, módulos (`M01–O08`) y hoja de ruta en 4 etapas.
> - [`docs/RELEASE_SIGNING.md`](docs/RELEASE_SIGNING.md) — guía segura para firmar el APK/AAB de release.

## Funcionalidades incluidas (v2.0.0 — Fases 0–5)

### Reproducción y audio
- **Reproducción en segundo plano**: `MusicService` (`MediaSessionService`) con controles en notificación, foco de audio y limpieza segura en `onTaskRemoved`.
- **Controles reales de cola**: **Shuffle** y **Repeat** (`Off` / `All` / `One`) en Media3, **Reproducir a continuación** y **Añadir a la cola** (`M08`) sincronizados en vivo con el panel `Cola`.
- **Recuperar última reproducción (`O07`)**: guarda pista y posición en `onStop()` y la restaura pausada en el `MiniPlayer`.
- **Crossfade suave (`M10`)**: transición de volumen configurable (`Off / 2s / 4s / 6s / 8s`) sin duplicar `ExoPlayer` en RAM.
- **Ecualizador real y perezoso**: enlazado al `audioSessionId` de `ExoPlayer` únicamente al abrir la pantalla del ecualizador.
- **Temporizador de apagado** y **favoritos persistentes**.

### Biblioteca local (Room DB)
- **Caché instantánea (`koda.db`)**: carga inmediata al abrir mientras `MediaStore` resincroniza en segundo plano.
- **Secciones internas**: `Canciones`, `Favoritas`, `Álbumes`, `Artistas`, **`Playlists`** e **`Historial`**.
- **Playlists completas (`B04–B08`)**: crear, editar, eliminar, agregar/quitar pistas y reordenar (`↑` / `↓`).
- **Historial y estadísticas locales (`B09`, `P05`, `P07–P08`, `P10`)**: reproducciones totales, últimos 30 días, tiempo escuchado y top artistas.
- **Carpetas** con navegación y `BackHandler`, **Mixes** por ánimo/tiempo y búsqueda en tiempo real.

### Letras, red y Radar Musical
- **Letras sincronizadas**: archivo `.lrc` local (SAF) + **LRCLIB** bajo demanda respetando la política elegida (`Solo Wi-Fi` / `Wi-Fi y datos` / `Solo local`).
- **Detección automática de red** (`Wi-Fi` / `Datos` / `Offline`).
- **Radar Musical (`D14` — estilo Shazam, apagado/lazy por defecto)**:
  - Captura mono PCM `16 kHz` (máx. `6 s`) solo al pulsar el botón; `RECORD_AUDIO` **nunca** se pide al arrancar la app.
  - Dos proveedores intercambiables: **AcoustID (abierto)** (conector preparado para el módulo nativo opcional `fpcalc`) y **AudD (HTTPS)** (envío WAV multipart con API key local).

### Experiencia visual y Ajustes
- **Splash OLED instantáneo**: obsidiana `#0B0D14` + logo vectorial **Onda Coda** (sin pantalla blanca de arranque).
- **Tema oscuro OLED / claro**, soporte **Material You** (Android 12+) y mini reproductor flotante.
- **`Ajustes` completos**: apariencia, duración mínima de pista (`Todo / 15s / 30s / 45s / 60s`), `Crossfade`, `Radar Musical`, política `LRCLIB`, rescan de biblioteca, limpieza de caché de portadas y `Acerca de`.

## Métricas medidas en dispositivo real (`HUAWEI P20 lite`, Android 9 / API 28, `arm64-v8a`)

| Métrica | Antes (Debug, tema Light) | Actual (`v2.0.0` Release R8) |
| --- | --- | --- |
| **Arranque en frío (`ThisTime`)** | `8,769 ms` (`8.8 s`) | **`1,308 ms` (`1.31 s`)** |
| **Pantalla inicial** | Blanca (`#FFFFFF`) | **OLED `#0B0D14` + Onda Coda** |
| **Tamaño APK Release** | — | **`2.53 MB`** (límite CI: `<= 50 MB`) |
| **Pruebas unitarias JVM** | 0 | **7 / 7 pasando** |
| **Crashes / `SecurityException`** | Crash en `HorizontalPager` + `albumthumbs` | **0** |

## Requisitos y comandos (sin Android Studio)

- **JDK 17** (Temurin / OpenJDK 17)
- **Android SDK** (`platforms;android-34`, `build-tools;34.0.0`, `platform-tools`)
- Variable `ANDROID_HOME` configurada

```powershell
# Compilar y ejecutar pruebas unitarias
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease --no-daemon

# Instalar APK debug en celular por USB
adb install -r app/build/outputs/apk/universal/debug/app-universal-debug.apk

# Ver logs de Koda
adb logcat -s AndroidRuntime:E KodaPlayerController:* KodaEqualizer:*
```

## Estructura principal

```text
app/src/main/java/com/musicplayer/
├── MainActivity.kt                  # Arranque diferido, navegación y estado principal
├── data/
│   ├── MusicRepository.kt           # MediaStore seguro (API 24–34)
│   ├── FavoritesRepository.kt       # Favoritos persistentes
│   ├── SettingsRepository.kt        # Tema, duración mínima, Crossfade, LRCLIB, Radar y O07
│   ├── db/                          # Room DB: caché, playlists, historial y estadísticas
│   ├── lyrics/LrcLibClient.kt       # Cliente HTTP ligero para LRCLIB
│   ├── recognition/                 # RecognitionProvider, AudioCaptureHelper, AcoustID y AudD
│   └── model/                       # Song, Playlist, MusicFolder
├── service/                         # MusicService (Media3) y AudioSessionHolder
├── ui/
│   ├── theme/                       # Paleta Koda OLED y Material 3
│   ├── components/                  # SongItem (menú ⋮), PlayerControls, LyricsView
│   └── screens/                     # Library, Folders, Player, Equalizer, Radar, Mixes, Settings
└── utils/                           # MusicPlayerController, EqualizerManager, NetworkMonitor, LyricsParser, SmartPlaylistHelper
```

## Próximas etapas (ver `07-vision-y-backlog-del-producto.md`)
- **Módulo nativo opcional (Rust/NDK)**: `fpcalc`/Chromaprint para completar el backend abierto `AcoustID` y waveform FFT de alta velocidad.
- **Baseline Profiles y pruebas UI Compose** para optimización adicional de arranque en dispositivos gama media/baja.
- **Etapas 2–4**: widgets, resumen anual, recomendaciones inteligentes, IA musical opcional y plataforma para artistas independientes.
