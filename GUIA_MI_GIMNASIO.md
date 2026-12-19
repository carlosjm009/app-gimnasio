# Guía de Mi Gimnasio

## 1. Qué es la aplicación

Mi Gimnasio es una aplicación nativa para Android escrita en Kotlin y Jetpack Compose. Sirve para cronometrar descansos, guardar ejercicios y entrenamientos, consultar el historial en un calendario y hacer copias de seguridad locales.

La aplicación está diseñada para funcionar sin conexión:

- No necesita cuenta, servidor, nube ni conexión a Internet.
- Los datos se guardan en una base de datos Room en el almacenamiento privado de la aplicación.
- Las fotos de las máquinas también se guardan localmente.
- Las copias se exportan o importan como archivos ZIP mediante el selector de documentos de Android.
- El manifiesto no declara el permiso `INTERNET` ni permisos de almacenamiento externo antiguos.

La referencia visual original está en [index.html](./index.html) y los requisitos detallados del proyecto, en [ROADMAP.md](./ROADMAP.md).

## 2. Qué se implementó en las fases

### Fase 0 — Base Android

- Proyecto Android con Gradle, Kotlin, Jetpack Compose y Material 3.
- `minSdk 26`, `compileSdk 35` y `targetSdk 35`.
- JDK 17 como destino de compilación.
- Manifiesto, tema, icono, `FileProvider` para capturas de cámara y permisos necesarios.

### Fase 1 — Diseño y navegación

- Tema oscuro basado en la paleta del prototipo.
- Cabecera con el nombre de la aplicación y la fecha.
- Navegación inferior entre **Reloj**, **Ejercicios** y **Calendario**.
- Tipografías incluidas en los recursos de la aplicación para funcionar sin descargarlas.

### Fase 2 — Persistencia local

- Base de datos Room para grupos musculares, ejercicios y registros de entrenamiento.
- Datos iniciales: siete grupos musculares y diez ejercicios.
- Consultas de historial reciente, última sesión por ejercicio y resúmenes mensuales.
- Sin purga automática: el historial se conserva hasta que el usuario borre registros o desinstale la aplicación.
- Almacenamiento privado de fotos de máquinas; las imágenes se reorientan según EXIF, se reducen y se comprimen al guardarse.

### Fase 3 — Reloj

- Cronómetro con iniciar, pausar y reiniciar.
- Cuenta atrás con tiempos preestablecidos y controles para minutos y segundos.
- El color del indicador cambia a medida que queda menos tiempo.
- Durante la cuenta atrás se usa un servicio en primer plano con notificación. Al terminar, la aplicación emite un aviso sonoro y vibración.
- En Android 13 o posterior, Android puede solicitar permiso para mostrar notificaciones.

### Fase 4 — Catálogo y máquinas

- Crear, editar y eliminar ejercicios y grupos musculares.
- Guardar notas de ajustes de máquina y asociar una foto tomada con la cámara o elegida de la galería.
- Vista ampliada de las fotos desde la aplicación.
- Al eliminar un ejercicio se elimina su foto, pero los registros anteriores conservan el nombre y los datos del ejercicio.

### Fase 5 — Registro de entrenamientos

- Añadir registros con ejercicio, series, repeticiones y peso opcional.
- Consultar la última sesión del ejercicio seleccionado y copiar sus valores al formulario.
- Ver el entrenamiento reciente, editar un registro (series, repeticiones y peso) con el icono del lápiz y eliminar registros concretos.
- Acceder al calendario desde la pantalla de ejercicios.

### Fase 6 — Calendario

- Calendario mensual con semanas de lunes a domingo y etiquetas en español.
- Indicadores de los grupos musculares entrenados en cada día.
- Resumen mensual de días entrenados y series.
- Selección de una fecha para revisar, editar o borrar sus registros.
- Navegación entre meses sin conexión.

### Fase 7 — Copias y acabado

- Exportar una copia ZIP con `backup.json`, los ejercicios, los grupos, todo el historial y las fotos asociadas.
- Importar una copia compatible después de confirmar que se reemplazarán los datos actuales.
- Mostrar el espacio local ocupado por la base de datos y las fotos.
- Icono adaptativo y [README.md](./README.md) con instrucciones breves de compilación.

### Mejoras posteriores a las fases

Tras una auditoría del código frente a [ROADMAP.md](./ROADMAP.md) y [index.html](./index.html) se añadió lo siguiente:

