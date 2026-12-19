# Hoja de Ruta: "Mi Gimnasio" (App Nativa Android 100 % Offline)

## 1. Objetivo del proyecto
Crear una aplicación móvil nativa y cerrada para Android llamada **Mi Gimnasio**, basada visual y funcionalmente en el prototipo de referencia `./index.html` ubicado en esta misma carpeta, ampliada con gestión de máquinas (foto + ajustes), historial ilimitado, calendario anual offline, recordatorio de última sesión y copias de seguridad locales.

**Reglas innegociables:**
- **NO** usar WebView, HTML, Capacitor ni frameworks web. Debe ser una app Android nativa en Kotlin + Jetpack Compose compilable a `.apk`.
- **100 % Offline y privada:** Sin backend, sin cuentas, sin nube y **sin permiso `INTERNET`** en `AndroidManifest.xml`. Todos los datos, tipografías, calendario y fotos residen exclusivamente en el dispositivo.
- **Idioma y formato:** Español (España), semanas empezando en **lunes** en el calendario y formato de fechas en español.

---

## 2. Referencia visual obligatoria (`./index.html`)
Antes de escribir código, lee completamente `./index.html` y replica su sistema de diseño:
- **Paleta de colores exacta:**
  - Fondos y superficies: `mat=#16171a`, `mat2=#1f2126`, `mat3=#2a2d33`, `line=#33363c`
  - Textos: `chalk=#f2efe7`, `chalkDim=#93969d`
  - Acentos: `blue=#3b7dfa`, `blueDim=#274a94`, `green=#33c773`, `yellow=#f2b705`, `red=#ef4444`, `purple=#9b6bf2`, `teal=#17b8a6`
  - Fondo principal con sutiles gradientes radiales azul (arriba-izquierda) y amarillo (arriba-derecha).
- **Tipografía empaquetada offline:** Incluir los `.ttf` en `app/src/main/res/font/` para `Bebas Neue` (dígitos del reloj y títulos de sección) e `Inter` (Regular, Medium, SemiBold, Bold, ExtraBold) con `fontFeatureSettings = "tnum"` en números y contadores.
- **Estructura principal:**
  - **TopBar:** Título `MI GIMNASIO`, subtítulo `RELOJ & REGISTRO`, fecha actual en español y un botón discreto de ajustes (`⚙️`) para copias de seguridad offline.
  - **Bottom Navigation Bar:** Barra inferior oscura con **3 pestañas**:
    1. **Reloj**
    2. **Ejercicios**
    3. **Calendario**

---

## 3. Stack tecnológico
- **Lenguaje:** Kotlin (JDK 17)
- **UI:** Jetpack Compose + Material 3 (tema oscuro personalizado)
- **Arquitectura:** MVVM limpia (`ui/` -> `ViewModel` con `StateFlow` -> `Repository` -> `Room` + `File Storage`)
- **Base de datos local:** Room (SQLite) con KSP — **historial ilimitado** (eliminar la purga de 10 días que había en `./index.html`)
- **Fechas y calendario offline:** `java.time` (`LocalDate`, `YearMonth`, `ZoneId`, `DateTimeFormatter` en locale `es-ES`) — 100 % local sin conexión
- **Cámara y fotos:** `ActivityResultContracts.TakePicture` + `FileProvider` (cámara nativa) y `ActivityResultContracts.PickVisualMedia` (galería opcional). Procesamiento con `BitmapFactory` + `ExifInterface` y carga con **Coil** (`coil-compose`)
- **Temporizador en segundo plano:** `ForegroundService` con notificación silenciosa mientras corre la cuenta atrás + `SystemClock.elapsedRealtime()` + aviso con sonido nativo y vibración al terminar
- **Copia de seguridad offline:** Storage Access Framework (`CreateDocument` / `OpenDocument`) + `ZipOutputStream` / `ZipInputStream` + `kotlinx.serialization` (JSON) — sin necesidad de permisos de almacenamiento externo
- **Build:** Gradle Kotlin DSL (`build.gradle.kts`) con Gradle Wrapper incluido (`./gradlew assembleDebug`)

