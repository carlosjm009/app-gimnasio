package com.migimnasio.ui.exercises

import android.Manifest
import android.content.Intent
import android.database.sqlite.SQLiteException
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.migimnasio.data.local.ExerciseEntity
import com.migimnasio.data.local.MuscleGroupEntity
import com.migimnasio.ui.components.EditLogDialog
import com.migimnasio.ui.components.PhotoViewer
import com.migimnasio.ui.components.WorkoutLogCard
import com.migimnasio.ui.theme.Blue
import com.migimnasio.ui.theme.Chalk
import com.migimnasio.ui.theme.ChalkDim
import com.migimnasio.ui.theme.Green
import com.migimnasio.ui.theme.Mat2
import com.migimnasio.ui.theme.Mat3
import com.migimnasio.ui.theme.Purple
import com.migimnasio.ui.theme.SectionTitle
import com.migimnasio.ui.theme.Red
import com.migimnasio.ui.theme.Teal
import com.migimnasio.ui.theme.Yellow
import com.migimnasio.data.local.WorkoutLogEntity
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Pantalla principal de ejercicios: formulario de registro, historial reciente y catálogo.
// Compose: los campos guardan su texto en estados; al escribir, `onValueChange` actualiza el
// estado y la interfaz se redibuja.
@Composable
fun ExercisesScreen(
    onNavigateToCalendar: () -> Unit = {},
    exercisesViewModel: ExercisesViewModel = viewModel()
) {
    val state by exercisesViewModel.state.collectAsStateWithLifecycle()
    // Permite lanzar corrutinas desde eventos como un clic (para llamar a funciones suspend).
    val scope = rememberCoroutineScope()
    var editorTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var creatingExercise by rememberSaveable { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<ExerciseEntity?>(null) }
    var viewerTarget by remember { mutableStateOf<ExerciseEntity?>(null) }
    var screenError by remember { mutableStateOf<String?>(null) }
    var editorError by remember { mutableStateOf<String?>(null) }
    var savingExercise by remember { mutableStateOf(false) }
    var selectedExerciseId by rememberSaveable { mutableStateOf<String?>(null) }
    var setCount by rememberSaveable { mutableStateOf("1") }
    var repCount by rememberSaveable { mutableStateOf("10") }
    var weight by rememberSaveable { mutableStateOf("") }
    var selectedLogPhoto by remember { mutableStateOf<ExerciseEntity?>(null) }
    var lastLog by remember { mutableStateOf<WorkoutLogEntity?>(null) }
    var editLogId by rememberSaveable { mutableStateOf<String?>(null) }
    val editorTarget = state.exercises.firstOrNull { it.id == editorTargetId }
    val editLogTarget = state.recentLogs.firstOrNull { it.id == editLogId }
    val selectedExercise = state.exercises.firstOrNull { it.id == selectedExerciseId }
    val selectedGroup = state.groups.firstOrNull { it.id == selectedExercise?.typeId }

    // Si el ejercicio seleccionado ya no existe, selecciona el primero.
    LaunchedEffect(state.exercises) {
        if (state.exercises.none { it.id == selectedExerciseId }) {
            selectedExerciseId = state.exercises.firstOrNull()?.id
        }
    }
    LaunchedEffect(selectedExercise?.id, selectedExercise?.name) {
        lastLog = selectedExercise?.let { exercisesViewModel.getLastLogForExercise(it) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp)
    ) {
        Text(
            "REGISTRAR SERIE",
            style = SectionTitle,
            modifier = Modifier.padding(top = 8.dp, bottom = 10.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Mat2),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("EJERCICIO", color = ChalkDim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                ExercisePicker(
                    exercises = state.exercises,
                    groups = state.groups,
                    selectedExercise = selectedExercise,
                    onSelect = { selectedExerciseId = it.id }
                )
                // La ficha del ejercicio solo aparece si hay algo que enseñar: foto, notas
                // o un registro anterior.
                if (selectedExercise != null && selectedGroup != null &&
                    (selectedExercise.photoFileName != null ||
                        !selectedExercise.machineNotes.isNullOrBlank() ||
                        lastLog != null)
                ) {
                    SelectedExerciseInfo(
                        exercise = selectedExercise,
                        lastLog = lastLog,
                        photo = exercisesViewModel.photoFile(selectedExercise.photoFileName),
                        onPhoto = { selectedLogPhoto = selectedExercise },
                        onCopy = {
                            lastLog?.let { log ->
                                setCount = log.sets.toString()
                                repCount = log.reps.toString()
                                weight = log.weightKg?.let { formatWeight(it) }.orEmpty()
                            }
                        }
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NumericEntry(
                        label = "Series",
                        value = setCount,
                        modifier = Modifier.weight(1f),
                        keyboardType = KeyboardType.Number
                    ) { setCount = it.filter(Char::isDigit).take(2) }
                    NumericEntry(
                        label = "Repeticiones",
                        value = repCount,
                        modifier = Modifier.weight(1f),
                        keyboardType = KeyboardType.Number
                    ) { repCount = it.filter(Char::isDigit).take(3) }
                    NumericEntry(
                        label = "Peso kg",
                        value = weight,
                        modifier = Modifier.weight(1f),
                        keyboardType = KeyboardType.Decimal
                    ) { weight = it.filter { char -> char.isDigit() || char == '.' || char == ',' }.take(7) }
                }
                // Al pulsar: convierte los textos a números, valida y guarda en una corrutina.
                // `toIntOrNull` devuelve null (sin fallar) si el texto no es un número.
                Button(
                    onClick = {
                        val exercise = selectedExercise
                        val sets = setCount.toIntOrNull()
                        val reps = repCount.toIntOrNull()
                        val parsedWeight = weight.replace(',', '.').toDoubleOrNull()
                        when {
                            exercise == null -> screenError = "Selecciona un ejercicio."
                            sets == null || sets !in 1..20 ->
                                screenError = "Las series deben estar entre 1 y 20."
                            reps == null || reps !in 1..200 ->
                                screenError = "Las repeticiones deben estar entre 1 y 200."
                            weight.isNotBlank() && (parsedWeight == null || parsedWeight !in 0.0..500.0) ->
                                screenError = "Introduce un peso válido entre 0 y 500 kg."
                            else -> scope.launch {
                                try {
                                    exercisesViewModel.addWorkoutLog(
                                        exercise,
                                        sets,
                                        reps,
                                        parsedWeight
                                    )
                                    lastLog = exercisesViewModel.getLastLogForExercise(exercise)
                                    screenError = null
                                } catch (error: SQLiteException) {
                                    screenError = error.message ?: "No se pudo guardar el registro."
                                } catch (error: IllegalStateException) {
                                    screenError = error.message ?: "No se pudo guardar el registro."
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Green)
                ) {
                    Text("Añadir registro", color = Color(0xFF08150C), fontWeight = FontWeight.ExtraBold)
                }
                screenError?.let {
                    Text(it, color = Red, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                }
                TextButton(onClick = {
                    creatingExercise = true
                    editorTargetId = null
                }) { Text("+ Nuevo ejercicio") }
            }
        }
        Text(
            "ENTRENAMIENTO RECIENTE",
            style = SectionTitle,
            modifier = Modifier.padding(top = 18.dp, bottom = 10.dp)
        )
        RecentWorkoutHistory(
            logs = state.recentLogs,
            exercises = state.exercises,
            viewModel = exercisesViewModel,
            onPhoto = { selectedLogPhoto = it },
            onEdit = { editLogId = it.id },
            onDelete = { log ->
                scope.launch {
                    try {
                        exercisesViewModel.deleteWorkoutLog(log.id)
                        lastLog = selectedExercise?.let { exercisesViewModel.getLastLogForExercise(it) }
                    } catch (error: SQLiteException) {
                        screenError = error.message ?: "No se pudo eliminar el registro."
                    }
                }
            }
        )
        TextButton(onClick = onNavigateToCalendar) {
            Text("Ver historial completo en Calendario →", color = Blue)
        }
        Text(
            "GESTIONAR LISTA DE EJERCICIOS",
            style = SectionTitle,
            modifier = Modifier.padding(vertical = 14.dp)
        )
        Button(
            onClick = {
                editorTargetId = null
                creatingExercise = true
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Blue)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text("Nuevo ejercicio", modifier = Modifier.padding(start = 8.dp))
        }
        screenError?.let { message ->
            Text(message, color = Red, modifier = Modifier.padding(top = 8.dp))
        }
        Spacer(Modifier.height(12.dp))
        if (state.exercises.isEmpty()) {
            Text("No hay ejercicios guardados.", color = ChalkDim)
        } else {
            state.exercises.forEach { exercise ->
                val group = state.groups.firstOrNull { it.id == exercise.typeId }
                ExerciseCatalogCard(
                    exercise = exercise,
                    group = group,
                    photo = exercisesViewModel.photoFile(exercise.photoFileName),
                    onViewPhoto = { viewerTarget = exercise },
                    onEdit = {
                        editorTargetId = exercise.id
                        creatingExercise = true
                    },
                    onDelete = { deleteTarget = exercise }
                )
            }
        }
    }

    // Diálogos de la pantalla. Cada uno se muestra según el valor de un estado y se cierra
    // cambiando ese estado.
    if (creatingExercise && (editorTargetId == null || editorTarget != null)) {
        ExerciseEditorDialog(
            existing = editorTarget,
            groups = state.groups,
            viewModel = exercisesViewModel,
            saveError = editorError,
            onDismiss = {
                creatingExercise = false
                editorError = null
            },
            onSave = { existing, name, typeId, newTypeName, notes, photoUri, removePhoto ->
                // Evita guardar dos veces si se pulsa el botón varias veces seguidas.
                if (!savingExercise) scope.launch {
                    savingExercise = true
                    editorError = null
                    try {
                        exercisesViewModel.saveExercise(
                            existing = existing,
                            name = name,
                            typeId = typeId,
                            newTypeName = newTypeName,
                            notes = notes,
                            selectedPhoto = photoUri,
                            removePhoto = removePhoto
                        )
                        creatingExercise = false
                        screenError = null
                    } catch (error: IOException) {
                        editorError = "No se pudo guardar la foto: " +
                            (error.message ?: "error desconocido")
                    } catch (error: SQLiteException) {
                        editorError = error.message ?: "No se pudo guardar el ejercicio."
                    } catch (error: IllegalArgumentException) {
                        editorError = error.message ?: "Revisa los datos del ejercicio."
                    } finally {
                        savingExercise = false
                    }
                }
            }
        )
    }

    editLogTarget?.let { log ->
        EditLogDialog(
            log = log,
            onDismiss = { editLogId = null },
            onSave = { sets, reps, weightKg ->
                scope.launch {
                    try {
                        exercisesViewModel.updateWorkoutLog(log, sets, reps, weightKg)
                        lastLog = selectedExercise?.let { exercisesViewModel.getLastLogForExercise(it) }
                        screenError = null
                    } catch (error: SQLiteException) {
                        screenError = error.message ?: "No se pudo actualizar el registro."
                    }
                    editLogId = null
                }
            }
        )
    }

    deleteTarget?.let { exercise ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Eliminar ejercicio") },
            text = {
                Text("Se eliminará ${exercise.name} y su foto. El historial anterior se conservará.")
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        try {
                            exercisesViewModel.deleteExercise(exercise)
                            deleteTarget = null
                            screenError = null
                        } catch (error: SQLiteException) {
                            screenError = error.message ?: "No se pudo eliminar el ejercicio."
                            deleteTarget = null
                        } catch (error: IOException) {
                            screenError = error.message ?: "No se pudo eliminar la foto."
                            deleteTarget = null
                        }
                    }
                }) { Text("Eliminar", color = Red) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancelar") }
            }
        )
    }

    viewerTarget?.let { exercise ->
        exercisesViewModel.photoFile(exercise.photoFileName)?.let { photo ->
            PhotoViewer(
                photo = photo,
                title = exercise.name,
                notes = exercise.machineNotes,
                onDismiss = { viewerTarget = null }
            )
        } ?: run { viewerTarget = null }
    }
    selectedLogPhoto?.let { exercise ->
        exercisesViewModel.photoFile(exercise.photoFileName)?.let { photo ->
            PhotoViewer(
                photo = photo,
                title = exercise.name,
                notes = exercise.machineNotes,
                onDismiss = { selectedLogPhoto = null }
            )
        } ?: run { selectedLogPhoto = null }
    }
}

// Fila del catálogo: color del grupo, foto, nombre, notas y botones de editar y borrar.
// AsyncImage (librería Coil) carga la imagen sin bloquear la interfaz.
@Composable
private fun ExerciseCatalogCard(
    exercise: ExerciseEntity,
    group: MuscleGroupEntity?,
    photo: java.io.File?,
    onViewPhoto: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 9.dp),
        colors = CardDefaults.cardColors(containerColor = Mat2),
        shape = RoundedCornerShape(13.dp)
    ) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(colorForKey(group?.colorKey))
            )
            if (photo != null) {
                AsyncImage(
                    model = photo,
                    contentDescription = "Foto de ${exercise.name}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .padding(start = 9.dp)
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onViewPhoto)
                )
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(exercise.name, color = Chalk, fontWeight = FontWeight.Bold)
                Text(group?.name ?: "Sin grupo", color = ChalkDim, fontSize = 12.sp)
                exercise.machineNotes?.takeIf(String::isNotBlank)?.let {
                    Text(it, color = ChalkDim, fontSize = 11.sp, maxLines = 1)
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = "Editar ${exercise.name}", tint = Blue)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Eliminar ${exercise.name}", tint = Red)
            }
        }
    }
}

