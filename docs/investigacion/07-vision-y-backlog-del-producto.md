# 07 — Visión Completa y Backlog del Producto (`Koda`)

> Documento organizado a partir del borrador de ideas del producto (`guia.md`). Consolida **todas** las funcionalidades propuestas —clasificadas por módulo, prioridad, estado real en **Koda v2.0** y etapa de evolución— sin perder ninguna idea ni identificador original.

---

## 1. Filosofía del producto

En lugar de construir un simple clon de Spotify o Apple Music, **Koda** busca combinar sus funciones esenciales en una experiencia:
- **Rápida y ligera** (APK release `<= 50 MB`, hoy `~2.42 MB`, módulos pesados apagados/lazy por defecto).
- **Local-first** (funciona de inmediato sin cuentas obligatorias ni Internet).
- **Evolutiva por etapas** (primero reproductor local excelente; luego caché/estadísticas/audio avanzado; después IA/reconocimiento opt-in; y finalmente ecosistema/plataforma si el proyecto escala a backend).

---

## 2. Estado de referencia frente a Spotify y Apple Music

| Área | Referencia Spotify | Referencia Apple Music | Enfoque Koda |
| --- | --- | --- | --- |
| **Reproducción** | Reproducir, pausa, prev/next, barra, Shuffle, Repeat 1/All, volumen, cola, agregar a cola, reproducir a continuación, historial, Crossfade, fundido, normalización, temporizador, control remoto / Connect | Reproducir, pausa, prev/next, Shuffle, Repeat, cola, autoplay de similares, Crossfade, volumen, historial, temporizador, control entre dispositivos, Siri | Local-first con Media3 ExoPlayer, controles reales y funciones avanzadas bajo demanda |
| **Calidad de sonido** | Lossless (según plan/país), ecualizador, calidad configurable, ahorro de datos | Lossless, Hi-Res Lossless, Audio espacial, Dolby Atmos, EQ compatible, calidad por red, equipos externos | EQ real por `audioSessionId` + políticas de red (`Solo Wi-Fi` / `Wi-Fi y datos` / `Offline`) |
| **Biblioteca** | Favoritos, crear/editar/eliminar/reordenar playlists, álbumes, artistas, playlists de terceros, recientes, filtrar/ordenar, descargas offline | Biblioteca unificada, álbumes, artistas, playlists, sincronización iCloud/multidispositivo, descargas offline | `MediaStore` → Room DB (Fase 3) para caché instantánea, playlists y estadísticas locales |
| **Descubrimiento** | Discover Weekly, Release Radar, Daily Mix, radios (canción/artista), recomendaciones, editoriales, tendencias, nuevos artistas, mixes por género/ánimo, DJ IA, Daylist, Smart Shuffle | Recomendaciones, editoriales, estaciones y Apple Music 1, radios por género, lanzamientos, listas de éxitos, mixes | Mixes locales por ánimo/tiempo (hoy) → motor inteligente/descubrimiento regional (etapas futuras) |
| **Letras y contenido** | Letras sincronizadas, créditos, Canvas (videos cortos) | Letras sincronizadas, traducción, pronunciación, créditos, videoclips, conciertos, Apple Music Sing (karaoke/control vocal) | `.lrc` local (SAF) + **LRCLIB** bajo demanda (hoy) → traducción/estudio de idiomas (futuro) |
| **Social** | Compartir canciones/álbumes/playlists, colaborativas, seguir amigos, actividad, Jam, códigos, perfiles, Wrapped | Compartir, colaborativas, seguir perfiles, actividad configurable, SharePlay, perfiles personales | Etapa posterior (requiere cuentas y backend) |
| **Ecosistema / Otros** | Podcasts, episodios offline/continuar, audiolibros, videos musicales, control parental/explícito, dispositivos inteligentes | Siri, HomePod, CarPlay, Watch, TV, Mac/iOS/iPad/Android, equipos externos | Android primero; widgets y Android Auto/Wear OS cuando madure el núcleo |
| **Tendencias en evolución** | Lossless, DJ por voz/texto, playlists por prompt, SongDNA | Playlist Playground, AutoMix, karaoke/letras mejoradas | Arquitectura modular para activar funciones nuevas sin inflar la app base |

---

## 3. Catálogo completo de módulos e IDs

> Leyenda de estado: **✅ Hecho** · **🟡 Parcial / Base** · **⬜ Backlog**