---

## 4. Modelo de datos local (Room + Fotos)

### Entidades Room
1. **`MuscleGroupEntity`** (`muscle_groups`):
   - `id: String` (PK)
   - `name: String`
   - `colorKey: String` (`blue`, `green`, `yellow`, `red`, `purple`, `teal`)

2. **`ExerciseEntity`** (`exercises`):
   - `id: String` (PK)
   - `name: String`
   - `typeId: String` (FK -> `MuscleGroupEntity.id`)
   - `machineNotes: String?` (nota opcional de ajustes de la máquina, ej.: *"Asiento 4 · Respaldo 2 · Agarre neutro"*)
   - `photoFileName: String?` (nombre de archivo local en `filesDir/machine_photos/`, o `null`)
   - `isCustom: Boolean`
   - `createdAt: Long`

3. **`WorkoutLogEntity`** (`workout_logs`):
   - `id: String` (PK)
   - `exerciseId: String?` (referencia opcional para mostrar foto/ajustes actuales y buscar última vez)
   - `exerciseName: String` (snapshot del nombre para preservar el historial si se borra o renombra el ejercicio)
   - `typeName: String` (snapshot del grupo muscular)
   - `colorKey: String`
   - `sets: Int`
   - `reps: Int`
   - `weightKg: Double?`
   - `timestamp: Long` (epoch ms)
   - `dateKey: String` (formato ISO `YYYY-MM-DD` en zona local, indexado para consultas instantáneas del calendario por mes y por día)

### Almacenamiento privado de fotos de máquinas
- Directorio: `context.filesDir/machine_photos/`
- Una foto se guarda **una sola vez por ejercicio** (nunca se duplica por día de entrenamiento).
- Flujo al capturar/elegir imagen:
  1. Captura a URI temporal segura mediante `FileProvider`.
  2. Lectura de orientación EXIF y rotación automática.
  3. Redimensionado proporcional a un máximo de **1280 px** en su lado mayor y compresión JPEG (calidad 80 %).
  4. Guardado como `<uuid>.jpg` en `machine_photos/` y borrado del archivo temporal.
- Al reemplazar la foto o eliminar un ejercicio, borrar el archivo `.jpg` anterior del disco para evitar basura residual.

---

## 5. Fases de ejecución paso a paso

> **Instrucción para Claude:** Ejecuta las fases en orden, una a la vez. Al finalizar cada fase, verifica la compilación (`./gradlew assembleDebug` y/o `./gradlew test`), resume los archivos creados/modificados y pasa a la siguiente fase (avisándome solo si hace falta una prueba física en mi dispositivo).

### Fase 0: Inicialización del proyecto Android
- Crear estructura estándar de proyecto Android (`settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts`, Gradle Wrapper, `AndroidManifest.xml`).
- Configurar `minSdk = 26`, `targetSdk = 35`, `compileSdk = 35`.
- Añadir dependencias: Jetpack Compose BOM, Material 3, Material Icons Extended, Lifecycle ViewModel Compose, Room (runtime, ktx, compiler vía KSP), Coil Compose, Coroutines, `kotlinx-serialization-json`, `androidx.exifinterface:exifinterface`.
- Configurar `FileProvider` en `AndroidManifest.xml` y `res/xml/file_paths.xml`.
- Declarar únicamente los permisos estrictamente necesarios: `CAMERA`, `VIBRATE`, `POST_NOTIFICATIONS` (Android 13+), `FOREGROUND_SERVICE` (y tipo correspondiente para temporizador). **NO** declarar `INTERNET` ni permisos de almacenamiento obsoletos.
- Incluir archivos `.ttf` de `Bebas Neue` e `Inter` en `app/src/main/res/font/`.
- **Verificación:** `./gradlew assembleDebug` compila limpiamente.

