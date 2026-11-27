@echo off
setlocal

:: Configurar JAVA_HOME (JDK 21 de Adoptium)
set "JAVA_HOME=C:\Users\carlos\AppData\Local\Programs\Eclipse Adoptium\jdk-21.0.12.8-hotspot"
set "PATH=%JAVA_HOME%\bin;%PATH%"

:: Configurar Android SDK
set "ANDROID_HOME=C:\Users\carlos\AppData\Local\Android\Sdk"
set "ANDROID_SDK_ROOT=%ANDROID_HOME%"
set "PATH=%ANDROID_HOME%\cmdline-tools\bin;%ANDROID_HOME%\platform-tools;%PATH%"

echo ========================================
echo  Entorno configurado
echo ========================================
echo JAVA_HOME=%JAVA_HOME%
echo ANDROID_HOME=%ANDROID_HOME%
echo.

:: Aceptar licencias del SDK
echo Aceptando licencias del SDK...
"%ANDROID_HOME%\cmdline-tools\bin\sdkmanager.bat" --licenses

echo.
echo Instalando paquetes SDK...
"%ANDROID_HOME%\cmdline-tools\bin\sdkmanager.bat" "platforms;android-35"
"%ANDROID_HOME%\cmdline-tools\bin\sdkmanager.bat" "build-tools;35.0.0"
"%ANDROID_HOME%\cmdline-tools\bin\sdkmanager.bat" "platform-tools"

echo.
echo ========================================
echo  SDK listo
echo ========================================