// Diálogo para crear (existing == null) o editar un ejercicio.
// Los `rememberLauncherForActivityResult` abren la cámara, la galería o el permiso y reciben
// el resultado. `::funcion` pasa una función como valor.
@Composable
private fun ExerciseEditorDialog(
    existing: ExerciseEntity?,
    groups: List<MuscleGroupEntity>,
    viewModel: ExercisesViewModel,
    saveError: String?,
    onDismiss: () -> Unit,
    onSave: (
        ExerciseEntity?,
        String,
        String?,
        String,
        String,
        Uri?,
        Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    // rememberSaveable: el formulario y la captura de cámara sobreviven a rotaciones/recreaciones de la actividad.
    var name by rememberSaveable(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var notes by rememberSaveable(existing?.id) { mutableStateOf(existing?.machineNotes.orEmpty()) }
    var selectedTypeId by rememberSaveable(existing?.id) {
        mutableStateOf(existing?.typeId ?: groups.firstOrNull()?.id)
    }
    var newTypeName by rememberSaveable { mutableStateOf("") }
    var selectedPhoto by rememberSaveable(existing?.id) { mutableStateOf<Uri?>(null) }
    var removePhoto by rememberSaveable(existing?.id) { mutableStateOf(false) }
    var captureUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var cameraPermissionDenied by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = captureUri
        if (success && uri != null) {
            selectedPhoto?.let(viewModel::discardCapture)
            selectedPhoto = uri
            removePhoto = false
        } else if (uri != null) {
            viewModel.discardCapture(uri)
        }
        captureUri = null
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            try {
                val uri = viewModel.createCaptureUri()
                captureUri = uri
                cameraLauncher.launch(uri)
            } catch (error: IOException) {
                errorMessage = error.message ?: "No se pudo abrir la cámara."
            }
        } else {
            cameraPermissionDenied = true
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedPhoto?.let(viewModel::discardCapture)
            selectedPhoto = uri
            removePhoto = false
        }
    }

    // Kotlin permite funciones dentro de funciones. Esta borra las fotos temporales al cancelar.
    fun dismissAndClean() {
        selectedPhoto?.let(viewModel::discardCapture)
        captureUri?.let(viewModel::discardCapture)
        onDismiss()
    }

    // Abre la cámara si ya hay permiso; si no, lo pide primero.
    fun launchCamera() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            try {
                val uri = viewModel.createCaptureUri()
                captureUri = uri
                cameraLauncher.launch(uri)
            } catch (error: IOException) {
                errorMessage = error.message ?: "No se pudo abrir la cámara."
            }
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Vista previa: la foto recién elegida tiene prioridad sobre la guardada.
    val currentPhoto = if (removePhoto) null else viewModel.photoFile(existing?.photoFileName)
    val imageModel: Any? = selectedPhoto ?: currentPhoto

    AlertDialog(
        onDismissRequest = ::dismissAndClean,
        title = { Text(if (existing == null) "Nuevo ejercicio" else "Editar ejercicio") },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del ejercicio") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                GroupSelector(
                    groups = groups,
                    selectedTypeId = selectedTypeId,
                    onSelect = { selectedTypeId = it }
                )
                if (selectedTypeId == ExercisesViewModel.NEW_TYPE_ID) {
                    OutlinedTextField(
                        value = newTypeName,
                        onValueChange = { newTypeName = it },
                        label = { Text("Nombre del nuevo tipo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Ajustes de la máquina (opcional)") },
                    placeholder = { Text("p. ej. Asiento 4 · Respaldo 2 · Agarre neutro") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 3
                )
                Text("Foto de la máquina", color = Chalk, fontWeight = FontWeight.Bold)
                if (imageModel != null) {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = "Vista previa de la máquina",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    TextButton(onClick = {
                        selectedPhoto?.let(viewModel::discardCapture)
                        selectedPhoto = null
                        removePhoto = existing?.photoFileName != null
                    }) {
                        Icon(Icons.Filled.RemoveCircleOutline, contentDescription = null)
                        Text("Quitar foto", modifier = Modifier.padding(start = 5.dp))
                    }
                }
                OutlinedButton(
                    onClick = ::launchCamera,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null)
                    Text("Hacer foto con cámara", modifier = Modifier.padding(start = 7.dp))
                }
                OutlinedButton(
                    onClick = {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Photo, contentDescription = null)
                    Text("Elegir de galería", modifier = Modifier.padding(start = 7.dp))
                }
                (saveError ?: errorMessage)?.let {
                    Text(it, color = Color(0xFFEF4444), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isEmpty()) {
                        errorMessage = "Escribe el nombre del ejercicio."
                    } else if (
                        selectedTypeId == ExercisesViewModel.NEW_TYPE_ID &&
                        newTypeName.isBlank()
                    ) {
                        errorMessage = "Escribe el nombre del nuevo tipo."
                    } else {
                        onSave(
                            existing,
                            cleanName,
                            selectedTypeId,
                            newTypeName.trim(),
                            notes.trim(),
                            selectedPhoto,
                            removePhoto
                        )
                    }
                }
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = ::dismissAndClean) { Text("Cancelar") }
        }
    )

    if (cameraPermissionDenied) {
        AlertDialog(
            onDismissRequest = { cameraPermissionDenied = false },
            title = { Text("Permiso de cámara") },
            text = {
                Text("Para hacer una foto de la máquina, permite el acceso a la cámara en los ajustes de la aplicación.")
            },
            confirmButton = {
                TextButton(onClick = {
                    cameraPermissionDenied = false
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${context.packageName}")
                        )
                    )
                }) { Text("Abrir Ajustes") }
            },
            dismissButton = {
                TextButton(onClick = { cameraPermissionDenied = false }) { Text("Ahora no") }
            }
        )
    }
}

