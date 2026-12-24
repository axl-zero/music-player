# `native/audio-core` — Módulo Rust opcional para Koda

Este crate es el **plano base nativo** para las funciones pesadas bajo demanda de Koda:
- **Waveform FFT rápido** (`compute_waveform_peaks`).
- **Huella acústica Chromaprint (`fpcalc`)** para completar el backend abierto **`AcoustIdProvider`**.

> Se mantiene **desconectado del build de Gradle por defecto** para que Android CI siga compilando rápido y el APK base se mantenga en `~2.53 MB` (`<= 50 MB`).

## Requisitos para compilarlo localmente

1. Instalar **Rust** (`rustup`): https://rustup.rs/
2. Instalar **Android NDK** (`sdkmanager "ndk;26.1.10909125"`)
3. Agregar targets y `cargo-ndk`:

```powershell
rustup target add aarch64-linux-android armv7-linux-androideabi
cargo install cargo-ndk
```

## Compilar `.so` y pruebas en host

```powershell
# Pruebas unitarias en host (sin NDK)
cargo test

# Librerías nativas para Android
cargo ndk -t arm64-v8a -t armeabi-v7a -o ..\..\app\src\main\jniLibs build --release
```

## Integración en Kotlin (`AcoustIdProvider.kt`)
1. Añadir `jni = "0.21"` y `rusty-chromaprint` (o bindings a `libchromaprint`) en `Cargo.toml`.
2. Exportar función `Java_com_musicplayer_data_recognition_AcoustIdProvider_nativeFingerprint`.
3. Cargar la librería de forma **lazy** (`System.loadLibrary("koda_audio_core")`) únicamente al pulsar **Identificar** con el proveedor `AcoustID (abierto)`.
