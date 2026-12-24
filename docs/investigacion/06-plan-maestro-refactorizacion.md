# 06 — Plan Maestro de Refactorización y Actualización (v2.0)

> **Meta global:** convertir `music-player` en una app Android **premium, rápida, honesta y modular**, con **APK release ≤ 15 MB** (límite duro CI: **35 MB**), pruebas automatizadas, CI/CD, nueva identidad y módulo de reconocimiento estilo Shazam.

---

## Fases de ejecución

### Fase 0 — Terreno preparado y build reproducible (P0 · 1 día)
- [x] Instalar **JDK 17 (Temurin)** y **Android Platform-Tools (`adb`)** *(en curso)*.
- [ ] Instalar **Android SDK Command-Line Tools** (`platforms;android-34`, `build-tools;34.0.0`).
- [ ] Completar **Gradle Wrapper** (`gradlew`, `gradlew.bat`, `gradle-wrapper.jar`) alineando **AGP + Gradle + Kotlin + Compose BOM** compatibles.
- [ ] Eliminar `android.enableJetifier=true` y dependencias muertas (`androidx.media:media`, `material-icons-extended` completo → reemplazar por SVG Vector Drawables).
- [ ] Activar en `release`: `isMinifyEnabled = true`, `isShrinkResources = true`, `android.useR8.fullMode=true`, `android.experimental.enableOptimizedResourceShrinking=true`, y `splits.abi` (`arm64-v8a`, `armeabi-v7a`).
- [ ] Limpiar `RESUMEN.md`, `ESTRUCTURA_PROYECTO.txt` (quitar ruta local) y crear `LICENSE` (MIT).
- [ ] **Criterio de aceptación:** `./gradlew assembleDebug assembleRelease test lint` verde desde terminal limpia; APK `arm64-v8a` medido (< 35 MB).

### Fase 1 — Estabilidad P0 y funciones reales (2–4 días)
- [ ] Declarar `POST_NOTIFICATIONS` en `AndroidManifest.xml` y pedirlo sin bloquear la biblioteca.
- [ ] Corregir la **carrera de inicialización** de `MediaController` (cola pendiente + estado `connecting/ready/error`).
- [ ] Conectar **`Equalizer` / `BassBoost` / `Virtualizer`** al `ExoPlayer.audioSessionId` real (y deshabilitar UI con aviso si el dispositivo no lo soporta).
- [ ] Implementar **Shuffle** y **Repeat** (`Off / All / One`) reales en `Media3`.
- [ ] Conectar **`LyricsParser`** con **SAF** (`ACTION_OPEN_DOCUMENT`) para `.lrc` reales (compatible con scoped storage).
- [ ] Renombrar «Smart AI Mixes» a **«Mixes Inteligentes» / «Por ánimo y tiempo»** (sin sobreprometer IA) y mejorar la selección por ánimo.
- [ ] Migrar estado a **`ViewModel` + `SavedStateHandle`**, `Navigation Compose`, `BackHandler` + `enableOnBackInvokedCallback="true"`.
- [ ] Guardar favoritos y ajustes en **Room / DataStore** con clave estable (no `MediaStore._ID` volátil) y revisar `allowBackup`.
- [ ] Corregir `C.TIME_UNSET` y polling desacoplado de la UI.

### Fase 2 — Rediseño UI/UX Premium (4–6 días)
- [ ] Aplicar nueva identidad (**nombre y logo elegidos** de [`05-identidad-nombres-y-logos.md`](05-identidad-nombres-y-logos.md)) con Adaptive Icon XML + capa monocromática.
- [ ] **Sistema de diseño Material 3 OLED + Dynamic Color:** tema Sistema / Claro / Oscuro / Negro OLED.
- [ ] **Navegación moderna:** `NavigationBar` (4 tabs: *Inicio*, *Buscar*, *Biblioteca*, *Ajustes*) + `NavigationRail` en tablet.
- [ ] **Mini-reproductor flotante translúcido → *Now Playing* 1:1 con gestos físicos** (`spring` críticamente amortiguado, interrumpible, color dinámico extraído de la portada con `Palette`).
- [ ] **`LazyColumn` con `key` y `@Immutable`**, Coil con downsampling + caché, tipografía `Inter` con números tabulares.
- [ ] **Reemplazar `screenshots/foto_1.jpeg`** (tema viejo) por capturas actuales y anónimas.