- **Editar registros:** diálogo compartido por **Ejercicios** y **Calendario** para corregir series, repeticiones y peso sin borrar y volver a crear el registro. Valida los mismos rangos que el formulario de alta y acepta coma o punto.
- **Calendario siempre al día:** al volver a la pestaña se recargan el resumen mensual y el detalle del día, de modo que los registros añadidos, editados o borrados en **Ejercicios** se ven al instante.
- **Rotación de pantalla:** el formulario de ejercicio (incluida la foto elegida o la captura de cámara en curso) y los diálogos de edición sobreviven a un giro del móvil.
- **"Última vez" correcto:** se actualiza también al editar o borrar un registro.
- **Pesos legibles:** se muestran como `60 kg` o `62,5 kg` en lugar de `60.0 kg`, y Copiar rellena el campo con el mismo formato.
- **Tipografía fiel al diseño:** los títulos de sección usan Bebas Neue y los dígitos del reloj tienen cifras tabulares.
- **Ajustes:** el diálogo ya no queda dentro de la transición entre pestañas.

### Correcciones del 19 de diciembre de 2026 (pruebas en emulador)

Surgieron al probar la aplicación por primera vez en un emulador:

- **Compilación:** el Gradle Wrapper apuntaba a Gradle 9.7.1, incompatible con Android Gradle Plugin 8.6.1 y Kotlin 1.9.22; se volvió a **Gradle 8.7**. Además, `ClockScreen.kt` pasaba `fontFeatureSettings` directamente a `Text`, que no admite ese parámetro; ahora se pasa con `style = TextStyle(fontFeatureSettings = "tnum")` en los dígitos del cronómetro y de la cuenta atrás.
- **Fotos de máquinas:** `PhotoStorageManager.decodeScaledBitmap` interpretaba como error el valor vacío que devuelve `decodeStream` al leer solo las dimensiones (`inJustDecodeBounds`), así que no se podía guardar ninguna foto, ni de cámara ni de galería. Corregido.
- **Guardar un ejercicio:** la captura temporal de la cámara ya no se borra hasta que el guardado termina bien (antes, tras un fallo, el reintento daba `ENOENT`); la foto se procesa antes de crear un grupo muscular nuevo, para no dejar grupos huérfanos; un doble toque en **Guardar** ya no guarda dos veces; y los errores se muestran dentro del diálogo.
- **Reloj:** el campo de segundos es más ancho y deja ver dos cifras; la pantalla tiene scroll (con el móvil en horizontal el botón de iniciar quedaba fuera); el aviso de fin dura unos 5 segundos (10 pitidos, uno cada 0,5 s, con vibración a juego); y **tocar la pantalla silencia el aviso** (corta sonido y vibración, detiene la animación y devuelve el reloj al tiempo elegido). Empezar otra cuenta atrás mientras suena también corta el aviso anterior.

## 3. Cómo utilizar la aplicación

### Reloj

1. Abre la pestaña **Reloj**.
2. Elige **Cronómetro** o **Cuenta atrás**.
3. En el cronómetro, toca iniciar/pausar y usa reiniciar para volver a cero.
4. En la cuenta atrás, elige un tiempo preestablecido o ajusta minutos y segundos.
5. Inicia la cuenta atrás. Si Android lo solicita, permite las notificaciones para que el temporizador pueda mostrarse en segundo plano. Si las deniegas, la aplicación funciona igual y muestra un aviso de que el temporizador puede no verse en segundo plano.
6. Al terminar suena un aviso de unos 5 segundos con vibración y la pantalla late. Toca cualquier zona libre de la pantalla del Reloj (o los botones de reiniciar o iniciar) para silenciarlo. Tocar la barra superior o las pestañas no lo silencia; en ese caso termina solo.

Los fabricantes de móviles pueden limitar los servicios en segundo plano mediante sus ajustes de batería. Conviene verificar el comportamiento en el dispositivo donde se vaya a usar.

### Ejercicios y registros

1. Abre **Ejercicios** y selecciona un ejercicio.
2. Para gestionar el catálogo, crea o edita ejercicios y grupos musculares; opcionalmente añade ajustes de máquina y una foto.
3. Rellena series, repeticiones y, si corresponde, peso.
4. Toca **Añadir registro**. La sesión aparecerá en el historial reciente y en el calendario.
5. Si existe un registro anterior del ejercicio, puedes copiar sus valores como punto de partida.
6. Para corregir un registro, toca el icono del lápiz de su tarjeta, cambia series, repeticiones o peso y pulsa **Guardar**. El ejercicio, su grupo muscular y la fecha no cambian; si te equivocaste de ejercicio, elimina el registro y créalo de nuevo.

### Calendario

