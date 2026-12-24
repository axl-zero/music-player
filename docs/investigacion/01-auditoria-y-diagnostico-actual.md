# 01 — Auditoría y Diagnóstico del Estado Actual (`music-player`)

> **Fecha:** 24 de diciembre de 2026  
> **Versión auditada:** `de4f7d8` / `3cc950f` (24 archivos Kotlin, ~3.108 líneas, 72 archivos totales)

---

## 1. Resumen del estado real

El proyecto ya tiene una **base nativa valiosa**: Kotlin + Jetpack Compose + Material 3 + Media3 (`ExoPlayer` / `MediaSessionService`) + Coil, **100 % offline y sin permiso `INTERNET`**. Sin embargo, todavía es un **MVP académico** con brechas importantes entre lo que el `README.md` promete y lo que el código realmente ejecuta.

## 2. Hallazgos críticos que debemos resolver primero (P0)

| ID | Severidad | Problema real en el código | Impacto |
| :--- | :--- | :--- | :--- |
| **M-09** | **Alta** | `gradle/wrapper/` solo tiene `gradle-wrapper.properties` (faltan `gradlew`, `gradlew.bat` y `gradle-wrapper.jar`). Además mezcla Gradle 8.7 con AGP 8.2.0 y no fija JDK 17. | Un clon limpio no compila desde terminal ni en CI. |
| **M-01** | **Alta** | `MainActivity` pide `POST_NOTIFICATIONS` en tiempo de ejecución (Android 13+), pero **no está declarado en `AndroidManifest.xml`**. | En API 33–34 el sistema deniega el permiso sin mostrar diálogo y no aparecen los controles de notificación. |
| **M-02** | **Alta** | Carrera de inicialización del `MediaController`: `setPlaylist()` usa `mediaController?.apply` antes de que `buildAsync()` termine. | El primer toque tras abrir la app puede mostrar la canción en pantalla sin reproducir audio. |
| **M-03** | **Alta** | `EqualizerManager` se instancia con `audioSessionId = 0` en lugar de `ExoPlayer.audioSessionId`, tragando excepciones con `printStackTrace()`. | El ecualizador no está enlazado a la reproducción real de la app. |
| **M-04** | **Alta** | `PlayerScreen.kt` pasa `emptyList<LyricLine>()` fijo a `LyricsView`; `LyricsParser` nunca se invoca. | La pestaña de letras siempre está vacía aunque exista un `.lrc`. |

## 3. Hallazgos medios y bajos (P1–P2)

- **M-05 (Estado/Navegación):** todo vive en `remember` dentro de `MainActivity.kt` (sin `ViewModel`, `SavedStateHandle`, `NavHost` ni `BackHandler`). Al rotar se pierde contexto y el botón *Atrás* cierra la app.
- **M-06 (Scoped Storage):** `MusicRepository` usa `MediaStore.Audio.Media.DATA` (deprecada) y `LyricsParser` abre `.lrc` vía `File()` directo, inviable en Android 11+ (`targetSdk 34`).
- **M-07 (Honestidad):** «Smart AI Mixes» son heurísticas de palabras clave + relleno aleatorio (no IA/ML).
- **M-08 (Controles muertos):** botón de *Shuffle* con `TODO`, sin *Repeat*, `Playlist.kt` sin persistencia, favoritos sin pantalla dedicada y 20 cadenas en `strings.xml` sin usar.
- **M-10 (Sin tests):** JUnit/Espresso/Compose test declarados, pero **0 archivos** en `src/test` o `src/androidTest`.
- **M-11 (Duración/Polling):** `C.TIME_UNSET` no protegido en slider/formato; polling solo corre mientras `isPlaying`.
- **M-12 (Datos locales):** favoritos guardados por `MediaStore._ID` en `SharedPreferences` (frágil tras rescan) con `allowBackup=true`.
- **M-13 (Dependencias muertas):** `navigation-compose`, `lifecycle-viewmodel-compose`, `datastore-preferences` y `androidx.media:media` están declaradas sin uso real.
- **M-14 (Documentación):** `README.md` y `RESUMEN.md` contradicen el código actual y la captura de pantalla es de un tema antiguo (verde) distinto al de `Color.kt` (violeta).
- **Release sin optimizar:** `isMinifyEnabled = false`, sin `isShrinkResources = true`, sin ABI splits y sin firma configurada.

## 4. Fortalezas que conservaremos

1. **Stack correcto desde el inicio:** Kotlin + Jetpack Compose + Media3.
2. **Privacidad por diseño:** el núcleo local funciona 100 % offline, sin cuentas ni telemetría.
3. **Separación base razonable:** `data/` + `service/` + `utils/` + `ui/`, lista para evolucionar a Clean Architecture / MVVM con Hilt o inyección manual ligera.
4. **Tamaño actual muy liviano:** sin runtimes pesados de terceros (Flutter/React Native).