### Módulo 1 — Reproductor musical (`M01–M16`)

| ID | Funcionalidad | Estado | Notas |
| --- | --- | --- | --- |
| `M01` | Reproducir música | ✅ | Media3 `ExoPlayer` local |
| `M02` | Pausar y reanudar | ✅ | En `PlayerScreen`, `MiniPlayer` y notificación |
| `M03` | Anterior / siguiente | ✅ | Conectado a `MediaController` |
| `M04` | Barra de progreso | ✅ | Protegida contra `C.TIME_UNSET` |
| `M05` | Reproducción aleatoria (Shuffle) | ✅ | Real en Media3 |
| `M06` | Repetición (Off / All / One) | ✅ | Real en Media3 |
| `M07` | Cola musical | ✅ | Bottom sheet interactivo |
| `M08` | Agregar a la cola / Reproducir a continuación | ✅ | Menú `⋮` + Media3 sincronizado con `Cola` |
| `M09` | Reproducción continua (similares) | ⬜ | Etapa 2 |
| `M10` | Crossfade y fundido de audio | ✅ | Transición suave de volumen configurable en `Ajustes` (`Off/2–8s`) |
| `M11` | Ecualizador | ✅ | Real por `audioSessionId` (lazy) |
| `M12` | Calidad de audio configurable | ⬜ | Aplica al sumar streaming/descargas |
| `M13` | Temporizador de apagado | ✅ | `sleepTimer` en `MusicPlayerController` |
| `M14` | Letras sincronizadas | ✅ | `.lrc` local (SAF) + **LRCLIB** lazy |
| `M15` | Mini reproductor | ✅ | Flotante sobre navegación |
| `M16` | Reproducción en segundo plano | ✅ | `MusicService` (`MediaSessionService`) |

### Módulo 2 — Biblioteca personal (`B01–B14`)

| ID | Funcionalidad | Estado | Notas |
| --- | --- | --- | --- |
| `B01` | Me gusta (Favoritos) | ✅ | `FavoritesRepository` persistente |
| `B02` | Mis álbumes | ✅ | Agrupado en `Biblioteca → Álbumes` |
| `B03` | Mis artistas | ✅ | Agrupado en `Biblioteca → Artistas` |
| `B04` | Mis playlists | ✅ | Room DB (`koda.db`) |
| `B05` | Crear playlists | ✅ | Diálogo nombre + descripción |
| `B06` | Editar playlists (nombre/descripción) | ✅ | Persistente en Room DB |
| `B07` | Eliminar canciones de playlists | ✅ | Desde vista detalle de playlist |
| `B08` | Organizar / reordenar canciones | ✅ | Controles `↑` / `↓` persistentes |
| `B09` | Historial de reproducción | ✅ | Room DB (`play_history`) |
| `B10` | Biblioteca privada | 🟡 | Local-only por defecto en v2.0 |
| `B11` | Biblioteca sincronizada | ⬜ | Etapa 4 (requiere cuenta/nube) |
| `B12` | Importar playlists de otras plataformas | ⬜ | Etapa 2 |
| `B13` | Carpetas | ✅ | Navegación real con `BackHandler` |
| `B14` | Ocultar canciones (excluir de mixes) | ⬜ | Fase 3 |

### Módulo 3 — Búsqueda y descubrimiento (`D01–D15`)

| ID | Funcionalidad | Estado | Notas |
| --- | --- | --- | --- |
| `D01` | Buscar canciones | ✅ | Tiempo real en `Biblioteca` |
| `D02` | Buscar artistas | ✅ | Incluido en el filtro actual |
| `D03` | Buscar álbumes | ⬜ | Fácil de añadir junto a `B02` |
| `D04` | Buscar playlists | ⬜ | Junto a `B04` |
| `D05` | Buscar por género (rock, pop, salsa, vallenato…) | ⬜ | Fase 3 (metadata / Room) |
| `D06` | Buscar por estado de ánimo | 🟡 | `Mixes` por ánimo (Tranquilo/Activo/Intenso) |
| `D07` | Nuevos lanzamientos | ⬜ | Etapa 2 (catálogo online) |
| `D08` | Tendencias | ⬜ | Etapa 2 |
| `D09` | Descubrimiento semanal | ⬜ | Etapa 2 |
| `D10` | Radio de artistas | ⬜ | Etapa 2 |
| `D11` | Radio de canciones | ⬜ | Etapa 2 |
| `D12` | Recomendaciones según gustos | ⬜ | Etapa 2 |
| `D13` | Búsqueda por voz | ⬜ | Etapa 3 |
| `D14` | Identificación de canciones (estilo Shazam) | 🟡 | **Fase 4** lista: UI `Radar Musical`, `AudD` HTTPS + conector abierto `AcoustID` (falta binario nativo `fpcalc` opcional) |
| `D15` | Buscar por fragmento / tarareo | ⬜ | Etapa 3 |