### Fase 1: Sistema de Diseño, Tema y Navegación (3 pestañas)
- Crear `ui/theme/` (`Color.kt`, `Type.kt`, `Theme.kt`) replicando las variables CSS de `./index.html`.
- Implementar el fondo oscuro con gradientes radiales.
- Crear `MainScreen` con:
  - `TopBar`: `MI GIMNASIO` + `RELOJ & REGISTRO`, fecha de hoy en español y botón de ajustes (`⚙️`) a la derecha.
  - `BottomBar` oscura con 3 pestañas: **Reloj**, **Ejercicios** y **Calendario**, con iconos vectoriales limpios y estado activo estilizado igual que `./index.html`.
- **Verificación:** Compila y permite alternar fluidamente entre las 3 vistas.

### Fase 2: Capa de Datos Offline (Room + Repositorio + `PhotoStorageManager`)
- Implementar `MuscleGroupEntity`, `ExerciseEntity`, `WorkoutLogEntity`, sus DAOs y `GymDatabase`.
- Añadir índices en `workout_logs(dateKey)` y `workout_logs(exerciseId, timestamp)` para que el calendario anual y la consulta de "Última vez" sean instantáneos incluso con miles de registros.
- Pre-poblar en el primer arranque los 7 grupos musculares y 10 ejercicios por defecto definidos en `./index.html`.
- **No purgar registros antiguos:** todo el historial permanece guardado indefinidamente.
- Implementar `nextColor()` balanceado para nuevos grupos musculares (idéntico a `./index.html`).
- Implementar `PhotoStorageManager` (URI temporal con `FileProvider`, rotación EXIF, compresión a máx. 1280 px, guardado y limpieza).
- Implementar consultas clave en el repositorio:
  - Últimos 7 días / Hoy para la vista rápida de `Ejercicios`.
  - Último registro de un ejercicio concreto (`getLastLogForExercise(exerciseId, exerciseName)`).
  - Resumen mensual para el calendario: días con entreno en un `YearMonth` con la lista de colores (`colorKey`) únicos de cada día, total de días entrenados y total de series del mes.
  - Registros completos de una fecha específica (`dateKey`).
  - Actualizar un registro existente (`updateWorkoutLog`): solo `sets`, `reps` y `weightKg`; el snapshot del ejercicio, `timestamp` y `dateKey` se conservan.
- **Verificación:** Tests unitarios para `nextColor()`, cálculo de `dateKey`, consultas de última vez y resumen mensual del calendario.

### Fase 3: Pestaña "Reloj" (Cronómetro + Cuenta Atrás en Segundo Plano)
- Selector segmentado superior (`Cronómetro` en azul / `Cuenta atrás` en amarillo).
- **Cronómetro:**
  - Anillo circular en Compose `Canvas` (barrido de 60 s).
  - Dígitos `MM:SS.d` en `Bebas Neue` con números tabulares + subtítulo (`parado`, `en marcha`, `en pausa`).
  - Botón circular Play/Pause (azul -> amarillo activo) y botón Reiniciar (`↺`).
- **Cuenta atrás:**
  - Anillo con cambio de color dinámico (`azul` > 50 %, `amarillo` <= 50 %, `rojo` <= 20 %).
  - Presets rápidos: `30s`, `60s`, `90s`, `2:00`, `3:00`.
  - Steppers personalizados: minutos (`±1`, 0–59) y segundos (`±5`, 0–59) con edición manual.
  - Al llegar a `00:00`: texto `¡tiempo!`, animación de pulso/destello rojo, pitido nativo y vibración `[200, 100, 200, 100, 200]`.
- **Segundo plano real:** Usar `SystemClock.elapsedRealtime()` y un `ForegroundService` mientras corre la cuenta atrás para mostrar el tiempo en notificación silenciosa y garantizar el aviso sonoro/vibración aunque se bloquee la pantalla.
- **Verificación:** Compila y supera tests de lógica de tiempo y formato.

