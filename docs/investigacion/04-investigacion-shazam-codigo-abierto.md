# 04 — Investigación: Reconocimiento de Canciones estilo Shazam (Código Abierto en GitHub)

> **Objetivo:** integrar una función de reconocimiento por micrófono/archivo inspirada en Shazam dentro de la app, usando proyectos **open-source verificados en GitHub** como plano técnico, **sin** disparar el peso del APK ni comprometer la privacidad.

---

## 1. Proyectos de código abierto evaluados (planos de referencia)

| Proyecto (GitHub) | Lenguaje | Qué hace y por qué sirve de plano | Licencia / Riesgo legal |
| :--- | :---: | :--- | :--- |
| **`marin-m/SongRec`** | **Rust** | Referencia principal de algoritmo de *signature* compatible con Shazam; reconoce desde micrófono o archivo de audio. Su código muestra el pipeline completo: PCM mono 16 kHz → FFT → picos espectrales → firma compacta. | GPL-3.0 · *Protocolo no oficial de Shazam (riesgo de cambio/ToS en apps comerciales).* |
| **`BayernMuller/vibra`** | **C++** | Adaptación de la lógica de SongRec a **C++** pensada como librería multiplataforma con bindings FFI. Muy útil si preferimos JNI/CMake en Android. | GPL-3.0 · *Misma salvedad sobre API no oficial.* |
| **`shazamio` + `shazamio-core`** | Python + **Rust** | Wrapper async con núcleo en Rust (`shazamio-core`). Demuestra cómo separar la generación ultrarrápida de firma (Rust) del manejo HTTP/UI. | MIT · *Consulta endpoints no oficiales.* |
| **`cgzirim/seek-tune`** | **Go** | Implementación limpia del **paper clásico de Shazam (Avery Wang, 2003)**: espectrograma, pares de picos (*constellation map*), hashes y coincidencia por *offset* temporal. Ideal como plano para **tu propio servidor** o base local. | MIT / Abierto · *No depende de APIs de terceros.* |
| **`notexactlyawe/abracadabra`** | Python | Implementación didáctica del mismo paper de 2003. Excelente para aprender y validar pruebas unitarias antes de portar a Kotlin/Rust. | MIT · *Ideal para prototipar.* |
| **`worldveil/dejavu`** | Python | Uno de los proyectos históricos más conocidos de *audio fingerprinting* con micrófono y base de datos SQL. | MIT · *Buen plano para deduplicación local.* |
| **`acoustid/chromaprint`** y **`attilagyorffy/chromaprint-next`** | C/C++ y **Rust** | **El estándar abierto legal y estable** de *fingerprinting* acústico (usado por MusicBrainz Picard). Huellas minúsculas (~2.5 KB / 2 min) que consultan la base colaborativa **AcoustID**. | LGPL / MIT (según crate) · ✅ **100 % legal, abierto y gratuito para uso no comercial.** |
| **`LRCLIB` (`lrclib.net`)** | API abierta | Base de datos comunitaria de **letras planas y sincronizadas (`.lrc`)**, sin muro de pago. Complemento perfecto tras identificar una canción o al reproducir música local. | Abierta y gratuita · ✅ **Ideal para Fase 1/2.** |

---

## 2. Cómo funciona por dentro (pipeline de reconocimiento)

```mermaid
flowchart LR
    MIC["AudioRecord (Android)<br/>PCM 16 kHz · mono · 16-bit<br/>(5–8 segundos)"] --> WIN["Ventana Hamming<br/>+ FFT (Rust / C++)"]
    WIN --> PEAKS["Detección de picos espectrales<br/>(mapa de constelación)"]
    PEAKS --> HASH["Generación de huella / firma<br/>(compacta: pocos KB)"]
    HASH --> MATCH{"Motor de coincidencia"}
    MATCH -->|"Opción 1 (Legal / Abierta)"| AID["AcoustID API + MusicBrainz<br/>(metadatos + portada)"]
    MATCH -->|"Opción 2 (Auto-hospedada)"| SELF["Tu índice local / seek-tune<br/>(SQLite / Postgres)"]
    MATCH -->|"Opción 3 (Comercial oficial)"| COM["ShazamKit / AudD / ACRCloud<br/>(API key con cuota gratis)"]
    AID --> LRC["LRCLIB API → Letra .lrc sincronizada"]
    SELF --> LRC
    COM --> LRC
    LRC --> UI["Resultado animado<br/>+ Guardar en Historial / Room"]
```

---

## 3. Estrategia recomendada para nuestra app (legal, liviana y modular)

Para **no perder** nuestra ventaja de privacidad (*offline-first*) ni chocar con términos de servicio, implementaremos un **puerto limpio (`RecognitionProvider`)**:

```kotlin
interface RecognitionProvider {
    suspend fun identifyFromPcm(pcm16kMono: ShortArray): RecognitionResult
}
```

### Fases sugeridas (de menor a mayor complejidad)

1. **Arquitectura "Offline-first" + Módulo Opcional (Opt-in):**
   - La biblioteca local funciona **sin permisos de micrófono ni red**.
   - Solo si el usuario entra al **Radar Musical** y pulsa *Identificar*, se pide `RECORD_AUDIO` en contexto y se realiza la petición HTTPS.
   - **Nota sobre `INTERNET`:** cuando añadamos el Radar o `LRCLIB`, se agrega el permiso `INTERNET`, pero el usuario tendrá un interruptor **"Modo 100 % Offline"** en Ajustes que desactiva toda llamada de red.
2. **Enfoque técnico para el motor DSP (multi-lenguaje):**
   - **Opción recomendada (portafolio pro):** un crate pequeño en **Rust** (`native/audio-core`) compilado con `cargo-ndk` solo para `arm64-v8a` y `armeabi-v7a` (~2–3 MB). Sirve **dos propósitos a la vez**:
     1. Calcular **waveforms** de canciones locales en milisegundos (sin pausar el GC de Kotlin).
     2. Generar **huellas acústicas** (Chromaprint o picos estilo Wang 2003).
   - **Comparativa de proveedor de catálogo:**
     - **AcoustID + MusicBrainz** → ideal para **identificar archivos locales sin etiquetas** y deduplicar tu biblioteca (100 % abierto). *Advertencia:* AcoustID funciona excelente con archivos completos, menos preciso que Shazam con audio ruidoso por micrófono.
     - **ShazamKit (Apple) / AudD / ACRCloud** → máxima precisión por micrófono en ambientes ruidosos (cuotas gratuitas limitadas para pruebas/portafolio).
     - **No depender en producción pública de endpoints no oficiales** (SongRec/ShazamIO son excelentes para estudio y arquitectura, pero pueden bloquearse o infringir ToS si publicas en Google Play).