1. Abre **Calendario**.
2. Usa las flechas para cambiar de mes; toca **Hoy** para volver al mes actual.
3. Selecciona un día para consultar sus registros.
4. Desde el detalle puedes abrir la foto asociada a un ejercicio, editar un registro con el lápiz o borrarlo.

### Copias de seguridad

1. Abre los ajustes desde el botón de la cabecera.
2. Elige **Exportar copia de seguridad (.zip)** y selecciona dónde guardar el archivo.
3. Para restaurar, elige **Importar copia de seguridad (.zip)** y selecciona el archivo guardado.
4. Confirma la sustitución cuando la aplicación lo advierta.

**Importante:** importar reemplaza los grupos, ejercicios, fotos e historial actuales. Exporta una copia antes de restaurar si quieres conservar el estado actual. Mantén el ZIP en un lugar seguro; la aplicación no lo sube automáticamente a ningún servicio.

El importador valida el formato y limita el tamaño descomprimido a 300 MB y `backup.json` a 20 MB. Las copias muy grandes podrían no importarse.

## 4. Cómo funciona por dentro

La organización principal del código es:

- `app/src/main/java/com/migimnasio/ui/`: pantallas, componentes y ViewModels.
- `app/src/main/java/com/migimnasio/data/local/`: entidades, DAOs y base de datos Room.
- `app/src/main/java/com/migimnasio/data/repository/`: operaciones de datos y consultas para historial y calendario.
- `app/src/main/java/com/migimnasio/data/storage/`: procesamiento y almacenamiento local de fotos.
- `app/src/main/java/com/migimnasio/data/backup/`: exportación, validación e importación de ZIP.
- `app/src/main/java/com/migimnasio/service/`: servicio en primer plano del temporizador.
- `app/src/main/res/`: icono, temas, textos y recursos visuales.
- `app/src/test/`: pruebas unitarias de lógica del repositorio, formato del temporizador, cuadrícula del calendario y validación del formulario de registros.

El flujo de datos habitual es: **pantalla Compose → ViewModel → repositorio → DAO/Room**. Room persiste los registros en SQLite; las fotos se guardan como archivos privados y la base de datos conserva sus nombres de archivo. El calendario calcula sus resúmenes a partir de las fechas y registros locales.

Editar un registro (`GymRepository.updateWorkoutLog` → `WorkoutLogDao.update`) solo modifica `sets`, `reps` y `weightKg`; conserva el nombre y el grupo del ejercicio (snapshot), el `timestamp` y el `dateKey`, así que el registro permanece en su día del calendario. El diálogo `EditLogDialog` y la validación `parseLogInput` viven en `ui/components/` y los usan las dos pantallas. El formato de copia de seguridad no cambia.

## 5. Compilar e instalar

### Requisitos

- JDK 17 o posterior (el proyecto compila con destino JVM 17).
- Android SDK Platform 35.
- Gradle Wrapper incluido en el repositorio (Gradle 8.7; no lo actualices a Gradle 9 sin subir antes el plugin de Android y Kotlin).
- Para instalar con ADB: `platform-tools` y un dispositivo conectado con depuración USB autorizada.

En Windows PowerShell, desde la raíz del proyecto:

```powershell
.\gradlew.bat test
.\gradlew.bat assembleDebug
```

El APK de depuración se genera en:

```text
app\build\outputs\apk\debug\app-debug.apk
```

Para instalarlo con un dispositivo conectado:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

La variante **debug** es para desarrollo y pruebas. Para distribuir una versión release, hay que configurar y proteger una clave de firma propia; no se debe incluir una clave privada en el repositorio.

### Probar en un emulador (Windows)

Se usó un emulador `gym35`: Pixel 7, Android 15 (API 35, imágenes Google APIs, x86_64). Requiere virtualización activada en la BIOS y la función de Windows "Plataforma del hipervisor de Windows" (`emulator -accel-check` debe indicar que la aceleración está disponible).

```powershell
$env:JAVA_HOME    = "C:\Users\carlos\AppData\Local\Programs\Eclipse Adoptium\jdk-21.0.12.8-hotspot"
$env:ANDROID_HOME = "C:\Users\carlos\AppData\Local\Android\Sdk"
$env:Path = "$env:JAVA_HOME\bin;$env:ANDROID_HOME\cmdline-tools\latest\bin;$env:ANDROID_HOME\platform-tools;$env:ANDROID_HOME\emulator;$env:Path"

# Una sola vez: imagen del sistema y creación del emulador
sdkmanager.bat "system-images;android-35;google_apis;x86_64"
"no" | avdmanager.bat create avd -n gym35 -k "system-images;android-35;google_apis;x86_64" -d pixel_7

# Cada vez: arrancar, esperar a que termine de iniciar, instalar y abrir
Start-Process "$env:ANDROID_HOME\emulator\emulator.exe" -ArgumentList "-avd","gym35"
adb wait-for-device
do { Start-Sleep 3; $boot = (adb shell getprop sys.boot_completed 2>$null).Trim() } until ($boot -eq "1")
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.migimnasio/.ui.MainActivity
```

