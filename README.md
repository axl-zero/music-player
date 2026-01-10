# 🎵 Music Player - Reproductor de Música para Android

Un reproductor de música moderno y elegante para Android, diseñado con Jetpack Compose y Material Design 3.

## ✨ Características

### Funcionalidades Principales
- ✅ **Escaneo automático** de música local del dispositivo
- ✅ **Reproducción completa**: Play, Pause, Siguiente, Anterior
- ✅ **Barra de progreso** interactiva con tiempo actual/total
- ✅ **Portadas de álbum** automáticas
- ✅ **Reproducción en segundo plano** (sigue sonando cuando minimizas la app)
- ✅ **Navegación por carpetas** del dispositivo
- ✅ **Listas de reproducción** dinámicas

### Diseño UI/UX
- 🎨 **Estilo moderno** inspirado en Spotify
- 🌓 **Modo oscuro y claro** automático
- ✨ **Animaciones suaves** y transiciones elegantes
- 📱 **Interfaz intuitiva** y fácil de usar
- 🎯 **Material Design 3** (lo más moderno de Android)

## 📋 Requisitos

- **Android Studio**: Hedgehog (2023.1.1) o superior
- **Versión mínima de Android**: 7.0 (API 24)
- **Versión objetivo**: Android 14 (API 34)
- **Lenguaje**: Kotlin
- **UI Framework**: Jetpack Compose

## 🚀 Instalación de Android Studio

### Paso 1: Descargar
1. Ve a: https://developer.android.com/studio
2. Descarga la versión para Windows
3. El archivo pesa aproximadamente 1 GB

### Paso 2: Instalar
1. Ejecuta el instalador `.exe`
2. Sigue el asistente de instalación:
   - ✅ Acepta los términos y condiciones
   - ✅ Deja las opciones por defecto
   - ✅ Instala Android SDK
   - ✅ Instala Android Virtual Device (AVD)
3. La instalación puede tardar 20-40 minutos

### Paso 3: Primera Configuración
1. Abre Android Studio por primera vez
2. Selecciona "Standard" en el tipo de instalación
3. Espera a que descargue componentes adicionales
4. **Importante**: Necesitas buena conexión a internet

## 📂 Estructura del Proyecto

```
MusicPlayer/
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── java/com/musicplayer/
│   │       │   ├── MainActivity.kt              # Actividad principal
│   │       │   ├── data/
│   │       │   │   ├── MusicRepository.kt       # Escanea música del dispositivo
│   │       │   │   └── model/
│   │       │   │       ├── Song.kt              # Modelo de canción
│   │       │   │       ├── Playlist.kt          # Modelo de playlist
│   │       │   │       └── MusicFolder.kt       # Modelo de carpeta
│   │       │   ├── service/
│   │       │   │   └── MusicService.kt          # Servicio de reproducción en segundo plano
│   │       │   ├── utils/
│   │       │   │   └── MusicPlayerController.kt # Controlador del reproductor
│   │       │   └── ui/
│   │       │       ├── theme/                   # Colores y estilos
│   │       │       │   ├── Color.kt
│   │       │       │   ├── Theme.kt
│   │       │       │   └── Type.kt
│   │       │       ├── components/              # Componentes reutilizables
│   │       │       │   ├── SongItem.kt
│   │       │       │   └── PlayerControls.kt
│   │       │       └── screens/                 # Pantallas
│   │       │           ├── SongsListScreen.kt
│   │       │           ├── PlayerScreen.kt
│   │       │           └── FoldersScreen.kt
│   │       ├── res/                             # Recursos (iconos, strings, etc.)
│   │       └── AndroidManifest.xml              # Configuración y permisos
│   └── build.gradle.kts                         # Dependencias del módulo
├── gradle/                                      # Configuración de Gradle
├── build.gradle.kts                             # Configuración del proyecto
└── settings.gradle.kts                          # Configuración de módulos
```

## 🔧 Cómo Abrir el Proyecto en Android Studio

