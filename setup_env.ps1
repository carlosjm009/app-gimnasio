# Script de configuración del entorno para "Mi Gimnasio"
# Ejecutar en PowerShell como: powershell -ExecutionPolicy Bypass -File setup_env.ps1

$ErrorActionPreference = "Stop"

# --- Rutas ---
$PROJECT_DIR = "D:\carlos\programar\app_gimnasio"
$JAVA_HOME_DIR = "C:\Users\carlos\AppData\Local\Programs\Eclipse Adoptium\jdk-21.0.12.8-hotspot"
$ANDROID_HOME_DIR = "C:\Users\carlos\AppData\Local\Android\Sdk"
$CMDLINE_TOOLS_ZIP = "$env:TEMP\cmdline-tools.zip"
$CMDLINE_TOOLS_URL = "https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip"

Write-Host "=== Configuración de entorno para Mi Gimnasio ===" -ForegroundColor Cyan

# --- 1. JAVA_HOME ---
Write-Host "`n[1/5] Configurando JAVA_HOME..." -ForegroundColor Yellow
if (-not (Test-Path $JAVA_HOME_DIR)) {
    Write-Error "No se encontró JDK en $JAVA_HOME_DIR. Instala JDK 17 o superior."
    exit 1
}
[Environment]::SetEnvironmentVariable("JAVA_HOME", $JAVA_HOME_DIR, "User")
$env:JAVA_HOME = $JAVA_HOME_DIR
$env:Path = "$JAVA_HOME_DIR\bin;" + $env:Path
Write-Host "JAVA_HOME = $JAVA_HOME_DIR" -ForegroundColor Green

# --- 2. Descargar Android SDK Command Line Tools ---
Write-Host "`n[2/5] Descargando Android SDK Command Line Tools..." -ForegroundColor Yellow
if (-not (Test-Path $ANDROID_HOME_DIR)) {
    New-Item -ItemType Directory -Path $ANDROID_HOME_DIR -Force | Out-Null
}
Invoke-WebRequest -Uri $CMDLINE_TOOLS_URL -OutFile $CMDLINE_TOOLS_ZIP
Write-Host "Descargado en $CMDLINE_TOOLS_ZIP" -ForegroundColor Green

# --- 3. Extraer command line tools ---
Write-Host "`n[3/5] Extrayendo command line tools..." -ForegroundColor Yellow
Expand-Archive -Path $CMDLINE_TOOLS_ZIP -DestinationPath "$ANDROID_HOME_DIR\cmdline-tools" -Force
# El ZIP contiene una carpeta 'cmdline-tools' dentro; necesitamos la estructura cmdline-tools/bin
$innerDir = Get-ChildItem -Path "$ANDROID_HOME_DIR\cmdline-tools" -Directory | Select-Object -First 1
if (Test-Path "$innerDir\bin") {
    # Mover contenido un nivel arriba si es necesario
    $innerDirName = $innerDir.Name
    if ($innerDirName -ne "cmdline-tools") {
        Move-Item -Path "$innerDir\*" -Destination "$ANDROID_HOME_DIR\cmdline-tools\" -Force
        Remove-Item -Path $innerDir -Recurse -Force
    }
}
Write-Host "Command line tools instalados en $ANDROID_HOME_DIR\cmdline-tools" -ForegroundColor Green

# --- 4. Variables de entorno Android ---
Write-Host "`n[4/5] Configurando variables de entorno Android..." -ForegroundColor Yellow
[Environment]::SetEnvironmentVariable("ANDROID_HOME", $ANDROID_HOME_DIR, "User")
[Environment]::SetEnvironmentVariable("ANDROID_SDK_ROOT", $ANDROID_HOME_DIR, "User")
$env:ANDROID_HOME = $ANDROID_HOME_DIR
$env:ANDROID_SDK_ROOT = $ANDROID_HOME_DIR
$env:Path = "$ANDROID_HOME_DIR\cmdline-tools\bin;$ANDROID_HOME_DIR\platform-tools;" + $env:Path
Write-Host "ANDROID_HOME = $ANDROID_HOME_DIR" -ForegroundColor Green

# --- 5. Aceptar licencias e instalar paquetes SDK ---
Write-Host "`n[5/5] Aceptando licencias e instalando paquetes SDK (platform-35, build-tools, etc.)..." -ForegroundColor Yellow
$sdkmanager = "$ANDROID_HOME_DIR\cmdline-tools\bin\sdkmanager.bat"

# Aceptar todas las licencias
& $sdkmanager --licenses | Out-Null
Write-Host "Licencias aceptadas." -ForegroundColor Green

# Instalar paquetes necesarios para compileSdk 35
$packages = @(
    "platforms;android-35",
    "build-tools;35.0.0",
    "platform-tools",
    "emulator"
)
foreach ($pkg in $packages) {
    Write-Host "Instalando $pkg..." -ForegroundColor Cyan
    & $sdkmanager "$pkg"
}

Write-Host "`n=== Entorno configurado correctamente ===" -ForegroundColor Green
Write-Host "Ahora ejecuta: ./gradlew assembleDebug" -ForegroundColor Cyan
