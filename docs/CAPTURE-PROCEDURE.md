# Procedimiento reproducible de captura HCI en Windows + Samsung

Este procedimiento recoge los pasos usados para obtener los registros de análisis. Está destinado a desarrolladores que tengan autorización para inspeccionar su propio teléfono y auriculares.

## Requisitos

- Samsung Galaxy S24 FE usado en esta investigación.
- Cable USB con datos.
- Windows 11.
- Android SDK Platform-Tools oficial (incluye `adb`):
  - https://developer.android.com/tools/releases/platform-tools
  - ZIP directo para Windows: https://dl.google.com/android/repository/platform-tools-latest-windows.zip

## Preparar el Samsung

1. Activar Opciones de desarrollador.
2. Activar `Bluetooth HCI snoop log`.
3. Dejar el Bluetooth encendido.
4. Para una captura de auricular individual, dejar el otro dentro del estuche y cerrar la tapa.
5. Conectar los AUT212 al teléfono y reproducir audio.
6. Ejecutar las acciones que se quieran estudiar (play/pause, siguiente/anterior, asistente, llamadas, reconexión).
7. Desbloquear el teléfono y conectarlo al PC por USB.
8. Aceptar la autorización de depuración USB.

## Preparar ADB en Windows

Abrir PowerShell dentro de la carpeta `platform-tools`:

```powershell
.\adb devices -l
```

El dispositivo debe aparecer con estado `device`. Si no:
- comprobar la autorización RSA en el teléfono;
- probar un cable USB de datos y otro puerto;
- comprobar que Depuración USB siga activa;
- reiniciar ADB si procede:

```powershell
.\adb kill-server
.\adb start-server
.\adb devices -l
```

## Generar el bugreport

```powershell
.\adb bugreport "$env:USERPROFILE\Desktop\1HoraConnect-bugreport.zip"
```

Esperar al mensaje `Bug report copied to ...`. Mantener el teléfono conectado hasta que termine.

Si se muestra `Previous sys dump or full dump is running`, no iniciar informes repetidos. Comprobar el proceso:

```powershell
.\adb shell pidof dumpstate
```

Si queda bloqueado durante mucho tiempo y no puede cancelarse desde la notificación del teléfono, se puede reiniciar el dispositivo para finalizar el dump. Después reconectar ADB y comprobar que no queda un proceso `dumpstate` activo.

## Encontrar el HCI log dentro del ZIP

El archivo encontrado en esta investigación estaba en:

`FS/data/log/bt/btsnoop_hci.log`

Para localizar los archivos Bluetooth sin extraer todo el bugreport:

```powershell
$zipPath = "$env:USERPROFILE\Desktop\1HoraConnect-bugreport.zip"
Add-Type -AssemblyName System.IO.Compression.FileSystem
$archive = [System.IO.Compression.ZipFile]::OpenRead($zipPath)
try {
    $archive.Entries |
        Where-Object { $_.FullName -match '(?i)btsnoop|btsnooz|bluetooth' } |
        Select-Object FullName, Length |
        Format-Table -AutoSize
}
finally {
    $archive.Dispose()
}
```

Para extracción selectiva, copiar únicamente `FS/data/log/bt/btsnoop_hci.log` a un directorio de análisis. No publicar el ZIP completo ni cargarlo al repositorio.

## Capturas recomendadas

Crear capturas separadas con nombres inequívocos:
- `both-connected`: ambos auriculares disponibles.
- `left-only`: derecho dentro del estuche.
- `right-only`: izquierdo dentro del estuche.
- `gesture-play-pause`: secuencia controlada de toques.
- `gesture-track-navigation`: secuencia siguiente/anterior.
- `assistant-call`: activación de asistente y estados de llamada.
- `battery-different-levels`: solo cuando exista diferencia de carga útil para estudiar cuantización.

Registrar fecha, modelo del teléfono, versión Android/One UI, estado de auriculares/estuche y acciones realizadas. No incluir MACs públicas en notas compartidas.

## Analizar de forma segura

Wireshark puede abrir el HCI snoop log para inspeccionar BR/EDR, HFP, AVRCP, AVDTP, L2CAP, ATT y GAP. Filtrar por dispositivo/tiempo y comparar eventos antes y después de cada acción.

El registro puede contener actividad de otros periféricos y dispositivos cercanos. El análisis debe centrarse en el AUT212 y las capturas saneadas no deben incluir datos ajenos.
