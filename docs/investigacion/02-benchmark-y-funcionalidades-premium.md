# 02 — Benchmark Premium y Diseño UX/UI (Spotify · Apple Music · Amazon Music · Auxio)

> **Skills aplicadas:** `android-design-guidelines` (Material Design 3), `apple-design` (interfaces fluidas y movimiento físico con springs) y `ui-ux-pro-max` (paleta OLED, accesibilidad y rendimiento en listas Compose).

---

## 1. Benchmark comparativo de funcionalidades

| Funcionalidad | Spotify | Apple Music | Amazon Music | Auxio / Poweramp (local) | **Nuestra v2 (Objetivo)** |
| :--- | :---: | :---: | :---: | :---: | :---: |
| Reproducción gapless | ✅ | ✅ | ✅ | ✅ | ✅ **P0 (Media3 nativo)** |
| Crossfade ajustable (1–12 s) | ✅ | ✅ | ⚠️ Parcial | ✅ | ✅ **P1 (fade dual ExoPlayer)** |
| Letras sincronizadas tiempo real | ✅ | ✅ *(líder visual)* | ✅ | ✅ (`.lrc`) | ✅ **P0/P1 (`.lrc` local/SAF + LRCLIB opcional)** |
| Color dinámico desde portada | ✅ | ✅ *(fondo mesh fluido)* | ⚠️ | ✅ (Material You) | ✅ **P1 (Palette + gradiente suave OLED)** |
| Ecualizador real + BassBoost + Virtualizer | ⚠️ Básico | ⚠️ Presets | ⚠️ Básico | ✅ *(Poweramp 64 bandas)* | ✅ **P0 (5–10 bandas real en `audioSessionId`)** |
| Waveform interactiva en barra de progreso | ❌ | ❌ | ❌ | ✅ *(skins / visuales)* | ✅ **P1 (análisis rápido PCM / cacheado)** |
| Velocidad y tono independientes | ⚠️ Podcasts | ❌ | ❌ | ✅ | ✅ **P1 (`PlaybackParameters`)** |
| ReplayGain / normalización | ✅ | ✅ (Sound Check) | ✅ | ✅ *(Auxio)* | ✅ **P2 (tags ReplayGain MP3/FLAC/OPUS)** |
| Reconocimiento estilo Shazam | ❌ | ✅ *(Shazam nativo)* | ❌ | ❌ | ✅ **P2 (Módulo opt-in con OSS blueprint)** |
| Estadísticas de escucha («Tu Año») | ✅ *Wrapped* | ✅ *Replay* | ✅ *My Year* | ⚠️ | ✅ **P2 (100 % local en Room)** |
| Playlists persistentes + múltiples colas | ✅ | ✅ | ✅ | ✅ *(Musicolet)* | ✅ **P1 (Room DB + M3U8 import/export)** |
| Shuffle / Repeat (Off / All / One) | ✅ | ✅ | ✅ | ✅ | ✅ **P0** |
| Temporizador con fade-out suave | ✅ | ✅ | ✅ | ✅ | ✅ **P1** |
| Mini-reproductor deslizable + gesture sheet | ✅ | ✅ | ✅ | ✅ | ✅ **P1 (1:1 tracking + spring)** |
| Android Auto + Widgets adaptativos | ✅ | ✅ | ✅ | ✅ | ✅ **P2 (Glance + MediaBrowser)** |
| Privacidad 100 % offline por defecto | ❌ | ❌ | ❌ | ✅ | ✅ **Diferenciador clave** |

---

## 2. Principios de Diseño Premium (combinando las 3 skills)

### 2.1 Material Design 3 & OLED (`android-design-guidelines` + `ui-ux-pro-max`)
- **Tema oscuro OLED principal** (menor consumo de batería y estética premium de cine/estudio), más **tema claro** y **Dynamic Color (Material You)** opcional en Android 12+.
- **Tokens semánticos** (cero hex hardcodeados en componentes):
  - `Background`: `#0B0D14` (elevación tonal, no negro plano sin jerarquía; opción **OLED Pure Black `#000000`** en Ajustes).
  - `Surface / Card`: `#141824` / `#1D2333`
  - `Primary Accent (marca fallback)`: **Cian eléctrico / Esmeralda audio** (`#22C55E` o `#22D3EE` — reemplazado dinámicamente por el color dominante de la portada en *Now Playing*).
  - `Text`: `#F8FAFC` (primario) y `#94A3B8` (secundario) → contraste **≥ 4.5:1**.
- **Navegación adaptable:**
  - Teléfono (compacto): **`NavigationBar`** inferior con **4 destinos máximos** (`Inicio`, `Explorar/Buscar`, `Biblioteca`, `Ajustes`) + **Mini-reproductor flotante translúcido** justo encima.
  - Tablet/plegable: **`NavigationRail`** lateral.
- **Predictive Back Gesture** (`android:enableOnBackInvokedCallback="true"` + `BackHandler`) y áreas táctiles mínimas de **48×48 dp** (Android standard, ≥ 44 px).
- **Cero emojis como iconos:** solo **Material Symbols / Vector Drawables SVG**.

### 2.2 Movimiento Físico y Fluidez (`apple-design`)
- **Respuesta inmediata en `pointer-down`:** escala sutil `0.97` al presionar botones/tarjetas (sin esperar al release).
- **Mini-reproductor → Reproductor completo 1:1 con el dedo:** el usuario arrastra verticalmente, la hoja sigue exactamente el dedo, proyecta inercia al soltar y **se puede interrumpir/revertir en cualquier instante**.
- **Springs críticamente amortiguados por defecto** (`dampingRatio = 1.0`, sin rebote molesto en navegación/menús); rebote ligero (`0.8`) solo tras gestos con impulso (*flick* de portadas o bottom sheet).
- **Transición simétrica y anclada:** la portada del mini-reproductor se expande hacia el centro de *Now Playing* por la misma ruta por la que regresa.
- **Materiales translúcidos y profundidad:** barra inferior y mini-reproductor con desenfoque sutil (con respaldo sólido si el dispositivo es de gama baja o si `reduced-motion` / accesibilidad lo requiere).
- **Tipografía con ajuste óptico:** `Inter` (o fuente del sistema Roboto/SF-style con *tabular numerals* en tiempos `02:34 / 04:12`), tracking ligeramente negativo en títulos grandes (`-0.02em`) y cómodo en cuerpo (`line-height: 1.5`).

### 2.3 Reglas de rendimiento visual en Jetpack Compose (`ui-ux-pro-max`)
1. **Siempre `key = { song.id }`** y `contentType` en `LazyColumn` / `LazyRow`.
2. **Modelos `@Immutable` / `@Stable`** para evitar recomposiciones innecesarias cuando avanza el tiempo (`positionMs`).
3. **Aislar el slider de progreso** en su propio Composable para que solo se redibuje la barra cada 250 ms — **nunca** toda la pantalla del reproductor.
4. **Prohibido poner lógica de animación o decodificación de portadas en el `ViewModel`.**
5. **Coil con `crossfade(true)` + `size(thumbnailPx)`** para nunca decodificar imágenes de 3000×3000 px en miniaturas de 56 dp.