### Fase 3 — Capacidades Pro de Audio y Biblioteca (4–6 días)
- [ ] **Gapless playback** y **Crossfade ajustable (0–12 s)**.
- [ ] **Waveform interactiva** cacheada en Room para buscar arrastrando en la onda.
- [ ] **Velocidad y tono independientes** (`PlaybackParameters`) + **Sleep timer con fade-out suave**.
- [ ] **Playlists persistentes en Room**, múltiples colas, Favoritos dedicados, import/export **M3U8**.
- [ ] **ReplayGain** (normalización de volumen leyendo tags de MP3/FLAC/OPUS).
- [ ] **Estadísticas locales («Tu Resumen»):** canciones más escuchadas, artistas, horas totales (100 % en el dispositivo).
- [ ] **Letras online opcionales** vía **LRCLIB** (desactivables en *Modo 100 % Offline*).

### Fase 4 — Módulo de Reconocimiento estilo Shazam + Multi-lenguaje (5–8 días)
- [ ] Crear crate **Rust** (`native/audio-core`) compilado con `cargo-ndk` (solo `arm64-v8a` / `armeabi-v7a`, presupuesto +2–4 MB).
  - Reutilizar para **FFT de waveform ultrarrápida** + **generación de huella acústica**.
- [ ] Implementar puerto `RecognitionProvider`:
  - **Proveedor abierto:** **Chromaprint / AcoustID + MusicBrainz** (identificación/etiquetado legal y gratuito).
  - **Opcional comercial:** adaptador para **ShazamKit / AudD / ACRCloud** (con API key del usuario en config local, nunca en Git).
- [ ] Pantalla **Radar Musical** con animación física de ondas concéntricas, historial persistido en Room y botón *Buscar letra en LRCLIB*.
- [ ] Confirmar que el **APK `arm64-v8a` sigue ≤ 35 MB** (meta: 10–15 MB).

### Fase 5 — Calidad, Velocidad Extrema, CI y Release v2.0 (2–3 días)
- [ ] **Baseline Profiles** para *cold start* instantáneo y scroll sin jank.
- [ ] **Tests JVM** (`LyricsParser`, `SmartPlaylistHelper`, filtros, Room DAOs, formato) + **Compose UI tests**.
- [ ] **GitHub Actions CI (`.github/workflows/ci.yml`):** `./gradlew test lint assembleRelease` + **check automático de peso < 35 MB**.
- [ ] **Release `v2.0.0`** en GitHub con APK `arm64-v8a` + universal, `CHANGELOG`, `README.md` fiel y guía de arquitectura.

---

## Decisiones confirmadas (24 de diciembre de 2026)

1. **Nombre y logo:** **`Koda`** + **Logo 1 (*«Onda Coda»*)** en Vector XML + capa monocromática Android 13+.
2. **Reconocimiento estilo Shazam (Fase 4):** **ambos** detrás de `RecognitionProvider` (**Chromaprint / AcoustID** abierto + adaptador opcional **AudD / ACRCloud / ShazamKit**).
3. **Conectividad:** **automática** al detectar red (**Wi-Fi o datos móviles** mediante `ConnectivityManager.NetworkCallback`). La biblioteca local funciona siempre sin red; *LRCLIB* y *Radar* se habilitan automáticamente cuando hay conexión.
4. **Límite de tamaño APK y rendimiento:** techo duro en CI ajustado a **50 MB** (meta real **≤ 20 MB** `arm64-v8a`), con **módulos pesados apagados / carga perezosa (*lazy*) por defecto** para que el arranque y la RAM se mantengan equilibrados.