### Opción 1: Desde Android Studio
1. Abre Android Studio
2. Click en **"Open"** (no "New Project")
3. Navega a la carpeta `MusicPlayer`
4. Selecciona la carpeta y click en **"OK"**
5. Espera a que Gradle sincronice (puede tardar 5-10 minutos la primera vez)

### Opción 2: Desde el Explorador
1. Ve a la carpeta `MusicPlayer`
2. Haz doble click en cualquier archivo `.kt`
3. Windows preguntará con qué abrir → Selecciona Android Studio

## 📱 Cómo Probar en tu Celular

### Preparar tu Celular
1. **Activar Opciones de Desarrollador**:
   - Ve a Configuración → Acerca del teléfono
   - Toca 7 veces en "Número de compilación"
   - Verás un mensaje "Eres desarrollador"

2. **Activar Depuración USB**:
   - Ve a Configuración → Opciones de desarrollador
   - Activa "Depuración USB"

3. **Conectar al PC**:
   - Conecta tu celular con cable USB
   - En el celular, acepta "Permitir depuración USB"

### Ejecutar la App
1. En Android Studio, arriba verás un botón verde ▶ (Run)
2. Click en el botón
3. Selecciona tu dispositivo de la lista
4. Click en "OK"
5. La app se instalará y abrirá automáticamente

**Tiempo estimado**: 2-5 minutos la primera vez

## 📦 Generar APK (Archivo Instalable)

### APK de Debug (para pruebas)
1. En Android Studio: **Build → Build Bundle(s) / APK(s) → Build APK(s)**
2. Espera a que compile (1-3 minutos)
3. Verás una notificación: "APK(s) generated successfully"
4. Click en **"locate"** para ver el APK
5. El APK estará en: `app/build/outputs/apk/debug/app-debug.apk`

### APK de Release (para distribuir)
1. **Build → Generate Signed Bundle / APK**
2. Selecciona **APK** → Next
3. **Crear una clave** (solo la primera vez):
   - Click en "Create new..."
   - Llena los campos:
     - Key store path: Elige dónde guardar (ej: `C:\Users\TuNombre\my-key.jks`)
     - Password: Crea una contraseña (¡guárdala!)
     - Alias: "my-key"
     - Validity: 25 años
     - First and Last Name: Tu nombre
   - Click "OK"
4. Click "Next" → Selecciona "release" → "Finish"
5. El APK estará en: `app/build/outputs/apk/release/app-release.apk`

**⚠️ IMPORTANTE**: Guarda el archivo `.jks` y la contraseña. Los necesitarás para futuras actualizaciones.

## 🎨 Personalización

### Cambiar Colores
Edita: `app/src/main/java/com/musicplayer/ui/theme/Color.kt`

```kotlin
val SpotifyGreen = Color(0xFF1DB954)  // Cambia este color
```

### Cambiar Nombre de la App
Edita: `app/src/main/res/values/strings.xml`

```xml
<string name="app_name">Mi Reproductor</string>
```

### Cambiar Icono
1. Click derecho en `res` → New → Image Asset
2. Sube tu imagen (512x512 px recomendado)
3. Click "Next" → "Finish"

## 🐛 Solución de Problemas Comunes

### Error: "SDK not found"
**Solución**: 
1. File → Project Structure → SDK Location
2. Verifica que Android SDK esté instalado
3. Si no, descárgalo desde SDK Manager

### Error: "Gradle sync failed"
**Solución**:
1. File → Invalidate Caches → Invalidate and Restart
2. Espera a que reinicie y sincronice

### La app no encuentra música
**Solución**:
1. Verifica que diste permisos de almacenamiento
2. Asegúrate de tener archivos MP3/M4A en tu celular
3. Reinicia la app

### Error al compilar: "Duplicate class"
**Solución**:
1. Build → Clean Project
2. Build → Rebuild Project

## 📚 Explicación del Código

