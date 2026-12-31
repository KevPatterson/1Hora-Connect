# Compilación e instalación

## Requisitos

- JDK 17 (por ejemplo Eclipse Temurin 17).
- Android SDK Platform 35 (`platforms;android-35`).
- Android SDK Build-Tools 35.0.0.
- Android SDK Platform-Tools (incluye `adb`).
- Gradle 8.9 (el wrapper del repositorio lo descarga; también se puede usar una instalación local).
- Android Gradle Plugin 8.7.3, Kotlin 2.0.21 y Compose BOM 2024.12.01, ya declarados en Gradle.

Variables de entorno recomendadas en Windows:

```powershell
JAVA_HOME = C:\ruta\a\jdk-17
ANDROID_HOME = C:\Users\<usuario>\AppData\Local\Android\Sdk
ANDROID_SDK_ROOT = %ANDROID_HOME%
Path += %JAVA_HOME%\bin;%ANDROID_HOME%\platform-tools;%ANDROID_HOME%\cmdline-tools\latest\bin
```

También se puede crear `local.properties` en la raíz con `sdk.dir=C\:\\ruta\\al\\sdk`; este archivo está ignorado por Git y no debe publicarse.

## Comandos

Desde la raíz del repositorio en Windows:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
.\gradlew.bat lintDebug
```

El APK debug queda en:

```text
app\build\outputs\apk\debug\app-debug.apk
```

Si Gradle 8.9 está instalado globalmente y no se usa el wrapper:

```powershell
gradle testDebugUnitTest assembleDebug
```

`scripts\build-debug.ps1` es el script existente del proyecto; descarga Gradle 8.9 en la caché local del usuario si no está y ejecuta pruebas y ensamblado.

## Instalar en el teléfono

1. Activar Opciones de desarrollador y Depuración USB en el teléfono.
2. Conectar por USB, aceptar la huella RSA y comprobar:

```powershell
adb devices
```

3. Instalar el APK debug:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.onehora.connect/.MainActivity
```

4. Emparejar y conectar los `1HORA-AUT212` desde Ajustes Bluetooth de Android.
5. Conceder «Dispositivos cercanos» (`BLUETOOTH_CONNECT`). En Android 13 o superior, conceder también notificaciones para que aparezca la notificación del seguimiento continuo.

Para desinstalar: `adb uninstall com.onehora.connect`.

## Compilación release

`app/build.gradle.kts` no define una configuración de firma release. `assembleRelease` genera `app/build/outputs/apk/release/app-release-unsigned.apk` (en esta auditoría, 6 596 543 bytes), que `apksigner` rechaza por no estar firmado y que no se puede instalar hasta firmarlo. Para distribuir una release hay que crear un keystore propio y una configuración de firma local que no se suba al repositorio (por ejemplo, propiedades en `%USERPROFILE%\.gradle\gradle.properties` o variables de entorno). Nunca deben guardarse contraseñas, keystores ni APK firmados en Git.

## Entorno usado durante esta auditoría

- Windows 11, PowerShell; al inicio no había JDK, Gradle ni Android SDK instalados.
- Se instalaron Eclipse Temurin JDK `17.0.21.1`, Gradle 8.9, Android SDK Platform 35, Build-Tools 35.0.0 y Platform-Tools (ADB 37.0.3) en `%LOCALAPPDATA%`.
- `dl.google.com` no respondió en esta red; los paquetes del SDK se obtuvieron de un espejo público alternativo y el JDK/Gradle de sus sitios oficiales. Las dependencias Maven se resolvieron con un script de inicialización temporal (repositorio local y espejo de Tencent) que no forma parte del repositorio.
- `app/build.gradle.kts` fija `buildToolsVersion = "35.0.0"` porque, sin esa línea, AGP 8.7.3 pidió Build Tools 34.0.0 y la compilación falló.
- Resultado real: `testDebugUnitTest` (32/32), `assembleDebug` (APK debug firmado y verificado), `lintDebug` (`No issues found.`) y `assembleRelease` (APK sin firmar). No había dispositivo ADB conectado, por lo que no se instaló ni se probó en el Galaxy S24 FE.
- El detalle completo está en [AUDIT-REPORT.md](AUDIT-REPORT.md#8-verificación-ejecutada). Las pruebas en teléfono siguen pendientes.

## Solución de problemas

- `SDK location not found`: define `ANDROID_HOME` o `local.properties`.
- `Failed to find Build Tools revision ...`: instala la versión indicada en `buildToolsVersion` (`35.0.0` en este proyecto) o ajusta la línea a una revisión instalada.
- `Unsupported class file major version` o error de Java: usa JDK 17 y comprueba `java -version`.
- Licencias del SDK sin aceptar: instala el SDK con Android Studio o acepta las licencias con `sdkmanager --licenses`.
- Sin permiso de notificaciones en Android 13+: la app no inicia el seguimiento y muestra un aviso; concédelo desde la propia app o desde Ajustes.
- El ecualizador local aparece como no disponible: es un estado real de Android; usa «Reintentar» y consulta [AUDIO-ENGINE.md](AUDIO-ENGINE.md).
