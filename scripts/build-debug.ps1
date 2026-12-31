$ErrorActionPreference = "Stop"

$gradleVersion = "8.9"
$toolsRoot = Join-Path $env:LOCALAPPDATA "1HoraConnect\tools"
$gradleHome = Join-Path $toolsRoot "gradle-$gradleVersion"
$gradleZip = Join-Path $toolsRoot "gradle-$gradleVersion-bin.zip"

if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    throw "No se encontró Java. Instala JDK 17 o configura el JBR de Android Studio en PATH."
}

$sdkRoot = $env:ANDROID_HOME
if ([string]::IsNullOrWhiteSpace($sdkRoot)) { $sdkRoot = $env:ANDROID_SDK_ROOT }
if ([string]::IsNullOrWhiteSpace($sdkRoot)) {
    $defaultSdk = Join-Path $env:LOCALAPPDATA "Android\Sdk"
    if (Test-Path $defaultSdk) { $sdkRoot = $defaultSdk }
}
if ([string]::IsNullOrWhiteSpace($sdkRoot) -or
    -not (Test-Path (Join-Path $sdkRoot "platforms\android-35\android.jar"))) {
    throw "No se encontró Android SDK Platform 35. Instálalo desde Android Studio > SDK Manager y define ANDROID_HOME."
}

$env:ANDROID_HOME = $sdkRoot
$env:ANDROID_SDK_ROOT = $sdkRoot

New-Item -ItemType Directory -Force -Path $toolsRoot | Out-Null
if (-not (Test-Path (Join-Path $gradleHome "bin\gradle.bat"))) {
    if (-not (Test-Path $gradleZip)) {
        Write-Host "Descargando Gradle $gradleVersion..."
        Invoke-WebRequest -Uri "https://services.gradle.org/distributions/gradle-$gradleVersion-bin.zip" -OutFile $gradleZip
    }
    Write-Host "Extrayendo Gradle..."
    Expand-Archive -LiteralPath $gradleZip -DestinationPath $toolsRoot -Force
}

$gradle = Join-Path $gradleHome "bin\gradle.bat"
Write-Host "Compilando APK debug y ejecutando pruebas unitarias..."
& $gradle --no-daemon assembleDebug testDebugUnitTest
if ($LASTEXITCODE -ne 0) {
    throw "Gradle terminó con código $LASTEXITCODE."
}

Write-Host ""
Write-Host "APK generado:"
Write-Host (Join-Path $PSScriptRoot "..\app\build\outputs\apk\debug\app-debug.apk")
