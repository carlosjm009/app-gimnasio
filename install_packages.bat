@echo off
setlocal
set "JAVA_HOME=C:\Users\carlos\AppData\Local\Programs\Eclipse Adoptium\jdk-21.0.12.8-hotspot"
set "PATH=%JAVA_HOME%\bin;%PATH%"
set "ANDROID_HOME=C:\Users\carlos\AppData\Local\Android\Sdk"
set "PATH=%ANDROID_HOME%\cmdline-tools\latest\bin;%PATH%"

echo Instalando platforms;android-35...
"%ANDROID_HOME%\cmdline-tools\latest\bin\sdkmanager.bat" "platforms;android-35"

echo Instalando build-tools;35.0.0...
"%ANDROID_HOME%\cmdline-tools\latest\bin\sdkmanager.bat" "build-tools;35.0.0"

echo Instalando platform-tools...
"%ANDROID_HOME%\cmdline-tools\latest\bin\sdkmanager.bat" "platform-tools"

echo Listo.