### 1. MainActivity.kt
**Qué hace**: Es el punto de entrada de la app. Maneja:
- Solicitud de permisos
- Navegación entre pantallas
- Inicialización del reproductor

**Conceptos clave**:
- `@Composable`: Funciones que crean UI
- `remember`: Guarda estado entre recomposiciones
- `LaunchedEffect`: Ejecuta código cuando se crea el componente

### 2. MusicRepository.kt
**Qué hace**: Escanea el dispositivo y obtiene todas las canciones.

**Cómo funciona**:
1. Usa `MediaStore` (API de Android para acceder a medios)
2. Consulta la base de datos de medios del sistema
3. Obtiene metadata: título, artista, duración, portada
4. Retorna lista de objetos `Song`

### 3. MusicService.kt
**Qué hace**: Permite reproducción en segundo plano.

**Cómo funciona**:
1. Es un `Service` (componente de Android que corre en background)
2. Usa `ExoPlayer` (reproductor de medios de Google)
3. Crea una `MediaSession` (permite controles en notificación)
4. Maneja foco de audio (pausa si llega una llamada)

### 4. MusicPlayerController.kt
**Qué hace**: Conecta la UI con el servicio de música.

**Funciones principales**:
- `setPlaylist()`: Carga canciones al reproductor
- `playPause()`: Reproduce o pausa
- `skipToNext()`: Siguiente canción
- `seekTo()`: Busca a una posición

### 5. Jetpack Compose (UI)
**Qué es**: La forma moderna de crear interfaces en Android.

**Ventajas**:
- Código más simple y legible
- Menos líneas que XML
- Actualizaciones automáticas de UI
- Animaciones fáciles

**Ejemplo**:
```kotlin
@Composable
fun MiBoton() {
    Button(onClick = { /* acción */ }) {
        Text("Click aquí")
    }
}
```

## 🎯 Próximas Mejoras (Tú puedes implementarlas)

### Ecualizador
1. Usa `android.media.audiofx.Equalizer`
2. Crea sliders para frecuencias (graves, medios, agudos)
3. Guarda presets en DataStore

### Letras de Canciones
1. **Opción 1**: Lee archivos `.lrc` de la misma carpeta
2. **Opción 2**: Integra API de letras (ej: Musixmatch)
3. Muestra sincronizadas con la canción

### Búsqueda
1. Agrega un `TextField` en el top bar
2. Filtra canciones con `songs.filter { it.title.contains(query) }`
3. Muestra resultados en tiempo real

## 📖 Recursos para Aprender Más

- **Kotlin**: https://kotlinlang.org/docs/getting-started.html
- **Jetpack Compose**: https://developer.android.com/jetpack/compose/tutorial
- **Media3 (ExoPlayer)**: https://developer.android.com/guide/topics/media/media3
- **Material Design 3**: https://m3.material.io/

## 🤝 Contribuir

Este es tu proyecto personal, pero si quieres compartirlo:
1. Sube a GitHub
2. Agrega capturas de pantalla
3. Documenta cambios que hagas

## 📄 Licencia

Este proyecto es de uso personal. Puedes modificarlo como quieras.

---

## 🎓 Conceptos que Aprendiste

Al completar este proyecto, ahora sabes:

✅ **Android Basics**:
- Estructura de un proyecto Android
- AndroidManifest y permisos
- Gradle y dependencias

✅ **Kotlin**:
- Clases y data classes
- Coroutines (programación asíncrona)
- Flow (streams de datos)

✅ **Jetpack Compose**:
- Composables y recomposición
- State management
- Material Design 3

✅ **Arquitectura**:
- Repository pattern
- Service para background tasks
- Separación de capas (UI, Data, Service)

✅ **Media**:
- MediaStore API
- ExoPlayer
- MediaSession

---

**¡Felicidades! Has creado un reproductor de música profesional para Android.** 🎉

Para cualquier duda, revisa los comentarios en el código. Cada archivo está ampliamente documentado.