### Fase 4: Ejercicios Personalizados, Cámara de Máquinas y Ajustes de Asiento
- **Formulario "+ Nuevo ejercicio":**
  - Campo de texto libre: **Nombre del ejercicio**.
  - Selector de **Tipo / grupo muscular** con opción `+ Nuevo tipo…` (despliega input de texto y asigna color automático).
  - Campo opcional: **Ajustes de la máquina** (ej. placeholder: *"p. ej. Asiento 4 · Respaldo 2 · Agarre neutro"*).
  - Bloque **Foto de la máquina:**
    - Botón **"Hacer foto con cámara"** (solicita permiso `CAMERA` en tiempo de ejecución; si el usuario lo deniega definitivamente, muestra aviso claro con botón para abrir Ajustes de la app).
    - Botón secundario **"Elegir de galería"**.
    - Vista previa de la foto seleccionada con opciones para **Cambiar** o **Quitar**.
- **Catálogo ("Gestionar lista de ejercicios"):**
  - Muestra cada ejercicio con: punto de color, miniatura de su foto (si tiene), nombre, grupo muscular y preview corta de sus ajustes de máquina.
  - Botón **Editar** (abre modal/hoja para modificar nombre, grupo, ajustes de la máquina y añadir/cambiar/eliminar foto).
  - Botón **Eliminar** (con confirmación rápida; borra el ejercicio y su foto en disco, conservando intactos los registros pasados del historial).
- **Visor de foto a pantalla completa:**
  - Componente reutilizable que al tocar cualquier miniatura abre la foto en grande sobre fondo oscuro con título del ejercicio, nota de ajustes de máquina, gesto *pinch-to-zoom* y botón cerrar.
- **Verificación:** Compila y verifica creación, edición, persistencia de foto y limpieza de archivos al borrar.

### Fase 5: Pestaña "Ejercicios" (Registro Rápido + Ficha de Máquina + "Última vez")
- **Tarjeta "Registrar serie":**
  - Selector de ejercicio agrupado por grupo muscular (con búsqueda rápida opcional si la lista crece).
  - **Banda informativa del ejercicio seleccionado** (aparece automáticamente debajo del selector cuando el ejercicio tiene foto, ajustes de máquina o historial previo):
    - Miniatura tocable de la foto de la máquina (abre visor a pantalla completa).
    - Nota de ajustes de máquina (`⚙️ Asiento 4 · Respaldo 2...`) si existe.
    - Línea de **"Última vez"**: ej. *Última vez (hace 4 días): 4×10 · 60 kg* (o *Hoy* / *Ayer* / fecha) acompañada de un botón compacto **"Copiar"** que rellena automáticamente `Series`, `Repeticiones` y `Peso kg` en el formulario.
  - Campos en 3 columnas: `Series` (defecto 1), `Repeticiones` (defecto 10), `Peso kg` (opcional, decimales permitidos).
  - Botón verde **"Añadir registro"**.
- **Sección "Entrenamiento reciente" (debajo del formulario):**
  - Muestra los registros de **Hoy y últimos 7 días** agrupados por día (mismo diseño de tarjetas con punto de color, miniatura de máquina si existe, píldoras circulares de repeticiones, peso, botón `✎` para editar y botón `✕` para borrar).
  - Pequeño enlace/botón al final: *"Ver historial completo en Calendario →"* que cambia directamente a la pestaña **Calendario**.
- **Edición de un registro:** el botón `✎` de cada tarjeta abre un diálogo con `Series`, `Repeticiones` y `Peso kg` (mismas validaciones y coma o punto decimal). Guardar actualiza la tarjeta, el total del día y el "Última vez" sin cambiar ejercicio, grupo ni fecha. Es el mismo diálogo en la pestaña **Calendario**.
- **Verificación:** Compila y permite registrar series, copiar valores de la última vez, ver ajustes/foto de máquina y eliminar registros.

### Fase 6: Pestaña "Calendario" (Historial Anual 100 % Offline)
- **Cabecera del calendario:**
  - Selector de mes y año con flechas `◀` / `▶`, título del mes y año en español (ej. *Noviembre 2026*) y botón rápido **"Hoy"** cuando no estás en el mes actual.
  - **Barra de resumen mensual:** dos tarjetas/chips compactos con *Días entrenados* y *Series totales* del mes visible.
