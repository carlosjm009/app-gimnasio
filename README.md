# Mi Gimnasio

Aplicación nativa Android en Kotlin y Jetpack Compose. Los datos, las imágenes y las copias de seguridad permanecen en el dispositivo; la app no necesita conexión a Internet.

## Funciones

- **Reloj:** cronómetro y cuenta atrás con aviso sonoro y vibración, también con la pantalla bloqueada.
- **Ejercicios:** catálogo propio con foto de la máquina y notas de ajustes, y registro rápido de series con "Última vez" y botón Copiar.
- **Registros editables:** cada registro se puede corregir (series, repeticiones y peso) con el icono del lápiz, o eliminar.
- **Calendario:** historial ilimitado por meses, con resumen mensual y detalle de cada día.
- **Copias de seguridad:** exportación e importación en `.zip` sin salir del dispositivo.

## Compilar

Requisitos: JDK 17 o posterior y Android SDK Platform 35. El proyecto usa Gradle 8.7 mediante el Gradle Wrapper; no lo actualices a Gradle 9 sin subir antes el plugin de Android y Kotlin.

```powershell
.\gradlew.bat test
.\gradlew.bat assembleDebug
```

El APK de depuración se genera en `app/build/outputs/apk/debug/app-debug.apk`.

Para generar un APK de release:

```powershell
.\gradlew.bat assembleRelease
```

El APK release requiere configuración de firma para instalarlo fuera de un entorno de desarrollo. Para instalar el APK debug con un dispositivo conectado y `adb` disponible:

```powershell
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Para probar la aplicación sin móvil, la guía explica cómo crear un emulador Android en Windows. Si `gradlew` falla, `adb install` instalará el APK anterior que haya en `app/build/outputs/apk/debug/`, así que comprueba siempre la fecha del APK.

Para una explicación de las funciones, el uso, el emulador y las verificaciones pendientes, consulta [GUIA_MI_GIMNASIO.md](./GUIA_MI_GIMNASIO.md).

## Licencia

El código original de este proyecto se distribuye bajo la licencia MIT (consulta [LICENSE](./LICENSE)). Las fuentes Bebas Neue y las variantes de Inter incluidas en la aplicación son software independiente bajo SIL Open Font License 1.1; sus avisos y el texto de la licencia se incluyen en `app/src/main/assets/licenses/FONTS-OFL.txt`.