// Desplegable de grupos musculares con la opción de crear uno nuevo.
// `expanded` es estado local: solo le importa a este componente.
@Composable
private fun GroupSelector(
    groups: List<MuscleGroupEntity>,
    selectedTypeId: String?,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedGroup = groups.firstOrNull { it.id == selectedTypeId }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(
                when {
                    selectedTypeId == ExercisesViewModel.NEW_TYPE_ID -> "+ Nuevo tipo…"
                    else -> selectedGroup?.name ?: "Selecciona un grupo muscular"
                },
                modifier = Modifier.weight(1f)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            groups.forEach { group ->
                DropdownMenuItem(
                    text = { Text(group.name) },
                    onClick = {
                        onSelect(group.id)
                        expanded = false
                    }
                )
            }
            DropdownMenuItem(
                text = { Text("+ Nuevo tipo…") },
                onClick = {
                    onSelect(ExercisesViewModel.NEW_TYPE_ID)
                    expanded = false
                }
            )
        }
    }
}

// Traduce el nombre de color guardado en la base de datos a un Color.
private fun colorForKey(colorKey: String?): Color = when (colorKey) {
    "green" -> Green
    "yellow" -> Yellow
    "red" -> Red
    "purple" -> Purple
    "teal" -> Teal
    else -> Blue
}

