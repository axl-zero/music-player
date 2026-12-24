# 03 — Arquitectura de Alta Velocidad y Límite Estricto de Peso (≤ 35 MB)

> **Meta actualizada (decisión del autor):** techo duro de CI ajustado a **50 MB** (meta real: **8–18 MB** por ABI), con **arquitectura *lazy / on-demand***: las funciones que consumen más RAM o CPU (Radar Musical, Waveform FFT, ReplayGain scanner, efectos extra) permanecen **apagadas y sin cargar memoria** hasta que el usuario las active o abra esa pantalla.

## 0. ¿Cambiar de 35 MB a 50 MB hace la app más lenta?
**No necesariamente en uso diario.** El tamaño en disco no ralentiza el scroll ni la reproducción: solo alarga un poco la descarga inicial. La app solo se vuelve lenta si esos MB extra se **cargan al arrancar** (`onCreate`) o consumen **RAM permanente**. Por eso mantenemos 3 reglas:
1. **Arranque limpio:** `Application.onCreate()` solo inicializa tema, preferencias y la lectura rápida del caché de Room.
2. **Módulos pesados apagados por defecto (Lazy):** Radar Musical (`AudioRecord`), Waveform FFT, *scanner* de ReplayGain, Virtualizer/BassBoost y librerías nativas `.so` se cargan **únicamente al activarlos** o al abrir su pantalla.
3. **Presupuesto de RAM equilibrado:** Coil con caché en memoria acotada (15–20 % RAM) + caché en disco de 50 MB, `LazyColumn` con `key` y ticker de progreso aislado.

---

## 1. ¿Qué tecnología elegir para que NO vaya lenta como tortuga?

| Stack | Velocidad de arranque y scroll | Audio / EQ / Background nativo | Peso APK release (`arm64-v8a`) | Veredicto |
| :--- | :---: | :---: | :---: | :--- |
| **Kotlin + Jetpack Compose + Media3** | ⚡ **Excelente** (nativo + Baseline Profiles) | ⚡ **100 % nativo** | **~7 – 14 MB** *(R8 + shrink)* | ✅ **GANADOR ABSOLUTO** |
| **Kotlin + Compose + Rust/C++ (NDK/JNI)** *(solo para DSP / fingerprinting)* | ⚡ **Extrema en DSP** (SIMD, sin GC) | ⚡ **100 % nativo** | **~9 – 18 MB** *(+1.5–3 MB `.so`)* | ✅ **IDEAL para Fase 4 (Shazam / Waveform)** |
| **Flutter (Dart)** | Buena | Requiere *platform channels* | ~22 – 40 MB | ❌ Más pesada y pierdes código Kotlin existente |
| **React Native (JS/Hermes)** | Media | Requiere puentes nativos pesados | ~28 – 55 MB | ❌ Supera fácil 35 MB y mayor latencia en listas/gestos |

> **Conclusión clara:** usar **Kotlin nativo + Jetpack Compose + Media3** como núcleo y **sumar Rust (vía JNI / `cargo-ndk`) solo para el motor pesado de audio** (waveform FFT + *fingerprinting* estilo Shazam) te da **velocidad real de app nativa**, **multi-lenguaje de alto valor en tu portafolio** y un APK **~2× a 3× más liviano** que el límite de 35 MB.

---

## 2. Presupuesto estricto de tamaño APK (techo duro: 35 MB)

| Componente | Tamaño estimado (con R8 Full Mode + `arm64-v8a`) |
| :--- | ---: |
| Kotlin stdlib + coroutines + lifecycle + navigation | ~2.0 MB |
| Jetpack Compose + Material 3 *(sin `material-icons-extended` completo!)* | ~2.2 MB |
| Media3 (`exoplayer`, `session`, `common` — **solo audio local**, sin DASH/HLS/UI) | ~1.4 MB |
| Room (SQLite) + DataStore Preferences | ~0.8 MB |
| Coil (sin GIF/SVG decoders extra si no se usan) | ~0.4 MB |
| Recursos (íconos vectoriales XML + fuentes subset + Baseline Profile) | ~0.6 MB |
| **Subtotal Pure Kotlin (Fases 1–3)** | **~7.4 – 10.5 MB** ✅ |
| Módulo opcional **Rust NDK** (fingerprint + DSP FFT + HTTP ligero) | ~2.0 – 4.0 MB |
| **Total objetivo con motor Shazam-style (Fase 4)** | **~10 – 15 MB** *(20 MB por debajo del límite)* |