### Módulo 4 — Inteligencia artificial (`IA01–IA12`)

| ID | Funcionalidad | Descripción | Etapa |
| --- | --- | --- | --- |
| `IA01` | Asistente musical | Conversar con IA sobre música | Etapa 3 |
| `IA02` | Crear playlists mediante texto | Ejemplo: *"música instrumental tranquila para programar 2 h"* | Etapa 3 |
| `IA03` | Recomendaciones inteligentes | Aprender de tus gustos | Etapa 3 |
| `IA04` | Recomendaciones por contexto | Según actividad y momento del día | Etapa 3 |
| `IA05` | DJ inteligente | Presenta canciones y explica por qué las recomienda | Etapa 3 |
| `IA06` | Descubrimiento de artistas | Artistas similares (incl. talento local colombiano) | Etapa 3 |
| `IA07` | Análisis de gustos | Géneros y preferencias | Etapa 3 |
| `IA08` | Playlist emocional | Listas según estado de ánimo | Etapa 3 |
| `IA09` | Traducción de letras | Comprender canciones en otros idiomas | Etapa 3 |
| `IA10` | Explicación de canciones | Significado y contexto | Etapa 3 |
| `IA11` | Recomendaciones conversacionales | Refinar listas hablando con la IA | Etapa 3 |
| `IA12` | Detección de repeticiones | Evitar recomendar siempre lo mismo | Etapa 3 |

### Módulo 5 — Funciones sociales (`S01–S12`)

| ID | Funcionalidad | Etapa |
| --- | --- | --- |
| `S01` | Perfil musical (público o privado) | Etapa 4 |
| `S02` | Seguir usuarios | Etapa 4 |
| `S03` | Compartir canciones | Etapa 2 (intent local) / Etapa 4 (link social) |
| `S04` | Compartir playlists | Etapa 4 |
| `S05` | Playlists colaborativas | Etapa 4 |
| `S06` | Escucha grupal sincronizada | Etapa 4 |
| `S07` | Actividad de amigos | Etapa 4 |
| `S08` | Reacciones | Etapa 4 |
| `S09` | Comentarios | Etapa 4 |
| `S10` | Mensajería / chat musical | Etapa 4 |
| `S11` | Perfil de gustos | Etapa 4 |
| `S12` | Eventos musicales y conciertos | Etapa 4 |

### Módulo 6 — Experiencia personalizada (`P01–P12`)

| ID | Funcionalidad | Estado | Notas |
| --- | --- | --- | --- |
| `P01` | Tema oscuro y claro | ✅ | Persistente en `Ajustes` |
| `P02` | Colores dinámicos (Material You / portada) | 🟡 | Interruptor real para Android 12+ en `Ajustes` |
| `P03` | Portadas personalizadas para playlists | ⬜ | Fase 3+ |
| `P04` | Widgets en pantalla de inicio | ✅ | Widget `KodaWidgetProvider` (4×1 OLED con Prev/Play-Pause/Next) |
| `P05` | Estadísticas personales | ✅ | Tarjeta `Estadísticas locales` en `Historial` |
| `P06` | Resumen anual (tipo Wrapped) | ⬜ | Etapa 2 |
| `P07` | Estadísticas mensuales | ✅ | Reproducciones de últimos 30 días |
| `P08` | Tiempo de escucha | ✅ | Suma real de duración reproducida |
| `P09` | Géneros dominantes | ⬜ | Etapa 2 (metadata de género) |
| `P10` | Artistas más escuchados | ✅ | Top 3 en `Estadísticas locales` |
| `P11` | Privacidad musical | ⬜ | Etapa 2–4 |
| `P12` | Perfiles múltiples | ⬜ | Etapa 4 |

### Módulo 7 — Modo sin conexión y rendimiento (`O01–O08`)