// Menú desplegable agrupado por músculo; las cabeceras son elementos deshabilitados.
@Composable
private fun ExercisePicker(
    exercises: List<ExerciseEntity>,
    groups: List<MuscleGroupEntity>,
    selectedExercise: ExerciseEntity?,
    onSelect: (ExerciseEntity) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                selectedExercise?.name ?: "Selecciona un ejercicio",
                modifier = Modifier.weight(1f)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            groups.forEach { group ->
                val groupedExercises = exercises.filter { it.typeId == group.id }
                if (groupedExercises.isNotEmpty()) {
                    DropdownMenuItem(
                        text = {
                            Text(group.name, color = colorForKey(group.colorKey), fontWeight = FontWeight.Bold)
                        },
                        onClick = {},
                        enabled = false
                    )
                    groupedExercises.forEach { exercise ->
                        DropdownMenuItem(
                            text = { Text(exercise.name) },
                            onClick = {
                                onSelect(exercise)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

// Ficha del ejercicio elegido: foto, ajustes de la máquina y última marca.
// "Copiar" rellena el formulario con los valores de la última vez.
@Composable
private fun SelectedExerciseInfo(
    exercise: ExerciseEntity,
    lastLog: WorkoutLogEntity?,
    photo: java.io.File?,
    onPhoto: () -> Unit,
    onCopy: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .background(Mat3, RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        if (photo != null) {
            AsyncImage(
                model = photo,
                contentDescription = "Foto de ${exercise.name}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .clickable(onClick = onPhoto)
            )
        }
        exercise.machineNotes?.takeIf(String::isNotBlank)?.let {
            Text("⚙️ $it", color = Chalk, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        }
        if (lastLog != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    val relativeDate = relativeWorkoutDate(lastLog.dateKey)
                    val weightText = lastLog.weightKg?.let { " · ${formatWeight(it)} kg" }.orEmpty()
                    Text(
                        "Última vez ($relativeDate): ${lastLog.sets}×${lastLog.reps}$weightText",
                        color = ChalkDim,
                        fontSize = 11.sp
                    )
                }
                TextButton(onClick = onCopy) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Text("Copiar", modifier = Modifier.padding(start = 4.dp), fontSize = 12.sp)
                }
            }
        }
    }
}

// Campo de texto con teclado numérico. El filtrado lo hace quien lo llama.
@Composable
private fun NumericEntry(
    label: String,
    value: String,
    modifier: Modifier,
    keyboardType: KeyboardType,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 10.sp) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = true,
        modifier = modifier
    )
}

// Agrupa los registros por día, del más reciente al más antiguo.
@Composable
private fun RecentWorkoutHistory(
    logs: List<WorkoutLogEntity>,
    exercises: List<ExerciseEntity>,
    viewModel: ExercisesViewModel,
    onPhoto: (ExerciseEntity) -> Unit,
    onEdit: (WorkoutLogEntity) -> Unit,
    onDelete: (WorkoutLogEntity) -> Unit
) {
    if (logs.isEmpty()) {
        Text("Aún no hay registros recientes. Añade tu primer ejercicio arriba.", color = ChalkDim)
        return
    }
    logs.groupBy(WorkoutLogEntity::dateKey)
        .toSortedMap(compareByDescending { it })
        .forEach { (dateKey, dayLogs) ->
            val totalSets = dayLogs.sumOf(WorkoutLogEntity::sets)
            Text(
                "${workoutDateLabel(dateKey)} · $totalSets ${if (totalSets == 1) "serie" else "series"}",
                color = Chalk,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(top = 10.dp, bottom = 7.dp)
            )
            dayLogs.forEach { log ->
                val exercise = exercises.firstOrNull { it.id == log.exerciseId }
                val photo = viewModel.photoFile(exercise?.photoFileName)
                WorkoutLogCard(
                    log = log,
                    photo = photo,
                    color = colorForKey(log.colorKey),
                    onPhotoClick = { exercise?.let(onPhoto) },
                    onEdit = { onEdit(log) },
                    onDelete = { onDelete(log) }
                )
            }
        }
}

// "Hoy", "Ayer" o "hace N días".
private fun relativeWorkoutDate(dateKey: String): String {
    val date = LocalDate.parse(dateKey)
    val daysAgo = java.time.temporal.ChronoUnit.DAYS.between(date, LocalDate.now())
    return when (daysAgo) {
        0L -> "Hoy"
        1L -> "Ayer"
        else -> "hace $daysAgo días"
    }
}

// Encabezado de cada día del historial: "Hoy", "Ayer" o la fecha.
private fun workoutDateLabel(dateKey: String): String {
    val date = LocalDate.parse(dateKey)
    val daysAgo = java.time.temporal.ChronoUnit.DAYS.between(date, LocalDate.now())
    return when (daysAgo) {
        0L -> "Hoy"
        1L -> "Ayer"
        else -> date.format(
            DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.forLanguageTag("es-ES"))
        ).replaceFirstChar { it.uppercase(Locale.forLanguageTag("es-ES")) }
    }
}

// Sin decimales si es entero; si no, un decimal con formato español.
private fun formatWeight(weightKg: Double): String =
    if (weightKg % 1.0 == 0.0) weightKg.toInt().toString()
    else "%.1f".format(Locale.forLanguageTag("es-ES"), weightKg)