> [!WARNING]
> **El mayor "asesino silencioso" de peso en Compose:** importar `androidx.compose.material:material-icons-extended` añade miles de íconos vectoriales que engordan el build si R8 no los poda agresivamente. **Regla:** reemplazarlo por **Material Symbols / SVG Vector Drawables individuales** (solo los ~35 iconos que realmente usa la app = **< 50 KB**!).

---

## 3. Checklist técnico "Cero Tortuga" (velocidad + fluidez)

### Compilación y optimización de binario
1. **`isMinifyEnabled = true`** y **`isShrinkResources = true`** en `release` (sin `-dontoptimize`).
2. **`android.useR8.fullMode=true`** + **`android.experimental.enableOptimizedResourceShrinking=true`** en `gradle.properties`.
3. **Eliminar `android.enableJetifier=true`** (solo frena el build).
4. **APK Splits por ABI** (o **Android App Bundle `.aab`** para Play Store):
   ```kotlin
   splits {
       abi {
           isEnable = true
           reset()
           include("arm64-v8a", "armeabi-v7a")
           isUniversalApk = true // solo como backup de distribución
       }
   }
   ```
5. **Solo módulos necesarios de Media3:** `media3-exoplayer`, `media3-session` (NO `media3-all`, NO `media3-exoplayer-hls`, NO `media3-exoplayer-dash`, NO `media3-ui`).
6. **Baseline Profiles:** precompila rutas críticas (arranque, lista de biblioteca, mini-reproductor) reduciendo *cold start* hasta un 30–40 % con apenas unos KB de metadatos.

### Rendimiento en ejecución (60 / 120 fps)
1. **Escaneo instantáneo con Room cacheado:** mostrar al abrir la última biblioteca cacheada en **SQLite (Room)** en < 50 ms mientras un `Worker` sincroniza cambios de `MediaStore` en segundo plano (`Dispatchers.IO`).
2. **Índices en Room:** índices en `title`, `artist`, `album`, `bucketId` y `lastPlayedAt` → búsqueda en < 5 ms incluso con 10.000 canciones.
3. **No decodificar imágenes gigantes:** Coil con `MemoryCache` (20 % RAM) + `DiskCache` (50 MB) + `size(168)` para miniaturas.
4. **Frecuencia controlada del ticker:** actualizar la posición de reproducción en un `StateFlow` separado consumido únicamente por el slider (`PlayerSeekBar`), evitando recomponer todo `PlayerScreen`.
5. **Gate automático en CI:** un paso de GitHub Actions medirá el tamaño de `app-arm64-v8a-release-unsigned.apk` y **fallará el build si supera 35 MB**.

---

## 4. Arquitectura objetivo (Clean / MVVM + módulo nativo opcional)

```text
app/src/main/java/com/<nuevo-paquete>/
├── core/
│   ├── designsystem/       # Tema Material 3 OLED, Dynamic Color, springs, tipografía
│   ├── database/           # Room (SongEntity, PlaylistEntity, HistoryEntity, LyricsEntity)
│   └── prefs/              # DataStore Preferences (tema, EQ, crossfade, privacidad)
├── data/
│   ├── repository/         # MusicRepository (MediaStore moderno), PlaylistRepository, StatsRepository
│   ├── lyrics/             # LyricsParser (.lrc) + LrcLibClient (opt-in)
│   └── recognition/        # RecognitionRepository (interfaz común -> motor Rust/AcoustID/Shazam)
├── playback/
│   ├── MusicService.kt     # Media3 MediaSessionService + AudioFocus + Noise receiver
│   ├── AudioEffects.kt     # Equalizer, BassBoost, Virtualizer ligados a ExoPlayer.audioSessionId
│   ├── CrossfadeEngine.kt  # Transiciones suaves fade-in / fade-out
│   └── PlaybackController.kt # StateFlow<PlaybackState> sin race conditions
├── feature/
│   ├── home/               # Inicio, mixes honestos, recientes, acceso rápido al radar
│   ├── search/             # Búsqueda instantánea indexada + botón "Reconocer canción"
│   ├── library/            # Canciones, Álbumes, Artistas, Carpetas (BUCKET_ID), Playlists, Favoritos
│   ├── player/             # MiniPlayer 1:1 + Now Playing fluido + Lyrics + Queue + Waveform
│   ├── equalizer/          # EQ 5–10 bandas real + presets persistentes
│   ├── recognition/        # Radar de audio (estilo Shazam) + historial de hallazgos
│   ├── stats/              # Estadísticas locales (tiempo escuchado, top artistas/canciones)
│   └── settings/           # Tema (Sistema/Claro/Oscuro/OLED), Crossfade, Privacidad, Acerca de
└── native/ (Fase 4 — Rust opcional)
    └── audio-core/         # Crate Rust (cargo-ndk): FFT waveform + Chromaprint / signature
```
