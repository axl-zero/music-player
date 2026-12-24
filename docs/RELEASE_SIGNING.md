# Guía de firma para Release (`Koda v2.0.0`)

`app/build.gradle.kts` soporta firma automática para `release` sin guardar contraseñas ni archivos `.jks` en el repositorio.

## 1. Generar tu keystore (una sola vez)

Guarda el archivo `.jks` **fuera** del repositorio (por ejemplo en tu carpeta personal segura) y respalda la contraseña:

```powershell
keytool -genkeypair -v `
  -keystore "$env:USERPROFILE\koda-release.jks" `
  -keyalg RSA -keysize 2048 -validity 10000 `
  -alias koda
```

## 2. Opción A — Archivo local `keystore.properties` (ignorado por Git)

Crea `keystore.properties` en la raíz del proyecto:

```properties
storeFile=C:\\Users\\TU_USUARIO\\koda-release.jks
storePassword=TU_PASSWORD
keyAlias=koda
keyPassword=TU_KEY_PASSWORD
```

## 3. Opción B — Variables de entorno (ideal para CI/CD)

```powershell
$env:KODA_KEYSTORE_PATH = "C:\Users\TU_USUARIO\koda-release.jks"
$env:KODA_KEYSTORE_PASSWORD = "..."
$env:KODA_KEY_ALIAS = "koda"
$env:KODA_KEY_PASSWORD = "..."
```

## 4. Compilar APK / AAB firmado

```powershell
# APK por ABI + universal
.\gradlew.bat assembleRelease --no-daemon

# Android App Bundle (Google Play)
.\gradlew.bat bundleRelease --no-daemon
```

> Nunca subas `*.jks`, `*.keystore` ni `keystore.properties` a Git. Todos están incluidos en `.gitignore`.