- **Cuadrícula mensual (Lunes a Domingo):**
  - Etiquetas `L M X J V S D`.
  - Día actual marcado con borde sutil; día seleccionado resaltado en azul (`#3b7dfa`).
  - Debajo del número de cada día con entrenamiento, mostrar hasta 4 puntitos de colores correspondientes a los grupos musculares trabajados ese día (y un `+` discreto si hubo más).
- **Detalle del día seleccionado (debajo del calendario):**
  - Encabezado con la fecha seleccionada en español (ej. *Jueves, 26 de noviembre*) y total de series de ese día.
  - Lista de tarjetas de ejercicios hechos ese día (reutilizando exactamente el mismo componente de tarjeta de historial: punto de color, miniatura tocable de la máquina si existe, grupo muscular, píldoras de repeticiones, peso, botón editar y botón eliminar).
  - Estado vacío limpio si ese día no hubo entrenamiento (*"Día de descanso — Sin registros"*).
- **Datos al día:** al volver a la pestaña se recarga el resumen del mes y el detalle del día, para reflejar registros añadidos, editados o borrados desde **Ejercicios**.
- **Verificación:** Navegar entre meses/años en modo avión, comprobar días con puntos de color y detalle exacto por fecha, y editar un registro desde el detalle del día.

### Fase 7: Copia de Seguridad Offline (`.zip`), Pulido UX y APK Final
- **Diálogo/Hoja de Ajustes (`⚙️` en TopBar):**
  - **Exportar copia de seguridad (.zip):** Usa `ActivityResultContracts.CreateDocument("application/zip")` con nombre sugerido `mi-gimnasio-backup-YYYY-MM-DD.zip`. Empaqueta `backup.json` (versión de esquema, grupos musculares, ejercicios con sus notas y nombres de foto, y todo el historial) + carpeta `machine_photos/` con todas las imágenes. Muestra confirmación de éxito.
  - **Importar copia de seguridad (.zip):** Usa `ActivityResultContracts.OpenDocument` para seleccionar un `.zip`. Valida que contiene un `backup.json` válido, pide confirmación al usuario advirtiendo que reemplazará los datos actuales, restaura la base de datos en una transacción atómica y copia las fotos a `filesDir/machine_photos/` (limpiando fotos huérfanas previas).
  - Mostrar brevemente el almacenamiento local ocupado (ej.: *Base de datos + X fotos · Y MB*).
- **Pulido final:**
  - Icono adaptativo de la app (`ic_launcher`) con estética oscura y acento azul/verde.
  - Revisar rotación de pantalla (el formulario de ejercicio, la foto en curso y los diálogos de edición deben sobrevivir al giro), validación de inputs vacíos/decimales con coma o punto (`,`), permisos denegados y rendimiento de listas.
  - Crear `README.md` breve explicando cómo compilar el APK (`./gradlew assembleDebug` y release) e instalarlo en un móvil Android.
- **Verificación final:** `./gradlew test` y `./gradlew assembleDebug` pasan sin errores generando `app/build/outputs/apk/debug/app-debug.apk`.

---

## 6. Reglas de trabajo para Claude
1. Lee `./index.html` por completo antes de empezar la Fase 0.
2. Mantén la arquitectura limpia y modular por paquetes (`data/local/`, `data/storage/`, `data/backup/`, `data/repository/`, `service/`, `ui/theme/`, `ui/clock/`, `ui/exercises/`, `ui/calendar/`, `ui/settings/`, `ui/components/`).
3. No uses APIs deprecadas ni permisos innecesarios (cero `INTERNET`, cero `READ/WRITE_EXTERNAL_STORAGE`).
4. Acepta tanto punto (`.`) como coma (`,`) en el campo de peso en kg para comodidad con teclados en español.
5. Tras cada fase, verifica la compilación, resume lo implementado y dime si requiere alguna acción manual por mi parte.