Notas: el primer arranque tarda unos 3 minutos. El aviso "SDK XML versions up to 3" es inofensivo. Si `gradlew` falla, el APK anterior sigue en `app\build\outputs\apk\debug\`, y `adb install` instalará esa versión vieja aunque la compilación haya fallado: comprueba la fecha del APK. Para ver los errores internos mientras pruebas: `adb logcat | findstr migimnasio`.

Truco para probar fotos: en el emulador, la cámara virtual está en *Extended controls > Camera*, y las imágenes de galería se añaden arrastrándolas sobre la ventana del emulador. Para inspeccionar una copia de seguridad: `adb pull /sdcard/Download/<archivo>.zip` y abrirla en Windows (contiene `backup.json` y `machine_photos/`).

## 6. Estado de verificación y pruebas pendientes

- Verificado con JDK 21, Android SDK Platform 35 y Gradle Wrapper 8.7.
- Las correcciones posteriores a la auditoría (calendario, rotación, formato de peso y tipografía) compilaron correctamente según la comprobación del propietario del proyecto.
- La edición de registros y su test `LogInputTest` se añadieron después: ejecuta `.\gradlew.bat test assembleDebug` para confirmar la compilación y los tests nuevos antes de darlos por verificados.
- `.\gradlew.bat --no-daemon testDebugUnitTest assembleDebug` terminó con `BUILD SUCCESSFUL`.
- Pasaron los **7 tests unitarios** distribuidos en tres informes; hubo 0 fallos, 0 errores y 0 tests omitidos.
- Se generó [el APK debug](./app/build/outputs/apk/debug/app-debug.apk) en `app\build\outputs\apk\debug\app-debug.apk`.
- El 19 de diciembre de 2026 se compiló con `.\gradlew.bat test assembleDebug` (`BUILD SUCCESSFUL`) y se probó en un emulador Android 15 (ver abajo). Sigue pendiente probarla en un móvil físico.

**Verificado en emulador (19 de diciembre de 2026):**

- Cronómetro y cuenta atrás, con el campo de segundos legible, el aviso de fin y su silenciado al tocar la pantalla.
- Cuenta atrás con el permiso de notificaciones denegado: la aplicación funciona y muestra el aviso.
- Crear ejercicios con foto, tanto de cámara como de galería, y ver la miniatura en el catálogo.
- Registrar series, copiar la última vez, editar y borrar registros.
- Calendario: puntos de color, resumen mensual y detalle por día.
- Copia de seguridad completa: se exportó, se inspeccionó el ZIP (`backup.json` y las fotos, todas las referenciadas presentes), se borró un ejercicio con foto y se importó la copia recuperando ejercicio, foto y registros.
- Funcionamiento en modo avión.
- Rotación de pantalla, incluido deslizar el Reloj en horizontal.

**Limitaciones conocidas:**

- No existen tests de interfaz ni un test que cubra el guardado de fotos: los tests unitarios actuales no detectaron el fallo de las fotos corregido arriba.
- El APK release no está firmado; solo se ha probado el APK debug.
- Los datos del emulador de pruebas pueden contener grupos musculares duplicados, restos de los intentos de crear ejercicios que fallaban antes de la corrección. Son datos de prueba, no un fallo actual.
- La carpeta `copia_sin_comentarios/` es una copia antigua del código y no incluye los cambios de este día; la fuente de verdad es `app/src/`.

Comprobaciones pendientes en un móvil real (el emulador no reproduce el hardware ni el ahorro de batería de cada fabricante; la prueba 3 es la que más importa):

1. Crear y editar un ejercicio; tomar una foto y elegir otra desde la galería.
2. Registrar un entrenamiento, comprobar que aparece en recientes y calendario, y probar **Copiar**.
3. Iniciar una cuenta atrás, apagar/bloquear la pantalla y verificar notificación, sonido y vibración.
4. Exportar una copia, importar ese ZIP y confirmar que se recuperan ejercicios, fotos e historial.
5. Probar los casos de permisos denegados y el funcionamiento en modo avión.
6. Editar un registro desde **Ejercicios** y desde **Calendario** y comprobar que cambian la tarjeta, el total de series del día y el resumen mensual.
7. Girar el móvil con el formulario de ejercicio abierto y comprobar que conserva lo escrito y la foto.