| ID | Funcionalidad | Estado | Notas |
| --- | --- | --- | --- |
| `O01` | Descargar canciones | ⬜ | Aplica al añadir catálogo online |
| `O02` | Descargar playlists | ⬜ | Etapa 2 |
| `O03` | Modo sin conexión | 🟡 | Reproducción local 100% offline hoy |
| `O04` | Modo ahorro de datos | ✅ | Política de red **LRCLIB** (`Solo Wi-Fi` / `Wi-Fi y datos` / `Desactivado`) |
| `O05` | Calidad automática según conexión | ⬜ | Junto a streaming |
| `O06` | Caché inteligente y gestión | ✅ | Caché instantánea Room DB + limpieza de portadas en `Ajustes` |
| `O07` | Recuperar reproducción (continuar donde quedó) | ✅ | Guarda última pista y posición en `onStop()` |
| `O08` | Sincronización automática al volver Internet | ⬜ | Etapa 2–4 |

---

## 4. Ocho diferenciadores innovadores para destacar sobre Spotify y Apple Music

| # | Diferenciador | Prioridad | Idea central |
| --- | --- | --- | --- |
| 1 | **Buscador musical inteligente** | Alta | Buscar con lenguaje natural sin saber el título (*"canción triste de guitarra de mi infancia"*) |
| 2 | **Playlists adaptativas** | Alta | Listas que cambian en tiempo real según actividad, contexto y preferencias |
| 3 | **Mapa de conexiones musicales** | Innovadora | Grafo visual entre artistas, productores, géneros y canciones |
| 4 | **Estadísticas musicales avanzadas** | Alta | Evolución de gustos, descubrimientos, artistas nuevos y comparativas mensuales |
| 5 | **Plataforma para artistas independientes** | Diferenciadora | Publicación de música, perfil, estadísticas y alcance directo |
| 6 | **Salas musicales públicas** | Innovadora | Escucha simultánea, votación de canciones y chat |
| 7 | **Aprender idiomas con música** | Innovadora | Letras sincronizadas + traducción + pronunciación + vocabulario y expresiones |
| 8 | **Descubrimiento musical local** | Oportunidad regional | Artistas por ciudad, departamento o país (ej. Colombia) con filtro voluntario |

---

## 5. Módulos de plataforma completa (Etapa 4 — backend futuro)

### A. Panel para artistas
- Registro y verificación de identidad del artista.
- Publicar canciones autorizadas y administrar álbumes/lanzamientos programados.
- Estadísticas de reproducciones, oyentes y crecimiento de seguidores.
- Gestión de perfil (fotografías, biografía) y comunicación de novedades.
- Monetización, ingresos y liquidaciones.

### B. Panel administrativo
- Gestión de usuarios, cuentas, artistas (aprobación/verificación) y géneros.
- Gestión de catálogo musical y supervisión de recomendaciones.
- Moderación de contenido reportado y reportes generales.
- Suscripciones, pagos, transacciones, seguridad y permisos.

---

## 6. Hoja de ruta en 4 etapas

1. **Etapa 1 — MVP local + base sólida** *(en curso: Koda v2.0–v2.1)*
   - Reproductor completo (`M01–M07`, `M11`, `M13–M16`), biblioteca local, búsqueda, favoritos, carpetas, letras sincronizadas, tema oscuro/claro, splash OLED rápido y `Ajustes` útiles.
   - Pendiente inmediato (**Fase 3**): **Room DB** (caché instantánea, playlists `B04–B08`, historial `B09`, álbumes/artistas `B02–B03`, estadísticas locales `P05–P10`, recuperar reproducción `O07`, `ViewModel`).
   - Luego (**Fase 4**): `RecognitionProvider` estilo Shazam (`D14`), módulo nativo Rust FFT/waveform.
2. **Etapa 2 — Experiencia avanzada**
   - Recomendaciones, radios, resumen anual/mensual, widgets, importación de playlists, crossfade/autoplay avanzado, descargas y modo offline de streaming, perfiles.
3. **Etapa 3 — Inteligencia artificial**
   - Asistente musical IA, playlists por texto/emoción, DJ inteligente, búsqueda por lenguaje natural, voz y tarareo, traducción y explicación de letras.
4. **Etapa 4 — Ecosistema y plataforma**
   - Registro/login y sincronización en nube, panel de artistas, monetización, salas musicales públicas, comunidad, eventos, suscripciones y soporte multidispositivo.
