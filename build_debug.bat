@echo off
setlocal

set "JAVA_HOME=C:\Users\carlos\AppData\Local\Programs\Eclipse Adoptium\jdk-21.0.12.8-hotspot"
set "PATH=%JAVA_HOME%\bin;%PATH%"
set "ANDROID_HOME=C:\Users\carlos\AppData\Local\Android\Sdk"
set "PATH=%ANDROID_HOME%\platform-tools;%PATH%"

echo ========================================
echo  Construyendo Mi Gimnasio - Fase 0
echo ========================================
echo JAVA_HOME=%JAVA_HOME%
echo ANDROID_HOME=%ANDROID_HOME%
echo.

cd /d "D:\carlos\programar\app_gimnasio"
call gradlew.bat assembleDebug

if %ERRORLEVEL% equ 0 (
    echo.
    echo ========================================
    echo  BUILD EXITOSO - Fase 0 completada
    echo ========================================
) else (
    echo.
    echo ========================================
    echo  BUILD FALLO
    echo ========================================
    exit /b %ERRORLEVEL%
)
